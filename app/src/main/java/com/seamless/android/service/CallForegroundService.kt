package com.seamless.android.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import com.seamless.android.MainActivity
import com.seamless.android.R
import com.seamless.android.call.CallSessionInfo
import com.seamless.android.call.CallState
import com.seamless.android.call.CallTransportMode
import com.seamless.android.call.GroupCallManager
import com.seamless.android.call.GroupCallSessionInfo
import com.seamless.android.call.GroupCallState
import com.seamless.android.call.SeamlessCallManager
import com.seamless.android.receiver.CallNotificationActionReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Android 14-16 compliant foreground service for both 1-to-1 and Group P2P + Tor voice/video calls.
 */
class CallForegroundService : Service() {

    companion object {
        private const val TAG = "CallForegroundService"
        private const val CHANNEL_ID = "seamless_voice_call_channel"
        private const val NOTIFICATION_ID = 8842
        private const val WAKELOCK_RENEW_INTERVAL_MS = 45 * 60 * 1000L

        const val ACTION_START_OR_UPDATE = "com.seamless.android.call.ACTION_START_OR_UPDATE"
        const val ACTION_ACCEPT_CALL = "com.seamless.android.call.ACTION_ACCEPT_CALL"
        const val ACTION_DECLINE_CALL = "com.seamless.android.call.ACTION_DECLINE_CALL"
        const val ACTION_END_CALL = "com.seamless.android.call.ACTION_END_CALL"
        const val EXTRA_CALL_ACTION = "com.seamless.android.call.EXTRA_CALL_ACTION"

        fun ensureChannels(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Encrypted Voice & Video Calls",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "P2P and Tor Onion encrypted voice and video calls"
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }

        private fun postFallbackIncomingNotification(context: Context) {
            ensureChannels(context)
            val callManager = SeamlessCallManager.getInstance(context)
            val groupManager = GroupCallManager.getInstance(context)
            val group = groupManager.sessionFlow.value
            val single = callManager.sessionFlow.value
            val notif = when {
                group != null && group.state == GroupCallState.INCOMING_RINGING ->
                    buildGroupNotificationStatic(context, group)
                single != null && single.state == CallState.INCOMING_RINGING ->
                    buildSingleNotificationStatic(context, single)
                else -> return
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, notif)
        }

        private fun buildGroupNotificationStatic(context: Context, session: GroupCallSessionInfo): Notification {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val title = session.groupName.ifBlank { "Group Call" }
            val count = session.participants.size.coerceAtLeast(1)
            val subtitle = when (session.state) {
                GroupCallState.INCOMING_RINGING -> session.statusMessage.ifBlank { "Incoming Encrypted Group Call" }
                GroupCallState.JOINING -> "Joining encrypted group room..."
                GroupCallState.ACTIVE -> "$count in call · ${if (session.forceTorOnly) "Tor Only" else "Encrypted"}${if (session.isMuted) " • Muted" else ""}"
                GroupCallState.ENDED -> session.statusMessage.ifBlank { "Group call ended" }
                else -> "End-to-End Encrypted Group Call"
            }
            val callerPerson = Person.Builder().setName(title).setImportant(true).build()
            val isVideo = session.isLocalVideoEnabled || session.participants.any { it.isVideoEnabled }
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(subtitle)
                .setContentIntent(contentPendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(session.state != GroupCallState.INCOMING_RINGING)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

            if (session.state == GroupCallState.ACTIVE && session.connectedAtMs != null) {
                builder.setUsesChronometer(true)
                builder.setWhen(session.connectedAtMs)
            }
            if (session.state == GroupCallState.INCOMING_RINGING) {
                builder.setPriority(NotificationCompat.PRIORITY_MAX)
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val canFsi = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || nm.canUseFullScreenIntent()
                if (canFsi) builder.setFullScreenIntent(contentPendingIntent, true)
                val acceptPi = PendingIntent.getActivity(
                    context,
                    11,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_CALL_ACTION, ACTION_ACCEPT_CALL)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val declinePi = PendingIntent.getBroadcast(
                    context,
                    12,
                    Intent(context, CallNotificationActionReceiver::class.java).apply { action = ACTION_DECLINE_CALL },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.setStyle(NotificationCompat.CallStyle.forIncomingCall(callerPerson, declinePi, acceptPi).setIsVideo(isVideo))
            } else {
                val endPi = PendingIntent.getBroadcast(
                    context,
                    13,
                    Intent(context, CallNotificationActionReceiver::class.java).apply { action = ACTION_END_CALL },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.setStyle(NotificationCompat.CallStyle.forOngoingCall(callerPerson, endPi).setIsVideo(isVideo))
            }
            return builder.build()
        }

        private fun buildSingleNotificationStatic(context: Context, session: CallSessionInfo?): Notification {
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                0,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val peerName = session?.peerNickname?.ifBlank { "Encrypted Peer" } ?: "Encrypted Peer"
            val transportBadge = when {
                session?.forceTorOnly == true -> "Tor Onion Strict"
                session?.transportMode == CallTransportMode.DIRECT_P2P -> "Direct P2P"
                else -> "Tor Onion P2P"
            }
            val callKind = if (session?.isVideoCall == true) "Video" else "Voice"
            val muteTag = if (session?.isMuted == true) " • Muted" else ""
            val subtitle = when (session?.state) {
                CallState.INCOMING_RINGING -> "Incoming Encrypted $callKind Call ($transportBadge)"
                CallState.OUTGOING_DIALING -> "Connecting $transportBadge circuit..."
                CallState.OUTGOING_RINGING -> "Ringing via $transportBadge..."
                CallState.ACTIVE -> "Encrypted $callKind • $transportBadge$muteTag"
                CallState.ENDED -> session.statusMessage.ifBlank { "Call ended" }
                else -> "End-to-End Encrypted"
            }
            val callerPerson = Person.Builder().setName(peerName).setImportant(true).build()
            val builder = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(peerName)
                .setContentText(subtitle)
                .setContentIntent(contentPendingIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(session?.state != CallState.INCOMING_RINGING)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

            if (session?.state == CallState.ACTIVE && session.connectedAtMs != null) {
                builder.setUsesChronometer(true)
                builder.setWhen(session.connectedAtMs)
            }
            if (session?.state == CallState.INCOMING_RINGING) {
                builder.setPriority(NotificationCompat.PRIORITY_MAX)
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val canFsi = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE || nm.canUseFullScreenIntent()
                if (canFsi) builder.setFullScreenIntent(contentPendingIntent, true)
                val acceptPi = PendingIntent.getActivity(
                    context,
                    1,
                    Intent(context, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        putExtra(EXTRA_CALL_ACTION, ACTION_ACCEPT_CALL)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val declinePi = PendingIntent.getBroadcast(
                    context,
                    2,
                    Intent(context, CallNotificationActionReceiver::class.java).apply { action = ACTION_DECLINE_CALL },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.setStyle(NotificationCompat.CallStyle.forIncomingCall(callerPerson, declinePi, acceptPi).setIsVideo(session.isVideoCall))
            } else {
                val endPi = PendingIntent.getBroadcast(
                    context,
                    3,
                    Intent(context, CallNotificationActionReceiver::class.java).apply { action = ACTION_END_CALL },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.setStyle(NotificationCompat.CallStyle.forOngoingCall(callerPerson, endPi).setIsVideo(session?.isVideoCall == true))
            }
            return builder.build()
        }

        fun start(context: Context) {
            try {
                val intent = Intent(context.applicationContext, CallForegroundService::class.java).apply {
                    action = ACTION_START_OR_UPDATE
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.applicationContext.startForegroundService(intent)
                } else {
                    context.applicationContext.startService(intent)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Background CallForegroundService start blocked (${e.message}); posting fallback notification")
                runCatching { postFallbackIncomingNotification(context.applicationContext) }
            }
        }

        fun stop(context: Context) {
            try {
                context.applicationContext.stopService(
                    Intent(context.applicationContext, CallForegroundService::class.java)
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to stop CallForegroundService: ${e.message}")
            }
        }
    }

    private data class NotificationKey(
        val callId: String,
        val isGroup: Boolean,
        val stateName: String,
        val transportName: String,
        val isVideo: Boolean,
        val isLocalVideo: Boolean,
        val isMuted: Boolean,
        val peerName: String,
        val participantCount: Int
    )

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var stateCollectorJob: Job? = null
    private var wakeLockRenewJob: Job? = null
    private var cpuWakeLock: PowerManager.WakeLock? = null
    private var screenWakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        acquireWakeLock()
        startWakeLockRenewal()

        val callManager = SeamlessCallManager.getInstance(applicationContext)
        val groupManager = GroupCallManager.getInstance(applicationContext)
        promoteForCurrentState(callManager.sessionFlow.value, groupManager.sessionFlow.value)

        var lastRingingId: String? = null
        var lastNotifKey: NotificationKey? = null
        stateCollectorJob = scope.launch {
            combine(callManager.sessionFlow, groupManager.sessionFlow) { s1, s2 -> s1 to s2 }
                .collect { (single, group) ->
                    val singleAlive = single != null && single.state != CallState.IDLE
                    val groupAlive = group != null && group.state != GroupCallState.IDLE
                    if (!singleAlive && !groupAlive) {
                        stopSelf()
                        return@collect
                    }

                    val ringId = when {
                        groupAlive && group!!.state == GroupCallState.INCOMING_RINGING -> "g:${group.callId}"
                        singleAlive && single!!.state == CallState.INCOMING_RINGING -> "s:${single.callId}"
                        else -> null
                    }
                    if (ringId != null && ringId != lastRingingId) {
                        wakeScreenForIncomingCall()
                    }
                    lastRingingId = ringId

                    val key = if (groupAlive && group != null) {
                        NotificationKey(
                            callId = group.callId,
                            isGroup = true,
                            stateName = group.state.name,
                            transportName = group.topologyMode.name,
                            isVideo = group.isLocalVideoEnabled || group.participants.any { it.isVideoEnabled },
                            isLocalVideo = group.isLocalVideoEnabled,
                            isMuted = group.isMuted,
                            peerName = group.groupName,
                            participantCount = group.participants.size
                        )
                    } else if (single != null) {
                        NotificationKey(
                            callId = single.callId,
                            isGroup = false,
                            stateName = single.state.name,
                            transportName = single.transportMode.name,
                            isVideo = single.isVideoCall,
                            isLocalVideo = single.isLocalVideoEnabled,
                            isMuted = single.isMuted,
                            peerName = single.peerNickname,
                            participantCount = 2
                        )
                    } else null

                    if (key != null && key != lastNotifKey) {
                        val fgsChanged = lastNotifKey?.isLocalVideo != key.isLocalVideo ||
                            lastNotifKey?.stateName != key.stateName
                        lastNotifKey = key
                        if (fgsChanged) {
                            promoteForCurrentState(single, group)
                        } else {
                            val notification = if (groupAlive && group != null) {
                                buildGroupCallNotification(group)
                            } else {
                                buildCallNotification(single)
                            }
                            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            nm.notify(NOTIFICATION_ID, notification)
                        }
                    }
                }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val callManager = SeamlessCallManager.getInstance(applicationContext)
        val groupManager = GroupCallManager.getInstance(applicationContext)
        when (intent?.action) {
            ACTION_ACCEPT_CALL -> {
                promoteForCurrentState(callManager.sessionFlow.value, groupManager.sessionFlow.value)
                if (groupManager.hasActiveCall()) groupManager.acceptIncomingGroupCall()
                else callManager.acceptIncomingCall()
            }
            ACTION_DECLINE_CALL -> {
                if (groupManager.hasActiveCall()) groupManager.declineIncomingGroupCall()
                else callManager.declineIncomingCall()
            }
            ACTION_END_CALL -> {
                if (groupManager.hasActiveCall()) groupManager.leaveCall()
                else callManager.endCall("Call ended", notifyPeer = true)
            }
            else -> promoteForCurrentState(callManager.sessionFlow.value, groupManager.sessionFlow.value)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stateCollectorJob?.cancel()
        wakeLockRenewJob?.cancel()
        scope.cancel()
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun promoteForCurrentState(single: CallSessionInfo?, group: GroupCallSessionInfo?) {
        val groupAlive = group != null && group.state != GroupCallState.IDLE
        val notification = if (groupAlive && group != null) {
            buildGroupCallNotification(group)
        } else {
            buildCallNotification(single)
        }
        val isActiveOrDialing = if (groupAlive && group != null) {
            group.state == GroupCallState.ACTIVE || group.state == GroupCallState.JOINING
        } else {
            single?.state == CallState.ACTIVE ||
                single?.state == CallState.OUTGOING_DIALING ||
                single?.state == CallState.OUTGOING_RINGING
        }
        val wantsCam = if (groupAlive && group != null) {
            group.isLocalVideoEnabled
        } else {
            single?.isLocalVideoEnabled == true
        }
        promoteToForeground(notification, isActiveOrDialing, wantsCam)
    }

    private fun promoteToForeground(
        notification: Notification,
        isActiveOrDialing: Boolean,
        wantsCam: Boolean
    ) {
        val hasMicPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val hasCamPerm = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val candidates = ArrayList<Int>(3)
            if (isActiveOrDialing && hasMicPerm && wantsCam && hasCamPerm) {
                candidates.add(
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                )
            }
            if (isActiveOrDialing && hasMicPerm) {
                candidates.add(
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING or
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            }
            candidates.add(ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING)
            for (fgsType in candidates) {
                val ok = runCatching { startForeground(NOTIFICATION_ID, notification, fgsType) }.isSuccess
                if (ok) return
            }
            return
        }

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                var fgsType = ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
                if (isActiveOrDialing && hasMicPerm) {
                    fgsType = fgsType or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                }
                if (isActiveOrDialing && wantsCam && hasCamPerm) {
                    fgsType = fgsType or ServiceInfo.FOREGROUND_SERVICE_TYPE_CAMERA
                }
                startForeground(NOTIFICATION_ID, notification, fgsType)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Foreground service type fallback: ${e.message}")
            runCatching { startForeground(NOTIFICATION_ID, notification) }
        }
    }

    private fun buildGroupCallNotification(session: GroupCallSessionInfo): Notification =
        buildGroupNotificationStatic(this, session)

    private fun buildCallNotification(session: CallSessionInfo?): Notification =
        buildSingleNotificationStatic(this, session)

    private fun createChannel() {
        ensureChannels(this)
    }

    private fun acquireWakeLock() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            val wl = cpuWakeLock ?: pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Seamless:VoiceCallCpu").apply {
                setReferenceCounted(false)
            }.also { cpuWakeLock = it }
            wl.acquire(60 * 60 * 1000L)
        } catch (e: Exception) {
            Log.w(TAG, "WakeLock acquire failed: ${e.message}")
        }
    }

    private fun startWakeLockRenewal() {
        wakeLockRenewJob?.cancel()
        wakeLockRenewJob = scope.launch(Dispatchers.Default) {
            while (isActive) {
                delay(WAKELOCK_RENEW_INTERVAL_MS)
                acquireWakeLock()
            }
        }
    }

    private fun wakeScreenForIncomingCall() {
        try {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            @Suppress("DEPRECATION")
            val wl = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "Seamless:IncomingCallScreen"
            ).apply {
                setReferenceCounted(false)
                acquire(30_000L)
            }
            screenWakeLock?.let { if (it.isHeld) runCatching { it.release() } }
            screenWakeLock = wl
        } catch (e: Exception) {
            Log.w(TAG, "Screen WakeLock acquire failed: ${e.message}")
        }
    }

    private fun releaseWakeLock() {
        try {
            cpuWakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {}
        cpuWakeLock = null
        try {
            screenWakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {}
        screenWakeLock = null
    }
}
