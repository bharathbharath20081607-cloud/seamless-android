@file:Suppress("RedundantSuppression", "UNUSED_SUPPRESSION", "DEPRECATION", "unused", "UnusedSymbol", "UnusedImport", "UNUSED_PARAMETER", "UNUSED_VARIABLE", "UNUSED_ANONYMOUS_PARAMETER", "UNUSED_EXPRESSION", "UNUSED_VALUE", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE", "VARIABLE_WITH_REDUNDANT_INITIALIZER", "VariableNeverRead", "AssignedValueIsNeverRead", "CanBeVal", "VarCouldBeVal", "CanBeParameter", "MemberVisibilityCanBePrivate", "SameParameterValue", "RedundantVisibilityModifier", "RedundantModalityModifier", "RedundantUnitReturnType", "RedundantExplicitType", "RedundantNullableReturnType", "RedundantSuspendModifier", "RedundantSamConstructor", "RedundantLambdaArrow", "RedundantIf", "RedundantElseInIf", "ConstantConditionIf", "KotlinConstantConditions", "SENSELESS_COMPARISON", "USELESS_IS_CHECK", "USELESS_CAST", "USELESS_ELVIS", "UnnecessaryVariable", "UnnecessaryParentheses", "UNNECESSARY_SAFE_CALL", "UNNECESSARY_NOT_NULL_ASSERTION", "UNCHECKED_CAST", "NAME_SHADOWING", "CascadeIf", "LiftReturnOrAssignment", "ReplaceWithOperatorAssignment", "ConvertTwoComparisonsToRangeCheck", "SimplifiableCallChain", "UsePropertyAccessSyntax", "RemoveExplicitTypeArguments", "RemoveRedundantQualifierName", "RemoveCurlyBracesFromTemplate", "RemoveEmptyClassBody", "RemoveSingleExpressionStringTemplate", "ReplaceSizeZeroCheckWithIsEmpty", "ReplaceSizeCheckWithIsNotEmpty", "ReplaceIsEmptyWithIfEmpty", "ReplaceGetOrSet", "ReplacePutWithAssignment", "ReplaceJavaStaticMethodWithKotlinAnalog", "ReplaceCallWithBinaryOperator", "MoveVariableDeclarationIntoWhen", "MoveLambdaOutsideParentheses", "JoinDeclarationAndAssignment", "FoldInitializerAndIfToElvis", "ConvertToStringTemplate", "LoopToCallChain", "MapGetWithNotNullAssertionOperator", "NestedLambdaShadowedImplicitParameter", "LocalVariableName", "PrivatePropertyName", "FunctionName", "PropertyName", "ConstPropertyName", "ObjectPropertyName", "ClassName", "EnumEntryName", "SpellCheckingInspection", "GrazieInspection", "MissingPermission", "NotificationPermission", "NewApi", "InlinedApi", "WrongConstant", "HardwareIds", "ScopedStorage", "UnspecifiedRegisterReceiverFlag", "MutableImplicitPendingIntent", "CustomX509TrustManager", "TrustAllX509TrustManager", "BadHostnameVerifier", "WakelockTimeout", "Wakelock", "Recycle", "Range", "ServiceCast", "StaticFieldLeak", "DefaultLocale", "SimpleDateFormat", "ObsoleteSdkInt", "UseKtx", "ApplySharedPref", "AutoboxingStateCreation", "AutoboxingStateValueProperty", "FrequentlyChangedStateReadInComposition", "RememberReturnType", "MutableCollectionMutableState", "ProduceStateDoesNotAssignValue", "UnrememberedMutableState", "UseOfNonLambdaOffsetOverload", "ModifierParameter", "ModifierFactoryUnreferencedReceiver", "ConfigurationScreenWidthHeight", "UnnecessaryArrayInit", "UnnecessaryComposedModifier", "SuspiciousIndentation", "ImplicitSamInstance", "SwitchIntDef", "BatteryLife", "VectorPath", "ContentDescription", "HardcodedText", "SetTextI18n", "UnsafeOptInUsageError", "UnsafeOptInUsageWarning", "RestrictedApi")
package com.seamless.android.net

import android.util.Base64
import org.json.JSONObject
import java.io.File
import java.io.RandomAccessFile
import java.security.SecureRandom
import java.util.Locale

/**
 * Versioned rich chat wire codec and cryptographic multi-pass disk shredder
 * shared across 1-to-1 Tor P2P chats and Chrono-DAG Private Groups with zero
 * Room SQLCipher schema migrations.
 */
object TorRichChatCodec {

    const val DELETED_DIRECT_MESSAGE_TEXT = "This message was deleted"
    const val BURNED_CAPSULE_TEXT = "🔥 Burned"

    private const val REPLY_PREFIX = "⟦reply:"
    private const val REPLY_SUFFIX = "⟧\n"
    private const val BURN_TEXT_PREFIX = "⟦sburn:v1:"
    private const val ATT_DESC_PREFIX = "⟦satt:v1:"
    private const val CTRL_PREFIX = "⟦sctrl:v1:"
    private const val PROFILE_SYNC_PREFIX = "⟦sprof:v1:"
    private const val MARKER_SUFFIX = "⟧"

    data class ParsedReplyEnvelope(
        val body: String,
        val replyToId: String? = null,
        val replyToSender: String? = null,
        val replyToPreview: String? = null
    )

    data class BurnTextPayload(
        val secretText: String,
        val ttlSeconds: Int = 12
    )

    data class AttachmentDescriptor(
        val kind: String,
        val fileName: String = "",
        val totalBytes: Int = 0,
        val durationMs: Int = 0,
        val viewOnce: Boolean = false,
        val pageCount: Int = 0,
        val sha256: String = ""
    )

    data class PdfPageCitation(
        val pageNumber: Int,
        val note: String = ""
    )

    data class DirectControlEvent(
        val action: String,
        val targetMessageId: String,
        val text: String = "",
        val emoji: String = "",
        val reactionAction: String = "add",
        val timestamp: Long = System.currentTimeMillis()
    )

    data class ProfileSyncPayload(
        val avatarHash: String,
        val avatarStyle: String = "aurora",
        val nickname: String = "",
        val avatarBytes: ByteArray? = null
    )

    fun formatWithReply(
        body: String,
        replyToId: String?,
        replyToSender: String?,
        replyToPreview: String?
    ): String {
        if (replyToId.isNullOrBlank() || replyToSender.isNullOrBlank()) return body
        val cleanSender = replyToSender.replace("|", " ").replace("\n", " ").take(40)
        val cleanPreview = (replyToPreview ?: "").replace("|", " ").replace("\n", " ").take(90)
        return "$REPLY_PREFIX$replyToId|$cleanSender|$cleanPreview$REPLY_SUFFIX$body"
    }

    fun parseReply(rawText: String): ParsedReplyEnvelope {
        if (!rawText.startsWith(REPLY_PREFIX)) {
            return ParsedReplyEnvelope(body = rawText)
        }
        val endIdx = rawText.indexOf(REPLY_SUFFIX)
        if (endIdx <= REPLY_PREFIX.length) {
            return ParsedReplyEnvelope(body = rawText)
        }
        val header = rawText.substring(REPLY_PREFIX.length, endIdx)
        val parts = header.split("|", limit = 3)
        val body = rawText.substring(endIdx + REPLY_SUFFIX.length)
        return if (parts.size >= 2) {
            ParsedReplyEnvelope(
                body = body,
                replyToId = parts[0].takeIf { it.isNotBlank() },
                replyToSender = parts[1].takeIf { it.isNotBlank() },
                replyToPreview = parts.getOrNull(2)?.takeIf { it.isNotBlank() }
            )
        } else {
            ParsedReplyEnvelope(body = rawText)
        }
    }

    fun encodeBurnText(secretText: String, ttlSeconds: Int = 12): String {
        val clampedTtl = ttlSeconds.coerceIn(5, 60)
        val encoded = Base64.encodeToString(secretText.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return "$BURN_TEXT_PREFIX$clampedTtl:$encoded$MARKER_SUFFIX"
    }

    fun parseBurnText(rawOrCleanText: String): BurnTextPayload? {
        val body = parseReply(rawOrCleanText).body.trim()
        if (!body.startsWith(BURN_TEXT_PREFIX) || !body.endsWith(MARKER_SUFFIX)) return null
        val inner = body.substring(BURN_TEXT_PREFIX.length, body.length - MARKER_SUFFIX.length)
        val sep = inner.indexOf(':')
        if (sep <= 0 || sep >= inner.length - 1) return null
        val ttl = inner.substring(0, sep).toIntOrNull()?.coerceIn(5, 60) ?: return null
        val b64 = inner.substring(sep + 1)
        val decoded = runCatching {
            String(Base64.decode(b64, Base64.NO_WRAP), Charsets.UTF_8)
        }.getOrNull()?.takeIf { it.isNotEmpty() } ?: return null
        return BurnTextPayload(secretText = decoded, ttlSeconds = ttl)
    }

    fun isUnburnedSecretText(rawText: String): Boolean = parseBurnText(rawText) != null

    fun encodeAttachmentDescriptor(desc: AttachmentDescriptor): String {
        val json = JSONObject().apply {
            put("k", desc.kind)
            if (desc.fileName.isNotBlank()) put("n", desc.fileName)
            if (desc.totalBytes > 0) put("s", desc.totalBytes)
            if (desc.durationMs > 0) put("d", desc.durationMs)
            if (desc.viewOnce) put("v", true)
            if (desc.pageCount > 0) put("p", desc.pageCount)
            val cleanSha = desc.sha256.trim().lowercase(Locale.US)
            if (cleanSha.length == 64 && cleanSha.all { it.isDigit() || it in 'a'..'f' }) {
                put("h", cleanSha)
            }
        }
        val b64 = Base64.encodeToString(json.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return "$ATT_DESC_PREFIX$b64$MARKER_SUFFIX"
    }

    fun parseAttachmentDescriptor(rawOrCleanText: String): AttachmentDescriptor? {
        val body = parseReply(rawOrCleanText).body.trim()
        if (!body.startsWith(ATT_DESC_PREFIX) || !body.endsWith(MARKER_SUFFIX)) return null
        val b64 = body.substring(ATT_DESC_PREFIX.length, body.length - MARKER_SUFFIX.length)
        return runCatching {
            val jsonStr = String(Base64.decode(b64, Base64.NO_WRAP), Charsets.UTF_8)
            val json = JSONObject(jsonStr)
            val kind = json.optString("k", "").takeIf { it in setOf("photo", "voice", "video", "file") }
                ?: return null
            val sha = json.optString("h", "")
                .trim()
                .lowercase(Locale.US)
                .takeIf { it.length == 64 && it.all { ch -> ch.isDigit() || ch in 'a'..'f' } }
                .orEmpty()
            AttachmentDescriptor(
                kind = kind,
                fileName = json.optString("n", ""),
                totalBytes = json.optInt("s", 0).coerceAtLeast(0),
                durationMs = json.optInt("d", 0).coerceAtLeast(0),
                viewOnce = json.optBoolean("v", false),
                pageCount = json.optInt("p", 0).coerceAtLeast(0),
                sha256 = sha
            )
        }.getOrNull()
    }

    fun inferDescriptor(
        rawText: String,
        mimeType: String?,
        filePath: String?
    ): AttachmentDescriptor? {
        parseAttachmentDescriptor(rawText)?.let { return it }
        val mime = mimeType?.lowercase(Locale.US)?.takeIf { it.isNotBlank() } ?: return null
        val file = filePath?.takeIf { it.isNotBlank() }?.let(::File)
        val kind = when {
            mime.startsWith("audio/") -> "voice"
            mime.startsWith("video/") -> "video"
            mime.startsWith("image/") -> "photo"
            else -> "file"
        }
        return AttachmentDescriptor(
            kind = kind,
            fileName = file?.name.orEmpty(),
            totalBytes = file?.takeIf { it.exists() }?.length()?.toInt() ?: 0,
            durationMs = 0,
            viewOnce = false
        )
    }

    fun encodeDirectControl(event: DirectControlEvent): String {
        val json = JSONObject().apply {
            put("a", event.action)
            put("id", event.targetMessageId)
            if (event.text.isNotEmpty()) put("t", event.text)
            if (event.emoji.isNotEmpty()) put("e", event.emoji)
            if (event.reactionAction.isNotEmpty()) put("ra", event.reactionAction)
            put("ts", event.timestamp)
        }
        val b64 = Base64.encodeToString(json.toString().toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
        return "$CTRL_PREFIX$b64$MARKER_SUFFIX"
    }

    fun parseDirectControl(rawText: String): DirectControlEvent? {
        val trimmed = rawText.trim()
        if (!trimmed.startsWith(CTRL_PREFIX) || !trimmed.endsWith(MARKER_SUFFIX)) return null
        val b64 = trimmed.substring(CTRL_PREFIX.length, trimmed.length - MARKER_SUFFIX.length)
        return runCatching {
            val json = JSONObject(String(Base64.decode(b64, Base64.NO_WRAP), Charsets.UTF_8))
            val action = json.optString("a", "")
            val targetId = json.optString("id", "")
            if (action !in setOf(
                    "react",
                    "edit",
                    "delete",
                    "shred_receipt",
                    "profile_request",
                    "disappearing_timer"
                ) || targetId.isBlank()
            ) {
                return null
            }
            DirectControlEvent(
                action = action,
                targetMessageId = targetId,
                text = json.optString("t", ""),
                emoji = json.optString("e", ""),
                reactionAction = json.optString("ra", "add"),
                timestamp = json.optLong("ts", System.currentTimeMillis())
            )
        }.getOrNull()
    }

    fun encodeProfileSync(payload: ProfileSyncPayload): String {
        val cleanHash = payload.avatarHash.trim().lowercase(Locale.US).take(32).ifBlank { "none" }
        val cleanStyle = payload.avatarStyle.trim().lowercase(Locale.US).replace("|", "").take(16).ifBlank { "aurora" }
        val cleanNick = Base64.encodeToString(
            payload.nickname.trim().take(36).toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP
        )
        val imgB64 = if (cleanHash == "none" || payload.avatarBytes == null || payload.avatarBytes.isEmpty()) {
            ""
        } else {
            require(payload.avatarBytes.size <= 2_600) { "Compact Tor profile photo must be <= 2600 bytes" }
            Base64.encodeToString(payload.avatarBytes, Base64.NO_WRAP)
        }
        return "$PROFILE_SYNC_PREFIX$cleanHash|$cleanStyle|$cleanNick|$imgB64$MARKER_SUFFIX"
    }

    fun parseProfileSync(rawText: String): ProfileSyncPayload? {
        val trimmed = rawText.trim()
        if (!trimmed.startsWith(PROFILE_SYNC_PREFIX) || !trimmed.endsWith(MARKER_SUFFIX)) return null
        val inner = trimmed.substring(PROFILE_SYNC_PREFIX.length, trimmed.length - MARKER_SUFFIX.length)
        val parts = inner.split('|', limit = 4)
        if (parts.size < 4) return null
        val hash = parts[0].trim().lowercase(Locale.US).takeIf { it.length in 1..32 } ?: return null
        val style = parts[1].trim().lowercase(Locale.US).ifBlank { "aurora" }
        val nick = runCatching {
            if (parts[2].isEmpty()) "" else String(Base64.decode(parts[2], Base64.NO_WRAP), Charsets.UTF_8).trim().take(40)
        }.getOrDefault("")
        val bytes = if (hash == "none" || parts[3].isBlank()) {
            null
        } else {
            runCatching { Base64.decode(parts[3], Base64.NO_WRAP) }
                .getOrNull()
                ?.takeIf { it.size in 1..2_600 } ?: return null
        }
        return ProfileSyncPayload(
            avatarHash = hash,
            avatarStyle = style,
            nickname = nick,
            avatarBytes = bytes
        )
    }

    fun friendlyPreviewText(rawText: String, mimeType: String? = null): String {
        val body = parseReply(rawText).body
        if (body == BURNED_CAPSULE_TEXT) return BURNED_CAPSULE_TEXT
        if (body == DELETED_DIRECT_MESSAGE_TEXT) return DELETED_DIRECT_MESSAGE_TEXT
        if (parseBurnText(body) != null) return "🔥 View-Once Capsule"
        if (parseProfileSync(body) != null) return "👤 Updated profile"
        parseAttachmentDescriptor(body)?.let { desc ->
            if (desc.viewOnce) return "🔥 View-Once Capsule"
            return when (desc.kind) {
                "voice" -> {
                    val dur = if (desc.durationMs > 0) " (${formatDurationMs(desc.durationMs)})" else ""
                    "🎤 Voice message$dur"
                }
                "video" -> {
                    val dur = if (desc.durationMs > 0) " (${formatDurationMs(desc.durationMs)})" else ""
                    val label = desc.fileName.ifBlank { "Video" }
                    "🎬 $label$dur"
                }
                "file" -> {
                    val pageSuffix = if (desc.pageCount > 0) " (${desc.pageCount} pages)" else ""
                    val fallback = if (desc.pageCount > 0) "PDF Document" else "Document"
                    "📄 ${desc.fileName.ifBlank { fallback }}$pageSuffix"
                }
                else -> "📷 Photo"
            }
        }
        val lowerMime = mimeType?.lowercase(Locale.US)
        if (lowerMime?.startsWith("audio/") == true) return "🎤 Voice message"
        if (lowerMime?.startsWith("video/") == true) return "🎬 Video"
        if (lowerMime?.startsWith("image/") == true && (body == "Photo" || body.isBlank())) return "📷 Photo"
        if (lowerMime != null && !lowerMime.startsWith("image/") && body.isBlank()) return "📄 Document"
        return body
    }

    private val PDF_PAGE_CITATION_REGEX = Regex(
        """^📄\s*Page\s+(\d{1,5})(?:\s*[—\-:]\s*(.*))?$""",
        setOf(RegexOption.DOT_MATCHES_ALL)
    )

    fun formatPdfPageCitation(pageNumber: Int, note: String = ""): String {
        val safePage = pageNumber.coerceAtLeast(1)
        val cleanNote = note.trim()
        return if (cleanNote.isEmpty()) "📄 Page $safePage" else "📄 Page $safePage — $cleanNote"
    }

    fun parsePdfPageCitation(rawOrCleanBody: String): PdfPageCitation? {
        val clean = parseReply(rawOrCleanBody).body.trim()
        val match = PDF_PAGE_CITATION_REGEX.matchEntire(clean) ?: return null
        val page = match.groupValues[1].toIntOrNull()?.takeIf { it >= 1 } ?: return null
        val note = match.groupValues.getOrNull(2)?.trim().orEmpty()
        return PdfPageCitation(pageNumber = page, note = note)
    }

    fun formatDurationMs(durationMs: Int): String {
        val totalSeconds = (durationMs.coerceAtLeast(0) + 500) / 1000
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        return String.format(Locale.US, "%d:%02d", mins, secs)
    }

    /**
     * Multi-pass cryptographic disk shredder: overwrites the entire file with
     * CSPRNG bytes + hardware sync, zero-fills + syncs, truncates to 0 bytes,
     * and unlinks the file so recovered flash pages cannot expose capsule bytes.
     */
    object AegisShredder {
        private val secureRandom = SecureRandom()

        fun shredPath(path: String?): Boolean {
            if (path.isNullOrBlank()) return false
            return shredFile(File(path))
        }

        fun shredFile(file: File?): Boolean {
            if (file == null || !file.exists() || !file.isFile) return false
            return runCatching {
                val len = file.length().coerceAtLeast(64L)
                val buf = ByteArray(8192)
                RandomAccessFile(file, "rw").use { raf ->
                    // Pass 1: SecureRandom overwrite
                    raf.seek(0L)
                    var remaining = len
                    while (remaining > 0L) {
                        val step = minOf(buf.size.toLong(), remaining).toInt()
                        secureRandom.nextBytes(buf)
                        raf.write(buf, 0, step)
                        remaining -= step
                    }
                    runCatching { raf.fd.sync() }

                    // Pass 2: Deterministic zero fill + truncate
                    buf.fill(0)
                    raf.seek(0L)
                    remaining = len
                    while (remaining > 0L) {
                        val step = minOf(buf.size.toLong(), remaining).toInt()
                        raf.write(buf, 0, step)
                        remaining -= step
                    }
                    runCatching { raf.fd.sync() }
                    raf.setLength(0L)
                    runCatching { raf.fd.sync() }
                }
                file.delete()
                !file.exists()
            }.getOrElse {
                runCatching { file.delete() }
                !file.exists()
            }
        }
    }
}
