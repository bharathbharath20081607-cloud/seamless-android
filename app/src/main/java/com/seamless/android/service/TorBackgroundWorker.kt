@file:Suppress("RedundantSuppression", "UNUSED_SUPPRESSION", "DEPRECATION", "unused", "UnusedSymbol", "UnusedImport", "UNUSED_PARAMETER", "UNUSED_VARIABLE", "UNUSED_ANONYMOUS_PARAMETER", "UNUSED_EXPRESSION", "UNUSED_VALUE", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE", "VARIABLE_WITH_REDUNDANT_INITIALIZER", "VariableNeverRead", "AssignedValueIsNeverRead", "CanBeVal", "VarCouldBeVal", "CanBeParameter", "MemberVisibilityCanBePrivate", "SameParameterValue", "RedundantVisibilityModifier", "RedundantModalityModifier", "RedundantUnitReturnType", "RedundantExplicitType", "RedundantNullableReturnType", "RedundantSuspendModifier", "RedundantSamConstructor", "RedundantLambdaArrow", "RedundantIf", "RedundantElseInIf", "ConstantConditionIf", "KotlinConstantConditions", "SENSELESS_COMPARISON", "USELESS_IS_CHECK", "USELESS_CAST", "USELESS_ELVIS", "UnnecessaryVariable", "UnnecessaryParentheses", "UNNECESSARY_SAFE_CALL", "UNNECESSARY_NOT_NULL_ASSERTION", "UNCHECKED_CAST", "NAME_SHADOWING", "CascadeIf", "LiftReturnOrAssignment", "ReplaceWithOperatorAssignment", "ConvertTwoComparisonsToRangeCheck", "SimplifiableCallChain", "UsePropertyAccessSyntax", "RemoveExplicitTypeArguments", "RemoveRedundantQualifierName", "RemoveCurlyBracesFromTemplate", "RemoveEmptyClassBody", "RemoveSingleExpressionStringTemplate", "ReplaceSizeZeroCheckWithIsEmpty", "ReplaceSizeCheckWithIsNotEmpty", "ReplaceIsEmptyWithIfEmpty", "ReplaceGetOrSet", "ReplacePutWithAssignment", "ReplaceJavaStaticMethodWithKotlinAnalog", "ReplaceCallWithBinaryOperator", "MoveVariableDeclarationIntoWhen", "MoveLambdaOutsideParentheses", "JoinDeclarationAndAssignment", "FoldInitializerAndIfToElvis", "ConvertToStringTemplate", "LoopToCallChain", "MapGetWithNotNullAssertionOperator", "NestedLambdaShadowedImplicitParameter", "LocalVariableName", "PrivatePropertyName", "FunctionName", "PropertyName", "ConstPropertyName", "ObjectPropertyName", "ClassName", "EnumEntryName", "SpellCheckingInspection", "GrazieInspection", "MissingPermission", "NotificationPermission", "NewApi", "InlinedApi", "WrongConstant", "HardwareIds", "ScopedStorage", "UnspecifiedRegisterReceiverFlag", "MutableImplicitPendingIntent", "CustomX509TrustManager", "TrustAllX509TrustManager", "BadHostnameVerifier", "WakelockTimeout", "Wakelock", "Recycle", "Range", "ServiceCast", "StaticFieldLeak", "DefaultLocale", "SimpleDateFormat", "ObsoleteSdkInt", "UseKtx", "ApplySharedPref", "AutoboxingStateCreation", "AutoboxingStateValueProperty", "FrequentlyChangedStateReadInComposition", "RememberReturnType", "MutableCollectionMutableState", "ProduceStateDoesNotAssignValue", "UnrememberedMutableState", "UseOfNonLambdaOffsetOverload", "ModifierParameter", "ModifierFactoryUnreferencedReceiver", "ConfigurationScreenWidthHeight", "UnnecessaryArrayInit", "UnnecessaryComposedModifier", "SuspiciousIndentation", "ImplicitSamInstance", "SwitchIntDef", "BatteryLife", "VectorPath", "ContentDescription", "HardcodedText", "SetTextI18n", "UnsafeOptInUsageError", "UnsafeOptInUsageWarning", "RestrictedApi")
package com.seamless.android.service

import android.content.Context
import android.util.Log
import androidx.work.*
import com.seamless.android.net.MailboxClient
import com.seamless.android.net.OnionMessageQueue
import com.seamless.android.net.TorMessagingService
import com.seamless.android.net.TorMode
import com.seamless.android.net.TorPreferenceManager
import com.seamless.android.ui.privacy.PrivacyPreferenceManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * TorBackgroundWorker - Essential for a mature, production-ready P2P app.
 * 
 * Works like Briar/Cwtch to bypass Android Doze mode and battery optimizations.
 * Periodically wakes the device, starts the Tor daemon, flushes the offline
 * message queue, polls registered mailboxes for offline messages, and listens
 * for incoming messages for a few minutes before sleeping.
 */
class TorBackgroundWorker(
    private val appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    companion object {
        private const val TAG = "TorBackgroundWorker"
        const val WORK_NAME = "TorBackgroundSync"
        private const val EXPEDITED_WORK_NAME = "TorExpeditedFlush"

        /**
         * Schedules the periodic Tor background sync.
         * Runs approximately every 15 minutes (Android minimum limit) when network is connected.
         */
        fun schedule(context: Context) {
            TorPreferenceManager.init(context.applicationContext)
            if (TorPreferenceManager.get(context.applicationContext) != TorMode.ON) {
                cancel(context)
                return
            }
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<TorBackgroundWorker>(
                15, TimeUnit.MINUTES,
                5, TimeUnit.MINUTES // Flex interval
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
            Log.i(TAG, "Scheduled PeriodicWorkRequest for Tor background sync")
        }

        /**
         * Enqueues an immediate expedited one-shot sync when background FGS start is deferred
         * by Android 12–16 (e.g., direct reply from notification during Doze).
         */
        fun enqueueExpeditedNow(context: Context) {
            TorPreferenceManager.init(context.applicationContext)
            if (TorPreferenceManager.get(context.applicationContext) != TorMode.ON) return
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val req = OneTimeWorkRequestBuilder<TorBackgroundWorker>()
                .setConstraints(constraints)
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                EXPEDITED_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                req
            )
            Log.i(TAG, "Enqueued expedited OneTimeWorkRequest for immediate Tor sync")
        }

        fun cancel(context: Context) {
            val wm = WorkManager.getInstance(context)
            wm.cancelUniqueWork(WORK_NAME)
            wm.cancelUniqueWork(EXPEDITED_WORK_NAME)
            Log.i(TAG, "Cancelled TorBackgroundWorker unique work")
        }
    }

    override suspend fun doWork(): Result {
        // Initialize preferences before checking TorMode / Strict Tor Mode
        TorPreferenceManager.init(appContext)
        PrivacyPreferenceManager.init(appContext)
        if (TorPreferenceManager.get(appContext) != TorMode.ON) {
            Log.i(TAG, "TorMode is OFF — skipping background sync and cancelling periodic work")
            cancel(appContext)
            return Result.success()
        }

        Log.i(TAG, "⏰ Waking up for resilient Tor background sync...")
        val messagingService = TorMessagingService.getInstance(appContext)
        var startedHere = false

        return try {
            val queue = OnionMessageQueue.getInstance(appContext)
            val mailboxClient = MailboxClient.getInstance(appContext)

            val pending = queue.getAllPendingMessages()
            Log.d(TAG, "Found ${pending.values.sumOf { it.size }} pending messages to flush over Tor.")

            // Start the TorMessagingService (includes mailbox polling)
            startedHere = true
            messagingService.start()

            // Wait up to 90s for Tor + messaging stack to reach RUNNING, then flush & poll immediately
            val bootstrapDeadlineMs = System.currentTimeMillis() + 90_000L
            while (System.currentTimeMillis() < bootstrapDeadlineMs) {
                if (messagingService.serviceState.value == TorMessagingService.ServiceState.RUNNING) {
                    break
                }
                delay(5_000L)
            }

            if (messagingService.serviceState.value == TorMessagingService.ServiceState.RUNNING) {
                messagingService.onNetworkRestored()
            } else {
                Log.w(TAG, "⏳ Tor did not reach RUNNING within 90s (state=${messagingService.serviceState.value})")
            }

            // Listen for inbound replies/receipts (longer window if queue still has pending items)
            val remainingAfterReady = queue.getAllPendingMessages().values.sumOf { it.size }
            val listenMs = if (remainingAfterReady > 0) 90_000L else 45_000L
            Log.i(TAG, "⏳ Listening ${listenMs / 1000}s for Tor P2P sync/replies (pending=$remainingAfterReady)...")
            delay(listenMs)

            // Force a final mailbox poll before sleeping
            if (mailboxClient.isInitialized() && mailboxClient.getMailboxes().isNotEmpty()) {
                Log.i(TAG, "📬 Final mailbox poll before sleep...")
                try {
                    val fetched = mailboxClient.pollAllMailboxes()
                    Log.i(TAG, "📬 Fetched ${fetched.size} offline messages from mailboxes")
                } catch (e: Exception) {
                    Log.w(TAG, "Mailbox poll failed: ${e.message}")
                }
            }

            Result.success()
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "❌ Background sync failed: ${e.message}")
            Result.retry()
        } finally {
            if (startedHere) {
                withContext(NonCancellable) {
                    val isForegroundServiceRunning = TorForegroundService.isRunning(appContext)
                    if (!isForegroundServiceRunning) {
                        runCatching { messagingService.stop() }
                        Log.i(TAG, "✅ Background sync complete — messaging service stopped (no foreground service).")
                    } else {
                        Log.i(TAG, "✅ Background sync complete — messaging service kept alive (foreground service active).")
                    }
                }
            }
        }
    }
}
