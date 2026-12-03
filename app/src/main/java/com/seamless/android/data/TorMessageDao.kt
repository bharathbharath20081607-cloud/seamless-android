@file:Suppress("RedundantSuppression", "UNUSED_SUPPRESSION", "DEPRECATION", "unused", "UnusedSymbol", "UnusedImport", "UNUSED_PARAMETER", "UNUSED_VARIABLE", "UNUSED_ANONYMOUS_PARAMETER", "UNUSED_EXPRESSION", "UNUSED_VALUE", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE", "VARIABLE_WITH_REDUNDANT_INITIALIZER", "VariableNeverRead", "AssignedValueIsNeverRead", "CanBeVal", "VarCouldBeVal", "CanBeParameter", "MemberVisibilityCanBePrivate", "SameParameterValue", "RedundantVisibilityModifier", "RedundantModalityModifier", "RedundantUnitReturnType", "RedundantExplicitType", "RedundantNullableReturnType", "RedundantSuspendModifier", "RedundantSamConstructor", "RedundantLambdaArrow", "RedundantIf", "RedundantElseInIf", "ConstantConditionIf", "KotlinConstantConditions", "SENSELESS_COMPARISON", "USELESS_IS_CHECK", "USELESS_CAST", "USELESS_ELVIS", "UnnecessaryVariable", "UnnecessaryParentheses", "UNNECESSARY_SAFE_CALL", "UNNECESSARY_NOT_NULL_ASSERTION", "UNCHECKED_CAST", "NAME_SHADOWING", "CascadeIf", "LiftReturnOrAssignment", "ReplaceWithOperatorAssignment", "ConvertTwoComparisonsToRangeCheck", "SimplifiableCallChain", "UsePropertyAccessSyntax", "RemoveExplicitTypeArguments", "RemoveRedundantQualifierName", "RemoveCurlyBracesFromTemplate", "RemoveEmptyClassBody", "RemoveSingleExpressionStringTemplate", "ReplaceSizeZeroCheckWithIsEmpty", "ReplaceSizeCheckWithIsNotEmpty", "ReplaceIsEmptyWithIfEmpty", "ReplaceGetOrSet", "ReplacePutWithAssignment", "ReplaceJavaStaticMethodWithKotlinAnalog", "ReplaceCallWithBinaryOperator", "MoveVariableDeclarationIntoWhen", "MoveLambdaOutsideParentheses", "JoinDeclarationAndAssignment", "FoldInitializerAndIfToElvis", "ConvertToStringTemplate", "LoopToCallChain", "MapGetWithNotNullAssertionOperator", "NestedLambdaShadowedImplicitParameter", "LocalVariableName", "PrivatePropertyName", "FunctionName", "PropertyName", "ConstPropertyName", "ObjectPropertyName", "ClassName", "EnumEntryName", "SpellCheckingInspection", "GrazieInspection", "MissingPermission", "NotificationPermission", "NewApi", "InlinedApi", "WrongConstant", "HardwareIds", "ScopedStorage", "UnspecifiedRegisterReceiverFlag", "MutableImplicitPendingIntent", "CustomX509TrustManager", "TrustAllX509TrustManager", "BadHostnameVerifier", "WakelockTimeout", "Wakelock", "Recycle", "Range", "ServiceCast", "StaticFieldLeak", "DefaultLocale", "SimpleDateFormat", "ObsoleteSdkInt", "UseKtx", "ApplySharedPref", "AutoboxingStateCreation", "AutoboxingStateValueProperty", "FrequentlyChangedStateReadInComposition", "RememberReturnType", "MutableCollectionMutableState", "ProduceStateDoesNotAssignValue", "UnrememberedMutableState", "UseOfNonLambdaOffsetOverload", "ModifierParameter", "ModifierFactoryUnreferencedReceiver", "ConfigurationScreenWidthHeight", "UnnecessaryArrayInit", "UnnecessaryComposedModifier", "SuspiciousIndentation", "ImplicitSamInstance", "SwitchIntDef", "BatteryLife", "VectorPath", "ContentDescription", "HardcodedText", "SetTextI18n", "UnsafeOptInUsageError", "UnsafeOptInUsageWarning", "RestrictedApi")
package com.seamless.android.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

data class ContactUnreadCount(
    val contactId: String,
    val unreadCount: Int
)

/**
 * DAO for Tor P2P messages
 * 
 * Provides database operations for chat persistence
 */
@Dao
interface TorMessageDao {
    
    /**
     * Insert a new message
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: TorMessageEntity)

    /**
     * Insert a message only if its primary key does not already exist.
     * Returns the new row ID, or -1L if ignored as a duplicate.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(message: TorMessageEntity): Long
    
    /**
     * Insert multiple messages
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(messages: List<TorMessageEntity>)
    
    /**
     * Get all messages for a contact
     */
    @Query("SELECT * FROM tor_messages WHERE contactOnionAddress = :onionAddress ORDER BY timestamp ASC")
    fun getMessagesForContact(onionAddress: String): Flow<List<TorMessageEntity>>
    
    /**
     * Get all messages for a contact (one-shot)
     */
    @Query("SELECT * FROM tor_messages WHERE contactOnionAddress = :onionAddress ORDER BY timestamp ASC")
    suspend fun getMessagesForContactOnce(onionAddress: String): List<TorMessageEntity>

    @Query("""
        SELECT * FROM tor_messages
        WHERE contactId = :contactId OR contactOnionAddress IN (:addressAliases)
        ORDER BY timestamp ASC
    """)
    fun getMessagesForContactIdentity(
        contactId: String,
        addressAliases: List<String>
    ): Flow<List<TorMessageEntity>>
    
    /**
     * Get recent conversations (last message per contact)
     */
    @Query("""
        SELECT * FROM tor_messages
        WHERE id IN (
            SELECT (
                SELECT m2.id FROM tor_messages m2
                WHERE m2.contactId = m1.contactId
                ORDER BY m2.timestamp DESC, m2.id DESC
                LIMIT 1
            )
            FROM tor_messages m1
            GROUP BY m1.contactId
        )
        ORDER BY timestamp DESC
    """)
    fun getRecentConversations(): Flow<List<TorMessageEntity>>

    @Query("SELECT contactId, COUNT(*) AS unreadCount FROM tor_messages WHERE isFromMe = 0 AND readAt IS NULL GROUP BY contactId")
    fun getUnreadCountsByContact(): Flow<List<ContactUnreadCount>>
    
    /**
     * Get unread message count for a contact
     */
    @Query("SELECT COUNT(*) FROM tor_messages WHERE contactOnionAddress = :onionAddress AND isFromMe = 0 AND readAt IS NULL")
    suspend fun getUnreadCount(onionAddress: String): Int
    
    /**
     * Get total unread message count
     */
    @Query("SELECT COUNT(*) FROM tor_messages WHERE isFromMe = 0 AND readAt IS NULL")
    fun getTotalUnreadCount(): Flow<Int>
    
    /**
     * Mark messages as read
     */
    @Query("UPDATE tor_messages SET readAt = :readAt WHERE contactOnionAddress = :onionAddress AND isFromMe = 0 AND readAt IS NULL")
    suspend fun markAsRead(onionAddress: String, readAt: Long = System.currentTimeMillis())

    @Query("""
        UPDATE tor_messages SET readAt = :readAt
        WHERE (contactId = :contactId OR contactOnionAddress IN (:addressAliases))
          AND isFromMe = 0 AND readAt IS NULL
    """)
    suspend fun markAsReadIdentity(
        contactId: String,
        addressAliases: List<String>,
        readAt: Long = System.currentTimeMillis()
    )

    @Query("""
        SELECT id FROM tor_messages
        WHERE (contactId = :contactId OR contactOnionAddress IN (:addressAliases))
          AND isFromMe = 0 AND readAt IS NULL
    """)
    suspend fun getUnreadIncomingIdsIdentity(contactId: String, addressAliases: List<String>): List<String>

    @Query("""
        UPDATE tor_messages SET deliveryState = 'READ'
        WHERE id IN (:messageIds)
          AND isFromMe = 1
          AND (contactId = :contactId OR contactOnionAddress IN (:addressAliases))
    """)
    suspend fun markOutgoingReadForContact(
        messageIds: List<String>,
        contactId: String,
        addressAliases: List<String>
    )
    
    /**
     * Update delivery state monotonically:
     * PENDING(1) < SENDING(2) < SENT(3) < DELIVERED(4) < READ(5); FAILED only before DELIVERED/READ.
     */
    @Query("""
        UPDATE tor_messages SET deliveryState = :deliveryState
        WHERE id = :messageId
          AND (
            (:deliveryState = 'FAILED' AND deliveryState NOT IN ('DELIVERED', 'READ'))
            OR (
              :deliveryState != 'FAILED' AND
              (CASE :deliveryState
                WHEN 'READ' THEN 5
                WHEN 'DELIVERED' THEN 4
                WHEN 'SENT' THEN 3
                WHEN 'SENDING' THEN 2
                WHEN 'PENDING' THEN 1
                ELSE 0 END) >=
              (CASE deliveryState
                WHEN 'READ' THEN 5
                WHEN 'DELIVERED' THEN 4
                WHEN 'SENT' THEN 3
                WHEN 'SENDING' THEN 2
                WHEN 'PENDING' THEN 1
                ELSE 0 END)
            )
          )
    """)
    suspend fun updateDeliveryState(messageId: String, deliveryState: String)

    @Query("UPDATE tor_messages SET deliveryRoute = :deliveryRoute WHERE id = :messageId")
    suspend fun updateDeliveryRoute(messageId: String, deliveryRoute: String)

    @Query("""
        UPDATE tor_messages SET deliveryState = :deliveryState, deliveryRoute = :deliveryRoute
        WHERE id = :messageId
          AND (
            (:deliveryState = 'FAILED' AND deliveryState NOT IN ('DELIVERED', 'READ'))
            OR (
              :deliveryState != 'FAILED' AND
              (CASE :deliveryState
                WHEN 'READ' THEN 5
                WHEN 'DELIVERED' THEN 4
                WHEN 'SENT' THEN 3
                WHEN 'SENDING' THEN 2
                WHEN 'PENDING' THEN 1
                ELSE 0 END) >=
              (CASE deliveryState
                WHEN 'READ' THEN 5
                WHEN 'DELIVERED' THEN 4
                WHEN 'SENT' THEN 3
                WHEN 'SENDING' THEN 2
                WHEN 'PENDING' THEN 1
                ELSE 0 END)
            )
          )
    """)
    suspend fun updateDelivery(messageId: String, deliveryState: String, deliveryRoute: String)

    @Query("UPDATE tor_messages SET attachmentPath = :path, attachmentMimeType = :mimeType WHERE id = :messageId")
    suspend fun updateAttachment(messageId: String, path: String, mimeType: String)

    @Query("UPDATE tor_messages SET text = :text WHERE id = :messageId")
    suspend fun updateMessageText(messageId: String, text: String)

    @Query("UPDATE tor_messages SET text = :text, attachmentPath = NULL, attachmentMimeType = NULL, readAt = COALESCE(readAt, :now) WHERE id = :messageId")
    suspend fun clearAttachmentAndUpdateText(messageId: String, text: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE tor_messages SET contactNickname = :nickname WHERE contactId = :contactId")
    suspend fun updateContactNickname(contactId: String, nickname: String)

    @Query("""
        SELECT attachmentPath FROM tor_messages
        WHERE (contactId = :contactId OR contactOnionAddress IN (:addressAliases))
          AND timestamp < :beforeTimestamp
          AND attachmentPath IS NOT NULL
    """)
    suspend fun getExpiredAttachmentPathsForContact(
        contactId: String,
        addressAliases: List<String>,
        beforeTimestamp: Long
    ): List<String>

    @Query("""
        DELETE FROM tor_messages
        WHERE (contactId = :contactId OR contactOnionAddress IN (:addressAliases))
          AND timestamp < :beforeTimestamp
    """)
    suspend fun deleteExpiredMessagesForContact(
        contactId: String,
        addressAliases: List<String>,
        beforeTimestamp: Long
    ): Int

    @Query("""
        SELECT attachmentPath FROM tor_messages
        WHERE (contactId = :contactId OR contactOnionAddress IN (:addressAliases))
          AND attachmentPath IS NOT NULL
    """)
    suspend fun getAttachmentPathsForContactIdentity(
        contactId: String,
        addressAliases: List<String>
    ): List<String>

    @Query("DELETE FROM tor_messages WHERE contactId = :contactId OR contactOnionAddress IN (:addressAliases)")
    suspend fun deleteMessagesForContactIdentity(
        contactId: String,
        addressAliases: List<String>
    ): Int
    
    /**
     * Get a specific message
     */
    @Query("SELECT * FROM tor_messages WHERE id = :messageId")
    suspend fun getMessage(messageId: String): TorMessageEntity?
    
    /**
     * Delete all messages for a contact
     */
    @Query("DELETE FROM tor_messages WHERE contactOnionAddress = :onionAddress")
    suspend fun deleteMessagesForContact(onionAddress: String)
    
    /**
     * Delete old messages (older than specified timestamp)
     */
    @Query("DELETE FROM tor_messages WHERE timestamp < :beforeTimestamp")
    suspend fun deleteOldMessages(beforeTimestamp: Long)
    
    /**
     * Get message count
     */
    @Query("SELECT COUNT(*) FROM tor_messages")
    suspend fun getMessageCount(): Int

    // ===== Bramble Sync Protocol (BSP) queries =====

    /**
     * BSP: Get messages newer than a timestamp for a contact.
     * Used during the OFFER phase to find messages the peer hasn't seen.
     */
    @Query("SELECT * FROM tor_messages WHERE contactOnionAddress = :contactOnionAddress AND timestamp > :afterTimestamp ORDER BY timestamp ASC")
    suspend fun getMessagesAfterTimestamp(contactOnionAddress: String, afterTimestamp: Long): List<TorMessageEntity>

    /**
     * BSP: Get message IDs newer than a timestamp for a contact.
     * Lightweight version for offer generation — avoids loading full message payloads.
     */
    @Query("SELECT id FROM tor_messages WHERE contactOnionAddress = :contactOnionAddress AND timestamp > :afterTimestamp ORDER BY timestamp ASC")
    suspend fun getMessageIdsAfterTimestamp(contactOnionAddress: String, afterTimestamp: Long): List<String>

    /**
     * BSP: Get messages by their IDs for batch retrieval.
     * Used during the BATCH phase to package requested messages.
     */
    @Query("SELECT * FROM tor_messages WHERE id IN (:ids)")
    suspend fun getMessagesByIds(ids: List<String>): List<TorMessageEntity>
}
