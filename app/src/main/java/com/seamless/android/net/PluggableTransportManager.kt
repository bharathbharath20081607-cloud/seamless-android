@file:Suppress("RedundantSuppression", "UNUSED_SUPPRESSION", "DEPRECATION", "unused", "UnusedSymbol", "UnusedImport", "UNUSED_PARAMETER", "UNUSED_VARIABLE", "UNUSED_ANONYMOUS_PARAMETER", "UNUSED_EXPRESSION", "UNUSED_VALUE", "ASSIGNED_BUT_NEVER_ACCESSED_VARIABLE", "VARIABLE_WITH_REDUNDANT_INITIALIZER", "VariableNeverRead", "AssignedValueIsNeverRead", "CanBeVal", "VarCouldBeVal", "CanBeParameter", "MemberVisibilityCanBePrivate", "SameParameterValue", "RedundantVisibilityModifier", "RedundantModalityModifier", "RedundantUnitReturnType", "RedundantExplicitType", "RedundantNullableReturnType", "RedundantSuspendModifier", "RedundantSamConstructor", "RedundantLambdaArrow", "RedundantIf", "RedundantElseInIf", "ConstantConditionIf", "KotlinConstantConditions", "SENSELESS_COMPARISON", "USELESS_IS_CHECK", "USELESS_CAST", "USELESS_ELVIS", "UnnecessaryVariable", "UnnecessaryParentheses", "UNNECESSARY_SAFE_CALL", "UNNECESSARY_NOT_NULL_ASSERTION", "UNCHECKED_CAST", "NAME_SHADOWING", "CascadeIf", "LiftReturnOrAssignment", "ReplaceWithOperatorAssignment", "ConvertTwoComparisonsToRangeCheck", "SimplifiableCallChain", "UsePropertyAccessSyntax", "RemoveExplicitTypeArguments", "RemoveRedundantQualifierName", "RemoveCurlyBracesFromTemplate", "RemoveEmptyClassBody", "RemoveSingleExpressionStringTemplate", "ReplaceSizeZeroCheckWithIsEmpty", "ReplaceSizeCheckWithIsNotEmpty", "ReplaceIsEmptyWithIfEmpty", "ReplaceGetOrSet", "ReplacePutWithAssignment", "ReplaceJavaStaticMethodWithKotlinAnalog", "ReplaceCallWithBinaryOperator", "MoveVariableDeclarationIntoWhen", "MoveLambdaOutsideParentheses", "JoinDeclarationAndAssignment", "FoldInitializerAndIfToElvis", "ConvertToStringTemplate", "LoopToCallChain", "MapGetWithNotNullAssertionOperator", "NestedLambdaShadowedImplicitParameter", "LocalVariableName", "PrivatePropertyName", "FunctionName", "PropertyName", "ConstPropertyName", "ObjectPropertyName", "ClassName", "EnumEntryName", "SpellCheckingInspection", "GrazieInspection", "MissingPermission", "NotificationPermission", "NewApi", "InlinedApi", "WrongConstant", "HardwareIds", "ScopedStorage", "UnspecifiedRegisterReceiverFlag", "MutableImplicitPendingIntent", "CustomX509TrustManager", "TrustAllX509TrustManager", "BadHostnameVerifier", "WakelockTimeout", "Wakelock", "Recycle", "Range", "ServiceCast", "StaticFieldLeak", "DefaultLocale", "SimpleDateFormat", "ObsoleteSdkInt", "UseKtx", "ApplySharedPref", "AutoboxingStateCreation", "AutoboxingStateValueProperty", "FrequentlyChangedStateReadInComposition", "RememberReturnType", "MutableCollectionMutableState", "ProduceStateDoesNotAssignValue", "UnrememberedMutableState", "UseOfNonLambdaOffsetOverload", "ModifierParameter", "ModifierFactoryUnreferencedReceiver", "ConfigurationScreenWidthHeight", "UnnecessaryArrayInit", "UnnecessaryComposedModifier", "SuspiciousIndentation", "ImplicitSamInstance", "SwitchIntDef", "BatteryLife", "VectorPath", "ContentDescription", "HardcodedText", "SetTextI18n", "UnsafeOptInUsageError", "UnsafeOptInUsageWarning", "RestrictedApi")
package com.seamless.android.net

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/**
 * Pluggable Transport Manager
 *
 * Manages transport selection and configuration for censorship circumvention.
 * Coordinates between CensorshipDetector (what transport to use) and
 * TorManager (how to configure Arti with bridges/PTs).
 *
 * Supported transports:
 * - VANILLA:   Direct Tor (no bridges)
 * - OBFS4:     Look-like-nothing — binary bundled as lyrebird
 * - MEEK_LITE: Domain fronting via Azure/CDN
 * - SNOWFLAKE: WebRTC proxies via Snowflake broker
 *
 * Architecture:
 * ```
 * CensorshipDetector → PluggableTransportManager → TorManager
 *   (detect)              (configure)                (apply)
 * ```
 *
 * Based on Briar's pluggable transport integration:
 * https://code.briarproject.org/briar/briar/-/tree/master/briar-android/src/main/java/org/briarproject/briar/android/navdrawer
 */
class PluggableTransportManager private constructor(private val context: Context) {

    companion object {
        private const val TAG = "PluggableTransportMgr"
        private const val PREFS_NAME = "pluggable_transport"
        private const val KEY_MANUAL_STRATEGY = "manual_strategy"
        private const val KEY_AUTO_ENABLED = "auto_detection_enabled"
        private const val KEY_CUSTOM_BRIDGES = "custom_bridges"

        // Verified fallback obfs4 bridges matching Briar onionwrapper-core (bridges-d-zz)
        private val DEFAULT_OBFS4_BRIDGES = listOf(
            "obfs4 192.95.36.142:443 CDF2E852BF539B82BD10E27E9115A31734E378C2 cert=qUVQ0srL1JI/vO6V6m/24anYXiJD3QP2HgzUKQtQ7GRqqUvs7P+tG43RtAqdhLOALP7DJQ iat-mode=1",
            "obfs4 37.218.245.14:38224 D9A82D2F9C2F65A18407B1D2B764F130847F8B5D cert=bjRaMrr1BRiAW8IE9U5z27fQaYgOhX1UCmOpg2pFpoMvo6ZgQMzLsaTzzQNTlm7hNcb+Sg iat-mode=0",
            "obfs4 85.31.186.98:443 011F2599C0E9B27EE74B353155E244813763C3E5 cert=ayq0XzCwhpdysn5o0EyDUbmSOx3X/oTEbzDMvczHOdBJKlvIdHHLJGkZARtT4dcBFArPPg iat-mode=0"
        )

        // Verified fallback meek_lite bridge matching Briar onionwrapper-core (bridges-m-zz, CDN77)
        private val DEFAULT_MEEK_BRIDGES = listOf(
            "meek_lite 192.0.2.20:80 url=https://1314488750.rsc.cdn77.org front=www.phpmyadmin.net utls=HelloRandomizedALPN"
        )

        // WebTunnel bridges must be user-supplied (never ship RFC 3849 documentation IPv6 placeholders)
        private val DEFAULT_WEBTUNNEL_BRIDGES = emptyList<String>()

        // Verified fallback Snowflake bridges matching Briar onionwrapper-core (bridges-s-zz, CDN77 + uncensored STUN)
        private val DEFAULT_SNOWFLAKE_BRIDGES = listOf(
            "snowflake 192.0.2.4:80 8838024498816A039FCBBAB14E6F40A0843051FA fingerprint=8838024498816A039FCBBAB14E6F40A0843051FA url=https://1098762253.rsc.cdn77.org/ fronts=www.cdn77.com,www.phpmyadmin.net ice=stun:stun.antisip.com:3478,stun:stun.epygi.com:3478,stun:stun.uls.co.za:3478,stun:stun.voipgate.com:3478,stun:stun.mixvoip.com:3478,stun:stun.nextcloud.com:3478,stun:stun.bethesda.net:3478,stun:stun.nextcloud.com:443 utls-imitate=hellorandomizedalpn",
            "snowflake 192.0.2.3:80 2B280B23E1107BB62ABFC40DDCC8824814F80A72 fingerprint=2B280B23E1107BB62ABFC40DDCC8824814F80A72 url=https://1098762253.rsc.cdn77.org/ fronts=www.cdn77.com,www.phpmyadmin.net ice=stun:stun.antisip.com:3478,stun:stun.epygi.com:3478,stun:stun.uls.co.za:3478,stun:stun.voipgate.com:3478,stun:stun.mixvoip.com:3478,stun:stun.nextcloud.com:3478,stun:stun.bethesda.net:3478,stun:stun.nextcloud.com:443 utls-imitate=hellorandomizedalpn"
        )

        /**
         * Sanitizes a bridge line, stripping any redundant leading "Bridge " prefix and rejecting
         * control-port injection characters (\r, \n, quotes).
         */
        fun sanitizeBridgeLine(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.isEmpty() || trimmed.length > 1024) return null
            if (trimmed.any { it == '\r' || it == '\n' || it == '"' || it.code < 0x20 }) return null
            val stripped = trimmed.replace(Regex("^(?i:bridge\\s+)+"), "").trim()
            if (stripped.isEmpty() || !stripped.contains(' ')) return null
            return stripped
        }

        /**
         * Returns a sanitized bridge line prefixed with a single "Bridge " keyword suitable
         * for onionwrapper's TorControlConnection.setConf(Collection) (`enableBridges`).
         */
        fun normalizeBridgeLineForControlPort(raw: String): String? {
            val clean = sanitizeBridgeLine(raw) ?: return null
            return "Bridge $clean"
        }

        private fun loadBundledBridges(resourceName: String, maxCount: Int = 6): List<String> {
            return runCatching {
                val stream = PluggableTransportManager::class.java.classLoader
                    ?.getResourceAsStream(resourceName)
                    ?: return emptyList()
                stream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                    lines.mapNotNull(::sanitizeBridgeLine).distinct().take(maxCount).toList()
                }
            }.getOrDefault(emptyList())
        }

        @Volatile
        private var instance: PluggableTransportManager? = null

        fun getInstance(context: Context): PluggableTransportManager {
            return instance ?: synchronized(this) {
                instance ?: PluggableTransportManager(context.applicationContext).also { instance = it }
            }
        }
    }

    /**
     * Transport configuration ready for TorManager
     */
    data class TransportConfig(
        val strategy: CensorshipDetector.TransportStrategy,
        val bridges: List<String>,
        val ptBinaryPath: String?,        // Path to lyrebird binary (for obfs4)
        val extraArgs: Map<String, String> = emptyMap()
    )

    private val censorshipDetector = CensorshipDetector.getInstance(context)
    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private val _currentStrategy = MutableStateFlow(CensorshipDetector.TransportStrategy.VANILLA)
    val currentStrategy: StateFlow<CensorshipDetector.TransportStrategy> = _currentStrategy.asStateFlow()

    private val _transportConfig = MutableStateFlow<TransportConfig?>(null)
    val transportConfig: StateFlow<TransportConfig?> = _transportConfig.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /**
     * Whether auto-detection is enabled (vs manual selection)
     */
    var autoDetectionEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_ENABLED, true)
        set(value) { prefs.edit().putBoolean(KEY_AUTO_ENABLED, value).apply() }

    /**
     * Initialize and detect the best transport.
     * Call this before starting Tor.
     */
    suspend fun initialize(): TransportConfig {
        val strategy = if (autoDetectionEnabled) {
            val result = censorshipDetector.detectBestTransport()
            result.strategy
        } else {
            getManualStrategy()
        }

        return applyStrategy(strategy)
    }

    /**
     * Manually set the transport strategy (disables auto-detection).
     */
    suspend fun setManualStrategy(strategy: CensorshipDetector.TransportStrategy): TransportConfig {
        autoDetectionEnabled = false
        prefs.edit().putString(KEY_MANUAL_STRATEGY, strategy.name).apply()
        return applyStrategy(strategy)
    }

    /**
     * Force auto-detection and apply the result.
     */
    suspend fun autoDetectAndApply(): TransportConfig {
        autoDetectionEnabled = true
        val result = censorshipDetector.forceRedetect()
        return applyStrategy(result.strategy)
    }

    fun setCustomBridges(lines: List<String>) {
        val cleaned = lines.mapNotNull(::sanitizeBridgeLine).distinct().take(16)
        prefs.edit().putString(KEY_CUSTOM_BRIDGES, cleaned.joinToString("\n")).apply()
        val current = _currentStrategy.value
        if (cleaned.isNotEmpty() || current != CensorshipDetector.TransportStrategy.VANILLA) {
            applyStrategy(current)
        }
    }

    fun getCustomBridges(): List<String> {
        val raw = prefs.getString(KEY_CUSTOM_BRIDGES, null).orEmpty()
        return raw.lineSequence().mapNotNull(::sanitizeBridgeLine).distinct().toList()
    }

    /**
     * Apply a transport strategy and generate configuration for TorManager.
     */
    private fun applyStrategy(strategy: CensorshipDetector.TransportStrategy): TransportConfig {
        _currentStrategy.value = strategy
        val customBridges = getCustomBridges()
        val lyrebirdPath = findPtBinary("lyrebird") ?: findPtBinary("obfs4proxy")
        val bundledObfs4 = loadBundledBridges("bridges-d-zz", maxCount = 6).ifEmpty { DEFAULT_OBFS4_BRIDGES }
        val bundledMeek = loadBundledBridges("bridges-m-zz", maxCount = 4).ifEmpty { DEFAULT_MEEK_BRIDGES }
        val bundledSnowflake = loadBundledBridges("bridges-s-zz", maxCount = 4).ifEmpty { DEFAULT_SNOWFLAKE_BRIDGES }

        val config = when (strategy) {
            CensorshipDetector.TransportStrategy.VANILLA -> {
                if (customBridges.isNotEmpty()) {
                    TransportConfig(
                        strategy = strategy,
                        bridges = customBridges,
                        ptBinaryPath = lyrebirdPath
                    )
                } else {
                    TransportConfig(
                        strategy = strategy,
                        bridges = emptyList(),
                        ptBinaryPath = null
                    )
                }
            }

            CensorshipDetector.TransportStrategy.OBFS4 -> {
                TransportConfig(
                    strategy = strategy,
                    bridges = customBridges.ifEmpty { bundledObfs4 },
                    ptBinaryPath = lyrebirdPath,
                    extraArgs = mapOf("TunnelMode" to "obfs4")
                )
            }

            CensorshipDetector.TransportStrategy.WEBTUNNEL -> {
                val webtunnelCustom = customBridges.filter { it.startsWith("webtunnel ", ignoreCase = true) }
                val effectiveBridges = webtunnelCustom.ifEmpty { customBridges.ifEmpty { bundledSnowflake } }
                val effectiveStrategy = if (webtunnelCustom.isNotEmpty()) strategy else CensorshipDetector.TransportStrategy.SNOWFLAKE
                TransportConfig(
                    strategy = effectiveStrategy,
                    bridges = effectiveBridges,
                    ptBinaryPath = lyrebirdPath,
                    extraArgs = mapOf("TunnelMode" to if (webtunnelCustom.isNotEmpty()) "webtunnel" else "snowflake")
                )
            }

            CensorshipDetector.TransportStrategy.MEEK_LITE -> {
                TransportConfig(
                    strategy = strategy,
                    bridges = customBridges.ifEmpty { bundledMeek },
                    ptBinaryPath = lyrebirdPath,
                    extraArgs = mapOf("TunnelMode" to "meek_lite")
                )
            }

            CensorshipDetector.TransportStrategy.SNOWFLAKE -> {
                val snowflakePath = lyrebirdPath ?: findPtBinary("snowflake-client")
                TransportConfig(
                    strategy = strategy,
                    bridges = customBridges.ifEmpty { bundledSnowflake },
                    ptBinaryPath = snowflakePath,
                    extraArgs = mapOf("TunnelMode" to "snowflake")
                )
            }
        }

        _transportConfig.value = config
        Log.i(TAG, "🔧 Transport strategy: ${strategy.name} (${config.bridges.size} bridges)")

        return config
    }

    /**
     * Find a pluggable transport binary in the app's native libs or assets.
     */
    private fun findPtBinary(name: String): String? {
        // Check native libs directory
        val nativeLibDir = context.applicationInfo.nativeLibraryDir
        val candidates = listOf(
            "$nativeLibDir/lib${name}.so",
            "$nativeLibDir/$name",
            "${context.filesDir}/pt/$name",
            "${context.filesDir}/pt/lib${name}.so"
        )

        for (path in candidates) {
            val file = java.io.File(path)
            if (file.exists() && file.canExecute()) {
                Log.d(TAG, "Found PT binary: $path")
                return path
            }
        }

        Log.w(TAG, "⚠️ PT binary '$name' not found (transports requiring it may not work)")
        return null
    }

    /**
     * Get the manually selected strategy.
     */
    private fun getManualStrategy(): CensorshipDetector.TransportStrategy {
        val name = prefs.getString(KEY_MANUAL_STRATEGY, null)
        return try {
            if (name != null) CensorshipDetector.TransportStrategy.valueOf(name)
            else CensorshipDetector.TransportStrategy.VANILLA
        } catch (e: Exception) {
            CensorshipDetector.TransportStrategy.VANILLA
        }
    }

    /**
     * Generate a torrc-compatible bridge configuration string.
     * This can be passed to Tor/Arti as bridge configuration.
     */
    fun generateBridgeConfig(): String {
        val config = _transportConfig.value ?: return ""
        if (config.bridges.isEmpty()) return ""

        val sb = StringBuilder()
        sb.appendLine("UseBridges 1")

        // Add sanitized bridge lines (single "Bridge " prefix)
        for (bridge in config.bridges) {
            normalizeBridgeLineForControlPort(bridge)?.let { sb.appendLine(it) }
        }

        // Add client transport plugin if needed
        if (config.ptBinaryPath != null) {
            val transport = when (config.strategy) {
                CensorshipDetector.TransportStrategy.OBFS4 -> "obfs4"
                CensorshipDetector.TransportStrategy.WEBTUNNEL -> "webtunnel"
                CensorshipDetector.TransportStrategy.MEEK_LITE -> "meek_lite"
                CensorshipDetector.TransportStrategy.SNOWFLAKE -> "snowflake"
                else -> return sb.toString()
            }
            sb.appendLine("ClientTransportPlugin $transport exec ${config.ptBinaryPath}")
        }

        return sb.toString()
    }

    /**
     * Get available transport strategies with their status.
     */
    fun getAvailableStrategies(): List<StrategyInfo> {
        val lyrebirdAvailable = (findPtBinary("lyrebird") ?: findPtBinary("obfs4proxy")) != null
        return CensorshipDetector.TransportStrategy.values().map { strategy ->
            val available = when (strategy) {
                CensorshipDetector.TransportStrategy.VANILLA -> true
                CensorshipDetector.TransportStrategy.OBFS4 -> lyrebirdAvailable
                CensorshipDetector.TransportStrategy.WEBTUNNEL -> lyrebirdAvailable
                CensorshipDetector.TransportStrategy.MEEK_LITE -> lyrebirdAvailable
                CensorshipDetector.TransportStrategy.SNOWFLAKE -> lyrebirdAvailable || findPtBinary("snowflake-client") != null
            }

            StrategyInfo(
                strategy = strategy,
                available = available,
                active = strategy == _currentStrategy.value,
                description = censorshipDetector.getStrategyDescription(strategy)
            )
        }
    }

    data class StrategyInfo(
        val strategy: CensorshipDetector.TransportStrategy,
        val available: Boolean,
        val active: Boolean,
        val description: String
    )
}
