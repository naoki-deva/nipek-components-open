package com.example.nipek_components_open

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.util.AttributeSet
import android.util.TypedValue
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.ProgressBar
import java.text.NumberFormat
import kotlin.math.min
import kotlin.math.roundToInt

/** A determinate progress bar for operations whose completion fraction is known. */
class NiPEKProgressIndicator @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    /** Preferred dimensions in dp. A parent layout can constrain the resulting size. */
    data class Style(
        val widthDp: Float = 160f,
        val heightDp: Float = 6f,
        val cornerRadiusDp: Float? = null,
    ) {
        init {
            require(widthDp.isFinite() && widthDp > 0f)
            require(heightDp.isFinite() && heightDp > 0f)
            require(cornerRadiusDp == null || (cornerRadiusDp.isFinite() && cornerRadiusDp >= 0f))
        }
    }

    var style: Style = Style()
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
            invalidate()
        }

    /** Actual completion fraction. Finite values are clamped to 0–1. */
    var progress: Float = 0f
        set(value) {
            require(value.isFinite()) { "Progress must be finite." }
            val fraction = value.coerceIn(0f, 1f)
            if (field == fraction) return
            val previousPercent = (field * 100).roundToInt()
            field = fraction
            if (previousPercent != (fraction * 100).roundToInt()) updateStateDescription()
            invalidate()
        }

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var gradientWidth = 0f
    private var percentFormat = NumberFormat.getPercentInstance(resources.configuration.locales[0])

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
        updateTrackColor()
        updateStateDescription()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val desiredWidth = dp(style.widthDp).roundToInt() + paddingLeft + paddingRight
        val desiredHeight = dp(style.heightDp).roundToInt() + paddingTop + paddingBottom
        setMeasuredDimension(
            resolveSize(maxOf(desiredWidth, suggestedMinimumWidth), widthMeasureSpec),
            resolveSize(maxOf(desiredHeight, suggestedMinimumHeight), heightMeasureSpec),
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val barWidth = (width - paddingLeft - paddingRight).toFloat()
        val barHeight = min(dp(style.heightDp), (height - paddingTop - paddingBottom).toFloat())
        if (barWidth <= 0f || barHeight <= 0f) return

        val top = paddingTop + (height - paddingTop - paddingBottom - barHeight) / 2f
        val right = paddingLeft + barWidth
        val bottom = top + barHeight
        val maximumRadius = min(barWidth, barHeight) / 2f
        val radius = min(style.cornerRadiusDp?.let(::dp) ?: maximumRadius, maximumRadius)
        canvas.drawRoundRect(paddingLeft.toFloat(), top, right, bottom, radius, radius, trackPaint)

        val fillWidth = barWidth * progress
        if (fillWidth <= 0f) return
        if (gradientWidth != fillWidth) {
            gradientWidth = fillWidth
            fillPaint.shader = LinearGradient(
                0f, 0f, fillWidth, 0f, GRADIENT_COLORS, GRADIENT_STOPS, Shader.TileMode.CLAMP,
            )
        }
        val fillRadius = min(radius, fillWidth / 2f)
        val save = canvas.save()
        canvas.translate(paddingLeft.toFloat(), 0f)
        canvas.drawRoundRect(0f, top, fillWidth, bottom, fillRadius, fillRadius, fillPaint)
        canvas.restoreToCount(save)
    }

    override fun getAccessibilityClassName(): CharSequence = ProgressBar::class.java.name

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.rangeInfo = AccessibilityNodeInfo.RangeInfo(
            AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_FLOAT, 0f, 1f, progress,
        )
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        percentFormat = NumberFormat.getPercentInstance(newConfig.locales[0])
        updateTrackColor()
        updateStateDescription()
        requestLayout()
        invalidate()
    }

    private fun updateTrackColor() {
        val nightMode = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        trackPaint.color = if (nightMode == Configuration.UI_MODE_NIGHT_YES) 0xFF666666.toInt()
        else 0xFF8C8C8C.toInt()
    }

    private fun updateStateDescription() {
        stateDescription = percentFormat.format(progress.toDouble())
    }

    private fun dp(value: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

    private companion object {
        val GRADIENT_COLORS = intArrayOf(
            0xFF000CFC.toInt(), 0xFF000DFF.toInt(), 0xFF757240.toInt(), 0xFFFFFB00.toInt(),
        )
        val GRADIENT_STOPS = floatArrayOf(0f, 0.75f, 0.90f, 1f)
    }
}
