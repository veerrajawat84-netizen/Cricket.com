package com.example.core.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlMesh(
    vertices: FloatArray, // interleaved: x, y, z, nx, ny, nz, u, v (8 floats)
    indices: ShortArray
) {
    private val vaoId: Int
    private val vboId: Int
    private val eboId: Int
    val indexCount: Int = indices.size

    init {
        val vao = IntArray(1)
        val buffers = IntArray(2)
        GLES30.glGenVertexArrays(1, vao, 0)
        GLES30.glGenBuffers(2, buffers, 0)
        vaoId = vao[0]
        vboId = buffers[0]
        eboId = buffers[1]

        val vBuf = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(vertices)
                position(0)
            }
        val iBuf = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(indices)
                position(0)
            }

        GLES30.glBindVertexArray(vaoId)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, eboId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES30.GL_STATIC_DRAW)

        val stride = 8 * 4
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 12)
        GLES30.glEnableVertexAttribArray(2)
        GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 24)
        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vaoId)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
    }

    fun release() {
        GLES30.glDeleteBuffers(2, intArrayOf(vboId, eboId), 0)
        GLES30.glDeleteVertexArrays(1, intArrayOf(vaoId), 0)
    }

    companion object {
        fun createBox(): GlMesh {
            val v = floatArrayOf(
                // Front +Z
                -0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0f, 1f,
                0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 1f, 1f,
                0.5f, 0.5f, 0.5f, 0f, 0f, 1f, 1f, 0f,
                -0.5f, 0.5f, 0.5f, 0f, 0f, 1f, 0f, 0f,
                // Back -Z
                0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 0f, 1f,
                -0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 1f, 1f,
                -0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 1f, 0f,
                0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 0f, 0f,
                // Top +Y
                -0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0f, 1f,
                0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 1f, 1f,
                0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 1f, 0f,
                -0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 0f, 0f,
                // Bottom -Y
                -0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0f, 1f,
                0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 1f, 1f,
                0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 1f, 0f,
                -0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 0f, 0f,
                // Right +X
                0.5f, -0.5f, 0.5f, 1f, 0f, 0f, 0f, 1f,
                0.5f, -0.5f, -0.5f, 1f, 0f, 0f, 1f, 1f,
                0.5f, 0.5f, -0.5f, 1f, 0f, 0f, 1f, 0f,
                0.5f, 0.5f, 0.5f, 1f, 0f, 0f, 0f, 0f,
                // Left -X
                -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, 0f, 1f,
                -0.5f, -0.5f, 0.5f, -1f, 0f, 0f, 1f, 1f,
                -0.5f, 0.5f, 0.5f, -1f, 0f, 0f, 1f, 0f,
                -0.5f, 0.5f, -0.5f, -1f, 0f, 0f, 0f, 0f
            )
            val idx = ShortArray(36)
            for (f in 0 until 6) {
                val base = (f * 4).toShort()
                val o = f * 6
                idx[o] = base
                idx[o + 1] = (base + 1).toShort()
                idx[o + 2] = (base + 2).toShort()
                idx[o + 3] = base
                idx[o + 4] = (base + 2).toShort()
                idx[o + 5] = (base + 3).toShort()
            }
            return GlMesh(v, idx)
        }

        fun createPlane(uvRepeatX: Float = 1f, uvRepeatY: Float = 1f): GlMesh {
            val v = floatArrayOf(
                -0.5f, 0f, 0.5f, 0f, 1f, 0f, 0f, uvRepeatY,
                0.5f, 0f, 0.5f, 0f, 1f, 0f, uvRepeatX, uvRepeatY,
                0.5f, 0f, -0.5f, 0f, 1f, 0f, uvRepeatX, 0f,
                -0.5f, 0f, -0.5f, 0f, 1f, 0f, 0f, 0f
            )
            val i = shortArrayOf(0, 1, 2, 0, 2, 3)
            return GlMesh(v, i)
        }

        fun createSphere(stacks: Int = 14, slices: Int = 20): GlMesh {
            val verts = ArrayList<Float>((stacks + 1) * (slices + 1) * 8)
            val inds = ArrayList<Short>(stacks * slices * 6)
            for (i in 0..stacks) {
                val v = i.toFloat() / stacks
                val phi = v * PI
                for (j in 0..slices) {
                    val u = j.toFloat() / slices
                    val theta = u * 2.0 * PI
                    val x = (sin(phi) * cos(theta)).toFloat()
                    val y = cos(phi).toFloat()
                    val z = (sin(phi) * sin(theta)).toFloat()
                    verts.add(x * 0.5f); verts.add(y * 0.5f); verts.add(z * 0.5f)
                    verts.add(x); verts.add(y); verts.add(z)
                    verts.add(u); verts.add(v)
                }
            }
            for (i in 0 until stacks) {
                for (j in 0 until slices) {
                    val a = (i * (slices + 1) + j).toShort()
                    val b = (a + slices + 1).toShort()
                    inds.add(a); inds.add(b); inds.add((a + 1).toShort())
                    inds.add(b); inds.add((b + 1).toShort()); inds.add((a + 1).toShort())
                }
            }
            return GlMesh(verts.toFloatArray(), inds.toShortArray())
        }

        fun createCylinder(segments: Int = 14): GlMesh {
            val verts = ArrayList<Float>()
            val inds = ArrayList<Short>()
            for (i in 0..segments) {
                val u = i.toFloat() / segments
                val a = (u * 2.0 * PI).toFloat()
                val cx = cos(a)
                val cz = sin(a)
                // top
                verts.add(cx * 0.5f); verts.add(0.5f); verts.add(cz * 0.5f)
                verts.add(cx); verts.add(0f); verts.add(cz)
                verts.add(u); verts.add(0f)
                // bottom
                verts.add(cx * 0.5f); verts.add(-0.5f); verts.add(cz * 0.5f)
                verts.add(cx); verts.add(0f); verts.add(cz)
                verts.add(u); verts.add(1f)
            }
            for (i in 0 until segments) {
                val t0 = (i * 2).toShort()
                val b0 = (t0 + 1).toShort()
                val t1 = (t0 + 2).toShort()
                val b1 = (t0 + 3).toShort()
                inds.add(t0); inds.add(b0); inds.add(t1)
                inds.add(b0); inds.add(b1); inds.add(t1)
            }
            return GlMesh(verts.toFloatArray(), inds.toShortArray())
        }

        fun createDisc(segments: Int = 40, uvScale: Float = 1f): GlMesh {
            val verts = ArrayList<Float>((segments + 2) * 8)
            val inds = ArrayList<Short>(segments * 3)
            verts.add(0f); verts.add(0f); verts.add(0f)
            verts.add(0f); verts.add(1f); verts.add(0f)
            verts.add(0.5f * uvScale); verts.add(0.5f * uvScale)
            for (i in 0..segments) {
                val a = (i.toFloat() / segments * 2.0 * PI).toFloat()
                val x = cos(a) * 0.5f
                val z = sin(a) * 0.5f
                verts.add(x); verts.add(0f); verts.add(z)
                verts.add(0f); verts.add(1f); verts.add(0f)
                verts.add((x + 0.5f) * uvScale); verts.add((z + 0.5f) * uvScale)
            }
            for (i in 1..segments) {
                inds.add(0); inds.add((i + 1).toShort()); inds.add(i.toShort())
            }
            return GlMesh(verts.toFloatArray(), inds.toShortArray())
        }

        /**
         * Creates an inward-facing cylindrical / conical ring for stadium seating bowls,
         * LED boundary boards, and 30-yard / boundary ropes.
         */
        fun createStadiumRing(
            innerRadiusBottom: Float,
            innerRadiusTop: Float,
            height: Float,
            segments: Int = 48,
            uvRepeatX: Float = 8f,
            uvRepeatY: Float = 1f
        ): GlMesh {
            val verts = ArrayList<Float>()
            val inds = ArrayList<Short>()
            for (i in 0..segments) {
                val u = i.toFloat() / segments
                val a = (u * 2.0 * PI).toFloat()
                val cx = cos(a)
                val sz = sin(a)
                // Inward facing normal
                val nx = -cx
                val nz = -sz
                // Bottom ring
                verts.add(cx * innerRadiusBottom); verts.add(0f); verts.add(sz * innerRadiusBottom)
                verts.add(nx); verts.add(0.35f); verts.add(nz)
                verts.add(u * uvRepeatX); verts.add(uvRepeatY)
                // Top ring
                verts.add(cx * innerRadiusTop); verts.add(height); verts.add(sz * innerRadiusTop)
                verts.add(nx); verts.add(0.35f); verts.add(nz)
                verts.add(u * uvRepeatX); verts.add(0f)
            }
            for (i in 0 until segments) {
                val b0 = (i * 2).toShort()
                val t0 = (b0 + 1).toShort()
                val b1 = (b0 + 2).toShort()
                val t1 = (b0 + 3).toShort()
                inds.add(b0); inds.add(t1); inds.add(t0)
                inds.add(b0); inds.add(b1); inds.add(t1)
            }
            return GlMesh(verts.toFloatArray(), inds.toShortArray())
        }

        fun createFlatRing(innerR: Float, outerR: Float, segments: Int = 48): GlMesh {
            val verts = ArrayList<Float>()
            val inds = ArrayList<Short>()
            for (i in 0..segments) {
                val u = i.toFloat() / segments
                val a = (u * 2.0 * PI).toFloat()
                val cx = cos(a)
                val sz = sin(a)
                verts.add(cx * innerR); verts.add(0f); verts.add(sz * innerR)
                verts.add(0f); verts.add(1f); verts.add(0f)
                verts.add(u); verts.add(1f)
                verts.add(cx * outerR); verts.add(0f); verts.add(sz * outerR)
                verts.add(0f); verts.add(1f); verts.add(0f)
                verts.add(u); verts.add(0f)
            }
            for (i in 0 until segments) {
                val i0 = (i * 2).toShort()
                val o0 = (i0 + 1).toShort()
                val i1 = (i0 + 2).toShort()
                val o1 = (i0 + 3).toShort()
                inds.add(i0); inds.add(o1); inds.add(o0)
                inds.add(i0); inds.add(i1); inds.add(o1)
            }
            return GlMesh(verts.toFloatArray(), inds.toShortArray())
        }
    }
}
