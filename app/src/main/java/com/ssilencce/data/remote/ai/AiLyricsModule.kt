/*
 * Copyright (c) 2026 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without
 * even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program.
 * If not, see <http://www.gnu.org/licenses/>.
 */

package com.ssilencce.data.remote.ai

import com.ssilencce.data.local.lyrics.ai.AiCredentialStore
import com.ssilencce.data.local.lyrics.ai.AiLyricsSettingsStore
import com.ssilencce.data.local.lyrics.ai.AiLyricsTranscriptionManager
import com.ssilencce.data.local.lyrics.ai.AudioUploadPreparer
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

/** Koin bindings for the cloud AI lyrics foundation (all flavors). */
val aiLyricsKoinModule =
    module {
        single {
            AiCredentialStore(context = androidContext())
        }
        single {
            AiLyricsSettingsStore(preferences = get())
        }
        single {
            AiHttpClient()
        }
        single {
            AudioUploadPreparer(context = androidContext())
        }
        single {
            TranscriptionClient(
                context = androidContext(),
                httpClient = get(),
                settingsStore = get(),
                credentialStore = get(),
                uploadPreparer = get(),
            )
        }
        single {
            CorrectionClient(
                context = androidContext(),
                httpClient = get(),
                settingsStore = get(),
                credentialStore = get(),
            )
        }
        single {
            AiConnectionTester(
                context = androidContext(),
                httpClient = get(),
                credentialStore = get(),
            )
        }
        single {
            AiLyricsTranscriptionManager(
                context = androidContext(),
                settingsStore = get(),
                credentialStore = get(),
                transcriptionClient = get(),
                correctionClient = get(),
                repository = get(),
                extraTagsIndex = get(),
                preferences = get(),
            )
        }
    }
