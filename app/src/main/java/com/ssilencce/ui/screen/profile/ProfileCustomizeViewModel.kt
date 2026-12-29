/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.ui.screen.profile

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssilencce.R
import com.ssilencce.core.sort.SongPlayStatisticsCache
import com.ssilencce.data.local.profile.ListeningStatisticsStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ProfileCustomizeViewModel(
    private val statisticsStore: ListeningStatisticsStore,
) : ViewModel() {
    private val _messages = Channel<Int>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    private var clearing = false

    /** Deletes play counts, play events and history. Other profile data is untouched. */
    fun clearStatistics() {
        if (clearing) return
        clearing = true
        viewModelScope.launch {
            val cleared =
                try {
                    withContext(Dispatchers.IO) { statisticsStore.clear() }
                    true
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    Log.e(TAG, "Could not clear the listening statistics", error)
                    false
                }
            clearing = false
            if (cleared) {
                SongPlayStatisticsCache.invalidate()
                _messages.send(R.string.profile_statistics_cleared)
            } else {
                _messages.send(R.string.profile_statistics_clear_failed)
            }
        }
    }

    companion object {
        private const val TAG = "ProfileCustomizeVM"
    }
}
