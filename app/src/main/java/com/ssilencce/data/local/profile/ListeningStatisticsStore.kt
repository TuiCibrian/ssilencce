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

package com.ssilencce.data.local.profile

import androidx.room.withTransaction
import com.ssilencce.core.SsilencceDatabase

/**
 * Destructive statistics operations requested from the profile customize screen.
 *
 * Only the three listening-statistics tables are touched: play counts (aggregate and time),
 * play events (period statistics and streak days) and history. Playlists, named queues,
 * favorites (which are a user-picked UI state), the profile row, the avatar, the saved resume
 * positions and scrobbling accounts are deliberately left untouched.
 */
class ListeningStatisticsStore(
    private val database: SsilencceDatabase,
) {
    suspend fun clear() {
        database.withTransaction {
            database.playCountDao().clearPlayCount()
            database.playEventDao().clear()
            database.historyDao().clearHistory()
        }
    }
}
