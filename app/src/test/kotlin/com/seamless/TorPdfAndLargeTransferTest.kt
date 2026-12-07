package com.seamless

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.seamless.android.crypto.AegisTorCrypto
import com.seamless.android.net.ChronoDagGroupSync
import com.seamless.android.net.OnionContactManager
import com.seamless.android.net.OnionMessageProtocol
import com.seamless.android.net.OnionMessageQueue
import com.seamless.android.net.TorAttachmentTransfer
import com.seamless.android.net.TorRichChatCodec
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class TorPdfAndLargeTransferTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val senderPubHex = "a".repeat(64)

    @Test
    fun metaV6_roundTripsLargeAttachmentPageCountAndSha256_andRejectsOverLimit() {
        assertEquals(200 * 1024 * 1024, TorAttachmentTransfer.MAX_ATTACHMENT_BYTES)

        val transfer = TorAttachmentTransfer(context)
        val transferId = UUID.randomUUID()
        val sha = "0123456789abcdef".repeat(4)
        val preview = byteArrayOf(1, 2, 3, 4, 5)
        val meta = transfer.createMeta(
            transferId = transferId,
            mimeType = "application/pdf",
            totalBytes = TorAttachmentTransfer.MAX_ATTACHMENT_BYTES,
            senderPublicKey = senderPubHex,
            previewBytes = preview,
            fileName = "Audit_Report_2026.pdf",
            pageCount = 42,
            sha256Hex = sha
        )
        val encoded = transfer.encodeMeta(meta)
        val decoded = transfer.decodeMeta(encoded)
        assertNotNull(decoded)
        assertEquals(transferId, decoded!!.transferId)
        assertEquals("application/pdf", decoded.mimeType)
        assertEquals(TorAttachmentTransfer.MAX_ATTACHMENT_BYTES, decoded.totalBytes)
        assertEquals("Audit_Report_2026.pdf", decoded.fileName)
        assertEquals(42, decoded.pageCount)
        assertEquals(sha, decoded.sha256Hex)
        assertArrayEquals(preview, decoded.previewBytes)

        var threw = false
        try {
            transfer.createMeta(
                transferId = UUID.randomUUID(),
                mimeType = "application/pdf",
                totalBytes = TorAttachmentTransfer.MAX_ATTACHMENT_BYTES + 1
            )
        } catch (_: IllegalArgumentException) {
            threw = true
        }
        assertTrue("Expected oversized attachment to be rejected", threw)
    }

    @Test
    fun stageOutgoingFromStream_computesStreamingSha256_andRejectsOverLimit() {
        val transfer = TorAttachmentTransfer(context)
        val payload = ByteArray(96 * 1024) { ((it * 31) xor 0x5A).toByte() }
        val expectedSha = MessageDigest.getInstance("SHA-256")
            .digest(payload)
            .joinToString("") { "%02x".format(it) }

        val transferId = UUID.randomUUID()
        val staged = transfer.stageOutgoingFromStream(
            transferId = transferId,
            input = ByteArrayInputStream(payload),
            mimeType = "application/pdf"
        )
        val stagedFile = File(staged.path)
        try {
            assertTrue(stagedFile.exists())
            assertEquals(payload.size, staged.totalBytes)
            assertEquals("application/pdf", staged.normalizedMime)
            assertEquals(expectedSha, staged.sha256Hex)
        } finally {
            stagedFile.delete()
        }

        val cappedBytes = ByteArray(1025) { 7 }
        var rejected = false
        val overId = UUID.randomUUID()
        try {
            transfer.stageOutgoingFromStream(
                transferId = overId,
                input = ByteArrayInputStream(cappedBytes),
                mimeType = "application/pdf",
                maxBytes = 1024
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("Expected stream exceeding maxBytes to throw", rejected)
    }

    @Test
    fun diskBackedChunksAndFountainParity_recoverDroppedChunkAndVerifySha256() {
        val transfer = TorAttachmentTransfer(context)
        val senderOnion = "abcdef1234567890abcdef1234567890abcdef1234567890abcdef12.onion:18888"
        val totalSize = TorAttachmentTransfer.CHUNK_BYTES * TorAttachmentTransfer.FOUNTAIN_BLOCK_SIZE * 2 + 777
        val originalBytes = ByteArray(totalSize) { ((it * 17 + 13) and 0xFF).toByte() }
        val shaHex = MessageDigest.getInstance("SHA-256")
            .digest(originalBytes)
            .joinToString("") { "%02x".format(it) }

        val srcId = UUID.randomUUID()
        val staged = transfer.stageOutgoingFromStream(
            transferId = srcId,
            input = ByteArrayInputStream(originalBytes),
            mimeType = "application/pdf"
        )
        val srcFile = File(staged.path)
        try {
            val meta = transfer.createMeta(
                transferId = srcId,
                mimeType = "application/pdf",
                totalBytes = staged.totalBytes,
                senderPublicKey = senderPubHex,
                fileName = "Blueprint.pdf",
                pageCount = 12,
                sha256Hex = shaHex
            )
            assertTrue(transfer.beginIncoming(senderOnion, UUID.randomUUID(), System.currentTimeMillis(), meta))

            // Feed all chunks EXCEPT chunk #3 (which sits in Fountain block 0)
            for (idx in 0 until meta.chunkCount) {
                if (idx == 3) continue
                val chunkPayload = transfer.readChunkPayloadFromFile(srcFile, srcId, idx, totalBytes = staged.totalBytes)
                val res = transfer.acceptChunk(senderOnion, chunkPayload)
                assertTrue(res is TorAttachmentTransfer.ChunkResult.Accepted)
                assertNull((res as TorAttachmentTransfer.ChunkResult.Accepted).completed)
            }

            // Feed Fountain-Warp block 0 parity droplet to recover chunk #3 in 0 RTT and verify whole-file SHA-256
            val parity0 = transfer.readParityPayloadFromFile(srcFile, srcId, blockIndex = 0, totalBytes = staged.totalBytes)
            val finalRes = transfer.acceptParityDroplet(senderOnion, parity0)
            assertTrue(finalRes is TorAttachmentTransfer.ChunkResult.Accepted)
            val completed = (finalRes as TorAttachmentTransfer.ChunkResult.Accepted).completed
            assertNotNull(completed)
            assertEquals(12, completed!!.pageCount)
            assertEquals(shaHex, completed.sha256Hex)
            val outFile = File(completed.path)
            assertArrayEquals(originalBytes, outFile.readBytes())
            transfer.completeIncoming(senderOnion, srcId)
            outFile.delete()

            // Verify tampered SHA-256 rejects completion
            val badId = UUID.randomUUID()
            val badMeta = transfer.createMeta(
                transferId = badId,
                mimeType = "application/pdf",
                totalBytes = staged.totalBytes,
                senderPublicKey = senderPubHex,
                fileName = "Tampered.pdf",
                pageCount = 12,
                sha256Hex = "f".repeat(64)
            )
            assertTrue(transfer.beginIncoming(senderOnion, UUID.randomUUID(), System.currentTimeMillis(), badMeta))
            var lastRes: TorAttachmentTransfer.ChunkResult? = null
            for (idx in 0 until badMeta.chunkCount) {
                val chunkPayload = transfer.readChunkPayloadFromFile(srcFile, badId, idx, totalBytes = staged.totalBytes)
                lastRes = transfer.acceptChunk(senderOnion, chunkPayload)
            }
            assertTrue("Mismatched SHA-256 must reject final chunk", lastRes is TorAttachmentTransfer.ChunkResult.Rejected)
        } finally {
            srcFile.delete()
        }
    }

    @Test
    fun lazyFileQueue_persistsEncryptedSnapshotAndMaterializesFramesWithoutHeapBloat() = runBlocking {
        val queue = OnionMessageQueue.getInstance(context)
        queue.clearAll()
        val transfer = TorAttachmentTransfer(context)
        val payload = ByteArray(16_384) { (it * 5).toByte() }
        val transferId = UUID.randomUUID()
        val staged = transfer.stageOutgoingFromStream(
            transferId = transferId,
            input = ByteArrayInputStream(payload),
            mimeType = "application/pdf"
        )
        val srcFile = File(staged.path)
        try {
            val recipient = "peer23456789012345678901234567890123456789012345678901234.onion:18888"
            val uiMsgId = UUID.randomUUID().toString()
            val chunkCount = (staged.totalBytes + TorAttachmentTransfer.CHUNK_BYTES - 1) / TorAttachmentTransfer.CHUNK_BYTES
            val specs = (0 until chunkCount).map { idx ->
                OnionMessageQueue.BatchFrameSpec(
                    uiMessageId = uiMsgId,
                    completesUiMessage = idx == chunkCount - 1,
                    lazyId = UUID.randomUUID(),
                    lazySpec = OnionMessageQueue.LazyFileFrameSpec(
                        frameTypeCode = OnionMessageProtocol.FrameType.FILE_CHUNK.code,
                        sequence = idx.toLong(),
                        timestamp = System.currentTimeMillis(),
                        transferId = transferId.toString(),
                        sourcePath = staged.path,
                        indexOrBlock = idx,
                        chunkStride = TorAttachmentTransfer.CHUNK_BYTES,
                        totalBytes = staged.totalBytes
                    )
                )
            }
            val queuedIds = queue.enqueueBatch(recipient, specs)
            assertEquals(chunkCount, queuedIds.size)

            val firstQueued = queue.getQueuedMessage(queuedIds.first())
            assertNotNull(firstQueued)
            assertTrue("Lazy queued frame must keep heap frameData empty", firstQueued!!.frameData.isEmpty())

            val wireBytes = firstQueued.materializeFrameData(transfer)
            val decodedFrame = OnionMessageProtocol.OnionFrame.decode(wireBytes)
            assertNotNull(decodedFrame)
            assertEquals(OnionMessageProtocol.FrameType.FILE_CHUNK, decodedFrame!!.frameType)
            assertEquals(queuedIds.first(), decodedFrame.messageId.toString())

            queue.flush()
            val snapshotFile = File(context.filesDir, "onion_queue_v2.enc")
            assertTrue("Expected encrypted queue snapshot file", snapshotFile.exists() && snapshotFile.length() > 32L)
            assertFalse(snapshotFile.readText(Charsets.UTF_8).contains(recipient))
        } finally {
            queue.clearAll()
            transfer.closeOutgoingReadHandle(srcFile.absolutePath)
            srcFile.delete()
        }
    }

    @Test
    fun richChatCodec_encodesPdfPageCountSha256AndPageCitations() {
        val sha = "9f8a4c1d".repeat(8)
        val encoded = TorRichChatCodec.encodeAttachmentDescriptor(
            TorRichChatCodec.AttachmentDescriptor(
                kind = "file",
                fileName = "Quarterly_Brief.pdf",
                totalBytes = 14_600_000,
                viewOnce = false,
                pageCount = 18,
                sha256 = sha
            )
        )
        val parsed = TorRichChatCodec.parseAttachmentDescriptor(encoded)
        assertNotNull(parsed)
        assertEquals("file", parsed!!.kind)
        assertEquals("Quarterly_Brief.pdf", parsed.fileName)
        assertEquals(14_600_000, parsed.totalBytes)
        assertEquals(18, parsed.pageCount)
        assertEquals(sha, parsed.sha256)
        assertEquals("📄 Quarterly_Brief.pdf (18 pages)", TorRichChatCodec.friendlyPreviewText(encoded, "application/pdf"))

        val formatted = TorRichChatCodec.formatPdfPageCitation(7, "Check the key rotation diagram")
        assertEquals("📄 Page 7 — Check the key rotation diagram", formatted)
        val cite = TorRichChatCodec.parsePdfPageCitation(formatted)
        assertNotNull(cite)
        assertEquals(7, cite!!.pageNumber)
        assertEquals("Check the key rotation diagram", cite.note)
    }

    @Test
    fun videoSharing_preservesVideoMimeExtensionsDescriptorAndPooledChunkReads() {
        assertEquals("video/mp4", TorAttachmentTransfer.normalizeSupportedMimeType("video/mp4; codecs=\"avc1\""))
        assertEquals("video/quicktime", TorAttachmentTransfer.normalizeSupportedMimeType("video/mov"))
        assertEquals("video/x-matroska", TorAttachmentTransfer.normalizeSupportedMimeType("video/mkv"))
        assertEquals("video/webm", TorAttachmentTransfer.normalizeSupportedMimeType("video/webm"))

        val sha = "abcdef01".repeat(8)
        val encoded = TorRichChatCodec.encodeAttachmentDescriptor(
            TorRichChatCodec.AttachmentDescriptor(
                kind = "video",
                fileName = "clip.mp4",
                totalBytes = 4_200_000,
                durationMs = 14_000,
                viewOnce = false,
                sha256 = sha
            )
        )
        val parsed = TorRichChatCodec.parseAttachmentDescriptor(encoded)
        assertNotNull(parsed)
        assertEquals("video", parsed!!.kind)
        assertEquals("clip.mp4", parsed.fileName)
        assertEquals(14_000, parsed.durationMs)
        assertEquals("🎬 clip.mp4 (0:14)", TorRichChatCodec.friendlyPreviewText(encoded, "video/mp4"))
        assertEquals("video", TorRichChatCodec.inferDescriptor("", "video/mp4", null)?.kind)

        val transfer = TorAttachmentTransfer(context)
        val senderOnion = "abcdef1234567890abcdef1234567890abcdef1234567890abcdef12.onion:18888"
        val videoBytes = ByteArray(TorAttachmentTransfer.CHUNK_BYTES * TorAttachmentTransfer.FOUNTAIN_BLOCK_SIZE + 512) {
            ((it * 29) xor 0x33).toByte()
        }
        val expectedSha = MessageDigest.getInstance("SHA-256")
            .digest(videoBytes)
            .joinToString("") { "%02x".format(it) }
        val transferId = UUID.randomUUID()
        val staged = transfer.stageOutgoingFromStream(
            transferId = transferId,
            input = ByteArrayInputStream(videoBytes),
            mimeType = "video/mp4"
        )
        val srcFile = File(staged.path)
        try {
            val meta = transfer.createMeta(
                transferId = transferId,
                mimeType = "video/mp4",
                totalBytes = staged.totalBytes,
                senderPublicKey = senderPubHex,
                fileName = "clip.mp4",
                durationMs = 14_000,
                sha256Hex = expectedSha
            )
            assertTrue(transfer.beginIncoming(senderOnion, UUID.randomUUID(), System.currentTimeMillis(), meta))
            var completedPath: String? = null
            for (idx in 0 until meta.chunkCount) {
                val payload = transfer.readChunkPayloadFromFile(srcFile, transferId, idx, totalBytes = staged.totalBytes)
                val res = transfer.acceptChunk(senderOnion, payload)
                if (res is TorAttachmentTransfer.ChunkResult.Accepted && res.completed != null) {
                    completedPath = res.completed!!.path
                }
            }
            assertNotNull("Expected video transfer to complete via pooled RandomAccessFile reads", completedPath)
            assertTrue("Expected .mp4 output extension", completedPath!!.endsWith(".mp4"))
            assertArrayEquals(videoBytes, File(completedPath).readBytes())
            transfer.closeOutgoingReadHandle(srcFile.absolutePath)
            transfer.completeIncoming(senderOnion, transferId)
            File(completedPath).delete()
        } finally {
            transfer.closeOutgoingReadHandle(srcFile.absolutePath)
            srcFile.delete()
        }
    }

    @Test
    fun messageQueue_supports384ChunkWindowBatchAckAndRetryWakeup() = runBlocking {
        assertEquals(384, OnionMessageQueue.ATTACHMENT_WINDOW_SIZE)
        assertEquals(96, OnionMessageQueue.ATTACHMENT_DISPATCH_SLICE)

        val queue = OnionMessageQueue.getInstance(context)
        queue.clearAll()
        try {
            val recipient = "peer23456789012345678901234567890123456789012345678901234.onion:18888"
            val uiMsgId = UUID.randomUUID().toString()
            val frame1 = OnionMessageProtocol.createMessageFrame("part1", 1L)
            val frame2 = OnionMessageProtocol.createMessageFrame("part2", 2L)
            val ids = queue.enqueueBatch(
                recipient,
                listOf(
                    OnionMessageQueue.BatchFrameSpec(frame1, uiMessageId = uiMsgId, completesUiMessage = false),
                    OnionMessageQueue.BatchFrameSpec(frame2, uiMessageId = uiMsgId, completesUiMessage = true)
                )
            )
            queue.markSentBatch(ids)
            queue.handleSendFailure(ids[0], "Timeout")
            val woken = queue.resetFailedOrPendingForUiMessage(uiMsgId)
            assertEquals(2, woken)

            queue.markDeliveredBatch(ids)
            assertEquals(OnionMessageProtocol.DeliveryState.DELIVERED, queue.getDeliveryStatus(ids[0]))
            assertEquals(OnionMessageProtocol.DeliveryState.DELIVERED, queue.getDeliveryStatus(ids[1]))
            assertTrue(queue.getPendingMessages(recipient).isEmpty())
        } finally {
            queue.clearAll()
        }
    }

    @Test
    fun messageQueue_expressAndBulkLanesAreIsolated() = runBlocking {
        val queue = OnionMessageQueue.getInstance(context)
        queue.clearAll()
        try {
            val recipient = "peer23456789012345678901234567890123456789012345678901234.onion:18888"
            val uiId = UUID.randomUUID().toString()
            val transferId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val totalBytes = 200 * TorAttachmentTransfer.CHUNK_BYTES
            val specs = (0 until 200).map { i ->
                OnionMessageQueue.BatchFrameSpec(
                    lazyId = UUID.randomUUID(),
                    lazySpec = OnionMessageQueue.LazyFileFrameSpec(
                        OnionMessageProtocol.FrameType.FILE_CHUNK.code,
                        i.toLong(),
                        now,
                        transferId,
                        "/nonexistent/x.mp4",
                        i,
                        TorAttachmentTransfer.CHUNK_BYTES,
                        totalBytes
                    ),
                    uiMessageId = uiId,
                    completesUiMessage = false
                )
            }
            queue.enqueueBatch(recipient, specs)
            queue.enqueue(recipient, OnionMessageProtocol.createMessageFrame("hi", 1L))

            val express = queue.getPendingExpressMessages(recipient)
            val bulk = queue.getPendingBulkMessages(recipient)
            assertEquals(1, express.size)
            assertTrue(bulk.size in 1..96)
            assertTrue(bulk.none { it.lazyFileSpec == null })
        } finally {
            queue.clearAll()
        }
    }

    @Test
    fun messageQueue_cancelUiMessagesRemovesDeletedAttachmentFrames() = runBlocking {
        val queue = OnionMessageQueue.getInstance(context)
        queue.clearAll()
        try {
            val recipient = "peer23456789012345678901234567890123456789012345678901234.onion:18888"
            val uiId = UUID.randomUUID().toString()
            val transferId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val totalBytes = 200 * TorAttachmentTransfer.CHUNK_BYTES
            val specs = (0 until 200).map { i ->
                OnionMessageQueue.BatchFrameSpec(
                    lazyId = UUID.randomUUID(),
                    lazySpec = OnionMessageQueue.LazyFileFrameSpec(
                        OnionMessageProtocol.FrameType.FILE_CHUNK.code,
                        i.toLong(),
                        now,
                        transferId,
                        "/nonexistent/x.mp4",
                        i,
                        TorAttachmentTransfer.CHUNK_BYTES,
                        totalBytes
                    ),
                    uiMessageId = uiId,
                    completesUiMessage = false
                )
            }
            queue.enqueueBatch(recipient, specs)
            queue.enqueue(recipient, OnionMessageProtocol.createMessageFrame("hi", 1L))

            val closedPaths = queue.cancelUiMessages(setOf(uiId))
            assertTrue(queue.getPendingBulkMessages(recipient).isEmpty())
            assertEquals(1, queue.getPendingExpressMessages(recipient).size)
            assertTrue(closedPaths.contains("/nonexistent/x.mp4"))
        } finally {
            queue.clearAll()
        }
    }

    @Test
    fun messageQueue_adaptiveWindowStartsAt96AndGrowsOnAcks() = runBlocking {
        val queue = OnionMessageQueue.getInstance(context)
        queue.clearAll()
        try {
            val recipient = "peer23456789012345678901234567890123456789012345678901234.onion:18888"
            val uiId = UUID.randomUUID().toString()
            val transferId = UUID.randomUUID().toString()
            val now = System.currentTimeMillis()
            val totalBytes = 400 * TorAttachmentTransfer.CHUNK_BYTES
            val specs = (0 until 400).map { i ->
                OnionMessageQueue.BatchFrameSpec(
                    lazyId = UUID.randomUUID(),
                    lazySpec = OnionMessageQueue.LazyFileFrameSpec(
                        OnionMessageProtocol.FrameType.FILE_CHUNK.code,
                        i.toLong(),
                        now,
                        transferId,
                        "/nonexistent/x.mp4",
                        i,
                        TorAttachmentTransfer.CHUNK_BYTES,
                        totalBytes
                    ),
                    uiMessageId = uiId,
                    completesUiMessage = false
                )
            }
            queue.enqueueBatch(recipient, specs)

            assertEquals(96, queue.currentAttachmentWindow(recipient))
            val first = queue.getPendingBulkMessages(recipient)
            assertEquals(96, first.size)

            val ids = first.map { it.id }
            queue.markSendingBatch(ids)
            queue.markSentBatch(ids)
            assertTrue(queue.getPendingBulkMessages(recipient).isEmpty())

            queue.markDeliveredBatch(ids)
            assertTrue(queue.currentAttachmentWindow(recipient) > 96)
            assertTrue(queue.getPendingBulkMessages(recipient).isNotEmpty())
        } finally {
            queue.clearAll()
        }
    }

    @Test
    fun profileSyncCodec_roundTripsCompactAndHdAvatarWithoutDowngrade() {
        val thumbBmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(android.graphics.Color.CYAN)
        }
        val thumbOut = ByteArrayOutputStream()
        @Suppress("DEPRECATION")
        thumbBmp.compress(Bitmap.CompressFormat.WEBP, 75, thumbOut)
        thumbBmp.recycle()
        val thumbBytes = thumbOut.toByteArray()
        assertTrue(thumbBytes.size in 1..2_550)

        val hash16 = MessageDigest.getInstance("SHA-256")
            .digest(thumbBytes)
            .joinToString("") { "%02x".format(it) }
            .take(16)

        val wireText = TorRichChatCodec.encodeProfileSync(
            TorRichChatCodec.ProfileSyncPayload(
                avatarHash = hash16,
                avatarStyle = "orchid",
                nickname = "Alice",
                avatarBytes = thumbBytes
            )
        )
        assertTrue(wireText.toByteArray(Charsets.UTF_8).size <= 3_700)
        val parsed = TorRichChatCodec.parseProfileSync(wireText)
        assertNotNull(parsed)
        assertEquals(hash16, parsed!!.avatarHash)
        assertEquals("orchid", parsed.avatarStyle)
        assertEquals("Alice", parsed.nickname)
        assertArrayEquals(thumbBytes, parsed.avatarBytes)

        val contactManager = OnionContactManager.getInstance(context)
        val contactId = "prof-sync-test-${UUID.randomUUID()}"
        val testOnion = "alice234567890123456789012345678901234567890123456789012.onion:18888"
        val testContact = OnionContactManager.OnionContact(
            id = contactId,
            nickname = "Alice",
            onionAddress = testOnion,
            publicKey = "b".repeat(64)
        )
        assertTrue(contactManager.addContact(testContact))
        val tempHdFile = File.createTempFile("hd_avatar_", ".webp", context.cacheDir)
        try {
            assertTrue(
                contactManager.updateContactProfilePhoto(
                    contactId = contactId,
                    avatarBytes = parsed.avatarBytes,
                    avatarHash = parsed.avatarHash,
                    avatarStyle = parsed.avatarStyle,
                    nickname = parsed.nickname
                )
            )
            val thumbPath = contactManager.getContact(contactId)?.avatarPath
            assertNotNull(thumbPath)
            assertTrue(File(thumbPath!!).exists())

            val hdBmp = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).apply {
                eraseColor(android.graphics.Color.MAGENTA)
            }
            tempHdFile.outputStream().use {
                @Suppress("DEPRECATION")
                hdBmp.compress(Bitmap.CompressFormat.WEBP, 80, it)
            }
            hdBmp.recycle()

            assertTrue(
                contactManager.acceptIncomingHdProfilePhoto(
                    contactId = contactId,
                    tempCompletedPath = tempHdFile.absolutePath,
                    markerFileName = "${OnionContactManager.HD_PROFILE_AVATAR_PREFIX}$hash16"
                )
            )
            val hdPath = contactManager.getContact(contactId)?.avatarPath
            assertNotNull(hdPath)
            assertTrue(File(hdPath!!).name.startsWith("peer_hd_${contactId}_"))
            assertTrue(File(hdPath).exists())
            assertFalse(File(thumbPath).exists())

            // Re-receiving an out-of-order Tier-1 thumbnail with the same hash must not downgrade the HD avatar
            assertTrue(
                contactManager.updateContactProfilePhoto(
                    contactId = contactId,
                    avatarBytes = parsed.avatarBytes,
                    avatarHash = parsed.avatarHash
                )
            )
            val preservedPath = contactManager.getContact(contactId)?.avatarPath
            assertEquals(hdPath, preservedPath)
            assertTrue(File(hdPath).exists())

            contactManager.removeContact(contactId)
            assertFalse(File(hdPath).exists())
        } finally {
            contactManager.removeContact(contactId)
            tempHdFile.delete()
        }
    }

    @Test
    fun directControlCodec_roundTripsProfileRequestAndDisappearingTimer() {
        val profReqEncoded = TorRichChatCodec.encodeDirectControl(
            TorRichChatCodec.DirectControlEvent(
                action = "profile_request",
                targetMessageId = "profile"
            )
        )
        val parsedReq = TorRichChatCodec.parseDirectControl(profReqEncoded)
        assertNotNull(parsedReq)
        assertEquals("profile_request", parsedReq!!.action)
        assertEquals("profile", parsedReq.targetMessageId)

        val timerEncoded = TorRichChatCodec.encodeDirectControl(
            TorRichChatCodec.DirectControlEvent(
                action = "disappearing_timer",
                targetMessageId = "ttl",
                text = "86400000"
            )
        )
        val parsedTimer = TorRichChatCodec.parseDirectControl(timerEncoded)
        assertNotNull(parsedTimer)
        assertEquals("disappearing_timer", parsedTimer!!.action)
        assertEquals("ttl", parsedTimer.targetMessageId)
        assertEquals("86400000", parsedTimer.text)
    }

    @Test
    fun stdpV2TimestampSeededCounter_survivesProcessRestartAgainstPeerReplayWindow() {
        val replayWindow = AegisTorCrypto.ReplayWindow512()
        val session1Base = 1_700_000_000_000L shl 10
        for (i in 1L..25L) {
            assertTrue(replayWindow.checkAndMark(session1Base + i))
        }
        // Replaying an already seen counter from Session 1 must fail.
        assertFalse(replayWindow.checkAndMark(session1Base + 10L))

        // After process restart 100ms later, monotonic timestamp-seeded counter must still advance cleanly.
        val session2Base = 1_700_000_000_100L shl 10
        assertTrue(session2Base > session1Base + 25L)
        for (i in 1L..10L) {
            assertTrue(replayWindow.checkAndMark(session2Base + i))
        }
        assertFalse(replayWindow.checkAndMark(session2Base + 5L))
    }

    @Test
    fun chronoDagScrubEventPayload_removesDeletedPlaintextFromDagAndPreventsResurrection() {
        val (priv, pub) = ChronoDagGroupSync.generateEd25519KeyPair()
        val pubHex = pub.joinToString("") { "%02x".format(it) }
        val creatorOnion = "aliceaaaaaaaaaaaa.onion"
        val groupId = "grp-scrub-test"

        val dag = ChronoDagGroupSync()
        dag.initializeGroup(
            groupId = groupId,
            creatorCanonicalOnion = creatorOnion,
            initialMembers = listOf(creatorOnion to pubHex)
        )
        dag.pinAuthorSigningKey(groupId, creatorOnion, pubHex)

        val eventId = "evt-secret-001"
        val ev = dag.createAndRecordLocalEvent(
            groupId = groupId,
            privateKeyBytes = priv,
            eventId = eventId,
            type = "message",
            authorCanonicalOnion = creatorOnion,
            timestamp = 1_700_000_001_000L,
            payloadJson = """{"text":"TopSecretBurnPayload"}"""
        )
        assertNotNull(dag.getEvent(groupId, eventId))
        assertTrue(dag.getEvent(groupId, eventId)!!.payloadJson.contains("TopSecretBurnPayload"))

        dag.scrubEventPayload(groupId, eventId)
        assertNull(dag.getEvent(groupId, eventId))
        // Re-ingesting the same scrubbed event must be rejected/ignored so it cannot resurrect.
        assertFalse(dag.acceptRemoteEvent(ev))
        assertNull(dag.getEvent(groupId, eventId))
    }

    @Test
    fun compactAvatarSyncPayload_fits2500BytePortraitAndPreservesMetadata() {
        val avatarBytes = ByteArray(2_500) { idx -> ((idx * 37) and 0xFF).toByte() }
        val hash16 = MessageDigest.getInstance("SHA-256")
            .digest(avatarBytes)
            .joinToString("") { "%02x".format(it) }
            .take(16)
        val encoded = TorRichChatCodec.encodeProfileSync(
            TorRichChatCodec.ProfileSyncPayload(
                nickname = "Alice Tor",
                avatarStyle = "emerald",
                avatarHash = hash16,
                avatarBytes = avatarBytes
            )
        )
        assertTrue(encoded.toByteArray(Charsets.UTF_8).size <= 8_192)
        val decoded = TorRichChatCodec.parseProfileSync(encoded)
        assertNotNull(decoded)
        assertEquals("Alice Tor", decoded!!.nickname)
        assertEquals("emerald", decoded.avatarStyle)
        assertEquals(hash16, decoded.avatarHash)
        assertArrayEquals(avatarBytes, decoded.avatarBytes)
    }

    @Test
    fun hdAvatarPrefix_survivesSanitizeFileNameAndAcceptsLegacyVariants() {
        val transfer = TorAttachmentTransfer(context)
        val hash16 = "0123456789abcdef"
        val rawMarker = "${OnionContactManager.HD_PROFILE_AVATAR_PREFIX}$hash16"
        val meta = transfer.createMeta(
            transferId = UUID.randomUUID(),
            mimeType = "image/webp",
            totalBytes = 4_096,
            senderPublicKey = senderPubHex,
            fileName = rawMarker
        )
        // Must survive sanitizeFileName unchanged so receiver's isSilentProfileAvatar matches 100% of the time.
        assertEquals(rawMarker, meta.fileName)
        assertTrue(meta.fileName.startsWith(OnionContactManager.HD_PROFILE_AVATAR_PREFIX))

        val contactManager = OnionContactManager.getInstance(context)
        val contactId = "hd-marker-test-${UUID.randomUUID()}"
        val pubHex = "b".repeat(64)
        val onionHost = "c".repeat(56) + ".onion"
        val variants = listOf(
            rawMarker,
            "${OnionContactManager.HD_PROFILE_AVATAR_PREFIX}:$hash16",
            "${OnionContactManager.HD_PROFILE_AVATAR_PREFIX}_$hash16"
        )
        try {
            assertTrue(
                contactManager.addContact(
                    OnionContactManager.OnionContact(
                        id = contactId,
                        nickname = "Bob",
                        onionAddress = "$onionHost:18888",
                        publicKey = pubHex
                    )
                )
            )
            for (marker in variants) {
                val tmp = File(context.cacheDir, "hd_var_${UUID.randomUUID()}.webp")
                val bmp = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
                bmp.eraseColor(0xFF10B981.toInt())
                tmp.outputStream().use {
                    @Suppress("DEPRECATION")
                    bmp.compress(Bitmap.CompressFormat.WEBP, 80, it)
                }
                bmp.recycle()
                assertTrue(
                    "Expected acceptIncomingHdProfilePhoto to accept variant $marker",
                    contactManager.acceptIncomingHdProfilePhoto(contactId, tmp.absolutePath, marker)
                )
                val savedPath = contactManager.getContact(contactId)?.avatarPath
                assertNotNull(savedPath)
                assertTrue(File(savedPath!!).name.startsWith("peer_hd_${contactId}_${hash16.take(8)}"))
            }
        } finally {
            contactManager.removeContact(contactId)
        }
    }

    @Test
    fun onionHostKey_matchesPortedAndPortlessContactsForProfilePhotoUpdate() {
        val contactManager = OnionContactManager.getInstance(context)
        val contactId = "host-match-${UUID.randomUUID()}"
        val onionHost = "dos6r4c6nysgd5upq3aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa.onion"
        val pubHex = "d".repeat(64)
        try {
            assertTrue(
                contactManager.addContact(
                    OnionContactManager.OnionContact(
                        id = contactId,
                        nickname = "BC",
                        onionAddress = "$onionHost:18888",
                        publicKey = pubHex
                    )
                )
            )
            assertEquals(onionHost, OnionContactManager.OnionContact.onionHostKey("$onionHost:18888"))
            assertEquals(onionHost, OnionContactManager.OnionContact.onionHostKey(onionHost))
            assertNotNull(contactManager.getContactByOnion(onionHost))
            assertNotNull(contactManager.getContactByOnion("$onionHost:18888"))

            val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
            bmp.eraseColor(0xFF2563EB.toInt())
            val out = ByteArrayOutputStream()
            @Suppress("DEPRECATION")
            bmp.compress(Bitmap.CompressFormat.WEBP, 70, out)
            bmp.recycle()
            val bytes = out.toByteArray()

            // Updating via portless onion must resolve and update the :18888 contact cleanly.
            assertTrue(
                contactManager.updateContactProfilePhotoByOnion(
                    onionAddress = onionHost,
                    avatarBytes = bytes,
                    avatarHash = "abcdef1234567890",
                    avatarStyle = "tide",
                    nickname = "BC"
                )
            )
            val updated = contactManager.getContact(contactId)
            assertNotNull(updated?.avatarPath)
            assertTrue(File(updated!!.avatarPath!!).exists())
        } finally {
            contactManager.removeContact(contactId)
        }
    }
}
