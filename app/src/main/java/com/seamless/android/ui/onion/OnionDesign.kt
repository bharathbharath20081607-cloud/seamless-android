@file:Suppress("RedundantSuppression", "UNUSED_SUPPRESSION", "DEPRECATION", "unused", "UnusedSymbol", "UnusedImport", "UNUSED_PARAMETER", "UNUSED_VARIABLE", "UNUSED_ANONYMOUS_PARAMETER", "UNUSED_EXPRESSION", "UNUSED_VALUE", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE", "VARIABLE_WITH_REDUNDANT_INITIALIZER", "VariableNeverRead", "AssignedValueIsNeverRead", "CanBeVal", "VarCouldBeVal", "CanBeParameter", "MemberVisibilityCanBePrivate", "SameParameterValue", "RedundantVisibilityModifier", "RedundantModalityModifier", "RedundantUnitReturnType", "RedundantExplicitType", "RedundantNullableReturnType", "RedundantSuspendModifier", "RedundantSamConstructor", "RedundantLambdaArrow", "RedundantIf", "RedundantElseInIf", "ConstantConditionIf", "KotlinConstantConditions", "SENSELESS_COMPARISON", "USELESS_IS_CHECK", "USELESS_CAST", "USELESS_ELVIS", "UnnecessaryVariable", "UnnecessaryParentheses", "UNNECESSARY_SAFE_CALL", "UNNECESSARY_NOT_NULL_ASSERTION", "UNCHECKED_CAST", "NAME_SHADOWING", "CascadeIf", "LiftReturnOrAssignment", "ReplaceWithOperatorAssignment", "ConvertTwoComparisonsToRangeCheck", "SimplifiableCallChain", "UsePropertyAccessSyntax", "RemoveExplicitTypeArguments", "RemoveRedundantQualifierName", "RemoveCurlyBracesFromTemplate", "RemoveEmptyClassBody", "RemoveSingleExpressionStringTemplate", "ReplaceSizeZeroCheckWithIsEmpty", "ReplaceSizeCheckWithIsNotEmpty", "ReplaceIsEmptyWithIfEmpty", "ReplaceGetOrSet", "ReplacePutWithAssignment", "ReplaceJavaStaticMethodWithKotlinAnalog", "ReplaceCallWithBinaryOperator", "MoveVariableDeclarationIntoWhen", "MoveLambdaOutsideParentheses", "JoinDeclarationAndAssignment", "FoldInitializerAndIfToElvis", "ConvertToStringTemplate", "LoopToCallChain", "MapGetWithNotNullAssertionOperator", "NestedLambdaShadowedImplicitParameter", "LocalVariableName", "PrivatePropertyName", "FunctionName", "PropertyName", "ConstPropertyName", "ObjectPropertyName", "ClassName", "EnumEntryName", "SpellCheckingInspection", "GrazieInspection", "MissingPermission", "NotificationPermission", "NewApi", "InlinedApi", "WrongConstant", "HardwareIds", "ScopedStorage", "UnspecifiedRegisterReceiverFlag", "MutableImplicitPendingIntent", "CustomX509TrustManager", "TrustAllX509TrustManager", "BadHostnameVerifier", "WakelockTimeout", "Wakelock", "Recycle", "Range", "ServiceCast", "StaticFieldLeak", "DefaultLocale", "SimpleDateFormat", "ObsoleteSdkInt", "UseKtx", "ApplySharedPref", "AutoboxingStateCreation", "AutoboxingStateValueProperty", "FrequentlyChangedStateReadInComposition", "RememberReturnType", "MutableCollectionMutableState", "ProduceStateDoesNotAssignValue", "UnrememberedMutableState", "UseOfNonLambdaOffsetOverload", "ModifierParameter", "ModifierFactoryUnreferencedReceiver", "ConfigurationScreenWidthHeight", "UnnecessaryArrayInit", "UnnecessaryComposedModifier", "SuspiciousIndentation", "ImplicitSamInstance", "SwitchIntDef", "BatteryLife", "VectorPath", "ContentDescription", "HardcodedText", "SetTextI18n", "UnsafeOptInUsageError", "UnsafeOptInUsageWarning", "RestrictedApi")
package com.seamless.android.ui.onion

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.rememberAsyncImagePainter
import com.seamless.android.call.AudioRoute
import com.seamless.android.data.PrivateGroupEntity
import com.seamless.android.net.OnionContactManager
import com.seamless.android.net.TorContactTrustState
import com.seamless.android.ui.theme.PerceptualColorScience
import com.seamless.android.ui.theme.ThemePreferenceManager
import java.io.File

internal object OnionUi {
    private val isDark: Boolean
        get() = ThemePreferenceManager.isCurrentlyDark

    // Anti-halation Space Graphite Titanium (Dark) & Studio Optical Neutral (Light) canvas
    val Canvas: Color
        get() = if (isDark) Color(0xFF090B10) else Color(0xFFF5F6F8)

    val CanvasRaised: Color
        get() = if (isDark) Color(0xFF11141C) else Color(0xFFFFFFFF)

    val Surface: Color
        get() = if (isDark) Color(0xFF181C26) else Color(0xFFFFFFFF)

    val SurfacePressed: Color
        get() = if (isDark) Color(0xFF222734) else Color(0xFFEBEEF3)

    val Outline: Color
        get() = if (isDark) Color(0xFF2D3446) else Color(0xFFDCE1EA)

    val TextPrimary: Color
        get() = if (isDark) Color(0xFFF2F4F8) else Color(0xFF0B0F17)

    val Accent: Color
        get() = if (isDark) Color(0xFFF2F4F8) else Color(0xFF0B0F17)

    val AccentContent: Color
        get() = if (isDark) Color(0xFF090B10) else Color(0xFFFFFFFF)

    val AccentStrong: Color
        get() = if (isDark) Color(0xFF252B3B) else Color(0xFFE2E6EE)

    // Precision Display P3 Ultramarine (264° low-melanopic) Primary CTA Tokens
    val PrimaryStart: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.58f, 0.195f, 264f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.48f, 0.190f, 264f)
        }

    val PrimaryEnd: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.48f, 0.185f, 264f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.40f, 0.175f, 264f)
        }

    val PrimaryRim: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.84f, 0.115f, 258f, alpha = 0.36f)
        } else {
            Color.White.copy(alpha = 0.30f)
        }

    val OnPrimary: Color = Color(0xFFFFFFFF)

    val AccentBlue: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.73f, 0.145f, 262f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.47f, 0.185f, 264f)
        }

    // Pre-attentive Figure-Ground Outgoing ("Me") Low-Melanopic P3 Ultramarine Sapphire
    val OutgoingStart: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.30f, 0.088f, 264f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.47f, 0.182f, 264f)
        }

    val OutgoingEnd: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.24f, 0.076f, 264f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.39f, 0.168f, 264f)
        }

    val OutgoingBorder: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.73f, 0.145f, 262f, alpha = 0.28f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.32f, 0.130f, 264f, alpha = 0.22f)
        }

    val OutgoingText: Color = Color(0xFFF5F8FF)

    val OutgoingSubtle: Color = Color(0xFFD6E4FF).copy(alpha = 0.78f)

    // Elevated Machined Graphite (Dark) / Studio Optical White (Light) Incoming ("Peer") gradient
    val IncomingStart: Color
        get() = if (isDark) Color(0xFF181C26) else Color(0xFFFFFFFF)

    val IncomingEnd: Color
        get() = if (isDark) Color(0xFF131720) else Color(0xFFF8FAFC)

    val IncomingBorder: Color
        get() = if (isDark) Color(0xFFF2F4F8).copy(alpha = 0.11f) else Color(0xFF0B0F17).copy(alpha = 0.09f)

    val IncomingText: Color
        get() = TextPrimary

    val IncomingSubtle: Color
        get() = TextSecondary

    // 2025-2026 Display P3 M3 Expressive Semantic Tokens (Anti-Chromostereopsis)
    val Online: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.77f, 0.188f, 152f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.50f, 0.155f, 152f)
        }
    val Warning: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.82f, 0.158f, 80f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.54f, 0.142f, 72f)
        }
    val Danger: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.64f, 0.198f, 25f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.52f, 0.200f, 26f)
        }
    val Info: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.75f, 0.148f, 232f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.53f, 0.145f, 236f)
        }
    val Indigo: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.70f, 0.150f, 286f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.48f, 0.175f, 286f)
        }
    val Ember: Color
        get() = if (isDark) {
            PerceptualColorScience.oklchDisplayP3(0.69f, 0.192f, 44f)
        } else {
            PerceptualColorScience.oklchDisplayP3(0.52f, 0.185f, 42f)
        }

    val TextSecondary: Color
        get() = if (isDark) Color(0xFF98A1B3) else Color(0xFF475467)

    val TextMuted: Color = Color(0xFF667085)

    val Corner = RoundedCornerShape(18.dp)

    val Hairline: Color
        get() = if (isDark) Color(0xFFF2F4F8).copy(alpha = 0.10f) else Color(0xFF0B0F17).copy(alpha = 0.08f)
}

@Composable
internal fun OnionPage(content: @Composable () -> Unit) {
    val isDark = ThemePreferenceManager.isCurrentlyDark
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    if (isDark) {
                        listOf(OnionUi.Canvas, Color(0xFF0D1018), OnionUi.Canvas)
                    } else {
                        listOf(Color(0xFFFAFBFD), OnionUi.Canvas, Color(0xFFEDF0F5))
                    }
                )
            )
    ) { content() }
}

@Composable
internal fun OnionStatusChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(color.copy(alpha = 0.36f), color.copy(alpha = 0.14f)),
                start = Offset.Zero,
                end = Offset.Infinite
            ),
            shape = RoundedCornerShape(999.dp)
        ),
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.18f),
        contentColor = color
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            Spacer(Modifier.width(5.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
internal fun OnionAvatar(
    label: String,
    online: Boolean,
    avatarId: String = "aurora",
    size: Dp = 52.dp,
    modifier: Modifier = Modifier,
    avatarPath: String? = null,
    onClick: (() -> Unit)? = null
) {
    val (start, end, mark) = when (avatarId) {
        "ember" -> Triple(Color(0xFFFF7A2F), Color(0xFF9A3412), "✦")
        "tide" -> Triple(Color(0xFF0EA5E9), Color(0xFF0369A1), "◌")
        "orchid" -> Triple(Color(0xFF8B5CF6), Color(0xFF4C1D95), "✧")
        "mint" -> Triple(Color(0xFF10B981), Color(0xFF065F46), "◇")
        "copper" -> Triple(Color(0xFF6366F1), Color(0xFF312E81), "●")
        else -> Triple(Color(0xFF2B6EF6), Color(0xFF1E3A8A), "✦")
    }
    val hasValidPhoto = remember(avatarPath) {
        !avatarPath.isNullOrBlank() &&
            (avatarPath.startsWith("content://") || avatarPath.startsWith("file://") || File(avatarPath).exists())
    }
    val dotSize = (size.value * 0.27f).coerceIn(11f, 15f).dp
    Box(
        modifier = modifier.then(if (onClick != null) Modifier.clickable { onClick() } else Modifier),
        contentAlignment = Alignment.BottomEnd
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(start, end)))
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.28f), Color.White.copy(alpha = 0.06f))
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (hasValidPhoto) {
                val model: Any = if (avatarPath!!.startsWith("/")) File(avatarPath) else android.net.Uri.parse(avatarPath)
                Image(
                    painter = rememberAsyncImagePainter(model = model),
                    contentDescription = label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            } else {
                Text(
                    mark,
                    color = Color.White.copy(alpha = 0.24f),
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.56f).sp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = size * 0.10f, top = size * 0.04f)
                )
                Text(
                    label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: mark,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.38f).sp
                )
            }
        }
        Box(
            modifier = Modifier
                .size(dotSize)
                .clip(CircleShape)
                .background(OnionUi.Canvas)
                .padding(2.dp)
                .clip(CircleShape)
                .background(if (online) OnionUi.Online else OnionUi.TextMuted)
        )
    }
}

/** Enlarges only compact emoji reactions, keeping ordinary messages readable. */
internal fun isExpressiveEmoji(text: String): Boolean {
    val compact = text.trim()
    if (compact.isEmpty() || compact.length > 8) return false
    var index = 0
    while (index < compact.length) {
        val codePoint = Character.codePointAt(compact, index)
        if (codePoint in 0x2600..0x27BF || codePoint in 0x1F000..0x1FAFF) return true
        index += Character.charCount(codePoint)
    }
    return false
}

internal data class ProfilePreviewSpec(
    val title: String,
    val subtitle: String = "",
    val avatarPath: String? = null,
    val avatarId: String = "aurora",
    val online: Boolean = false
)

private fun avatarStyleVisuals(avatarId: String): Triple<Color, Color, String> = when (avatarId) {
    "ember" -> Triple(Color(0xFFFF7A2F), Color(0xFF9A3412), "✦")
    "tide" -> Triple(Color(0xFF0EA5E9), Color(0xFF0369A1), "◌")
    "orchid" -> Triple(Color(0xFF8B5CF6), Color(0xFF4C1D95), "✧")
    "mint" -> Triple(Color(0xFF10B981), Color(0xFF065F46), "◇")
    "copper" -> Triple(Color(0xFF6366F1), Color(0xFF312E81), "●")
    else -> Triple(Color(0xFF2B6EF6), Color(0xFF1E3A8A), "✦")
}

private fun isExistingAvatarRef(avatarPath: String?): Boolean {
    if (avatarPath.isNullOrBlank()) return false
    return avatarPath.startsWith("content://") ||
        avatarPath.startsWith("file://") ||
        File(avatarPath).exists()
}

/**
 * WhatsApp-style floating quick-view profile popup: shows a large square photo preview,
 * contact name scrim, quick action bar, and expands to the full-screen pinch-to-zoom viewer.
 */
@Composable
internal fun WhatsAppProfileQuickDialog(
    spec: ProfilePreviewSpec,
    onDismiss: () -> Unit,
    onExpandFullscreen: () -> Unit,
    onMessageClick: () -> Unit,
    onVoiceCallClick: () -> Unit,
    onVideoCallClick: () -> Unit,
    onInfoClick: () -> Unit = onExpandFullscreen
) {
    val hasValidPhoto = remember(spec.avatarPath) { isExistingAvatarRef(spec.avatarPath) }
    val (start, end, mark) = avatarStyleVisuals(spec.avatarId)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.width(292.dp),
            shape = RoundedCornerShape(20.dp),
            color = OnionUi.CanvasRaised,
            border = BorderStroke(1.dp, OnionUi.Hairline),
            shadowElevation = 24.dp
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .size(292.dp)
                        .background(Brush.linearGradient(listOf(start, end)))
                        .clickable { onExpandFullscreen() }
                ) {
                    if (hasValidPhoto) {
                        val path = spec.avatarPath!!
                        val model: Any = if (path.startsWith("/")) File(path) else android.net.Uri.parse(path)
                        Image(
                            painter = rememberAsyncImagePainter(model = model),
                            contentDescription = spec.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = spec.title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: mark,
                                color = Color.White,
                                fontSize = 92.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                                )
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.title,
                                color = Color.White,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (spec.subtitle.isNotBlank()) {
                                Text(
                                    text = spec.subtitle,
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (spec.online) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(OnionUi.Online)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.48f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "Expand photo",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .background(OnionUi.Surface),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onMessageClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Message",
                            tint = OnionUi.AccentBlue
                        )
                    }
                    IconButton(onClick = onVoiceCallClick) {
                        Icon(
                            imageVector = Icons.Rounded.Call,
                            contentDescription = "Voice Call",
                            tint = OnionUi.Online
                        )
                    }
                    IconButton(onClick = onVideoCallClick) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = "Video Call",
                            tint = OnionUi.Info
                        )
                    }
                    IconButton(onClick = onInfoClick) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Profile info",
                            tint = OnionUi.TextPrimary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-screen WhatsApp-style profile photo viewer with pinch-to-zoom, bounded pan,
 * and double-tap zoom toggle.
 */
@Composable
internal fun FullscreenProfilePhotoViewer(
    title: String,
    avatarPath: String?,
    avatarId: String = "aurora",
    subtitle: String? = null,
    onDismiss: () -> Unit
) {
    val hasValidPhoto = remember(avatarPath) { isExistingAvatarRef(avatarPath) }
    var scale by remember(avatarPath) { mutableFloatStateOf(1f) }
    var offsetX by remember(avatarPath) { mutableFloatStateOf(0f) }
    var offsetY by remember(avatarPath) { mutableFloatStateOf(0f) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(hasValidPhoto, containerW, containerH) {
                        if (!hasValidPhoto) return@pointerInput
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.2f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.5f
                                }
                            }
                        )
                    }
                    .pointerInput(hasValidPhoto, containerW, containerH) {
                        if (!hasValidPhoto) return@pointerInput
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4.5f)
                            scale = newScale
                            if (newScale <= 1.01f) {
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                val maxX = (containerW * (newScale - 1f)) / 2f
                                val maxY = (containerH * (newScale - 1f)) / 2f
                                offsetX = (offsetX + pan.x).coerceIn(-maxX, maxX)
                                offsetY = (offsetY + pan.y).coerceIn(-maxY, maxY)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                if (hasValidPhoto) {
                    val path = avatarPath!!
                    val model: Any = if (path.startsWith("/")) File(path) else android.net.Uri.parse(path)
                    Image(
                        painter = rememberAsyncImagePainter(model = model),
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            }
                    )
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OnionAvatar(
                            label = title,
                            online = false,
                            avatarId = avatarId,
                            size = 220.dp
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "No profile photo set",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 14.sp
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Close",
                        tint = Color.White
                    )
                }
                Spacer(Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val caption = subtitle?.takeIf { it.isNotBlank() }
                        ?: if (hasValidPhoto) "Pinch or double-tap to zoom" else "End-to-End Encrypted"
                    Text(
                        text = caption,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioRoutePickerSheet(
    availableRoutes: Set<AudioRoute>,
    currentRoute: AudioRoute,
    bluetoothDeviceName: String?,
    onSelectRoute: (AudioRoute) -> Unit,
    onDismiss: () -> Unit
) {
    val orderedRoutes = listOf(
        AudioRoute.BLUETOOTH,
        AudioRoute.WIRED_HEADSET,
        AudioRoute.SPEAKER,
        AudioRoute.EARPIECE
    ).filter { it in availableRoutes || it == currentRoute }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OnionUi.CanvasRaised,
        contentColor = OnionUi.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Audio Output",
                color = OnionUi.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Select where call voice is routed",
                color = OnionUi.TextSecondary,
                fontSize = 13.sp
            )
            Spacer(Modifier.height(14.dp))

            orderedRoutes.forEach { route ->
                val selected = route == currentRoute
                val (label, icon) = when (route) {
                    AudioRoute.BLUETOOTH -> (bluetoothDeviceName?.takeIf { it.isNotBlank() } ?: "Bluetooth Audio") to Icons.Default.BluetoothAudio
                    AudioRoute.WIRED_HEADSET -> "Wired Headset" to Icons.Default.Headset
                    AudioRoute.SPEAKER -> "Speakerphone" to Icons.Default.VolumeUp
                    AudioRoute.EARPIECE -> "Phone Earpiece" to Icons.Default.PhoneInTalk
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) OnionUi.AccentBlue.copy(alpha = 0.14f) else OnionUi.Surface)
                        .border(
                            1.dp,
                            if (selected) OnionUi.AccentBlue.copy(alpha = 0.45f) else OnionUi.Hairline,
                            RoundedCornerShape(14.dp)
                        )
                        .clickable {
                            onSelectRoute(route)
                            onDismiss()
                        }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) OnionUi.AccentBlue else OnionUi.TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = label,
                        color = if (selected) OnionUi.AccentBlue else OnionUi.TextPrimary,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 15.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (selected) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Selected",
                            tint = OnionUi.AccentBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ForwardTargetSheet(
    contacts: List<OnionContactManager.OnionContact>,
    groups: List<PrivateGroupEntity>,
    groupAvatars: Map<String, String> = emptyMap(),
    onForward: (selectedContactIds: Set<String>, selectedGroupIds: Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedContactIds by remember { mutableStateOf(emptySet<String>()) }
    var selectedGroupIds by remember { mutableStateOf(emptySet<String>()) }

    val needle = query.trim().lowercase()
    val filteredContacts = remember(contacts, needle) {
        contacts.filter { contact ->
            val trust = contact.effectiveTrustState()
            !contact.requiresRendezvous() &&
                trust != TorContactTrustState.BLOCKED &&
                trust != TorContactTrustState.KEY_CHANGED &&
                (needle.isBlank() ||
                    contact.nickname.lowercase().contains(needle) ||
                    contact.onionAddress.lowercase().contains(needle))
        }
    }
    val filteredGroups = remember(groups, needle) {
        groups.filter { grp ->
            needle.isBlank() || grp.name.lowercase().contains(needle)
        }
    }
    val totalSelected = selectedContactIds.size + selectedGroupIds.size

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = OnionUi.CanvasRaised,
        contentColor = OnionUi.TextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
        ) {
            Text(
                text = "Forward Encrypted Message",
                color = OnionUi.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search contacts or groups") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (filteredContacts.isNotEmpty()) {
                    item(key = "hdr_contacts") {
                        Text(
                            text = "CONTACTS",
                            color = OnionUi.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    items(filteredContacts, key = { "fwd_c_${it.id}" }) { contact ->
                        val checked = contact.id in selectedContactIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (checked) OnionUi.AccentBlue.copy(alpha = 0.12f) else OnionUi.Surface)
                                .clickable {
                                    selectedContactIds = if (checked) {
                                        selectedContactIds - contact.id
                                    } else {
                                        selectedContactIds + contact.id
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OnionAvatar(
                                label = contact.nickname,
                                online = false,
                                avatarId = contact.avatarId,
                                size = 38.dp,
                                avatarPath = contact.avatarPath
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = contact.nickname,
                                    color = OnionUi.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = contact.onionAddress.take(18) + "…",
                                    color = OnionUi.TextSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedContactIds = if (isChecked) {
                                        selectedContactIds + contact.id
                                    } else {
                                        selectedContactIds - contact.id
                                    }
                                }
                            )
                        }
                    }
                }
                if (filteredGroups.isNotEmpty()) {
                    item(key = "hdr_groups") {
                        Text(
                            text = "PRIVATE GROUPS",
                            color = OnionUi.TextMuted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    items(filteredGroups, key = { "fwd_g_${it.groupId}" }) { group ->
                        val checked = group.groupId in selectedGroupIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (checked) OnionUi.AccentBlue.copy(alpha = 0.12f) else OnionUi.Surface)
                                .clickable {
                                    selectedGroupIds = if (checked) {
                                        selectedGroupIds - group.groupId
                                    } else {
                                        selectedGroupIds + group.groupId
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            GroupAvatar(
                                name = group.name,
                                size = 38.dp,
                                avatarPath = groupAvatars[group.groupId]
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = group.name,
                                color = OnionUi.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    selectedGroupIds = if (isChecked) {
                                        selectedGroupIds + group.groupId
                                    } else {
                                        selectedGroupIds - group.groupId
                                    }
                                }
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (totalSelected > 0) {
                            onForward(selectedContactIds, selectedGroupIds)
                        }
                    },
                    enabled = totalSelected > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OnionUi.PrimaryStart,
                        contentColor = OnionUi.OnPrimary
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (totalSelected > 0) "Forward ($totalSelected)" else "Select target")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
internal fun ZoomableChatPhotoDialog(
    photoFile: File,
    title: String = "Encrypted Photo",
    onSave: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            val containerWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val containerHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            var scale by remember(photoFile.absolutePath) { mutableFloatStateOf(1f) }
            var offsetX by remember(photoFile.absolutePath) { mutableFloatStateOf(0f) }
            var offsetY by remember(photoFile.absolutePath) { mutableFloatStateOf(0f) }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(photoFile.absolutePath) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.25f) {
                                    scale = 1f
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    scale = 2.4f
                                }
                            },
                            onTap = {
                                if (scale <= 1.05f) onDismiss()
                            }
                        )
                    }
                    .pointerInput(photoFile.absolutePath, containerWidthPx, containerHeightPx) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val nextScale = (scale * zoom).coerceIn(1f, 4f)
                            val maxOffsetX = (containerWidthPx * (nextScale - 1f)) * 0.5f
                            val maxOffsetY = (containerHeightPx * (nextScale - 1f)) * 0.5f
                            scale = nextScale
                            if (nextScale <= 1.02f) {
                                offsetX = 0f
                                offsetY = 0f
                            } else {
                                offsetX = (offsetX + pan.x).coerceIn(-maxOffsetX, maxOffsetX)
                                offsetY = (offsetY + pan.y).coerceIn(-maxOffsetY, maxOffsetY)
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = rememberAsyncImagePainter(model = photoFile),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offsetX
                            translationY = offsetY
                        }
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.78f), Color.Transparent)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Pinch or double-tap to zoom",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 12.sp
                    )
                }
                if (onSave != null) {
                    IconButton(onClick = onSave) {
                        Icon(Icons.Default.Download, contentDescription = "Save", tint = Color.White)
                    }
                }
            }
        }
    }
}
