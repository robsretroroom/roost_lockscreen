package app.hearth.roost

import android.graphics.PixelFormat
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/**
 * The lockscreen's picture once more, over everything. Android has no way to switch the Home button off, so with a combination Home still brings the
 * launcher to the front for a moment, but behind this. It takes no press and no touch: those go to the lockscreen's own window under it.
 * It belongs to Roost's process and goes with it, and it is only there while the watcher runs, which ends a Roost that hangs.
 */
class Curtain(private val app: RoostApp) {
    private class Life : SavedStateRegistryOwner, ViewModelStoreOwner {
        private val saved = SavedStateRegistryController.create(this); override val lifecycle = LifecycleRegistry(this); override val viewModelStore = ViewModelStore(); override val savedStateRegistry get() = saved.savedStateRegistry
        fun on() { saved.performRestore(null); lifecycle.currentState = Lifecycle.State.RESUMED }
        fun off() { lifecycle.currentState = Lifecycle.State.DESTROYED; viewModelStore.clear() }
    }
    private val windows = app.getSystemService(WindowManager::class.java); private var view: View? = null; private var life: Life? = null
    val up get() = view != null

    fun raise(content: @Composable () -> Unit) {
        lower(); val l = Life().apply { on() }
        val v = ComposeView(app).apply { setViewTreeLifecycleOwner(l); setViewTreeSavedStateRegistryOwner(l); setViewTreeViewModelStoreOwner(l); setContent(content) }
        if (runCatching { windows.addView(v, params()) }.isSuccess) { view = v; life = l } else l.off()
    }
    fun lower() { view?.let { runCatching { windows.removeViewImmediate(it) } }; view = null; life?.off(); life = null }

    companion object {
        /** A sheet over the whole screen that takes nothing. */
        fun params() = WindowManager.LayoutParams(-1, -1, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.OPAQUE)
            .apply { layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS; title = "RoostCurtain" }
    }
}
