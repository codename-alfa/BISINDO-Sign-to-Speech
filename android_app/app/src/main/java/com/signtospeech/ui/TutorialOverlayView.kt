package com.signtospeech.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.signtospeech.R
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

enum class SpotlightShape {
    CIRCLE,
    PILL,
    ROUNDED_RECT
}

enum class TooltipPosition {
    ABOVE_LEFT,
    ABOVE_RIGHT,
    BELOW_LEFT,
    BELOW_RIGHT,
    ABOVE_CENTER
}

class TutorialOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.tutorial_scrim)
        style = Paint.Style.FILL
    }

    private val spotlightStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(120, 255, 255, 255)
        style = Paint.Style.STROKE
        strokeWidth = dp(1.5f)
    }

    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.tutorial_arrow)
        style = Paint.Style.STROKE
        strokeWidth = dp(4f)
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = sp(14f)
        typeface = ResourcesCompat.getFont(context, R.font.inter_bold)
    }

    private val hintBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(170, 15, 23, 42)
        style = Paint.Style.FILL
    }

    private val hintTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(230, 255, 255, 255)
        textSize = sp(11.5f)
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.inter_medium)
    }

    private val scrimPath = Path()
    private val targetRect = RectF()
    private val spotlightRect = RectF()
    private val tmpRect = Rect()
    private val targetLoc = IntArray(2)
    private val overlayLoc = IntArray(2)

    private var currentTargetView: View? = null
    private var currentMessage: String = ""
    private var currentStepNumber: Int = 1
    private var currentTotalSteps: Int = 5
    private var currentShape: SpotlightShape = SpotlightShape.CIRCLE
    private var currentPosition: TooltipPosition = TooltipPosition.ABOVE_LEFT
    private var bottomInsetPx: Int = 0
    private var onTapAdvance: (() -> Unit)? = null

    private val targetLayoutListener = OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
        if (visibility == VISIBLE && updateTargetRect()) {
            invalidate()
        }
    }

    init {
        isClickable = true
        isFocusable = true
        setOnClickListener {
            onTapAdvance?.invoke()
        }
    }

    fun setBottomInset(insetPx: Int) {
        if (bottomInsetPx != insetPx) {
            bottomInsetPx = insetPx
            if (visibility == VISIBLE) {
                invalidate()
            }
        }
    }

    fun showStep(
        targetView: View,
        message: String,
        stepNumber: Int,
        totalSteps: Int,
        shape: SpotlightShape,
        position: TooltipPosition,
        onTapAdvance: () -> Unit
    ) {
        detachTargetListener()
        currentTargetView = targetView
        currentMessage = message
        currentStepNumber = stepNumber
        currentTotalSteps = totalSteps
        currentShape = shape
        currentPosition = position
        this.onTapAdvance = onTapAdvance

        targetView.addOnLayoutChangeListener(targetLayoutListener)
        visibility = VISIBLE
        updateTargetRect()
        post {
            if (visibility == VISIBLE && updateTargetRect()) {
                invalidate()
            }
        }
        invalidate()
    }

    fun hide() {
        detachTargetListener()
        currentTargetView = null
        onTapAdvance = null
        targetRect.setEmpty()
        visibility = GONE
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (visibility == VISIBLE && updateTargetRect()) {
            invalidate()
        }
    }

    override fun onDetachedFromWindow() {
        detachTargetListener()
        super.onDetachedFromWindow()
    }

    private fun detachTargetListener() {
        currentTargetView?.removeOnLayoutChangeListener(targetLayoutListener)
    }

    private fun updateTargetRect(): Boolean {
        val target = currentTargetView ?: return false
        if (!target.isShown || target.width == 0 || target.height == 0) {
            return false
        }

        target.getLocationInWindow(targetLoc)
        getLocationInWindow(overlayLoc)

        val relLeft = (targetLoc[0] - overlayLoc[0]).toFloat()
        val relTop = (targetLoc[1] - overlayLoc[1]).toFloat()

        val newRect = if (target is FloatingActionButton) {
            target.getMeasuredContentRect(tmpRect)
            if (!tmpRect.isEmpty) {
                RectF(
                    relLeft + tmpRect.left,
                    relTop + tmpRect.top,
                    relLeft + tmpRect.right,
                    relTop + tmpRect.bottom
                )
            } else {
                RectF(
                    relLeft,
                    relTop,
                    relLeft + target.width,
                    relTop + target.height
                )
            }
        } else {
            RectF(
                relLeft,
                relTop,
                relLeft + target.width,
                relTop + target.height
            )
        }

        if (newRect == targetRect) return false
        targetRect.set(newRect)
        return true
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (width == 0 || height == 0) return

        scrimPath.reset()
        scrimPath.fillType = Path.FillType.EVEN_ODD
        scrimPath.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)

        if (!targetRect.isEmpty) {
            val padX = if (currentShape == SpotlightShape.CIRCLE) dp(5f) else dp(5f)
            val padY = if (currentShape == SpotlightShape.CIRCLE) dp(5f) else dp(3f)
            spotlightRect.set(
                targetRect.left - padX,
                targetRect.top - padY,
                targetRect.right + padX,
                targetRect.bottom + padY
            )

            when (currentShape) {
                SpotlightShape.CIRCLE -> {
                    val radius = max(spotlightRect.width(), spotlightRect.height()) / 2f
                    scrimPath.addCircle(
                        spotlightRect.centerX(),
                        spotlightRect.centerY(),
                        radius,
                        Path.Direction.CW
                    )
                    canvas.drawPath(scrimPath, scrimPaint)
                    canvas.drawCircle(
                        spotlightRect.centerX(),
                        spotlightRect.centerY(),
                        radius,
                        spotlightStrokePaint
                    )
                }
                SpotlightShape.PILL -> {
                    val radius = spotlightRect.height() / 2f
                    scrimPath.addRoundRect(spotlightRect, radius, radius, Path.Direction.CW)
                    canvas.drawPath(scrimPath, scrimPaint)
                    canvas.drawRoundRect(spotlightRect, radius, radius, spotlightStrokePaint)
                }
                SpotlightShape.ROUNDED_RECT -> {
                    val radius = dp(10f)
                    scrimPath.addRoundRect(spotlightRect, radius, radius, Path.Direction.CW)
                    canvas.drawPath(scrimPath, scrimPaint)
                    canvas.drawRoundRect(spotlightRect, radius, radius, spotlightStrokePaint)
                }
            }

            drawTooltipAndArrow(canvas)
        } else {
            canvas.drawPath(scrimPath, scrimPaint)
        }

        drawBottomHint(canvas)
    }

    private fun drawTooltipAndArrow(canvas: Canvas) {
        if (currentMessage.isBlank()) return

        val marginH = dp(20f)
        val maxBoxWidth = min(dp(240f), width - marginH * 2f).toInt().coerceAtLeast(100)
        val staticLayout = StaticLayout.Builder
            .obtain(currentMessage, 0, currentMessage.length, textPaint, maxBoxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(dp(2f), 1.0f)
            .build()

        var maxLineW = 0f
        for (i in 0 until staticLayout.lineCount) {
            maxLineW = max(maxLineW, staticLayout.getLineWidth(i))
        }
        val textH = staticLayout.height.toFloat()

        val isAbove = currentPosition == TooltipPosition.ABOVE_LEFT ||
            currentPosition == TooltipPosition.ABOVE_RIGHT ||
            currentPosition == TooltipPosition.ABOVE_CENTER

        val arrowGap = if (currentPosition == TooltipPosition.ABOVE_CENTER) dp(64f) else dp(48f)
        val textTop = if (isAbove) {
            (spotlightRect.top - arrowGap - textH).coerceAtLeast(dp(36f))
        } else {
            (spotlightRect.bottom + arrowGap).coerceAtMost(height - bottomInsetPx - dp(120f) - textH)
        }

        val desiredLeft = when (currentPosition) {
            TooltipPosition.ABOVE_LEFT, TooltipPosition.BELOW_LEFT ->
                spotlightRect.left - dp(6f)
            TooltipPosition.ABOVE_RIGHT, TooltipPosition.BELOW_RIGHT ->
                spotlightRect.right - maxBoxWidth + dp(6f)
            TooltipPosition.ABOVE_CENTER ->
                width / 2f - maxBoxWidth / 2f
        }
        val textLeft = desiredLeft.coerceIn(marginH, width - marginH - maxBoxWidth)

        canvas.save()
        canvas.translate(textLeft, textTop)
        staticLayout.draw(canvas)
        canvas.restore()

        val textCenterX = textLeft + maxBoxWidth / 2f
        val startX = textCenterX.coerceIn(
            spotlightRect.centerX() - dp(32f),
            spotlightRect.centerX() + dp(32f)
        )
        val startY = if (isAbove) textTop + textH + dp(8f) else textTop - dp(8f)
        val endX = spotlightRect.centerX()
        val endY = if (isAbove) spotlightRect.top - dp(8f) else spotlightRect.bottom + dp(8f)

        drawArrow(canvas, startX, startY, endX, endY)
    }

    private fun drawArrow(canvas: Canvas, sx: Float, sy: Float, ex: Float, ey: Float) {
        canvas.drawLine(sx, sy, ex, ey, arrowPaint)
        val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
        val headLen = dp(13f)
        val wingAngle = Math.toRadians(36.0)

        val x1 = ex - headLen * cos(angle - wingAngle).toFloat()
        val y1 = ey - headLen * sin(angle - wingAngle).toFloat()
        val x2 = ex - headLen * cos(angle + wingAngle).toFloat()
        val y2 = ey - headLen * sin(angle + wingAngle).toFloat()

        canvas.drawLine(ex, ey, x1, y1, arrowPaint)
        canvas.drawLine(ex, ey, x2, y2, arrowPaint)
    }

    private fun drawBottomHint(canvas: Canvas) {
        val hintText = context.getString(R.string.tutorial_tap_hint, currentStepNumber, currentTotalSteps)
        val textW = hintTextPaint.measureText(hintText)
        val pillW = textW + dp(28f)
        val pillH = dp(28f)
        val pillCenterY = height - bottomInsetPx - dp(72f)
        val pillRect = RectF(
            width / 2f - pillW / 2f,
            pillCenterY - pillH / 2f,
            width / 2f + pillW / 2f,
            pillCenterY + pillH / 2f
        )
        canvas.drawRoundRect(pillRect, pillH / 2f, pillH / 2f, hintBgPaint)

        val fm = hintTextPaint.fontMetrics
        val baseline = pillCenterY - (fm.ascent + fm.descent) / 2f
        canvas.drawText(hintText, width / 2f, baseline, hintTextPaint)
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density

    private fun sp(value: Float): Float = value * resources.displayMetrics.scaledDensity
}
