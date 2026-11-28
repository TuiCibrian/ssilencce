package com.ssilencce.ui.screen.library.artists

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.liveData
import androidx.lifecycle.viewModelScope
import com.ssilencce.core.sort.SortField
import com.ssilencce.core.sort.sortedByMediaName
import com.ssilencce.data.local.repository.Repository
import com.ssilencce.data.model.Artist
import com.ssilencce.data.model.network.NetworkFeature
import com.ssilencce.data.remote.lastfm.model.LastFmArtist
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ArtistDetailViewModel(
    application: Application,
    private val repository: Repository,
    private val artistId: Long,
    private val artistName: String?,
    private val composerName: String?,
) : AndroidViewModel(application) {
    private val _artistDetail = MutableLiveData<Artist>()

    fun getArtist() = getArtistDetail().value ?: Artist.empty

    fun getArtistDetail(): LiveData<Artist> = _artistDetail

    fun loadArtistDetail() =
        viewModelScope.launch(Dispatchers.IO) {
            when {
                !composerName.isNullOrEmpty() -> {
                    _artistDetail.postValue(repository.composerByName(composerName))
                }

                !artistName.isNullOrEmpty() -> {
                    _artistDetail.postValue(repository.albumArtistByName(artistName))
                }

                artistId != -1L -> {
                    _artistDetail.postValue(repository.artistById(artistId))
                }

                else -> {
                    _artistDetail.postValue(Artist.empty)
                }
            }
        }

    fun getSimilarArtists(artist: Artist): LiveData<List<Artist>> =
        liveData(Dispatchers.IO) {
            emit(repository.similarAlbumArtists(artist).sortedByMediaName(SortField.AlbumArtist) { it.name })
        }

    fun getArtistBio(
        name: String,
        lang: String?,
        cache: String?,
    ): LiveData<LastFmArtist?> =
        liveData(Dispatchers.IO) {
            if (NetworkFeature.Lastfm.Biographies.isAvailable) {
                emit(repository.artistInfo(name, lang, cache))
            }
        }
}
