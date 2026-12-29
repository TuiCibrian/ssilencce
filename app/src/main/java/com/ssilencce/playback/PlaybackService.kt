package com.ssilencce.playback

import android.Manifest.permission.BLUETOOTH_CONNECT
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent
import android.widget.Toast
import androidx.annotation.OptIn
import androidx.concurrent.futures.CallbackToFutureAdapter
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import androidx.core.content.edit
import androidx.core.content.getSystemService
import androidx.core.os.postDelayed
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.DeviceInfo
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.TrackSelectionParameters.AudioOffloadPreferences
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.UnshuffledShuffleOrder
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.session.CacheBitmapLoader
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaNotification
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.size.Scale
import coil3.toBitmap
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import com.ssilencce.R
import com.ssilencce.coil.CoilBitmapLoader
import com.ssilencce.core.appwidgets.CardWidget
import com.ssilencce.core.appwidgets.FullWidget
import com.ssilencce.core.appwidgets.SsilencceGlanceWidget
import com.ssilencce.core.appwidgets.WidgetTheme
import com.ssilencce.core.appwidgets.state.PlaybackState
import com.ssilencce.core.appwidgets.state.PlaybackStateDefinition
import com.ssilencce.core.audio.AudioOutputObserver
import com.ssilencce.core.audio.OutputDeviceCatalog
import com.ssilencce.core.model.TagSplitField
import com.ssilencce.core.model.TagSplitPolicy
import com.ssilencce.core.model.action.HeadsetButtonAction
import com.ssilencce.core.model.action.HeadsetNextPreviousMode
import com.ssilencce.core.model.audiodevice.AudioDevice
import com.ssilencce.core.model.audiodevice.AudioDeviceType
import com.ssilencce.core.model.equalizer.TempoState
import com.ssilencce.core.model.player.MetadataField
import com.ssilencce.core.model.player.NotificationStyle
import com.ssilencce.core.model.queue.QueueSameSourceBehavior
import com.ssilencce.core.model.queue.QueueSource
import com.ssilencce.core.model.shuffle.ShuffleBehavior
import com.ssilencce.core.model.shuffle.ShuffleModeState
import com.ssilencce.core.palette.PaletteProcessor
import com.ssilencce.data.local.MediaStoreObserver
import com.ssilencce.data.local.ReplayGainTagExtractor
import com.ssilencce.data.local.repository.NamedQueueLimitException
import com.ssilencce.data.local.repository.NamedQueueMaintenancePolicy
import com.ssilencce.data.local.repository.NamedQueueRepository
import com.ssilencce.data.local.repository.NamedQueueSnapshot
import com.ssilencce.data.local.repository.PlayAgainStore
import com.ssilencce.data.local.repository.PlaylistQueueSync
import com.ssilencce.data.local.repository.QueueSourceStore
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.local.room.SongAppearanceDao
import com.ssilencce.data.local.room.SongPlaybackParamDao
import com.ssilencce.data.local.room.SongPlaybackParamEntity
import com.ssilencce.data.local.room.TrackPositionDao
import com.ssilencce.data.model.Song
import com.ssilencce.data.model.network.NetworkFeature
import com.ssilencce.data.model.network.ScrobblingService
import com.ssilencce.extensions.hasS
import com.ssilencce.extensions.isBluetoothA2dpConnected
import com.ssilencce.extensions.media.displayArtistName
import com.ssilencce.extensions.showToast
import com.ssilencce.playback.cast.CastDecodeRegistry
import com.ssilencce.playback.cast.CastPcmTapAudioProcessor
import com.ssilencce.playback.cast.CastPlayback
import com.ssilencce.playback.cast.CastPlaybackProvider
import com.ssilencce.playback.cast.CastSinkMuteAudioProcessor
import com.ssilencce.playback.cast.CastStreamAudioEffectsState
import com.ssilencce.playback.crossfade.CrossfadeConfig
import com.ssilencce.playback.crossfade.CrossfadeController
import com.ssilencce.playback.crossfade.CrossfadePlayer
import com.ssilencce.playback.equalizer.EqualizerManager
import com.ssilencce.playback.extractor.ExtraExtractorsFactory
import com.ssilencce.playback.library.AutoMediaButtons
import com.ssilencce.playback.library.LibraryProvider
import com.ssilencce.playback.library.MediaIDs
import com.ssilencce.playback.library.MediaPathCodec
import com.ssilencce.playback.notification.ClassicMediaNotificationProvider
import com.ssilencce.playback.notification.CustomLayoutMediaNotificationProvider
import com.ssilencce.playback.notification.ForegroundStartGuard
import com.ssilencce.playback.notification.NotificationArtworkPolicy
import com.ssilencce.playback.notification.SafeMediaNotificationProvider
import com.ssilencce.playback.notification.SsilencceMediaNotificationProvider
import com.ssilencce.playback.notification.SystemMediaButtons
import com.ssilencce.playback.processor.BalanceAudioProcessor
import com.ssilencce.playback.processor.MonoAudioProcessor
import com.ssilencce.playback.processor.ReplayGainAudioProcessor
import com.ssilencce.playback.renderer.AlacWorkaroundCodecSelector
import com.ssilencce.playback.renderer.DecoderRendererConfig
import com.ssilencce.playback.renderer.SsilencceRenderersFactory
import com.ssilencce.playback.renderer.audioOnlyTrackSelector
import com.ssilencce.ui.screen.MainActivity
import com.ssilencce.ui.screen.lockscreen.LockScreenPlaybackClock
import com.ssilencce.ui.screen.lockscreen.LockScreenScreenOffReceiver
import com.ssilencce.util.ACTIVE_NAMED_QUEUE_ID
import com.ssilencce.util.AUDIO_FOCUS_MODE
import com.ssilencce.util.AppVisibility
import com.ssilencce.util.CLEAR_QUEUE_ON_COMPLETION
import com.ssilencce.util.CROSSFADE_DURATION
import com.ssilencce.util.CROSSFADE_GAPLESS_ALBUMS
import com.ssilencce.util.CROSSFADE_ON_MANUAL_SKIP
import com.ssilencce.util.ENABLE_HISTORY
import com.ssilencce.util.GAPLESS_PLAYBACK
import com.ssilencce.util.GHOST_FOLDERS
import com.ssilencce.util.GHOST_MODE_ENABLED
import com.ssilencce.util.GhostMode
import com.ssilencce.util.HEADSET_CLICK_DELAY_MS
import com.ssilencce.util.HEADSET_DOUBLE_CLICK_ACTION
import com.ssilencce.util.HEADSET_FOUR_PLUS_SEEK_FORWARD
import com.ssilencce.util.HEADSET_LONG_PRESS_ACTION
import com.ssilencce.util.HEADSET_NEXT_PREVIOUS_MODE
import com.ssilencce.util.HEADSET_SINGLE_CLICK_ACTION
import com.ssilencce.util.HEADSET_TRIPLE_CLICK_ACTION
import com.ssilencce.util.IGNORE_AUDIO_FOCUS
import com.ssilencce.util.LOCK_SCREEN_PLAYER_ENABLED
import com.ssilencce.util.MP3_INDEX_SEEKING
import com.ssilencce.util.NOTIFICATION_ALWAYS_EXPANDED
import com.ssilencce.util.NOTIFICATION_BACKGROUND_MODE
import com.ssilencce.util.NOTIFICATION_BROADCAST_ALBUM_ART
import com.ssilencce.util.NOTIFICATION_CLASSIC_UP_NEXT
import com.ssilencce.util.NOTIFICATION_COMPACT_BUTTONS
import com.ssilencce.util.NOTIFICATION_CUSTOM_BACKGROUND_COLOR
import com.ssilencce.util.NOTIFICATION_EXPANDED_BUTTONS
import com.ssilencce.util.NOTIFICATION_REPLACE_CLOSE_WITH_ADD_TO_PLAYLIST
import com.ssilencce.util.NOTIFICATION_STYLE
import com.ssilencce.util.NOTIFICATION_USE_NOW_PLAYING_COLOR
import com.ssilencce.util.PAUSE_ON_ZERO_VOLUME
import com.ssilencce.util.PLAY_ON_STARTUP_MODE
import com.ssilencce.util.PREVIOUS_BUTTON_ACTION
import com.ssilencce.util.PlayOnStartupMode
import com.ssilencce.util.Preferences
import com.ssilencce.util.Preferences.requireString
import com.ssilencce.util.QUEUE_NEXT_MODE
import com.ssilencce.util.REMEMBER_TRACK_POSITION
import com.ssilencce.util.REPEAT_JUMP_TO_FIRST_QUEUE
import com.ssilencce.util.REPEAT_QUEUE_END
import com.ssilencce.util.REPEAT_RESHUFFLE_ON_REPEAT
import com.ssilencce.util.REPEAT_RESUME_NEXT_QUEUE
import com.ssilencce.util.REPEAT_SONG_END
import com.ssilencce.util.REWIND_WITH_BACK
import com.ssilencce.util.SEEK_BACK_INTERVAL
import com.ssilencce.util.SEEK_FORWARD_INTERVAL
import com.ssilencce.util.SEEK_INTERVAL
import com.ssilencce.util.SESSION_RECOVERY
import com.ssilencce.util.SLEEP_TIMER_STOP_MUSIC_ONLY_IN_FOREGROUND
import com.ssilencce.util.STOP_WHEN_CLOSED_FROM_RECENTS
import com.ssilencce.util.SongPlayCountHelper
import com.ssilencce.util.TagWebsiteFilter
import com.ssilencce.util.WIDGET_DYNAMIC_COLORS
import com.ssilencce.util.WIDGET_IMAGE_CORNER_RADIUS
import com.ssilencce.util.WIDGET_SMALL_LAYOUT_STYLE
import com.ssilencce.util.WIDGET_THIRD_LINE_CONTENT
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers.IO
import kotlinx.coroutines.Dispatchers.Main
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.guava.future
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.koin.android.ext.android.inject
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random

/**
 * Process-wide one-shot guard for session recovery. A service recreation in the same process
 * must not auto-resume again after the first recovery attempt.
 */
internal object SessionRecoveryGuard {
    @Volatile
    var consumed: Boolean = false
}

@OptIn(UnstableApi::class)
class PlaybackService :
    MediaLibraryService(),
    MediaLibrarySession.Callback,
    Player.Listener,
    SharedPreferences.OnSharedPreferenceChangeListener {
    private val serviceScope = CoroutineScope(Job() + Main)
    private val namedQueueSwitchMutex = Mutex()
    private val uiHandler = Handler(Looper.getMainLooper())

    private val glanceManager by lazy { GlanceAppWidgetManager(applicationContext) }

    private val preferences: SharedPreferences by inject()
    private val sleepTimer: SleepTimer by inject()
    private val equalizerManager: EqualizerManager by inject()
    private val audioOutputObserver: AudioOutputObserver by inject()
    private val repository: Repository by inject()
    private val namedQueueRepository: NamedQueueRepository by inject()
    private val queueSourceStore: QueueSourceStore by inject()
    private val playAgainStore: PlayAgainStore by inject()
    private val playlistQueueSync: PlaylistQueueSync by inject()
    private val trackPositionDao: TrackPositionDao by inject()
    private val songPlaybackParamDao: SongPlaybackParamDao by inject()
    private val songAppearanceDao: SongAppearanceDao by inject()

    private val libraryProvider = LibraryProvider(repository, preferences, namedQueueRepository)
    private val songPlayCountHelper = SongPlayCountHelper()
    private val mediaStoreObserver =
        MediaStoreObserver(uiHandler) {
            repository.invalidateFolderCache()
            repository.invalidateGenreCache()
            mediaSession?.broadcastCustomCommand(
                SessionCommand(Playback.EVENT_MEDIA_CONTENT_CHANGED, Bundle.EMPTY),
                Bundle.EMPTY,
            )
        }

    private val playerThread = HandlerThread("Ssilencce-ExoPlayer", Process.THREAD_PRIORITY_AUDIO)
    private val balanceProcessor: BalanceAudioProcessor by inject()
    private val monoProcessor: MonoAudioProcessor by inject()
    private val replayGainProcessor: ReplayGainAudioProcessor by inject()
    private val castPcmTapProcessor: CastPcmTapAudioProcessor by inject()
    private val castSinkMuteProcessor: CastSinkMuteAudioProcessor by inject()

    private lateinit var nm: NotificationManager
    private lateinit var persistentStorage: PersistentStorage
    private lateinit var audioFocusController: AudioFocusController
    private lateinit var customCommands: List<CommandButton>
    private lateinit var player: AdvancedForwardingPlayer
    private lateinit var castPlayback: CastPlayback
    private lateinit var sessionPlayer: Player
    private lateinit var systemNotificationProvider: SsilencceMediaNotificationProvider
    private lateinit var customNotificationProvider: CustomLayoutMediaNotificationProvider
    private lateinit var classicNotificationProvider: ClassicMediaNotificationProvider
    private var mediaSession: MediaLibrarySession? = null

    /** The player that is currently audible: the Cast receiver when a session is active. */
    private val activePlayer: Player
        get() = if (::sessionPlayer.isInitialized) sessionPlayer else player

    private val isCasting: Boolean
        get() =
            ::sessionPlayer.isInitialized &&
                sessionPlayer.deviceInfo.playbackType == DeviceInfo.PLAYBACK_TYPE_REMOTE

    /**
     * Mirrors playlist-sourced named-queue updates into the live timeline. The database is already
     * updated by [PlaylistQueueSync]; this only adds/removes the affected items so playback keeps
     * running and the persistence layer stores the final list.
     */
    private val playlistQueueHandler =
        object : PlaylistQueueSync.Handler {
            override suspend fun activeMediaId(): String? =
                withContext(Main) {
                    if (::player.isInitialized) player.currentMediaItem?.mediaId else null
                }

            override suspend fun applyTimelineChange(
                addedMediaIds: List<String>,
                removedMediaIds: List<String>,
            ) {
                if (addedMediaIds.isEmpty() && removedMediaIds.isEmpty()) return
                val addedItems =
                    if (addedMediaIds.isEmpty()) {
                        emptyList()
                    } else {
                        withContext(IO) {
                            val requested =
                                addedMediaIds.map { mediaId ->
                                    MediaItem.Builder().setMediaId(mediaId).build()
                                }
                            val (songs, _) = repository.songsByMediaItems(requested)
                            NotificationArtworkPolicy.apply(songs.toMediaItems())
                        }
                    }
                withContext(Main) {
                    if (!::player.isInitialized || isCasting) return@withContext
                    removedMediaIds.forEach { mediaId ->
                        while (true) {
                            val index =
                                (0 until player.mediaItemCount).firstOrNull {
                                    it != player.currentMediaItemIndex &&
                                        player.getMediaItemAt(it).mediaId == mediaId
                                } ?: break
                            player.removeMediaItem(index)
                        }
                    }
                    if (addedItems.isNotEmpty()) {
                        player.addMediaItems(addedItems)
                    }
                    if (::persistentStorage.isInitialized) {
                        persistentStorage.saveState(true)
                    }
                }
            }
        }

    private val notificationProgressRunnable =
        object : Runnable {
            override fun run() {
                if (!::player.isInitialized || !activePlayer.isPlaying) return
                if (isAppContentVisibleForNotification()) return
                if (!Preferences.notificationStyle.showsSeekBar) return
                if (isNotificationProgressDeferredForScreen()) return
                if (foregroundPromotionBlocked) {
                    // The platform rejected foreground promotion; keep the resumable fallback
                    // notification without retrying the rejection every second.
                    uiHandler.postDelayed(this, NOTIFICATION_PROGRESS_TICK_MS)
                    return
                }
                refreshNotificationActions()
                uiHandler.postDelayed(this, NOTIFICATION_PROGRESS_TICK_MS)
            }
        }

    private var eqStateHandler: Handler? = Handler(Looper.getMainLooper())

    private var errorRecoveryRetryCount = 0
    private var pausedByMute = false
    private var playDeferredByMute = false
    private var playbackIntentActive = false
    private var pendingPauseCause: String? = null
    private var pendingPauseCauseFromButton = false
    private var pendingPauseCauseAt = 0L
    private var lastPauseCause: String? = null

    private fun setPendingPauseCause(
        cause: String?,
        fromButton: Boolean = false,
    ) {
        pendingPauseCause = cause
        pendingPauseCauseFromButton = cause != null && fromButton
        pendingPauseCauseAt = if (cause != null) SystemClock.elapsedRealtime() else 0L
    }

    private fun peekPendingPauseCause(): String? {
        val cause = pendingPauseCause ?: return null
        if (pendingPauseCauseAt <= 0L) return null
        return if (SystemClock.elapsedRealtime() - pendingPauseCauseAt <= PENDING_PAUSE_CAUSE_TTL_MS) {
            cause
        } else {
            null
        }
    }

    private fun takePendingPauseCause(): String? {
        val cause = peekPendingPauseCause()
        pendingPauseCause = null
        pendingPauseCauseFromButton = false
        pendingPauseCauseAt = 0L
        return cause
    }

    private var lastErrorCause: String? = null
    private var lastObservedPlaybackState = Player.STATE_IDLE
    private var lastTeardownCause: String? = null
    private var currentOutputType = AudioDeviceType.Unknown
    private var previousOutputType = AudioDeviceType.Unknown
    private var lastOutputTransitionAt = 0L
    private var currentWakeMode = C.WAKE_MODE_LOCAL
    private val pendingDisconnectKinds = linkedSetOf<String>()
    private var pendingDisconnectRunnable: Runnable? = null
    private val muteConfirmationRunnable = Runnable { evaluateMutePolicy() }
    private var muteConfirmationsRemaining = 0
    private var sessionRecoveryResumeRequested = false
    private var sessionRecoveryRetryDone = false
    private var becomingNoisyReceiverRegistered = false
    private var lastMediaButtonCause = "media_button"
    private val resumeAutoplayPolicy = ResumeAutoplayPolicy()
    private var hasSetUnshuffledOrder = false
    private var stopIndex = -1
    private var queueStopsAtEndOfCurrentItem = false
    private var sleepTimerStopsAtEndOfCurrentItem = false
    private var queueEndJumpInProgress = false

    // Media id of a newly started item whose skip counter must not be bumped by the seek that
    // restarts a scheduled "Play again" of the previous item.
    @Volatile
    private var suppressedSkipCountMediaId: String? = null

    // Guards against duplicate STATE_ENDED callbacks while the last row is being restarted.
    private var scheduledRepeatRestartPending = false

    private var lastKnownPositionMs = 0L
    private var lastKnownDurationMs = 0L
    private var lastKnownMediaId: String? = null

    @Volatile
    private var currentSongIsFavorite = false
    private var lastPositionPersistedAt = 0L
    private var suppressNextPerTrackRestore = false
    private var positionSeekGeneration = 0L

    private val headsetButtonController = HeadsetButtonController()
    private val headsetKeyCodes =
        setOf(
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        )
    private val headsetSeekKeyCodes =
        setOf(
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
            KeyEvent.KEYCODE_MEDIA_REWIND,
        )
    private val headsetClickRunnable = Runnable { dispatchScheduledHeadsetClick() }

    private var lastPlaybackState: PlaybackState? = null
    private var notificationClosed = false
    private var pausedNotificationSuppressed = false
    private var notificationProviderGeneration = 0

    // True from the moment a timeline replacement that keeps playback is initiated (NextQueue
    // chain, queue switch, Cast handback) until the new timeline is READY/playing or fails. While
    // set, notification updates must not demote the service from the foreground.
    private var timelineSwitchForegroundHold = false
    private var timelineSwitchForegroundHoldTimeout: Runnable? = null
    private var lastObservedCasting = false

    @Volatile
    private var latestNotificationId: Int = NOTIFICATION_ID

    @Volatile
    private var latestNotification: Notification? = null
    private var foregroundPromotionBlocked = false
    private var lastForegroundFailureLogAt = 0L

    private val appVisibilityListener: (Boolean) -> Unit = { visible -> onAppVisibilityChanged(visible) }

    /**
     * One-shot sweep for provider callbacks that were already in flight when the UI became
     * visible (the system provider loads artwork asynchronously and reports through a callback
     * that bypasses [onUpdateNotification]).
     */
    private val uiNotificationCleanupRunnable = Runnable { if (AppVisibility.isAppContentVisible) removePlaybackNotification() }

    private val notificationServiceListener =
        object : MediaSessionService.Listener {
            override fun onForegroundServiceStartNotAllowedException() {
                onForegroundStartBlocked()
            }
        }

    private var widgetUpdateJob: Job? = null
    private lateinit var volumeController: PlaybackVolumeController
    private lateinit var fadeController: PlaybackFadeController
    private lateinit var crossfadeController: CrossfadeController
    private var crossfadeCommitMediaId: String? = null

    private var globalTempo: TempoState = TempoState.Unspecified
    private var songPlaybackParams: SongPlaybackParamEntity? = null
    private var abRepeat: AbRepeatRange? = null
    private var lastAbRepeatSeekAt = 0L
    private val abRepeatRunnable = Runnable { checkAbRepeat() }

    private data class AbRepeatRange(
        val startMs: Long,
        val endMs: Long,
    )

    val isInTransientFocusLoss: Boolean
        get() =
            if (::audioFocusController.isInitialized) {
                audioFocusController.isInTransientLoss
            } else {
                player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS
            }

    private val isTransientFocusResumePending: Boolean
        get() =
            ::audioFocusController.isInitialized &&
                audioFocusController.isResumeArmedAfterTransientLoss

    val isPlaying: Boolean
        get() = activePlayer.isPlaying

    /**
     * Pauses playback for a user or policy action. This must disarm auto-resume even when the
     * player is already paused, because no playWhenReady callback is emitted for a no-op pause.
     */
    private fun pausePlayback(cause: String = "user_request") {
        endTimelineSwitchForegroundHold()
        if (::player.isInitialized && activePlayer.playWhenReady) {
            setPendingPauseCause(cause)
        }
        pausedByMute = false
        playDeferredByMute = false
        resumeAutoplayPolicy.onUserPause()
        if (::audioFocusController.isInitialized) {
            audioFocusController.onUserPause(cause)
        }
        if (::crossfadeController.isInitialized) {
            crossfadeController.cancel()
        }
        activePlayer.pause()
    }

    /**
     * Close is a deliberate teardown, not an ordinary pause: it pauses immediately (no fade),
     * persists the paused snapshot and removes the notification even when the activity keeps
     * the service bound. The queue stays loaded so an explicit later play resumes normally.
     */
    private fun closePlaybackFromNotification() {
        endTimelineSwitchForegroundHold()
        PlaybackDiagnostics.record("NOTIFICATION_CLOSE", cause = "user_close_notification")
        lastTeardownCause = "notification_close"
        notificationClosed = true
        if (::classicNotificationProvider.isInitialized) {
            classicNotificationProvider.suspendRebuilds()
        }
        if (::customNotificationProvider.isInitialized) {
            customNotificationProvider.suspendRebuilds()
        }
        uiHandler.removeCallbacks(notificationProgressRunnable)
        uiHandler.removeCallbacks(uiNotificationCleanupRunnable)
        pausePlaybackForClose()
        if (::persistentStorage.isInitialized) {
            persistentStorage.persistStateNow()
        }
        updateNotificationProgressUpdates()
        removePlaybackNotification()
        // Clear a notification update that was already queued before the gate was set. Async
        // artwork rebuilds are suspended, so no later update can undo this removal.
        uiHandler.post {
            if (notificationClosed) removePlaybackNotification()
        }
        stopSelf()
    }

    private fun pausePlaybackForClose() {
        endTimelineSwitchForegroundHold()
        if (::player.isInitialized) {
            setPendingPauseCause("notification_close")
        }
        pausedByMute = false
        playDeferredByMute = false
        resumeAutoplayPolicy.onUserPause()
        if (::audioFocusController.isInitialized) {
            audioFocusController.onUserPause("notification_close")
        }
        if (::crossfadeController.isInitialized) {
            crossfadeController.cancel()
        }
        if (::fadeController.isInitialized) {
            fadeController.cancel()
        }
        if (::player.isInitialized) {
            player.pauseWithoutFade()
        }
        if (::sessionPlayer.isInitialized && sessionPlayer !== player) {
            setPendingPauseCause("notification_close")
            sessionPlayer.pause()
        }
    }

    private fun removePlaybackNotification() {
        stopForeground(Service.STOP_FOREGROUND_REMOVE)
        nm.cancel(NOTIFICATION_ID)
    }

    private fun resumeNotificationAfterClose() {
        notificationClosed = false
        if (!AppVisibility.isAppContentVisible) {
            if (::classicNotificationProvider.isInitialized) {
                classicNotificationProvider.resumeRebuilds()
            }
            if (::customNotificationProvider.isInitialized) {
                customNotificationProvider.resumeRebuilds()
            }
        }
        uiHandler.post { refreshNotificationActions() }
    }

    /**
     * Media notification visibility follows the app UI. While a counted activity is started the
     * notification is not posted and the service is not promoted to the foreground; leaving the
     * UI posts the notification from the activity-stop callback while the app is still inside the
     * foreground-service start grace period.
     */
    private fun onAppVisibilityChanged(visible: Boolean) {
        foregroundPromotionBlocked = false
        if (!::player.isInitialized) return
        PlaybackDiagnostics.refreshSessionSnapshot()
        if (isAppContentVisibleForNotification()) {
            hideNotificationForVisibleUi()
        } else {
            showNotificationForBackground()
        }
    }

    private fun isScreenInteractive(): Boolean = getSystemService<PowerManager>()?.isInteractive != false

    /**
     * The visible-UI notification gate only hides the media card/foreground promotion while the
     * app content is actually on an interactive screen. With the screen off (even if Android has
     * not stopped the activity yet) playback must keep its foreground notification/service.
     */
    private fun isAppContentVisibleForNotification(): Boolean = AppVisibility.isAppContentVisible && isScreenInteractive()

    /**
     * Shared gate for Media3's notification manager and its asynchronous provider callbacks:
     * the notification is hidden while the app content is visible on an interactive screen, after
     * the user closed it, and while paused in the background.
     */
    private fun shouldSuppressNotification(): Boolean =
        notificationClosed ||
            isAppContentVisibleForNotification() ||
            (pausedNotificationSuppressed && ::player.isInitialized && !activePlayer.playWhenReady)

    private fun installNotificationProvider(provider: MediaNotification.Provider) {
        val generation = ++notificationProviderGeneration
        setMediaNotificationProvider(
            SafeMediaNotificationProvider(
                delegate = provider,
                isActive = { generation == notificationProviderGeneration },
                shouldSuppressCallback = ::shouldSuppressNotification,
                onNotificationBuilt = { notification ->
                    if (generation == notificationProviderGeneration) {
                        latestNotificationId = notification.notificationId
                        latestNotification = notification.notification
                    }
                },
                onForegroundStartNotAllowed = { notification ->
                    if (generation == notificationProviderGeneration) {
                        onNotificationPromotionBlocked(
                            notification.notification,
                            notification.notificationId,
                        )
                    }
                },
            ),
        )
    }

    private fun hideNotificationForVisibleUi() {
        uiHandler.removeCallbacks(uiNotificationCleanupRunnable)
        if (!notificationClosed) {
            if (::classicNotificationProvider.isInitialized) {
                classicNotificationProvider.suspendRebuilds()
            }
            if (::customNotificationProvider.isInitialized) {
                customNotificationProvider.suspendRebuilds()
            }
        }
        removePlaybackNotification()
        updateNotificationProgressUpdates()
        if (!notificationClosed) {
            // The system provider loads artwork asynchronously and reports through a callback
            // that bypasses onUpdateNotification; remove a late notification once.
            uiHandler.postDelayed(uiNotificationCleanupRunnable, UI_NOTIFICATION_CLEANUP_DELAY_MS)
        }
    }

    private fun showNotificationForBackground() {
        uiHandler.removeCallbacks(uiNotificationCleanupRunnable)
        val session = mediaSession ?: return
        if (!notificationClosed && activePlayer.playWhenReady) {
            pausedNotificationSuppressed = false
            if (::classicNotificationProvider.isInitialized) {
                classicNotificationProvider.resumeRebuilds()
            }
            if (::customNotificationProvider.isInitialized) {
                customNotificationProvider.resumeRebuilds()
            }
            postMediaNotification(session, startInForeground = true)
            updateNotificationProgressUpdates()
        } else {
            // Leaving the app while paused must not leave a paused notification behind. Provider
            // rebuilds stay suspended until an explicit play intent clears the gate.
            pausedNotificationSuppressed = true
            removePlaybackNotification()
        }
    }

    private fun postMediaNotification(
        session: MediaSession,
        startInForeground: Boolean,
    ) {
        // Media3 catches ForegroundServiceStartNotAllowedException in the default implementation
        // and reports it through MediaSessionService.Listener.
        super.onUpdateNotification(session, startInForeground)
    }

    /**
     * The platform refused a foreground promotion (Android 12+ background start restriction).
     * Keep the media session and controls reachable without retrying the same rejected
     * promotion: try a direct foreground promotion when the service already has a foreground
     * start allowance, otherwise post the built media notification without foreground state.
     */
    private fun onForegroundStartBlocked() {
        PlaybackDiagnostics.record(
            event = "FGS_START_DENIED",
            cause = "media_session_service_listener",
            detail = "notification_promotion_rejected",
        )
        onNotificationPromotionBlocked(latestNotification, latestNotificationId)
    }

    private fun onNotificationPromotionBlocked(
        notification: Notification?,
        notificationId: Int,
    ) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            uiHandler.post { onNotificationPromotionBlocked(notification, notificationId) }
            return
        }
        if (shouldSuppressNotification()) return
        val target = notification ?: return
        if (startForegroundSafely(notificationId, target)) {
            if (foregroundPromotionBlocked) {
                Log.i(TAG, "Playback service returned to the foreground")
            }
            foregroundPromotionBlocked = false
            return
        }
        if (!foregroundPromotionBlocked) {
            Log.w(TAG, "Foreground service start not allowed; posting resumable notification")
            foregroundPromotionBlocked = true
        }
        postNotificationWithoutForeground(notificationId, target)
    }

    private val mediaPlaybackForegroundServiceType: Int
        get() =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            }

    private fun startForegroundSafely(
        notificationId: Int,
        notification: Notification,
    ): Boolean =
        try {
            Util.setForegroundServiceNotification(
                this,
                notificationId,
                notification,
                mediaPlaybackForegroundServiceType,
                FOREGROUND_SERVICE_TYPE_NAME,
            )
            true
        } catch (error: RuntimeException) {
            logForegroundPromotionFailure("Unable to promote playback service to foreground", error)
            false
        }

    private fun postNotificationWithoutForeground(
        notificationId: Int,
        notification: Notification,
    ) {
        try {
            nm.notify(notificationId, notification)
        } catch (error: RuntimeException) {
            logForegroundPromotionFailure("Unable to post fallback playback notification", error)
        }
    }

    private fun logForegroundPromotionFailure(
        message: String,
        error: RuntimeException? = null,
    ) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastForegroundFailureLogAt < FOREGROUND_FAILURE_LOG_INTERVAL_MS) return
        lastForegroundFailureLogAt = now
        PlaybackDiagnostics.record(
            event = "FGS_START_DENIED",
            cause = "foreground_promotion",
            detail =
                if (error != null) {
                    "$message (${error.javaClass.simpleName}: ${error.message})"
                } else {
                    message
                },
        )
        if (error != null) Log.w(TAG, message, error) else Log.w(TAG, message)
    }

    private fun pauseForDisconnect(cause: String = "output_disconnect") {
        val playbackWasActive = player.playWhenReady
        pausePlayback(cause)
        resumeAutoplayPolicy.onDisconnectPause(playbackWasActive)
    }

    private fun resumeAfterConnect() {
        if (!resumeAutoplayPolicy.canResumeOnConnect()) return
        resumeAutoplayPolicy.consumeResumeOnConnect()
        activePlayer.play()
    }

    /**
     * Resume-on-connect for a known output device. The policy/state updates still happen for every
     * route change; the output-device filter only decides whether playback may actually resume.
     */
    private fun handleRouteConnected(
        device: AudioDevice?,
        bluetooth: Boolean,
    ) {
        resumeAutoplayPolicy.onRouteConnected()
        if (!Preferences.isResumeOnConnect(bluetooth)) return
        if (!Preferences.isOutputDeviceAllowed(device)) return
        resumeAfterConnect()
    }

    private fun bluetoothOutputDevice(intent: Intent): AudioDevice {
        val device =
            IntentCompat.getParcelableExtra(
                intent,
                BluetoothDevice.EXTRA_DEVICE,
                BluetoothDevice::class.java,
            )
        // Reading the address/name requires BLUETOOTH_CONNECT on API 31+; older releases use the
        // legacy BLUETOOTH permission. The broadcast can arrive after the grant was revoked, so
        // fail closed instead of crashing.
        val address =
            if (!hasS() || checkSelfPermission(BLUETOOTH_CONNECT) == PERMISSION_GRANTED) {
                try {
                    device?.address
                } catch (_: SecurityException) {
                    null
                }
            } else {
                null
            }
        val name =
            if (!hasS() || checkSelfPermission(BLUETOOTH_CONNECT) == PERMISSION_GRANTED) {
                try {
                    device?.name
                } catch (_: SecurityException) {
                    null
                }
            } else {
                null
            }
        val direct = OutputDeviceCatalog.bluetoothA2dpDevice(address = address, name = name)
        if (Preferences.isOutputDeviceAllowed(direct)) return direct
        // The broadcast and the audio stack can expose different identities depending on the
        // BLUETOOTH_CONNECT timing (address vs advertised name). Accept any descriptor for the
        // same device that matches the saved selection before giving up.
        val nameOnly = OutputDeviceCatalog.bluetoothA2dpDevice(address = null, name = name)
        if (Preferences.isOutputDeviceAllowed(nameOnly)) return nameOnly
        val catalogDevice =
            OutputDeviceCatalog
                .currentOutputDevice(this)
                ?.takeIf { it.type == AudioDeviceType.BluetoothA2dp }
        if (catalogDevice != null && Preferences.isOutputDeviceAllowed(catalogDevice)) {
            return catalogDevice
        }
        return direct
    }

    /**
     * Headset button mapping is scoped to the active output device only when the user opted into
     * filtering; otherwise the legacy all-device behavior is kept without querying the audio stack.
     */
    private fun isHeadsetMappingAllowed(): Boolean {
        if (!Preferences.headsetDeviceFilterEnabled) return true
        if (Preferences.headsetDeviceFilterTokens.isEmpty()) return true
        return Preferences.isOutputDeviceAllowed(OutputDeviceCatalog.currentOutputDevice(this))
    }

    /**
     * Sleep-timer end: stop the music, and quit the playback session when the timer ended while
     * the app UI was not visible and the user opted into quitting.
     */
    private fun stopPlaybackForSleepTimer() {
        pausePlayback("sleep_timer")
        quitPlaybackServiceIfSleepTimerRequested()
    }

    private fun quitPlaybackServiceIfSleepTimerRequested() {
        // "Stop only music if app UI is in foreground": the session survives a foreground stop
        // so the user can keep browsing, but a background stop also releases the media service.
        if (preferences.getBoolean(SLEEP_TIMER_STOP_MUSIC_ONLY_IN_FOREGROUND, false) &&
            !AppVisibility.isUiVisible
        ) {
            endTimelineSwitchForegroundHold()
            lastTeardownCause = "sleep_timer"
            // Defer out of player callbacks: stopSelf() releases the session and the player.
            uiHandler.post {
                setPendingPauseCause("sleep_timer")
                pauseAllPlayersAndStopSelf()
            }
        }
    }

    /**
     * The player has a single pause-at-end flag shared by the queue stop position, the sleep
     * timer and the one-shot "stop after this song" repeat mode. Deriving it from every source
     * lets one cancel without clearing the others.
     */
    private fun updatePauseAtEndOfMediaItems() {
        if (::player.isInitialized) {
            player.exoPlayer.pauseAtEndOfMediaItems =
                queueStopsAtEndOfCurrentItem ||
                sleepTimerStopsAtEndOfCurrentItem ||
                RepeatPolicy.pausesAtEndOfSong(repeatPolicyState)
        }
    }

    /**
     * Pushes the two-axis repeat settings into the engine. Media3 only covers repeat one/all;
     * the remaining song-end and queue-end behaviors are handled by the service transitions.
     */
    private fun applyRepeatSettingsToPlayer() {
        if (!::player.isInitialized) return
        val expectedMode = RepeatPolicy.media3RepeatMode(repeatPolicyState)
        if (activePlayer.repeatMode != expectedMode) {
            activePlayer.repeatMode = expectedMode
        }
        updatePauseAtEndOfMediaItems()
        refreshMediaButtonCustomLayout()
    }

    private fun currentHeadsetConfig(): HeadsetButtonConfig =
        HeadsetButtonConfig(
            single = Preferences.headsetSingleClickAction,
            double = Preferences.headsetDoubleClickAction,
            triple = Preferences.headsetTripleClickAction,
            longPress = Preferences.headsetLongPressAction,
            fourPlusSeekForward = Preferences.headsetFourPlusSeekForward,
            delayMs = Preferences.headsetClickDelayMs,
        )

    private fun handleHeadsetDecision(decision: HeadsetButtonDecision) {
        when (decision) {
            is HeadsetButtonDecision.Dispatch -> {
                uiHandler.removeCallbacks(headsetClickRunnable)
                executeHeadsetAction(decision.action)
            }

            is HeadsetButtonDecision.Schedule -> {
                uiHandler.removeCallbacks(headsetClickRunnable)
                uiHandler.postDelayed(headsetClickRunnable, decision.delayMs)
            }

            HeadsetButtonDecision.Consumed -> {
                Unit
            }
        }
    }

    private fun dispatchScheduledHeadsetClick() {
        val config = currentHeadsetConfig()
        handleHeadsetDecision(headsetButtonController.onScheduledDispatch(config))
    }

    private fun executeHeadsetAction(action: HeadsetButtonAction) {
        if (!::player.isInitialized) return
        val target = activePlayer
        when (action) {
            HeadsetButtonAction.PlayPause -> {
                if (target.isPlaying) {
                    pausePlayback(lastMediaButtonCause)
                } else {
                    target.play()
                }
            }

            HeadsetButtonAction.Next -> {
                target.seekToNext()
            }

            HeadsetButtonAction.Previous -> {
                target.seekToPrevious()
            }

            HeadsetButtonAction.SeekForward -> {
                if (isSeekControlsAvailable()) target.seekForward() else target.seekToNext()
            }

            HeadsetButtonAction.SeekBackward -> {
                if (isSeekControlsAvailable()) target.seekBack() else target.seekToPrevious()
            }

            HeadsetButtonAction.Nothing -> {
                Unit
            }
        }
    }

    /**
     * Dedicated Next/Previous override. Returns true when the event belongs to this feature and
     * must not reach the default transport handling. Held-button repeats are consumed without
     * seeking again so a single AVRCP press cannot overshoot the configured amount.
     */
    private fun handleNextPreviousOverride(keyEvent: KeyEvent): Boolean {
        val mode = Preferences.headsetNextPreviousMode
        if (mode == HeadsetNextPreviousMode.SkipTracks) return false
        if (!::player.isInitialized) return false
        if (keyEvent.action != KeyEvent.ACTION_DOWN || keyEvent.repeatCount > 0) return true
        val seek = mode == HeadsetNextPreviousMode.Seek || isSeekControlsAvailable()
        val forward = keyEvent.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT
        when {
            seek && forward -> activePlayer.seekForward()
            seek -> activePlayer.seekBack()
            forward -> activePlayer.seekToNext()
            else -> activePlayer.seekToPrevious()
        }
        return true
    }

    private fun resetHeadsetClickState() {
        uiHandler.removeCallbacks(headsetClickRunnable)
        headsetButtonController.reset()
    }

    private val repeatCommand: CommandButton
        get() =
            when (activePlayer.repeatMode) {
                Player.REPEAT_MODE_ALL -> customCommands[3]
                Player.REPEAT_MODE_ONE -> customCommands[4]
                else -> customCommands[2]
            }

    private val pauseOnZeroVolume: Boolean
        get() = preferences.getBoolean(PAUSE_ON_ZERO_VOLUME, false)
    private val sequentialTimeline: Boolean
        get() = preferences.getString(QUEUE_NEXT_MODE, "1") == "1"
    private val handleAudioFocus: Boolean
        get() = false
    private val rememberTrackPosition: Boolean
        get() = preferences.getBoolean(REMEMBER_TRACK_POSITION, false)
    private val repeatPolicyState: RepeatPolicy.State
        get() = Preferences.repeatState
    private val maxSeekToPreviousMs: Long
        get() = if (Preferences.previousButtonRestartsTrack()) REWIND_INSTEAD_PREVIOUS_MILLIS else 0
    private val seekForwardInterval: Long
        get() = Preferences.seekForwardIntervalSeconds * 1000L
    private val seekBackInterval: Long
        get() = Preferences.seekBackIntervalSeconds * 1000L
    private val fadeInDuration: Long
        get() = Preferences.fadeInDurationMs.toLong()
    private val fadeOutDuration: Long
        get() = Preferences.fadeOutDurationMs.toLong()

    private val hasCastPlayback: Boolean
        get() = resources.getBoolean(R.bool.enable_cast_playback)

    private fun isSeekControlsAvailable(): Boolean = Preferences.isSeekControlsAvailable(activePlayer.duration)

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        PlaybackDiagnostics.initialize(this)
        PlaybackDiagnostics.record("SERVICE_CREATED", cause = "service_onCreate")
        currentOutputType = OutputDeviceCatalog.currentOutputDevice(this)?.type ?: AudioDeviceType.Unknown
        previousOutputType = currentOutputType
        setListener(notificationServiceListener)
        AppVisibility.addListener(appVisibilityListener)
        // A process kept alive without onDestroy must not leave the Cast sink mute/capture latched.
        CastDecodeRegistry.release()
        nm = requireNotNull(getSystemService<NotificationManager>())
        createNotificationChannel()

        customCommands =
            listOf(
                CommandButton
                    .Builder(CommandButton.ICON_SHUFFLE_OFF)
                    .setDisplayName(getString(R.string.shuffle_mode))
                    .setPlayerCommand(Player.COMMAND_SET_SHUFFLE_MODE, true)
                    .build(),
                CommandButton
                    .Builder(CommandButton.ICON_SHUFFLE_ON)
                    .setDisplayName(getString(R.string.shuffle_mode))
                    .setPlayerCommand(Player.COMMAND_SET_SHUFFLE_MODE, false)
                    .build(),
                CommandButton
                    .Builder(CommandButton.ICON_REPEAT_OFF)
                    .setDisplayName(getString(R.string.repeat_mode))
                    .setPlayerCommand(Player.COMMAND_SET_REPEAT_MODE, Player.REPEAT_MODE_ALL)
                    .build(),
                CommandButton
                    .Builder(CommandButton.ICON_REPEAT_ALL)
                    .setDisplayName(getString(R.string.repeat_mode))
                    .setPlayerCommand(Player.COMMAND_SET_REPEAT_MODE, Player.REPEAT_MODE_ONE)
                    .build(),
                CommandButton
                    .Builder(CommandButton.ICON_REPEAT_ONE)
                    .setDisplayName(getString(R.string.repeat_mode))
                    .setPlayerCommand(Player.COMMAND_SET_REPEAT_MODE, Player.REPEAT_MODE_OFF)
                    .build(),
            )

        playerThread.start()
        CastDecodeRegistry.setCaptureSupported(!equalizerManager.audioFloatOutput.value)
        player =
            AdvancedForwardingPlayer(
                ExoPlayer
                    .Builder(this)
                    .setWakeMode(C.WAKE_MODE_LOCAL)
                    .setAudioAttributes(
                        AudioAttributes
                            .Builder()
                            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                            .setUsage(C.USAGE_MEDIA)
                            .build(),
                        handleAudioFocus,
                    ).setTrackSelector(audioOnlyTrackSelector(this))
                    .setRenderersFactory(
                        DecoderRendererConfig.apply(
                            SsilencceRenderersFactory(
                                this,
                                balanceProcessor,
                                monoProcessor,
                                replayGainProcessor,
                                isGaplessEnabled = { Preferences.isGaplessPlaybackEnabled },
                                castPcmTapProcessor = castPcmTapProcessor.takeIf { hasCastPlayback },
                                castSinkMuteProcessor = castSinkMuteProcessor.takeIf { hasCastPlayback },
                            ).setEnableAudioFloatOutput(equalizerManager.audioFloatOutput.value)
                                .setMediaCodecSelector(AlacWorkaroundCodecSelector())
                                .setEnableDecoderFallback(true),
                            mode = Preferences.decoderMode,
                            forceAsynchronousQueueing = Preferences.mediaCodecAsynchronousQueueing,
                        ),
                    ).setMediaSourceFactory(
                        DefaultMediaSourceFactory(
                            this,
                            ExtraExtractorsFactory(
                                DefaultExtractorsFactory()
                                    .setConstantBitrateSeekingEnabled(true)
                                    .also {
                                        if (preferences.getBoolean(MP3_INDEX_SEEKING, false)) {
                                            it.setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING)
                                        }
                                    },
                            ),
                        ),
                    ).setSkipSilenceEnabled(equalizerManager.skipSilence.value)
                    // Becoming-noisy is handled by the service's gated disconnect check so a
                    // Bluetooth route flap/codec renegotiation cannot pause playback blindly.
                    .setHandleAudioBecomingNoisy(false)
                    .setMaxSeekToPreviousPositionMs(maxSeekToPreviousMs)
                    .setSeekBackIncrementMs(seekBackInterval)
                    .setSeekForwardIncrementMs(seekForwardInterval)
                    .setPlaybackLooper(playerThread.looper)
                    .build(),
            )

        volumeController = PlaybackVolumeController(player)
        player.exoPlayer.addAnalyticsListener(
            object : AnalyticsListener {
                override fun onAudioInputFormatChanged(
                    eventTime: AnalyticsListener.EventTime,
                    format: androidx.media3.common.Format,
                    decoderReuseEvaluation: DecoderReuseEvaluation?,
                ) {
                    val mediaId = player.exoPlayer.currentMediaItem?.mediaId ?: return
                    PlaybackDecoderRegistry.onFormat(mediaId, format)
                }

                override fun onAudioDecoderInitialized(
                    eventTime: AnalyticsListener.EventTime,
                    decoderName: String,
                    initializedTimestampMs: Long,
                    initializationDurationMs: Long,
                ) {
                    val mediaId = player.exoPlayer.currentMediaItem?.mediaId ?: return
                    PlaybackDecoderRegistry.onDecoder(mediaId, decoderName)
                }
            },
        )
        fadeController =
            PlaybackFadeController(
                scope = serviceScope,
                volumeController = volumeController,
                fadeInDurationMs = { fadeInDuration },
                fadeOutDurationMs = { fadeOutDuration },
            )
        player.onPlayRequested = fadeController::onPlayRequested
        player.onPauseRequested = { commit ->
            if (::crossfadeController.isInitialized) crossfadeController.cancel()
            fadeController.requestPause(commit)
        }
        player.canStartPlayback = {
            !Preferences.preventPlaybackWhenMuted || !audioOutputObserver.isMutedNow()
        }
        player.onPlaybackBlocked = {
            playDeferredByMute = true
            playbackIntentActive = false
            PlaybackDiagnostics.record(
                event = "PLAY_BLOCKED_MUTED",
                cause = "prevent_playback_when_muted",
            )
            // A route transition can report a transient muted state while the screen is off;
            // re-check once so the deferred play is not stranded without a later volume event.
            scheduleMutePolicyCheck()
            if (AppVisibility.isUiVisible) {
                showToast(R.string.playback_muted_message)
            }
        }
        crossfadeController =
            CrossfadeController(
                mainPlayer = player.exoPlayer,
                volumeController = volumeController,
                configProvider = ::currentCrossfadeConfig,
                isCrossfadeAllowed = {
                    !isCasting &&
                        abRepeat == null &&
                        !queueStopsAtEndOfCurrentItem &&
                        !sleepTimerStopsAtEndOfCurrentItem &&
                        !RepeatPolicy.pausesAtEndOfSong(repeatPolicyState) &&
                        repeatPolicyState.songEnd != RepeatPolicy.SongEnd.LoadNextAndPause
                },
                isGaplessPlaybackEnabled = { Preferences.isGaplessPlaybackEnabled },
                baseVolumeProvider = { volumeController.currentOutputVolume },
                secondaryPlayerFactory = ::createCrossfadePlayer,
                configureSecondaryProcessors = ::applyCrossfadeProcessorState,
                resolveIncomingGain = ::resolveCrossfadeReplayGain,
                onCommitRequested = { mediaId -> crossfadeCommitMediaId = mediaId },
            )
        player.onSeekToNextRequested = crossfadeController::onNextCommand
        player.onSeekToPreviousRequested = crossfadeController::cancel

        player.exoPlayer.shuffleOrder = ImprovedShuffleOrder(0, 0, Random.nextLong())
        ShuffleStateHolder.update(ShuffleModeState.Off)
        player.setSequentialTimelineEnabled(sequentialTimeline)
        player.previousButtonRestartsTrack = Preferences.previousButtonRestartsTrack()
        castPlayback = CastPlaybackProvider.get(this)
        sessionPlayer = castPlayback.createSessionPlayer(player)
        sessionPlayer.addListener(this)
        applyRepeatSettingsToPlayer()

        audioFocusController =
            AudioFocusController(
                context = this,
                player = player.exoPlayer,
                preferences = preferences,
                volumeController = volumeController,
                onPlaybackStart = { fadeController.onPlayRequested(player.isPlaying) },
                onPendingAskChanged = ::broadcastAudioFocusAsk,
                onPauseCause = { cause ->
                    if (::player.isInitialized && player.playWhenReady) {
                        setPendingPauseCause(cause)
                    }
                },
                onPlaybackIntentRevoked = ::revokePlaybackIntentWhilePaused,
            )
        player.onPlaybackIntent = { playWhenReady ->
            if (!playWhenReady) {
                pausedByMute = false
                playDeferredByMute = false
                resumeAutoplayPolicy.onUserPause()
                endTimelineSwitchForegroundHold()
            }
            audioFocusController.onPlaybackIntent(playWhenReady)
        }

        mediaSession =
            with(MediaLibrarySession.Builder(this, sessionPlayer, this)) {
                setId(packageName)
                setSessionActivity(createSessionActivityIntent())
                setBitmapLoader(CacheBitmapLoader(CoilBitmapLoader(this@PlaybackService)))
                build()
            }

        setForegroundServiceTimeoutMs(FOREGROUND_SERVICE_TIMEOUT)
        systemNotificationProvider =
            SsilencceMediaNotificationProvider(
                this,
                { _ -> NOTIFICATION_ID },
                CHANNEL_ID,
                R.string.playing_notification_name,
                favoriteStateProvider = { currentSongIsFavorite },
                seekControlsAvailableProvider = ::isSeekControlsAvailable,
            ).apply {
                setSmallIcon(R.drawable.ic_stat_music_playback)
            }
        customNotificationProvider =
            CustomLayoutMediaNotificationProvider(
                this,
                { _ -> NOTIFICATION_ID },
                CHANNEL_ID,
                R.string.playing_notification_name,
                favoriteStateProvider = { currentSongIsFavorite },
                seekControlsAvailableProvider = ::isSeekControlsAvailable,
                songAppearanceDao = songAppearanceDao,
            )
        classicNotificationProvider =
            ClassicMediaNotificationProvider(
                this,
                { _ -> NOTIFICATION_ID },
                CHANNEL_ID,
                R.string.playing_notification_name,
                favoriteStateProvider = { currentSongIsFavorite },
                seekControlsAvailableProvider = ::isSeekControlsAvailable,
                songAppearanceDao = songAppearanceDao,
            )
        applyNotificationStyle(updateNotification = false)

        mediaStoreObserver.init(this)

        persistentStorage = PersistentStorage(this, serviceScope, player)
        persistentStorage.playbackIntentActive = { playbackIntentActive }
        playlistQueueSync.attach(playlistQueueHandler)
        persistentStorage.restoreState { items, shuffleOrder ->
            val shouldResume =
                !SessionRecoveryGuard.consumed &&
                    preferences.getBoolean(SESSION_RECOVERY, false) &&
                    persistentStorage.wasPlaying
            suppressNextPerTrackRestore = items.mediaItems.isNotEmpty()
            player.setMediaItems(
                NotificationArtworkPolicy.apply(items.mediaItems),
                items.startIndex,
                items.startPositionMs,
            )
            updateWakeMode(player.currentMediaItem)
            if (items.mediaItems.isEmpty()) {
                suppressNextPerTrackRestore = false
            }
            player.prepare()
            if (player.shuffleModeEnabled && shuffleOrder != null) {
                player.exoPlayer.shuffleOrder = shuffleOrder
            }
            syncShuffleState()
            if (isCasting && items.mediaItems.isNotEmpty()) {
                // The service may have been recreated while a receiver is still connected: the
                // session player is remote, so the restored queue must be sent there as well.
                sessionPlayer.setMediaItems(
                    items.mediaItems,
                    items.startIndex.coerceIn(0, items.mediaItems.lastIndex),
                    items.startPositionMs,
                )
                sessionPlayer.repeatMode = player.repeatMode
                if (sessionPlayer.isCommandAvailable(Player.COMMAND_SET_SHUFFLE_MODE)) {
                    sessionPlayer.shuffleModeEnabled = player.shuffleModeEnabled
                }
                sessionPlayer.prepare()
            }
            if (shouldResume && items.mediaItems.isNotEmpty()) {
                SessionRecoveryGuard.consumed = true
                sessionRecoveryResumeRequested = true
                sessionRecoveryRetryDone = false
                PlaybackDiagnostics.record(
                    event = "SESSION_RECOVERY",
                    cause = "opt_in_resume",
                    detail = "items=${items.mediaItems.size}",
                )
                activePlayer.play()
                uiHandler.post { ensureSessionRecoveryStarted() }
            }
        }
        startTrackPositionObserver()

        sleepTimer.addFinishListener { sleepParams ->
            val target = activePlayer
            if (sleepParams.pendingQuit || !target.playWhenReady || !target.isPlaying) {
                return@addFinishListener
            }
            PlaybackDiagnostics.record("SLEEP_TIMER_END", cause = "sleep_timer")
            if (::crossfadeController.isInitialized) {
                crossfadeController.cancel()
            }
            if (isCasting) {
                // Volume fading and the volume controller are local-only; the receiver is paused
                // directly instead.
                setPendingPauseCause("sleep_timer")
                target.pause()
                quitPlaybackServiceIfSleepTimerRequested()
            } else if (sleepParams.fadeOut) {
                fadeController.fadeOut(sleepParams.fadeDuration) {
                    setPendingPauseCause("sleep_timer")
                    player.pauseWithoutFade()
                    quitPlaybackServiceIfSleepTimerRequested()
                }
            } else {
                stopPlaybackForSleepTimer()
            }
        }
        sleepTimer.addStopAtEndListener { armed ->
            uiHandler.post {
                sleepTimerStopsAtEndOfCurrentItem = armed
                updatePauseAtEndOfMediaItems()
                if (::crossfadeController.isInitialized) {
                    if (armed) crossfadeController.cancel() else crossfadeController.refresh()
                }
            }
        }

        preferences.registerOnSharedPreferenceChangeListener(this)
        audioOutputObserver.startObserver()

        prepareEqualizerAndSoundSettings()
        registerReceivers()
        LockScreenPlaybackClock.onPlaybackIntentChanged(activePlayer.playWhenReady)
        updateLockScreenReceiver()
    }

    /**
     * Media3 asks the service for every notification refresh. While the app UI is visible the
     * notification and the foreground promotion are suppressed; the notification is posted again
     * when the last activity stops. While the user has closed the notification, skip the manager
     * update entirely; a bound activity keeps this service alive, so Media3 would otherwise
     * repost the paused notification on the next player event.
     */
    override fun onUpdateNotification(
        session: MediaSession,
        startInForegroundRequired: Boolean,
    ) {
        if (shouldSuppressNotification()) {
            removePlaybackNotification()
            return
        }
        // Media3 treats startInForegroundRequired=false as stopForeground(DETACH), even while the
        // player is still playing. Never let a stale/transient non-engaged snapshot or a timeline
        // replacement demote the service: re-promoting from the background is rejected on
        // Android 12+ and the idle service is then stopped by the system.
        val keepForeground =
            startInForegroundRequired ||
                (!foregroundPromotionBlocked && isPlaybackForegroundExpected())
        super.onUpdateNotification(session, keepForeground)
    }

    /**
     * Whether playback is active enough that the foreground notification must be kept (playing,
     * buffering, active play intent, a transient audio-focus pause with auto-resume armed or an
     * in-flight timeline replacement that keeps playback). A user pause or an ended/empty queue is
     * not included, so Media3's normal foreground timeout still demotes the service.
     */
    private fun isPlaybackForegroundExpected(): Boolean {
        if (!::player.isInitialized) return false
        val target = activePlayer
        if (target.mediaItemCount == 0) return false
        val engaged =
            target.playWhenReady &&
                (
                    target.playbackState == Player.STATE_READY ||
                        target.playbackState == Player.STATE_BUFFERING
                )
        return engaged ||
            (playbackIntentActive && (target.playWhenReady || isTransientFocusResumePending)) ||
            timelineSwitchForegroundHold
    }

    /**
     * A manual notification refresh (progress tick, shuffle/favorite change, preference change)
     * must keep the foreground state whenever playback is still active in the background.
     */
    private fun shouldKeepForegroundForNotificationRefresh(): Boolean =
        !foregroundPromotionBlocked &&
            !shouldSuppressNotification() &&
            isPlaybackForegroundExpected()

    private fun beginTimelineSwitchForegroundHold() {
        if (isCasting || !::player.isInitialized) return
        timelineSwitchForegroundHold = true
        timelineSwitchForegroundHoldTimeout?.let(uiHandler::removeCallbacks)
        val timeout =
            Runnable {
                timelineSwitchForegroundHold = false
                timelineSwitchForegroundHoldTimeout = null
            }
        timelineSwitchForegroundHoldTimeout = timeout
        uiHandler.postDelayed(timeout, TIMELINE_SWITCH_FOREGROUND_HOLD_TIMEOUT_MS)
    }

    private fun endTimelineSwitchForegroundHold() {
        if (!timelineSwitchForegroundHold) return
        timelineSwitchForegroundHold = false
        timelineSwitchForegroundHoldTimeout?.let(uiHandler::removeCallbacks)
        timelineSwitchForegroundHoldTimeout = null
    }

    /**
     * Explicit pause or permanent audio-focus loss while the player is already paused (for example
     * during a transient focus pause) emits no onPlayWhenReadyChanged callback. Revoke the resume
     * intent and persisted was-playing state here so the notification follows the normal paused
     * demotion instead of retaining the foreground for a stale intent.
     */
    private fun revokePlaybackIntentWhilePaused(cause: String) {
        val hadHold = timelineSwitchForegroundHold
        endTimelineSwitchForegroundHold()
        if (isCasting || !playbackIntentActive) {
            if (hadHold) refreshNotificationActions()
            return
        }
        playbackIntentActive = false
        val pendingCause = takePendingPauseCause()
        val resolvedCause = if (cause == "user_request") pendingCause ?: cause else cause
        lastPauseCause = resolvedCause
        PlaybackDiagnostics.record(
            event = "PAUSE",
            cause = resolvedCause,
            detail = "reason=noop_pause transient_focus=false intent_revoked=true",
        )
        PlaybackDiagnostics.setSessionActive(false)
        if (::persistentStorage.isInitialized) {
            persistentStorage.markNotPlaying()
            persistentStorage.saveState()
        }
        refreshNotificationActions()
    }

    /**
     * Closing from recents keeps active playback (and its notification) until the user closes it
     * from the notification. Paused sessions are torn down completely instead of leaving a
     * started service and a lingering notification behind.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        val stopWhenClosed = preferences.getBoolean(STOP_WHEN_CLOSED_FROM_RECENTS, false)
        val active = isPlaybackActive()
        val cause =
            when {
                stopWhenClosed -> "stop_when_closed_from_recents"
                !active -> "recents_removed_inactive"
                else -> "recents_removed_active"
            }
        PlaybackDiagnostics.record(
            event = "ON_TASK_REMOVED",
            cause = cause,
            detail = "playback_active=$active",
        )
        if (stopWhenClosed || !active) {
            stopPlaybackServiceAndNotification(cause)
            return
        }
        val session = mediaSession ?: return
        // The app is going away; promote from this callback even if the last activity stop was
        // not delivered first. The shared gate still hides the notification when needed.
        onUpdateNotification(session, startInForegroundRequired = true)
    }

    private fun isPlaybackActive(): Boolean =
        ::player.isInitialized &&
            activePlayer.mediaItemCount > 0 &&
            (activePlayer.playWhenReady || (playbackIntentActive && isTransientFocusResumePending))

    private fun stopPlaybackServiceAndNotification(cause: String = "on_task_removed") {
        endTimelineSwitchForegroundHold()
        lastTeardownCause = cause
        notificationClosed = true
        if (::classicNotificationProvider.isInitialized) {
            classicNotificationProvider.suspendRebuilds()
        }
        if (::customNotificationProvider.isInitialized) {
            customNotificationProvider.suspendRebuilds()
        }
        uiHandler.removeCallbacks(notificationProgressRunnable)
        uiHandler.removeCallbacks(uiNotificationCleanupRunnable)
        removePlaybackNotification()
        if (::player.isInitialized && activePlayer.playWhenReady) {
            setPendingPauseCause(cause)
        }
        pauseAllPlayersAndStopSelf()
    }

    override fun onDestroy() {
        notificationProviderGeneration++
        latestNotification = null
        val teardownCause = lastTeardownCause ?: "service_destroyed"
        val playbackActiveAtDestroy =
            ::player.isInitialized &&
                (playbackIntentActive || player.playWhenReady || activePlayer.playWhenReady)
        PlaybackDiagnostics.recordTeardown(teardownCause, playbackActiveAtDestroy)
        lastTeardownCause = null
        playlistQueueSync.detach(playlistQueueHandler)
        if (!player.playWhenReady) {
            persistentStorage.markNotPlaying()
        }
        AppVisibility.removeListener(appVisibilityListener)
        clearListener()
        endTimelineSwitchForegroundHold()
        uiHandler.removeCallbacks(uiNotificationCleanupRunnable)
        if (::fadeController.isInitialized) {
            fadeController.release()
        }
        if (::crossfadeController.isInitialized) {
            crossfadeController.release()
        }
        persistentStorage.finish()
        persistTrackPositionOnDestroy()
        super.onDestroy()
        if (bluetoothConnectedRegistered) {
            unregisterReceiver(bluetoothReceiver)
            bluetoothConnectedRegistered = false
        }
        if (headsetReceiverRegistered) {
            unregisterReceiver(headsetReceiver)
            headsetReceiverRegistered = false
        }
        if (lockScreenReceiverRegistered) {
            runCatching { unregisterReceiver(lockScreenReceiver) }
            lockScreenReceiverRegistered = false
        }
        if (notificationScreenReceiverRegistered) {
            runCatching { unregisterReceiver(notificationScreenReceiver) }
            notificationScreenReceiverRegistered = false
        }
        if (becomingNoisyReceiverRegistered) {
            runCatching { unregisterReceiver(becomingNoisyReceiver) }
            becomingNoisyReceiverRegistered = false
        }
        pendingDisconnectRunnable?.let(uiHandler::removeCallbacks)
        pendingDisconnectRunnable = null
        pendingDisconnectKinds.clear()
        uiHandler.removeCallbacks(muteConfirmationRunnable)
        muteConfirmationsRemaining = 0
        eqStateHandler?.removeCallbacksAndMessages(null)
        uiHandler.removeCallbacks(abRepeatRunnable)
        uiHandler.removeCallbacks(notificationProgressRunnable)
        if (::customNotificationProvider.isInitialized) {
            customNotificationProvider.release()
        }
        if (::classicNotificationProvider.isInitialized) {
            classicNotificationProvider.release()
        }
        resetHeadsetClickState()
        serviceScope.cancel()
        preferences.unregisterOnSharedPreferenceChangeListener(this)
        audioOutputObserver.stopObserver()
        mediaStoreObserver.stop(this)
        mediaSession?.release()
        if (::audioFocusController.isInitialized) {
            audioFocusController.release()
        }
        if (::sessionPlayer.isInitialized) {
            sessionPlayer.removeListener(this)
        }
        if (::castPlayback.isInitialized) {
            castPlayback.release()
        }
        CastDecodeRegistry.release()
        if (::sessionPlayer.isInitialized) {
            // In Cast flavors this releases both the remote player and the local player.
            sessionPlayer.release()
        } else {
            player.removeListener(this)
            player.release()
        }
        playerThread.quitSafely()
        equalizerManager.release()
        sleepTimer.release()
        isRunning = false
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        PlaybackDiagnostics.record(
            event = "SERVICE_ON_TRIM_MEMORY",
            cause = "system_memory_pressure",
            detail = "level=$level",
        )
    }

    override fun onLowMemory() {
        super.onLowMemory()
        PlaybackDiagnostics.record(
            event = "SERVICE_ON_LOW_MEMORY",
            cause = "system_memory_pressure",
        )
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val action = intent?.action
        if (intent != null &&
            action != MEDIA3_CUSTOM_ACTION &&
            !intent.hasExtra(MEDIA3_SELF_START_INTENT_UID_EXTRA)
        ) {
            satisfyForegroundStartRequirement()
        }
        when (action) {
            ACTION_TOGGLE_FAVORITE -> {
                toggleFavorite()
                return START_STICKY
            }

            ACTION_TOGGLE_SHUFFLE -> {
                toggleShuffle()
                return START_STICKY
            }

            ACTION_CYCLE_REPEAT -> {
                cycleRepeat()
                return START_STICKY
            }

            ACTION_NEXT -> {
                if (::player.isInitialized) activePlayer.seekToNext()
                return START_STICKY
            }

            ACTION_PREVIOUS -> {
                if (::player.isInitialized) activePlayer.seekToPrevious()
                return START_STICKY
            }
        }
        return try {
            super.onStartCommand(intent, flags, startId)
        } catch (error: RuntimeException) {
            if (ForegroundStartGuard.isForegroundStartNotAllowed(error)) {
                logForegroundPromotionFailure(
                    "Playback service start rejected while in background",
                    error,
                )
                stopSelf()
                START_NOT_STICKY
            } else {
                throw error
            }
        }
    }

    /**
     * A startForegroundService() call can come from Media3's MediaButtonReceiver, a notification
     * play action PendingIntent or a home-widget PendingIntent action. Media3's own promotion
     * path handles the normal case, but while our visible-UI/closed/paused notification gate
     * suppresses the real notification, or when Media3's later promotion is rejected, the
     * platform start obligation must be satisfied here. Use the current media notification when
     * it may be shown; otherwise run a deferred secret placeholder start/stop handshake without
     * changing the visible-UI notification policy.
     */
    private fun satisfyForegroundStartRequirement() {
        if (!::nm.isInitialized) return
        val notification = latestNotification
        if (!shouldSuppressNotification() &&
            notification != null &&
            startForegroundSafely(latestNotificationId, notification)
        ) {
            foregroundPromotionBlocked = false
            return
        }
        val placeholder =
            Notification
                .Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_music_playback)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(Notification.VISIBILITY_SECRET)
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_DEFERRED)
                    }
                }.build()
        try {
            Util.setForegroundServiceNotification(
                this,
                NOTIFICATION_ID,
                placeholder,
                mediaPlaybackForegroundServiceType,
                FOREGROUND_SERVICE_TYPE_NAME,
            )
            stopForeground(Service.STOP_FOREGROUND_REMOVE)
        } catch (error: RuntimeException) {
            logForegroundPromotionFailure(
                "Unable to satisfy the foreground service start requirement",
                error,
            )
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = mediaSession

    override fun onConnect(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): MediaSession.ConnectionResult {
        val connectionResult = super.onConnect(session, controller)
        val availableCommands =
            MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                .buildUpon()

        availableCommands.add(SessionCommand(Playback.CYCLE_REPEAT, Bundle.EMPTY))
        availableCommands.add(SessionCommand(Playback.TOGGLE_SHUFFLE, Bundle.EMPTY))
        availableCommands.add(SessionCommand(Playback.SET_SHUFFLE_STATE, Bundle.EMPTY))
        availableCommands.add(SessionCommand(Playback.GET_SHUFFLE_STATE, Bundle.EMPTY))
        availableCommands.add(SessionCommand(Playback.TOGGLE_FAVORITE, Bundle.EMPTY))
        availableCommands.add(SessionCommand(Playback.SEEK_FORWARD, Bundle.EMPTY))
        availableCommands.add(SessionCommand(Playback.SEEK_BACK, Bundle.EMPTY))
        if (controller.uid == Process.myUid()) {
            availableCommands.add(SessionCommand(Playback.ADD_TO_PLAYLIST, Bundle.EMPTY))
            availableCommands.add(SessionCommand(Playback.CLOSE_NOTIFICATION, Bundle.EMPTY))
            APP_INTERNAL_COMMANDS.forEach { availableCommands.add(SessionCommand(it, Bundle.EMPTY)) }
        }
        availableCommands.add(SessionCommand(Playback.SET_UNSHUFFLED_ORDER, Bundle.EMPTY))
        availableCommands.add(SessionCommand(Playback.SET_STOP_POSITION, Bundle.EMPTY))
        if (controller.uid == Process.myUid()) {
            availableCommands.add(
                SessionCommand(Playback.EVENT_REPEAT_LOAD_NEXT_PAUSE_CHANGED, Bundle.EMPTY),
            )
            availableCommands.add(
                SessionCommand(Playback.EVENT_SHUFFLE_STATE_CHANGED, Bundle.EMPTY),
            )
        }

        val resultBuilder =
            MediaSession.ConnectionResult
                .AcceptedResultBuilder(session)
                .setAvailableSessionCommands(availableCommands.build())
                .setAvailablePlayerCommands(connectionResult.availablePlayerCommands)
        if (isAutoController(session, controller)) {
            resultBuilder.setMediaButtonPreferences(autoMediaButtonPreferences())
        } else if (session.isRemoteController(controller)) {
            resultBuilder.setMediaButtonPreferences(systemMediaButtonPreferences(session))
        }
        return resultBuilder.build()
    }

    private fun isAutoController(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
    ): Boolean = session.isAutomotiveController(controller) || session.isAutoCompanionController(controller)

    private fun autoMediaButtonPreferences(): ImmutableList<CommandButton> {
        val hasTimeline = !player.currentTimeline.isEmpty
        if (!hasTimeline) return ImmutableList.of()
        return ImmutableList
            .builder<CommandButton>()
            .addAll(
                AutoMediaButtons.build(
                    context = this,
                    hasTimeline = true,
                    seekControlsAvailable = isSeekControlsAvailable(),
                    favorite = currentSongIsFavorite,
                    shuffleEnabled = player.shuffleModeEnabled,
                    randomize = currentShuffleState() == ShuffleModeState.Randomize,
                ),
            ).add(repeatCommand)
            .build()
    }

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onPlayerCommandRequest(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        playerCommand: Int,
    ): Int {
        if (playerCommand == Player.COMMAND_PLAY_PAUSE || playerCommand == Player.COMMAND_STOP) {
            val source = controllerSource(controller)
            if (playerCommand == Player.COMMAND_STOP) {
                if (player.playWhenReady) {
                    setPendingPauseCause("stop($source)")
                }
            } else if (!pendingPauseCauseFromButton) {
                setPendingPauseCause("user($source)")
            }
        }
        if (playerCommand == Player.COMMAND_PLAY_PAUSE &&
            controller.uid != Process.myUid() &&
            !player.playWhenReady &&
            resumeAutoplayPolicy.shouldBlockExternalPlay()
        ) {
            Log.d(TAG, "Blocked external play request while preventing unwanted autoplay")
            setPendingPauseCause(null)
            PlaybackDiagnostics.record(
                event = "PLAY_BLOCKED_AUTOPLAY",
                cause = controllerSource(controller),
            )
            return SessionResult.RESULT_ERROR_INVALID_STATE
        }
        return super.onPlayerCommandRequest(session, controller, playerCommand)
    }

    private fun controllerSource(controller: MediaSession.ControllerInfo): String {
        val pkg = controller.packageName
        return when {
            controller.uid == Process.myUid() || pkg == packageName -> "ui"
            pkg.contains("systemui", ignoreCase = true) -> "notification"
            else -> "external_controller($pkg)"
        }
    }

    override fun onMediaButtonEvent(
        session: MediaSession,
        controllerInfo: MediaSession.ControllerInfo,
        intent: Intent,
    ): Boolean {
        val ke = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        if (ke == null) {
            return super.onMediaButtonEvent(session, controllerInfo, intent)
        }
        if (ke.action == KeyEvent.ACTION_DOWN && ke.repeatCount == 0) {
            lastMediaButtonCause = "media_button(${KeyEvent.keyCodeToString(ke.keyCode)},device=${ke.deviceId})"
        }
        val mappingAllowed = isHeadsetMappingAllowed()
        if (ke.keyCode == KeyEvent.KEYCODE_MEDIA_NEXT || ke.keyCode == KeyEvent.KEYCODE_MEDIA_PREVIOUS) {
            if (mappingAllowed && handleNextPreviousOverride(ke)) return true
            return super.onMediaButtonEvent(session, controllerInfo, intent)
        }
        if (ke.keyCode in headsetSeekKeyCodes && !isSeekControlsAvailable()) {
            // Dedicated FF/RW keys fall back to the next/previous item for short audio.
            if (ke.action == KeyEvent.ACTION_DOWN && ke.repeatCount == 0) {
                if (ke.keyCode == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD) {
                    activePlayer.seekToNext()
                } else {
                    activePlayer.seekToPrevious()
                }
            }
            return true
        }
        if (ke.keyCode !in headsetKeyCodes) {
            noteMediaButtonFallback(ke)
            return super.onMediaButtonEvent(session, controllerInfo, intent)
        }
        if (!mappingAllowed) {
            // Filtered-out output: leave the default MediaSession behavior untouched.
            noteMediaButtonFallback(ke)
            resetHeadsetClickState()
            return super.onMediaButtonEvent(session, controllerInfo, intent)
        }
        if (ke.action == KeyEvent.ACTION_DOWN) {
            val config = currentHeadsetConfig()
            val decision =
                if (ke.repeatCount > 0) {
                    headsetButtonController.onRepeat(config)
                } else {
                    headsetButtonController.onDown(config)
                }
            handleHeadsetDecision(decision)
        }
        return true
    }

    private fun noteMediaButtonFallback(ke: KeyEvent) {
        if (ke.action != KeyEvent.ACTION_DOWN) return
        if (ke.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE ||
            ke.keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
            ke.keyCode == KeyEvent.KEYCODE_MEDIA_PLAY ||
            ke.keyCode == KeyEvent.KEYCODE_MEDIA_PAUSE ||
            ke.keyCode == KeyEvent.KEYCODE_MEDIA_STOP
        ) {
            setPendingPauseCause(lastMediaButtonCause, fromButton = true)
        }
    }

    override fun onAudioSessionIdChanged(audioSessionId: Int) {
        equalizerManager.setSessionId(audioSessionId)
    }

    override fun onGetLibraryRoot(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<MediaItem>> {
        val libraryParams =
            LibraryParams
                .Builder()
                .setOffline(true)
                .setRecent(true)
                .setSuggested(false)
                .build()
        val mediaItem =
            when {
                params?.isRecent == true -> {
                    MediaItem
                        .Builder()
                        .setMediaId(MediaIDs.RECENT_SONGS)
                        .setMediaMetadata(
                            MediaMetadata
                                .Builder()
                                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                                .setIsBrowsable(true)
                                .setIsPlayable(false)
                                .build(),
                        ).build()
                }

                else -> {
                    MediaItem
                        .Builder()
                        .setMediaId(MediaIDs.ROOT)
                        .setMediaMetadata(
                            MediaMetadata
                                .Builder()
                                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                                .setIsBrowsable(true)
                                .setIsPlayable(false)
                                .build(),
                        ).build()
                }
            }
        return Futures.immediateFuture(LibraryResult.ofItem(mediaItem, libraryParams))
    }

    override fun onGetChildren(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        parentId: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> {
        val currentQueue =
            if (parentId == MediaIDs.CURRENT_QUEUE) {
                captureCurrentQueue()
            } else {
                emptyList()
            }
        return serviceScope.future(IO) {
            val result =
                runCatching {
                    libraryProvider.getChildren(this@PlaybackService, parentId, currentQueue)
                }
            if (result.isSuccess) {
                LibraryResult.ofItemList(result.getOrThrow(), params)
            } else {
                LibraryResult.ofError(SessionError.ERROR_UNKNOWN)
            }
        }
    }

    override fun onGetItem(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        mediaId: String,
    ): ListenableFuture<LibraryResult<MediaItem>> =
        serviceScope.future(IO) {
            val mediaItem =
                runCatching { libraryProvider.getItem(mediaId) }
                    .getOrDefault(MediaItem.EMPTY)
            if (mediaItem != MediaItem.EMPTY) {
                LibraryResult.ofItem(mediaItem, null)
            } else {
                LibraryResult.ofError(SessionError.ERROR_IO)
            }
        }

    override fun onSearch(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<Void>> =
        serviceScope.future(IO) {
            runCatching { libraryProvider.search(query) }
                .onSuccess { session.notifySearchResultChanged(browser, query, it.size, params) }

            LibraryResult.ofVoid()
        }

    override fun onGetSearchResult(
        session: MediaLibraryService.MediaLibrarySession,
        browser: MediaSession.ControllerInfo,
        query: String,
        page: Int,
        pageSize: Int,
        params: LibraryParams?,
    ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> =
        Futures.immediateFuture(
            LibraryResult.ofItemList(libraryProvider.searchResult, params),
        )

    override fun onAddMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
    ): ListenableFuture<List<MediaItem>> =
        serviceScope.future(IO) {
            runCatching { libraryProvider.getMediaItemsForPlayback(mediaItems) }
                .getOrDefault(emptyList())
                .let { NotificationArtworkPolicy.apply(it) }
        }

    override fun onSetMediaItems(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        mediaItems: List<MediaItem>,
        startIndex: Int,
        startPositionMs: Long,
    ): ListenableFuture<MediaItemsWithStartPosition> {
        player.exoPlayer.let { exoPlayer ->
            if (exoPlayer.shuffleOrder !is ImprovedShuffleOrder &&
                exoPlayer.shuffleOrder !is RandomizeShuffleOrder &&
                !hasSetUnshuffledOrder
            ) {
                exoPlayer.shuffleOrder =
                    buildImprovedShuffleOrder(
                        firstIndex = player.currentMediaItemIndex,
                        length = player.mediaItemCount,
                    )
            }

            (exoPlayer.shuffleOrder as? ImprovedShuffleOrder)
                ?.playerIndex = startIndex

            hasSetUnshuffledOrder = false
        }
        val autoQueue =
            if (mediaItems.any { item -> MediaIDs.splitPath(item.mediaId).firstOrNull() == MediaIDs.CURRENT_QUEUE }) {
                captureCurrentQueue()
            } else {
                emptyList()
            }
        val automotive =
            mediaSession.isAutomotiveController(controller) ||
                mediaSession.isAutoCompanionController(controller)
        return serviceScope
            .future(IO) {
                val resolved =
                    if (automotive) {
                        runCatching { libraryProvider.getMediaItemsForAAOSPlayback(mediaItems, autoQueue) }
                            .getOrNull()
                            .let {
                                MediaItemsWithStartPosition(
                                    it?.first ?: emptyList(),
                                    it?.second ?: C.INDEX_UNSET,
                                    startPositionMs,
                                )
                            }
                    } else {
                        runCatching {
                            libraryProvider.getMediaItemsForPlayback(
                                mediaItems = mediaItems,
                                tryToResolveComplexPaths = true,
                            )
                        }.getOrDefault(emptyList()).let {
                            MediaItemsWithStartPosition(it, startIndex, startPositionMs)
                        }
                    }
                val bound =
                    bindNamedQueueForMediaSet(
                        requestedItems = mediaItems,
                        resolved = resolved,
                        externalController = automotive || controller.uid != Process.myUid(),
                    )
                MediaItemsWithStartPosition(
                    NotificationArtworkPolicy.apply(bound.mediaItems),
                    bound.startIndex,
                    bound.startPositionMs,
                )
            }.also { future ->
                future.addListener({
                    val result = runCatching { future.get() }.getOrNull()
                    if (result != null && result.mediaItems.isNotEmpty()) {
                        this.mediaSession?.broadcastCustomCommand(
                            SessionCommand(Playback.EVENT_PLAYBACK_STARTED, Bundle.EMPTY),
                            Bundle.EMPTY,
                        )
                    }
                }, ContextCompat.getMainExecutor(this))
            }
    }

    /**
     * All MediaSession setMediaItems entry points pass through here. App-UID openQueue calls
     * already bind their named queue before setting concrete song ids, so they are left alone.
     * AAOS/Auto paths, library-root play intents (playMediaId) and external controllers are bound
     * to a source-keyed named queue before their timeline replaces the active one. If the queue
     * cannot be created (20-queue limit with auto-delete off), the call fails and the previous
     * active queue, timeline and playback intent stay untouched.
     */
    private suspend fun bindNamedQueueForMediaSet(
        requestedItems: List<MediaItem>,
        resolved: MediaItemsWithStartPosition,
        externalController: Boolean,
    ): MediaItemsWithStartPosition {
        if (resolved.mediaItems.isEmpty()) return resolved
        val requestedPath = requestedItems.firstOrNull()?.let { MediaIDs.splitPath(it.mediaId) }.orEmpty()
        if (requestedPath.firstOrNull() == MediaIDs.CURRENT_QUEUE) return resolved
        val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
        val source =
            namedQueueSourceForPath(requestedPath)
                ?: run {
                    val resolvedIds = resolved.mediaItems.map { it.mediaId }
                    val activeIds =
                        activeQueueId
                            ?.let { queueId -> namedQueueRepository.queue(queueId) }
                            ?.orderedItems()
                            ?.map { it.mediaId }
                    val alreadyBound = !externalController && activeIds == resolvedIds
                    if (alreadyBound) {
                        null
                    } else {
                        QueueSource.smartList("External", getString(R.string.queue_label))
                    }
                }
                ?: return resolved
        val sourceMediaIds = resolved.mediaItems.map { it.mediaId }
        if (sourceMediaIds.isEmpty()) return resolved
        val existingQueueId = namedQueueIdForSource(source.key, activeQueueId)
        val existingQueue = existingQueueId?.let { queueId -> namedQueueRepository.queue(queueId) }
        val playback =
            withContext(Main) {
                ActivePlaybackSnapshot(
                    mediaIds = player.mediaItems.map { it.mediaId },
                    mediaId = if (player.mediaItemCount > 0) player.currentMediaItem?.mediaId else null,
                    positionMs = if (player.mediaItemCount > 0) player.currentPosition.coerceAtLeast(0L) else 0L,
                    repeatMode = player.repeatMode,
                    shuffleEnabled = player.shuffleModeEnabled,
                )
            }
        val merge = Preferences.queueSameSourceBehavior == QueueSameSourceBehavior.Merge
        val baseMediaIds =
            when {
                !merge -> sourceMediaIds
                existingQueueId == activeQueueId && playback.mediaIds.isNotEmpty() -> playback.mediaIds
                existingQueue != null -> existingQueue.orderedItems().map { it.mediaId }
                else -> emptyList()
            }
        var targetMediaIds =
            if (merge) {
                NamedQueueMaintenancePolicy.mergeMediaIds(
                    targetMediaIds = baseMediaIds,
                    sourceMediaIds = sourceMediaIds,
                    skipDuplicates = true,
                )
            } else {
                baseMediaIds
            }
        if (targetMediaIds.isEmpty()) return resolved
        val targetItems =
            if (targetMediaIds == sourceMediaIds) {
                resolved.mediaItems
            } else {
                resolveNamedQueueItems(targetMediaIds)
            }
        if (targetItems.size != targetMediaIds.size) {
            // A saved Merge queue can reference songs that no longer resolve. Keep the playable
            // order, like the named-queue switch does, instead of failing the whole request.
            targetMediaIds = targetItems.map { it.mediaId }
        }
        check(targetMediaIds.isNotEmpty()) { "Named queue target could not be resolved" }
        val requestedStartMediaId = resolved.mediaItems.getOrNull(resolved.startIndex)?.mediaId
        val currentMediaId = playback.mediaId
        val preserveCurrent =
            existingQueue != null && currentMediaId != null && targetMediaIds.contains(currentMediaId)
        val startIndex =
            if (preserveCurrent) {
                targetMediaIds.indexOf(requireNotNull(currentMediaId))
            } else {
                targetMediaIds
                    .indexOf(requestedStartMediaId)
                    .takeIf { it >= 0 }
                    ?: resolved.startIndex.coerceIn(0, targetMediaIds.lastIndex)
            }
        val startPositionMs = if (preserveCurrent) playback.positionMs else resolved.startPositionMs
        val snapshot =
            NamedQueueSnapshot(
                mediaIds = targetMediaIds,
                resumeIndex = startIndex,
                resumePositionMs = startPositionMs,
                repeatMode = playback.repeatMode,
                shuffleEnabled = playback.shuffleEnabled,
            )
        val queueId =
            if (existingQueue != null) {
                requireNotNull(namedQueueRepository.replace(existingQueue.queue.id, snapshot)).id
            } else {
                val created =
                    try {
                        namedQueueRepository.create(
                            requestedName = source.displayName,
                            snapshot = snapshot,
                            deleteLeastRecentWhenFull = Preferences.autoDeleteOldestNamedQueue,
                            protectedQueueId = activeQueueId,
                        )
                    } catch (limit: NamedQueueLimitException) {
                        withContext(Main) {
                            showToast(getString(R.string.named_queue_limit_reached, limit.limit), Toast.LENGTH_LONG)
                        }
                        throw limit
                    }
                created.evictedQueueId?.let { evictedQueueId ->
                    queueSourceStore.remove(evictedQueueId)
                    playAgainStore.clearQueue(evictedQueueId)
                }
                created.queue.id
            }
        if (existingQueue != null) {
            // Replacing the source content drops counters of rows that no longer exist.
            playAgainStore.retain(queueId, targetMediaIds)
        }
        if (activeQueueId != null && activeQueueId != queueId) {
            val outgoing =
                withContext(Main) {
                    if (::persistentStorage.isInitialized) {
                        persistentStorage.saveNamedQueueState(activeQueueId)
                    } else {
                        null
                    }
                }
            outgoing?.await()
        }
        queueSourceStore.put(queueId, source)
        if (::persistentStorage.isInitialized) {
            persistentStorage.expectNamedQueueSwitch(queueId, targetMediaIds)
        }
        preferences.edit { putString(ACTIVE_NAMED_QUEUE_ID, queueId) }
        return MediaItemsWithStartPosition(targetItems, startIndex, startPositionMs)
    }

    private data class ActivePlaybackSnapshot(
        val mediaIds: List<String>,
        val mediaId: String?,
        val positionMs: Long,
        val repeatMode: Int,
        val shuffleEnabled: Boolean,
    )

    private suspend fun namedQueueSourceForPath(path: List<String>): QueueSource? {
        val root = path.firstOrNull() ?: return null
        val entityId = path.getOrNull(1)?.toLongOrNull()
        return when (root) {
            MediaIDs.SONGS -> {
                QueueSource.allSongs(getString(R.string.queue_source_all_songs))
            }

            MediaIDs.ALBUMS -> {
                entityId?.let { QueueSource.album(it, repository.albumById(it).name) }
            }

            MediaIDs.ARTISTS -> {
                entityId?.let { QueueSource.artist(it, repository.artistById(it).name) }
            }

            MediaIDs.ALBUM_ARTISTS -> {
                path.getOrNull(1)?.let { QueueSource.albumArtist(it, it) }
            }

            MediaIDs.COMPOSERS -> {
                entityId?.let { id ->
                    repository.allComposers().firstOrNull { it.id == id }?.let { composer ->
                        QueueSource.composer(composer.name, composer.name)
                    }
                }
            }

            MediaIDs.GENRES -> {
                entityId?.let { id ->
                    QueueSource(
                        type = QueueSource.Type.Genre,
                        displayName = genreDisplayName(id) ?: getString(R.string.genres_label),
                        entityId = id,
                    )
                }
            }

            MediaIDs.FOLDERS -> {
                path.getOrNull(1)?.let { encoded ->
                    MediaPathCodec.decode(encoded)?.let { decoded ->
                        QueueSource.folder(decoded, File(decoded).name.ifBlank { decoded })
                    }
                }
            }

            MediaIDs.PLAYLISTS -> {
                entityId?.let { id ->
                    QueueSource.playlist(id, repository.playlistWithSongs(id).playlistEntity.playlistName)
                }
            }

            MediaIDs.FAVORITES -> {
                QueueSource.favorites(getString(R.string.favorites_label))
            }

            MediaIDs.TOP_TRACKS -> {
                QueueSource.smartList("TopTracks", getString(R.string.top_tracks_label))
            }

            MediaIDs.LAST_ADDED -> {
                QueueSource.smartList("LastAdded", getString(R.string.last_added_label))
            }

            MediaIDs.RECENT_SONGS -> {
                QueueSource.smartList("History", getString(R.string.history_label))
            }

            "SEARCH" -> {
                QueueSource.search("auto", getString(R.string.search_label))
            }

            else -> {
                null
            }
        }
    }

    private suspend fun genreDisplayName(genreId: Long): String? {
        repository.genreNameById(genreId)?.let { return it }
        val raw = repository.songByGenre(genreId).genreName ?: return null
        val settings = Preferences.tagSplitSettings
        return if (settings.isEnabled(TagSplitField.Genre)) {
            TagSplitPolicy.split(raw, settings).firstOrNull() ?: raw
        } else {
            raw
        }
    }

    private suspend fun namedQueueIdForSource(
        sourceKey: String,
        activeQueueId: String?,
    ): String? {
        val candidateIds = queueSourceStore.queueIdsForSource(sourceKey)
        if (candidateIds.isEmpty()) return null
        val existingIds = candidateIds.filter { namedQueueRepository.queue(it) != null }
        if (existingIds.isEmpty()) return null
        if (activeQueueId != null && activeQueueId in existingIds) return activeQueueId
        val summaries = namedQueueRepository.summaries()
        return existingIds
            .mapNotNull { candidateId -> summaries.firstOrNull { it.id == candidateId } }
            .maxByOrNull { it.updatedAt }
            ?.id
    }

    private suspend fun resolveNamedQueueItems(mediaIds: List<String>): List<MediaItem> {
        val requested =
            mediaIds.map { mediaId ->
                MediaItem.Builder().setMediaId(mediaId).build()
            }
        val (songs, _) = repository.songsByMediaItems(requested)
        return songs.toMediaItems()
    }

    override fun onCustomCommand(
        session: MediaSession,
        controller: MediaSession.ControllerInfo,
        customCommand: SessionCommand,
        args: Bundle,
    ): ListenableFuture<SessionResult> {
        if (customCommand.customAction in APP_INTERNAL_COMMANDS && controller.uid != Process.myUid()) {
            return Futures.immediateFuture(SessionResult(SessionError.ERROR_PERMISSION_DENIED))
        }
        return when (customCommand.customAction) {
            Playback.TOGGLE_SHUFFLE -> {
                toggleShuffle()
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.SET_SHUFFLE_STATE -> {
                val state = ShuffleModeState.fromValue(args.getString(Playback.EXTRA_SHUFFLE_STATE))
                if (state == null) {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_INVALID_STATE))
                } else {
                    setShuffleState(state)
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }

            Playback.SEEK_FORWARD -> {
                if (player.currentMediaItem == null) {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_INVALID_STATE))
                } else {
                    if (isSeekControlsAvailable()) player.seekForward() else player.seekToNext()
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }

            Playback.SEEK_BACK -> {
                if (player.currentMediaItem == null) {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_INVALID_STATE))
                } else {
                    if (isSeekControlsAvailable()) player.seekBack() else player.seekToPrevious()
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }

            Playback.RESHUFFLE_QUEUE -> {
                if (isCasting ||
                    !QueueReshufflePolicy.canReshuffle(
                        shuffleEnabled = player.shuffleModeEnabled,
                        mediaItemCount = player.mediaItemCount,
                        randomize = currentShuffleState() == ShuffleModeState.Randomize,
                    )
                ) {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_INVALID_STATE))
                } else {
                    // Start the new order at the current item so the current media item and
                    // position are retained; only the shuffle order changes.
                    player.exoPlayer.shuffleOrder =
                        buildImprovedShuffleOrder(
                            firstIndex = player.currentMediaItemIndex,
                            length = player.mediaItemCount,
                        )
                    persistentStorage.saveState()
                    Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                }
            }

            Playback.GET_SHUFFLE_STATE -> {
                Futures.immediateFuture(
                    SessionResult(
                        SessionResult.RESULT_SUCCESS,
                        Bundle().apply {
                            putString(Playback.EXTRA_SHUFFLE_STATE, currentShuffleState().value)
                        },
                    ),
                )
            }

            Playback.MOVE_QUEUE_BLOCK -> {
                val fromIndices =
                    customCommand.customExtras.getIntArray(Playback.EXTRA_MOVE_FROM_INDICES)
                val toIndices =
                    customCommand.customExtras.getIntArray(Playback.EXTRA_MOVE_TO_INDICES)
                val requestedShuffleState =
                    customCommand.customExtras
                        .getString(Playback.EXTRA_SHUFFLE_STATE)
                        ?.let(ShuffleModeState::fromValue)
                val target = activePlayer
                val itemCount = target.mediaItemCount
                if (fromIndices == null ||
                    toIndices == null ||
                    (fromIndices.isEmpty() && requestedShuffleState == null) ||
                    fromIndices.size != toIndices.size ||
                    fromIndices.any { it !in 0 until itemCount } ||
                    toIndices.any { it !in 0 until itemCount }
                ) {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_INVALID_STATE))
                } else {
                    if (requestedShuffleState != null) {
                        setShuffleState(requestedShuffleState)
                    }
                    val oldCurrentIndex = target.currentMediaItemIndex
                    val oldPosition = target.currentPosition
                    val oldStopIndex = stopIndex
                    val oldOrder = MutableList(itemCount) { it }
                    for (index in fromIndices.indices) {
                        val from = fromIndices[index]
                        val to = toIndices[index]
                        oldOrder.add(to, oldOrder.removeAt(from))
                        target.moveMediaItem(from, to)
                    }
                    // The move command may also clear shuffle first; both mutations share one
                    // service command and one queue emission.
                    val newIndexByOld = IntArray(itemCount)
                    oldOrder.forEachIndexed { newIndex, oldIndex ->
                        newIndexByOld[oldIndex] = newIndex
                    }
                    val expectedCurrentIndex =
                        newIndexByOld.getOrElse(oldCurrentIndex) { target.currentMediaItemIndex }
                    if (target.currentMediaItemIndex != expectedCurrentIndex) {
                        target.seekTo(expectedCurrentIndex, oldPosition)
                    }
                    QueueBatchMovePolicy
                        .remapStopAfter(
                            oldStopIndex = oldStopIndex,
                            oldToNewIndex = newIndexByOld,
                            currentMediaItemIndex = target.currentMediaItemIndex,
                        )?.let { remap ->
                            stopIndex = remap.stopIndex
                            queueStopsAtEndOfCurrentItem = remap.pauseAtEndOfMediaItems
                            updatePauseAtEndOfMediaItems()
                        }
                    if (isCasting) {
                        Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    } else {
                        // Report success only after the committed order is durable on disk.
                        persistQueueStateCommand()
                    }
                }
            }

            Playback.SELECT_QUEUE_ITEM -> {
                val requestedIndex = customCommand.customExtras.getInt(Playback.EXTRA_QUEUE_INDEX, -1)
                val requestedMediaId = customCommand.customExtras.getString(Playback.EXTRA_QUEUE_MEDIA_ID)
                val target = activePlayer
                val itemCount = target.mediaItemCount
                if (requestedIndex !in 0 until itemCount) {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_BAD_VALUE))
                } else {
                    // A notification snapshot may outlive a queue edit; resolve by media id so a
                    // stale row never jumps to whichever song now occupies that position.
                    val resolvedIndex =
                        if (requestedMediaId.isNullOrEmpty() ||
                            target.getMediaItemAt(requestedIndex).mediaId == requestedMediaId
                        ) {
                            requestedIndex
                        } else {
                            (0 until itemCount).firstOrNull { index ->
                                target.getMediaItemAt(index).mediaId == requestedMediaId
                            } ?: -1
                        }
                    if (resolvedIndex < 0) {
                        Futures.immediateFuture(SessionResult(SessionError.ERROR_BAD_VALUE))
                    } else {
                        target.seekTo(resolvedIndex, 0L)
                        target.play()
                        Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
                    }
                }
            }

            Playback.CYCLE_REPEAT -> {
                cycleRepeat()
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.TOGGLE_FAVORITE -> {
                toggleFavorite()
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.ADD_TO_PLAYLIST -> {
                openAddToPlaylist()
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.OPEN_GHOST_SEARCH -> {
                openGhostSearch()
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.CLOSE_NOTIFICATION -> {
                closePlaybackFromNotification()
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.RESTORE_PLAYBACK -> {
                val playOnStartupMode = preferences.requireString(PLAY_ON_STARTUP_MODE, PlayOnStartupMode.NEVER)
                if (playOnStartupMode != PlayOnStartupMode.NEVER) {
                    CallbackToFutureAdapter.getFuture { completer ->
                        persistentStorage.waitForRestoration {
                            if (!player.currentTimeline.isEmpty) {
                                mediaSession?.broadcastCustomCommand(
                                    SessionCommand(
                                        Playback.EVENT_PLAYBACK_RESTORED,
                                        Bundle.EMPTY,
                                    ),
                                    Bundle.EMPTY,
                                )
                                completer.set(SessionResult(SessionResult.RESULT_SUCCESS))
                            } else {
                                completer.setException(IllegalStateException("Timeline is empty"))
                            }
                        }
                    }
                } else {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_INVALID_STATE))
                }
            }

            Playback.SET_UNSHUFFLED_ORDER -> {
                hasSetUnshuffledOrder = true
                player.exoPlayer.shuffleOrder = UnshuffledShuffleOrder(player.mediaItemCount)
                syncShuffleState()
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.SET_STOP_POSITION -> {
                if (isCasting) {
                    return Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
                }
                val newStopIndex = customCommand.customExtras.getInt("index", -1)
                val canceled = newStopIndex > -1 && newStopIndex == stopIndex
                if (canceled) {
                    queueStopsAtEndOfCurrentItem = false
                    stopIndex = -1
                } else if (newStopIndex == player.currentMediaItemIndex) {
                    queueStopsAtEndOfCurrentItem = true
                    stopIndex = -1
                } else {
                    queueStopsAtEndOfCurrentItem = false
                    stopIndex = newStopIndex
                }
                updatePauseAtEndOfMediaItems()
                Futures.immediateFuture(
                    SessionResult(
                        SessionResult.RESULT_SUCCESS,
                        Bundle().apply {
                            putBoolean("canceled", canceled)
                        },
                    ),
                )
            }

            Playback.SET_AB_REPEAT -> {
                val endMs = customCommand.customExtras.getLong(Playback.EXTRA_AB_END_MS, -1L)
                val startMs = customCommand.customExtras.getLong(Playback.EXTRA_AB_START_MS, 0L)
                setAbRepeat(startMs, endMs.takeIf { it > startMs })
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.GET_AB_REPEAT -> {
                val range = abRepeat
                Futures.immediateFuture(
                    SessionResult(
                        SessionResult.RESULT_SUCCESS,
                        Bundle().apply {
                            putBoolean(Playback.EXTRA_AB_ACTIVE, range != null)
                            putLong(Playback.EXTRA_AB_START_MS, range?.startMs ?: -1L)
                            putLong(Playback.EXTRA_AB_END_MS, range?.endMs ?: -1L)
                        },
                    ),
                )
            }

            Playback.SET_SONG_PLAYBACK_PARAMS -> {
                val songId = customCommand.customExtras.getLong(Playback.EXTRA_SONG_ID, -1L)
                val speed = customCommand.customExtras.getFloat(Playback.EXTRA_SONG_SPEED, 1f)
                val pitch = customCommand.customExtras.getFloat(Playback.EXTRA_SONG_PITCH, 1f)
                if (songId <= 0L ||
                    !speed.isFinite() ||
                    speed <= 0f ||
                    !pitch.isFinite() ||
                    pitch <= 0f
                ) {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_BAD_VALUE))
                } else {
                    serviceScope.future(IO) {
                        val params = SongPlaybackParamEntity(songId, speed, pitch)
                        songPlaybackParamDao.upsert(params)
                        withContext(Main) {
                            if (player.currentMediaItem?.mediaId?.toLongOrNull() == songId) {
                                songPlaybackParams = params
                                applyPlaybackTempo(speed, pitch)
                            }
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }
                }
            }

            Playback.RESET_SONG_PLAYBACK_PARAMS -> {
                val songId = customCommand.customExtras.getLong(Playback.EXTRA_SONG_ID, -1L)
                if (songId <= 0L) {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_BAD_VALUE))
                } else {
                    serviceScope.future(IO) {
                        songPlaybackParamDao.delete(songId)
                        withContext(Main) {
                            if (player.currentMediaItem?.mediaId?.toLongOrNull() == songId) {
                                songPlaybackParams = null
                                applyCurrentTempo()
                            }
                        }
                        SessionResult(SessionResult.RESULT_SUCCESS)
                    }
                }
            }

            Playback.REFRESH_NOTIFICATION -> {
                refreshNotificationActions()
                Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            Playback.CONFIRM_AUDIO_FOCUS -> {
                val requestId = args.getString(Playback.EXTRA_AUDIO_FOCUS_REQUEST_ID)
                val confirmed = requestId != null && audioFocusController.confirmPendingAsk(requestId)
                Futures.immediateFuture(
                    SessionResult(if (confirmed) SessionResult.RESULT_SUCCESS else SessionError.ERROR_INVALID_STATE),
                )
            }

            Playback.CANCEL_AUDIO_FOCUS -> {
                val requestId = args.getString(Playback.EXTRA_AUDIO_FOCUS_REQUEST_ID)
                val cancelled = requestId != null && audioFocusController.cancelPendingAsk(requestId)
                Futures.immediateFuture(
                    SessionResult(if (cancelled) SessionResult.RESULT_SUCCESS else SessionError.ERROR_INVALID_STATE),
                )
            }

            Playback.GET_AUDIO_FOCUS_STATE -> {
                Futures.immediateFuture(
                    SessionResult(
                        SessionResult.RESULT_SUCCESS,
                        Bundle().apply {
                            putString(Playback.EXTRA_AUDIO_FOCUS_REQUEST_ID, audioFocusController.pendingAskId)
                        },
                    ),
                )
            }

            Playback.SWITCH_NAMED_QUEUE -> {
                if (isCasting) {
                    Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
                } else {
                    switchNamedQueue(customCommand.customExtras)
                }
            }

            else -> {
                Futures.immediateFuture(SessionResult(SessionError.ERROR_NOT_SUPPORTED))
            }
        }
    }

    override fun onPlaybackResumption(
        mediaSession: MediaSession,
        controller: MediaSession.ControllerInfo,
        isForPlayback: Boolean,
    ): ListenableFuture<MediaItemsWithStartPosition> {
        if (persistentStorage.restorationState.isRestored) {
            return Futures.immediateFailedFuture(IllegalStateException("No MediaItems saved"))
        } else {
            val settableFuture = SettableFuture.create<MediaItemsWithStartPosition>()
            persistentStorage.waitForMediaItems { items, shuffleOrder ->
                if (items.mediaItems.isNotEmpty()) {
                    if (player.shuffleModeEnabled && shuffleOrder != null) {
                        player.exoPlayer.shuffleOrder = shuffleOrder
                    }
                    syncShuffleState()
                    settableFuture.set(items)
                } else {
                    settableFuture.setException(IllegalStateException("No MediaItems saved"))
                }
            }
            return settableFuture
        }
    }

    override fun onPlaybackStateChanged(playbackState: Int) {
        val previousState = lastObservedPlaybackState
        lastObservedPlaybackState = playbackState
        if (playbackState == Player.STATE_READY ||
            playbackState == Player.STATE_IDLE ||
            playbackState == Player.STATE_ENDED
        ) {
            endTimelineSwitchForegroundHold()
        }
        if (playbackState == Player.STATE_IDLE && previousState != Player.STATE_IDLE) {
            val cause = lastErrorCause ?: peekPendingPauseCause() ?: lastPauseCause ?: "player_idle"
            PlaybackDiagnostics.record("STOPPED_IDLE", cause = cause)
            if (!isCasting) {
                playbackIntentActive = false
                PlaybackDiagnostics.setSessionActive(false)
                if (::persistentStorage.isInitialized) {
                    persistentStorage.markNotPlaying()
                }
            }
        }
        if (playbackState == Player.STATE_ENDED && previousState != Player.STATE_ENDED) {
            val endCause =
                peekPendingPauseCause()
                    ?: when {
                        sleepTimerStopsAtEndOfCurrentItem -> "sleep_timer"
                        queueStopsAtEndOfCurrentItem -> "stop_position"
                        RepeatPolicy.pausesAtEndOfSong(repeatPolicyState) -> "stop_after_song"
                        else -> "queue_end"
                    }
            PlaybackDiagnostics.record(
                event = "QUEUE_ENDED",
                cause = endCause,
                detail = "song_end=${repeatPolicyState.songEnd} queue_end=${repeatPolicyState.queueEnd}",
            )
        }
        if (playbackState != Player.STATE_ENDED) {
            scheduledRepeatRestartPending = false
        }
        // A pending "Play again" of the last row restarts it instead of ending the queue, so the
        // queue-ended bookkeeping below (sleep-timer reset, end position, next queue) must not run.
        if (!isCasting && player.playbackState == Player.STATE_ENDED && maybeReplayScheduledRepeatAtQueueEnd()) {
            refreshMediaButtonCustomLayout()
            return
        }
        if (activePlayer.playbackState == Player.STATE_ENDED) {
            sleepTimer.onQueueEnded()
            if (!isCasting) {
                forgetCurrentTrackPosition()
            }
        }
        if (!isCasting && player.playbackState == Player.STATE_ENDED) {
            if (preferences.getBoolean(CLEAR_QUEUE_ON_COMPLETION, false)) {
                preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)?.let(playAgainStore::clearQueue)
                player.exoPlayer.clearMediaItems()
                endTimelineSwitchForegroundHold()
            } else {
                maybeJumpToNextNamedQueue()
            }
            if (::persistentStorage.isInitialized) {
                playbackIntentActive = false
                PlaybackDiagnostics.setSessionActive(false)
                persistentStorage.markNotPlaying()
                persistentStorage.saveState()
            }
        }
        refreshMediaButtonCustomLayout()
    }

    override fun onTimelineChanged(
        timeline: Timeline,
        reason: Int,
    ) {
        if (timeline.isEmpty) {
            // Clearing the last media item on an already ENDED player emits no playback-state
            // change; a terminal empty timeline must not keep a timeline-switch hold alive.
            endTimelineSwitchForegroundHold()
        }
        if (!isCasting) {
            updateWakeMode(player.currentMediaItem)
            persistentStorage.saveState(true)
        }
    }

    override fun onPlayWhenReadyChanged(
        playWhenReady: Boolean,
        reason: Int,
    ) {
        if (playWhenReady && notificationClosed) {
            resumeNotificationAfterClose()
        }
        if (playWhenReady) {
            playbackIntentActive = true
            lastErrorCause = null
            lastTeardownCause = null
            setPendingPauseCause(null)
            pausedNotificationSuppressed = false
            if (!isAppContentVisibleForNotification() && !notificationClosed) {
                if (::classicNotificationProvider.isInitialized) {
                    classicNotificationProvider.resumeRebuilds()
                }
                if (::customNotificationProvider.isInitialized) {
                    customNotificationProvider.resumeRebuilds()
                }
            }
            resumeAutoplayPolicy.onPlaybackStarted()
            PlaybackDiagnostics.record(
                event = "PLAY",
                cause = "play_when_ready",
                detail = "reason=${playWhenReadyReasonName(reason)}",
            )
            PlaybackDiagnostics.setSessionActive(true)
            if (!isCasting && ::persistentStorage.isInitialized) {
                persistentStorage.saveState()
            }
        } else {
            endTimelineSwitchForegroundHold()
            val wasActive = playbackIntentActive
            val cause = resolvePauseCause(reason)
            lastPauseCause = cause
            val transientFocus =
                !isCasting &&
                    ::audioFocusController.isInitialized &&
                    audioFocusController.isInTransientLoss
            playbackIntentActive = transientFocus && wasActive
            PlaybackDiagnostics.record(
                event = "PAUSE",
                cause = cause,
                detail = "reason=${playWhenReadyReasonName(reason)} transient_focus=$transientFocus",
            )
            PlaybackDiagnostics.setSessionActive(playbackIntentActive)
            if (!isCasting && ::persistentStorage.isInitialized) {
                if (!playbackIntentActive) {
                    persistentStorage.markNotPlaying()
                }
                persistentStorage.saveState()
            }
        }
        if (!isCasting && ::audioFocusController.isInitialized) {
            audioFocusController.onPlayWhenReadyChanged(playWhenReady, reason)
        }
        LockScreenPlaybackClock.onPlaybackIntentChanged(playWhenReady)
        updateLockScreenReceiver()
        if (!isCasting && reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM) {
            queueStopsAtEndOfCurrentItem = false
            sleepTimerStopsAtEndOfCurrentItem = false
            if (RepeatPolicy.pausesAtEndOfSong(repeatPolicyState)) {
                // "Stop after this song" is a one-shot: the next song plays normally.
                Preferences.repeatSongEnd = RepeatPolicy.SongEnd.PlayNext
            }
            updatePauseAtEndOfMediaItems()
            val consumedPendingQuit = sleepTimer.consumePendingQuit()
            if (stopIndex == player.currentMediaItemIndex) {
                stopIndex = -1
            }
            if (consumedPendingQuit) {
                quitPlaybackServiceIfSleepTimerRequested()
            }
        }
        updateNotificationProgressUpdates()
    }

    private fun resolvePauseCause(reason: Int): String {
        takePendingPauseCause()?.let { return it }
        return when (reason) {
            Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST -> {
                "user_request"
            }

            Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> {
                "audio_focus_loss"
            }

            Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> {
                "becoming_noisy"
            }

            Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM -> {
                when {
                    sleepTimerStopsAtEndOfCurrentItem -> "queue_end_sleep_timer"
                    queueStopsAtEndOfCurrentItem -> "queue_end_stop_position"
                    RepeatPolicy.pausesAtEndOfSong(repeatPolicyState) -> "queue_end_stop_after_song"
                    else -> "queue_end"
                }
            }

            Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE -> {
                "remote"
            }

            else -> {
                "reason_$reason"
            }
        }
    }

    private fun playWhenReadyReasonName(reason: Int): String =
        when (reason) {
            Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST -> "user_request"
            Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_FOCUS_LOSS -> "audio_focus_loss"
            Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY -> "becoming_noisy"
            Player.PLAY_WHEN_READY_CHANGE_REASON_REMOTE -> "remote"
            Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM -> "end_of_media_item"
            Player.PLAY_WHEN_READY_CHANGE_REASON_SUPPRESSED_TOO_LONG -> "suppressed_too_long"
            else -> "reason_$reason"
        }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        updateLockScreenReceiver()
        if (isPlaying) {
            endTimelineSwitchForegroundHold()
        }
        if (!isCasting &&
            isPlaying &&
            pauseOnZeroVolume &&
            audioOutputObserver.isMutedNow()
        ) {
            // Starting while muted must not leave an inaudible player running until the next
            // volume broadcast; verify after the player settles to ignore transient route events.
            scheduleMutePolicyCheck()
        }
        if (isCasting) {
            // The receiver owns playback; a local crossfade would fight the CastPlayer handoff.
            if (::crossfadeController.isInitialized) {
                crossfadeController.cancel()
            }
        } else {
            if (!isPlaying) {
                rememberCurrentTrackPosition()
                // Persist the inactive state immediately and again through the normal debounced path.
                // If the service is destroyed before the debounce fires, recovery must not resume a
                // queue that the user paused. Buffering/transient-focus gaps keep playback intent.
                if (!playbackIntentActive) {
                    persistentStorage.markNotPlaying()
                    if (!player.currentTimeline.isEmpty) {
                        persistentStorage.saveState()
                    }
                }
            } else {
                if (!playbackIntentActive) {
                    playbackIntentActive = true
                    PlaybackDiagnostics.setSessionActive(true)
                } else {
                    PlaybackDiagnostics.refreshSessionSnapshot()
                }
                pausedByMute = false
                fadeController.onPlaybackStarted()
                persistentStorage.saveState()
            }
            scheduleAbRepeat()
        }
        songPlayCountHelper.notifyPlayStateChanged(isPlaying)
        updateWidgets()
        updateNotificationProgressUpdates()
    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        syncShuffleState()
        updateWidgets()
        refreshMediaButtonCustomLayout()
        if (!isCasting) {
            persistentStorage.saveState()
        }
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        if (!isCasting) {
            val state = repeatPolicyState
            if (repeatMode != RepeatPolicy.media3RepeatMode(state)) {
                // The notification, Android Auto or a Cast sender can still request one of the
                // three Media3 modes; fold it back into the two-axis settings.
                val mapped = RepeatPolicy.fromExternalMedia3Mode(state, repeatMode)
                Preferences.setRepeatEnds(mapped.songEnd, mapped.queueEnd)
                updatePauseAtEndOfMediaItems()
            }
        }
        updateWidgets()
        refreshMediaButtonCustomLayout()
        // The initial settings application runs before the persistence layer exists.
        if (!isCasting && ::persistentStorage.isInitialized) {
            persistentStorage.saveState()
        }
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        if (!isCasting && reason == Player.DISCONTINUITY_REASON_SEEK) {
            // Any seek invalidates a bookmark lookup that was started for this item.
            positionSeekGeneration++
            // A same-item seek is not followed by onMediaItemTransition, so refresh the sample
            // used when the user immediately skips to another track.
            if (oldPosition.mediaItem?.mediaId == newPosition.mediaItem?.mediaId) {
                lastKnownPositionMs = newPosition.positionMs.coerceAtLeast(0L)
                val duration = player.duration
                if (duration > 0) {
                    lastKnownDurationMs = duration
                }
            }
            if (Preferences.notificationStyle.showsSeekBar) {
                refreshNotificationActions()
            }
        }
        if (!isCasting) {
            scheduleAbRepeat()
        }
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        if (!isCasting) {
            scheduleAbRepeat()
        }
    }

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        // A crossfade commit reaches the player as a seek; present it to the rest of the
        // service as a normal automatic transition so play counts, scrobbles and sleep-timer
        // song accounting behave exactly like queue advancement.
        val isCrossfadeCommit = crossfadeCommitMediaId != null && mediaItem?.mediaId == crossfadeCommitMediaId
        crossfadeCommitMediaId = null
        val transitionReason =
            if (isCrossfadeCommit && reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
                Player.MEDIA_ITEM_TRANSITION_REASON_AUTO
            } else {
                reason
            }
        if (!isCasting) {
            updateWakeMode(mediaItem)
        }
        val endedMediaId = lastKnownMediaId
        val endedPositionMs = lastKnownPositionMs
        val endedDurationMs = lastKnownDurationMs
        if (!isCasting) {
            fadeController.commitPendingPause()
            handleTrackPositionTransition(mediaItem, transitionReason)
            // An A-B loop is scoped to a single track and must not leak into the next one.
            abRepeat = null
            lastAbRepeatSeekAt = 0L
            uiHandler.removeCallbacks(abRepeatRunnable)
            applySongPlaybackParams(mediaItem)
            applyNotificationArtworkPolicy(player.currentMediaItemIndex)
            // A crossfade commit is reported as an automatic transition. Manual skips can end in
            // one too (crossfade manual skip), so a commit owned by an explicit Next never counts
            // as a natural end; otherwise require the item to have actually reached its end.
            val manualCrossfadeSkip =
                isCrossfadeCommit &&
                    ::crossfadeController.isInitialized &&
                    crossfadeController.isManualSkip
            val endedNaturally =
                !manualCrossfadeSkip &&
                    (
                        !isCrossfadeCommit ||
                            endedDurationMs <= 0L ||
                            endedPositionMs >= endedDurationMs - TRACK_END_TOLERANCE_MS
                    )
            maybeReplayScheduledRepeatOnTransition(endedMediaId, transitionReason, endedNaturally)
        }
        val isPlaying = activePlayer.isPlaying

        serviceScope.launch(IO) {
            val newSong = repository.songByMediaItem(mediaItem)

            val previousSong = songPlayCountHelper.song
            val shouldBumpPlayCount = songPlayCountHelper.shouldBumpPlayCount()
            songPlayCountHelper.notifySongChanged(newSong, isPlaying)

            if (newSong != Song.emptySong) {
                if (replayGainProcessor.useEmbeddedTags) {
                    replayGainProcessor.currentGain = ReplayGainTagExtractor.getReplayGain(newSong)
                } else {
                    replayGainProcessor.currentGain = null
                }
                if (preferences.getBoolean(ENABLE_HISTORY, true)) {
                    repository.upsertSongInHistory(newSong)
                }
                if (NetworkFeature.Lastfm.NowPlaying.isAvailable) {
                    launch { repository.updateNowPlaying(ScrobblingService.Lastfm, newSong) }
                }
                if (NetworkFeature.ListenBrainz.NowPlaying.isAvailable) {
                    launch { repository.updateNowPlaying(ScrobblingService.ListenBrainz, newSong) }
                }
            }
            if (previousSong != Song.emptySong) {
                val timestampMillis = System.currentTimeMillis()
                val timestampSeconds = (timestampMillis / 1000)
                if (shouldBumpPlayCount) {
                    repository.insertOrIncrementPlayCount(
                        song = previousSong,
                        timePlayed = timestampMillis,
                    )
                    if (NetworkFeature.Lastfm.Scrobbling.isAvailable) {
                        launch { repository.scrobble(ScrobblingService.Lastfm, previousSong, timestampSeconds) }
                    }
                    if (NetworkFeature.ListenBrainz.Scrobbling.isAvailable) {
                        launch { repository.scrobble(ScrobblingService.ListenBrainz, previousSong, timestampSeconds) }
                    }
                } else if (transitionReason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK) {
                    if (!consumeSuppressedSkipCount(previousSong.id.toString())) {
                        repository.insertOrIncrementSkipCount(previousSong)
                    }
                }
            }
        }

        if (!isCasting && player.currentMediaItemIndex == stopIndex) {
            queueStopsAtEndOfCurrentItem = true
            updatePauseAtEndOfMediaItems()
        }

        if (transitionReason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
            sleepTimer.onSongCompleted()
        }

        if (!isCasting && RepeatPolicy.shouldPauseLoadedItem(repeatPolicyState, transitionReason)) {
            // Load the item at its start and leave it paused; a user seek must keep playing.
            setPendingPauseCause("load_next_and_pause")
            player.exoPlayer.pause()
            player.seekToDefaultPosition()
        }
        if (!isCasting) {
            maybeReshuffleQueueOnRepeat(transitionReason)
        }

        if (!isCasting) {
            persistentStorage.saveState()
            applyRememberedTrackPosition(mediaItem, transitionReason)
        }
        updateWidgets(force = true)
        refreshMediaButtonCustomLayout()
    }

    private fun persistTrackPositionOnDestroy() {
        if (isCasting || !rememberTrackPosition || !player.isPlaying) return
        val mediaId = lastKnownMediaId ?: player.currentMediaItem?.mediaId ?: return
        val duration = if (lastKnownDurationMs > 0) lastKnownDurationMs else player.duration
        val position = player.currentPosition.coerceAtLeast(0L)
        if (duration < LONG_TRACK_THRESHOLD_MS || position < TRACK_START_TOLERANCE_MS) return
        TrackPositionWriter.persistFinalSnapshot(
            dao = trackPositionDao,
            snapshot = TrackPositionSnapshot(mediaId, position, duration),
        )
    }

    private fun startTrackPositionObserver() =
        serviceScope.launch {
            while (true) {
                delay(TRACK_POSITION_TICK_MS)
                if (isCasting || !player.isPlaying) continue
                val mediaId = player.currentMediaItem?.mediaId ?: continue
                val duration = player.duration
                lastKnownMediaId = mediaId
                lastKnownPositionMs = player.currentPosition
                lastKnownDurationMs = duration
                val now = System.currentTimeMillis()
                if (rememberTrackPosition &&
                    duration >= LONG_TRACK_THRESHOLD_MS &&
                    now - lastPositionPersistedAt >= TRACK_POSITION_PERSIST_INTERVAL_MS
                ) {
                    persistTrackPosition(mediaId, lastKnownPositionMs)
                    lastPositionPersistedAt = now
                }
            }
        }

    private fun handleTrackPositionTransition(
        nextMediaItem: MediaItem?,
        reason: Int,
    ) {
        val previousMediaId = lastKnownMediaId
        // At onMediaItemTransition the player already points at the next item, so currentPosition
        // is not the previous track's position. lastKnown* is the last sample of the old track.
        val previousPosition = lastKnownPositionMs.coerceAtLeast(0L)
        val previousDuration = lastKnownDurationMs
        if (previousMediaId != null && rememberTrackPosition) {
            val completed =
                reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO ||
                    reason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT ||
                    (
                        previousDuration > 0 &&
                            previousPosition >= previousDuration - TRACK_END_TOLERANCE_MS
                    )
            if (completed) {
                TrackPositionWriter.delete(trackPositionDao, previousMediaId)
            } else if (previousDuration >= LONG_TRACK_THRESHOLD_MS &&
                previousPosition >= TRACK_START_TOLERANCE_MS
            ) {
                TrackPositionWriter.persist(trackPositionDao, previousMediaId, previousPosition)
                TrackPositionWriter.prune(trackPositionDao, MAX_REMEMBERED_TRACKS)
            }
        }
        lastKnownMediaId = nextMediaItem?.mediaId
        lastKnownPositionMs = 0L
        lastKnownDurationMs = 0L
        lastPositionPersistedAt = 0L
    }

    private fun applyRememberedTrackPosition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        // The first transition during a full-session restore must keep the queue-level
        // position instead of applying a per-track position from another session. Consume the
        // marker even when the feature is off or the item is null so it cannot suppress a later
        // user transition.
        if (suppressNextPerTrackRestore) {
            suppressNextPerTrackRestore = false
            return
        }
        if (mediaItem == null) return
        if (!rememberTrackPosition) return
        if (persistentStorage.restorationState != PersistentStorage.RestorationState.Restored) {
            return
        }
        // The queue-level restore already seeks to the saved session position.
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED &&
            player.currentPosition >= TRACK_START_TOLERANCE_MS
        ) {
            return
        }
        val mediaId = mediaItem.mediaId
        val generation = positionSeekGeneration
        serviceScope.launch(IO) {
            val saved = trackPositionDao.position(mediaId) ?: return@launch
            val duration = withContext(Main) { player.duration }
            val position = saved.positionMs
            if (position < TRACK_START_TOLERANCE_MS) return@launch
            if (duration > 0 && duration - position < TRACK_END_TOLERANCE_MS) return@launch
            if (duration in 1 until LONG_TRACK_THRESHOLD_MS) return@launch
            withContext(Main) {
                if (generation == positionSeekGeneration &&
                    player.currentMediaItem?.mediaId == mediaId
                ) {
                    player.seekTo(position)
                }
            }
        }
    }

    private fun rememberCurrentTrackPosition() {
        if (!rememberTrackPosition) return
        val mediaId = player.currentMediaItem?.mediaId ?: lastKnownMediaId ?: return
        val duration = if (lastKnownDurationMs > 0) lastKnownDurationMs else player.duration
        // Pause must use the live player position and refresh the transition sample; otherwise
        // a subsequent skip can persist an older observer sample over this accurate pause.
        val position = player.currentPosition.coerceAtLeast(0L)
        lastKnownMediaId = mediaId
        lastKnownPositionMs = position
        lastKnownDurationMs = duration
        if (duration < LONG_TRACK_THRESHOLD_MS) return
        if (position < TRACK_START_TOLERANCE_MS) {
            TrackPositionWriter.delete(trackPositionDao, mediaId)
            return
        }
        if (position >= duration - TRACK_END_TOLERANCE_MS) {
            TrackPositionWriter.delete(trackPositionDao, mediaId)
        } else {
            persistTrackPosition(mediaId, position)
        }
    }

    private fun persistTrackPosition(
        mediaId: String,
        positionMs: Long,
    ) {
        TrackPositionWriter.persist(trackPositionDao, mediaId, positionMs)
        TrackPositionWriter.prune(trackPositionDao, MAX_REMEMBERED_TRACKS)
    }

    private fun forgetCurrentTrackPosition() {
        val mediaId = player.currentMediaItem?.mediaId ?: lastKnownMediaId ?: return
        lastKnownPositionMs = 0L
        TrackPositionWriter.delete(trackPositionDao, mediaId)
    }

    private fun applySongPlaybackParams(mediaItem: MediaItem?) {
        // Reset to the global tempo immediately so the previous song's override cannot bleed
        // into the new one while its row is being read.
        songPlaybackParams = null
        applyCurrentTempo()
        val mediaId = mediaItem?.mediaId ?: return
        val songId = mediaId.toLongOrNull() ?: return
        serviceScope.launch(IO) {
            val params = songPlaybackParamDao.params(songId) ?: return@launch
            withContext(Main) {
                if (player.currentMediaItem?.mediaId == mediaId) {
                    songPlaybackParams = params
                    applyPlaybackTempo(params.speed, params.pitch)
                }
            }
        }
    }

    private fun applyCurrentTempo() {
        val params = songPlaybackParams
        applyPlaybackTempo(
            params?.speed ?: globalTempo.speed,
            params?.pitch ?: globalTempo.actualPitch,
        )
    }

    private fun applyPlaybackTempo(
        speed: Float,
        pitch: Float,
    ) {
        val current = player.playbackParameters
        if (current.speed != speed || current.pitch != pitch) {
            player.playbackParameters = PlaybackParameters(speed, pitch)
        }
        // The decode-on-device Cast stream is captured before Media3's Sonic processor, so the
        // receiver-side stage needs the same tempo to hear the same playback speed and pitch.
        if (hasCastPlayback) {
            CastStreamAudioEffectsState.updateTempo(speed, pitch)
        }
    }

    private fun setAbRepeat(
        startMs: Long,
        endMs: Long?,
    ) {
        uiHandler.removeCallbacks(abRepeatRunnable)
        lastAbRepeatSeekAt = 0L
        if (endMs == null) {
            abRepeat = null
            if (::crossfadeController.isInitialized) {
                crossfadeController.refresh()
            }
            return
        }
        val safeStart = startMs.coerceAtLeast(0L)
        val duration = player.duration
        val safeEnd = if (duration > 0) endMs.coerceAtMost(duration) else endMs
        if (safeEnd - safeStart < MIN_AB_REPEAT_RANGE_MS) {
            abRepeat = null
            if (::crossfadeController.isInitialized) {
                crossfadeController.refresh()
            }
            return
        }
        abRepeat = AbRepeatRange(safeStart, safeEnd)
        if (::crossfadeController.isInitialized) {
            crossfadeController.cancel()
        }
        val position = player.currentPosition
        if (position < safeStart || position >= safeEnd) {
            lastAbRepeatSeekAt = SystemClock.elapsedRealtime()
            player.seekTo(safeStart)
        }
        scheduleAbRepeat()
    }

    /**
     * Schedules a single wake-up at B instead of polling the player. The player position is only
     * read when the scheduled message fires or a seek/play-state change invalidates the schedule.
     */
    private fun scheduleAbRepeat() {
        uiHandler.removeCallbacks(abRepeatRunnable)
        val range = abRepeat ?: return
        if (!player.isPlaying) return
        val position = player.currentPosition
        if (position >= range.endMs - AB_REPEAT_END_TOLERANCE_MS) {
            uiHandler.post(abRepeatRunnable)
            return
        }
        val speed = player.playbackParameters.speed.takeIf { it > 0f } ?: 1f
        val delayMs = ((range.endMs - position) / speed).toLong().coerceAtLeast(0L)
        uiHandler.postDelayed(abRepeatRunnable, delayMs)
    }

    private fun checkAbRepeat() {
        val range = abRepeat ?: return
        if (!player.isPlaying) return
        if (player.currentPosition >= range.endMs - AB_REPEAT_END_TOLERANCE_MS) {
            // A pending seek can temporarily leave currentPosition on the old side of B; avoid
            // issuing another immediate seek until the previous one had time to be processed.
            val now = SystemClock.elapsedRealtime()
            if (now - lastAbRepeatSeekAt >= MIN_AB_REPEAT_SEEK_INTERVAL_MS) {
                lastAbRepeatSeekAt = now
                player.seekTo(range.startMs)
            }
            uiHandler.postDelayed({ scheduleAbRepeat() }, AB_REPEAT_RESCHEDULE_DELAY_MS)
        } else {
            scheduleAbRepeat()
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        endTimelineSwitchForegroundHold()
        lastErrorCause = "error(${error.errorCodeName})"
        PlaybackDiagnostics.record(
            event = "PLAYER_ERROR",
            cause = "playback_exception",
            detail = "code=${error.errorCodeName} raw=${error.errorCode}",
        )
        val target = activePlayer
        val nextMediaIndex = target.nextMediaItemIndex
        if (nextMediaIndex != C.INDEX_UNSET &&
            errorRecoveryRetryCount < MAX_RETRY_COUNT_AFTER_ERROR
        ) {
            errorRecoveryRetryCount++
            target.seekToNextMediaItem()
            target.prepare()
        }
        showToast(getString(R.string.playback_error_code, error.errorCodeName))
    }

    override fun onEvents(
        player: Player,
        events: Player.Events,
    ) {
        if (player.mediaItemCount == 0) {
            endTimelineSwitchForegroundHold()
        }
        val castingNow = isCasting
        if (castingNow != lastObservedCasting) {
            if (!castingNow && (activePlayer.playWhenReady || playbackIntentActive)) {
                // Cast handback swaps the session player from the remote receiver to the local
                // player; keep the foreground notification across that timeline replacement.
                beginTimelineSwitchForegroundHold()
            } else {
                // Leaving local playback for Cast must not keep a local timeline-switch hold.
                endTimelineSwitchForegroundHold()
            }
            lastObservedCasting = castingNow
        }
        if (events.contains(Player.EVENT_IS_PLAYING_CHANGED) ||
            events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION) ||
            events.contains(Player.EVENT_TIMELINE_CHANGED)
        ) {
            if (player.isPlaying) errorRecoveryRetryCount = 0
        }
        if (!isCasting &&
            events.contains(Player.EVENT_IS_PLAYING_CHANGED) &&
            !events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)
        ) {
            updateEqualizerSessionState(player.isPlaying)
        }
        if (!isCasting &&
            events.contains(Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED) &&
            !events.contains(Player.EVENT_TIMELINE_CHANGED)
        ) {
            if (player.shuffleModeEnabled &&
                persistentStorage.restorationState.isRestored &&
                this.player.exoPlayer.shuffleOrder !is RandomizeShuffleOrder
            ) {
                this.player.exoPlayer.shuffleOrder =
                    buildImprovedShuffleOrder(
                        firstIndex = player.currentMediaItemIndex,
                        length = player.mediaItemCount,
                    )
            }
            syncShuffleState()
        }
    }

    /*
    override fun onTracksChanged(tracks: Tracks) {
        var sampleRate = -1
        var channelCount = -1
        for (group in tracks.groups) {
            if (group.type == C.TRACK_TYPE_AUDIO) {
                for (i in 0 until group.length) {
                    if (group.isTrackSelected(i)) {
                        val format = group.getTrackFormat(i)
                        sampleRate = format.sampleRate
                        channelCount = format.channelCount
                        break
                    }
                }
            }
        }
        audioOutputObserver.updatePlaybackFormat(sampleRate, channelCount)
    }
     */

    override fun onSharedPreferenceChanged(
        preferences: SharedPreferences,
        key: String?,
    ) {
        when (key) {
            HEADSET_SINGLE_CLICK_ACTION,
            HEADSET_DOUBLE_CLICK_ACTION,
            HEADSET_TRIPLE_CLICK_ACTION,
            HEADSET_LONG_PRESS_ACTION,
            HEADSET_FOUR_PLUS_SEEK_FORWARD,
            HEADSET_CLICK_DELAY_MS,
            HEADSET_NEXT_PREVIOUS_MODE,
            -> {
                resetHeadsetClickState()
            }

            QUEUE_NEXT_MODE -> {
                player.setSequentialTimelineEnabled(sequentialTimeline)
            }

            ENABLE_HISTORY -> {
                if (!preferences.getBoolean(key, true)) {
                    serviceScope.launch(IO) {
                        repository.clearSongHistory()
                    }
                }
            }

            IGNORE_AUDIO_FOCUS -> {
                if (::audioFocusController.isInitialized) {
                    audioFocusController.onModeChanged()
                }
            }

            AUDIO_FOCUS_MODE -> {
                if (::audioFocusController.isInitialized) {
                    audioFocusController.onModeChanged()
                }
            }

            REWIND_WITH_BACK,
            PREVIOUS_BUTTON_ACTION,
            -> {
                player.previousButtonRestartsTrack = Preferences.previousButtonRestartsTrack()
                player.exoPlayer.setMaxSeekToPreviousPositionMs(maxSeekToPreviousMs)
            }

            CROSSFADE_DURATION,
            CROSSFADE_ON_MANUAL_SKIP,
            CROSSFADE_GAPLESS_ALBUMS,
            GAPLESS_PLAYBACK,
            -> {
                if (::crossfadeController.isInitialized) {
                    crossfadeController.refresh()
                }
            }

            SEEK_INTERVAL,
            SEEK_FORWARD_INTERVAL,
            SEEK_BACK_INTERVAL,
            -> {
                player.exoPlayer.setSeekBackIncrementMs(seekBackInterval)
                player.exoPlayer.setSeekForwardIncrementMs(seekForwardInterval)
            }

            REPEAT_SONG_END,
            REPEAT_QUEUE_END,
            -> {
                applyRepeatSettingsToPlayer()
                broadcastRepeatLoadNextPauseState(
                    repeatPolicyState.songEnd == RepeatPolicy.SongEnd.LoadNextAndPause,
                )
            }

            REPEAT_JUMP_TO_FIRST_QUEUE,
            REPEAT_RESUME_NEXT_QUEUE,
            REPEAT_RESHUFFLE_ON_REPEAT,
            -> {
                Unit
            }

            WIDGET_DYNAMIC_COLORS,
            WIDGET_SMALL_LAYOUT_STYLE,
            WIDGET_IMAGE_CORNER_RADIUS,
            WIDGET_THIRD_LINE_CONTENT,
            -> {
                updateWidgets()
            }

            NOTIFICATION_COMPACT_BUTTONS,
            NOTIFICATION_EXPANDED_BUTTONS,
            NOTIFICATION_REPLACE_CLOSE_WITH_ADD_TO_PLAYLIST,
            -> {
                refreshNotificationActions()
            }

            GHOST_MODE_ENABLED,
            GHOST_FOLDERS,
            -> {
                refreshNotificationActions()
                updateWidgets()
            }

            NOTIFICATION_STYLE -> {
                applyNotificationStyle()
            }

            NOTIFICATION_BACKGROUND_MODE,
            NOTIFICATION_CUSTOM_BACKGROUND_COLOR,
            NOTIFICATION_USE_NOW_PLAYING_COLOR,
            NOTIFICATION_ALWAYS_EXPANDED,
            NOTIFICATION_CLASSIC_UP_NEXT,
            -> {
                refreshNotificationActions()
            }

            NOTIFICATION_BROADCAST_ALBUM_ART -> {
                applyNotificationArtworkPolicyToQueue()
            }

            LOCK_SCREEN_PLAYER_ENABLED -> {
                updateLockScreenReceiver()
            }
        }
    }

    private fun toggleShuffle() {
        val states =
            ShuffleCyclePolicy.states(
                standardEnabled = Preferences.shuffleStandardEnabled,
                randomizeEnabled = Preferences.shuffleRandomizeEnabled,
            )
        setShuffleState(ShuffleCyclePolicy.next(currentShuffleState(), states))
    }

    private fun currentShuffleState(): ShuffleModeState =
        when {
            !activePlayer.shuffleModeEnabled -> ShuffleModeState.Off
            !isCasting && player.exoPlayer.shuffleOrder is RandomizeShuffleOrder -> ShuffleModeState.Randomize
            else -> ShuffleModeState.Shuffle
        }

    private fun buildImprovedShuffleOrder(
        firstIndex: Int,
        length: Int,
    ): ImprovedShuffleOrder =
        ImprovedShuffleOrder(
            firstIndex = firstIndex,
            length = length,
            randomSeed = Random.nextLong(),
            keepPrefix = Preferences.shuffleBehavior == ShuffleBehavior.BelowCurrent,
        )

    private fun setShuffleState(state: ShuffleModeState) {
        if (isCasting) {
            val target = activePlayer
            if (target.isCommandAvailable(Player.COMMAND_SET_SHUFFLE_MODE)) {
                target.shuffleModeEnabled = state != ShuffleModeState.Off
            }
            syncShuffleState()
            return
        }
        if (currentShuffleState() == state) {
            syncShuffleState()
            return
        }
        val exoPlayer = player.exoPlayer
        val itemCount = player.mediaItemCount
        when (state) {
            ShuffleModeState.Off -> {
                player.shuffleModeEnabled = false
                exoPlayer.shuffleOrder = UnshuffledShuffleOrder(itemCount)
            }

            ShuffleModeState.Shuffle -> {
                exoPlayer.shuffleOrder = buildImprovedShuffleOrder(player.currentMediaItemIndex, itemCount)
                player.shuffleModeEnabled = true
            }

            ShuffleModeState.Randomize -> {
                exoPlayer.shuffleOrder =
                    RandomizeShuffleOrder(
                        length = itemCount,
                        belowCurrentOnly = Preferences.shuffleBehavior == ShuffleBehavior.BelowCurrent,
                    )
                player.shuffleModeEnabled = true
            }
        }
        syncShuffleState()
        persistentStorage.saveState()
    }

    /**
     * Applies the standard fixed shuffle order, used when a named queue restores its shuffle flag.
     * [firstIndex] is the ordered-prefix boundary: the queue display walks the shuffle order, so
     * anchoring at row 0 keeps the saved queue from looking rotated, while the "below current"
     * behavior seeds it with the restored/tapped row so its ordered prefix covers every row up to
     * and including that one.
     */
    private fun setStandardShuffleEnabled(
        enabled: Boolean,
        firstIndex: Int = player.currentMediaItemIndex,
    ) {
        if (enabled) {
            val length = player.mediaItemCount
            val anchoredIndex =
                if (length == 0) 0 else firstIndex.coerceIn(0, length - 1)
            player.exoPlayer.shuffleOrder =
                buildImprovedShuffleOrder(anchoredIndex, length)
            player.shuffleModeEnabled = true
        } else {
            player.shuffleModeEnabled = false
            player.exoPlayer.shuffleOrder = UnshuffledShuffleOrder(player.mediaItemCount)
        }
        syncShuffleState()
    }

    private fun syncShuffleState() {
        val state = currentShuffleState()
        val changed = ShuffleStateHolder.state != state
        ShuffleStateHolder.update(state)
        mediaSession?.broadcastCustomCommand(
            SessionCommand(Playback.EVENT_SHUFFLE_STATE_CHANGED, Bundle.EMPTY),
            Bundle().apply { putString(Playback.EXTRA_SHUFFLE_STATE, state.value) },
        )
        if (changed) {
            // Shuffle and Randomize both keep shuffleModeEnabled true, so the player event alone
            // does not refresh the icon-bearing surfaces when the two modes swap.
            refreshMediaButtonCustomLayout()
            refreshNotificationActions()
            updateWidgets()
        }
    }

    /**
     * Quick song-end cycle used by the legacy repeat buttons, the lock screen, the home widget
     * and the dedicated long-press gesture. The queue-end choice is left untouched.
     */
    private fun cycleRepeat() {
        val next = RepeatPolicy.SongEnd.next(repeatPolicyState.songEnd)
        Preferences.repeatSongEnd = next
        applyRepeatSettingsToPlayer()
        broadcastRepeatLoadNextPauseState(next == RepeatPolicy.SongEnd.LoadNextAndPause)
    }

    private fun broadcastRepeatLoadNextPauseState(active: Boolean) {
        mediaSession?.broadcastCustomCommand(
            SessionCommand(Playback.EVENT_REPEAT_LOAD_NEXT_PAUSE_CHANGED, Bundle.EMPTY),
            Bundle().apply { putBoolean(Playback.EXTRA_LOAD_NEXT_PAUSE_ACTIVE, active) },
        )
    }

    private fun toggleFavorite() =
        serviceScope.launch {
            val currentMediaItem =
                activePlayer.currentMediaItem
                    ?: return@launch

            val isFavorite =
                withContext(IO) {
                    val song = repository.songByMediaItem(currentMediaItem)
                    repository.toggleFavorite(song)
                    repository.isSongFavorite(song.id)
                }

            currentSongIsFavorite = isFavorite
            updateWidgets()

            refreshMediaButtonCustomLayout()
            refreshNotificationActions()
            mediaSession?.broadcastCustomCommand(
                SessionCommand(Playback.EVENT_FAVORITE_CONTENT_CHANGED, Bundle.EMPTY),
                Bundle.EMPTY,
            )
        }

    private suspend fun buildPlaybackState(isForeground: Boolean): PlaybackState {
        val target = activePlayer
        val mediaItem = target.currentMediaItem
        val id = mediaItem?.mediaId?.toLongOrNull()
        if (mediaItem == null || id == null) return PlaybackState.empty

        val isPlaying = target.isPlaying
        val isShuffleMode = target.shuffleModeEnabled
        val isRandomizeMode = isShuffleMode && currentShuffleState() == ShuffleModeState.Randomize
        val repeatMode = target.repeatMode
        return withContext(IO) {
            val song = repository.songById(id)
            val isFavorite = repository.isSongFavorite(song.id)
            if (currentSongIsFavorite != isFavorite) {
                currentSongIsFavorite = isFavorite
                withContext(Main) {
                    refreshMediaButtonCustomLayout()
                    refreshNotificationActions()
                }
            }
            val result =
                SingletonImageLoader.get(this@PlaybackService).execute(
                    ImageRequest
                        .Builder(this@PlaybackService)
                        .data(song)
                        .scale(Scale.FILL)
                        .size(300)
                        .build(),
                )
            val bitmap = result.image?.toBitmap(300, 300)
            val artworkData =
                bitmap?.let {
                    val stream = ByteArrayOutputStream()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        it.compress(Bitmap.CompressFormat.WEBP_LOSSY, 80, stream)
                    } else {
                        it.compress(Bitmap.CompressFormat.JPEG, 85, stream)
                    }
                    stream.toByteArray()
                }
            val widgetTheme =
                if (preferences.getBoolean(WIDGET_DYNAMIC_COLORS, false)) {
                    val paletteColor =
                        bitmap?.let {
                            PaletteProcessor.getPaletteColor(this@PlaybackService, bitmap)
                        }
                    if (paletteColor != null) {
                        WidgetTheme(paletteColor.backgroundColor)
                    } else {
                        null
                    }
                } else {
                    null
                }
            val additionalInfo =
                MetadataField.getMetadataValue(
                    song = song,
                    fields =
                        Preferences.getExtraInfoContent(
                            key = WIDGET_THIRD_LINE_CONTENT,
                            defaultContent = Preferences.getDefaultWidgetInfo(),
                        ),
                )
            val hideGhostMetadata = GhostMode.isGhostSong(song)
            PlaybackState(
                isSimplifiedSmallLayout = preferences.getString(WIDGET_SMALL_LAYOUT_STYLE, null) == "simplified",
                isForeground = isForeground,
                isPlaying = isPlaying,
                isFavorite = if (hideGhostMetadata) false else isFavorite,
                isShuffleMode = isShuffleMode,
                isRandomizeMode = isRandomizeMode,
                repeatMode = repeatMode,
                currentTitle = if (hideGhostMetadata) getString(R.string.ghost_hidden_track) else (TagWebsiteFilter.forNowPlaying(song.title) ?: song.title),
                currentArtist =
                    if (hideGhostMetadata) {
                        getString(R.string.ghost_mode_title)
                    } else {
                        song.artistName.displayArtistName(applyWebsiteFilter = false).let { TagWebsiteFilter.forNowPlaying(it) ?: it }
                    },
                additionalInfo = additionalInfo.takeUnless { hideGhostMetadata },
                artworkData = artworkData.takeUnless { hideGhostMetadata },
                widgetTheme = widgetTheme.takeUnless { hideGhostMetadata },
                imageCornerRadius = preferences.getInt(WIDGET_IMAGE_CORNER_RADIUS, 8).toFloat(),
            )
        }
    }

    private data class OutgoingNamedQueueState(
        val previousQueueId: String?,
        val mediaIds: List<String>,
        val resumeIndex: Int,
        val repeatMode: Int,
        val shuffleEnabled: Boolean,
        val save: Deferred<Unit>?,
    )

    /**
     * Queue-end "jump to next queue": only saved (named) queues participate, and only while the
     * live timeline still matches the active saved queue. The outgoing queue restarts from the top
     * on its next visit because it just finished. With a single saved queue the wrap option makes
     * that queue both last and first, so it restarts in place and keeps playing.
     */
    private fun maybeJumpToNextNamedQueue() {
        if (isCasting || queueEndJumpInProgress) return
        val state = repeatPolicyState
        if (state.queueEnd != RepeatPolicy.QueueEnd.NextQueue) return
        if (queueStopsAtEndOfCurrentItem || sleepTimerStopsAtEndOfCurrentItem || sleepTimer.isRunning.value) return
        val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null) ?: return
        val timelineMediaIds = player.mediaItems.map { it.mediaId }
        if (timelineMediaIds.isEmpty()) return
        queueEndJumpInProgress = true
        beginTimelineSwitchForegroundHold()
        serviceScope.launch {
            var switchStarted = false
            try {
                val (activeMediaIds, orderedQueueIds) =
                    withContext(IO) {
                        val activeQueue = namedQueueRepository.queue(activeQueueId)
                        activeQueue?.orderedItems()?.map { it.mediaId }.orEmpty() to
                            namedQueueRepository.orderedQueueIds()
                    }
                if (!NamedQueueChainPolicy.matchesTimeline(activeMediaIds, timelineMediaIds)) {
                    return@launch
                }
                // The user may have resumed or changed the queue setting during the lookup.
                if (player.playbackState != Player.STATE_ENDED ||
                    repeatPolicyState.queueEnd != RepeatPolicy.QueueEnd.NextQueue
                ) {
                    return@launch
                }
                val targetQueueId =
                    when (
                        val resolution =
                            NamedQueueChainPolicy.resolve(
                                orderedIds = orderedQueueIds,
                                activeId = activeQueueId,
                                direction = NamedQueueChainPolicy.Direction.Next,
                            )
                    ) {
                        is NamedQueueChainPolicy.Result.Target -> {
                            resolution.queueId
                        }

                        NamedQueueChainPolicy.Result.Boundary -> {
                            orderedQueueIds.firstOrNull().takeIf { state.jumpToFirstQueue }
                        }

                        NamedQueueChainPolicy.Result.NoActive -> {
                            null
                        }
                    } ?: return@launch
                if (targetQueueId == activeQueueId) {
                    // A single saved queue is both last and first. The explicit wrap option
                    // restarts it from the beginning and keeps playing; without wrap the queue
                    // simply stays ended.
                    val shuffleOrder = player.exoPlayer.shuffleOrder
                    val restartIndex =
                        if (player.shuffleModeEnabled) {
                            shuffleOrder.getFirstIndex().takeIf { it in 0 until player.mediaItemCount } ?: 0
                        } else {
                            0
                        }
                    player.seekToDefaultPosition(restartIndex)
                    player.play()
                    withContext(IO) { namedQueueRepository.resetResume(activeQueueId) }
                    return@launch
                }
                val target =
                    withContext(IO) { namedQueueRepository.queue(targetQueueId) } ?: return@launch
                val targetMediaIds = target.orderedItems().map { it.mediaId }
                if (targetMediaIds.isEmpty()) return@launch
                val startIndex =
                    if (state.resumeNextQueue) {
                        target.queue.resumeIndex.coerceIn(0, targetMediaIds.lastIndex)
                    } else {
                        0
                    }
                val startPositionMs =
                    if (state.resumeNextQueue) target.queue.resumePositionMs.coerceAtLeast(0L) else 0L
                val extras =
                    Bundle().apply {
                        putString("queueId", targetQueueId)
                        putStringArrayList("mediaIds", ArrayList(targetMediaIds))
                        putInt("startIndex", startIndex)
                        putLong("startPositionMs", startPositionMs)
                        putBoolean("playOnLoad", true)
                        putBoolean("startPlaying", true)
                    }
                switchStarted = true
                val result = switchNamedQueue(extras).await()
                if (result.resultCode == SessionResult.RESULT_SUCCESS) {
                    withContext(IO) { namedQueueRepository.resetResume(activeQueueId) }
                } else {
                    endTimelineSwitchForegroundHold()
                }
            } catch (cancellation: CancellationException) {
                endTimelineSwitchForegroundHold()
                throw cancellation
            } catch (throwable: Throwable) {
                endTimelineSwitchForegroundHold()
                Log.e(TAG, "Queue-end jump to the next saved queue failed", throwable)
            } finally {
                if (!switchStarted) endTimelineSwitchForegroundHold()
                queueEndJumpInProgress = false
            }
        }
    }

    /**
     * "Re-shuffle the queue when it repeats": a repeat-all wrap in a fixed shuffle order starts a
     * new random order at the item that just started. Randomize has no stored order to rebuild and
     * is left alone.
     */
    private fun maybeReshuffleQueueOnRepeat(transitionReason: Int) {
        if (transitionReason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) return
        val state = repeatPolicyState
        if (state.queueEnd != RepeatPolicy.QueueEnd.RepeatQueue || !state.reshuffleOnRepeat) return
        if (!player.shuffleModeEnabled || currentShuffleState() != ShuffleModeState.Shuffle) return
        val shuffleOrder = player.exoPlayer.shuffleOrder
        if (player.currentMediaItemIndex != shuffleOrder.getFirstIndex()) return
        player.exoPlayer.shuffleOrder =
            buildImprovedShuffleOrder(
                firstIndex = player.currentMediaItemIndex,
                length = player.mediaItemCount,
            )
        persistentStorage.saveState()
    }

    /**
     * A queued "Play again" is consumed only when the item actually ends: the counter decrements
     * once per finished play and the same item restarts immediately instead of continuing with
     * the next row. The ended media id identifies the row in every shuffle/randomize order, so no
     * queue row is ever duplicated.
     */
    private fun maybeReplayScheduledRepeatOnTransition(
        endedMediaId: String?,
        transitionReason: Int,
        endedNaturally: Boolean,
    ) {
        if (isCasting || endedMediaId == null || !endedNaturally) return
        if (transitionReason != Player.MEDIA_ITEM_TRANSITION_REASON_AUTO &&
            transitionReason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT
        ) {
            return
        }
        val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null) ?: return
        if (!playAgainStore.consume(activeQueueId, endedMediaId)) return
        // A repeat-one transition already restarts the same item. A repeat-all wrap may have
        // moved to another item, so only seek back when the ended row is not current.
        if (transitionReason == Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
            player.currentMediaItem?.mediaId == endedMediaId
        ) {
            return
        }
        replayMediaItem(endedMediaId)
    }

    /**
     * Queue end has no media item transition, so a pending repeat of the last row is consumed and
     * restarted here. Explicit stop requests (sleep timer, stop after this song, stop position)
     * keep priority over a scheduled repeat.
     */
    private fun maybeReplayScheduledRepeatAtQueueEnd(): Boolean {
        if (isCasting || scheduledRepeatRestartPending) return false
        if (queueStopsAtEndOfCurrentItem || sleepTimerStopsAtEndOfCurrentItem) return false
        if (RepeatPolicy.pausesAtEndOfSong(repeatPolicyState)) return false
        val index = player.currentMediaItemIndex
        if (index == C.INDEX_UNSET || index !in 0 until player.mediaItemCount) return false
        val mediaId = player.currentMediaItem?.mediaId ?: return false
        val activeQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null) ?: return false
        if (!playAgainStore.consume(activeQueueId, mediaId)) return false
        scheduledRepeatRestartPending = true
        suppressedSkipCountMediaId = null
        player.seekTo(index, 0L)
        player.play()
        return true
    }

    private fun replayMediaItem(mediaId: String) {
        val index =
            (0 until player.mediaItemCount).firstOrNull { index ->
                player.getMediaItemAt(index).mediaId == mediaId
            } ?: return
        val interruptedMediaId = player.currentMediaItem?.mediaId
        if (interruptedMediaId != null && interruptedMediaId != mediaId) {
            suppressedSkipCountMediaId = interruptedMediaId
        }
        player.seekTo(index, 0L)
        if (player.playWhenReady) player.play()
    }

    private fun consumeSuppressedSkipCount(mediaId: String): Boolean {
        if (suppressedSkipCountMediaId != mediaId) return false
        suppressedSkipCountMediaId = null
        return true
    }

    /**
     * Captures the live player state synchronously (main thread) and completes after the durable
     * queue snapshot and playback-preferences commit have finished on the IO writer.
     */
    private fun persistQueueStateCommand(): ListenableFuture<SessionResult> {
        val persisted = persistentStorage.persistStateNowAsync(savePlaylist = true)
        val future = SettableFuture.create<SessionResult>()
        persisted.invokeOnCompletion { cause ->
            if (cause != null && cause !is CancellationException) {
                Log.e(TAG, "Queue state was not persisted", cause)
            }
            future.set(SessionResult(SessionResult.RESULT_SUCCESS))
        }
        return future
    }

    private fun switchNamedQueue(extras: Bundle): ListenableFuture<SessionResult> {
        val targetQueueId = extras.getString("queueId")
        val mediaIds = extras.getStringArrayList("mediaIds")
        // Two callers share this switch: the queue screen loads the next queue paused
        // ("playOnLoad" = false when the X deletes a queue) and automatic source starts may ask for a
        // paused start ("startPlaying" = false). Either false keeps the restored queue paused.
        val playOnLoad = extras.getBoolean("playOnLoad", true)
        val startPlaying = extras.getBoolean("startPlaying", true)
        val shouldStartPlayback = playOnLoad && startPlaying
        if (targetQueueId == null || mediaIds.isNullOrEmpty()) {
            return Futures.immediateFuture(SessionResult(SessionError.ERROR_BAD_VALUE))
        }
        val future = SettableFuture.create<SessionResult>()
        serviceScope.launch {
            try {
                namedQueueSwitchMutex.withLock {
                    val requestedItems =
                        mediaIds.map { mediaId ->
                            MediaItem.Builder().setMediaId(mediaId).build()
                        }
                    val (resolvedSongs, _) =
                        withContext(IO) { repository.songsByMediaItems(requestedItems) }
                    val restoredItems =
                        withContext(IO) {
                            NotificationArtworkPolicy.apply(resolvedSongs.toMediaItems())
                        }
                    if (restoredItems.isEmpty()) {
                        future.set(SessionResult(SessionError.ERROR_BAD_VALUE))
                        return@launch
                    }

                    val savedToRestored = IntArray(mediaIds.size) { -1 }
                    var restoredPointer = 0
                    mediaIds.forEachIndexed { savedIndex, mediaId ->
                        if (resolvedSongs.getOrNull(restoredPointer)?.id?.toString() == mediaId) {
                            savedToRestored[savedIndex] = restoredPointer
                            restoredPointer++
                        }
                    }
                    var startIndex = 0
                    var startPositionMs = 0L
                    val savedStartIndex = extras.getInt("startIndex", 0)
                    if (savedStartIndex in savedToRestored.indices) {
                        val mappedIndex = savedToRestored[savedStartIndex]
                        if (mappedIndex >= 0) {
                            startIndex = mappedIndex
                            startPositionMs = extras.getLong("startPositionMs", 0L)
                        }
                    }

                    val targetMediaIds = restoredItems.map { it.mediaId }
                    var switched = false
                    var attempts = 0
                    while (!switched && attempts < MAX_OUTGOING_SAVE_ATTEMPTS) {
                        attempts++
                        val outgoing =
                            withContext(Main) {
                                val previousQueueId = preferences.getString(ACTIVE_NAMED_QUEUE_ID, null)
                                val mediaIds = player.mediaItems.map { it.mediaId }
                                val resumeIndex = player.currentMediaItemIndex
                                val repeatMode = player.repeatMode
                                val shuffleEnabled = player.shuffleModeEnabled
                                val save =
                                    if (previousQueueId != null && previousQueueId != targetQueueId) {
                                        persistentStorage.saveNamedQueueState(previousQueueId)
                                    } else {
                                        null
                                    }
                                OutgoingNamedQueueState(
                                    previousQueueId = previousQueueId,
                                    mediaIds = mediaIds,
                                    resumeIndex = resumeIndex,
                                    repeatMode = repeatMode,
                                    shuffleEnabled = shuffleEnabled,
                                    save = save,
                                )
                            }
                        try {
                            outgoing.save?.let { save -> withContext(IO) { save.await() } }
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (error: Exception) {
                            Log.e(TAG, "Departing named queue was not saved before switch", error)
                            future.set(SessionResult(SessionError.ERROR_UNKNOWN))
                            return@launch
                        }
                        switched =
                            withContext(Main) {
                                if (preferences.getString(ACTIVE_NAMED_QUEUE_ID, null) != outgoing.previousQueueId ||
                                    player.mediaItems.map { it.mediaId } != outgoing.mediaIds ||
                                    player.currentMediaItemIndex != outgoing.resumeIndex ||
                                    player.repeatMode != outgoing.repeatMode ||
                                    player.shuffleModeEnabled != outgoing.shuffleEnabled
                                ) {
                                    return@withContext false
                                }
                                persistentStorage.expectNamedQueueSwitch(targetQueueId, targetMediaIds)
                                // Bind only after the departing snapshot is durably queued and
                                // current; setMediaItems triggers a synchronous save.
                                preferences.edit { putString(ACTIVE_NAMED_QUEUE_ID, targetQueueId) }
                                if (shouldStartPlayback) beginTimelineSwitchForegroundHold()
                                var timelineApplied = false
                                try {
                                    // restoredItems keeps the stored media order; startIndex only
                                    // selects which row plays. Never rotate the timeline.
                                    player.setMediaItems(restoredItems, startIndex, startPositionMs)
                                    if (shouldStartPlayback) {
                                        // Keep the play intent across the replacement and prepare
                                        // in the same looper turn so the session never reports an
                                        // ended/paused timeline while the new queue buffers.
                                        player.playWhenReady = true
                                    }
                                    updateWakeMode(player.currentMediaItem)
                                    timelineApplied = true
                                    persistentStorage.markNamedQueueSwitchApplied()
                                    // Repeat settings are global in the two-axis model; the stored
                                    // per-queue Media3 mode is no longer restored over them.
                                    applyRepeatSettingsToPlayer()
                                    // Anchor the restored shuffle order at the start of the stored
                                    // queue. Playback still starts at [startIndex]; anchoring the
                                    // order at that row would present the saved queue as if the
                                    // tapped/restored song had become its first row. The
                                    // "below current" behavior is the exception: its ordered
                                    // prefix must end at the restored/tapped row, exactly as a
                                    // normal shuffle activation does.
                                    val shuffleFirstIndex =
                                        if (Preferences.shuffleBehavior == ShuffleBehavior.BelowCurrent) {
                                            startIndex
                                        } else {
                                            0
                                        }
                                    setStandardShuffleEnabled(
                                        extras.getBoolean("shuffleEnabled", false),
                                        firstIndex = shuffleFirstIndex,
                                    )
                                    player.playWhenReady = shouldStartPlayback
                                    player.prepare()
                                } catch (throwable: Throwable) {
                                    if (!timelineApplied) {
                                        timelineApplied =
                                            player.mediaItems.map { it.mediaId } == targetMediaIds
                                        if (timelineApplied) persistentStorage.markNamedQueueSwitchApplied()
                                    }
                                    if (!timelineApplied) {
                                        endTimelineSwitchForegroundHold()
                                        persistentStorage.cancelNamedQueueSwitch()
                                        preferences.edit {
                                            if (outgoing.previousQueueId != null) {
                                                putString(ACTIVE_NAMED_QUEUE_ID, outgoing.previousQueueId)
                                            } else {
                                                remove(ACTIVE_NAMED_QUEUE_ID)
                                            }
                                        }
                                        throw throwable
                                    }
                                    // The target timeline and binding are committed. A later setup
                                    // failure must not turn the switch into a UI error or roll back
                                    // the binding to the departing queue.
                                    Log.e(TAG, "Named queue switched but setup failed", throwable)
                                }
                                true
                            }
                    }
                    if (!switched) {
                        endTimelineSwitchForegroundHold()
                        Log.e(TAG, "Named queue switch aborted because departing state kept changing")
                        future.set(SessionResult(SessionError.ERROR_UNKNOWN))
                        return@launch
                    }
                    // The outgoing queue was saved before the switch; commit the incoming queue's
                    // resumed index/position and shuffle order before reporting the switch done.
                    val persisted = persistentStorage.persistStateNowAsync(savePlaylist = true)
                    withContext(IO) {
                        runCatching { persisted.await() }.onFailure { error ->
                            Log.e(TAG, "Switched named queue was not persisted", error)
                        }
                    }
                    future.set(
                        SessionResult(
                            SessionResult.RESULT_SUCCESS,
                            Bundle().apply { putBoolean("switched", true) },
                        ),
                    )
                }
            } catch (cancellation: CancellationException) {
                endTimelineSwitchForegroundHold()
                future.cancel(false)
                throw cancellation
            } catch (throwable: Throwable) {
                endTimelineSwitchForegroundHold()
                Log.e(TAG, "Failed to switch named queue", throwable)
                future.set(SessionResult(SessionError.ERROR_UNKNOWN))
            }
        }
        return future
    }

    private fun broadcastAudioFocusAsk(requestId: String?) {
        val session = mediaSession ?: return
        val args = Bundle().apply { putString(Playback.EXTRA_AUDIO_FOCUS_REQUEST_ID, requestId) }
        session.connectedControllers.filter { it.uid == Process.myUid() }.forEach {
            session.sendCustomCommand(it, SessionCommand(Playback.EVENT_AUDIO_FOCUS_ASK, Bundle.EMPTY), args)
        }
    }

    private fun updateWidgets(
        force: Boolean = false,
        isForeground: Boolean = isPlaybackOngoing,
    ) {
        widgetUpdateJob?.cancel()
        widgetUpdateJob =
            serviceScope.launch {
                if (!force) delay(WIDGET_UPDATE_DEBOUNCE)

                val state = buildPlaybackState(isForeground)
                if (lastPlaybackState != state) {
                    lastPlaybackState = state
                    updateGlanceWidgets(state)
                }
            }
    }

    private suspend fun updateGlanceWidgets(playbackState: PlaybackState) =
        withContext(IO) {
            try {
                val ssilencceWidget = SsilencceGlanceWidget()
                val ssilencceWidgetIds = glanceManager.getGlanceIds(ssilencceWidget.javaClass)
                if (ssilencceWidgetIds.isNotEmpty()) {
                    ssilencceWidgetIds.forEach { id ->
                        updateAppWidgetState(applicationContext, PlaybackStateDefinition, id) {
                            playbackState
                        }
                        ssilencceWidget.update(applicationContext, id)
                    }
                }

                val cardWidget = CardWidget()
                val cardWidgetIds = glanceManager.getGlanceIds(cardWidget.javaClass)
                if (cardWidgetIds.isNotEmpty()) {
                    cardWidgetIds.forEach { id ->
                        updateAppWidgetState(applicationContext, PlaybackStateDefinition, id) {
                            playbackState
                        }
                        cardWidget.update(applicationContext, id)
                    }
                }

                val fullWidget = FullWidget()
                val fullWidgetIds = glanceManager.getGlanceIds(fullWidget.javaClass)
                if (fullWidgetIds.isNotEmpty()) {
                    fullWidgetIds.forEach { id ->
                        updateAppWidgetState(applicationContext, PlaybackStateDefinition, id) {
                            playbackState
                        }
                        fullWidget.update(applicationContext, id)
                    }
                }
            } catch (e: Exception) {
                Log.e("PlaybackService", "Couldn't update Glance widgets", e)
            }
        }

    private fun createSessionActivityIntent(): PendingIntent {
        val intent =
            Intent(this, MainActivity::class.java)
                .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun createNotificationChannel() {
        var notificationChannel = nm.getNotificationChannel(CHANNEL_ID)
        if (notificationChannel == null) {
            notificationChannel =
                NotificationChannel(
                    CHANNEL_ID,
                    getString(R.string.playing_notification_name),
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = getString(R.string.playing_notification_description)
                    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.O_MR1) {
                        setShowBadge(false)
                    }
                }
            nm.createNotificationChannel(notificationChannel)
        }
    }

    private fun refreshMediaButtonCustomLayout() {
        val session = mediaSession ?: return
        val systemPreferences = systemMediaButtonPreferences(session)
        session.connectedControllers.forEach { controllerInfo ->
            when {
                isAutoController(session, controllerInfo) -> {
                    session.setMediaButtonPreferences(controllerInfo, autoMediaButtonPreferences())
                }

                session.isRemoteController(controllerInfo) -> {
                    session.setMediaButtonPreferences(controllerInfo, systemPreferences)
                }
            }
        }
    }

    /**
     * Android 13+ SystemUI renders the native media card from the session media button
     * preferences, not from the notification actions. Build the same configured System layout
     * (with favorite state, close replacement and availability rules) for the media notification
     * controller that maintains the platform session.
     */
    private fun systemMediaButtonPreferences(session: MediaSession): ImmutableList<CommandButton> {
        val target = session.player
        if (target.currentTimeline.isEmpty) return ImmutableList.of()
        return SystemMediaButtons.build(
            context = this,
            layout = Preferences.notificationSystemButtonLayout,
            playerCommands = target.availableCommands,
            showPauseButton = !Util.shouldShowPlayButton(target, session.showPlayButtonIfPlaybackIsSuppressed),
            favorite = currentSongIsFavorite,
            seekControlsAvailable = isSeekControlsAvailable(),
            shuffleEnabled = target.shuffleModeEnabled,
            randomize = currentShuffleState() == ShuffleModeState.Randomize,
            repeatAction = Playback.CYCLE_REPEAT,
            includeCompactIndices = false,
        )
    }

    private fun captureCurrentQueue(): List<MediaItem> {
        if (!::player.isInitialized) return emptyList()
        return List(player.mediaItemCount) { index -> player.getMediaItemAt(index) }
    }

    private fun refreshNotificationActions() {
        val session = mediaSession ?: return
        // Never pass false here while playback is active: Media3 would detach the foreground
        // service (stopForeground) and a later promotion from the background is rejected.
        onUpdateNotification(session, shouldKeepForegroundForNotificationRefresh())
    }

    /**
     * Installs the provider for the selected notification style and restarts the seek-bar refresh
     * loop. Classic uses the app-rendered provider, the system style keeps the Media3 provider.
     */
    private fun applyNotificationStyle(updateNotification: Boolean = true) {
        if (!::systemNotificationProvider.isInitialized ||
            !::customNotificationProvider.isInitialized ||
            !::classicNotificationProvider.isInitialized
        ) {
            return
        }
        val provider =
            when (Preferences.notificationStyle) {
                NotificationStyle.Classic -> classicNotificationProvider
                NotificationStyle.System -> systemNotificationProvider
                else -> customNotificationProvider
            }
        installNotificationProvider(provider)
        updateNotificationProgressUpdates()
        if (updateNotification) {
            uiHandler.post { refreshNotificationActions() }
        }
    }

    private fun updateNotificationProgressUpdates() {
        uiHandler.removeCallbacks(notificationProgressRunnable)
        updateNotificationScreenReceiver()
        if (!::player.isInitialized ||
            isAppContentVisibleForNotification() ||
            !activePlayer.isPlaying ||
            !Preferences.notificationStyle.showsSeekBar ||
            isNotificationProgressDeferredForScreen()
        ) {
            return
        }
        uiHandler.postDelayed(notificationProgressRunnable, NOTIFICATION_PROGRESS_TICK_MS)
    }

    /**
     * Classic redraws its seek bar while the screen is interactive only. The receiver registered
     * by [updateNotificationScreenReceiver] restarts the refresh when the screen comes back on.
     */
    private fun isNotificationProgressDeferredForScreen(): Boolean {
        if (Preferences.notificationStyle != NotificationStyle.Classic) return false
        val powerManager = getSystemService<PowerManager>() ?: return false
        return !powerManager.isInteractive
    }

    /**
     * The screen-state receiver is intentionally dynamic and only present while playback is
     * active, so an idle queue costs nothing. It keeps the foreground notification promoted while
     * the screen is off even if the activity was not stopped yet and hides it again when the
     * interactive app content becomes visible.
     */
    private fun updateNotificationScreenReceiver() {
        if (!::player.isInitialized) return
        val shouldRegister = activePlayer.isPlaying || activePlayer.playWhenReady
        if (shouldRegister == notificationScreenReceiverRegistered) return
        if (shouldRegister) {
            ContextCompat.registerReceiver(
                this,
                notificationScreenReceiver,
                notificationScreenIntentFilter,
                ContextCompat.RECEIVER_EXPORTED,
            )
        } else {
            runCatching { unregisterReceiver(notificationScreenReceiver) }
        }
        notificationScreenReceiverRegistered = shouldRegister
    }

    private fun onScreenInteractiveChanged(interactive: Boolean) {
        if (!::player.isInitialized) return
        PlaybackDiagnostics.refreshSessionSnapshot()
        if (!interactive) {
            if (activePlayer.playWhenReady && !notificationClosed) {
                foregroundPromotionBlocked = false
                showNotificationForBackground()
            }
        } else if (AppVisibility.isAppContentVisible) {
            hideNotificationForVisibleUi()
        }
        updateNotificationProgressUpdates()
    }

    private fun openAddToPlaylist() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                action = MainActivity.ACTION_ADD_TO_PLAYLIST
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
        )
    }

    private fun openGhostSearch() {
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_GHOST_SEARCH
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            },
        )
    }

    private fun applyNotificationArtworkPolicyToQueue() {
        if (!::player.isInitialized || isCasting) return
        val itemCount = player.mediaItemCount
        if (itemCount == 0) return
        val currentItems = (0 until itemCount).map { player.getMediaItemAt(it) }
        val updatedItems = NotificationArtworkPolicy.apply(currentItems)
        if (updatedItems != currentItems) {
            player.replaceMediaItems(0, itemCount, updatedItems)
        }
    }

    private fun applyNotificationArtworkPolicy(index: Int) {
        if (!::player.isInitialized || index !in 0 until player.mediaItemCount) return
        val mediaItem = player.getMediaItemAt(index)
        val updatedItem = NotificationArtworkPolicy.apply(mediaItem)
        if (updatedItem != mediaItem) {
            player.replaceMediaItem(index, updatedItem)
        }
    }

    private fun currentCrossfadeConfig(): CrossfadeConfig =
        CrossfadeConfig(
            durationMs = Preferences.crossfadeDurationMs.toLong(),
            manualSkip = Preferences.crossfadeOnManualSkip,
            respectGaplessAlbums = Preferences.crossfadeRespectsGaplessAlbums,
        )

    private fun createCrossfadePlayer(audioSessionId: Int): CrossfadePlayer =
        CrossfadePlayer.create(
            context = this,
            audioSessionId = audioSessionId,
            enableFloatOutput = equalizerManager.audioFloatOutput.value,
            skipSilence = player.exoPlayer.skipSilenceEnabled,
            mp3IndexSeeking = preferences.getBoolean(MP3_INDEX_SEEKING, false),
            decoderMode = Preferences.decoderMode,
            mediaCodecAsynchronousQueueing = Preferences.mediaCodecAsynchronousQueueing,
            isGaplessEnabled = { Preferences.isGaplessPlaybackEnabled },
        )

    private fun applyCrossfadeProcessorState(crossfadePlayer: CrossfadePlayer) {
        val (left, right) = balanceProcessor.balanceSnapshot()
        crossfadePlayer.balanceProcessor.setBalance(left, right)
        crossfadePlayer.monoProcessor.isMonoEnabled = monoProcessor.isMonoEnabled
        crossfadePlayer.replayGainProcessor.apply {
            mode = replayGainProcessor.mode
            preAmpGain = replayGainProcessor.preAmpGain
            preAmpGainWithoutTag = replayGainProcessor.preAmpGainWithoutTag
            useEmbeddedTags = replayGainProcessor.useEmbeddedTags
            constantVolume = replayGainProcessor.constantVolume
            preventClipping = replayGainProcessor.preventClipping
            headroomDb = replayGainProcessor.headroomDb
        }
    }

    private fun resolveCrossfadeReplayGain(mediaItem: MediaItem) {
        serviceScope.launch(IO) {
            val song = repository.songByMediaItem(mediaItem)
            val gain =
                if (song != Song.emptySong && replayGainProcessor.useEmbeddedTags) {
                    ReplayGainTagExtractor.getReplayGain(song)
                } else {
                    null
                }
            crossfadeController.onIncomingGain(mediaItem.mediaId, gain)
        }
    }

    private fun prepareEqualizerAndSoundSettings() {
        serviceScope.launch {
            equalizerManager.initializeEqualizer()
        }
        serviceScope.launch {
            equalizerManager.volumeState.collect { volume ->
                volumeController.setBaseVolume(volume.currentVolume)
            }
        }
        serviceScope.launch {
            equalizerManager.audioOffload.collect { audioOffloadingEnabled ->
                player.trackSelectionParameters =
                    player.trackSelectionParameters
                        .buildUpon()
                        .setAudioOffloadPreferences(
                            AudioOffloadPreferences
                                .Builder()
                                .setAudioOffloadMode(
                                    if (audioOffloadingEnabled) {
                                        AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_ENABLED
                                    } else {
                                        AudioOffloadPreferences.AUDIO_OFFLOAD_MODE_DISABLED
                                    },
                                ).setIsSpeedChangeSupportRequired(true)
                                .build(),
                        ).build()
            }
        }
        serviceScope.launch {
            equalizerManager.skipSilence.collect {
                player.exoPlayer.skipSilenceEnabled = it
            }
        }
        serviceScope.launch {
            equalizerManager.tempoState.collect { tempo ->
                globalTempo = tempo
                // A per-song override owns the playback parameters until the next transition
                // or an explicit reset.
                if (songPlaybackParams == null) {
                    applyPlaybackTempo(tempo.speed, tempo.actualPitch)
                }
            }
        }
        serviceScope.launch {
            audioOutputObserver.systemVolumeState.collect {
                if (!persistentStorage.restorationState.isRestored || !::player.isInitialized) {
                    // Don't handle volume changes until our player is fully restored.
                    return@collect
                }
                if (isCasting) return@collect
                val muted = audioOutputObserver.isMutedNow()
                if (muted) {
                    if (pauseOnZeroVolume && activePlayer.isPlaying) {
                        scheduleMutePolicyCheck()
                    }
                } else {
                    muteConfirmationsRemaining = 0
                    uiHandler.removeCallbacks(muteConfirmationRunnable)
                    if (pauseOnZeroVolume && pausedByMute) {
                        pausedByMute = false
                        PlaybackDiagnostics.record(
                            event = "MUTE_POLICY_RESUME",
                            cause = "pause_on_zero_volume",
                        )
                        activePlayer.play()
                    }
                    if (playDeferredByMute) {
                        playDeferredByMute = false
                        PlaybackDiagnostics.record(
                            event = "MUTE_POLICY_RESUME",
                            cause = "prevent_playback_when_muted",
                        )
                        activePlayer.play()
                    }
                }
            }
        }
        serviceScope.launch {
            audioOutputObserver.audioDevice.collect { device ->
                val newType = device.type
                if (newType != currentOutputType) {
                    val now = SystemClock.elapsedRealtime()
                    previousOutputType = currentOutputType
                    currentOutputType = newType
                    lastOutputTransitionAt = now
                    PlaybackDiagnostics.record(
                        event = "OUTPUT_DEVICE_CHANGED",
                        cause = "audio_route",
                        detail = "from=${previousOutputType.name} to=$newType",
                    )
                    PlaybackDiagnostics.refreshSessionSnapshot()
                }
            }
        }
    }

    /**
     * Spurious volume broadcasts (especially route/device transitions while the screen is off)
     * can transiently report a muted media stream. Verify with fresh queries before pausing; with
     * the screen off two samples spaced apart are required so a transient route swap never pauses.
     */
    private fun scheduleMutePolicyCheck() {
        if (isCasting || !::player.isInitialized) return
        uiHandler.removeCallbacks(muteConfirmationRunnable)
        muteConfirmationsRemaining = if (isScreenInteractive()) 1 else MUTE_SCREEN_OFF_CONFIRMATIONS
        uiHandler.postDelayed(muteConfirmationRunnable, MUTE_POLICY_VERIFY_DELAY_MS)
    }

    private fun evaluateMutePolicy() {
        if (!::player.isInitialized || isCasting) return
        if (!persistentStorage.restorationState.isRestored) return
        val muted = audioOutputObserver.isMutedNow()
        if (!muted) {
            muteConfirmationsRemaining = 0
            if (pauseOnZeroVolume && pausedByMute) {
                pausedByMute = false
                PlaybackDiagnostics.record(
                    event = "MUTE_POLICY_RESUME",
                    cause = "pause_on_zero_volume",
                )
                activePlayer.play()
            }
            if (playDeferredByMute) {
                playDeferredByMute = false
                PlaybackDiagnostics.record(
                    event = "MUTE_POLICY_RESUME",
                    cause = "prevent_playback_when_muted",
                )
                activePlayer.play()
            }
            return
        }
        if (pauseOnZeroVolume && activePlayer.isPlaying) {
            if (muteConfirmationsRemaining > 1) {
                muteConfirmationsRemaining--
                uiHandler.postDelayed(muteConfirmationRunnable, MUTE_SCREEN_OFF_VERIFY_DELAY_MS)
                return
            }
            muteConfirmationsRemaining = 0
            PlaybackDiagnostics.record(
                event = "MUTE_POLICY_PAUSE",
                cause = "pause_on_zero_volume",
                detail = "screen=${if (isScreenInteractive()) "on" else "off"}",
            )
            pausePlayback("pause_on_zero_volume")
            pausedByMute = true
        } else {
            muteConfirmationsRemaining = 0
        }
    }

    private fun requestOutputDisconnectCheck(kind: String) {
        if (isCasting || !::player.isInitialized) return
        if (!activePlayer.playWhenReady && !activePlayer.isPlaying) return
        PlaybackDiagnostics.record(
            event = "OUTPUT_DISCONNECT_EVENT",
            cause = kind,
            detail = "active=${currentOutputType.name} previous=${previousOutputType.name}",
        )
        pendingDisconnectKinds.add(kind)
        pendingDisconnectRunnable?.let(uiHandler::removeCallbacks)
        val bluetoothRelated =
            kind == "bluetooth" ||
                currentOutputType == AudioDeviceType.BluetoothA2dp ||
                previousOutputType == AudioDeviceType.BluetoothA2dp
        val delay =
            if (bluetoothRelated) {
                OUTPUT_DISCONNECT_BLUETOOTH_GRACE_MS
            } else {
                OUTPUT_DISCONNECT_GRACE_MS
            }
        val runnable = Runnable { verifyPendingOutputDisconnect() }
        pendingDisconnectRunnable = runnable
        uiHandler.postDelayed(runnable, delay)
    }

    private fun verifyPendingOutputDisconnect() {
        val kinds = pendingDisconnectKinds.toSet()
        pendingDisconnectKinds.clear()
        pendingDisconnectRunnable = null
        if (kinds.isEmpty() || isCasting || !::player.isInitialized) return
        if (!activePlayer.playWhenReady) return
        val now = SystemClock.elapsedRealtime()
        val current = OutputDeviceCatalog.currentOutputDevice(this)
        val external =
            OutputDeviceCatalog
                .availableOutputDevices(this)
                .filter { it.type.isExternalOutput() }
        val activeExternal =
            currentOutputType.isExternalOutput() ||
                current?.type?.isExternalOutput() == true
        val justLeftExternal =
            previousOutputType.isExternalOutput() &&
                lastOutputTransitionAt > 0L &&
                now - lastOutputTransitionAt <= OUTPUT_DISCONNECT_ACTIVE_WINDOW_MS
        val wasExternal = activeExternal || justLeftExternal
        val allowPause =
            "becoming_noisy" in kinds ||
                ("bluetooth" in kinds && Preferences.isPauseOnDisconnect(true)) ||
                ("headset" in kinds && Preferences.isPauseOnDisconnect(false))
        val kindsLabel = kinds.joinToString("+")
        if (!allowPause) {
            PlaybackDiagnostics.record(
                event = "OUTPUT_DISCONNECT_IGNORED",
                cause = kindsLabel,
                detail = "policy_disabled",
            )
            return
        }
        if (!wasExternal) {
            PlaybackDiagnostics.record(
                event = "OUTPUT_DISCONNECT_IGNORED",
                cause = kindsLabel,
                detail = "active=${currentOutputType.name} previous=${previousOutputType.name}",
            )
            return
        }
        if (external.isNotEmpty() || current?.type?.isExternalOutput() == true) {
            PlaybackDiagnostics.record(
                event = "OUTPUT_DISCONNECT_IGNORED",
                cause = kindsLabel,
                detail = "external_still_connected=${external.joinToString(",") { it.type.name }}",
            )
            return
        }
        if ("bluetooth" in kinds && isBluetoothA2dpConnected()) {
            PlaybackDiagnostics.record(
                event = "OUTPUT_DISCONNECT_IGNORED",
                cause = kindsLabel,
                detail = "bluetooth_profile_still_connected",
            )
            return
        }
        val pauseCause =
            when {
                "becoming_noisy" in kinds -> "becoming_noisy"
                "bluetooth" in kinds -> "output_disconnect_bluetooth"
                else -> "output_disconnect_headset"
            }
        PlaybackDiagnostics.record(
            event = "OUTPUT_DISCONNECTED",
            cause = pauseCause,
            detail = "events=$kindsLabel active=${currentOutputType.name}",
        )
        pauseForDisconnect(pauseCause)
    }

    private fun updateWakeMode(mediaItem: MediaItem?) {
        if (!::player.isInitialized) return
        val mode = CrossfadePlayer.wakeModeFor(mediaItem)
        if (mode != currentWakeMode) {
            currentWakeMode = mode
            player.exoPlayer.setWakeMode(mode)
        }
    }

    private fun ensureSessionRecoveryStarted() {
        if (!sessionRecoveryResumeRequested) return
        if (isCasting || !::player.isInitialized) {
            sessionRecoveryResumeRequested = false
            return
        }
        if (activePlayer.playWhenReady) {
            sessionRecoveryResumeRequested = false
            return
        }
        val pendingAsk = ::audioFocusController.isInitialized && audioFocusController.pendingAskId != null
        val transientFocus = ::audioFocusController.isInitialized && audioFocusController.isInTransientLoss
        val blockedByMute =
            playDeferredByMute ||
                (Preferences.preventPlaybackWhenMuted && audioOutputObserver.isMutedNow())
        if (pendingAsk || transientFocus || blockedByMute) {
            sessionRecoveryResumeRequested = false
            PlaybackDiagnostics.record(
                event = "SESSION_RECOVERY_PAUSED",
                cause =
                    when {
                        pendingAsk -> "audio_focus_ask"
                        transientFocus -> "audio_focus_transient_loss"
                        else -> "prevent_playback_when_muted"
                    },
            )
            return
        }
        if (!sessionRecoveryRetryDone) {
            sessionRecoveryRetryDone = true
            playbackIntentActive = true
            PlaybackDiagnostics.record(
                event = "SESSION_RECOVERY_RETRY",
                cause = "restore_left_paused",
            )
            activePlayer.play()
            uiHandler.post { ensureSessionRecoveryStarted() }
        } else {
            sessionRecoveryResumeRequested = false
            PlaybackDiagnostics.record(
                event = "SESSION_RECOVERY_FAILED",
                cause = "play_request_rejected",
            )
        }
    }

    private fun updateEqualizerSessionState(isPlaying: Boolean) {
        eqStateHandler?.removeCallbacksAndMessages(null)
        if (isPlaying) {
            equalizerManager.setSessionIsActive(true)
        } else {
            eqStateHandler?.postDelayed(500) {
                equalizerManager.setSessionIsActive(false)
            }
        }
    }

    private fun registerReceivers() {
        if (!bluetoothConnectedRegistered) {
            ContextCompat.registerReceiver(
                this,
                bluetoothReceiver,
                bluetoothConnectedIntentFilter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            bluetoothConnectedRegistered = true
        }

        if (!headsetReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                headsetReceiver,
                headsetReceiverIntentFilter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            headsetReceiverRegistered = true
        }

        if (!becomingNoisyReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                becomingNoisyReceiver,
                becomingNoisyIntentFilter,
                ContextCompat.RECEIVER_EXPORTED,
            )
            becomingNoisyReceiverRegistered = true
        }
    }

    /**
     * The screen-off receiver is intentionally dynamic and only present while playback is active
     * (or about to start), so the lock screen player costs nothing on an idle queue.
     */
    private fun updateLockScreenReceiver() {
        if (!::player.isInitialized) return
        val target = activePlayer
        val shouldRegister =
            Preferences.lockScreenPlayerEnabled &&
                (target.isPlaying || target.playWhenReady)
        if (shouldRegister == lockScreenReceiverRegistered) return
        if (shouldRegister) {
            ContextCompat.registerReceiver(
                this,
                lockScreenReceiver,
                lockScreenReceiverIntentFilter,
                ContextCompat.RECEIVER_EXPORTED,
            )
        } else {
            runCatching { unregisterReceiver(lockScreenReceiver) }
        }
        lockScreenReceiverRegistered = shouldRegister
    }

    private var lockScreenReceiverRegistered = false
    private val lockScreenReceiver = LockScreenScreenOffReceiver()
    private val lockScreenReceiverIntentFilter = IntentFilter(Intent.ACTION_SCREEN_OFF)

    private var notificationScreenReceiverRegistered = false
    private val notificationScreenReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_ON -> {
                        uiHandler.post {
                            onScreenInteractiveChanged(true)
                            refreshNotificationActions()
                            updateNotificationProgressUpdates()
                        }
                    }

                    Intent.ACTION_SCREEN_OFF -> {
                        uiHandler.removeCallbacks(notificationProgressRunnable)
                        uiHandler.post { onScreenInteractiveChanged(false) }
                    }
                }
            }
        }
    private val notificationScreenIntentFilter =
        IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }

    private fun AudioDeviceType.isExternalOutput(): Boolean =
        this == AudioDeviceType.BluetoothA2dp ||
            this == AudioDeviceType.UsbHeadset ||
            this == AudioDeviceType.UsbDevice ||
            this == AudioDeviceType.Headset ||
            this == AudioDeviceType.Hdmi ||
            this == AudioDeviceType.Aux

    private var bluetoothConnectedRegistered = false
    private val bluetoothConnectedIntentFilter =
        IntentFilter().apply {
            addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
    private val bluetoothReceiver: BroadcastReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent?,
            ) {
                when (intent?.action) {
                    BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED -> {
                        when (intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1)) {
                            BluetoothA2dp.STATE_CONNECTED -> {
                                handleRouteConnected(bluetoothOutputDevice(intent), bluetooth = true)
                            }

                            BluetoothA2dp.STATE_DISCONNECTED -> {
                                if (Preferences.isPauseOnDisconnect(true)) {
                                    requestOutputDisconnectCheck("bluetooth")
                                }
                            }
                        }
                    }

                    BluetoothDevice.ACTION_ACL_CONNECTED -> {
                        if (context.isBluetoothA2dpConnected()) {
                            handleRouteConnected(bluetoothOutputDevice(intent), bluetooth = true)
                        }
                    }

                    BluetoothDevice.ACTION_ACL_DISCONNECTED -> {
                        if (Preferences.isPauseOnDisconnect(true)) {
                            requestOutputDisconnectCheck("bluetooth")
                        }
                    }
                }
            }
        }

    private val becomingNoisyIntentFilter = IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)
    private val becomingNoisyReceiver: BroadcastReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                    PlaybackDiagnostics.record(
                        event = "BECOMING_NOISY",
                        cause = "system_broadcast",
                        detail = "active=${currentOutputType.name} previous=${previousOutputType.name}",
                    )
                    requestOutputDisconnectCheck("becoming_noisy")
                }
            }
        }

    private var receivedHeadsetConnected = false
    private var headsetReceiverRegistered = false
    private val headsetReceiverIntentFilter = IntentFilter(Intent.ACTION_HEADSET_PLUG)
    private val headsetReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                if (Intent.ACTION_HEADSET_PLUG == intent.action && !isInitialStickyBroadcast) {
                    when (intent.getIntExtra("state", -1)) {
                        0 -> {
                            if (Preferences.isPauseOnDisconnect(false)) {
                                requestOutputDisconnectCheck("headset")
                            }
                        }

                        // Check whether the current song is empty which means the playing queue hasn't restored yet
                        1 -> {
                            val device = OutputDeviceCatalog.wiredHeadsetDevice()
                            resumeAutoplayPolicy.onRouteConnected()
                            if (Preferences.isResumeOnConnect(false) &&
                                Preferences.isOutputDeviceAllowed(device)
                            ) {
                                if (activePlayer.currentMediaItem != null) {
                                    resumeAfterConnect()
                                } else {
                                    receivedHeadsetConnected = true
                                }
                            }
                        }
                    }
                }
            }
        }

    companion object {
        private const val TAG = "PlaybackService"
        private const val PACKAGE_NAME = "com.ssilencce"

        /** Avoids cold-starting the media service when a lightweight player wants to pause it. */
        @Volatile
        var isRunning: Boolean = false
            private set
        private val APP_INTERNAL_COMMANDS =
            setOf(
                Playback.RESTORE_PLAYBACK,
                Playback.CONFIRM_AUDIO_FOCUS,
                Playback.CANCEL_AUDIO_FOCUS,
                Playback.GET_AUDIO_FOCUS_STATE,
                Playback.SWITCH_NAMED_QUEUE,
                Playback.RESHUFFLE_QUEUE,
                Playback.MOVE_QUEUE_BLOCK,
                Playback.SELECT_QUEUE_ITEM,
                Playback.SET_AB_REPEAT,
                Playback.GET_AB_REPEAT,
                Playback.SET_SONG_PLAYBACK_PARAMS,
                Playback.RESET_SONG_PLAYBACK_PARAMS,
                Playback.REFRESH_NOTIFICATION,
                Playback.OPEN_GHOST_SEARCH,
            )

        const val ACTION_TOGGLE_SHUFFLE = "$PACKAGE_NAME.action.ACTION_TOGGLE_SHUFFLE"
        const val ACTION_CYCLE_REPEAT = "$PACKAGE_NAME.action.ACTION_CYCLE_REPEAT"
        const val ACTION_TOGGLE_FAVORITE = "$PACKAGE_NAME.action.ACTION_TOGGLE_FAVORITE"
        const val ACTION_NEXT = "$PACKAGE_NAME.action.ACTION_NEXT"
        const val ACTION_PREVIOUS = "$PACKAGE_NAME.action.ACTION_PREVIOUS"

        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "playing_notification"
        private const val FOREGROUND_SERVICE_TYPE_NAME = "mediaPlayback"
        private const val FOREGROUND_FAILURE_LOG_INTERVAL_MS = 5000L
        private const val MEDIA3_CUSTOM_ACTION = "androidx.media3.session.CUSTOM_NOTIFICATION_ACTION"
        private const val MEDIA3_SELF_START_INTENT_UID_EXTRA = "androidx.media3.session.intent.uid"

        private const val MAX_RETRY_COUNT_AFTER_ERROR = 3
        private const val MAX_OUTGOING_SAVE_ATTEMPTS = 3
        private const val WIDGET_UPDATE_DEBOUNCE = 300L
        private const val REWIND_INSTEAD_PREVIOUS_MILLIS = 5000L

        private const val FOREGROUND_SERVICE_TIMEOUT = (60 * 1000) * 2L
        private const val TIMELINE_SWITCH_FOREGROUND_HOLD_TIMEOUT_MS = 15_000L

        private const val LONG_TRACK_THRESHOLD_MS = 10 * 60 * 1000L
        private const val TRACK_POSITION_TICK_MS = 5000L
        private const val NOTIFICATION_PROGRESS_TICK_MS = 1000L
        private const val UI_NOTIFICATION_CLEANUP_DELAY_MS = 1500L
        private const val TRACK_POSITION_PERSIST_INTERVAL_MS = 15000L
        private const val TRACK_START_TOLERANCE_MS = 5000L
        private const val TRACK_END_TOLERANCE_MS = 5000L
        private const val MAX_REMEMBERED_TRACKS = 500
        private const val MIN_AB_REPEAT_RANGE_MS = 500L
        private const val AB_REPEAT_END_TOLERANCE_MS = 100L
        private const val AB_REPEAT_RESCHEDULE_DELAY_MS = 50L
        private const val MIN_AB_REPEAT_SEEK_INTERVAL_MS = 250L
        private const val PENDING_PAUSE_CAUSE_TTL_MS = 7000L
        private const val MUTE_POLICY_VERIFY_DELAY_MS = 450L
        private const val MUTE_SCREEN_OFF_VERIFY_DELAY_MS = 1200L
        private const val MUTE_SCREEN_OFF_CONFIRMATIONS = 2
        private const val OUTPUT_DISCONNECT_GRACE_MS = 300L
        private const val OUTPUT_DISCONNECT_BLUETOOTH_GRACE_MS = 900L
        private const val OUTPUT_DISCONNECT_ACTIVE_WINDOW_MS = 8000L
    }
}
