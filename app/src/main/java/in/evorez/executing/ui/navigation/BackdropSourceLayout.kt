package `in`.evorez.executing.ui.navigation

import android.content.Context
import android.graphics.Canvas
import android.graphics.RecordingCanvas
import android.graphics.RenderNode
import android.os.Build
import android.util.AttributeSet
import android.view.View
import android.widget.FrameLayout
import androidx.annotation.RequiresApi
import java.util.WeakHashMap

class BackdropSourceLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    @RequiresApi(Build.VERSION_CODES.S)
    private class Api31NodeHolder {
        val node = RenderNode("BackdropSource")
        var isRecording = false
    }

    private val api31Holder: Api31NodeHolder? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Api31NodeHolder() else null

    private val observers = WeakHashMap<LiquidGlassView, Boolean>()

    fun registerObserver(view: LiquidGlassView) {
        observers[view] = true
    }

    fun unregisterObserver(view: LiquidGlassView) {
        observers.remove(view)
    }

    @RequiresApi(Build.VERSION_CODES.S)
    internal fun getRenderNode(): RenderNode? {
        val holder = api31Holder ?: return null
        return if (holder.isRecording) null else holder.node
    }

    override fun dispatchDraw(canvas: Canvas) {
        val holder = api31Holder
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            holder != null &&
            !holder.isRecording &&
            canvas.isHardwareAccelerated &&
            width > 0 && height > 0 &&
            hasActiveObserver()
        ) {
            var recorded = false
            try {
                holder.node.setPosition(0, 0, width, height)
                val rec: RecordingCanvas = holder.node.beginRecording()
                holder.isRecording = true
                try {
                    super.dispatchDraw(rec)
                    recorded = true
                } finally {
                    holder.isRecording = false
                    holder.node.endRecording()
                }
            } catch (_: Throwable) {
                recorded = false
            }
            if (recorded && holder.node.hasDisplayList()) {
                markObserversDirtyOnly()
                canvas.drawRenderNode(holder.node)
            } else {
                super.dispatchDraw(canvas)
            }
        } else {
            super.dispatchDraw(canvas)
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        notifyObserversBackdropDirty()
    }

    override fun onDescendantInvalidated(child: View, descendant: View) {
        super.onDescendantInvalidated(child, descendant)
        notifyObserversBackdropDirty()
    }

    private fun notifyObserversBackdropDirty() {
        for (obs in observers.keys) {
            if (obs.isAttachedToWindow && obs.isShown && obs.isActiveBlur()) {
                obs.onBackdropInvalidated()
            }
        }
    }

    private fun markObserversDirtyOnly() {
        for (obs in observers.keys) {
            if (obs.isAttachedToWindow && obs.isShown && obs.isActiveBlur()) {
                obs.markBackdropDirty()
            }
        }
    }

    private fun hasActiveObserver(): Boolean {
        for (obs in observers.keys) {
            if (obs.isAttachedToWindow && obs.isShown && obs.isActiveBlur()) return true
        }
        return false
    }
}
