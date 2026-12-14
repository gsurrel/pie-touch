package org.surrel.pie

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.graphics.PixelFormat
import android.graphics.Point
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

/**
 * Shows a thin touch strip on the right screen edge. Touching it opens the
 * pie; the finger stays down, slides onto a slice, and releasing runs it.
 * Touch events stay with the strip window for the whole gesture, so the
 * pie window itself is not touchable.
 */
class PieService : AccessibilityService() {

    private lateinit var wm: WindowManager
    private var trigger: View? = null
    private var pie: PieView? = null

    private fun realSize(): Point {
        val p = Point()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealSize(p)
        return p
    }

    private fun statusBarHeight(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else 0
    }

    override fun onServiceConnected() {
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        addTrigger()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        if (trigger != null) {
            hidePie()
            removeTrigger()
            addTrigger()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onDestroy() {
        hidePie()
        removeTrigger()
        super.onDestroy()
    }

    private fun addTrigger() {
        val screen = realSize()
        val w = screen.x
        val h = screen.y
        // Zone from the Pie Control backup (SIDE_LONG_* on a long edge, SIDE_SHORT_* on a short one).
        val portrait = h >= w
        val sizeFrac = if (portrait) 0.6f else 0.9f
        val posFrac = if (portrait) -0.18f else 0f
        val length = (h * sizeFrac).toInt()
        var top = (h * (0.5f + posFrac - sizeFrac / 2f)).toInt()
        top = maxOf(top, statusBarHeight())          // never under the status bar
        if (top + length > h) top = h - length
        val thickness = (WEIGHT * minOf(w, h)).toInt()
        val view = object : View(this) {
            override fun onTouchEvent(e: MotionEvent): Boolean {
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        showPie(e.rawX, e.rawY)
                    }
                    MotionEvent.ACTION_MOVE -> pie?.track(e.rawX, e.rawY)
                    MotionEvent.ACTION_UP -> {
                        val chosen = pie?.selected()
                        hidePie()
                        chosen?.let { fire(it) }
                    }
                    MotionEvent.ACTION_CANCEL -> hidePie()
                }
                return true
            }
        }
        val lp = WindowManager.LayoutParams(
            thickness,
            length,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            y = top
        }
        wm.addView(view, lp)
        trigger = view
    }

    private fun removeTrigger() {
        trigger?.let { runCatching { wm.removeView(it) } }
        trigger = null
    }

    private fun showPie(touchX: Float, touchY: Float) {
        if (pie != null) return
        val screen = realSize()
        val view = PieView(this, screen.x, screen.y)
        view.begin(touchX, touchY)
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        wm.addView(view, lp)
        pie = view
    }

    private fun hidePie() {
        pie?.let { runCatching { wm.removeView(it) } }
        pie = null
    }

    private fun fire(action: PieAction) {
        val global = when (action) {
            PieAction.RECENTS -> GLOBAL_ACTION_RECENTS
            PieAction.HOME -> GLOBAL_ACTION_HOME
            PieAction.BACK -> GLOBAL_ACTION_BACK
        }
        performGlobalAction(global)
    }

    companion object {
        private const val WEIGHT = 0.03f   // SIDE_LONG_WEIGHT / SIDE_SHORT_WEIGHT
    }
}
