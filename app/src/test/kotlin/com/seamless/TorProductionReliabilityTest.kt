package com.seamless

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.seamless.android.crypto.AegisTorCrypto
import com.seamless.android.net.CensorshipDetector
import com.seamless.android.net.ChronoDagGroupSync
import com.seamless.android.net.OnionContactManager
import com.seamless.android.net.OnionMessageProtocol
import com.seamless.android.net.OnionMessageQueue
import com.seamless.android.net.PluggableTransportManager
import com.seamless.android.net.TorAttachmentTransfer
import com.seamless.android.net.TorCircuitManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
class TorProductionReliabilityTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun validV3OnionHost(seed: Int): String {
        val alphabet = "abcdefghijklmnopqrstuvwxyz234567"
        return buildString(56) {
            for (i in 0 until 56) {
                append(alphabet[(seed * 7 + i * 3) and 31])
            }
        } + ".onion"
    }

    private fun validHexKey(seed: Int): String =
        "%02x".format(seed and 0xFF).repeat(32)

    private fun tinyPngBytes(): ByteArray {
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(0xFF22AA88.toInt())
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        bmp.recycle()
        return out.toByteArray()
    }

    @Test
    fun socks5Proposal304_classifiesOfflineFatalAndTransientErrors() {
        val offline = TorCircuitManager.TorSocksException.fromReplyCode(0xF0)
        assertTrue("0xF0 must flag peer offline", offline.isPeerOffline)
        assertFalse("0xF0 is not permanently fatal", offline.isFatal)

        for (fatalCode in listOf(0xF1, 0xF4, 0xF5, 0xF6)) {
            val ex = TorCircuitManager.TorSocksException.fromReplyCode(fatalCode)
            assertTrue("0x${fatalCode.toString(16)} must be fatal", ex.isFatal)
            assertFalse("0x${fatalCode.toString(16)} must not be peerOffline", ex.isPeerOffline)
        }

        for (transientCode in listOf(0xF2, 0xF3, 0xF7)) {
            val ex = TorCircuitManager.TorSocksException.fromReplyCode(transientCode)
            assertFalse("0x${transientCode.toString(16)} should be transient (not fatal)", ex.isFatal)
            assertFalse("0x${transientCode.toString(16)} should not be peerOffline", ex.isPeerOffline)
        }
    }

    @Test
    fun pluggableTransport_sanitizesBridgesAndLoadsBundledLines() = runBlocking {
        // Reject control-port / torrc injection characters
        assertNull(PluggableTransportManager.sanitizeBridgeLine("obfs4 1.2.3.4:443\r\nDisableNetwork 0"))
        assertNull(PluggableTransportManager.sanitizeBridgeLine("obfs4 1.2.3.4:443\nControlPort 9051"))
        assertNull(PluggableTransportManager.sanitizeBridgeLine("obfs4 \"1.2.3.4:443\""))
        assertNull(PluggableTransportManager.sanitizeBridgeLine("   "))
        assertNull(PluggableTransportManager.sanitizeBridgeLine("singleTokenWithoutSpace"))

        // Strip duplicate Bridge prefixes cleanly
        val dupInput = "Bridge   bridge  obfs4 192.95.36.142:443 CDF2E852BF539B82BD10E27E9115A31734E378C2 cert=abc iat-mode=0"
        val clean = PluggableTransportManager.sanitizeBridgeLine(dupInput)
        assertEquals(
            "obfs4 192.95.36.142:443 CDF2E852BF539B82BD10E27E9115A31734E378C2 cert=abc iat-mode=0",
            clean
        )
        assertEquals(
            "Bridge obfs4 192.95.36.142:443 CDF2E852BF539B82BD10E27E9115A31734E378C2 cert=abc iat-mode=0",
            PluggableTransportManager.normalizeBridgeLineForControlPort(dupInput)
        )

        // Bundled OBFS4 and SNOWFLAKE configs must be non-empty and free of dead placeholders
        val ptm = PluggableTransportManager.getInstance(context)
        ptm.setCustomBridges(emptyList())
        val obfs4Cfg = ptm.setManualStrategy(CensorshipDetector.TransportStrategy.OBFS4)
        assertTrue("OBFS4 bridges should be populated", obfs4Cfg.bridges.isNotEmpty())
        assertTrue(obfs4Cfg.bridges.all { it.startsWith("obfs4 ") && !it.contains("2001:db8:") })

        val snowflakeCfg = ptm.setManualStrategy(CensorshipDetector.TransportStrategy.SNOWFLAKE)
        assertTrue("Snowflake bridges should be populated", snowflakeCfg.bridges.isNotEmpty())
        assertTrue(snowflakeCfg.bridges.all { it.startsWith("snowflake ") && !it.contains("meek.azureedge.net") })
    }

    @Test
    fun chronoDag_acceptRemoteEventDetailed_and_protectsMembershipEventsFromEviction() {
        val (alicePriv, _) = ChronoDagGroupSync.generateEd25519KeyPair()
        val (malloryPriv, _) = ChronoDagGroupSync.generateEd25519KeyPair()
        val groupId = "grp-${UUID.randomUUID()}"
        val aliceOnion = "${validV3OnionHost(3)}:18888"
        val bobOnion = "${validV3OnionHost(4)}:18888"
        val roster = listOf(aliceOnion to validHexKey(3), bobOnion to validHexKey(4))

        val aliceDag = ChronoDagGroupSync().apply { initializeGroup(groupId, aliceOnion, roster) }
        val bobDag = ChronoDagGroupSync().apply { initializeGroup(groupId, aliceOnion, roster) }

        val memberAddedEv = aliceDag.createAndRecordLocalEvent(
            groupId = groupId,
            privateKeyBytes = alicePriv,
            eventId = "ev-member-add",
            type = "member_added",
            authorCanonicalOnion = aliceOnion,
            timestamp = 1_700_000_000_000L,
            payloadJson = """{"targetOnion":"$bobOnion"}"""
        )
        val adminPromoteEv = aliceDag.createAndRecordLocalEvent(
            groupId = groupId,
            privateKeyBytes = alicePriv,
            eventId = "ev-admin-promote",
            type = "admin_promote",
            authorCanonicalOnion = aliceOnion,
            timestamp = 1_700_000_001_000L,
            payloadJson = """{"targetOnion":"$bobOnion"}"""
        )

        assertEquals(
            ChronoDagGroupSync.DagAcceptStatus.ACCEPTED_NEW,
            bobDag.acceptRemoteEventDetailed(memberAddedEv)
        )
        assertEquals(
            ChronoDagGroupSync.DagAcceptStatus.DUPLICATE,
            bobDag.acceptRemoteEventDetailed(memberAddedEv)
        )
        assertEquals(
            ChronoDagGroupSync.DagAcceptStatus.ACCEPTED_NEW,
            bobDag.acceptRemoteEventDetailed(adminPromoteEv)
        )

        // Tampered payload or wrong signing key must be REJECTED
        assertEquals(
            ChronoDagGroupSync.DagAcceptStatus.REJECTED,
            bobDag.acceptRemoteEventDetailed(memberAddedEv.copy(eventId = "ev-tampered", payloadJson = """{"evil":true}"""))
        )
        val spoofed = ChronoDagGroupSync.signEvent(
            privateKeyBytes = malloryPriv,
            eventId = "ev-spoofed",
            groupId = groupId,
            epoch = 1L,
            lamportClock = 10L,
            parentIds = listOf(adminPromoteEv.eventId),
            type = "member_removed",
            authorOnion = aliceOnion,
            timestamp = 1_700_000_002_000L,
            payloadJson = """{"targetOnion":"$bobOnion"}"""
        )
        assertEquals(
            ChronoDagGroupSync.DagAcceptStatus.REJECTED,
            bobDag.acceptRemoteEventDetailed(spoofed)
        )

        // Flood more than MAX_DAG_EVENTS_PER_GROUP (256) regular chat messages and verify
        // protected membership/admin events survive eviction.
        repeat(ChronoDagGroupSync.MAX_DAG_EVENTS_PER_GROUP + 40) { i ->
            val msgEv = aliceDag.createAndRecordLocalEvent(
                groupId = groupId,
                privateKeyBytes = alicePriv,
                eventId = "ev-msg-$i",
                type = "message",
                authorCanonicalOnion = aliceOnion,
                timestamp = 1_700_000_010_000L + i * 10L,
                payloadJson = """{"messageText":"flood-$i"}"""
            )
            assertEquals(
                ChronoDagGroupSync.DagAcceptStatus.ACCEPTED_NEW,
                bobDag.acceptRemoteEventDetailed(msgEv)
            )
        }
        assertTrue("member_added must survive DAG eviction", bobDag.hasEvent(groupId, memberAddedEv.eventId))
        assertTrue("admin_promote must survive DAG eviction", bobDag.hasEvent(groupId, adminPromoteEv.eventId))
    }

    @Test
    fun replayWindow512_exportsRestoresAndRejectsReplaysAcrossRestarts() {
        val win1 = AegisTorCrypto.ReplayWindow512()
        assertTrue(win1.checkAndMark(1000L))
        assertTrue(win1.checkAndMark(1005L))
        assertTrue(win1.checkAndMark(1002L))
        assertFalse("Duplicate counter must be rejected", win1.checkAndMark(1002L))

        val exported = win1.exportState()
        assertNotNull(exported)

        val win2 = AegisTorCrypto.ReplayWindow512()
        win2.restoreState(exported)
        assertFalse("Restored window must reject previously seen 1000", win2.checkAndMark(1000L))
        assertFalse("Restored window must reject previously seen 1002", win2.checkAndMark(1002L))
        assertFalse("Restored window must reject previously seen 1005", win2.checkAndMark(1005L))
        assertFalse("Counter older than 512 behind max must be rejected", win2.checkAndMark(1005L - 512L))
        assertTrue("Unseen in-window counter 1003 must be accepted", win2.checkAndMark(1003L))
        assertTrue("New higher counter 1006 must be accepted", win2.checkAndMark(1006L))
    }

    @Test
    fun messageQueue_enforcesMonotonicDeliveryTransitions_and_markReadRemovesItem() = runBlocking {
        // Pure transition matrix assertions
        assertTrue(OnionMessageQueue.isAllowedDeliveryTransition(
            OnionMessageProtocol.DeliveryState.PENDING, OnionMessageProtocol.DeliveryState.SENDING
        ))
        assertTrue(OnionMessageQueue.isAllowedDeliveryTransition(
            OnionMessageProtocol.DeliveryState.SENT, OnionMessageProtocol.DeliveryState.SENDING
        ))
        assertTrue(OnionMessageQueue.isAllowedDeliveryTransition(
            OnionMessageProtocol.DeliveryState.SENT, OnionMessageProtocol.DeliveryState.DELIVERED
        ))
        assertTrue(OnionMessageQueue.isAllowedDeliveryTransition(
            OnionMessageProtocol.DeliveryState.DELIVERED, OnionMessageProtocol.DeliveryState.READ
        ))
        assertFalse("READ must never downgrade to DELIVERED", OnionMessageQueue.isAllowedDeliveryTransition(
            OnionMessageProtocol.DeliveryState.READ, OnionMessageProtocol.DeliveryState.DELIVERED
        ))
        assertFalse("READ must never downgrade to FAILED", OnionMessageQueue.isAllowedDeliveryTransition(
            OnionMessageProtocol.DeliveryState.READ, OnionMessageProtocol.DeliveryState.FAILED
        ))
        assertFalse("DELIVERED must never downgrade to SENT", OnionMessageQueue.isAllowedDeliveryTransition(
            OnionMessageProtocol.DeliveryState.DELIVERED, OnionMessageProtocol.DeliveryState.SENT
        ))
        assertFalse("DELIVERED must never downgrade to FAILED", OnionMessageQueue.isAllowedDeliveryTransition(
            OnionMessageProtocol.DeliveryState.DELIVERED, OnionMessageProtocol.DeliveryState.FAILED
        ))

        // Live queue end-to-end check
        val queue = OnionMessageQueue.getInstance(context)
        val peer = "${validV3OnionHost(9)}:18888"
        val frame = OnionMessageProtocol.OnionFrame(
            messageId = UUID.randomUUID(),
            sequence = 1L,
            timestamp = System.currentTimeMillis(),
            frameType = OnionMessageProtocol.FrameType.MESSAGE,
            payload = "hello monotonic".toByteArray()
        )
        val id = queue.enqueue(peer, frame)
        queue.markSending(id)
        queue.markSent(id)
        queue.markRead(id)
        assertNull("markRead must remove completed UI message from active queue", queue.getQueuedMessage(id))
        assertEquals(OnionMessageProtocol.DeliveryState.READ, queue.getDeliveryStatus(id))

        // A late ACK or retry status must never downgrade READ back to DELIVERED/SENT
        queue.markDelivered(id)
        queue.markSent(id)
        assertEquals(OnionMessageProtocol.DeliveryState.READ, queue.getDeliveryStatus(id))
    }

    @Test
    fun attachmentTransfer_resetsBitmapWhenPartMissing_and_detectsIncompleteFinalChunk() {
        val transfer = TorAttachmentTransfer(context)
        val sender = "${validV3OnionHost(12)}:18888"
        val transferId = UUID.randomUUID()
        val messageId = UUID.randomUUID()
        val payloadBytes = ByteArray(10_500) { ((it * 17) and 0xFF).toByte() }
        val meta = transfer.createMeta(
            transferId = transferId,
            mimeType = "application/pdf",
            totalBytes = payloadBytes.size,
            senderPublicKey = validHexKey(12),
            fileName = "report.pdf"
        )
        assertTrue(meta.chunkCount >= 3)
        assertTrue(transfer.beginIncoming(sender, messageId, System.currentTimeMillis(), meta))

        fun sliceFor(index: Int): ByteArray {
            val start = index * meta.chunkSize
            val end = minOf(payloadBytes.size, start + meta.chunkSize)
            return payloadBytes.copyOfRange(start, end)
        }

        // Deliver ONLY the final chunk out of order (chunk 0 and 1 still missing)
        val finalIdx = meta.chunkCount - 1
        val finalPayload = transfer.encodeChunk(transferId, finalIdx, sliceFor(finalIdx))
        val resFinal = transfer.acceptChunk(sender, finalPayload)
        assertTrue(resFinal is TorAttachmentTransfer.ChunkResult.Accepted)
        assertNull((resFinal as TorAttachmentTransfer.ChunkResult.Accepted).completed)

        // C-03 guard must identify that this final chunk belongs to an incomplete transfer
        assertEquals(transferId, transfer.incompleteTransferIdForFinalChunk(sender, finalPayload))

        // Delete the .part file behind the transfer's back (simulating OS cache eviction / stale cleanup),
        // then simulate FILE_META retransmission: beginIncoming must reset stale bitmap instead of keeping dirty bits.
        val attDir = File(context.filesDir, "tor_attachments")
        attDir.listFiles { f -> f.name.endsWith("${transferId}.part") }?.forEach { it.delete() }
        assertTrue(transfer.beginIncoming(sender, messageId, System.currentTimeMillis(), meta))

        // Now deliver ALL chunks cleanly; reassembled bytes must match original payload byte-for-byte
        var completed: TorAttachmentTransfer.CompletedAttachment? = null
        for (i in 0 until meta.chunkCount) {
            val chunk = transfer.encodeChunk(transferId, i, sliceFor(i))
            val r = transfer.acceptChunk(sender, chunk)
            assertTrue("Chunk $i should be accepted", r is TorAttachmentTransfer.ChunkResult.Accepted)
            val c = (r as TorAttachmentTransfer.ChunkResult.Accepted).completed
            if (c != null) completed = c
        }
        assertNotNull("All chunks delivered must produce CompletedAttachment", completed)
        assertEquals(payloadBytes.size, File(completed!!.path).readBytes().size)
        assertTrue(payloadBytes.contentEquals(File(completed.path).readBytes()))
        transfer.completeIncoming(sender, transferId)
        assertNull(
            "Once completed, final chunk must no longer be held back",
            transfer.incompleteTransferIdForFinalChunk(sender, finalPayload)
        )
    }

    @Test
    fun contactProfilePhoto_sanitizesAvatarHash_and_clearsOnNone() {
        val manager = OnionContactManager.getInstance(context)
        val onion = "${validV3OnionHost(19)}:18888"
        val contact = OnionContactManager.OnionContact(
            id = "c-${UUID.randomUUID()}",
            nickname = "Alice",
            onionAddress = onion,
            publicKey = validHexKey(19)
        )
        assertTrue(manager.addContact(contact))
        val png = tinyPngBytes()

        // Path traversal characters in avatarHash must be stripped to hex
        assertTrue(
            manager.updateContactProfilePhoto(
                contactId = contact.id,
                avatarBytes = png,
                avatarHash = "../../deadbeef01234567",
                avatarStyle = "emerald",
                nickname = "Alice"
            )
        )
        val updated = manager.getContact(contact.id)
        assertNotNull(updated)
        val savedPath = updated!!.avatarPath
        assertNotNull(savedPath)
        assertFalse("Saved path must not contain traversal sequence", savedPath!!.contains(".."))
        assertTrue("Saved avatar file must exist", File(savedPath).exists())

        // Sending avatarHash == "none" must clear the avatar cleanly
        assertTrue(
            manager.updateContactProfilePhoto(
                contactId = contact.id,
                avatarBytes = null,
                avatarHash = "none",
                avatarStyle = "emerald",
                nickname = "Alice"
            )
        )
        val cleared = manager.getContact(contact.id)
        assertNotNull(cleared)
        assertTrue("avatarPath should be cleared on hash=none", cleared!!.avatarPath.isNullOrBlank())
        assertFalse("Old avatar file should be deleted on hash=none", File(savedPath).exists())
    }
}
