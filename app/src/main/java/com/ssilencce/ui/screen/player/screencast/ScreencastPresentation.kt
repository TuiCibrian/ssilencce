package com.ssilencce.ui.screen.player.screencast

import android.app.Presentation
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Display
import android.view.ViewGroup
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.ssilencce.ui.theme.SsilencceTheme
import kotlinx.coroutines.flow.StateFlow

/**
 * External-display Now Playing surface. This is a real [Presentation], so the phone screen is
 * not mirrored; only this window is drawn on the external display.
 *
 * A [Presentation] window does not inherit the Activity's view-tree owners, which makes
 * [ComposeView] fail when it tries to resolve its recomposer. This class therefore owns the
 * lifecycle, saved-state registry and ViewModel store that Compose expects, and tears the
 * composition down when the presentation is dismissed.
 */
class ScreencastPresentation(
    outerContext: Context,
    display: Display,
    private val stateFlow: StateFlow<ScreencastNowPlayingState>,
) : Presentation(outerContext, display),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val viewModelStore: ViewModelStore = ViewModelStore()

    private var composeView: ComposeView? = null
    private var lifecycleInitialized = false
    private var contentDisposed = false

    override val lifecycle: Lifecycle
        get() = lifecycleRegistry

    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    init {
        savedStateRegistryController.performAttach()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedStateRegistryController.performRestore(savedInstanceState)
        val content =
            ComposeView(context).apply {
                setViewTreeLifecycleOwner(this@ScreencastPresentation)
                setViewTreeViewModelStoreOwner(this@ScreencastPresentation)
                setViewTreeSavedStateRegistryOwner(this@ScreencastPresentation)
                setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
                setContent {
                    val state by stateFlow.collectAsState()
                    SsilencceTheme(
                        darkTheme = true,
                        blackTheme = true,
                        dynamicColor = false,
                    ) {
                        ScreencastNowPlayingScreen(state)
                    }
                }
            }
        composeView = content
        setContentView(
            content,
            ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            ),
        )
        lifecycleInitialized = true
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
        window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.BLACK))
            addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        if (lifecycleInitialized) {
            lifecycleRegistry.currentState = Lifecycle.State.RESUMED
        }
        window?.apply {
            setLayout(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            runCatching {
                WindowCompat.setDecorFitsSystemWindows(this, false)
                WindowCompat.getInsetsController(this, decorView).apply {
                    hide(WindowInsetsCompat.Type.systemBars())
                    systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
        }
    }

    override fun onStop() {
        if (lifecycleInitialized && lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.currentState = Lifecycle.State.CREATED
        }
        super.onStop()
        disposeContent()
    }

    override fun dismiss() {
        super.dismiss()
        disposeContent()
    }

    private fun disposeContent() {
        if (contentDisposed) return
        contentDisposed = true
        composeView?.disposeComposition()
        composeView = null
        lifecycleInitialized = false
        if (lifecycleRegistry.currentState != Lifecycle.State.INITIALIZED) {
            lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        }
        viewModelStore.clear()
    }
}
