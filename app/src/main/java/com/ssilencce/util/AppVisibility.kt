/*
 * Copyright (c) 2026 Christians Martínez Alvarado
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

package com.ssilencce.util

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.util.Collections
import java.util.WeakHashMap
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Tracks whether at least one app activity is started. Used by playback policies that must
 * distinguish "the user is looking at the app" from "the app is in the background", such as the
 * sleep timer's foreground-only stop option.
 *
 * Activities that are part of the background playback experience instead of the in-app content
 * (the lock-screen player shown over the keyguard) can opt out with [excludeActivity]. They still
 * count for [isUiVisible] but not for [isAppContentVisible], which drives media-notification
 * visibility so the foreground notification survives screen-off playback.
 *
 * Callbacks are delivered on the main thread; the flags are volatile so background services can
 * read them without synchronizing.
 */
object AppVisibility : Application.ActivityLifecycleCallbacks {
    private val startedActivities = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())
    private val excludedActivities = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())
    private val listeners = CopyOnWriteArraySet<(Boolean) -> Unit>()

    /** Whether any app activity is started, including background-playback overlays. */
    @Volatile
    var isUiVisible: Boolean = false
        private set

    /**
     * Whether any started activity represents in-app content (excludes activities that opted out
     * via [excludeActivity]).
     */
    @Volatile
    var isAppContentVisible: Boolean = false
        private set

    fun register(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
    }

    /**
     * Excludes [activity] from [isAppContentVisible], e.g. an overlay player that keeps running
     * over the keyguard while playback should stay in the foreground. The exclusion is dropped
     * when the activity is destroyed.
     */
    fun excludeActivity(activity: Activity) {
        excludedActivities.add(activity)
        updateVisibility()
    }

    /**
     * Listens for [isAppContentVisible] changes so services can keep the media notification in
     * sync without polling.
     */
    fun addListener(listener: (Boolean) -> Unit) {
        listeners.add(listener)
    }

    fun removeListener(listener: (Boolean) -> Unit) {
        listeners.remove(listener)
    }

    override fun onActivityStarted(activity: Activity) {
        startedActivities.add(activity)
        updateVisibility()
    }

    override fun onActivityStopped(activity: Activity) {
        startedActivities.remove(activity)
        updateVisibility()
    }

    override fun onActivityDestroyed(activity: Activity) {
        startedActivities.remove(activity)
        excludedActivities.remove(activity)
        updateVisibility()
    }

    override fun onActivityCreated(
        activity: Activity,
        savedInstanceState: Bundle?,
    ) = Unit

    override fun onActivityResumed(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(
        activity: Activity,
        outState: Bundle,
    ) = Unit

    private fun updateVisibility() {
        val anyStarted = startedActivities.isNotEmpty()
        val appContentStarted = startedActivities.any { it !in excludedActivities }
        if (anyStarted != isUiVisible) {
            isUiVisible = anyStarted
        }
        if (appContentStarted == isAppContentVisible) return
        isAppContentVisible = appContentStarted
        listeners.forEach { listener -> listener(appContentStarted) }
    }
}
