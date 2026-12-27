package com.example.core.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.core.model.CameraMode
import com.example.core.model.CricketPlayer
import com.example.core.model.GraphicsSettings
import com.example.core.model.HairStyle
import com.example.core.model.MatchPhase
import com.example.core.model.MatchState
import com.example.core.model.PlayerAppearance
import com.example.core.model.ShotType
import com.example.core.model.TimeOfDay
import com.example.core.model.UmpireSignal
import com.example.core.model.Vec3
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ultra-responsive native OpenGL ES 3.0 3D cricket stadium & articulated player renderer.
 * Supports full match broadcast rendering AND live 3D customization turntable mode.
 */
class CricketSceneRenderer(
    private val isCustomizationPreview: Boolean = false
) : GLSurfaceView.Renderer {

    @Volatile var matchState: MatchState? = null
    @Volatile var graphicsSettings: GraphicsSettings = GraphicsSettings()
    @Volatile var previewPlayer: CricketPlayer? = null
    @Volatile var previewTeamPrimaryHex: Long = 0xFF1D4ED8L
    @Volatile var previewTeamSecondaryHex: Long = 0xFF0F2B70L
    @Volatile var previewTurntableAngle: Float = 0f

    private var mainProgram = 0
    private var skyProgram = 0

    // Meshes
    private lateinit var boxMesh: GlMesh
    private lateinit var sphereMesh: GlMesh
    private lateinit var cylMesh: GlMesh
    private lateinit var groundMesh: GlMesh
    private lateinit var pitchMesh: GlMesh
    private lateinit var circle30Mesh: GlMesh
    private lateinit var boundaryRopeMesh: GlMesh
    private lateinit var adBoardMesh: GlMesh
    private lateinit var lowerBowlMesh: GlMesh
    private lateinit var upperBowlMesh: GlMesh
    private lateinit var roofMesh: GlMesh

    // Procedural Textures
    private var texGrass = 0
    private var texPitch = 0
    private var texCrowd = 0
    private var texAdBoard = 0
    private var loadedTexQuality = 0

    // Offscreen FBO for internal resolution scaling without resizing SurfaceView buffers
    private var surfaceWidth = 0
    private var surfaceHeight = 0
    private var fboId = 0
    private var fboColorTex = 0
    private var fboDepthRbo = 0
    private var fboWidth = 0
    private var fboHeight = 0

    // Uniform handles
    private var uMVP = 0; private var uModel = 0; private var uTex = 0; private var uUseTex = 0
    private var uColor = 0; private var uCamPos = 0; private var uLightDir = 0; private var uLightCol = 0
    private var uSkyCol = 0; private var uGroundAmb = 0; private var uFogCol = 0; private var uFogDens = 0
    private var uSpec = 0; private var uShine = 0; private var uEmissive = 0; private var uNight = 0

    private var sMVP = 0; private var sZenith = 0; private var sHorizon = 0; private var sSunDir = 0; private var sSunCol = 0

    // Scratch matrices (zero per-frame heap allocation)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private var animTime = 0f
    private var lastFrameNs = System.nanoTime()

    private val fielderBaseCoords = arrayOf(
        Vec3(12f, 0f, -15f),
        Vec3(22f, 0f, -4f),
        Vec3(24f, 0f, 16f),
        Vec3(14f, 0f, 34f),
        Vec3(-14f, 0f, 34f),
        Vec3(-26f, 0f, 16f),
        Vec3(-22f, 0f, -6f),
        Vec3(-12f, 0f, -24f),
        Vec3(34f, 0f, 40f)
    )

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)

        // Reset GL object handles whenever a new EGL context is created
        fboId = 0
        fboColorTex = 0
        fboDepthRbo = 0
        fboWidth = 0
        fboHeight = 0
        texGrass = 0
        loadedTexQuality = 0

        mainProgram = GlShaders.compileProgram(GlShaders.MAIN_VERTEX, GlShaders.MAIN_FRAGMENT)
        skyProgram = GlShaders.compileProgram(GlShaders.SKY_VERTEX, GlShaders.SKY_FRAGMENT)

        uMVP = GLES30.glGetUniformLocation(mainProgram, "uMVP")
        uModel = GLES30.glGetUniformLocation(mainProgram, "uModel")
        uTex = GLES30.glGetUniformLocation(mainProgram, "uTexture")
        uUseTex = GLES30.glGetUniformLocation(mainProgram, "uUseTexture")
        uColor = GLES30.glGetUniformLocation(mainProgram, "uColor")
        uCamPos = GLES30.glGetUniformLocation(mainProgram, "uCameraPos")
        uLightDir = GLES30.glGetUniformLocation(mainProgram, "uLightDir")
        uLightCol = GLES30.glGetUniformLocation(mainProgram, "uLightColor")
        uSkyCol = GLES30.glGetUniformLocation(mainProgram, "uSkyColor")
        uGroundAmb = GLES30.glGetUniformLocation(mainProgram, "uGroundAmbient")
        uFogCol = GLES30.glGetUniformLocation(mainProgram, "uFogColor")
        uFogDens = GLES30.glGetUniformLocation(mainProgram, "uFogDensity")
        uSpec = GLES30.glGetUniformLocation(mainProgram, "uSpecStrength")
        uShine = GLES30.glGetUniformLocation(mainProgram, "uShininess")
        uEmissive = GLES30.glGetUniformLocation(mainProgram, "uEmissive")
        uNight = GLES30.glGetUniformLocation(mainProgram, "uNightFactor")

        sMVP = GLES30.glGetUniformLocation(skyProgram, "uMVP")
        sZenith = GLES30.glGetUniformLocation(skyProgram, "uZenithColor")
        sHorizon = GLES30.glGetUniformLocation(skyProgram, "uHorizonColor")
        sSunDir = GLES30.glGetUniformLocation(skyProgram, "uSunDir")
        sSunCol = GLES30.glGetUniformLocation(skyProgram, "uSunColor")

        boxMesh = GlMesh.createBox()
        sphereMesh = GlMesh.createSphere(12, 16)
        cylMesh = GlMesh.createCylinder(12)
        groundMesh = GlMesh.createDisc(48, 8f)
        pitchMesh = GlMesh.createPlane(1f, 1f)
        circle30Mesh = GlMesh.createFlatRing(27.2f, 27.5f, 56)
        boundaryRopeMesh = GlMesh.createFlatRing(61.6f, 62.1f, 64)
        adBoardMesh = GlMesh.createStadiumRing(64.5f, 64.5f, 1.4f, 64, 14f, 1f)
        lowerBowlMesh = GlMesh.createStadiumRing(66.5f, 80.0f, 11.5f, 56, 12f, 1.6f)
        upperBowlMesh = GlMesh.createStadiumRing(78.5f, 95.0f, 14.0f, 56, 14f, 2f)
        roofMesh = GlMesh.createFlatRing(74f, 99f, 56)

        ensureTextures()
    }

    private fun ensureTextures() {
        val target = graphicsSettings.textureQuality.coerceIn(512, 1024)
        if (target == loadedTexQuality && texGrass != 0) return
        if (texGrass != 0) {
            GLES30.glDeleteTextures(4, intArrayOf(texGrass, texPitch, texCrowd, texAdBoard), 0)
        }
        texGrass = ProceduralTextures.createGrassTexture(target)
        texPitch = ProceduralTextures.createPitchTexture(target)
        texCrowd = ProceduralTextures.createCrowdStandTexture(target / 2)
        texAdBoard = ProceduralTextures.createAdBoardTexture()
        loadedTexQuality = target
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width
        surfaceHeight = height
        GLES30.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, if (isCustomizationPreview) 36f else 46f, aspect, 0.2f, 340f)
    }

    private fun ensureScaleFbo(scale: Float): Boolean {
        val clamped = scale.coerceIn(0.60f, 1.0f)
        if (surfaceWidth <= 0 || surfaceHeight <= 0 || clamped >= 0.99f) {
            releaseScaleFbo()
            return false
        }
        val minW = 320.coerceAtMost(surfaceWidth)
        val minH = 240.coerceAtMost(surfaceHeight)
        val targetW = (surfaceWidth * clamped).toInt().coerceIn(minW, surfaceWidth)
        val targetH = (surfaceHeight * clamped).toInt().coerceIn(minH, surfaceHeight)
        if (targetW >= surfaceWidth && targetH >= surfaceHeight) {
            releaseScaleFbo()
            return false
        }
        if (fboId != 0 && fboWidth == targetW && fboHeight == targetH) {
            return true
        }

        releaseScaleFbo()

        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        val tex = texIds[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex)
        GLES30.glTexImage2D(
            GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8,
            targetW, targetH, 0,
            GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null
        )
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)

        val rboIds = IntArray(1)
        GLES30.glGenRenderbuffers(1, rboIds, 0)
        val rbo = rboIds[0]
        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, rbo)
        GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT16, targetW, targetH)
        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, 0)

        val fboIds = IntArray(1)
        GLES30.glGenFramebuffers(1, fboIds, 0)
        val fbo = fboIds[0]
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
        GLES30.glFramebufferTexture2D(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0,
            GLES30.GL_TEXTURE_2D, tex, 0
        )
        GLES30.glFramebufferRenderbuffer(
            GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT,
            GLES30.GL_RENDERBUFFER, rbo
        )

        val status = GLES30.glCheckFramebufferStatus(GLES30.GL_FRAMEBUFFER)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)

        if (status != GLES30.GL_FRAMEBUFFER_COMPLETE) {
            GLES30.glDeleteFramebuffers(1, fboIds, 0)
            GLES30.glDeleteRenderbuffers(1, rboIds, 0)
            GLES30.glDeleteTextures(1, texIds, 0)
            return false
        }

        fboId = fbo
        fboColorTex = tex
        fboDepthRbo = rbo
        fboWidth = targetW
        fboHeight = targetH
        return true
    }

    private fun releaseScaleFbo() {
        if (fboId != 0) {
            GLES30.glDeleteFramebuffers(1, intArrayOf(fboId), 0)
            fboId = 0
        }
        if (fboDepthRbo != 0) {
            GLES30.glDeleteRenderbuffers(1, intArrayOf(fboDepthRbo), 0)
            fboDepthRbo = 0
        }
        if (fboColorTex != 0) {
            GLES30.glDeleteTextures(1, intArrayOf(fboColorTex), 0)
            fboColorTex = 0
        }
        fboWidth = 0
        fboHeight = 0
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNs = now
        animTime += dt

        ensureTextures()
        val state = matchState
        val gfx = graphicsSettings
        val timeOfDay = if (isCustomizationPreview) TimeOfDay.NIGHT else (state?.timeOfDay ?: TimeOfDay.NIGHT)

        // Frame pacing cap for battery/thermal optimization on 6GB RAM phones
        val targetFps = gfx.targetFps
        if (targetFps > 0 && targetFps < 60) {
            val minFrameMs = 1000L / targetFps
            val elapsedMs = (System.nanoTime() - now) / 1_000_000L
            if (elapsedMs < minFrameMs) {
                try { Thread.sleep((minFrameMs - elapsedMs).coerceAtMost(28L)) } catch (_: Exception) {}
            }
        }

        val useFbo = ensureScaleFbo(gfx.resolutionScale)
        if (useFbo) {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fboId)
            GLES30.glViewport(0, 0, fboWidth, fboHeight)
        } else {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
        }

        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val camPos = setupCamera(state)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        drawSkyDome(timeOfDay)

        GLES30.glUseProgram(mainProgram)
        GLES30.glUniform3f(uCamPos, camPos.x, camPos.y, camPos.z)
        applyLightingUniforms(timeOfDay)

        if (isCustomizationPreview) {
            drawCustomizationStage()
        } else {
            drawStadiumEnvironment(state, gfx, timeOfDay)
            drawStumpsAndBails(state)
            drawPlayers(state, gfx)
            drawBallAndEffects(state, gfx)
        }

        if (useFbo) {
            GLES30.glBindFramebuffer(GLES30.GL_READ_FRAMEBUFFER, fboId)
            GLES30.glBindFramebuffer(GLES30.GL_DRAW_FRAMEBUFFER, 0)
            GLES30.glBlitFramebuffer(
                0, 0, fboWidth, fboHeight,
                0, 0, surfaceWidth, surfaceHeight,
                GLES30.GL_COLOR_BUFFER_BIT,
                GLES30.GL_LINEAR
            )
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
            GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
        }
    }

    private fun setupCamera(state: MatchState?): Vec3 {
        if (isCustomizationPreview) {
            val ang = previewTurntableAngle
            val dist = 3.7f
            val cx = sin(ang) * dist
            val cz = cos(ang) * dist
            Matrix.setLookAtM(viewMatrix, 0, cx, 1.48f, cz, 0f, 1.02f, 0f, 0f, 1f, 0f)
            return Vec3(cx, 1.48f, cz)
        }

        val cam = if (state == null) {
            Pair(Vec3(cos(animTime * 0.14f) * 32f, 14f, sin(animTime * 0.14f) * 32f), Vec3(0f, 1f, 0f))
        } else when (state.phase) {
            MatchPhase.INTRO, MatchPhase.TOSS -> {
                val a = animTime * 0.25f
                Pair(Vec3(sin(a) * 34f, 13.5f, cos(a) * 34f), Vec3(0f, 1f, 0f))
            }
            MatchPhase.FIELDING -> {
                val bp = state.ballPos
                Pair(
                    Vec3(bp.x * 0.35f + 6f, 10.5f + bp.y * 0.45f, bp.z * 0.25f - 24f),
                    Vec3(bp.x, bp.y.coerceAtLeast(0.5f), bp.z)
                )
            }
            MatchPhase.DRS_REVIEW -> {
                Pair(Vec3(2.8f, 1.45f, -5.2f), Vec3(0f, 0.52f, -10.0f))
            }
            MatchPhase.REPLAY -> {
                val bp = state.ballPos
                Pair(Vec3(-7.5f, 3.2f, bp.z + 5.5f), bp)
            }
            else -> when (graphicsSettings.cameraMode) {
                CameraMode.BROADCAST -> {
                    if (state.isUserBatting) {
                        Pair(Vec3(0.18f, 2.55f, -16.2f), Vec3(0f, 0.9f, 5.5f))
                    } else {
                        Pair(Vec3(0.45f, 3.1f, 17.5f), Vec3(0f, 0.85f, -8.5f))
                    }
                }
                CameraMode.BATTING_BEHIND -> Pair(Vec3(0.25f, 1.95f, -13.6f), Vec3(0f, 1.0f, 7.0f))
                CameraMode.CLOSE_BOWL -> Pair(Vec3(0.5f, 2.4f, 14.8f), Vec3(0f, 0.9f, -9.2f))
                CameraMode.STADIUM_HIGH -> Pair(Vec3(16f, 16f, -26f), Vec3(0f, 0.5f, 0f))
            }
        }
        val pos = cam.first
        val look = cam.second
        Matrix.setLookAtM(viewMatrix, 0, pos.x, pos.y, pos.z, look.x, look.y, look.z, 0f, 1f, 0f)
        return pos
    }

    private fun drawSkyDome(timeOfDay: TimeOfDay) {
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glUseProgram(skyProgram)
        when (timeOfDay) {
            TimeOfDay.DAY -> {
                GLES30.glUniform3f(sZenith, 0.14f, 0.42f, 0.82f)
                GLES30.glUniform3f(sHorizon, 0.72f, 0.84f, 0.96f)
                GLES30.glUniform3f(sSunDir, 0.45f, 0.78f, 0.35f)
                GLES30.glUniform3f(sSunCol, 1.0f, 0.96f, 0.85f)
            }
            TimeOfDay.EVENING -> {
                GLES30.glUniform3f(sZenith, 0.16f, 0.19f, 0.46f)
                GLES30.glUniform3f(sHorizon, 0.95f, 0.48f, 0.24f)
                GLES30.glUniform3f(sSunDir, 0.75f, 0.16f, 0.55f)
                GLES30.glUniform3f(sSunCol, 1.0f, 0.65f, 0.30f)
            }
            TimeOfDay.NIGHT -> {
                GLES30.glUniform3f(sZenith, 0.02f, 0.04f, 0.11f)
                GLES30.glUniform3f(sHorizon, 0.08f, 0.13f, 0.25f)
                GLES30.glUniform3f(sSunDir, 0.3f, 0.6f, 0.5f)
                GLES30.glUniform3f(sSunCol, 0.35f, 0.48f, 0.75f)
            }
        }
        GlMath.setTrs(modelMatrix, 0f, 0f, 0f, sx = 240f, sy = 240f, sz = 240f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(sMVP, 1, false, mvpMatrix, 0)
        sphereMesh.draw()
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun applyLightingUniforms(timeOfDay: TimeOfDay) {
        when (timeOfDay) {
            TimeOfDay.DAY -> {
                GLES30.glUniform3f(uLightDir, 0.45f, 0.82f, 0.35f)
                GLES30.glUniform3f(uLightCol, 1.0f, 0.97f, 0.90f)
                GLES30.glUniform3f(uSkyCol, 0.58f, 0.76f, 0.98f)
                GLES30.glUniform3f(uGroundAmb, 0.18f, 0.34f, 0.16f)
                GLES30.glUniform3f(uFogCol, 0.68f, 0.80f, 0.93f)
                GLES30.glUniform1f(uFogDens, 0.0028f)
                GLES30.glUniform1f(uNight, 0.0f)
            }
            TimeOfDay.EVENING -> {
                GLES30.glUniform3f(uLightDir, 0.72f, 0.30f, 0.55f)
                GLES30.glUniform3f(uLightCol, 1.0f, 0.66f, 0.34f)
                GLES30.glUniform3f(uSkyCol, 0.48f, 0.36f, 0.56f)
                GLES30.glUniform3f(uGroundAmb, 0.24f, 0.22f, 0.14f)
                GLES30.glUniform3f(uFogCol, 0.58f, 0.36f, 0.28f)
                GLES30.glUniform1f(uFogDens, 0.0042f)
                GLES30.glUniform1f(uNight, 0.55f)
            }
            TimeOfDay.NIGHT -> {
                GLES30.glUniform3f(uLightDir, 0.25f, 0.88f, 0.35f)
                GLES30.glUniform3f(uLightCol, 0.88f, 0.92f, 1.0f)
                GLES30.glUniform3f(uSkyCol, 0.18f, 0.25f, 0.42f)
                GLES30.glUniform3f(uGroundAmb, 0.08f, 0.18f, 0.10f)
                GLES30.glUniform3f(uFogCol, 0.07f, 0.11f, 0.20f)
                GLES30.glUniform1f(uFogDens, 0.0048f)
                GLES30.glUniform1f(uNight, 1.0f)
            }
        }
    }

    private fun drawMesh(
        mesh: GlMesh,
        colorHex: Long,
        alpha: Float = 1f,
        texId: Int = 0,
        spec: Float = 0.15f,
        shine: Float = 24f,
        emissive: Float = 0f
    ) {
        val r = ((colorHex shr 16) and 0xFF) / 255f
        val g = ((colorHex shr 8) and 0xFF) / 255f
        val b = (colorHex and 0xFF) / 255f
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMVP, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES30.glUniform4f(uColor, r, g, b, alpha)
        GLES30.glUniform1f(uSpec, spec)
        GLES30.glUniform1f(uShine, shine)
        GLES30.glUniform1f(uEmissive, emissive)
        if (texId != 0) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texId)
            GLES30.glUniform1i(uTex, 0)
            GLES30.glUniform1i(uUseTex, 1)
        } else {
            GLES30.glUniform1i(uUseTex, 0)
        }
        mesh.draw()
    }

    private fun drawCustomizationStage() {
        // Glossy stadium pedestal
        GlMath.setTrs(modelMatrix, 0f, -0.14f, 0f, sx = 2.6f, sy = 0.28f, sz = 2.6f)
        drawMesh(cylMesh, 0xFF131E33L, spec = 0.55f, shine = 48f)
        GlMath.setTrs(modelMatrix, 0f, 0.01f, 0f, sx = 2.75f, sy = 0.02f, sz = 2.75f)
        drawMesh(circle30Mesh, 0xFF22C55EL, emissive = 0.45f)
        GlMath.setTrs(modelMatrix, 0f, -0.02f, 0f, sx = 45f, sy = 1f, sz = 45f)
        drawMesh(groundMesh, 0xFF0B1220L, spec = 0.25f, shine = 18f)

        val player = previewPlayer
        if (player != null) {
            drawArticulatedPlayer(
                pos = Vec3(0f, 0f, 0f),
                facingDeg = 0f,
                jerseyHex = previewTeamPrimaryHex,
                trouserHex = previewTeamSecondaryHex,
                appearance = player.appearance,
                hasBat = true,
                hasHelmet = false, // show hairstyle/face clearly in customizer!
                hasPads = true,
                swingProgress = 0.08f,
                shotType = ShotType.COVER_DRIVE,
                runPhase = 0f,
                umpSignal = UmpireSignal.NONE,
                shadowQuality = 2
            )
        }
    }

    private fun drawStadiumEnvironment(state: MatchState?, gfx: GraphicsSettings, timeOfDay: TimeOfDay) {
        // Lush striped outfield
        GlMath.setTrs(modelMatrix, 0f, 0f, 0f, sx = 148f, sy = 1f, sz = 148f)
        drawMesh(groundMesh, 0xFFFFFFFFL, texId = texGrass, spec = 0.14f, shine = 12f)

        // 22-yard cricket pitch with creases
        GlMath.setTrs(modelMatrix, 0f, 0.015f, 0f, sx = 3.05f, sy = 1f, sz = 22.8f)
        drawMesh(pitchMesh, 0xFFFFFFFFL, texId = texPitch, spec = 0.10f, shine = 8f)

        // 30-yard circle & boundary rope
        GlMath.setTrs(modelMatrix, 0f, 0.02f, 0f)
        drawMesh(circle30Mesh, 0xFFF8FAFC, alpha = 0.72f)
        GlMath.setTrs(modelMatrix, 0f, 0.04f, 0f)
        drawMesh(boundaryRopeMesh, 0xFFF59E0BL, emissive = if (timeOfDay == TimeOfDay.NIGHT) 0.4f else 0.1f)

        // LED Perimeter Advertising Boards
        GlMath.setTrs(modelMatrix, 0f, 0f, 0f)
        drawMesh(adBoardMesh, 0xFFFFFFFFL, texId = texAdBoard, emissive = 0.48f)

        // Stadium seating bowl & crowd wave animation
        val excitement = state?.crowdExcitement ?: 0.15f
        val crowdBounce = sin(animTime * (3.2f + excitement * 7.5f)) * (0.04f + excitement * 0.24f)
        GlMath.setTrs(modelMatrix, 0f, 0f + crowdBounce.coerceAtLeast(0f), 0f)
        drawMesh(lowerBowlMesh, 0xFFFFFFFFL, texId = texCrowd, spec = 0.05f, shine = 8f)
        if (gfx.crowdQuality >= 1) {
            GlMath.setTrs(modelMatrix, 0f, 11.2f + (if (gfx.crowdQuality >= 2) crowdBounce * 0.6f else 0f), 0f)
            drawMesh(upperBowlMesh, 0xFFDDE3F0L, texId = texCrowd, spec = 0.05f, shine = 8f)
        }
        // Stadium roof canopy
        GlMath.setTrs(modelMatrix, 0f, 25.0f, 0f)
        drawMesh(roofMesh, 0xFF1F2937L, spec = 0.3f, shine = 20f)

        // Sight screens behind both ends
        for (sz in listOf(-60f, 60f)) {
            GlMath.setTrs(modelMatrix, 0f, 2.8f, sz, sx = 12f, sy = 5.4f, sz = 0.4f)
            drawMesh(boxMesh, 0xFFF8FAFC, emissive = 0.15f)
        }

        // 4 Stadium Floodlight Towers
        val towerEmissive = if (timeOfDay == TimeOfDay.DAY) 0.15f else 1.0f
        val towerCoords = listOf(Pair(56f, 56f), Pair(-56f, 56f), Pair(56f, -56f), Pair(-56f, -56f))
        for ((tx, tz) in towerCoords) {
            GlMath.setTrs(modelMatrix, tx, 20f, tz, sx = 2.0f, sy = 40f, sz = 2.0f)
            drawMesh(boxMesh, 0xFF475569L, spec = 0.4f)
            // Light head facing pitch
            val rotY = Math.toDegrees(kotlin.math.atan2(-tx.toDouble(), -tz.toDouble())).toFloat()
            GlMath.setTrs(modelMatrix, tx, 40.5f, tz, ryDeg = rotY, rxDeg = 22f, sx = 9.5f, sy = 5.0f, sz = 1.2f)
            drawMesh(boxMesh, 0xFFFFFBEBL, emissive = towerEmissive)
        }

        // Interactive Bowling Pitch Aim Reticle
        if (state != null && !state.isUserBatting && state.phase == MatchPhase.DELIVERY_AIM) {
            val pulse = 0.36f + 0.08f * sin(animTime * 6f)
            GlMath.setTrs(modelMatrix, state.aimX, 0.05f, state.aimZ, sx = pulse, sy = 0.04f, sz = pulse)
            drawMesh(cylMesh, 0xFF22C55EL, alpha = 0.85f, emissive = 0.85f)
            GlMath.setTrs(modelMatrix, state.aimX, 0.06f, state.aimZ, sx = 0.16f, sy = 0.05f, sz = 0.16f)
            drawMesh(cylMesh, 0xFFF59E0BL, emissive = 0.9f)
        }
    }

    private fun drawStumpsAndBails(state: MatchState?) {
        val broken = state?.stumpsBroken == true
        // Striker end stumps (-10.06)
        val stumpTilt = if (broken) 26f else 0f
        val xs = listOf(-0.11f, 0f, 0.11f)
        for ((i, x) in xs.withIndex()) {
            val tilt = if (broken && i == 1) -stumpTilt else if (broken && i == 2) stumpTilt else 0f
            GlMath.setTrs(modelMatrix, x, 0.36f, -10.06f, rxDeg = tilt * 0.7f, rzDeg = tilt, sx = 0.036f, sy = 0.72f, sz = 0.036f)
            drawMesh(cylMesh, 0xFFE6BE8AL, spec = 0.2f)
        }
        // Bails at striker end
        val bl = state?.bailLeftPos ?: Vec3(-0.06f, 0.725f, -10.06f)
        val br = state?.bailRightPos ?: Vec3(0.06f, 0.725f, -10.06f)
        val bEmissive = if (broken) 0.95f else 0.15f
        val bColor = if (broken) 0xFFEF4444L else 0xFFFDE68AL
        GlMath.setTrs(modelMatrix, bl.x, bl.y, bl.z, rzDeg = if (broken) 48f else 90f, sx = 0.025f, sy = 0.11f, sz = 0.025f)
        drawMesh(cylMesh, bColor, emissive = bEmissive)
        GlMath.setTrs(modelMatrix, br.x, br.y, br.z, rzDeg = if (broken) -62f else 90f, sx = 0.025f, sy = 0.11f, sz = 0.025f)
        drawMesh(cylMesh, bColor, emissive = bEmissive)

        // Bowler end stumps (+10.06)
        for (x in xs) {
            GlMath.setTrs(modelMatrix, x, 0.36f, 10.06f, sx = 0.036f, sy = 0.72f, sz = 0.036f)
            drawMesh(cylMesh, 0xFFE6BE8AL, spec = 0.2f)
        }
        GlMath.setTrs(modelMatrix, 0f, 0.725f, 10.06f, rzDeg = 90f, sx = 0.025f, sy = 0.23f, sz = 0.025f)
        drawMesh(cylMesh, 0xFFFDE68AL)
    }

    private fun drawPlayers(state: MatchState?, gfx: GraphicsSettings) {
        val inv = state?.activeInnings
        val isWhite = state?.format?.whiteKit == true
        val batColor = if (isWhite) 0xFFF8FAFC else (inv?.battingTeam?.primaryColorHex ?: 0xFF1D4ED8L)
        val batTrouser = if (isWhite) 0xFFE2E8F0L else (inv?.battingTeam?.secondaryColorHex ?: 0xFF0F2B70L)
        val bowlColor = if (isWhite) 0xFFF8FAFC else (inv?.bowlingTeam?.primaryColorHex ?: 0xFFEAB308L)
        val bowlTrouser = if (isWhite) 0xFFE2E8F0L else (inv?.bowlingTeam?.secondaryColorHex ?: 0xFF14532DL)

        val striker = inv?.batters?.getOrNull(inv.strikerIdx)?.player
        val nonStriker = inv?.batters?.getOrNull(inv.nonStrikerIdx)?.player
        val bowler = inv?.bowlers?.getOrNull(inv.currentBowlerIdx)?.player

        // Striker batsman
        drawArticulatedPlayer(
            pos = Vec3(0.28f, 0f, -8.85f),
            facingDeg = -18f,
            jerseyHex = batColor,
            trouserHex = batTrouser,
            appearance = striker?.appearance ?: PlayerAppearance(),
            hasBat = true,
            hasHelmet = true,
            hasPads = true,
            swingProgress = state?.batterSwingProgress ?: 0f,
            shotType = state?.activeShot ?: ShotType.COVER_DRIVE,
            runPhase = 0f,
            umpSignal = UmpireSignal.NONE,
            shadowQuality = gfx.shadowQuality
        )

        // Non-striker batsman
        drawArticulatedPlayer(
            pos = Vec3(-0.85f, 0f, 8.9f),
            facingDeg = 180f,
            jerseyHex = batColor,
            trouserHex = batTrouser,
            appearance = nonStriker?.appearance ?: PlayerAppearance(skinToneHex = 0xFF9C5F38L),
            hasBat = true,
            hasHelmet = true,
            hasPads = true,
            swingProgress = 0f,
            shotType = ShotType.DEFENCE,
            runPhase = 0f,
            umpSignal = UmpireSignal.NONE,
            shadowQuality = gfx.shadowQuality
        )

        // Bowler with live run-up stride & arm action
        val runP = state?.bowlerRunProgress ?: 0f
        val bowlerZ = GlMath.lerp(18.5f, 9.6f, runP)
        drawArticulatedPlayer(
            pos = Vec3(0.45f, 0f, bowlerZ),
            facingDeg = 180f,
            jerseyHex = bowlColor,
            trouserHex = bowlTrouser,
            appearance = bowler?.appearance ?: PlayerAppearance(),
            hasBat = false,
            hasHelmet = false,
            hasPads = false,
            swingProgress = 0f,
            shotType = ShotType.DEFENCE,
            runPhase = if (state?.phase == MatchPhase.BOWL_RUNUP) runP * 14f else 0f,
            umpSignal = UmpireSignal.NONE,
            shadowQuality = gfx.shadowQuality,
            isBowling = (state?.phase == MatchPhase.BOWL_RUNUP && runP > 0.65f)
        )

        // Wicketkeeper
        val keeperX = state?.keeperDiveX ?: 0f
        drawArticulatedPlayer(
            pos = Vec3(keeperX, 0f, -12.6f),
            facingDeg = 0f,
            jerseyHex = bowlColor,
            trouserHex = bowlTrouser,
            appearance = PlayerAppearance(skinToneHex = 0xFFC68652L),
            hasBat = false,
            hasHelmet = true,
            hasPads = true,
            swingProgress = 0f,
            shotType = ShotType.DEFENCE,
            runPhase = 0f,
            umpSignal = UmpireSignal.NONE,
            shadowQuality = gfx.shadowQuality,
            isCrouching = true
        )

        // 9 Outfielders (one sprints after ball in FIELDING phase)
        val chasingIdx = state?.activeFielderIdx ?: -1
        for (i in fielderBaseCoords.indices) {
            val base = fielderBaseCoords[i]
            val fPos = if (state?.phase == MatchPhase.FIELDING && i == chasingIdx) state.fielderChasePos else base
            val face = Math.toDegrees(kotlin.math.atan2(-fPos.x.toDouble(), (-8.8f - fPos.z).toDouble())).toFloat()
            drawArticulatedPlayer(
                pos = fPos,
                facingDeg = face,
                jerseyHex = bowlColor,
                trouserHex = bowlTrouser,
                appearance = PlayerAppearance(skinToneHex = if (i % 2 == 0) 0xFFB07144L else 0xFFE0AC86L),
                hasBat = false,
                hasHelmet = false,
                hasPads = false,
                swingProgress = 0f,
                shotType = ShotType.DEFENCE,
                runPhase = if (i == chasingIdx && state?.phase == MatchPhase.FIELDING) animTime * 11f else 0f,
                umpSignal = UmpireSignal.NONE,
                shadowQuality = gfx.shadowQuality
            )
        }

        // Standing Umpire (white coat, dark trousers)
        drawArticulatedPlayer(
            pos = Vec3(0f, 0f, 12.2f),
            facingDeg = 180f,
            jerseyHex = 0xFFF8FAFC,
            trouserHex = 0xFF1E293BL,
            appearance = PlayerAppearance(skinToneHex = 0xFFD2996CL),
            hasBat = false,
            hasHelmet = false,
            hasPads = false,
            swingProgress = 0f,
            shotType = ShotType.DEFENCE,
            runPhase = 0f,
            umpSignal = state?.umpSignal ?: UmpireSignal.NONE,
            shadowQuality = gfx.shadowQuality
        )
    }

    private fun drawArticulatedPlayer(
        pos: Vec3,
        facingDeg: Float,
        jerseyHex: Long,
        trouserHex: Long,
        appearance: PlayerAppearance,
        hasBat: Boolean,
        hasHelmet: Boolean,
        hasPads: Boolean,
        swingProgress: Float,
        shotType: ShotType,
        runPhase: Float,
        umpSignal: UmpireSignal,
        shadowQuality: Int,
        isCrouching: Boolean = false,
        isBowling: Boolean = false
    ) {
        val crouchY = if (isCrouching) -0.22f else 0f
        val rad = Math.toRadians(facingDeg.toDouble())
        val stride = if (runPhase > 0f) sin(runPhase) * 28f else 0f

        // Soft projected ground shadow
        if (shadowQuality > 0) {
            GlMath.setTrs(modelMatrix, pos.x, 0.025f, pos.z, sx = 0.85f, sy = 0.01f, sz = 0.72f)
            drawMesh(cylMesh, 0xFF000000L, alpha = if (shadowQuality >= 2) 0.42f else 0.28f)
        }

        fun placePart(
            localX: Float, localY: Float, localZ: Float,
            rx: Float, ry: Float, rz: Float,
            sx: Float, sy: Float, sz: Float,
            color: Long,
            mesh: GlMesh = boxMesh,
            spec: Float = 0.16f
        ) {
            val wx = pos.x + (localX * cos(rad) + localZ * sin(rad)).toFloat()
            val wz = pos.z + (-localX * sin(rad) + localZ * cos(rad)).toFloat()
            GlMath.setTrs(modelMatrix, wx, pos.y + localY + crouchY, wz, rxDeg = rx, ryDeg = facingDeg + ry, rzDeg = rz, sx = sx, sy = sy, sz = sz)
            drawMesh(mesh, color, spec = spec)
        }

        // Legs & Pads
        val legColor = if (hasPads) 0xFFF1F5F9L else trouserHex
        placePart(-0.13f, 0.44f, 0f, stride, 0f, 0f, 0.17f, 0.78f, 0.18f, legColor)
        placePart(0.13f, 0.44f, 0f, -stride, 0f, 0f, 0.17f, 0.78f, 0.18f, legColor)
        // Shoes
        placePart(-0.13f, 0.06f, 0.06f, 0f, 0f, 0f, 0.15f, 0.10f, 0.25f, appearance.shoeColorHex, spec = 0.35f)
        placePart(0.13f, 0.06f, 0.06f, 0f, 0f, 0f, 0.15f, 0.10f, 0.25f, appearance.shoeColorHex, spec = 0.35f)
        // Torso / Jersey + accent stripe
        placePart(0f, 1.14f, 0f, if (isCrouching) 22f else 0f, 0f, 0f, 0.44f, 0.64f, 0.26f, jerseyHex, spec = 0.14f)
        placePart(0f, 1.16f, 0.135f, if (isCrouching) 22f else 0f, 0f, 0f, 0.38f, 0.12f, 0.02f, appearance.jerseyAccentHex)

        // Head & Face
        placePart(0f, 1.62f, 0f, 0f, 0f, 0f, 0.24f, 0.27f, 0.24f, appearance.skinToneHex, sphereMesh, spec = 0.22f)
        if (hasHelmet) {
            placePart(0f, 1.66f, 0f, 0f, 0f, 0f, 0.27f, 0.23f, 0.28f, jerseyHex, sphereMesh, spec = 0.52f)
            placePart(0f, 1.56f, 0.16f, 10f, 0f, 0f, 0.22f, 0.06f, 0.08f, 0xFF0F172AL)
        } else {
            // Hairstyle silhouettes
            val hairH = when (appearance.hairStyle) {
                HairStyle.LONG -> 0.18f
                HairStyle.SPIKY -> 0.14f
                else -> 0.10f
            }
            placePart(0f, 1.72f, -0.02f, 0f, 0f, 0f, 0.25f, hairH, 0.25f, appearance.hairColorHex, sphereMesh)
        }

        // Arms & Umpire Signals / Bowling Action / Batting Swing
        val leftArmRx = when {
            umpSignal == UmpireSignal.SIX || umpSignal == UmpireSignal.WIDE -> -155f
            umpSignal == UmpireSignal.OUT -> -165f
            isBowling -> -runPhase * 25f
            swingProgress > 0f -> -35f - sin(swingProgress * Math.PI).toFloat() * 55f
            else -> -stride
        }
        val rightArmRx = when {
            umpSignal == UmpireSignal.SIX || umpSignal == UmpireSignal.WIDE -> -155f
            umpSignal == UmpireSignal.FOUR -> -90f
            isBowling -> runPhase * 42f
            swingProgress > 0f -> -30f - sin(swingProgress * Math.PI).toFloat() * 68f
            else -> stride
        }
        val armRzL = if (umpSignal == UmpireSignal.WIDE) 82f else 0f
        val armRzR = if (umpSignal == UmpireSignal.WIDE) -82f else 0f

        placePart(-0.30f, 1.18f, 0.05f, leftArmRx, 0f, armRzL, 0.13f, 0.54f, 0.13f, appearance.skinToneHex)
        placePart(0.30f, 1.18f, 0.05f, rightArmRx, 0f, armRzR, 0.13f, 0.54f, 0.13f, appearance.skinToneHex)

        // Gloves
        if (hasBat) {
            val gloveCol = appearance.gloveColorHex
            placePart(-0.24f, 0.96f, 0.18f, 0f, 0f, 0f, 0.12f, 0.11f, 0.12f, gloveCol, sphereMesh)
            placePart(0.24f, 0.96f, 0.18f, 0f, 0f, 0f, 0.12f, 0.11f, 0.12f, gloveCol, sphereMesh)

            // Cricket bat blade + handle + grip
            val swingAngle = sin(swingProgress * Math.PI).toFloat() * when (shotType) {
                ShotType.PULL, ShotType.HOOK, ShotType.SWEEP -> 110f
                ShotType.COVER_DRIVE, ShotType.STRAIGHT_DRIVE, ShotType.LOFTED -> 85f
                else -> 40f
            }
            val batYaw = when (shotType) {
                ShotType.PULL, ShotType.HOOK -> -48f
                ShotType.COVER_DRIVE, ShotType.CUT -> 36f
                else -> 0f
            }
            placePart(0.18f, 0.65f, 0.28f + swingProgress * 0.25f, -20f - swingAngle, batYaw, 0f, 0.115f, 0.62f, 0.045f, appearance.batWood.colorHex, spec = 0.28f)
            placePart(0.18f, 1.06f, 0.26f + swingProgress * 0.15f, -20f - swingAngle, batYaw, 0f, 0.036f, 0.28f, 0.036f, appearance.batWood.gripHex, cylMesh)
        }
    }

    private fun drawBallAndEffects(state: MatchState?, gfx: GraphicsSettings) {
        val bp = state?.ballPos ?: Vec3(0f, 1.85f, 10f)
        val isRed = state?.format?.usesRedBall == true
        val ballColor = if (isRed) 0xFF991B1BL else 0xFFF8FAFC

        // Ball shadow on turf
        if (gfx.shadowQuality > 0) {
            val shadowSize = (0.14f - bp.y * 0.01f).coerceIn(0.06f, 0.16f)
            GlMath.setTrs(modelMatrix, bp.x, 0.03f, bp.z, sx = shadowSize * 2f, sy = 0.01f, sz = shadowSize * 2f)
            drawMesh(cylMesh, 0xFF000000L, alpha = 0.45f)
        }

        // Ball trail ribbons
        val trail = state?.ballTrail.orEmpty()
        for (i in trail.indices) {
            val tp = trail[i]
            val f = (i + 1).toFloat() / trail.size.coerceAtLeast(1)
            val s = 0.04f + f * 0.06f
            GlMath.setTrs(modelMatrix, tp.x, tp.y, tp.z, sx = s, sy = s, sz = s)
            drawMesh(sphereMesh, if (isRed) 0xFFEF4444L else 0xFFF59E0BL, alpha = f * 0.42f, emissive = 0.7f)
        }

        // Main cricket ball
        GlMath.setTrs(modelMatrix, bp.x, bp.y, bp.z, rxDeg = animTime * 720f, sx = 0.11f, sy = 0.11f, sz = 0.11f)
        drawMesh(sphereMesh, ballColor, spec = 0.78f, shine = 64f, emissive = if (state?.timeOfDay == TimeOfDay.NIGHT) 0.25f else 0.05f)

        // DRS Hawk-Eye Ball Tracking overlay tubes
        if (state?.phase == MatchPhase.DRS_REVIEW) {
            val pts = state.drsData.trajectoryPoints
            val col = if (state.drsData.verdictOut) 0xFFEF4444L else 0xFF22C55EL
            for (pt in pts) {
                GlMath.setTrs(modelMatrix, pt.x, pt.y, pt.z, sx = 0.09f, sy = 0.09f, sz = 0.09f)
                drawMesh(sphereMesh, col, emissive = 0.95f)
            }
        }
    }
}
