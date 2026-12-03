package com.seeless.ai.speech

import android.app.Application
import android.content.Intent
import android.util.Log
import com.seeless.ai.speech.action.ActionOrchestrator
import com.seeless.ai.speech.ai.AiPreferences
import com.seeless.ai.speech.ai.AiRepository
import com.seeless.ai.speech.ai.HttpOpenAiCompatibleAiProvider
import com.seeless.ai.speech.ai.PassthroughAiProvider
import com.seeless.ai.speech.capture.CaptureCoordinator
import com.seeless.ai.speech.capture.ClipboardSessionMonitor
import com.seeless.ai.speech.core.LatestClipboardSnapshot
import com.seeless.ai.speech.capture.TextCaptureEngine
import com.seeless.ai.speech.clipboard.ClipboardCaptureNotifier
import com.seeless.ai.speech.capture.ClipboardTextCapture
import com.seeless.ai.speech.core.PlaybackCommand
import com.seeless.ai.speech.playback.dispatchFully
import com.seeless.ai.speech.core.ActiveTextHolder
import com.seeless.ai.speech.core.InMemoryActiveTextHolder
import com.seeless.ai.speech.entitlement.DevTestEntitlementSource
import com.seeless.ai.speech.entitlement.EntitlementPlan
import com.seeless.ai.speech.entitlement.EntitlementResolver
import com.seeless.ai.speech.overlay.BubbleSidebarAppearance
import com.seeless.ai.speech.overlay.BubbleSidebarPreset
import com.seeless.ai.speech.overlay.SmartSidebarOverlayManager
import com.seeless.ai.speech.overlay.SmartBubbleController
import com.seeless.ai.speech.playback.DefaultPlaybackController
import com.seeless.ai.speech.playback.PlaybackController
import com.seeless.ai.speech.playback.PlaybackForegroundService
import com.seeless.ai.speech.reader.ReaderSettingsStore
import com.seeless.ai.speech.reader.SpeechProviderSpeaker
import com.seeless.ai.speech.ui.lite.LiteReaderOverlayManager
import com.seeless.ai.speech.providersandroid.AndroidTtsEngineDiscovery
import com.seeless.ai.speech.providersandroid.AndroidTtsSpeechProvider
import com.seeless.ai.speech.providersapi.DefaultProviderResolver
import com.seeless.ai.speech.providersapi.FallbackSpeechProvider
import com.seeless.ai.speech.providersapi.ProviderResolver
import com.seeless.ai.speech.providersapi.SpeechProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SeeLessApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ttsMutex = Mutex()

    lateinit var featurePreferences: AppFeaturePreferences
        private set
    lateinit var activeTextHolder: ActiveTextHolder
        private set
    lateinit var captureCoordinator: CaptureCoordinator
        private set
    lateinit var providerResolver: ProviderResolver
        private set
    lateinit var speechProvider: SpeechProvider
        private set
    lateinit var playbackController: PlaybackController
        private set
    lateinit var smartBubbleController: SmartBubbleController
    lateinit var liteReaderOverlay: LiteReaderOverlayManager
    /** One reader settings object shared by the Lite overlay + Read tab. */
    val readerSettingsStore = ReaderSettingsStore()

    // Read tab's reader pause (registered by ReadScreen; null until shown).
    var fullReaderPause: (() -> Unit)? = null
    // Tab the main app should open on (Lite in-app button → Read):
    // set from the launch intent, consumed by the root pager once it
    // scrolls there.
    private val _requestedTabIndex = MutableStateFlow<Int?>(null)
    val requestedTabIndex: StateFlow<Int?> = _requestedTabIndex.asStateFlow()

    /** Queue a tab switch (no-op for unknown names). */
    fun requestOpenTab(tab: String?) {
        openTabIndex(tab)?.let { _requestedTabIndex.value = it }
    }

    /** Clear the queued tab switch after the pager has scrolled to it. */
    fun consumeOpenTabRequest() {
        _requestedTabIndex.value = null
    }
    lateinit var entitlementResolver: EntitlementResolver
    private lateinit var sidebarOverlay: SmartSidebarOverlayManager
        private set
    lateinit var aiPreferences: AiPreferences
        private set
    lateinit var aiRepository: AiRepository
        private set
    lateinit var actionOrchestrator: ActionOrchestrator
        private set
    private var clipboardMonitor: ClipboardSessionMonitor? = null
    lateinit var latestClipboardSnapshot: LatestClipboardSnapshot
        private set
    lateinit var textCaptureEngine: TextCaptureEngine
        private set

    data class EngineUiRow(
        val packageName: String,
        val label: String,
        val discovered: Boolean,
        val usable: Boolean,
        val detail: String,
    )

    enum class TtsReadyState {
        TTS_INITIALIZING,
        TTS_READY,
        NO_USABLE_ENGINE,
        PROVIDER_UNAVAILABLE,
    }

    data class TtsSelectionState(
        val readyState: TtsReadyState = TtsReadyState.TTS_INITIALIZING,
        val modeAuto: Boolean = true,
        val selectedPackage: String? = null,
        val selectedLabel: String? = null,
        val statusMessage: String = "Discovering TTS engines…",
        val engines: List<EngineUiRow> = emptyList(),
    )

    private val _ttsSelection = MutableStateFlow(TtsSelectionState())
    val ttsSelection: StateFlow<TtsSelectionState> = _ttsSelection.asStateFlow()

    private val _masterActive = MutableStateFlow(true)
    val masterActive: StateFlow<Boolean> = _masterActive.asStateFlow()

    private val _themeMode = MutableStateFlow(AppFeaturePreferences.THEME_SYSTEM)
    val themeMode: StateFlow<String> = _themeMode.asStateFlow()

    /** Dev-only Dark page background HEX (#RRGGBB); empty = no override. */
    private val _customDarkBackgroundHex = MutableStateFlow("")
    val customDarkBackgroundHex: StateFlow<String> = _customDarkBackgroundHex.asStateFlow()

    /** Currently bound live provider (may be null while initializing). */
    private var boundProvider: AndroidTtsSpeechProvider? = null

    /** Last discovery snapshot for UI (package → label). */
    private var discoveredLabels: Map<String, String> = emptyMap()

    override fun onCreate() {
        super.onCreate()
        featurePreferences = AppFeaturePreferences(this)
        _masterActive.value = featurePreferences.active
        _themeMode.value = featurePreferences.themeMode
        _customDarkBackgroundHex.value = featurePreferences.customDarkBackgroundHex

        activeTextHolder = InMemoryActiveTextHolder()
        captureCoordinator = CaptureCoordinator(
            clipboardCapture = ClipboardTextCapture(this),
            activeTextHolder = activeTextHolder,
        )

        providerResolver = DefaultProviderResolver(initial = emptyList(), preferred = null)
        speechProvider = FallbackSpeechProvider(providerResolver, primaryId = null)
        playbackController = DefaultPlaybackController(
            speechProvider,
            activeTextHolder,
            onPlayStarting = { pauseReaders() },
        )

        aiPreferences = AiPreferences(this)
        val cfg = aiPreferences.load()
        val aiProvider = if (cfg.apiKey.isNotBlank()) {
            HttpOpenAiCompatibleAiProvider { aiPreferences.load() }
        } else {
            PassthroughAiProvider()
        }
        aiRepository = AiRepository(aiProvider)
        actionOrchestrator = ActionOrchestrator(activeTextHolder, playbackController, aiRepository)

        lateinit var bubbleController: SmartBubbleController
        val overlay = SmartSidebarOverlayManager(
            context = this,
            onTap = {
                if (!isPipelineActive()) {
                    android.util.Log.i("SeeLessSidebar", "PIPELINE_BLOCKED active=false")
                    return@SmartSidebarOverlayManager
                }
                bubbleController.onUserTap()
            },
            onLongPress = {
                if (!isPipelineActive()) return@SmartSidebarOverlayManager
                bubbleController.onUserLongPress()
            },
            onDismissRequest = { bubbleController.onUserDismiss() },
            appearanceProvider = { bubbleSidebarAppearanceFromPrefs() },
        )
        bubbleController = SmartBubbleController(
            activeTextHolder = activeTextHolder,
            playbackController = playbackController,
            scope = appScope,
            overlay = overlay,
            onCaptureClipboardNow = { requestFocusedClipboardCapture() },
            onReplayActiveText = { speakCurrentActiveText() },
            onStopPlayback = {
                playbackController.stop()
                android.util.Log.i("SeeLessCapture", "STOP_REQUEST via_menu")
            },
            onOpenMainApp = { openMainApp() },
            // Fast Read (step 9): tap mode reads the shared bubbleMode pref;
            // a Fast Read tap captures via the focused activity and opens Lite.
            isFastReadMode = {
                featurePreferences.bubbleMode == AppFeaturePreferences.MODE_FAST_READ
            },
            onCaptureForFastRead = { requestFocusedClipboardCapture(fastRead = true) },
            bubbleModeLabel = {
                if (featurePreferences.bubbleMode == AppFeaturePreferences.MODE_FAST_READ) {
                    "Fast Read"
                } else {
                    "Speak"
                }
            },
            onToggleBubbleMode = {
                val next = if (featurePreferences.bubbleMode == AppFeaturePreferences.MODE_FAST_READ) {
                    AppFeaturePreferences.MODE_SPEAK
                } else {
                    AppFeaturePreferences.MODE_FAST_READ
                }
                featurePreferences.bubbleMode = next
                if (next == AppFeaturePreferences.MODE_FAST_READ) "Fast Read" else "Speak"
            },
        )
        sidebarOverlay = overlay
        smartBubbleController = bubbleController
        // Lite reader overlay (Fast Read): same provider as Speak, one voice
        // both ways (reader start stops Speak; Speak start pauses readers).
        // Supplier, not the instance: the live provider is bound after TTS
        // discovery, so Lite must resolve it at speak time, not at startup.
        liteReaderOverlay = LiteReaderOverlayManager(
            context = this,
            speaker = SpeechProviderSpeaker { speechProvider },
            scope = appScope,
            settingsStore = readerSettingsStore,
            onSpeechStarting = { playbackController.stop() },
            // Lite in-app button: open the main app straight to the
            // Read tab (Manh 2026-12-03; corrected from Speak — the
            // reading panel's natural destination is Read); bubble +
            // launcher stay as-is.
            onOpenMainApp = { openMainApp(TAB_READ) },
        )
        entitlementResolver = EntitlementResolver(
            DevTestEntitlementSource(
                enabled = { featurePreferences.devPaidFeaturesEnabled },
                testPlan = {
                    when (featurePreferences.devTestPlan) {
                        AppFeaturePreferences.PLAN_PLUS -> EntitlementPlan.PLUS
                        AppFeaturePreferences.PLAN_PRO -> EntitlementPlan.PRO
                        else -> EntitlementPlan.FREE
                    }
                },
            ),
        )
        applyMasterAndBubbleGates()
        smartBubbleController.startObserving()
        // M1: surface available for capture when Active+Bubble ON
        applyMasterAndBubbleGates()

        ClipboardCaptureNotifier.ensureChannel(this)
        latestClipboardSnapshot = LatestClipboardSnapshot()
        clipboardMonitor = ClipboardSessionMonitor(
            context = this,
            captureCoordinator = captureCoordinator,
            snapshot = latestClipboardSnapshot,
            scope = appScope,
            isEnabled = { mayProcessClipboard() },
            onReadBlocked = {
                // Background read blocked is expected; AutoSpeak uses focused Activity path.
                if (mayProcessClipboard() && !mayAutoSpeak()) {
                    ClipboardCaptureNotifier.showClipAvailable(this)
                }
            },
            onSessionCreated = { text ->
                // Only used when promoteActiveText=true (manual capture path inside monitor)
                ClipboardCaptureNotifier.cancel(this)
                notifyActiveTextChanged()
            },
            onClipChangedEvent = {
                // M2 Simple: AutoSpeak ON → same M1 focused capture pipeline
                if (mayAutoSpeak()) {
                    android.util.Log.i("SeeLessCapture", "AUTOSPEAK_CANDIDATE")
                    requestAutoSpeakCapture()
                } else {
                    android.util.Log.i("SeeLessCapture", "CLIP_EVENT AutoSpeak=OFF no_auto_capture")
                }
            },
        )
        textCaptureEngine = TextCaptureEngine(
            coordinator = captureCoordinator,
            clipboardMonitor = clipboardMonitor,
            isPipelineActive = { mayProcessClipboard() },
        )
        android.util.Log.i("SeeLessCapture", "engine_created active=${featurePreferences.active}")

        // Active ON must register listener at process start — not only via manual UI.
        if (featurePreferences.active) {
            clipboardMonitor?.start()
        } else {
            android.util.Log.i("SeeLessCapture", "monitoring_deferred active=OFF")
        }

        playbackController.state
            .onEach { state ->
                if (!isPipelineActive()) {
                    PlaybackForegroundService.update(this, "SeeLess", state)
                    smartBubbleController.hideOnlyUi()
                    return@onEach
                }
                PlaybackForegroundService.update(
                    this,
                    activeTextHolder.current?.value ?: "SeeLess",
                    state,
                )
                smartBubbleController.refresh()
            }
            .launchIn(appScope)

        appScope.launch { bootstrapTtsEngines() }
    }

    // Open the main app (bubble menu + Lite topbar): bring the launch
    // Activity to the front, never force a new task. `tab` names a tab
    // to open on (Lite in-app button → Speak); null opens as-is
    // (launcher, bubble menu).
    private fun openMainApp(tab: String? = null) {
        runCatching {
            val launch = packageManager.getLaunchIntentForPackage(packageName)
                ?: android.content.Intent(this, MainActivity::class.java)
            if (tab != null) launch.putExtra(EXTRA_OPEN_TAB, tab)
            launch.addFlags(
                android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                    android.content.Intent.FLAG_ACTIVITY_REORDER_TO_FRONT,
            )
            startActivity(launch)
        }.onFailure {
            android.util.Log.w("SeeLessSidebar", "OPEN_APP failed: ${it.message}")
        }
    }

    /** Master gate: Active ON and not in forced-off path. */
    fun isPipelineActive(): Boolean = featurePreferences.active

    /** Idempotent: start listener if Active ON, stop if OFF. Call from Activity resume. */
    fun ensureClipboardMonitoring() {
        if (featurePreferences.active) {
            clipboardMonitor?.start()
            android.util.Log.i("SeeLessCapture", "ensureClipboardMonitoring active=ON")
        } else {
            clipboardMonitor?.stop()
            android.util.Log.i("SeeLessCapture", "ensureClipboardMonitoring active=OFF")
        }
    }

    fun setMasterActive(on: Boolean) {
        featurePreferences.active = on
        _masterActive.value = on
        applyMasterAndBubbleGates()
        if (!on) {
            // Stop SeeLess playback and hide bubble; do not reset other settings
            clipboardMonitor?.stop()
            runCatching { playbackController.stop() }
            smartBubbleController.hideOnlyUi()
            Log.i(TAG, "Active=OFF pipeline gated")
        } else {
            Log.i(TAG, "Active=ON pipeline enabled")
            clipboardMonitor?.start()
            smartBubbleController.refresh()
        }
    }

    fun setSmartBubbleEnabled(on: Boolean) {
        featurePreferences.smartBubbleEnabled = on
        applyMasterAndBubbleGates()
        if (!on) smartBubbleController.hideOnlyUi() else smartBubbleController.refresh()
    }

    
    fun setThemeMode(mode: String) {
        featurePreferences.themeMode = mode
        _themeMode.value = mode
    }

    /** Dev-only: set or clear Dark background HEX override (empty = reset). */
    fun setCustomDarkBackgroundHex(hex: String) {
        featurePreferences.customDarkBackgroundHex = hex
        _customDarkBackgroundHex.value = hex
    }

    /** Build SpeakOptions from persisted voice controls (Voices tab). */

    fun bubbleSidebarAppearanceFromPrefs(): BubbleSidebarAppearance {
        val preset = when (featurePreferences.bubbleSidebarPreset) {
            AppFeaturePreferences.PRESET_DARK,
            AppFeaturePreferences.PRESET_MILK, // legacy "Milk" → Dark
            -> BubbleSidebarPreset.DARK
            AppFeaturePreferences.PRESET_PEARL -> BubbleSidebarPreset.PEARL
            AppFeaturePreferences.PRESET_PURPLE -> BubbleSidebarPreset.PURPLE
            else -> BubbleSidebarPreset.BLUE
        }
        return BubbleSidebarAppearance(
            preset = preset,
            opacity = featurePreferences.bubbleSidebarOpacity,
            autoRotate = featurePreferences.bubbleSidebarAutoRotate,
            rotateIntervalMs = featurePreferences.bubbleSidebarRotateIntervalMs,
        )
    }

    fun notifyBubbleSidebarAppearanceChanged() {
        if (::sidebarOverlay.isInitialized) {
            sidebarOverlay.refreshAppearance()
        }
        if (::smartBubbleController.isInitialized) {
            smartBubbleController.refresh()
        }
    }

    fun defaultSpeakOptions(): com.seeless.ai.speech.providersapi.SpeakOptions {
        val lang = when (featurePreferences.speakingLanguage) {
            AppFeaturePreferences.SPEAK_LANG_VI -> "vi"
            AppFeaturePreferences.SPEAK_LANG_EN -> "en"
            else -> null
        }
        // Experiment OFF → never use manual voice IDs (Default / Auto-pick)
        val voice = if (!featurePreferences.voiceExperimentEnabled) {
            null
        } else {
            when (featurePreferences.speakingLanguage) {
                AppFeaturePreferences.SPEAK_LANG_VI -> featurePreferences.voiceViName
                AppFeaturePreferences.SPEAK_LANG_EN -> featurePreferences.voiceEnName
                else -> featurePreferences.selectedVoiceName
            }
        }
        return com.seeless.ai.speech.providersapi.SpeakOptions(
            speechRate = featurePreferences.speechRate,
            pitch = featurePreferences.speechPitch,
            voiceId = voice,
            languageTag = lang,
        )
    }

    fun setAutoSpeakEnabled(on: Boolean) {
        featurePreferences.autoSpeakEnabled = on
    }

    suspend fun listBoundVoices(): List<com.seeless.ai.speech.providersapi.VoiceInfo> {
        return try {
            speechProvider.listVoices()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun setSelectedVoiceName(name: String, languageTag: String?) {
        featurePreferences.setSelectedVoice(name, languageTag)
        applyPreferredVoiceToProvider()
    }

    private fun applyMasterAndBubbleGates() {
        val active = featurePreferences.active
        val bubble = featurePreferences.smartBubbleEnabled
        smartBubbleController.featureEnabled = active && bubble
        if (!active || !bubble) {
            smartBubbleController.hideOnlyUi()
        }
    }

    /**
     * Whether clipboard / auto-speak paths may create new speech work.
     */
    fun mayProcessClipboard(): Boolean =
        featurePreferences.active

    fun setSelectedVoice(voiceId: String, languageTag: String?, displayName: String?) {
        featurePreferences.setSelectedVoice(displayName ?: voiceId, languageTag)
        applyPreferredVoiceToProvider()
        android.util.Log.i("SeeLessVoice", "selected name=${displayName ?: voiceId} lang=$languageTag")
    }

    fun applyPreferredVoiceToProvider() {
        val name = featurePreferences.selectedVoiceName
        boundProvider?.preferredVoiceName = name
    }

    /** Load voices from the currently bound Android TTS provider. Callback on Main. */
    fun loadVoicesForSettings(onResult: (List<com.seeless.ai.speech.providersapi.VoiceInfo>) -> Unit) {
        appScope.launch {
            val list = try {
                boundProvider?.listVoices().orEmpty()
            } catch (_: Throwable) {
                emptyList()
            }
            onResult(list)
        }
    }

    fun mayAutoSpeak(): Boolean =
        featurePreferences.active && featurePreferences.autoSpeakEnabled

    fun isTtsReady(): Boolean =
        _ttsSelection.value.readyState == TtsReadyState.TTS_READY

    fun setTtsAuto() {
        val wasManual = !featurePreferences.isTtsAuto()
        featurePreferences.setTtsAuto()
        if (wasManual) {
            featurePreferences.clearSelectedVoices()
            applyPreferredVoiceToProvider()
            android.util.Log.i(TAG, "provider_mode=auto cleared_stale_voices")
        }
        appScope.launch { bootstrapTtsEngines() }
    }

    fun setTtsManual(enginePackage: String) {
        val previous = featurePreferences.ttsManualPackage
        val wasAuto = featurePreferences.isTtsAuto()
        val packageChanged = wasAuto || previous != enginePackage
        featurePreferences.setTtsManual(enginePackage)
        if (packageChanged) {
            // Stale voice names from another engine must not remain selected.
            featurePreferences.clearSelectedVoices()
            applyPreferredVoiceToProvider()
            android.util.Log.i(
                TAG,
                "provider_package_changed previous=${previous ?: "auto"} new=$enginePackage cleared_stale_voices",
            )
        }
        appScope.launch { bootstrapTtsEngines() }
    }

    private suspend fun bootstrapTtsEngines() = ttsMutex.withLock {
        _ttsSelection.value = _ttsSelection.value.copy(
            readyState = TtsReadyState.TTS_INITIALIZING,
            statusMessage = "Discovering TTS engines…",
        )

        // Release previous bound engine
        boundProvider?.shutdown()
        boundProvider = null

        val discovered = AndroidTtsEngineDiscovery.discover(this)
        discoveredLabels = discovered.associate { it.packageName to it.label }
        val ranked = AndroidTtsEngineDiscovery.rankPackages(discovered.map { it.packageName })
        val rows = mutableListOf<EngineUiRow>()

        // Probe each discovered engine once (init → status → shutdown) for UI usability
        val usablePackages = mutableListOf<String>()
        for (pkg in ranked) {
            val label = discoveredLabels[pkg] ?: pkg
            val probe = AndroidTtsSpeechProvider(this, pkg, label)
            probe.ensureInitialized()
            val ok = probe.awaitReady(8_000L)
            probe.shutdown()
            if (ok) usablePackages.add(pkg)
            rows.add(
                EngineUiRow(
                    packageName = pkg,
                    label = label,
                    discovered = true,
                    usable = ok,
                    detail = if (ok) "Available" else "Init failed",
                ),
            )
            Log.i(TAG, "probe package=$pkg usable=$ok")
        }
        for (pkg in AndroidTtsEngineDiscovery.RANKING) {
            if (rows.none { it.packageName == pkg }) {
                // Prefer PackageManager label (localized) over hard-coded English names.
                val label = AndroidTtsEngineDiscovery.applicationLabel(this, pkg, pkg)
                rows.add(
                    EngineUiRow(
                        packageName = pkg,
                        label = label,
                        discovered = false,
                        usable = false,
                        detail = "Not discovered",
                    ),
                )
            }
        }

        val wantAuto = featurePreferences.isTtsAuto()
        val manualPkg = featurePreferences.ttsManualPackage

        val targetPkg: String? = when {
            wantAuto -> usablePackages.firstOrNull()
            else -> manualPkg
        }

        if (wantAuto && targetPkg == null) {
            providerResolver = DefaultProviderResolver(emptyList(), null)
            speechProvider = FallbackSpeechProvider(providerResolver, null)
            (playbackController as DefaultPlaybackController).setProvider(speechProvider)
            _ttsSelection.value = TtsSelectionState(
                readyState = TtsReadyState.NO_USABLE_ENGINE,
                modeAuto = true,
                selectedPackage = null,
                selectedLabel = null,
                statusMessage = "NO_USABLE_ENGINE",
                engines = rows,
            )
            Log.e(TAG, "NO_USABLE_ENGINE")
            return@withLock
        }

        if (!wantAuto && targetPkg != null) {
            // Manual: bind only that package; no silent fallback
            val label = discoveredLabels[targetPkg] ?: targetPkg
            val provider = AndroidTtsSpeechProvider(this, targetPkg, label)
            provider.ensureInitialized()
            val ok = provider.awaitReady(8_000L)
            if (!ok) {
                provider.shutdown()
                providerResolver = DefaultProviderResolver(emptyList(), null)
                speechProvider = FallbackSpeechProvider(providerResolver, null)
                (playbackController as DefaultPlaybackController).setProvider(speechProvider)
                _ttsSelection.value = TtsSelectionState(
                    readyState = TtsReadyState.PROVIDER_UNAVAILABLE,
                    modeAuto = false,
                    selectedPackage = targetPkg,
                    selectedLabel = label,
                    statusMessage = "PROVIDER_UNAVAILABLE — $label (OnInit failed). Retry or choose another / Auto.",
                    engines = rows,
                )
                Log.w(TAG, "manual unavailable package=$targetPkg")
                return@withLock
            }
            bindLiveProvider(provider, rows, modeAuto = false)
            return@withLock
        }

        // Auto: bind first usable only
        if (targetPkg != null) {
            val label = discoveredLabels[targetPkg] ?: targetPkg
            val provider = AndroidTtsSpeechProvider(this, targetPkg, label)
            provider.ensureInitialized()
            val ok = provider.awaitReady(8_000L)
            if (!ok) {
                provider.shutdown()
                _ttsSelection.value = TtsSelectionState(
                    readyState = TtsReadyState.NO_USABLE_ENGINE,
                    modeAuto = true,
                    statusMessage = "NO_USABLE_ENGINE",
                    engines = rows,
                )
                return@withLock
            }
            bindLiveProvider(provider, rows, modeAuto = true)
        }
    }

    private fun bindLiveProvider(
        provider: AndroidTtsSpeechProvider,
        rows: List<EngineUiRow>,
        modeAuto: Boolean,
    ) {
        boundProvider = provider
        provider.preferredVoiceName = featurePreferences.selectedVoiceName
        // Register only the selected provider — no silent multi-fallback in manual
        providerResolver = DefaultProviderResolver(
            initial = listOf(provider),
            preferred = provider.id,
        )
        speechProvider = if (modeAuto) {
            FallbackSpeechProvider(providerResolver, primaryId = provider.id)
        } else {
            // Manual: direct provider only (no fallback chain)
            provider
        }
        (playbackController as DefaultPlaybackController).setProvider(speechProvider)
        _ttsSelection.value = TtsSelectionState(
            readyState = TtsReadyState.TTS_READY,
            modeAuto = modeAuto,
            selectedPackage = provider.id.removePrefix("android-tts:"),
            selectedLabel = provider.displayName,
            statusMessage = if (modeAuto) {
                "Ready — Auto → ${provider.displayName}"
            } else {
                "Ready — Manual → ${provider.displayName}"
            },
            engines = rows,
        )
        Log.i(TAG, "bound package=${provider.id} modeAuto=$modeAuto")
    }

    suspend fun tryCaptureClipboardFromUserGesture(): Boolean {
        if (!mayProcessClipboard()) return false
        val ok = clipboardMonitor?.captureNowIfAllowed() == true
        if (ok) {
            ClipboardCaptureNotifier.cancel(this)
            notifyActiveTextChanged()
        }
        return ok
    }


    /**
     * M1 explicit Capture Clipboard Now from Bubble/Menu (overlay has no window focus).
     * Launches a transient focused Activity so Android allows getPrimaryClip().
     * Does not depend on OnPrimaryClipChangedListener / background snapshot.
     */
    /** Debounce AutoSpeak launches so rapid clipboard events do not stack activities. */
    @Volatile
    private var lastAutoSpeakLaunchElapsedMs: Long = 0L

    /**
     * M2 Simple: AutoSpeak trigger — reuse M1 focused capture (ClipboardCaptureActivity).
     * Does not read clipboard in background.
     */
    fun requestAutoSpeakCapture() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastAutoSpeakLaunchElapsedMs < 1_500L) {
            android.util.Log.i("SeeLessCapture", "AUTOSPEAK_DEBOUNCE")
            return
        }
        lastAutoSpeakLaunchElapsedMs = now
        android.util.Log.i("SeeLessCapture", "AUTOSPEAK_REQUEST")
        requestFocusedClipboardCapture()
    }

    fun requestFocusedClipboardCapture(fastRead: Boolean = false): Boolean {
        if (!isPipelineActive()) {
            android.util.Log.i("SeeLessCapture", "CAPTURE_ACTIVITY_LAUNCH blocked active=OFF")
            return false
        }
        return try {
            val intent = Intent(this, com.seeless.ai.speech.clipboard.ClipboardCaptureActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_NO_ANIMATION or
                        Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP,
                )
                if (fastRead) putExtra(EXTRA_OPEN_LITE_READER, true)
            }
            startActivity(intent)
            android.util.Log.i("SeeLessCapture", "CAPTURE_ACTIVITY_LAUNCH")
            true
        } catch (t: Throwable) {
            android.util.Log.e(
                "SeeLessCapture",
                "CAPTURE_ACTIVITY_LAUNCH_FAILED ${t.javaClass.simpleName}: ${t.message}",
            )
            false
        }
    }

    /**
     * M1 primary Smart Bubble command:
     * Speak From Clipboard → ActiveText → Speak from beginning.
     * Tap and menu Capture share this pipeline but do opposite modes:
     * tap does the current mode, menu Capture does the other one.
     * Returns false if clipboard could not be read or text unusable.
     */
    suspend fun captureClipboardNowAndSpeak(): Boolean {
        val text = captureClipboardNow() ?: return false
        if (!isTtsReady()) {
            android.util.Log.w("SeeLessCapture", "tts_not_ready after capture")
            return true
        }
        android.util.Log.i("SeeLessCapture", "PLAY_REQUEST len=${text.length}")
        val result = playbackController.play(text, defaultSpeakOptions())
        android.util.Log.i("SeeLessCapture", "PLAY_RESULT ok=${result is com.seeless.ai.speech.core.DomainResult.Ok}")
        return result is com.seeless.ai.speech.core.DomainResult.Ok
    }

    /** Capture Clipboard Now → ActiveText, no Speak (Fast Read opens Lite instead). */
    suspend fun captureClipboardNowForRead(): String? = captureClipboardNow()

    // Shared capture half of captureClipboardNowAndSpeak: focused clipboard
    // read → ActiveText; returns the text, or null when nothing usable.
    private suspend fun captureClipboardNow(): String? {
        if (!isPipelineActive()) {
            android.util.Log.i("SeeLessCapture", "captureClipboardNow blocked active=OFF")
            return null
        }
        android.util.Log.i("SeeLessCapture", "CAPTURE_NOW_ENTER")
        val snapLen = if (::latestClipboardSnapshot.isInitialized)
            latestClipboardSnapshot.peek()?.length ?: -1 else -1
        android.util.Log.i(
            "SeeLessCapture",
            "SNAPSHOT_STATE available=${snapLen >= 0 && snapLen > 0} len=${snapLen.coerceAtLeast(0)}",
        )
        val ok = clipboardMonitor?.captureNowIfAllowed() == true
        if (!ok) {
            val eng = runCatching {
                textCaptureEngine.captureClipboardFocused()
            }.getOrNull()
            val engOk = eng is com.seeless.ai.speech.core.DomainResult.Ok
            android.util.Log.i("SeeLessCapture", "CAPTURE_NOW_FAILED monitor=false engine=$engOk")
            if (!engOk) return null
        } else {
            android.util.Log.i("SeeLessCapture", "CAPTURE_NOW_SUCCESS")
        }
        notifyActiveTextChanged()
        val text = activeTextHolder.current?.value
        if (text.isNullOrBlank()) {
            android.util.Log.w("SeeLessCapture", "CAPTURE_NOW_FAILED no_ActiveText")
            return null
        }
        return text
    }

    /** Pause both readers (Lite + Read tab) before Speak starts (one voice). */
    fun pauseReaders() {
        liteReaderOverlay.pauseReading()
        fullReaderPause?.invoke()
    }

    /** Speak current ActiveText from beginning (Replay / Share-ProcessText). */
    suspend fun speakCurrentActiveText(): Boolean {
        if (!isPipelineActive() || !isTtsReady()) return false
        val text = activeTextHolder.current?.value ?: return false
        val result = playbackController.play(text, defaultSpeakOptions())
        return result is com.seeless.ai.speech.core.DomainResult.Ok
    }

    fun notifyActiveTextChanged() {
        if (!isPipelineActive()) {
            smartBubbleController.hideOnlyUi()
            return
        }
        smartBubbleController.refresh()
    }

    companion object {
        private const val TAG = "SeeLessApp"
        /** Capture-activity extra: open Lite with the text instead of Speaking. */
        const val EXTRA_OPEN_LITE_READER = "extra_open_lite_reader"
        /** Main-activity extra: open the app on a named tab. */
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        /** Tab name for the Read tab (index 1 in SeeLessAppRoot's Tabs). */
        const val TAB_READ = "read"

        // Tab index for an open-tab request; null = no tab (open as-is).
        // Only Read is mapped for now — the Lite in-app button targets
        // it; unknown names are ignored, never crash the open.
        fun openTabIndex(tab: String?): Int? = when (tab) {
            TAB_READ -> 1
            else -> null
        }
    }
}
