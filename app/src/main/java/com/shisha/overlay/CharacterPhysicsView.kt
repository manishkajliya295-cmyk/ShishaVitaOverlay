package com.shisha.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.cos
import kotlin.math.sin

class CharacterPhysicsView(context: Context, resId: Int) : View(context) {

    private val sourceBitmap: Bitmap = BitmapFactory.decodeResource(resources, resId)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    private val meshWidth = 14
    private val meshHeight = 22
    private val verts = FloatArray((meshWidth + 1) * (meshHeight + 1) * 2)
    private var phase = 0f

    var isDancing = false
    var isTalking = false

    private val animator = ValueAnimator.ofFloat(0f, (2 * Math.PI).toFloat()).apply {
        duration = 2000L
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

        val speedMult = if (isDancing) 2.5f else 1.0f
        val activePhase = phase * speedMult
        val sareeAdjust = sin(phase * 0.5).toFloat()

        var index = 0
        for (y in 0..meshHeight) {
            val fy = y.toFloat() / meshHeight
            val swayAmp = if (isDancing) 26f else 12f
            val swayFactor = fy * fy * swayAmp
            val danceBounce = if (isDancing) sin(activePhase * 2.0).toFloat() * 14f * fy else sin(activePhase.toDouble()).toFloat() * 4f * fy

            for (x in 0..meshWidth) {
                val fx = x.toFloat() / meshWidth

                var palluLiftX = 0f
                var palluLiftY = 0f
                if (fy in 0.25f..0.60f && fx < 0.55f && sareeAdjust > 0.4f) {
                    palluLiftX = (sareeAdjust - 0.4f) * 18f * (1f - fx)
                    palluLiftY = -(sareeAdjust - 0.4f) * 14f
                }

                var lipMoveY = 0f
                if (isTalking && fy in 0.14f..0.22f && fx in 0.35f..0.65f) {
                    lipMoveY = sin(phase * 14.0).toFloat() * 3.5f
                }

                val hipTwist = if (isDancing && fy in 0.45f..0.75f) cos(activePhase.toDouble()).toFloat() * 14f else 0f
                val wave = sin((activePhase + fy * 3.5f + fx * 1.5f).toDouble()).toFloat() * swayFactor

                verts[index * 2] = fx * w + wave + palluLiftX + hipTwist
                verts[index * 2 + 1] = fy * h + danceBounce + palluLiftY + lipMoveY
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
