package com.ssilencce.coil.fetcher

import android.content.SharedPreferences
import android.util.Log
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import coil3.size.isOriginal
import coil3.size.pxOrElse
import com.kyant.taglib.TagLib
import com.ssilencce.coil.HIGH_RES_COVER_REQUEST_PX
import com.ssilencce.coil.model.AudioCover
import com.ssilencce.coil.util.AudioCoverUtils
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.model.network.NetworkFeature
import com.ssilencce.extensions.media.asAlbumCoverUri
import com.ssilencce.extensions.media.isArtistNameUnknown
import com.ssilencce.util.DISABLE_ALBUM_ART
import com.ssilencce.util.ImageSize
import com.ssilencce.util.PREFERRED_IMAGE_SIZE
import com.ssilencce.util.Preferences.requireString
import okio.buffer
import okio.source
import java.io.InputStream

class AudioCoverFetcher(
    private val loader: ImageLoader,
    private val options: Options,
    private val repository: Repository,
    private val cover: AudioCover,
    private val imageSize: String,
    private val artworkEnabled: Boolean,
) : Fetcher {
    private val contentResolver get() = options.context.contentResolver

    override suspend fun fetch(): FetchResult? {
        if (!artworkEnabled) return null
        val requestedSidePx = requestedSidePx()
        val stream = openLocalCover(requestedSidePx)
        if (stream == null &&
            !cover.artistName.isArtistNameUnknown() &&
            NetworkFeature.Images.Albums.isEnabled
        ) {
            // Large requests (Now Playing, lock screen, detail headers, notifications) must not
            // be served the preference's small thumbnail URL; ask Deezer for its largest cover.
            val imageSize =
                if (requestedSidePx >= HIGH_RES_COVER_REQUEST_PX) ImageSize.LARGE else this.imageSize
            val imageUrl =
                if (cover.isAlbum) {
                    repository.deezerAlbum(cover.artistName, cover.albumName)?.getBestImage(cover.albumName, imageSize)
                        ?: repository.deezerTrack(cover.artistName, cover.title)?.getBestImage(imageSize)
                } else {
                    repository.deezerTrack(cover.artistName, cover.title)?.getBestImage(imageSize)
                }
            if (imageUrl != null) {
                val data = loader.components.map(imageUrl, options)
                val output = loader.components.newFetcher(data, options, loader)
                val (fetcher) = checkNotNull(output) { "no supported fetcher for $imageUrl" }
                return fetcher.fetch()
            }
        }

        if (stream == null) return null
        return SourceFetchResult(
            source =
                ImageSource(
                    source = stream.source().buffer(),
                    fileSystem = options.fileSystem,
                    metadata = null,
                ),
            mimeType = null,
            dataSource = DataSource.DISK,
        )
    }

    /**
     * Requested decode size in pixels. Original/undefined requests are treated as large so they
     * still resolve the full embedded picture (or configured folder cover), never a MediaStore
     * thumbnail.
     */
    private fun requestedSidePx(): Int {
        val size = options.size
        if (size.isOriginal) return Int.MAX_VALUE
        val width = size.width.pxOrElse { 0 }
        val height = size.height.pxOrElse { 0 }
        if (width <= 0 && height <= 0) return Int.MAX_VALUE
        return maxOf(width, height)
    }

    /**
     * Each local source fails in isolation: a broken embedded tag must not abort the request
     * before the folder/MediaStore source (or the online lookup) is tried, and a cover that
     * appears later must be loadable on the next attempt instead of pinned as an error.
     */
    private fun openLocalCover(requestedSidePx: Int): InputStream? =
        if (requestedSidePx >= HIGH_RES_COVER_REQUEST_PX) {
            openFullResolutionLocalCover()
        } else if (cover.isIgnoreMediaStore) {
            openFolderCover() ?: openEmbeddedCover()
        } else {
            openMediaStoreCover()
        }

    /**
     * Large surfaces need the full embedded APIC (or the folder cover when "Use folder images"
     * is configured). MediaStore's audio/albumart URI may be a downscaled thumbnail, so it is
     * only a fallback when MediaStore covers are not ignored.
     */
    private fun openFullResolutionLocalCover(): InputStream? {
        if (cover.isUseFolderArt) {
            openFolderCover()?.let { return it }
        }
        openEmbeddedCover()?.let { return it }
        if (!cover.isIgnoreMediaStore) {
            openMediaStoreCover()?.let { return it }
        }
        return null
    }

    private fun openFolderCover(): InputStream? =
        try {
            AudioCoverUtils.fallback(cover.path, cover.isUseFolderArt)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to read folder art for ${cover.path}", e)
            null
        }

    private fun openEmbeddedCover(): InputStream? =
        try {
            contentResolver.openFileDescriptor(cover.uri, "r")?.use { fd ->
                TagLib.getFrontCover(fd.dup().detachFd())?.data?.inputStream()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Unable to read embedded art for ${cover.path}", e)
            null
        }

    private fun openMediaStoreCover(): InputStream? =
        try {
            contentResolver.openInputStream(cover.albumId.asAlbumCoverUri())
        } catch (e: Exception) {
            Log.e(TAG, "Unable to read MediaStore art for ${cover.path}", e)
            null
        }

    class Factory(
        private val preferences: SharedPreferences,
        private val repository: Repository,
    ) : Fetcher.Factory<AudioCover> {
        override fun create(
            data: AudioCover,
            options: Options,
            imageLoader: ImageLoader,
        ): Fetcher =
            AudioCoverFetcher(
                loader = imageLoader,
                options = options,
                repository = repository,
                cover = data,
                imageSize = preferences.requireString(PREFERRED_IMAGE_SIZE, ImageSize.MEDIUM),
                artworkEnabled = !preferences.getBoolean(DISABLE_ALBUM_ART, false),
            )
    }

    private companion object {
        const val TAG = "AudioCoverFetcher"
    }
}
