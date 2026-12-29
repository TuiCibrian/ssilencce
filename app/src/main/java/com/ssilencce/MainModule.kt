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

package com.ssilencce

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.preference.PreferenceManager
import androidx.room.Room
import com.ssilencce.coil.CustomArtistImageManager
import com.ssilencce.coil.CustomPlaylistImageManager
import com.ssilencce.core.SsilencceDatabase
import com.ssilencce.core.audio.AudioOutputObserver
import com.ssilencce.core.screencast.ScreencastDisplayStateHolder
import com.ssilencce.data.download.DeezerMusicCatalog
import com.ssilencce.data.download.DownloadLyricsResolver
import com.ssilencce.data.download.DownloadTagWriter
import com.ssilencce.data.download.Id3DownloadTagWriter
import com.ssilencce.data.download.MusicCatalog
import com.ssilencce.data.download.OnlineDownloadLyricsResolver
import com.ssilencce.data.download.downloadsKoinModule
import com.ssilencce.data.local.EditTarget
import com.ssilencce.data.local.MediaStoreWriter
import com.ssilencce.data.local.audio.clip.AudioClipExporter
import com.ssilencce.data.local.audio.clip.RingtoneClipStore
import com.ssilencce.data.local.edits.EditMediaExporter
import com.ssilencce.data.local.edits.ImageEditStore
import com.ssilencce.data.local.lyrics.LyricsTranslationStore
import com.ssilencce.data.local.notes.SongNotesRepository
import com.ssilencce.data.local.profile.ListeningInsightsStore
import com.ssilencce.data.local.profile.ListeningStatisticsStore
import com.ssilencce.data.local.profile.UserProfileStore
import com.ssilencce.data.local.replaygain.ReplayGainDecoder
import com.ssilencce.data.local.replaygain.ReplayGainScanner
import com.ssilencce.data.local.replaygain.ReplayGainTagWriter
import com.ssilencce.data.local.repository.AlbumRepository
import com.ssilencce.data.local.repository.ArtistRepository
import com.ssilencce.data.local.repository.GenreRepository
import com.ssilencce.data.local.repository.LyricsRepository
import com.ssilencce.data.local.repository.NamedQueueOrderStore
import com.ssilencce.data.local.repository.NamedQueueRepository
import com.ssilencce.data.local.repository.NetworkRepository
import com.ssilencce.data.local.repository.NetworkRepositoryImpl
import com.ssilencce.data.local.repository.PlayAgainStore
import com.ssilencce.data.local.repository.PlaylistQueueSync
import com.ssilencce.data.local.repository.PlaylistRepository
import com.ssilencce.data.local.repository.QueueSourceStore
import com.ssilencce.data.local.repository.RealAlbumRepository
import com.ssilencce.data.local.repository.RealArtistRepository
import com.ssilencce.data.local.repository.RealGenreRepository
import com.ssilencce.data.local.repository.RealLyricsRepository
import com.ssilencce.data.local.repository.RealPlaylistRepository
import com.ssilencce.data.local.repository.RealRepository
import com.ssilencce.data.local.repository.RealSearchRepository
import com.ssilencce.data.local.repository.RealSmartRepository
import com.ssilencce.data.local.repository.RealSongRepository
import com.ssilencce.data.local.repository.RealSpecialRepository
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.local.repository.SearchRepository
import com.ssilencce.data.local.repository.SmartRepository
import com.ssilencce.data.local.repository.SongRepository
import com.ssilencce.data.local.repository.SpecialRepository
import com.ssilencce.data.local.tags.ExtraTagsIndex
import com.ssilencce.data.local.translation.LyricsTranslationEngine
import com.ssilencce.data.local.translation.LyricsTranslationEngineProvider
import com.ssilencce.data.model.Genre
import com.ssilencce.data.model.Song
import com.ssilencce.data.remote.ai.aiLyricsKoinModule
import com.ssilencce.data.remote.deezer.DeezerService
import com.ssilencce.data.remote.github.GitHubService
import com.ssilencce.data.remote.jsonHttpClient
import com.ssilencce.data.remote.lastfm.LastFmService
import com.ssilencce.data.remote.listenbrainz.ListenBrainzService
import com.ssilencce.data.remote.lyrics.LyricsDownloadService
import com.ssilencce.data.remote.musicbrainz.MusicBrainzService
import com.ssilencce.data.remote.provideOkHttp
import com.ssilencce.playback.LegacyPlayingQueueMigration
import com.ssilencce.playback.PersistentStorage
import com.ssilencce.playback.SleepTimer
import com.ssilencce.playback.cast.CastPcmTapAudioProcessor
import com.ssilencce.playback.cast.CastSinkMuteAudioProcessor
import com.ssilencce.playback.effects.ReverbController
import com.ssilencce.playback.equalizer.EqualizerManager
import com.ssilencce.playback.processor.BalanceAudioProcessor
import com.ssilencce.playback.processor.MonoAudioProcessor
import com.ssilencce.playback.processor.ReplayGainAudioProcessor
import com.ssilencce.ui.screen.audiocutter.AudioCutterViewModel
import com.ssilencce.ui.screen.download.DownloadsViewModel
import com.ssilencce.ui.screen.edits.ImageEditorViewModel
import com.ssilencce.ui.screen.equalizer.EqualizerViewModel
import com.ssilencce.ui.screen.ghost.GhostSearchViewModel
import com.ssilencce.ui.screen.info.InfoViewModel
import com.ssilencce.ui.screen.library.LibraryViewModel
import com.ssilencce.ui.screen.library.albums.AlbumDetailViewModel
import com.ssilencce.ui.screen.library.artists.ArtistDetailViewModel
import com.ssilencce.ui.screen.library.folders.FolderDetailViewModel
import com.ssilencce.ui.screen.library.genres.GenreDetailViewModel
import com.ssilencce.ui.screen.library.playlists.PlaylistDetailViewModel
import com.ssilencce.ui.screen.library.search.SearchViewModel
import com.ssilencce.ui.screen.library.years.YearDetailViewModel
import com.ssilencce.ui.screen.lyrics.LyricsViewModel
import com.ssilencce.ui.screen.miniplayer.MiniPlayerRequest
import com.ssilencce.ui.screen.miniplayer.MiniPlayerViewModel
import com.ssilencce.ui.screen.notes.SongNotesViewModel
import com.ssilencce.ui.screen.player.PlayerViewModel
import com.ssilencce.ui.screen.player.screencast.ScreencastManager
import com.ssilencce.ui.screen.profile.ProfileCustomizeViewModel
import com.ssilencce.ui.screen.profile.ProfileHeaderViewModel
import com.ssilencce.ui.screen.profile.ProfileViewModel
import com.ssilencce.ui.screen.replaygain.ReplayGainScanViewModel
import com.ssilencce.ui.screen.setup.SetupWizardViewModel
import com.ssilencce.ui.screen.sleeptimer.SleepTimerViewModel
import com.ssilencce.ui.screen.tageditor.BatchTagEditorViewModel
import com.ssilencce.ui.screen.tageditor.TagEditorViewModel
import com.ssilencce.ui.screen.tags.TagsViewModel
import com.ssilencce.ui.screen.update.UpdateViewModel
import org.koin.android.ext.koin.androidApplication
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.bind
import org.koin.dsl.module

val networkModule =
    module {
        factory {
            jsonHttpClient(okHttpClient = get())
        }
        factory {
            provideOkHttp(context = get())
        }
        single {
            GitHubService(context = androidContext(), client = get())
        }
        single {
            DeezerService(client = get())
        }
        single<MusicCatalog> {
            DeezerMusicCatalog(client = get(), context = androidContext())
        }
        single {
            LastFmService(client = get())
        }
        single {
            ListenBrainzService(client = get())
        }
        single {
            MusicBrainzService(client = get())
        }
        single {
            LyricsDownloadService(client = get())
        }
    }

private val mainModule =
    module {
        single {
            androidContext().contentResolver
        }
        single {
            PreferenceManager.getDefaultSharedPreferences(androidContext())
        }
        single {
            SleepTimer(context = androidContext())
        }
        single {
            BalanceAudioProcessor()
        }
        single {
            ReplayGainAudioProcessor()
        }
        single {
            MonoAudioProcessor()
        }
        single {
            CastPcmTapAudioProcessor()
        }
        single {
            CastSinkMuteAudioProcessor()
        }
        single {
            ReverbController()
        }
        single {
            ScreencastDisplayStateHolder()
        }
        single {
            EqualizerManager(
                context = androidContext(),
                balanceProcessor = get(),
                replayGainProcessor = get(),
                monoProcessor = get(),
                reverbController = get(),
                audioOutputObserver = get(),
                screencastDisplayState = get(),
            )
        }
        single {
            MediaStoreWriter(context = androidContext(), contentResolver = get())
        }
        single {
            ReplayGainDecoder(context = androidContext())
        }
        single {
            ReplayGainTagWriter(contentResolver = get(), tempDir = androidContext().noBackupFilesDir.resolve("replaygain-wav-backup"))
        }
        single {
            ReplayGainScanner(
                repository = get(),
                decoder = get(),
                tagWriter = get(),
            )
        }
        single {
            CustomArtistImageManager(context = androidContext())
        }
        single {
            CustomPlaylistImageManager(context = androidContext())
        }
        single {
            AudioOutputObserver(context = androidContext())
        }
        single {
            AudioClipExporter(context = androidContext())
        }
        single {
            RingtoneClipStore(context = androidContext(), exporter = get())
        }
    }

private val roomModule =
    module {
        single {
            Room
                .databaseBuilder(androidContext(), SsilencceDatabase::class.java, "music_database.db")
                .addMigrations(
                    SsilencceDatabase.MIGRATION_1_2,
                    SsilencceDatabase.MIGRATION_2_3,
                    SsilencceDatabase.MIGRATION_3_4,
                    SsilencceDatabase.MIGRATION_4_5,
                    SsilencceDatabase.MIGRATION_5_6,
                    SsilencceDatabase.MIGRATION_6_7,
                    SsilencceDatabase.MIGRATION_7_8,
                    SsilencceDatabase.MIGRATION_8_9,
                    SsilencceDatabase.MIGRATION_9_10,
                    SsilencceDatabase.MIGRATION_10_11,
                    SsilencceDatabase.MIGRATION_11_12,
                ).build()
        }

        factory {
            get<SsilencceDatabase>().playlistDao()
        }

        factory {
            get<SsilencceDatabase>().playCountDao()
        }

        factory {
            get<SsilencceDatabase>().historyDao()
        }

        factory {
            get<SsilencceDatabase>().queueDao()
        }

        factory {
            get<SsilencceDatabase>().inclExclDao()
        }

        factory {
            get<SsilencceDatabase>().lyricsDao()
        }

        factory {
            get<SsilencceDatabase>().playEventDao()
        }

        factory {
            get<SsilencceDatabase>().trackPositionDao()
        }

        factory {
            get<SsilencceDatabase>().namedQueueDao()
        }

        factory {
            get<SsilencceDatabase>().songPlaybackParamDao()
        }

        factory {
            get<SsilencceDatabase>().songAppearanceDao()
        }

        factory {
            get<SsilencceDatabase>().userProfileDao()
        }

        factory {
            get<SsilencceDatabase>().downloadJobDao()
        }

        factory {
            get<SsilencceDatabase>().downloadLyricsStatusDao()
        }
    }

@OptIn(UnstableApi::class)
private fun legacyPlayingQueuePreferences(context: Context): SharedPreferences = context.getSharedPreferences(PersistentStorage.PREFERENCE_NAME, Context.MODE_PRIVATE)

private val dataModule =
    module {
        single {
            RealRepository(
                context = androidContext(),
                songRepository = get(),
                albumRepository = get(),
                artistRepository = get(),
                genreRepository = get(),
                smartRepository = get(),
                specialRepository = get(),
                playlistRepository = get(),
                searchRepository = get(),
                networkRepository = get(),
            )
        } bind Repository::class

        single {
            NamedQueueOrderStore(preferences = get())
        }

        single {
            NamedQueueRepository(dao = get(), database = get(), orderStore = get())
        }

        single {
            QueueSourceStore(preferences = get())
        }

        single {
            PlayAgainStore(preferences = get())
        }

        single {
            LegacyPlayingQueueMigration(
                queueDao = get(),
                namedQueueDao = get(),
                preferences = get(),
                playbackPreferences = legacyPlayingQueuePreferences(androidContext()),
                recoveredQueueName = androidContext().getString(R.string.queue_source_recovered),
            )
        }

        single {
            PlaylistQueueSync(
                namedQueueRepository = get(),
                queueSourceStore = get(),
                playAgainStore = get(),
                preferences = get(),
            )
        }

        single {
            SongNotesRepository(context = androidContext())
        }

        single {
            ImageEditStore(context = androidContext())
        }

        single {
            EditMediaExporter(context = androidContext(), audioClipExporter = get())
        }

        single {
            UserProfileStore(context = androidContext(), dao = get())
        }

        single {
            LyricsTranslationStore(context = androidContext())
        }

        single {
            ExtraTagsIndex(
                context = androidContext(),
                repository = lazy { get<Repository>() },
            )
        }

        single<LyricsTranslationEngine> {
            LyricsTranslationEngineProvider.get(androidContext())
        }

        single {
            Id3DownloadTagWriter(client = get())
        } bind DownloadTagWriter::class

        single {
            OnlineDownloadLyricsResolver(client = get())
        } bind DownloadLyricsResolver::class

        single {
            ListeningStatisticsStore(database = get())
        }

        single {
            ListeningInsightsStore(playEventDao = get(), playCountDao = get())
        }

        single {
            RealSongRepository(context = get(), inclExclDao = get(), extraTagsIndex = get())
        } bind SongRepository::class

        single {
            RealAlbumRepository(songRepository = get())
        } bind AlbumRepository::class

        single {
            RealArtistRepository(songRepository = get(), albumRepository = get())
        } bind ArtistRepository::class

        single {
            RealPlaylistRepository(
                context = androidContext(),
                songRepository = get(),
                playlistDao = get(),
                database = get(),
                playlistQueueSync = get(),
            )
        } bind PlaylistRepository::class

        single {
            RealGenreRepository(contentResolver = get(), songRepository = get())
        } bind GenreRepository::class

        single {
            RealSearchRepository(
                albumRepository = get(),
                songRepository = get(),
                artistRepository = get(),
                playlistRepository = get(),
                genreRepository = get(),
                specialRepository = get(),
            )
        } bind SearchRepository::class

        single {
            RealSmartRepository(
                context = androidContext(),
                songRepository = get(),
                albumRepository = get(),
                artistRepository = get(),
                historyDao = get(),
                playCountDao = get(),
                playEventDao = get(),
            )
        } bind SmartRepository::class

        single {
            RealSpecialRepository(songRepository = get(), inclExclDao = get())
        } bind SpecialRepository::class

        single {
            RealLyricsRepository(
                context = androidContext(),
                preferences = get(),
                lyricsDownloadService = get(),
                lyricsDao = get(),
            )
        } bind LyricsRepository::class

        single {
            ScreencastManager(
                context = androidContext(),
                repository = get(),
                lyricsRepository = get(),
                displayState = get(),
            )
        }

        single {
            NetworkRepositoryImpl(
                context = androidContext(),
                preferences = get(),
                lastFmService = get(),
                listenBrainzService = get(),
                deezerService = get(),
                musicBrainzService = get(),
            )
        } bind NetworkRepository::class
    }

private val viewModule =
    module {
        viewModel {
            LibraryViewModel(repository = get(), inclExclDao = get(), customPlaylistImageManager = get(), playlistQueueSync = get())
        }

        viewModel {
            ProfileViewModel(
                context = androidContext(),
                repository = get(),
                userProfileStore = get(),
                playCountDao = get(),
                playEventDao = get(),
                insightsStore = get(),
                customArtistImageManager = get(),
            )
        }

        viewModel {
            ProfileHeaderViewModel(
                userProfileStore = get(),
                playCountDao = get(),
                playEventDao = get(),
            )
        }

        viewModel {
            ProfileCustomizeViewModel(
                statisticsStore = get(),
            )
        }

        viewModel {
            PlayerViewModel(
                context = androidContext(),
                preferences = get(),
                repository = get(),
                namedQueueRepository = get(),
                queueSourceStore = get(),
                playAgainStore = get(),
                songPlaybackParamDao = get(),
                songAppearanceDao = get(),
            )
        }

        viewModel { (request: MiniPlayerRequest) ->
            MiniPlayerViewModel(
                context = androidApplication(),
                repository = get(),
                initialRequest = request,
            )
        }

        viewModel {
            EqualizerViewModel(
                contentResolver = get(),
                equalizerManager = get(),
                audioOutputObserver = get(),
                mediaStoreWriter = get(),
            )
        }

        viewModel {
            SleepTimerViewModel(
                application = androidApplication(),
                sleepTimer = get(),
            )
        }

        viewModel {
            ReplayGainScanViewModel(
                repository = get(),
                scanner = get(),
            )
        }

        viewModel {
            SetupWizardViewModel(
                application = androidApplication(),
                repository = get(),
                inclExclDao = get(),
                userProfileStore = get(),
            )
        }

        viewModel { (songId: Long) ->
            AudioCutterViewModel(
                repository = get(),
                exporter = get(),
                ringtoneStore = get(),
                contentResolver = get(),
                songId = songId,
            )
        }

        viewModel { (albumId: Long) ->
            AlbumDetailViewModel(
                application = androidApplication(),
                repository = get(),
                albumId = albumId,
            )
        }

        viewModel { (artistId: Long, artistName: String?, composerName: String?) ->
            ArtistDetailViewModel(
                application = androidApplication(),
                repository = get(),
                artistId = artistId,
                artistName = artistName,
                composerName = composerName,
            )
        }

        viewModel { (playlistId: Long) ->
            PlaylistDetailViewModel(playlistRepository = get(), playlistId = playlistId)
        }

        viewModel { (genre: Genre) ->
            GenreDetailViewModel(repository = get(), genre = genre)
        }

        viewModel { (year: Int) ->
            YearDetailViewModel(repository = get(), year = year)
        }

        viewModel { (path: String) ->
            FolderDetailViewModel(repository = get(), folderPath = path)
        }

        viewModel {
            SearchViewModel(repository = get())
        }

        viewModel {
            GhostSearchViewModel(songRepository = get())
        }

        viewModel {
            TagsViewModel(extraTagsIndex = get())
        }

        viewModel { (target: EditTarget) ->
            TagEditorViewModel(
                repository = get(),
                customArtistImageManager = get(),
                target = target,
                extraTagsIndex = get(),
            )
        }

        viewModel { (songIds: List<Long>) ->
            BatchTagEditorViewModel(
                repository = get(),
                songIds = songIds,
                extraTagsIndex = get(),
            )
        }

        viewModel {
            LyricsViewModel(
                application = androidApplication(),
                preferences = get(),
                repository = get(),
                userProfileStore = get(),
                translationStore = get(),
                translationEngine = get(),
                aiTranscriptionManager = get(),
            )
        }

        viewModel { parameters ->
            ImageEditorViewModel(
                context = androidContext(),
                store = get(),
                song = parameters.get(),
                allLyricLines = parameters.get(),
                initialSelectedLines = parameters.get(),
                initialEdit = parameters.getOrNull(),
                lineStartTimes = parameters.getOrNull(),
                mediaExporter = get(),
            )
        }

        viewModel { (song: Song) ->
            SongNotesViewModel(repository = get(), song = song)
        }

        viewModel {
            InfoViewModel(repository = get())
        }

        viewModel {
            UpdateViewModel(updateService = get())
        }

        viewModel {
            DownloadsViewModel(
                context = androidContext(),
                downloadManager = get(),
                youTubeMatcher = get(),
                songRepository = get(),
            )
        }
    }

val appModules = listOf(networkModule, mainModule, roomModule, dataModule, viewModule, downloadsKoinModule(), aiLyricsKoinModule)
