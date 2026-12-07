@file:Suppress("RedundantSuppression", "UNUSED_SUPPRESSION", "DEPRECATION", "unused", "UnusedSymbol", "UnusedImport", "UNUSED_PARAMETER", "UNUSED_VARIABLE", "UNUSED_ANONYMOUS_PARAMETER", "UNUSED_EXPRESSION", "UNUSED_VALUE", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE", "VARIABLE_WITH_REDUNDANT_INITIALIZER", "VariableNeverRead", "AssignedValueIsNeverRead", "CanBeVal", "VarCouldBeVal", "CanBeParameter", "MemberVisibilityCanBePrivate", "SameParameterValue", "RedundantVisibilityModifier", "RedundantModalityModifier", "RedundantUnitReturnType", "RedundantExplicitType", "RedundantNullableReturnType", "RedundantSuspendModifier", "RedundantSamConstructor", "RedundantLambdaArrow", "RedundantIf", "RedundantElseInIf", "ConstantConditionIf", "KotlinConstantConditions", "SENSELESS_COMPARISON", "USELESS_IS_CHECK", "USELESS_CAST", "USELESS_ELVIS", "UnnecessaryVariable", "UnnecessaryParentheses", "UNNECESSARY_SAFE_CALL", "UNNECESSARY_NOT_NULL_ASSERTION", "UNCHECKED_CAST", "NAME_SHADOWING", "CascadeIf", "LiftReturnOrAssignment", "ReplaceWithOperatorAssignment", "ConvertTwoComparisonsToRangeCheck", "SimplifiableCallChain", "UsePropertyAccessSyntax", "RemoveExplicitTypeArguments", "RemoveRedundantQualifierName", "RemoveCurlyBracesFromTemplate", "RemoveEmptyClassBody", "RemoveSingleExpressionStringTemplate", "ReplaceSizeZeroCheckWithIsEmpty", "ReplaceSizeCheckWithIsNotEmpty", "ReplaceIsEmptyWithIfEmpty", "ReplaceGetOrSet", "ReplacePutWithAssignment", "ReplaceJavaStaticMethodWithKotlinAnalog", "ReplaceCallWithBinaryOperator", "MoveVariableDeclarationIntoWhen", "MoveLambdaOutsideParentheses", "JoinDeclarationAndAssignment", "FoldInitializerAndIfToElvis", "ConvertToStringTemplate", "LoopToCallChain", "MapGetWithNotNullAssertionOperator", "NestedLambdaShadowedImplicitParameter", "LocalVariableName", "PrivatePropertyName", "FunctionName", "PropertyName", "ConstPropertyName", "ObjectPropertyName", "ClassName", "EnumEntryName", "SpellCheckingInspection", "GrazieInspection", "MissingPermission", "NotificationPermission", "NewApi", "InlinedApi", "WrongConstant", "HardwareIds", "ScopedStorage", "UnspecifiedRegisterReceiverFlag", "MutableImplicitPendingIntent", "CustomX509TrustManager", "TrustAllX509TrustManager", "BadHostnameVerifier", "WakelockTimeout", "Wakelock", "Recycle", "Range", "ServiceCast", "StaticFieldLeak", "DefaultLocale", "SimpleDateFormat", "ObsoleteSdkInt", "UseKtx", "ApplySharedPref", "AutoboxingStateCreation", "AutoboxingStateValueProperty", "FrequentlyChangedStateReadInComposition", "RememberReturnType", "MutableCollectionMutableState", "ProduceStateDoesNotAssignValue", "UnrememberedMutableState", "UseOfNonLambdaOffsetOverload", "ModifierParameter", "ModifierFactoryUnreferencedReceiver", "ConfigurationScreenWidthHeight", "UnnecessaryArrayInit", "UnnecessaryComposedModifier", "SuspiciousIndentation", "ImplicitSamInstance", "SwitchIntDef", "BatteryLife", "VectorPath", "ContentDescription", "HardcodedText", "SetTextI18n", "UnsafeOptInUsageError", "UnsafeOptInUsageWarning", "RestrictedApi")
package com.seamless.android.ui.onion

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.Manifest
import android.app.NotificationManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.ui.platform.LocalView
import com.seamless.android.ui.call.rememberCallHaptics
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.BitMatrix
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.seamless.android.data.TorMessageEntity
import com.seamless.android.data.TorMessageRepository
import com.seamless.android.data.AppDatabase
import com.seamless.android.data.PrivateGroupEntity
import com.seamless.android.net.OnionContactManager
import com.seamless.android.net.TorContactTrustState
import com.seamless.android.net.TorHiddenServiceManager
import com.seamless.android.net.TorManager
import com.seamless.android.net.TorMessagingService
import com.seamless.android.net.TorGroupMessaging
import com.seamless.android.service.TorForegroundService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

/**
 * OnionContactsScreen - Displays P2P contacts for zero-server messaging.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnionContactsScreen(
    onNavigateBack: () -> Unit,
    onContactClick: (OnionContactManager.OnionContact) -> Unit,
    onShareMyContact: () -> Unit,
    onGroupClick: (PrivateGroupEntity) -> Unit,
    initialTab: Int = 0,
    onTabChanged: (Int) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messagingService = remember { TorMessagingService.getInstance(context) }
    val hiddenServiceManager = remember { TorHiddenServiceManager.getInstance(context) }
    val contactManager = remember { OnionContactManager.getInstance(context) }
    val messageRepository = remember { TorMessageRepository.getInstance(context) }

    val contacts by contactManager.contactsFlow.collectAsState()
    val serviceState by messagingService.serviceState.collectAsState()
    val serviceError by messagingService.lastError.collectAsState()
    val torStatus by messagingService.torStatus.collectAsState()
    val connectedPeers by messagingService.connectedPeersFlow.collectAsState()
    val hiddenStatus by hiddenServiceManager.statusFlow.collectAsState()
    val recentMessages by messageRepository.getRecentConversations().collectAsState(initial = emptyList())
    val unreadByContact by messageRepository.getUnreadCountsByContact().collectAsState(initial = emptyMap())
    val disappearingTtls by messagingService.contactDisappearingTtlsFlow.collectAsState()
    val canonicalConnectedPeers = remember(connectedPeers) {
        connectedPeers.map {
            OnionContactManager.OnionContact.onionHostKey(it)
                .ifBlank { OnionContactManager.OnionContact.canonicalizeOnionEndpoint(it) }
        }.toSet()
    }
    val groupMessaging = remember { TorGroupMessaging.getInstance(context) }
    val groupDao = remember { AppDatabase.getDatabase(context).groupDao() }
    val allGroups by remember { groupDao.getGroupsOrderedByRecentActivity() }.collectAsState(initial = emptyList())
    val groupLastRead by groupMessaging.lastReadAtFlow.collectAsState()
    var totalGroupUnreads by remember { mutableStateOf(0) }
    LaunchedEffect(allGroups, groupLastRead) {
        var sum = 0
        allGroups.forEach { grp ->
            val floor = groupLastRead[grp.groupId] ?: groupMessaging.lastReadAt(grp.groupId)
            sum += runCatching { groupDao.getUnreadCount(grp.groupId, floor).first() }.getOrDefault(0)
        }
        totalGroupUnreads = sum
    }
    val totalDirectUnreads = remember(unreadByContact) { unreadByContact.values.sum() }
    val activeGroupRooms by com.seamless.android.call.GroupCallManager.getInstance(context)
        .activeRoomsByGroupFlow.collectAsState()
    val userProfile by com.seamless.android.profile.ProfileManager.getInstance(context)
        .currentUserProfile.collectAsState()

    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var showShareSheet by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showQrInput by remember { mutableStateOf(false) }
    var showCreateGroup by remember { mutableStateOf(false) }
    var quickViewContact by remember { mutableStateOf<OnionContactManager.OnionContact?>(null) }
    var actionSheetContact by remember { mutableStateOf<OnionContactManager.OnionContact?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var contactFilter by remember { mutableStateOf("All") }
    var fullscreenContactId by remember { mutableStateOf<String?>(null) }
    var pendingQuickCall by remember { mutableStateOf<Pair<OnionContactManager.OnionContact, Boolean>?>(null) }
    val callManager = remember { com.seamless.android.call.SeamlessCallManager.getInstance(context) }
    val quickMicLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val pending = pendingQuickCall
        pendingQuickCall = null
        if (granted && pending != null) {
            callManager.startOutgoingCall(pending.first, isVideoCall = false)
        } else if (!granted) {
            Toast.makeText(context, "Microphone permission is required for voice calls", Toast.LENGTH_SHORT).show()
        }
    }
    val quickVideoLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val pending = pendingQuickCall
        pendingQuickCall = null
        val hasMic = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val hasCam = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (pending != null) {
            when {
                hasMic && hasCam -> callManager.startOutgoingCall(pending.first, isVideoCall = true)
                hasMic -> {
                    Toast.makeText(context, "Camera permission denied — starting voice call", Toast.LENGTH_SHORT).show()
                    callManager.startOutgoingCall(pending.first, isVideoCall = false)
                }
                else -> Toast.makeText(context, "Microphone and camera permissions are required for video calls", Toast.LENGTH_SHORT).show()
            }
        }
    }
    fun launchContactCallFromHub(target: OnionContactManager.OnionContact, isVideo: Boolean) {
        val trust = target.effectiveTrustState()
        if (trust == TorContactTrustState.BLOCKED) {
            Toast.makeText(context, "Contact is blocked", Toast.LENGTH_SHORT).show()
            return
        }
        if (trust == TorContactTrustState.KEY_CHANGED) {
            Toast.makeText(context, "Verify this contact before calling", Toast.LENGTH_SHORT).show()
            return
        }
        if (target.requiresRendezvous()) {
            Toast.makeText(context, "Ask them to share their ready contact first", Toast.LENGTH_SHORT).show()
            return
        }
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!isVideo) {
            if (hasMic) {
                callManager.startOutgoingCall(target, isVideoCall = false)
            } else {
                pendingQuickCall = target to false
                quickMicLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            val hasCam = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (hasMic && hasCam) {
                callManager.startOutgoingCall(target, isVideoCall = true)
            } else {
                pendingQuickCall = target to true
                val needed = buildList {
                    if (!hasMic) add(Manifest.permission.RECORD_AUDIO)
                    if (!hasCam) add(Manifest.permission.CAMERA)
                }.toTypedArray()
                quickVideoLauncher.launch(needed)
            }
        }
    }
    var bannerDismissed by remember { mutableStateOf(false) }
    var notifHealthy by remember { mutableStateOf(com.seamless.android.util.TorReliabilityHelper.isTorChannelAudible(context)) }
    var batteryHealthy by remember { mutableStateOf(com.seamless.android.util.TorReliabilityHelper.isBatteryOptimizationIgnored(context)) }
    var fullScreenIntentHealthy by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                    ?.canUseFullScreenIntent() != false
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        notifHealthy = com.seamless.android.util.TorReliabilityHelper.isTorChannelAudible(context)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                notifHealthy = com.seamless.android.util.TorReliabilityHelper.isTorChannelAudible(context)
                batteryHealthy = com.seamless.android.util.TorReliabilityHelper.isBatteryOptimizationIgnored(context)
                fullScreenIntentHealthy = Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE ||
                    (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                        ?.canUseFullScreenIntent() != false
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    androidx.activity.compose.BackHandler {
        when {
            showQrInput -> {
                showQrInput = false
                showAddDialog = true
            }
            showAddDialog -> showAddDialog = false
            showShareSheet -> showShareSheet = false
            showCreateGroup -> showCreateGroup = false
            else -> onNavigateBack()
        }
    }

    LaunchedEffect(Unit) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
            !com.seamless.android.util.TorReliabilityHelper.hasNotificationPermission(context)
        ) {
            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (serviceState == TorMessagingService.ServiceState.STOPPED) {
            TorForegroundService.start(context.applicationContext)
            messagingService.start()
        }
    }

    LaunchedEffect(serviceState) {
        if (serviceState == TorMessagingService.ServiceState.RUNNING) {
            messagingService.prewarmActiveContacts()
        }
    }

    LaunchedEffect(serviceState, contacts.size, canonicalConnectedPeers.size) {
        if (serviceState == TorMessagingService.ServiceState.RUNNING) {
            messagingService.syncMissingProfilesNow()
        }
    }

    OnionPage {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Tor P2P Contacts", color = OnionUi.TextPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            getServiceStatusText(serviceState, torStatus, hiddenStatus, serviceError),
                            color = OnionUi.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = OnionUi.TextPrimary)
                    }
                },
                actions = {
                    val myProfileContact = remember(hiddenStatus.onionAddress, userProfile) {
                        contactManager.getMyContactInfo()
                    }
                    OnionAvatar(
                        label = myProfileContact.nickname,
                        online = serviceState == TorMessagingService.ServiceState.RUNNING,
                        avatarId = myProfileContact.avatarId,
                        size = 34.dp,
                        avatarPath = myProfileContact.avatarPath,
                        onClick = {
                            showShareSheet = true
                            onShareMyContact()
                        }
                    )
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = {
                        showShareSheet = true
                        onShareMyContact()
                    }) {
                        Icon(Icons.Default.Share, "Share my contact", tint = OnionUi.TextPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = OnionUi.CanvasRaised)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == 1) showCreateGroup = true else showAddDialog = true
                },
                containerColor = OnionUi.PrimaryStart,
                contentColor = OnionUi.OnPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = if (selectedTab == 1) "Create group" else "Add contact")
            }
        },
        containerColor = Color.Transparent
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = OnionUi.CanvasRaised,
                contentColor = OnionUi.Accent
            ) {
                listOf("Contacts", "Groups").forEachIndexed { index, label ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = {
                            selectedTab = index
                            onTabChanged(index)
                        },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(label)
                                val tabUnread = if (index == 0) totalDirectUnreads else totalGroupUnreads
                                if (tabUnread > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(OnionUi.AccentBlue)
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            if (tabUnread > 99) "99+" else tabUnread.toString(),
                                            color = OnionUi.OnPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                if (index == 1 && activeGroupRooms.isNotEmpty()) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(OnionUi.Online.copy(alpha = 0.20f))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            "${activeGroupRooms.size} Live",
                                            color = OnionUi.Online,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        },
                        icon = {
                            Icon(
                                when (index) {
                                    0 -> Icons.Default.PersonAdd
                                    else -> Icons.Default.Groups
                                },
                                contentDescription = null
                            )
                        }
                    )
                }
            }

            torStatus.clockSkewSeconds?.let { skewSeconds ->
                val skewMinutes = (kotlin.math.abs(skewSeconds) / 60L).coerceAtLeast(1L)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = OnionUi.Danger.copy(alpha = 0.14f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        OnionUi.Danger.copy(alpha = 0.45f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = OnionUi.Danger,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Device clock is off by ~$skewMinutes min",
                                color = OnionUi.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                            Text(
                                text = "Tor .onion connections fail when device time is skewed. Enable Automatic date & time.",
                                color = OnionUi.TextSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(android.provider.Settings.ACTION_DATE_SETTINGS)
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            }
                        ) {
                            Text("Fix", color = OnionUi.Danger, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (!bannerDismissed && (!notifHealthy || !batteryHealthy || !fullScreenIntentHealthy)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = OnionUi.CanvasRaised,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        OnionUi.Accent.copy(alpha = 0.35f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.NotificationsActive,
                                contentDescription = null,
                                tint = OnionUi.Accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (!notifHealthy && !batteryHealthy) {
                                        "Enable alerts & background sync"
                                    } else if (!notifHealthy) {
                                        "Tor message alerts are muted"
                                    } else if (!fullScreenIntentHealthy) {
                                        "Allow incoming lockscreen calls"
                                    } else {
                                        "Keep Tor alive in background"
                                    },
                                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                                    color = OnionUi.TextPrimary
                                )
                                Text(
                                    text = if (!notifHealthy) {
                                        "Allow sound & lockscreen banners so new Tor messages never arrive silently."
                                    } else if (!fullScreenIntentHealthy) {
                                        "Android 14+ requires full-screen call permission so incoming calls ring over your lockscreen."
                                    } else {
                                        "Disable battery restrictions to receive Tor messages & calls reliably."
                                    },
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                    color = OnionUi.TextSecondary
                                )
                            }
                            IconButton(
                                onClick = { bannerDismissed = true },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    tint = OnionUi.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!notifHealthy) {
                                TextButton(
                                    onClick = {
                                        val needsRuntimePerm =
                                            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU &&
                                                androidx.core.content.ContextCompat.checkSelfPermission(
                                                    context,
                                                    android.Manifest.permission.POST_NOTIFICATIONS
                                                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
                                        if (needsRuntimePerm) {
                                            notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            com.seamless.android.util.TorReliabilityHelper
                                                .openTorNotificationSettings(context)
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Enable Alerts",
                                        color = OnionUi.Accent,
                                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            if (!batteryHealthy) {
                                TextButton(
                                    onClick = {
                                        com.seamless.android.util.TorReliabilityHelper
                                            .openBackgroundReliabilitySettings(context)
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Allow Background",
                                        color = OnionUi.Accent,
                                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                            if (!fullScreenIntentHealthy && Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(
                                                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
                                                    Uri.parse("package:${context.packageName}")
                                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "Allow Call Lockscreen",
                                        color = OnionUi.Accent,
                                        style = androidx.compose.material3.MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    if (contacts.isEmpty()) {
                        EmptyContactsView(
                            serviceState = serviceState,
                            errorText = serviceError ?: hiddenStatus.error,
                            onShareMyContact = { showShareSheet = true },
                            onRetry = { scope.launch { messagingService.start() } }
                        )
                    } else {
                        val recentByContact = remember(recentMessages) {
                            recentMessages.associateBy { it.contactId }
                        }
                        val sortedContacts = remember(contacts, recentByContact, unreadByContact, canonicalConnectedPeers, searchQuery, contactFilter) {
                            val needle = searchQuery.trim().lowercase()
                            contacts
                                .filter { contact ->
                                    val unread = unreadByContact[contact.id] ?: 0
                                    val canon = OnionContactManager.OnionContact.onionHostKey(contact.onionAddress)
                                        .ifBlank { OnionContactManager.OnionContact.canonicalizeOnionEndpoint(contact.onionAddress) }
                                    val online = canonicalConnectedPeers.contains(canon)
                                    val matchesQuery = needle.isBlank() ||
                                        contact.nickname.lowercase().contains(needle) ||
                                        contact.onionAddress.lowercase().contains(needle)
                                    val matchesFilter = when (contactFilter) {
                                        "Unread" -> unread > 0
                                        "Online" -> online
                                        "Favorites" -> contact.isFavorite
                                        else -> true
                                    }
                                    matchesQuery && matchesFilter
                                }
                                .sortedWith(
                                    compareByDescending<OnionContactManager.OnionContact> { it.isFavorite }
                                        .thenByDescending { c ->
                                            val lastTs = recentByContact[c.id]?.timestamp ?: 0L
                                            maxOf(lastTs, c.lastSeenOnline, c.addedAt)
                                        }
                                )
                        }
                        Column(modifier = Modifier.fillMaxSize()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Search contacts or .onion address…", fontSize = 13.sp) },
                                    leadingIcon = {
                                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                    },
                                    trailingIcon = if (searchQuery.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    } else null,
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf("All", "Unread", "Online", "Favorites").forEach { filter ->
                                        val isSelected = contactFilter == filter
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = { contactFilter = filter },
                                            label = { Text(filter, fontSize = 12.sp) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = OnionUi.AccentBlue.copy(alpha = 0.18f),
                                                selectedLabelColor = OnionUi.AccentBlue
                                            )
                                        )
                                    }
                                }
                            }
                            if (sortedContacts.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(28.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No matching contacts for \"$contactFilter\" filter.",
                                        color = OnionUi.TextSecondary,
                                        fontSize = 14.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    items(sortedContacts, key = { it.id }) { contact ->
                                        val lastMessage = recentByContact[contact.id] ?: recentMessages.firstOrNull {
                                            it.contactOnionAddress == contact.onionAddress
                                        }
                                        val canon = OnionContactManager.OnionContact.onionHostKey(contact.onionAddress)
                                            .ifBlank { OnionContactManager.OnionContact.canonicalizeOnionEndpoint(contact.onionAddress) }
                                        val unread = unreadByContact[contact.id] ?: 0
                                        ContactCard(
                                            contact = contact,
                                            lastMessage = lastMessage,
                                            isOnline = canonicalConnectedPeers.contains(canon),
                                            unreadCount = unread,
                                            disappearingTtlMs = disappearingTtls[contact.id] ?: 0L,
                                            onAvatarClick = {
                                                messagingService.requestPeerProfileIfMissing(contact.id, force = true)
                                                quickViewContact = contact
                                            },
                                            onLongClick = { actionSheetContact = contact },
                                            onClick = { onContactClick(contact) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> PrivateGroupsTab(onGroupClick)
            }
        }
    }
    }

    if (showShareSheet) {
        ShareContactSheet(onDismiss = { showShareSheet = false })
    }

    if (showAddDialog) {
        AddContactDialog(
            onDismiss = { showAddDialog = false },
            onPasteQr = {
                showAddDialog = false
                showQrInput = true
            },
            onAdd = { value ->
                scope.launch {
                    val contact = messagingService.addContact(value)
                    Toast.makeText(
                        context,
                        if (contact != null) "Contact added" else "Invalid contact data",
                        Toast.LENGTH_SHORT
                    ).show()
                    showAddDialog = false
                }
            }
        )
    }

    if (showQrInput) {
        QrScannerScreen(
            onScanResult = { value ->
                scope.launch {
                    val contact = messagingService.addContact(value)
                    Toast.makeText(
                        context,
                        if (contact != null) "Contact added" else "Invalid QR data",
                        Toast.LENGTH_SHORT
                    ).show()
                    showQrInput = false
                }
            },
            onCancel = {
                showQrInput = false
                showAddDialog = true
            }
        )
    }

    if (showCreateGroup) {
        CreateGroupSheet(
            contacts = contacts,
            onDismiss = { showCreateGroup = false },
            onCreate = { name, invitees, avatarUri ->
                if (name.isBlank()) return@CreateGroupSheet
                showCreateGroup = false
                scope.launch {
                    groupMessaging.createGroup(name, invitees)
                        .onSuccess { created ->
                            if (avatarUri != null) {
                                groupMessaging.setGroupAvatar(created.groupId, avatarUri)
                            }
                            onGroupClick(created)
                        }
                        .onFailure {
                            Toast.makeText(
                                context,
                                it.message ?: "Unable to create group",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                }
            }
        )
    }

    quickViewContact?.let { selectedTarget ->
        val target = contacts.find { it.id == selectedTarget.id } ?: selectedTarget
        val canonTarget = OnionContactManager.OnionContact.onionHostKey(target.onionAddress)
            .ifBlank { OnionContactManager.OnionContact.canonicalizeOnionEndpoint(target.onionAddress) }
        val online = canonicalConnectedPeers.contains(canonTarget)
        val subtitle = if (online) "Online · End-to-End Encrypted" else "End-to-End Encrypted"
        WhatsAppProfileQuickDialog(
            spec = ProfilePreviewSpec(
                title = target.nickname,
                subtitle = subtitle,
                avatarPath = target.avatarPath,
                avatarId = target.avatarId,
                online = online
            ),
            onDismiss = { quickViewContact = null },
            onExpandFullscreen = {
                quickViewContact = null
                fullscreenContactId = target.id
            },
            onMessageClick = {
                quickViewContact = null
                onContactClick(target)
            },
            onVoiceCallClick = {
                quickViewContact = null
                launchContactCallFromHub(target, isVideo = false)
            },
            onVideoCallClick = {
                quickViewContact = null
                launchContactCallFromHub(target, isVideo = true)
            },
            onInfoClick = {
                quickViewContact = null
                onContactClick(target)
            }
        )
    }

    fullscreenContactId?.let { fsId ->
        val fsTarget = contacts.find { it.id == fsId }
        if (fsTarget == null) {
            fullscreenContactId = null
        } else {
            val canonFs = OnionContactManager.OnionContact.onionHostKey(fsTarget.onionAddress)
                .ifBlank { OnionContactManager.OnionContact.canonicalizeOnionEndpoint(fsTarget.onionAddress) }
            val online = canonicalConnectedPeers.contains(canonFs)
            FullscreenProfilePhotoViewer(
                title = fsTarget.nickname,
                subtitle = if (online) "Online · End-to-End Encrypted" else "End-to-End Encrypted",
                avatarPath = fsTarget.avatarPath,
                avatarId = fsTarget.avatarId,
                onDismiss = { fullscreenContactId = null }
            )
        }
    }

    actionSheetContact?.let { selectedTarget ->
        val target = contacts.find { it.id == selectedTarget.id } ?: selectedTarget
        val unread = unreadByContact[target.id] ?: 0
        ModalBottomSheet(
            onDismissRequest = { actionSheetContact = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = OnionUi.CanvasRaised,
            contentColor = OnionUi.TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OnionAvatar(
                        label = target.nickname,
                        online = false,
                        avatarId = target.avatarId,
                        size = 42.dp,
                        avatarPath = target.avatarPath
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(target.nickname, color = OnionUi.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(
                            target.onionAddress.take(18) + "…",
                            color = OnionUi.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                HubActionRow(
                    icon = Icons.Default.Star,
                    label = if (target.isFavorite) "Unpin from Favorites" else "Pin to Favorites",
                    tint = if (target.isFavorite) Color(0xFFFFC107) else OnionUi.TextPrimary
                ) {
                    actionSheetContact = null
                    scope.launch { contactManager.toggleFavorite(target.id) }
                }
                if (unread > 0) {
                    HubActionRow(
                        icon = Icons.Default.Check,
                        label = "Mark Chat as Read ($unread)",
                        tint = OnionUi.Online
                    ) {
                        actionSheetContact = null
                        scope.launch { messagingService.markContactReadAndSendReceipts(target) }
                    }
                }
                HubActionRow(
                    icon = Icons.Default.Refresh,
                    label = "Clear Chat History",
                    tint = OnionUi.Warning
                ) {
                    actionSheetContact = null
                    scope.launch {
                        messagingService.clearConversationCompletely(target.id)
                        Toast.makeText(context, "Conversation shredded", Toast.LENGTH_SHORT).show()
                    }
                }
                HubActionRow(
                    icon = Icons.Default.Delete,
                    label = "Remove Contact & Shred Keys",
                    tint = OnionUi.Danger
                ) {
                    actionSheetContact = null
                    scope.launch {
                        messagingService.removeContactCompletely(target.id)
                        Toast.makeText(context, "Contact removed", Toast.LENGTH_SHORT).show()
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun HubActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OnionUi.Surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, color = tint, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    }
}

@Composable
private fun EmptyContactsView(
    serviceState: TorMessagingService.ServiceState,
    errorText: String?,
    onShareMyContact: () -> Unit,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Default.PersonAdd, null, modifier = Modifier.size(64.dp), tint = OnionUi.Online)
        Spacer(Modifier.height(16.dp))
        Text("No onion contacts yet", color = OnionUi.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(
            if (serviceState == TorMessagingService.ServiceState.ERROR) {
                "Tor is not ready yet. ${errorText?.take(96) ?: "Tap retry after checking network access."}"
            } else {
                "Share your contact once Tor is ready, or add a friend's invite link or QR."
            },
            color = OnionUi.TextSecondary,
            fontSize = 14.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        if (serviceState == TorMessagingService.ServiceState.ERROR) {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = OnionUi.Accent, contentColor = OnionUi.AccentContent)
            ) {
                Icon(Icons.Default.HourglassTop, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Retry Tor")
            }
            Spacer(Modifier.height(10.dp))
        }
        Button(
            onClick = onShareMyContact,
            colors = ButtonDefaults.buttonColors(containerColor = OnionUi.PrimaryStart, contentColor = OnionUi.OnPrimary)
        ) {
            Icon(Icons.Default.Share, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Share My Contact", fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactCard(
    contact: OnionContactManager.OnionContact,
    lastMessage: TorMessageEntity?,
    isOnline: Boolean,
    unreadCount: Int = 0,
    disappearingTtlMs: Long = 0L,
    onAvatarClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val callHaptics = rememberCallHaptics()
    val view = LocalView.current
    val callManager = remember { com.seamless.android.call.SeamlessCallManager.getInstance(context) }
    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            callManager.startOutgoingCall(contact)
        } else {
            Toast.makeText(context, "Microphone permission is required for voice calls", Toast.LENGTH_SHORT).show()
        }
    }
    val videoPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val hasMic = grants[Manifest.permission.RECORD_AUDIO] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val hasCam = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
        when {
            hasMic && hasCam -> callManager.startOutgoingCall(contact, isVideoCall = true)
            hasMic -> {
                Toast.makeText(context, "Camera permission denied — starting voice call", Toast.LENGTH_SHORT).show()
                callManager.startOutgoingCall(contact, isVideoCall = false)
            }
            else -> Toast.makeText(context, "Microphone and camera permissions are required for video calls", Toast.LENGTH_SHORT).show()
        }
    }
    val trust = contact.effectiveTrustState()
    val hasUnread = unreadCount > 0 || (lastMessage != null && !lastMessage.isFromMe && lastMessage.readAt == null)
    val badgeCount = if (unreadCount > 0) unreadCount else if (hasUnread) 1 else 0

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(OnionUi.Corner)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = OnionUi.Corner,
        colors = CardDefaults.cardColors(containerColor = OnionUi.Surface),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (hasUnread) OnionUi.AccentBlue.copy(alpha = 0.45f) else OnionUi.Hairline
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OnionAvatar(
                contact.nickname,
                isOnline,
                contact.avatarId,
                size = 50.dp,
                avatarPath = contact.avatarPath,
                onClick = onAvatarClick
            )

            Spacer(Modifier.width(13.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        contact.nickname,
                        color = OnionUi.TextPrimary,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(5.dp))
                    TrustBadgeIcon(trust)
                    if (contact.isFavorite) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.Star,
                            contentDescription = "Favorite",
                            tint = Color(0xFFFFC107),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    if (disappearingTtlMs > 0L) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Default.HourglassTop,
                            contentDescription = "Disappearing messages active",
                            tint = OnionUi.AccentBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    lastMessage?.let { msg ->
                        Text(
                            text = formatChatTime(msg.timestamp),
                            color = if (hasUnread) OnionUi.AccentBlue else OnionUi.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val previewText = when {
                        contact.requiresRendezvous() -> "Address pending — re-scan when ready"
                        lastMessage != null -> {
                            val prefix = if (lastMessage.isFromMe) "You: " else ""
                            prefix + com.seamless.android.net.TorRichChatCodec.friendlyPreviewText(
                                lastMessage.text,
                                lastMessage.attachmentMimeType
                            )
                        }
                        else -> contact.onionAddress.take(18) + "…"
                    }
                    Text(
                        text = previewText,
                        color = if (hasUnread) OnionUi.TextPrimary else OnionUi.TextSecondary,
                        fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (badgeCount > 0) {
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(OnionUi.AccentBlue)
                                .padding(horizontal = 7.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                                color = OnionUi.OnPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            if (!contact.requiresRendezvous() && trust != TorContactTrustState.BLOCKED) {
                Spacer(Modifier.width(10.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(OnionUi.Online.copy(alpha = 0.18f))
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(OnionUi.Online.copy(alpha = 0.42f), OnionUi.Online.copy(alpha = 0.12f)),
                                    start = Offset.Zero,
                                    end = Offset.Infinite
                                ),
                                CircleShape
                            )
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                callHaptics.toggleOn(view)
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    callManager.startOutgoingCall(contact)
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                    ) {
                        Icon(
                            Icons.Rounded.Call,
                            contentDescription = "Voice Call ${contact.nickname}",
                            tint = OnionUi.Online,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(OnionUi.Info.copy(alpha = 0.18f))
                            .border(
                                1.dp,
                                Brush.linearGradient(
                                    listOf(OnionUi.Info.copy(alpha = 0.42f), OnionUi.Info.copy(alpha = 0.12f)),
                                    start = Offset.Zero,
                                    end = Offset.Infinite
                                ),
                                CircleShape
                            )
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                                callHaptics.toggleOn(view)
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                val hasCam = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.CAMERA
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                                if (hasMic && hasCam) {
                                    callManager.startOutgoingCall(contact, isVideoCall = true)
                                } else {
                                    val needed = buildList {
                                        if (!hasMic) add(Manifest.permission.RECORD_AUDIO)
                                        if (!hasCam) add(Manifest.permission.CAMERA)
                                    }.toTypedArray()
                                    videoPermLauncher.launch(needed)
                                }
                            }
                    ) {
                        Icon(
                            Icons.Rounded.Videocam,
                            contentDescription = "Video Call ${contact.nickname}",
                            tint = OnionUi.Info,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrustBadgeIcon(state: TorContactTrustState) {
    when (state) {
        TorContactTrustState.VERIFIED -> Icon(
            Icons.Default.VerifiedUser,
            contentDescription = "Verified",
            tint = OnionUi.Online,
            modifier = Modifier.size(15.dp)
        )
        TorContactTrustState.KEY_CHANGED, TorContactTrustState.BLOCKED -> Icon(
            Icons.Default.Report,
            contentDescription = state.name,
            tint = OnionUi.Danger,
            modifier = Modifier.size(15.dp)
        )
        TorContactTrustState.UNVERIFIED -> Icon(
            Icons.Default.HourglassTop,
            contentDescription = "Unverified",
            tint = OnionUi.Warning,
            modifier = Modifier.size(14.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareContactSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val contactManager = remember { OnionContactManager.getInstance(context) }
    val messagingService = remember { TorMessagingService.getInstance(context) }
    val hiddenServiceManager = remember { TorHiddenServiceManager.getInstance(context) }
    val hiddenStatus by hiddenServiceManager.statusFlow.collectAsState()
    val profileManager = remember { com.seamless.android.profile.ProfileManager.getInstance(context) }
    val userProfile by profileManager.currentUserProfile.collectAsState()
    val myContact = remember(hiddenStatus.onionAddress, userProfile) { contactManager.getMyContactInfo() }
    // A saved address identifies this profile, but a new Tor process cannot
    // receive on it until its hidden service is registered and running.
    val hasRealOnion = hiddenStatus.state == TorHiddenServiceManager.HiddenServiceState.RUNNING &&
        OnionContactManager.OnionContact.isValidOnionEndpoint(hiddenStatus.onionAddress)
    val publishError = hiddenStatus.error?.takeIf { it.isNotBlank() }
    val shareData = remember(myContact) { myContact.toShareableLink() }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var viewFullMyPhoto by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val savedUri = withContext(Dispatchers.IO) { profileManager.saveAvatarImage(uri) }
            if (savedUri != null) {
                val cur = profileManager.currentUserProfile.value
                profileManager.saveProfile(
                    displayName = cur?.displayName ?: myContact.nickname,
                    avatarUri = savedUri,
                    bio = cur?.bio.orEmpty(),
                    avatarStyle = cur?.avatarStyle ?: myContact.avatarId
                )
                messagingService.broadcastMyProfileAvatarNow()
                Toast.makeText(context, "Tor profile photo updated", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Could not load selected photo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    LaunchedEffect(shareData, hasRealOnion) {
        qrBitmap = if (hasRealOnion) {
            withContext(Dispatchers.Default) { generateQRCodeBitmap(shareData, 512) }
        } else {
            null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OnionUi.Surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Share Tor Contact", color = OnionUi.TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))

            OnionAvatar(
                label = myContact.nickname,
                online = hasRealOnion,
                avatarId = myContact.avatarId,
                size = 64.dp,
                avatarPath = myContact.avatarPath,
                onClick = { viewFullMyPhoto = true }
            )
            Spacer(Modifier.height(6.dp))
            Text(myContact.nickname, color = OnionUi.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            TextButton(onClick = { avatarPicker.launch("image/*") }) {
                Text(
                    if (myContact.avatarPath.isNullOrBlank()) "Add Profile Photo" else "Change Profile Photo",
                    color = OnionUi.Accent,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(8.dp))

            Card(
                shape = OnionUi.Corner,
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(modifier = Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                    if (hasRealOnion && qrBitmap != null) {
                        Image(qrBitmap!!.asImageBitmap(), contentDescription = "Contact QR")
                    } else if (publishError != null) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Report, null, tint = Color(0xFFFF5252), modifier = Modifier.size(36.dp))
                            Spacer(Modifier.height(12.dp))
                            Text("Tor publish error", color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                publishError.take(110),
                                color = Color.Black.copy(alpha = 0.72f),
                                fontSize = 11.sp,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = OnionUi.Accent)
                            Spacer(Modifier.height(12.dp))
                            Text("Publishing onion address", color = Color.Black, fontSize = 13.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                when {
                    hasRealOnion -> myContact.onionAddress
                    publishError != null -> "Tor could not publish your onion address. Retry after checking network access."
                    else -> "Wait until Tor shows your onion address, then share."
                },
                color = OnionUi.TextSecondary,
                fontSize = 13.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    enabled = hasRealOnion,
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Seamless Tor contact", shareData))
                        Toast.makeText(context, "Contact link copied", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OnionUi.Online, contentColor = Color(0xFF04130E))
                ) {
                    Icon(Icons.Default.ContentCopy, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Copy", fontWeight = FontWeight.Bold)
                }
                Button(
                    enabled = hasRealOnion,
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND)
                            .setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, shareData)
                        context.startActivity(Intent.createChooser(intent, "Share contact"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OnionUi.SurfacePressed, contentColor = OnionUi.TextPrimary)
                ) {
                    Icon(Icons.Default.Share, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Share", fontWeight = FontWeight.SemiBold)
                }
            }

            if (!hasRealOnion) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        scope.launch {
                            messagingService.start()
                            hiddenServiceManager.republishHiddenService()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5B6CFF))
                ) {
                    Icon(Icons.Default.Refresh, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Retry Tor Publish", color = Color.White)
                }
            }

            Spacer(Modifier.height(18.dp))
        }
    }

    if (viewFullMyPhoto) {
        FullscreenProfilePhotoViewer(
            title = "${myContact.nickname} (You)",
            subtitle = "Tor P2P Profile Photo",
            avatarPath = myContact.avatarPath,
            avatarId = myContact.avatarId,
            onDismiss = { viewFullMyPhoto = false }
        )
    }
}

private fun generateQRCodeBitmap(data: String, size: Int): Bitmap {
    val bitMatrix: BitMatrix = QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    return bitmap
}

private fun getServiceStatusText(
    serviceState: TorMessagingService.ServiceState,
    torStatus: TorManager.TorStatus,
    hiddenStatus: TorHiddenServiceManager.HiddenServiceStatus,
    serviceError: String?
): String {
    val myOnion = hiddenStatus.onionAddress
    return when (serviceState) {
        TorMessagingService.ServiceState.RUNNING -> {
            when {
                hiddenStatus.state == TorHiddenServiceManager.HiddenServiceState.ERROR ->
                    "Tor error - ${(hiddenStatus.error ?: "hidden service").take(48)}"
                myOnion.isBlank() -> "Online - publishing onion address"
                else -> "Online - ${myOnion.take(18)}..."
            }
        }
        TorMessagingService.ServiceState.WAITING_FOR_TOR -> {
            val percent = maxOf(torStatus.bootstrapPercent, if (hiddenStatus.torConnected) 100 else 0)
            "Connecting to Tor $percent%"
        }
        TorMessagingService.ServiceState.STARTING -> "Starting Tor"
        TorMessagingService.ServiceState.RENDEZVOUS -> "Resolving contact"
        TorMessagingService.ServiceState.ERROR ->
            "Tor error - ${(serviceError ?: hiddenStatus.error ?: torStatus.lastLogLine.ifBlank { "tap retry" }).take(48)}"
        TorMessagingService.ServiceState.STOPPED -> "Offline"
    }
}

@Composable
internal fun QrScannerScreen(
    onScanResult: (String) -> Unit,
    onCancel: () -> Unit,
    title: String = "Scan Tor Contact",
    hint: String = "Point the camera at a Seamless contact QR"
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { granted -> hasCameraPermission = granted }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var manualEntry by remember { mutableStateOf(false) }
    var manualValue by remember { mutableStateOf("") }
    var consumed by remember { mutableStateOf(false) }
    val analyzerExecutor = remember { Executors.newSingleThreadExecutor() }

    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { analyzerExecutor.shutdown() }
    }

    LaunchedEffect(hasCameraPermission) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    LaunchedEffect(previewView, hasCameraPermission) {
        val view = previewView ?: return@LaunchedEffect
        if (!hasCameraPermission) return@LaunchedEffect
        val provider = ProcessCameraProvider.getInstance(context).get()
        val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
        val analysis = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { useCase ->
                useCase.setAnalyzer(analyzerExecutor) { image ->
                    processQRCode(image) { value ->
                        if (!consumed) {
                            consumed = true
                            ContextCompat.getMainExecutor(context).execute { onScanResult(value) }
                        }
                    }
                }
            }
        try {
            provider.unbindAll()
            provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis)
        } catch (_: Exception) {
            // The manual field remains available if another camera client owns the lens.
        }
    }

    Dialog(onDismissRequest = onCancel) {
        Surface(shape = OnionUi.Corner, color = OnionUi.Surface) {
            Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, color = OnionUi.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Spacer(Modifier.height(12.dp))
                if (hasCameraPermission && !manualEntry) {
                    Box(Modifier.size(280.dp).clip(OnionUi.Corner).background(Color.Black)) {
                        AndroidView(
                            factory = { PreviewView(it).also { preview -> previewView = preview } },
                            modifier = Modifier.fillMaxSize()
                        )
                        Text(
                            hint,
                            color = Color.White,
                            fontSize = 12.sp,
                            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp)
                        )
                    }
                } else {
                    Text(
                        if (hasCameraPermission) "Paste a contact link instead." else "Camera permission is needed to scan. You can still paste a contact link.",
                        color = OnionUi.TextSecondary,
                        fontSize = 14.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = manualValue,
                        onValueChange = { manualValue = it },
                        label = { Text("Contact QR/link") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { manualEntry = !manualEntry }) {
                        Text(if (manualEntry) "Use camera" else "Paste link")
                    }
                    TextButton(onClick = onCancel) { Text("Cancel") }
                    if (manualEntry) {
                        Button(onClick = { if (manualValue.isNotBlank()) onScanResult(manualValue.trim()) }) {
                            Text("Add")
                        }
                    }
                }
            }
        }
    }
}

private fun processQRCode(imageProxy: ImageProxy, onResult: (String) -> Unit) {
    try {
        val plane = imageProxy.planes.firstOrNull() ?: return
        val buffer = plane.buffer
        val bytes = ByteArray(imageProxy.width * imageProxy.height)
        val rowData = ByteArray(plane.rowStride)
        for (row in 0 until imageProxy.height) {
            buffer.position(row * plane.rowStride)
            buffer.get(rowData, 0, minOf(plane.rowStride, buffer.remaining()))
            for (column in 0 until imageProxy.width) {
                bytes[row * imageProxy.width + column] = rowData[column * plane.pixelStride]
            }
        }
        val width = imageProxy.width
        val height = imageProxy.height
        val source = com.google.zxing.PlanarYUVLuminanceSource(
            bytes, width, height, 0, 0, width, height, false
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val result = MultiFormatReader().apply {
            setHints(mapOf(com.google.zxing.DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)))
        }.decode(bitmap)
        onResult(result.text)
    } catch (_: Exception) {
    } finally {
        imageProxy.close()
    }
}

@Composable
private fun AddContactDialog(
    onDismiss: () -> Unit,
    onPasteQr: () -> Unit,
    onAdd: (String) -> Unit
) {
    var value by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Tor Contact") },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text("Contact link") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onPasteQr) {
                    Icon(Icons.Default.QrCode, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Scan QR code")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (value.isNotBlank()) onAdd(value.trim()) }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun CenterText(text: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = Color.White.copy(alpha = 0.7f), modifier = Modifier.padding(32.dp))
    }
}
