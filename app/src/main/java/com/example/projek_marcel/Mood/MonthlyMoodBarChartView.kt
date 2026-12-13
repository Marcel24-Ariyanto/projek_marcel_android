package com.example.projek_marcel.Profile
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.max
data class MoodCategoryBar(
    val moodName: String,
    val count: Int,
    val colorHex: String
)
class MonthlyMoodBarChartView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {
    private var data: List<MoodCategoryBar> = emptyList()

    private val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F3F4F6")
    }
    private val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E5E7EB")
        strokeWidth = 2f
    }
    private val yAxisTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#9CA3AF")
        textSize = 26f
        textAlign = Paint.Align.RIGHT
    }
    private val xAxisTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#374151")
        textSize = 30f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val countTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#111827")
        textSize = 30f
        textAlign = Paint.Align.CENTER
        isFakeBoldText = true
    }
    private val barRect = RectF()
    private val trackRect = RectF()
    fun setData(categoryData: List<MoodCategoryBar>) {
        data = categoryData
        invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (data.isEmpty()) return
        val padLeft = 64f   // Ruang untuk angka sumbu Y di kiri
        val padRight = 24f
        val padTop = 44f    // Ruang untuk angka total di atas batang
        val padBottom = 52f // Ruang untuk label 5 mood di sumbu X
        val chartWidth = width - padLeft - padRight
        val chartHeight = height - padTop - padBottom
        if (chartWidth <= 0f || chartHeight <= 0f) return
        val maxCount = max(4, data.maxOf { it.count })
        val baseY = padTop + chartHeight
        val steps = 2
        for (i in 0..steps) {
            val ratio = i.toFloat() / steps
            val y = baseY - (ratio * chartHeight)
            val yValue = (ratio * maxCount).toInt()

            canvas.drawLine(padLeft, y, width - padRight, y, gridPaint)
            canvas.drawText(yValue.toString(), padLeft - 14f, y + 9f, yAxisTextPaint)
        }
        val slotWidth = chartWidth / data.size
        val barWidth = (slotWidth * 0.48f).coerceIn(32f, 76f)
        val cornerRadius = 18f
        data.forEachIndexed { index, item ->
            val centerX = padLeft + (index + 0.5f) * slotWidth
            val left = centerX - barWidth / 2f
            val right = centerX + barWidth / 2f
            trackRect.set(left, padTop, right, baseY)
            canvas.drawRoundRect(trackRect, cornerRadius, cornerRadius, trackPaint)
            if (item.count > 0) {
                val barHeight = (item.count.toFloat() / maxCount) * chartHeight
                val top = (baseY - barHeight).coerceAtLeast(padTop)

                barPaint.color = Color.parseColor(item.colorHex)
                barRect.set(left, top, right, baseY)
                canvas.drawRoundRect(barRect, cornerRadius, cornerRadius, barPaint)
            }
            val textY = if (item.count > 0) {
                val barHeight = (item.count.toFloat() / maxCount) * chartHeight
                (baseY - barHeight).coerceAtLeast(padTop) - 12f
            } else {
                baseY - 12f
            }
            canvas.drawText(item.count.toString(), centerX, textY, countTextPaint)
            canvas.drawText(item.moodName, centerX, baseY + 38f, xAxisTextPaint)
        }
    }
}