package com.shisha.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.sin

class CharacterPhysicsView(context: Context, resId: Int) : View(context) {

    private val sourceBitmap: Bitmap = BitmapFactory.decodeResource(resources, resId)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val meshWidth = 12
    private val meshHeight = 20
    private val verts = FloatArray((meshWidth + 1) * (meshHeight + 1) * 2)
    private var phase = 0f

    private val animator = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
        duration = 2400L
        repeatCount = ValueAnimator.INFINITE
        interpolator = LinearInterpolator()
        addUpdateListener {
            phase = it.animatedValue as Float
            invalidate()
        }
    }

    init {
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        animator.start()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        var index = 0
        for (y in 0..meshHeight) {
            val fy = y.toFloat() / meshHeight
            val swayFactor = fy * fy * 14f
            val danceBounce = sin(phase.toDouble()).toFloat() * 6f * fy

            for (x in 0..meshWidth) {
                val fx = x.toFloat() / meshWidth
                val wave = sin((phase + fy * 3.5f + fx * 1.5f).toDouble()).toFloat() * swayFactor
                verts[index * 2] = fx * w + wave
                verts[index * 2 + 1] = fy * h + danceBounce
                index++
            }
        }
        canvas.drawBitmapMesh(sourceBitmap, meshWidth, meshHeight, verts, 0, null, 0, paint)
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }
}
