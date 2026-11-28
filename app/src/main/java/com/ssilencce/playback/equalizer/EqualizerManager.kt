/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.playback.equalizer

import android.annotation.SuppressLint
import android.content.Context
import android.media.audiofx.AudioEffect
import android.util.Log
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.media3.common.util.UnstableApi
import com.ssilencce.R
import com.ssilencce.core.audio.AudioOutputObserver
import com.ssilencce.core.model.audiodevice.AudioDevice
import com.ssilencce.core.model.audiodevice.AudioDeviceType
import com.ssilencce.core.model.equalizer.BalanceState
import com.ssilencce.core.model.equalizer.BassBoostState
import com.ssilencce.core.model.equalizer.CompressorState
import com.ssilencce.core.model.equalizer.EqBandCapabilities
import com.ssilencce.core.model.equalizer.EqBandFrequencies
import com.ssilencce.core.model.equalizer.EqBandResampler
import com.ssilencce.core.model.equalizer.EqEngineMode
import com.ssilencce.core.model.equalizer.EqOutputAssociationPolicy
import com.ssilencce.core.model.equalizer.EqProfile
import com.ssilencce.core.model.equalizer.EqSession
import com.ssilencce.core.model.equalizer.EqSession.SessionType
import com.ssilencce.core.model.equalizer.EqState
import com.ssilencce.core.model.equalizer.LimiterState
import com.ssilencce.core.model.equalizer.LoudnessGainState
import com.ssilencce.core.model.equalizer.ReplayGainState
import com.ssilencce.core.model.equalizer.ReverbPreset
import com.ssilencce.core.model.equalizer.ReverbSettings
import com.ssilencce.core.model.equalizer.ReverbState
import com.ssilencce.core.model.equalizer.SystemEqualizer
import com.ssilencce.core.model.equalizer.TempoState
import com.ssilencce.core.model.equalizer.VirtualizerState
import com.ssilencce.core.model.equalizer.VolumeState
import com.ssilencce.core.model.equalizer.autoeq.AutoEqProfile
import com.ssilencce.core.screencast.ActiveScreencastDisplay
import com.ssilencce.core.screencast.ScreencastDisplayStateHolder
import com.ssilencce.data.model.replaygain.ReplayGainMode
import com.ssilencce.extensions.files.getFormattedFileName
import com.ssilencce.extensions.utilities.toEnum
import com.ssilencce.playback.cast.CastStreamAudioEffectsState
import com.ssilencce.playback.cast.CastStreamCompressor
import com.ssilencce.playback.cast.CastStreamEqBand
import com.ssilencce.playback.cast.CastStreamEqSettings
import com.ssilencce.playback.cast.CastStreamLimiter
import com.ssilencce.playback.effects.ReverbController
import com.ssilencce.playback.equalizer.engine.BasicEQEngine
import com.ssilencce.playback.equalizer.engine.DynamicsProcessingEngine
import com.ssilencce.playback.equalizer.engine.EQEngine
import com.ssilencce.playback.processor.BalanceAudioProcessor
import com.ssilencce.playback.processor.MonoAudioProcessor
import com.ssilencce.playback.processor.ReplayGainAudioProcessor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

val Context.eqDataStore by preferencesDataStore("equalizer")

@OptIn(FlowPreview::class)
@androidx.annotation.OptIn(UnstableApi::class)
class EqualizerManager(
    private val context: Context,
    private val balanceProcessor: BalanceAudioProcessor,
    private val replayGainProcessor: ReplayGainAudioProcessor,
    private val monoProcessor: MonoAudioProcessor,
    private val reverbController: ReverbController,
    audioOutputObserver: AudioOutputObserver,
    private val screencastDisplayState: ScreencastDisplayStateHolder,
) {
    private val eqScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var eqEngine: EQEngine? = null

    val activeScreencastDisplay = screencastDisplayState.activeDisplay

    private var screencastProfileOverride: ScreencastProfileOverride? = null

    val eqState =
        combine(
            audioOutputObserver.bitPerfectState,
            context.eqDataStore.data,
        ) { bitPerfectState, prefs ->
            val engineMode =
                prefs[Keys.EQ_ENGINE_MODE]
                    ?.toEnum<EqEngineMode>()
                    ?: EqEngineMode.Auto

            val disableReason =
                when {
                    bitPerfectState.isActive -> EqState.DisableReason.BitPerfect
                    prefs[Keys.AUDIO_OFFLOAD] == true -> EqState.DisableReason.AudioOffload
                    else -> null
                }

            EqState(
                supported = prefs[Keys.EQ_SUPPORTED] ?: false,
                enabled = prefs[Keys.EQ_ENABLED] ?: false,
                disableReason = disableReason,
                preferredBandCount = prefs[Keys.EQ_BAND_COUNT] ?: engineMode.defaultBandCount,
                engineMode = engineMode,
                proMode = prefs[Keys.EQ_PRO_MODE_ENABLED] ?: false,
            )
        }.stateIn(eqScope, SharingStarted.Eagerly, EqState.Unspecified)

    val eqCustomProfile =
        combine(
            eqState.filterNot { it == EqState.Unspecified },
            context.eqDataStore.data,
        ) { eqState, prefs ->
            val json = prefs[Keys.CUSTOM_PRESET].orEmpty().trim()
            runCatching {
                Json.decodeFromString<EqProfile>(json)
            }.getOrElse { null }
                ?.takeIf { it.isValid }
                ?: getEmptyCustomProfile(eqState.preferredBandCount)
        }.stateIn(eqScope, SharingStarted.Eagerly, getEmptyCustomProfile(0))

    val eqProfiles =
        context.eqDataStore.data
            .map { prefs ->
                val json = prefs[Keys.PRESETS].orEmpty().trim()
                runCatching {
                    Json.decodeFromString<List<EqProfile>>(json)
                }.getOrElse {
                    emptyList()
                }
            }.stateIn(eqScope, SharingStarted.Eagerly, emptyList())

    val eqCurrentProfile =
        combine(
            eqState.filterNot { it == EqState.Unspecified },
            eqProfiles,
            context.eqDataStore.data,
        ) { state, profiles, prefs ->
            val json = prefs[Keys.PRESET].orEmpty().trim()
            runCatching {
                Json.decodeFromString<EqProfile>(json)
            }.getOrElse {
                profiles.firstOrNull()
                    ?: getEmptyCustomProfile(state.preferredBandCount)
            }
        }.stateIn(eqScope, SharingStarted.Eagerly, getEmptyCustomProfile(0))

    val autoEqProfiles =
        context.eqDataStore.data
            .map { prefs ->
                val json = prefs[Keys.AUTO_EQ_PROFILES].orEmpty().trim()
                runCatching {
                    Json.decodeFromString<List<AutoEqProfile>>(json)
                }.getOrElse {
                    emptyList()
                }
            }.stateIn(eqScope, SharingStarted.Eagerly, emptyList())

    val loudnessGainState =
        context.eqDataStore.data
            .map { prefs ->
                LoudnessGainState(
                    supported = prefs[Keys.LOUDNESS_SUPPORTED] ?: false,
                    enabled = prefs[Keys.LOUDNESS_ENABLED] ?: false,
                    gainInDb = prefs[Keys.LOUDNESS_GAIN] ?: MINIMUM_LOUDNESS_GAIN,
                    gainRange = MINIMUM_LOUDNESS_GAIN..MAXIMUM_LOUDNESS_GAIN,
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, LoudnessGainState.Unspecified)

    val bassBoostState =
        context.eqDataStore.data
            .map { prefs ->
                BassBoostState(
                    supported = prefs[Keys.BASS_BOOST_SUPPORTED] ?: false,
                    enabled = prefs[Keys.BASS_BOOST_ENABLED] ?: false,
                    strength = prefs[Keys.BASS_BOOST_STRENGTH] ?: 0f,
                    strengthRange = BASSBOOST_MIN_STRENGTH..BASSBOOST_MAX_STRENGTH,
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, BassBoostState.Unspecified)

    val virtualizerState =
        context.eqDataStore.data
            .map { prefs ->
                VirtualizerState(
                    supported = prefs[Keys.VIRTUALIZER_SUPPORTED] ?: false,
                    enabled = prefs[Keys.VIRTUALIZER_ENABLED] ?: false,
                    strength = prefs[Keys.VIRTUALIZER_STRENGTH] ?: 0f,
                    strengthRange = VIRTUALIZER_MIN_STRENGTH..VIRTUALIZER_MAX_STRENGTH,
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, VirtualizerState.Unspecified)

    val tempoState =
        context.eqDataStore.data
            .map { prefs ->
                TempoState(
                    speed = prefs[Keys.SPEED] ?: 1f,
                    speedRange = MIN_SPEED..MAX_SPEED,
                    pitch = prefs[Keys.PITCH] ?: 1f,
                    pitchRange = MIN_PITCH..MAX_PITCH,
                    isFixedPitch = prefs[Keys.IS_FIXED_PITCH] ?: true,
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, TempoState.Unspecified)

    val volumeState =
        context.eqDataStore.data
            .map { prefs ->
                VolumeState(
                    currentVolume = prefs[Keys.VOLUME] ?: 1f,
                    volumeRange = MIN_VOLUME..MAX_VOLUME,
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, VolumeState.Unspecified)

    val balanceState =
        context.eqDataStore.data
            .map { prefs ->
                BalanceState(
                    center = prefs[Keys.CENTER_BALANCE] ?: 0f,
                    range = -MAX_VOLUME..MAX_VOLUME,
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, BalanceState.Unspecified)

    val replayGainState =
        context.eqDataStore.data
            .map { prefs ->
                ReplayGainState(
                    mode = prefs[Keys.REPLAYGAIN_MODE]?.toEnum<ReplayGainMode>() ?: ReplayGainMode.Off,
                    preamp = prefs[Keys.REPLAYGAIN_PREAMP] ?: 0f,
                    preampWithoutGain = prefs[Keys.REPLAYGAIN_PREAMP_WITHOUT_GAIN] ?: 0f,
                    useEmbeddedTags = prefs[Keys.REPLAYGAIN_USE_EMBEDDED_TAGS] ?: true,
                    preventClipping = prefs[Keys.REPLAYGAIN_PREVENT_CLIPPING] ?: true,
                    headroomDb = prefs[Keys.REPLAYGAIN_HEADROOM] ?: 0f,
                    constantVolume = prefs[Keys.REPLAYGAIN_CONSTANT_VOLUME] ?: false,
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, ReplayGainState.Unspecified)

    val monoOutput =
        context.eqDataStore.data
            .map { prefs -> prefs[Keys.MONO_OUTPUT] ?: false }
            .stateIn(eqScope, SharingStarted.Eagerly, false)

    val reverbState =
        context.eqDataStore.data
            .map { prefs ->
                val preset = ReverbPreset.fromName(prefs[Keys.REVERB_PRESET])
                val defaultSettings = ReverbSettings.forPreset(preset)
                ReverbState(
                    supported = prefs[Keys.REVERB_SUPPORTED] ?: false,
                    enabled = prefs[Keys.REVERB_ENABLED] ?: false,
                    preset = preset,
                    settings =
                        ReverbSettings(
                            roomLevel = prefs[Keys.REVERB_ROOM_LEVEL] ?: defaultSettings.roomLevel,
                            roomHfLevel = prefs[Keys.REVERB_ROOM_HF_LEVEL] ?: defaultSettings.roomHfLevel,
                            decayTimeMs = prefs[Keys.REVERB_DECAY_TIME] ?: defaultSettings.decayTimeMs,
                            decayHfRatio = prefs[Keys.REVERB_DECAY_HF_RATIO] ?: defaultSettings.decayHfRatio,
                            reflectionsLevel = prefs[Keys.REVERB_REFLECTIONS_LEVEL] ?: defaultSettings.reflectionsLevel,
                            reflectionsDelayMs = prefs[Keys.REVERB_REFLECTIONS_DELAY] ?: defaultSettings.reflectionsDelayMs,
                            reverbLevel = prefs[Keys.REVERB_LEVEL] ?: defaultSettings.reverbLevel,
                            reverbDelayMs = prefs[Keys.REVERB_DELAY] ?: defaultSettings.reverbDelayMs,
                            diffusion = prefs[Keys.REVERB_DIFFUSION] ?: defaultSettings.diffusion,
                            density = prefs[Keys.REVERB_DENSITY] ?: defaultSettings.density,
                        ),
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, ReverbState.Unspecified)

    val compressorState =
        context.eqDataStore.data
            .map { prefs ->
                CompressorState(
                    enabled = prefs[Keys.COMPRESSOR_ENABLED] ?: false,
                    attackTimeMs = prefs[Keys.COMPRESSOR_ATTACK] ?: CompressorState.Unspecified.attackTimeMs,
                    attackTimeRange = CompressorState.Unspecified.attackTimeRange,
                    releaseTimeMs = prefs[Keys.COMPRESSOR_RELEASE] ?: CompressorState.Unspecified.releaseTimeMs,
                    releaseTimeRange = CompressorState.Unspecified.releaseTimeRange,
                    kneeWidth = prefs[Keys.COMPRESSOR_KNEE] ?: CompressorState.Unspecified.kneeWidth,
                    kneeWidthRange = CompressorState.Unspecified.kneeWidthRange,
                    noiseGateThreshold = prefs[Keys.COMPRESSOR_NOISE_GATE] ?: CompressorState.Unspecified.noiseGateThreshold,
                    noiseGateThresholdRange = CompressorState.Unspecified.noiseGateThresholdRange,
                    preGain = prefs[Keys.COMPRESSOR_PRE_GAIN] ?: CompressorState.Unspecified.preGain,
                    preGainRange = CompressorState.Unspecified.preGainRange,
                    postGain = prefs[Keys.COMPRESSOR_POST_GAIN] ?: CompressorState.Unspecified.postGain,
                    postGainRange = CompressorState.Unspecified.postGainRange,
                    ratio = prefs[Keys.COMPRESSOR_RATIO] ?: CompressorState.Unspecified.ratio,
                    ratioRange = CompressorState.Unspecified.ratioRange,
                    expanderRatio = prefs[Keys.COMPRESSOR_EXPANDER_RATIO] ?: CompressorState.Unspecified.expanderRatio,
                    expanderRatioRange = CompressorState.Unspecified.expanderRatioRange,
                    threshold = prefs[Keys.COMPRESSOR_THRESHOLD] ?: CompressorState.Unspecified.threshold,
                    thresholdRange = CompressorState.Unspecified.thresholdRange,
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, CompressorState.Unspecified)

    val limiterState =
        context.eqDataStore.data
            .map { prefs ->
                LimiterState(
                    enabled = prefs[Keys.LIMITER_ENABLED] ?: false,
                    attackTimeMs = prefs[Keys.LIMITER_ATTACK] ?: LimiterState.Unspecified.attackTimeMs,
                    attackTimeRange = LimiterState.Unspecified.attackTimeRange,
                    releaseTimeMs = prefs[Keys.LIMITER_RELEASE] ?: LimiterState.Unspecified.releaseTimeMs,
                    releaseTimeRange = LimiterState.Unspecified.releaseTimeRange,
                    postGain = prefs[Keys.LIMITER_POST_GAIN] ?: LimiterState.Unspecified.postGain,
                    postGainRange = LimiterState.Unspecified.postGainRange,
                    ratio = prefs[Keys.LIMITER_RATIO] ?: LimiterState.Unspecified.ratio,
                    ratioRange = LimiterState.Unspecified.ratioRange,
                    threshold = prefs[Keys.LIMITER_THRESHOLD] ?: LimiterState.Unspecified.threshold,
                    thresholdRange = LimiterState.Unspecified.thresholdRange,
                )
            }.stateIn(eqScope, SharingStarted.Eagerly, LimiterState.Unspecified)

    val bitPerfectAudio =
        context.eqDataStore.data
            .map { prefs -> prefs[Keys.BIT_PERFECT] ?: false }
            .stateIn(eqScope, SharingStarted.Eagerly, false)

    val audioOffload =
        context.eqDataStore.data
            .map { prefs -> prefs[Keys.BIT_PERFECT] != true && prefs[Keys.AUDIO_OFFLOAD] == true }
            .stateIn(eqScope, SharingStarted.Eagerly, false)

    val audioFloatOutput =
        context.eqDataStore.data
            .map { prefs -> prefs[Keys.AUDIO_FLOAT_OUTPUT] ?: false }
            .stateIn(eqScope, SharingStarted.Eagerly, false)

    val skipSilence =
        context.eqDataStore.data
            .map { prefs -> prefs[Keys.SKIP_SILENCE] ?: false }
            .stateIn(eqScope, SharingStarted.Eagerly, false)

    private val _bandCapabilities = MutableStateFlow(EqBandCapabilities.Empty)
    val bandCapabilities: StateFlow<EqBandCapabilities> get() = _bandCapabilities

    var eqSession = EqSession(SessionType.Internal, NO_SESSION_ID, false)
        private set

    init {
        eqState
            .filterNot { it == EqState.Unspecified }
            .debounce(100)
            .onEach { newState ->
                val isDisabled = newState.isDisabledByReason
                if (newState.usesSystemEqualizer && eqEngine != null) {
                    eqEngine?.release()
                    eqEngine = null
                    setBandCapabilities(EqBandCapabilities.Empty)
                }
                if (eqEngine == null && eqSession.id != NO_SESSION_ID && !isDisabled &&
                    !newState.usesSystemEqualizer
                ) {
                    eqEngine =
                        createEngine(
                            mode = newState.engineMode,
                            sessionId = eqSession.id,
                            bandCount = newState.preferredBandCount,
                        )
                }
                if (!isDisabled) {
                    if (newState.isUsable) {
                        setSession(eqSession.copy(type = SessionType.Internal), newState)
                    } else {
                        setSession(eqSession.copy(type = SessionType.External), newState)
                    }
                } else {
                    setSessionIsActive(false, newState)
                }
                reverbController.update(
                    sessionId = eqSession.id,
                    effectsAllowed = !isDisabled,
                    enabled = reverbState.value.isUsable,
                    settings = reverbState.value.settings,
                )
            }.launchIn(eqScope)

        balanceState
            .debounce(50)
            .onEach { balanceState ->
                balanceProcessor.setBalance(balanceState.left, balanceState.right)
            }.flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        replayGainState
            .filterNot { it == ReplayGainState.Unspecified }
            .debounce(50)
            .onEach { state ->
                replayGainProcessor.useEmbeddedTags = state.useEmbeddedTags
                replayGainProcessor.constantVolume = state.constantVolume
                replayGainProcessor.preventClipping = state.preventClipping
                replayGainProcessor.headroomDb = state.headroomDb
                if (state.mode.isOn) {
                    replayGainProcessor.mode = state.mode
                    replayGainProcessor.preAmpGain = state.preamp
                    replayGainProcessor.preAmpGainWithoutTag = state.preampWithoutGain
                } else {
                    replayGainProcessor.mode = ReplayGainMode.Off
                    replayGainProcessor.preAmpGain = 0f
                    replayGainProcessor.preAmpGainWithoutTag = 0f
                }
            }.flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        combine(
            monoOutput,
            audioOutputObserver.bitPerfectState,
        ) { mono, bitPerfect -> mono && !bitPerfect.isActive }
            .debounce(50)
            .onEach { monoProcessor.isMonoEnabled = it }
            .launchIn(eqScope)

        if (context.resources.getBoolean(R.bool.enable_cast_playback)) {
            combine(
                eqState.filterNot { it == EqState.Unspecified },
                eqCurrentProfile,
                bandCapabilities,
                bassBoostState,
                virtualizerState,
            ) { state, profile, capabilities, bassBoost, virtualizer ->
                val usable = state.isUsable
                CastStreamEqBase(
                    usable = usable,
                    bands = if (usable) castStreamBands(state, profile, capabilities) else emptyList(),
                    bassBoostDb =
                        if (usable && bassBoost.isUsable) {
                            (bassBoost.strength / BASSBOOST_MAX_STRENGTH * CAST_STREAM_MAX_BASS_BOOST_DB)
                                .coerceIn(0f, CAST_STREAM_MAX_BASS_BOOST_DB)
                        } else {
                            0f
                        },
                    virtualizerStrength =
                        if (usable && virtualizer.isUsable) {
                            (virtualizer.strength / VIRTUALIZER_MAX_STRENGTH).coerceIn(0f, 1f)
                        } else {
                            0f
                        },
                    supportsDynamics = state.engineMode == EqEngineMode.DynamicsProcessing,
                    proMode = state.proMode,
                )
            }.combine(
                combine(loudnessGainState, compressorState, limiterState) { loudness, compressor, limiter ->
                    Triple(loudness, compressor, limiter)
                },
            ) { base, (loudness, compressor, limiter) ->
                if (!base.usable) {
                    CastStreamEqSettings()
                } else {
                    CastStreamEqSettings(
                        bands = base.bands,
                        bassBoostDb = base.bassBoostDb,
                        virtualizerStrength = base.virtualizerStrength,
                        loudnessGainDb =
                            if (loudness.isUsable) {
                                loudness.gainInDb.coerceIn(0f, CAST_STREAM_MAX_LOUDNESS_DB)
                            } else {
                                0f
                            },
                        compressor =
                            if (base.supportsDynamics && base.proMode && compressor.enabled) {
                                CastStreamCompressor(
                                    thresholdDb = compressor.threshold,
                                    ratio = compressor.ratio,
                                    attackMs = compressor.attackTimeMs,
                                    releaseMs = compressor.releaseTimeMs,
                                    kneeDb = compressor.kneeWidth,
                                    noiseGateThresholdDb = compressor.noiseGateThreshold,
                                    expanderRatio = compressor.expanderRatio,
                                    preGainDb = compressor.preGain,
                                    postGainDb = compressor.postGain,
                                )
                            } else {
                                null
                            },
                        limiter =
                            if (base.supportsDynamics && base.proMode && limiter.enabled) {
                                CastStreamLimiter(
                                    thresholdDb = limiter.threshold,
                                    ratio = limiter.ratio,
                                    attackMs = limiter.attackTimeMs,
                                    releaseMs = limiter.releaseTimeMs,
                                    postGainDb = limiter.postGain,
                                )
                            } else {
                                null
                            },
                    )
                }
            }.debounce(CAST_STREAM_EQ_DEBOUNCE_MS)
                .onEach { CastStreamAudioEffectsState.updateEq(it) }
                .launchIn(eqScope)
        }

        reverbState
            .filterNot { it == ReverbState.Unspecified }
            .debounce(50)
            .onEach { state ->
                reverbController.update(
                    sessionId = eqSession.id,
                    effectsAllowed = !eqState.value.isDisabledByReason,
                    enabled = state.isUsable,
                    settings = state.settings,
                )
            }.flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        bitPerfectAudio
            .debounce(100)
            .onEach { bitPerfectEnabled ->
                audioOutputObserver.setBitPerfectEnabled(bitPerfectEnabled)
            }.flowOn(Dispatchers.Main)
            .launchIn(eqScope)

        combine(
            audioOutputObserver.audioDevice,
            eqProfiles,
            eqState.filterNot { it == EqState.Unspecified },
            screencastDisplayState.activeDisplay,
        ) { device, profiles, state, display ->
            OutputAssociationSnapshot(
                device = device,
                profiles = profiles,
                state = state,
                activeDisplay = display,
            )
        }.debounce(100)
            .onEach { snapshot ->
                setCurrentDevice(
                    currentDevice = snapshot.device,
                    profiles = snapshot.profiles,
                    currentState = snapshot.state,
                    activeDisplay = snapshot.activeDisplay,
                )
            }.flowOn(IO)
            .launchIn(eqScope)
    }

    @SuppressLint("NewApi")
    suspend fun initializeEqualizer(
        engineMode: EqEngineMode = this.eqState.value.engineMode,
    ) = withContext(IO) {
        try {
            val effects = AudioEffect.queryEffects().orEmpty()
            var migratedBandCount = false
            context.eqDataStore.edit { prefs ->
                val eqInitialized = prefs[Keys.EQ_INITIALIZED]
                if (eqInitialized != true) {
                    prefs[Keys.EQ_ENGINE_MODE] = engineMode.ordinal
                    prefs[Keys.PRESETS] =
                        Json.encodeToString(
                            getPresetsByBandCount(engineMode.defaultBandCount),
                        )
                    prefs[Keys.EQ_INITIALIZED] = true
                }
                prefs[Keys.EQ_SUPPORTED] =
                    if (engineMode.usesInAppEngine) {
                        effects.any {
                            it.type == engineMode.type
                        }
                    } else {
                        SystemEqualizer.isAvailable(context)
                    }
                prefs[Keys.VIRTUALIZER_SUPPORTED] =
                    effects.any {
                        it.type == AudioEffect.EFFECT_TYPE_VIRTUALIZER
                    }
                prefs[Keys.BASS_BOOST_SUPPORTED] =
                    effects.any {
                        it.type == AudioEffect.EFFECT_TYPE_BASS_BOOST
                    }
                prefs[Keys.LOUDNESS_SUPPORTED] =
                    effects.any {
                        it.type == AudioEffect.EFFECT_TYPE_LOUDNESS_ENHANCER
                    }
                prefs[Keys.REVERB_SUPPORTED] =
                    effects.any {
                        it.type == AudioEffect.EFFECT_TYPE_ENV_REVERB
                    }
                if (engineMode == EqEngineMode.DynamicsProcessing) {
                    migratedBandCount = migrateLegacyBandCount(prefs)
                }
            }
            if (migratedBandCount) {
                // Let the eqState emission recreate the engine with the migrated band count.
                eqEngine?.release()
                eqEngine = null
            }
        } catch (e: Exception) {
            Log.e(TAG, "The EQ couldn't be initialized. Maybe audio effects aren't available on this device?", e)
        }
    }

    private fun migrateLegacyBandCount(prefs: MutablePreferences): Boolean {
        val storedBandCount = prefs[Keys.EQ_BAND_COUNT] ?: return false
        if (EqBandFrequencies.isSupported(storedBandCount)) return false

        val targetBandCount = EqBandFrequencies.closestBandCount(storedBandCount)
        val sourceFrequencies =
            EqBandFrequencies.forBandCount(storedBandCount)
                ?: EqBandFrequencies.logSpaced(storedBandCount)
        val targetFrequencies = EqBandFrequencies.forBandCount(targetBandCount) ?: return false

        prefs[Keys.EQ_BAND_COUNT] = targetBandCount
        resampleStoredProfile(
            json = prefs[Keys.PRESET],
            storedBandCount = storedBandCount,
            sourceFrequenciesInHz = sourceFrequencies,
            targetFrequenciesInHz = targetFrequencies,
        )?.let { prefs[Keys.PRESET] = it }
        resampleStoredProfile(
            json = prefs[Keys.CUSTOM_PRESET],
            storedBandCount = storedBandCount,
            sourceFrequenciesInHz = sourceFrequencies,
            targetFrequenciesInHz = targetFrequencies,
        )?.let { prefs[Keys.CUSTOM_PRESET] = it }
        return true
    }

    private fun resampleStoredProfile(
        json: String?,
        storedBandCount: Int,
        sourceFrequenciesInHz: IntArray,
        targetFrequenciesInHz: IntArray,
    ): String? {
        if (json.isNullOrBlank()) return json
        return runCatching {
            val profile = Json.decodeFromString<EqProfile>(json)
            if (!profile.isValid || profile.numberOfBands != storedBandCount) {
                json
            } else {
                Json.encodeToString(
                    profile.copy(
                        levels =
                            EqBandResampler.resample(
                                levels = profile.levels,
                                sourceFrequenciesInHz = sourceFrequenciesInHz,
                                targetFrequenciesInHz = targetFrequenciesInHz,
                            ),
                    ),
                )
            }
        }.getOrDefault(json)
    }

    fun release() {
        setSession(EqSession(SessionType.Internal, NO_SESSION_ID, false))
        eqEngine?.release()
        eqEngine = null
        reverbController.update(
            sessionId = NO_SESSION_ID,
            effectsAllowed = false,
            enabled = false,
            settings = reverbState.value.settings,
        )
        monoProcessor.isMonoEnabled = false
    }

    fun isProfileNameAvailable(profileName: String): Boolean = eqProfiles.value.none { it.name.equals(profileName, ignoreCase = true) }

    fun isAutoEqProfileNameAvailable(profileName: String): Boolean = autoEqProfiles.value.none { it.name.equals(profileName, ignoreCase = true) }

    fun getNewExportName(): String = getFormattedFileName("SsilencceEQ", "json")

    fun getEmptyCustomProfile(bandCount: Int): EqProfile = EqProfile(EqProfile.CUSTOM_PRESET_NAME, FloatArray(bandCount), isCustom = true)

    fun getNewProfileFromCustom(
        profileName: String,
        associatedDevices: Set<AudioDeviceType>,
        associatedDeviceKeys: Set<String> = emptySet(),
        associatedDisplayKeys: Set<String> = emptySet(),
    ): EqProfile =
        eqCustomProfile.value.copy(
            name = profileName,
            associations = associatedDevices,
            associatedDeviceKeys = associatedDeviceKeys,
            associatedDisplayKeys = associatedDisplayKeys,
            isCustom = false,
            isAutoEq = false,
        )

    suspend fun editProfile(
        profile: EqProfile,
        newName: String,
        newAssociations: Set<AudioDeviceType>,
        newDeviceKeys: Set<String> = emptySet(),
        newDisplayKeys: Set<String> = emptySet(),
    ): Boolean {
        val trimmedName = newName.trim()
        if (trimmedName.isEmpty()) return false

        val currentProfiles = eqProfiles.value
        if (profile.name != trimmedName &&
            currentProfiles.any { it.name.equals(trimmedName, ignoreCase = true) }
        ) {
            return false
        }

        val targetIndex = currentProfiles.indexOfFirst { it.name == profile.name }
        if (targetIndex == -1) return false

        val newProfiles =
            currentProfiles.mapIndexedTo(mutableListOf()) { itemIndex, oldProfile ->
                when {
                    itemIndex == targetIndex -> {
                        oldProfile.copy(
                            name = trimmedName,
                            associations = newAssociations,
                            associatedDeviceKeys = newDeviceKeys,
                            associatedDisplayKeys = newDisplayKeys,
                        )
                    }

                    else -> {
                        oldProfile.copy(
                            associations = oldProfile.associations - newAssociations,
                            associatedDeviceKeys = oldProfile.associatedDeviceKeys - newDeviceKeys,
                            associatedDisplayKeys = oldProfile.associatedDisplayKeys - newDisplayKeys,
                        )
                    }
                }
            }

        setEqualizerProfiles(newProfiles)
        if (profile == eqCurrentProfile.value) {
            setCurrentProfile(newProfiles[targetIndex])
        }
        return true
    }

    suspend fun addProfile(
        profile: EqProfile,
        allowReplace: Boolean,
        useProfile: Boolean,
    ): Boolean {
        if (!profile.isValid) return false

        val currentProfiles = eqProfiles.value
        val index = currentProfiles.indexOfFirst { it.name.equals(profile.name, ignoreCase = true) }
        if (index != -1) {
            if (!allowReplace) return false
            val normalized =
                currentProfiles.mapIndexed { itemIndex, oldProfile ->
                    if (itemIndex == index) {
                        profile
                    } else {
                        oldProfile.copy(
                            associations = oldProfile.associations - profile.associations,
                            associatedDeviceKeys = oldProfile.associatedDeviceKeys - profile.associatedDeviceKeys,
                            associatedDisplayKeys = oldProfile.associatedDisplayKeys - profile.associatedDisplayKeys,
                        )
                    }
                }
            setEqualizerProfiles(normalized)
        } else {
            val normalized =
                currentProfiles.map { oldProfile ->
                    oldProfile.copy(
                        associations = oldProfile.associations - profile.associations,
                        associatedDeviceKeys = oldProfile.associatedDeviceKeys - profile.associatedDeviceKeys,
                        associatedDisplayKeys = oldProfile.associatedDisplayKeys - profile.associatedDisplayKeys,
                    )
                } + profile
            setEqualizerProfiles(normalized)
        }
        if (useProfile) {
            setCurrentProfile(profile)
        }
        return true
    }

    suspend fun removeProfile(profile: EqProfile): Boolean {
        val currentProfiles = eqProfiles.value.toMutableList()
        val removed = currentProfiles.removeIf { it.name == profile.name }
        if (!removed) return false

        setEqualizerProfiles(currentProfiles)
        if (profile == eqCurrentProfile.value) {
            setCurrentProfile(eqCustomProfile.value)
        }
        return true
    }

    suspend fun deleteAutoEqProfile(profile: AutoEqProfile): Boolean {
        val currentAutoEqProfiles = autoEqProfiles.value.toMutableList()
        val removed = currentAutoEqProfiles.removeIf { it.name == profile.name }
        if (!removed) return false

        setAutoEqProfiles(currentAutoEqProfiles)
        return true
    }

    suspend fun importProfiles(toImport: List<EqProfile>): Int {
        if (toImport.isEmpty()) return 0

        val currentProfiles = eqProfiles.value.toMutableList()
        val bandCapabilities = bandCapabilities.value

        var imported = 0
        for (importedProfile in toImport) {
            val profile = normalizeImportedProfile(importedProfile, bandCapabilities) ?: continue
            val existingIndex = currentProfiles.indexOfFirst { it.name.equals(profile.name, ignoreCase = true) }
            if (existingIndex >= 0) {
                currentProfiles[existingIndex] = profile
                imported++
            } else {
                currentProfiles.add(profile)
                imported++
            }
        }
        if (imported > 0) {
            setEqualizerProfiles(currentProfiles)
        }
        return imported
    }

    /**
     * Accepts the legacy 32-band layout by interpolating it to the closest supported layout; other
     * unknown layouts are rejected as before.
     */
    private fun normalizeImportedProfile(
        profile: EqProfile,
        bandCapabilities: EqBandCapabilities,
    ): EqProfile? {
        if (!profile.isValid || profile.isCustom) return null
        if (bandCapabilities.isBandCountSupported(profile.numberOfBands)) return profile

        val sourceFrequencies = EqBandFrequencies.forBandCount(profile.numberOfBands) ?: return null
        val targetBandCount = EqBandFrequencies.closestBandCount(profile.numberOfBands)
        val targetFrequencies = bandCapabilities.getFrequenciesOrNull(targetBandCount) ?: return null
        return profile.copy(
            levels =
                EqBandResampler.resample(
                    levels = profile.levels,
                    sourceFrequenciesInHz = sourceFrequencies,
                    targetFrequenciesInHz = targetFrequencies,
                ),
        )
    }

    suspend fun importAutoEqProfile(
        profile: AutoEqProfile,
        suggestedName: String,
        allowReplace: Boolean,
    ): Boolean {
        val actualProfile =
            if (profile.name == suggestedName) {
                profile
            } else {
                profile.copy(name = suggestedName)
            }
        if (actualProfile.name.isNotEmpty() && actualProfile.points.isNotEmpty()) {
            val autoEqProfiles = this.autoEqProfiles.value.toMutableList()

            val existingIndex = autoEqProfiles.indexOfFirst { it.name == actualProfile.name }
            if (existingIndex != -1) {
                if (allowReplace) {
                    if (autoEqProfiles.add(actualProfile)) {
                        setAutoEqProfiles(autoEqProfiles)
                        return true
                    }
                }
                return false
            }

            if (autoEqProfiles.add(actualProfile)) {
                setAutoEqProfiles(autoEqProfiles)
                return true
            }
        }
        return false
    }

    private suspend fun setEqualizerProfiles(profiles: List<EqProfile>) {
        context.eqDataStore.edit {
            it[Keys.PRESETS] = Json.encodeToString(profiles)
        }
    }

    private suspend fun setAutoEqProfiles(profiles: List<AutoEqProfile>) {
        context.eqDataStore.edit {
            it[Keys.AUTO_EQ_PROFILES] = Json.encodeToString(profiles)
        }
    }

    suspend fun setCurrentProfile(eqProfile: EqProfile) {
        if (bandCapabilities.value.isBandCountSupported(eqProfile.numberOfBands)) {
            if (eqProfile.numberOfBands != eqState.value.preferredBandCount) {
                setBandCount(
                    bandCount = eqProfile.numberOfBands,
                    profileAfterChange = eqProfile,
                )
            } else {
                context.eqDataStore.edit {
                    it[Keys.PRESET] = Json.encodeToString(eqProfile)
                }
                applyChangesToEngine(profile = eqProfile)
            }
        }
    }

    suspend fun setCustomProfileBandGain(
        band: Int,
        gainInDb: Float,
    ) {
        val currentProfile = eqCurrentProfile.value
        val newBandLevels = currentProfile.levels.copyOf()
        if (band in newBandLevels.indices) {
            newBandLevels[band] = gainInDb
        }
        val customProfile =
            currentProfile.copy(
                name = EqProfile.CUSTOM_PRESET_NAME,
                levels = newBandLevels,
                isAutoEq = false,
                isCustom = true,
            )
        setCustomProfile(customProfile, fromUser = true)
    }

    private suspend fun setCustomProfile(
        profile: EqProfile,
        fromUser: Boolean,
    ) {
        if (profile.isCustom) {
            val serializedProfile = Json.encodeToString(profile)
            context.eqDataStore.edit {
                it[Keys.CUSTOM_PRESET] = serializedProfile
                if (fromUser) {
                    it[Keys.PRESET] = serializedProfile
                }
            }
            if (fromUser) {
                applyChangesToEngine(profile = profile)
            }
        }
    }

    fun setSessionId(
        audioSessionId: Int,
        eqState: EqState = this.eqState.value,
    ) {
        setSession(
            eqSession.copy(
                id = audioSessionId,
                type =
                    if (eqState.enabled && eqState.engineMode.usesInAppEngine) {
                        SessionType.Internal
                    } else {
                        SessionType.External
                    },
            ),
        )
    }

    fun setSessionIsActive(
        isActive: Boolean,
        eqState: EqState = this.eqState.value,
    ) {
        setSession(
            newSession =
                eqSession.copy(
                    active = isActive,
                    type =
                        if (eqState.enabled && eqState.engineMode.usesInAppEngine) {
                            SessionType.Internal
                        } else {
                            SessionType.External
                        },
                ),
            eqState = eqState,
        )
    }

    private fun setSession(
        newSession: EqSession,
        eqState: EqState = this.eqState.value,
    ) {
        val oldSession = this.eqSession
        if (newSession == oldSession) {
            return
        }

        this.eqSession = newSession
        when (oldSession.type) {
            SessionType.Internal -> {
                eqEngine?.setEnabled(false)
                if (eqState.isDisabledByReason) {
                    eqEngine?.release()
                    eqEngine = null
                }
            }

            SessionType.External -> {
                if (oldSession.id != NO_SESSION_ID) {
                    context.sendBroadcast(
                        SystemEqualizer.sessionIntent(
                            action = AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION,
                            sessionId = oldSession.id,
                            packageName = context.packageName,
                        ),
                    )
                }
            }
        }

        if (!eqState.isDisabledByReason && newSession.active && newSession.id != NO_SESSION_ID) {
            when (newSession.type) {
                SessionType.Internal -> {
                    if (newSession.id != this.eqEngine?.sessionId) {
                        eqEngine?.release()
                        eqEngine =
                            createEngine(
                                mode = eqState.engineMode,
                                sessionId = newSession.id,
                                bandCount = eqState.preferredBandCount,
                            )
                    }
                    eqEngine?.setEnabled(true)
                }

                SessionType.External -> {
                    context.sendBroadcast(
                        SystemEqualizer.sessionIntent(
                            action = AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION,
                            sessionId = newSession.id,
                            packageName = context.packageName,
                        ),
                    )
                }
            }
        }
        reverbController.update(
            sessionId = newSession.id,
            effectsAllowed = !eqState.isDisabledByReason,
            enabled = reverbState.value.isUsable,
            settings = reverbState.value.settings,
        )
    }

    suspend fun setEqualizerState(
        state: EqState,
        newProfile: EqProfile? = null,
    ) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = state.enabled
            prefs[Keys.EQ_ENGINE_MODE] = state.engineMode.ordinal
            prefs[Keys.EQ_BAND_COUNT] = state.preferredBandCount
            prefs[Keys.EQ_PRO_MODE_ENABLED] = state.proMode
            if (newProfile != null) {
                val serializedProfile = Json.encodeToString(newProfile)
                prefs[Keys.PRESET] = serializedProfile
                if (newProfile.isCustom) {
                    prefs[Keys.CUSTOM_PRESET] = serializedProfile
                }
            }
        }
        if (newProfile != null) {
            applyChangesToEngine(state = state, profile = newProfile)
        } else {
            applyChangesToEngine(state = state)
        }
    }

    suspend fun setProMode(proModeEnabled: Boolean) {
        if (!proModeEnabled) {
            val newBandCount =
                minOf(
                    eqState.value.preferredBandCount,
                    bandCapabilities.value.maxBandCountInNormalMode,
                )
            setBandCount(newBandCount)
        }
        setEqualizerState(
            state =
                eqState.value.copy(
                    proMode = proModeEnabled,
                ),
        )
    }

    suspend fun setLoudnessGain(state: LoudnessGainState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.LOUDNESS_ENABLED] = state.enabled
            prefs[Keys.LOUDNESS_GAIN] = state.gainInDb
        }
        applyChangesToEngine(loudnessGainState = state)
    }

    suspend fun setBassBoost(state: BassBoostState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.BASS_BOOST_ENABLED] = state.enabled
            prefs[Keys.BASS_BOOST_STRENGTH] = state.strength
        }
        applyChangesToEngine(bassBoostState = state)
    }

    suspend fun setVirtualizer(state: VirtualizerState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.VIRTUALIZER_ENABLED] = state.enabled
            prefs[Keys.VIRTUALIZER_STRENGTH] = state.strength
        }
        applyChangesToEngine(virtualizerState = state)
    }

    suspend fun setBandCount(
        bandCount: Int,
        profileAfterChange: EqProfile? = null,
    ): Boolean {
        val currentState = eqState.value
        if (currentState.preferredBandCount == bandCount) {
            return false
        }

        val bandCapabilities = this.bandCapabilities.value
        if (!bandCapabilities.isBandCountSupported(bandCount)) {
            return false
        }

        val engineChanged = eqEngine?.let { it.setBandCount(bandCount) } ?: true
        if (!engineChanged) {
            return false
        }

        setEqualizerState(
            state = currentState.copy(preferredBandCount = bandCount),
            newProfile = profileAfterChange ?: resampleCurrentProfileTo(bandCount, bandCapabilities),
        )
        return true
    }

    /**
     * Interpolates the applied curve to a new layout so changing the band count never discards it.
     * A named preset becomes a Custom profile because the resampled curve is no longer the preset.
     */
    private fun resampleCurrentProfileTo(
        bandCount: Int,
        bandCapabilities: EqBandCapabilities,
    ): EqProfile {
        val levels =
            EqBandResampler
                .resampleProfile(
                    profile = eqCurrentProfile.value,
                    bandCapabilities = bandCapabilities,
                    targetBandCount = bandCount,
                )?.levels ?: FloatArray(bandCount)
        return EqProfile(
            name = EqProfile.CUSTOM_PRESET_NAME,
            levels = levels,
            isCustom = true,
        )
    }

    suspend fun setEnableBitPerfect(bitPerfect: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.BIT_PERFECT] = bitPerfect
        }
    }

    suspend fun setEnableAudioOffload(audioOffload: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.AUDIO_OFFLOAD] = audioOffload
        }
    }

    suspend fun setEnableAudioFloatOutput(audioFloatOutput: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.AUDIO_FLOAT_OUTPUT] = audioFloatOutput
        }
    }

    suspend fun setEnableSkipSilence(skipSilence: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.SKIP_SILENCE] = skipSilence
        }
    }

    suspend fun setVolume(volume: Float) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.VOLUME] = volume
        }
    }

    suspend fun setBalance(balance: BalanceState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.CENTER_BALANCE] = balance.center
        }
    }

    suspend fun setTempo(tempo: TempoState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.SPEED] = tempo.speed
            prefs[Keys.PITCH] = tempo.pitch
            prefs[Keys.IS_FIXED_PITCH] = tempo.isFixedPitch
        }
    }

    suspend fun setReplayGain(replayGain: ReplayGainState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.REPLAYGAIN_PREAMP] = replayGain.preamp
            prefs[Keys.REPLAYGAIN_PREAMP_WITHOUT_GAIN] = replayGain.preampWithoutGain
            prefs[Keys.REPLAYGAIN_MODE] = replayGain.mode.name
            prefs[Keys.REPLAYGAIN_USE_EMBEDDED_TAGS] = replayGain.useEmbeddedTags
            prefs[Keys.REPLAYGAIN_PREVENT_CLIPPING] = replayGain.preventClipping
            prefs[Keys.REPLAYGAIN_HEADROOM] = replayGain.headroomDb
            prefs[Keys.REPLAYGAIN_CONSTANT_VOLUME] = replayGain.constantVolume
        }
    }

    suspend fun setMonoOutput(enabled: Boolean) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.MONO_OUTPUT] = enabled
        }
    }

    suspend fun setReverb(
        enabled: Boolean = reverbState.value.enabled,
        preset: ReverbPreset = reverbState.value.preset,
        settings: ReverbSettings = reverbState.value.settings,
    ) {
        val normalizedSettings =
            if (preset.isCustom) {
                settings
            } else {
                ReverbSettings.forPreset(preset)
            }
        context.eqDataStore.edit { prefs ->
            prefs[Keys.REVERB_ENABLED] = enabled
            prefs[Keys.REVERB_PRESET] = preset.name
            prefs[Keys.REVERB_ROOM_LEVEL] = normalizedSettings.roomLevel
            prefs[Keys.REVERB_ROOM_HF_LEVEL] = normalizedSettings.roomHfLevel
            prefs[Keys.REVERB_DECAY_TIME] = normalizedSettings.decayTimeMs
            prefs[Keys.REVERB_DECAY_HF_RATIO] = normalizedSettings.decayHfRatio
            prefs[Keys.REVERB_REFLECTIONS_LEVEL] = normalizedSettings.reflectionsLevel
            prefs[Keys.REVERB_REFLECTIONS_DELAY] = normalizedSettings.reflectionsDelayMs
            prefs[Keys.REVERB_LEVEL] = normalizedSettings.reverbLevel
            prefs[Keys.REVERB_DELAY] = normalizedSettings.reverbDelayMs
            prefs[Keys.REVERB_DIFFUSION] = normalizedSettings.diffusion
            prefs[Keys.REVERB_DENSITY] = normalizedSettings.density
        }
    }

    suspend fun setCompressor(state: CompressorState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.COMPRESSOR_ENABLED] = state.enabled
            prefs[Keys.COMPRESSOR_ATTACK] = state.attackTimeMs
            prefs[Keys.COMPRESSOR_RELEASE] = state.releaseTimeMs
            prefs[Keys.COMPRESSOR_KNEE] = state.kneeWidth
            prefs[Keys.COMPRESSOR_NOISE_GATE] = state.noiseGateThreshold
            prefs[Keys.COMPRESSOR_PRE_GAIN] = state.preGain
            prefs[Keys.COMPRESSOR_POST_GAIN] = state.postGain
            prefs[Keys.COMPRESSOR_RATIO] = state.ratio
            prefs[Keys.COMPRESSOR_EXPANDER_RATIO] = state.expanderRatio
            prefs[Keys.COMPRESSOR_THRESHOLD] = state.threshold
        }
        applyChangesToEngine(compressorState = state)
    }

    suspend fun setLimiter(state: LimiterState) {
        context.eqDataStore.edit { prefs ->
            prefs[Keys.LIMITER_ENABLED] = state.enabled
            prefs[Keys.LIMITER_ATTACK] = state.attackTimeMs
            prefs[Keys.LIMITER_RELEASE] = state.releaseTimeMs
            prefs[Keys.LIMITER_POST_GAIN] = state.postGain
            prefs[Keys.LIMITER_RATIO] = state.ratio
            prefs[Keys.LIMITER_THRESHOLD] = state.threshold
        }
        applyChangesToEngine(limiterState = state)
    }

    suspend fun setEngineMode(engineMode: EqEngineMode) {
        resetConfigurationWithNewEngineMode(engineMode)
    }

    private fun setBandCapabilities(bandCapabilities: EqBandCapabilities) {
        _bandCapabilities.value = bandCapabilities
    }

    private suspend fun setCurrentDevice(
        currentDevice: AudioDevice,
        profiles: List<EqProfile>,
        currentState: EqState,
        activeDisplay: ActiveScreencastDisplay?,
    ) {
        val displayProfile =
            activeDisplay?.let { display ->
                profiles.firstOrNull { profile ->
                    profile.associatedDisplayKeys.contains(display.associationKey)
                }
            }
        if (displayProfile != null) {
            applyScreencastProfile(displayProfile)
            return
        }

        if (screencastProfileOverride != null) {
            revertScreencastProfile()
            return
        }

        if (currentState == EqState.Unspecified || !currentState.supported ||
            currentDevice == AudioDevice.UnknownDevice
        ) {
            return
        }

        val associationProfiles =
            profiles.map { profile ->
                EqOutputAssociationPolicy.Profile(
                    name = profile.name,
                    association =
                        EqOutputAssociationPolicy.Association(
                            typeNames = profile.associations.mapTo(mutableSetOf()) { it.name },
                            deviceKeys = profile.associatedDeviceKeys,
                            displayKeys = profile.associatedDisplayKeys,
                        ),
                )
            }
        val resolvedName =
            EqOutputAssociationPolicy.resolve(
                profiles = associationProfiles,
                deviceTypeName = currentDevice.type.name,
                deviceKey = currentDevice.deviceKey,
            ) ?: return
        val targetProfile = profiles.firstOrNull { it.name == resolvedName } ?: return
        val currentProfile = eqCurrentProfile.value
        if (currentProfile.name == targetProfile.name &&
            currentProfile.levels.contentEquals(targetProfile.levels)
        ) {
            return
        }
        setCurrentProfile(targetProfile)
    }

    /**
     * Applies the profile associated with the presenting screencast display and remembers what was
     * current so [revertScreencastProfile] can undo it when the presentation ends.
     */
    private suspend fun applyScreencastProfile(profile: EqProfile) {
        val currentProfile = storedCurrentProfile() ?: eqCurrentProfile.value
        val existingOverride = screencastProfileOverride
        if (existingOverride != null && existingOverride.profile == profile &&
            currentProfile == profile
        ) {
            return
        }
        val previousProfile =
            existingOverride?.previousProfile
                ?: currentProfile.takeUnless { it == profile }
        screencastProfileOverride =
            ScreencastProfileOverride(
                profile = profile,
                previousProfile = previousProfile,
            )
        if (currentProfile != profile) {
            setCurrentProfile(profile)
        }
    }

    private suspend fun revertScreencastProfile() {
        val override = screencastProfileOverride ?: return
        screencastProfileOverride = null
        val previousProfile = override.previousProfile ?: return
        val storedProfile = storedCurrentProfile() ?: eqCurrentProfile.value
        if (storedProfile != override.profile) {
            // The user picked or tweaked a profile during the presentation; keep that choice.
            return
        }
        setCurrentProfile(previousProfile)
    }

    /** Reads the applied profile exactly as persisted, avoiding StateFlow propagation lag. */
    private suspend fun storedCurrentProfile(): EqProfile? =
        runCatching {
            context.eqDataStore.data
                .first()[Keys.PRESET]
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
                ?.let { Json.decodeFromString<EqProfile>(it) }
        }.getOrNull()

    suspend fun setAutoEqProfile(profile: AutoEqProfile) {
        val currentBandCount = eqState.value.preferredBandCount
        val bandCapabilities = bandCapabilities.value
        if (bandCapabilities.isBandCountSupported(currentBandCount)) {
            val frequencies = bandCapabilities.getFrequencies(currentBandCount)
            val profile =
                EqProfile(
                    name = profile.name,
                    levels = profile.getBandGains(frequencies, bandCapabilities.bandRange),
                    isCustom = true,
                    isAutoEq = true,
                )
            setCustomProfile(profile, fromUser = true)
        }
    }

    private fun getPresetsByBandCount(bandCount: Int) =
        when (bandCount) {
            0 -> {
                emptyList()
            }

            5 -> {
                listOf(
                    EqProfile("Bass Boost", floatArrayOf(11f, 6f, -1f, -2.5f, -0.5f)),
                    EqProfile("Classical", floatArrayOf(4f, 0.5f, 0.5f, 2.5f, 4.5f)),
                    EqProfile("Flat", floatArrayOf(0f, 0f, 0f, 0f, 0f)),
                    EqProfile("Jazz", floatArrayOf(4f, 2f, 1f, 3.5f, 1.5f)),
                    EqProfile("Pop", floatArrayOf(0.5f, 6f, 2f, 0.5f, 4.5f)),
                    EqProfile("Rock", floatArrayOf(7f, 2.5f, -2f, 3.5f, 7.5f)),
                    EqProfile("Treble Boost", floatArrayOf(-2f, -0.5f, 2f, 7f, 11f)),
                    EqProfile("Vocal", floatArrayOf(-2.5f, 2f, 9f, 4f, -0.5f)),
                )
            }

            15 -> {
                listOf(
                    EqProfile("Bass Boost", floatArrayOf(13f, 12f, 10f, 8f, 6f, 3f, 0f, -2f, -3f, -3f, -2f, -1f, 0f, 0f, 0f)),
                    EqProfile("Classical", floatArrayOf(6f, 5f, 3f, 2f, 1f, 0f, 0f, 1f, 2f, 3f, 4f, 5f, 6f, 7f, 7f)),
                    EqProfile("Flat", floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
                    EqProfile("Jazz", floatArrayOf(4f, 5f, 4f, 3f, 2f, 1f, 0f, 2f, 4f, 5f, 4f, 3f, 2f, 1f, 0f)),
                    EqProfile("Pop", floatArrayOf(-1f, 0f, 3f, 5f, 7f, 5f, 2f, 0f, -1f, 0f, 2f, 4f, 5f, 6f, 6f)),
                    EqProfile("Rock", floatArrayOf(9f, 8f, 6f, 4f, 2f, 0f, -2f, -3f, -2f, 0f, 3f, 6f, 8f, 9f, 10f)),
                    EqProfile("Treble Boost", floatArrayOf(-3f, -2f, -1f, 0f, 1f, 2f, 3f, 4f, 6f, 8f, 10f, 12f, 13f, 14f, 14f)),
                    EqProfile("Vocal", floatArrayOf(-4f, -3f, -2f, 0f, 4f, 8f, 11f, 12f, 9f, 6f, 3f, 1f, 0f, -1f, -1f)),
                )
            }

            else -> {
                listOf(
                    EqProfile("Bass Boost", floatArrayOf(12f, 10f, 8f, 4f, 0f, -2f, -3f, -2f, -1f, 0f)),
                    EqProfile("Classical", floatArrayOf(5f, 3f, 1f, 0f, 0f, 1f, 2f, 3f, 4f, 5f)),
                    EqProfile("Flat", floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
                    EqProfile("Jazz", floatArrayOf(3f, 5f, 3f, 1f, 0f, 2f, 4f, 3f, 2f, 1f)),
                    EqProfile("Pop", floatArrayOf(-1f, 2f, 5f, 7f, 4f, 0f, -1f, 2f, 4f, 5f)),
                    EqProfile("Rock", floatArrayOf(8f, 6f, 4f, 1f, -2f, -2f, 2f, 5f, 7f, 8f)),
                    EqProfile("Treble Boost", floatArrayOf(-2f, -2f, -1f, 0f, 1f, 3f, 6f, 8f, 10f, 12f)),
                    EqProfile("Vocal", floatArrayOf(-3f, -2f, 0f, 4f, 8f, 10f, 6f, 2f, 0f, -1f)),
                )
            }
        }

    private fun createEngine(
        mode: EqEngineMode,
        sessionId: Int,
        bandCount: Int,
    ): EQEngine? {
        if (!mode.usesInAppEngine) return null
        return runCatching {
            if (EqEngineMode.isSwitchingSupported()) {
                when (mode) {
                    EqEngineMode.Basic -> BasicEQEngine(sessionId)
                    EqEngineMode.DynamicsProcessing -> DynamicsProcessingEngine(sessionId, bandCount)
                    EqEngineMode.System -> null
                }
            } else {
                BasicEQEngine(sessionId)
            }
        }.onSuccess { newEngine ->
            if (newEngine != null) {
                applyChangesToEngine(engine = newEngine)
                setBandCapabilities(newEngine.bandCapabilities)
                normalizeBandCount(newEngine.bandCapabilities)
            }
        }.onFailure {
            Log.e(TAG, "Failed to open EQ session", it)
        }.getOrNull()
    }

    /**
     * Keeps the stored preference aligned with the layout the engine actually exposes. This is the
     * device-fixed count for the Legacy engine and a migrated legacy layout for the Precision engine.
     */
    private fun normalizeBandCount(bandCapabilities: EqBandCapabilities) {
        val state = eqState.value
        if (bandCapabilities.bandConfigurations.isEmpty() || state.preferredBandCount <= 0) return
        if (bandCapabilities.isBandCountSupported(state.preferredBandCount)) return

        val targetBandCount =
            bandCapabilities.getClosestBandCount(state.preferredBandCount, state.proMode) ?: return
        eqScope.launch {
            if (eqState.value.preferredBandCount == targetBandCount) return@launch
            setEqualizerState(
                state = eqState.value.copy(preferredBandCount = targetBandCount),
                newProfile = resampleCurrentProfileTo(targetBandCount, bandCapabilities),
            )
        }
    }

    private fun applyChangesToEngine(
        engine: EQEngine? = this.eqEngine,
        state: EqState = this.eqState.value,
        profile: EqProfile = this.eqCurrentProfile.value,
        bassBoostState: BassBoostState = this.bassBoostState.value,
        virtualizerState: VirtualizerState = this.virtualizerState.value,
        loudnessGainState: LoudnessGainState = this.loudnessGainState.value,
        compressorState: CompressorState = this.compressorState.value,
        limiterState: LimiterState = this.limiterState.value,
    ) {
        engine?.let {
            applyEngine(
                engine = it,
                state = state,
                profile = profile,
                bassBoostState = bassBoostState,
                virtualizerState = virtualizerState,
                loudnessGainState = loudnessGainState,
                compressorState = compressorState,
                limiterState = limiterState,
            )
        }
    }

    private fun applyEngine(
        engine: EQEngine,
        state: EqState,
        profile: EqProfile,
        bassBoostState: BassBoostState,
        virtualizerState: VirtualizerState,
        loudnessGainState: LoudnessGainState,
        compressorState: CompressorState,
        limiterState: LimiterState,
    ) {
        runCatching {
            if (state.isUsable) {
                // Apply EQ
                engine.setEnabled(true)
                engine.setProfile(profile)

                // Apply Bass Boost
                runCatching {
                    if (bassBoostState.isUsable) {
                        engine.setBassBoostState(bassBoostState)
                    } else {
                        engine.setBassBoostState(BassBoostState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up bass boost!", it) }

                // Apply Virtualizer
                runCatching {
                    if (virtualizerState.isUsable) {
                        engine.setVirtualizerState(virtualizerState)
                    } else {
                        engine.setVirtualizerState(VirtualizerState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up virtualizer!", it) }

                // Apply Loudness Enhancer
                runCatching {
                    if (loudnessGainState.isUsable) {
                        engine.setLoudnessGainState(loudnessGainState)
                    } else {
                        engine.setLoudnessGainState(LoudnessGainState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up loudness enhancer!", it) }

                // Apply Compressor
                runCatching {
                    if (engine.isMBCSupported && compressorState.enabled && state.proMode) {
                        engine.setCompressorState(compressorState)
                    } else {
                        engine.setCompressorState(CompressorState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up compressor!", it) }

                // Apply Limiter
                runCatching {
                    if (engine.isLimiterSupported && limiterState.enabled && state.proMode) {
                        engine.setLimiterState(limiterState)
                    } else {
                        engine.setLimiterState(LimiterState.Unspecified)
                    }
                }.onFailure { Log.e(TAG, "Error setting up limiter!", it) }
            } else {
                engine.setEnabled(false)
                engine.setVirtualizerState(VirtualizerState.Unspecified)
                engine.setBassBoostState(BassBoostState.Unspecified)
                engine.setLoudnessGainState(LoudnessGainState.Unspecified)
                engine.setCompressorState(CompressorState.Unspecified)
                engine.setLimiterState(LimiterState.Unspecified)
            }
        }.onFailure {
            Log.e(TAG, "Error setting up EQ engine", it)
        }
    }

    private data class CastStreamEqBase(
        val usable: Boolean,
        val bands: List<CastStreamEqBand>,
        val bassBoostDb: Float,
        val virtualizerStrength: Float,
        val supportsDynamics: Boolean,
        val proMode: Boolean,
    )

    /**
     * Resolves the effective band curve for the software mirror of the Cast stream. The engine's
     * own layout wins (device-specific bands for the Basic engine, the DynamicsProcessing band
     * table otherwise); a profile with a different band count is resampled in log-frequency space.
     */
    private fun castStreamBands(
        state: EqState,
        profile: EqProfile,
        capabilities: EqBandCapabilities,
    ): List<CastStreamEqBand> {
        val bandCount = state.preferredBandCount.takeIf { it > 0 } ?: profile.numberOfBands
        if (bandCount <= 0) return emptyList()
        val frequencies =
            capabilities.getFrequenciesOrNull(bandCount)
                ?: EqBandFrequencies.forBandCount(bandCount)
                ?: EqBandFrequencies.logSpaced(bandCount)
        if (frequencies.isEmpty()) return emptyList()
        val gains =
            when {
                !profile.isValid -> {
                    FloatArray(frequencies.size)
                }

                profile.numberOfBands == frequencies.size -> {
                    profile.levels
                }

                else -> {
                    EqBandResampler.resample(
                        levels = profile.levels,
                        sourceFrequenciesInHz = EqBandResampler.sourceFrequencies(profile.numberOfBands, capabilities),
                        targetFrequenciesInHz = frequencies,
                    )
                }
            }
        return frequencies.indices.map { index ->
            CastStreamEqBand(
                frequencyHz = frequencies[index].toFloat(),
                gainDb = gains.getOrElse(index) { 0f },
            )
        }
    }

    suspend fun resetConfiguration() {
        resetConfigurationWithNewEngineMode(eqState.value.engineMode)
    }

    private suspend fun resetConfigurationWithNewEngineMode(newEngineMode: EqEngineMode) {
        setBandCapabilities(EqBandCapabilities.Empty)
        context.eqDataStore.edit {
            it.clear()
        }
        eqEngine?.release()
        eqEngine = null
        initializeEqualizer(newEngineMode)
        if (!newEngineMode.usesInAppEngine) {
            eqEngine?.release()
            eqEngine = null
            setBandCapabilities(EqBandCapabilities.Empty)
        }
    }

    private data class ScreencastProfileOverride(
        val profile: EqProfile,
        val previousProfile: EqProfile?,
    )

    private data class OutputAssociationSnapshot(
        val device: AudioDevice,
        val profiles: List<EqProfile>,
        val state: EqState,
        val activeDisplay: ActiveScreencastDisplay?,
    )

    interface Keys {
        companion object {
            val EQ_INITIALIZED = booleanPreferencesKey("eq.initialized")
            val EQ_ENABLED = booleanPreferencesKey("eq.enabled")
            val EQ_SUPPORTED = booleanPreferencesKey("eq.supported")
            val EQ_BAND_COUNT = intPreferencesKey("eq.band.count")
            val EQ_ENGINE_MODE = intPreferencesKey("eq.engine")
            val EQ_PRO_MODE_ENABLED = booleanPreferencesKey("eq.pro.enabled")
            val VIRTUALIZER_SUPPORTED = booleanPreferencesKey("eq.virtualizer.supported")
            val VIRTUALIZER_ENABLED = booleanPreferencesKey("eq.virtualizer.enabled")
            val VIRTUALIZER_STRENGTH = floatPreferencesKey("eq.virtualizer.strength")
            val BASS_BOOST_SUPPORTED = booleanPreferencesKey("eq.bassboost.supported")
            val BASS_BOOST_ENABLED = booleanPreferencesKey("eq.bassboost.enabled")
            val BASS_BOOST_STRENGTH = floatPreferencesKey("eq.bassboost.strength")
            val LOUDNESS_SUPPORTED = booleanPreferencesKey("eq.loudness.supported")
            val LOUDNESS_ENABLED = booleanPreferencesKey("eq.loudness.enabled")
            val LOUDNESS_GAIN = floatPreferencesKey("eq.loudness.gain")
            val AUTO_EQ_PROFILES = stringPreferencesKey("eq.profiles.autoeq")
            val PRESETS = stringPreferencesKey("eq.profiles")
            val PRESET = stringPreferencesKey("eq.profile")
            val CUSTOM_PRESET = stringPreferencesKey("eq.profile.custom")
            val BIT_PERFECT = booleanPreferencesKey("audio.bitperfect")
            val AUDIO_OFFLOAD = booleanPreferencesKey("audio.offload")
            val AUDIO_FLOAT_OUTPUT = booleanPreferencesKey("audio.float_output")
            val SKIP_SILENCE = booleanPreferencesKey("audio.skip_silence")
            val REPLAYGAIN_MODE = stringPreferencesKey("replaygain.mode")
            val REPLAYGAIN_PREAMP = floatPreferencesKey("replaygain.preamp")
            val REPLAYGAIN_PREAMP_WITHOUT_GAIN = floatPreferencesKey("replaygain.preamp.without_gain")
            val REPLAYGAIN_USE_EMBEDDED_TAGS = booleanPreferencesKey("replaygain.use_embedded_tags")
            val REPLAYGAIN_PREVENT_CLIPPING = booleanPreferencesKey("replaygain.prevent_clipping")
            val REPLAYGAIN_HEADROOM = floatPreferencesKey("replaygain.headroom")
            val REPLAYGAIN_CONSTANT_VOLUME = booleanPreferencesKey("replaygain.constant_volume")
            val MONO_OUTPUT = booleanPreferencesKey("audio.mono")
            val REVERB_SUPPORTED = booleanPreferencesKey("eq.reverb.supported")
            val REVERB_ENABLED = booleanPreferencesKey("eq.reverb.enabled")
            val REVERB_PRESET = stringPreferencesKey("eq.reverb.preset")
            val REVERB_ROOM_LEVEL = intPreferencesKey("eq.reverb.room_level")
            val REVERB_ROOM_HF_LEVEL = intPreferencesKey("eq.reverb.room_hf_level")
            val REVERB_DECAY_TIME = intPreferencesKey("eq.reverb.decay_time")
            val REVERB_DECAY_HF_RATIO = intPreferencesKey("eq.reverb.decay_hf_ratio")
            val REVERB_REFLECTIONS_LEVEL = intPreferencesKey("eq.reverb.reflections_level")
            val REVERB_REFLECTIONS_DELAY = intPreferencesKey("eq.reverb.reflections_delay")
            val REVERB_LEVEL = intPreferencesKey("eq.reverb.level")
            val REVERB_DELAY = intPreferencesKey("eq.reverb.delay")
            val REVERB_DIFFUSION = intPreferencesKey("eq.reverb.diffusion")
            val REVERB_DENSITY = intPreferencesKey("eq.reverb.density")
            val VOLUME = floatPreferencesKey("player.volume")
            val CENTER_BALANCE = floatPreferencesKey("eq.balance")
            val SPEED = floatPreferencesKey("eq.speed")
            val PITCH = floatPreferencesKey("eq.pitch")
            val IS_FIXED_PITCH = booleanPreferencesKey("eq.pitch.fixed")

            val COMPRESSOR_ENABLED = booleanPreferencesKey("eq.compressor.enabled")
            val COMPRESSOR_ATTACK = floatPreferencesKey("eq.compressor.attack")
            val COMPRESSOR_RELEASE = floatPreferencesKey("eq.compressor.release")
            val COMPRESSOR_KNEE = floatPreferencesKey("eq.compressor.knee")
            val COMPRESSOR_NOISE_GATE = floatPreferencesKey("eq.compressor.noisegate")
            val COMPRESSOR_PRE_GAIN = floatPreferencesKey("eq.compressor.pregain")
            val COMPRESSOR_POST_GAIN = floatPreferencesKey("eq.compressor.postgain")
            val COMPRESSOR_RATIO = floatPreferencesKey("eq.compressor.ratio")
            val COMPRESSOR_EXPANDER_RATIO = floatPreferencesKey("eq.compressor.expanderratio")
            val COMPRESSOR_THRESHOLD = floatPreferencesKey("eq.compressor.threshold")

            val LIMITER_ENABLED = booleanPreferencesKey("eq.limiter.enabled")
            val LIMITER_ATTACK = floatPreferencesKey("eq.limiter.attack")
            val LIMITER_RELEASE = floatPreferencesKey("eq.limiter.release")
            val LIMITER_POST_GAIN = floatPreferencesKey("eq.limiter.postgain")
            val LIMITER_RATIO = floatPreferencesKey("eq.limiter.ratio")
            val LIMITER_THRESHOLD = floatPreferencesKey("eq.limiter.threshold")
        }
    }

    companion object {
        private const val TAG = "EqualizerManager"

        private const val NO_SESSION_ID = 0

        const val MINIMUM_LOUDNESS_GAIN = 0f
        const val MAXIMUM_LOUDNESS_GAIN = 40f

        const val BASSBOOST_MIN_STRENGTH = 0f
        const val BASSBOOST_MAX_STRENGTH = 1000f

        const val VIRTUALIZER_MIN_STRENGTH = 0f
        const val VIRTUALIZER_MAX_STRENGTH = 1000f

        private const val CAST_STREAM_EQ_DEBOUNCE_MS = 60L
        private const val CAST_STREAM_MAX_BASS_BOOST_DB = 12f
        private const val CAST_STREAM_MAX_LOUDNESS_DB = 40f

        const val MIN_SPEED = .5f
        const val MAX_SPEED = 2f

        const val MIN_PITCH = .5f
        const val MAX_PITCH = 2f

        const val MIN_VOLUME = 0f
        const val MAX_VOLUME = 1f
    }
}
