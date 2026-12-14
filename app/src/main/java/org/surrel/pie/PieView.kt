package org.surrel.pie

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

enum class PieAction { RECENTS, HOME, BACK }

/**
 * Half-pie anchored at (pivotX, pivotY). Slices run from the top (RECENTS)
 * to the bottom (BACK), fanning out to the left of the pivot.
 */
class PieView(context: Context, private val screenW: Int, private val screenH: Int) : View(context) {

    private val density = resources.displayMetrics.density
    // Sizes are fractions of the shorter screen side (values from the Pie Control backup:
    // OPTION_SIDE_SIZE 0.17, OPTION_SIDE_INNER_SPACE 0.18, OPTION_SIDE_ICON_SIZE 0.56).
    private val shortSide = min(screenW, screenH).toFloat()
    private val thickness = RING_SIZE * shortSide
    private val innerR = INNER_SPACE * shortSide
    private val outerR = innerR + thickness
    // Three slices fill a half-disk: 180 degrees opening towards the left.
    private val spanDeg = 180f / 3
    private val slots = PieAction.values()

    private var pivotX = screenW.toFloat()
    private var pivotY = screenH / 2f
    private var downX = 0f
    private var downY = 0f
    private val slop = 10f * density
    private var highlighted = -1

    private val fill = paint(Color.argb(230, 23, 38, 38), Paint.Style.FILL)
    private val hiFill = paint(Color.rgb(46, 196, 182), Paint.Style.FILL)
    private val ink = paint(Color.WHITE, Paint.Style.STROKE).apply {
        strokeWidth = 2.5f * density
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }

    private fun paint(color: Int, style: Paint.Style) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; this.style = style }

    private companion object {
        const val RING_SIZE = 0.17f
        const val INNER_SPACE = 0.18f
        const val ICON_SIZE = 0.56f
    }

    /** Start a gesture at the finger-down point; the pie sits on the right edge, kept fully on screen. */
    fun begin(x: Float, y: Float) {
        downX = x
        downY = y
        pivotX = screenW.toFloat()
        val lo = outerR
        val hi = screenH - outerR
        pivotY = if (lo < hi) y.coerceIn(lo, hi) else screenH / 2f
        highlighted = -1
        invalidate()
    }

    /** Update the highlighted slice from a finger position in screen coordinates. */
    fun track(x: Float, y: Float) {
        val dx = x - pivotX
        val dy = y - pivotY
        val d = hypot(dx, dy)
        var hit = -1
        val moved = hypot(x - downX, y - downY) >= slop
        if (moved && d >= innerR && d <= outerR) {
            val a = normalize(atan2(dy, dx) * 180f / Math.PI.toFloat())
            for (i in slots.indices) {
                if (angleDiff(a, centerDeg(i)) <= spanDeg / 2) { hit = i; break }
            }
        }
        if (hit != highlighted) {
            highlighted = hit
            invalidate()
        }
    }

    fun selected(): PieAction? = if (highlighted >= 0) slots[highlighted] else null

    private fun centerDeg(i: Int) = 240f - i * spanDeg
    private fun normalize(a: Float) = ((a % 360f) + 360f) % 360f
    private fun angleDiff(a: Float, b: Float): Float {
        val d = Math.abs(normalize(a) - normalize(b))
        return min(d, 360f - d)
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val outer = RectF(pivotX - outerR, pivotY - outerR, pivotX + outerR, pivotY + outerR)
        val inner = RectF(pivotX - innerR, pivotY - innerR, pivotX + innerR, pivotY + innerR)
        for (i in slots.indices) {
            val start = centerDeg(i) - spanDeg / 2
            val p = Path()
            p.arcTo(outer, start, spanDeg)
            p.arcTo(inner, start + spanDeg, -spanDeg)
            p.close()
            c.drawPath(p, if (i == highlighted) hiFill else fill)
            drawIcon(c, slots[i], centerDeg(i))
        }
    }

    private fun drawIcon(c: Canvas, action: PieAction, deg: Float) {
        val r = (outerR + innerR) / 2f
        val rad = Math.toRadians(deg.toDouble())
        val ix = pivotX + (r * cos(rad)).toFloat()
        val iy = pivotY + (r * sin(rad)).toFloat()
        val s = ICON_SIZE * thickness / 2f
        when (action) {
            PieAction.RECENTS -> {
                val off = s * 0.35f
                c.drawRect(ix - s, iy - s + off, ix + s - off, iy + s, ink)
                c.drawRect(ix - s + off, iy - s, ix + s, iy + s - off, ink)
            }
            PieAction.HOME -> {
                val roof = Path().apply {
                    moveTo(ix - s, iy)
                    lineTo(ix, iy - s)
                    lineTo(ix + s, iy)
                }
                c.drawPath(roof, ink)
                c.drawRect(ix - s * 0.7f, iy, ix + s * 0.7f, iy + s, ink)
            }
            PieAction.BACK -> {
                val arrow = Path().apply {
                    moveTo(ix - s, iy)
                    lineTo(ix + s * 0.8f, iy - s)
                    lineTo(ix + s * 0.8f, iy + s)
                    close()
                }
                c.drawPath(arrow, ink)
            }
        }
    }
}
