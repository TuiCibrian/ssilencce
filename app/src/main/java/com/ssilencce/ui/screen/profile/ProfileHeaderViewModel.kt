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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssilencce.data.local.profile.UserProfileStore
import com.ssilencce.data.local.room.PlayCountDao
import com.ssilencce.data.local.room.PlayEventDao
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lightweight profile summary used by entry points that only need the identity and the listening
 * totals (Settings card and Aurora drawer header). It avoids loading the profile screen's favorite
 * cards and top lists.
 */
class ProfileHeaderViewModel(
    private val userProfileStore: UserProfileStore,
    private val playCountDao: PlayCountDao,
    private val playEventDao: PlayEventDao,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileHeaderSummary())
    val state = _state.asStateFlow()

    private var job: Job? = null

    /** Reloads after the profile or the statistics may have changed. */
    fun refresh() {
        job?.cancel()
        job =
            viewModelScope.launch {
                val summary =
                    try {
                        withContext(Dispatchers.IO) {
                            ProfileHeaderSummary(
                                profile = userProfileStore.profile(),
                                totalListeningTimeMs = playCountDao.totalListeningTime(),
                                currentStreakDays = ProfileStatistics.currentStreak(playEventDao.playedDays()),
                                loaded = true,
                            )
                        }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (_: Exception) {
                        null
                    }
                if (summary != null) {
                    _state.value = summary
                }
            }
    }
}
