package com.example.core.gl

import android.opengl.Matrix

object GlMath {
    val identity: FloatArray = FloatArray(16).apply { Matrix.setIdentityM(this, 0) }

    fun setTrs(
        out: FloatArray,
        tx: Float,
        ty: Float,
        tz: Float,
        rxDeg: Float = 0f,
        ryDeg: Float = 0f,
        rzDeg: Float = 0f,
        sx: Float = 1f,
        sy: Float = 1f,
        sz: Float = 1f
    ) {
        Matrix.setIdentityM(out, 0)
        Matrix.translateM(out, 0, tx, ty, tz)
        if (ryDeg != 0f) Matrix.rotateM(out, 0, ryDeg, 0f, 1f, 0f)
        if (rxDeg != 0f) Matrix.rotateM(out, 0, rxDeg, 1f, 0f, 0f)
        if (rzDeg != 0f) Matrix.rotateM(out, 0, rzDeg, 0f, 0f, 1f)
        Matrix.scaleM(out, 0, sx, sy, sz)
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)
}
