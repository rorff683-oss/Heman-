package com.example.game

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import com.example.data.CarModelType
import com.example.data.TrackId
import com.example.data.TrackTheme
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class RacingRenderer(
    private val engine: RaceEngine,
) : GLSurfaceView.Renderer {

    private var carProgram = 0
    private var worldProgram = 0
    private var skyProgram = 0
    private var spriteProgram = 0

    // Car shader uniforms
    private var cMvp = 0; private var cModel = 0; private var cCamPos = 0
    private var cBase = 0; private var cEmissive = 0; private var cLightDir = 0
    private var cLightCol = 0; private var cAmbSky = 0; private var cAmbGnd = 0
    private var cFogCol = 0; private var cFogStart = 0; private var cFogEnd = 0
    private var cShininess = 0; private var cSpec = 0; private var cRim = 0
    private var cPos = 0; private var cNorm = 0; private var cUv = 0

    // World shader uniforms
    private var wMvp = 0; private var wModel = 0; private var wCamPos = 0
    private var wTex = 0; private var wTint = 0; private var wLightDir = 0
    private var wLightCol = 0; private var wAmbSky = 0; private var wAmbGnd = 0
    private var wFogCol = 0; private var wFogStart = 0; private var wFogEnd = 0
    private var wSpec = 0; private var wEmissiveBoost = 0
    private var wPos = 0; private var wNorm = 0; private var wUv = 0

    // Sky shader uniforms
    private var sVp = 0; private var sZenith = 0; private var sHorizon = 0
    private var sGround = 0; private var sSunDir = 0; private var sSunCol = 0
    private var sTime = 0; private var sStars = 0
    private var sPos = 0

    // Sprite shader uniforms
    private var spMvp = 0; private var spTex = 0; private var spColor = 0
    private var spPos = 0; private var spUv = 0

    // Meshes & textures
    private val carMeshes = mutableMapOf<CarModelType, CarMeshSet>()
    private var loadedTrackId: TrackId? = null
    private var trackMeshes: TrackMeshSet? = null
    private var textures: ProceduralTextures.TextureSet? = null
    private var skyDome: Mesh? = null
    private var shadowQuad: Mesh? = null
    private var billboardQuad: Mesh? = null
    private var waterPlane: Mesh? = null
    private var turntableDisc: Mesh? = null

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempMatrix = FloatArray(16)
    private val skyVpMatrix = FloatArray(16)

    private var aspect = 1.0f
    private var lastFrameMs = 0L

    private class ThemePalette(
        val zenith: FloatArray,
        val horizon: FloatArray,
        val ground: FloatArray,
        val sunDir: FloatArray,
        val sunCol: FloatArray,
        val lightDir: FloatArray,
        val lightCol: FloatArray,
        val ambSky: FloatArray,
        val ambGnd: FloatArray,
        val fogCol: FloatArray,
        val fogStart: Float,
        val fogEnd: Float,
        val roadSpec: Float,
    )

    private fun paletteFor(theme: TrackTheme): ThemePalette = when (theme) {
        TrackTheme.COASTAL_SUNSET -> ThemePalette(
            zenith = floatArrayOf(0.11f, 0.24f, 0.56f),
            horizon = floatArrayOf(0.98f, 0.58f, 0.34f),
            ground = floatArrayOf(0.14f, 0.24f, 0.34f),
            sunDir = floatArrayOf(-0.45f, 0.24f, -0.86f),
            sunCol = floatArrayOf(1.0f, 0.80f, 0.45f),
            lightDir = floatArrayOf(-0.45f, 0.58f, -0.68f),
            lightCol = floatArrayOf(1.0f, 0.86f, 0.68f),
            ambSky = floatArrayOf(0.45f, 0.46f, 0.62f),
            ambGnd = floatArrayOf(0.28f, 0.20f, 0.18f),
            fogCol = floatArrayOf(0.88f, 0.56f, 0.38f),
            fogStart = 120f,
            fogEnd = 470f,
            roadSpec = 0.28f,
        )
        TrackTheme.ALPINE_CANYON -> ThemePalette(
            zenith = floatArrayOf(0.09f, 0.16f, 0.36f),
            horizon = floatArrayOf(0.76f, 0.44f, 0.56f),
            ground = floatArrayOf(0.14f, 0.18f, 0.24f),
            sunDir = floatArrayOf(0.62f, 0.30f, -0.72f),
            sunCol = floatArrayOf(1.0f, 0.72f, 0.64f),
            lightDir = floatArrayOf(0.55f, 0.68f, -0.48f),
            lightCol = floatArrayOf(0.96f, 0.84f, 0.88f),
            ambSky = floatArrayOf(0.42f, 0.48f, 0.66f),
            ambGnd = floatArrayOf(0.20f, 0.22f, 0.26f),
            fogCol = floatArrayOf(0.54f, 0.40f, 0.52f),
            fogStart = 105f,
            fogEnd = 430f,
            roadSpec = 0.22f,
        )
        TrackTheme.NEON_CYBER -> ThemePalette(
            zenith = floatArrayOf(0.02f, 0.03f, 0.09f),
            horizon = floatArrayOf(0.18f, 0.08f, 0.28f),
            ground = floatArrayOf(0.03f, 0.04f, 0.08f),
            sunDir = floatArrayOf(0.0f, 0.16f, -1.0f),
            sunCol = floatArrayOf(0.0f, 0.88f, 1.0f),
            lightDir = floatArrayOf(-0.25f, 0.82f, -0.52f),
            lightCol = floatArrayOf(0.72f, 0.86f, 1.0f),
            ambSky = floatArrayOf(0.24f, 0.34f, 0.52f),
            ambGnd = floatArrayOf(0.22f, 0.09f, 0.24f),
            fogCol = floatArrayOf(0.10f, 0.06f, 0.20f),
            fogStart = 85f,
            fogEnd = 360f,
            roadSpec = 0.68f, // wet reflective cyber asphalt!
        )
    }

    private val showroomPalette = ThemePalette(
        zenith = floatArrayOf(0.04f, 0.06f, 0.14f),
        horizon = floatArrayOf(0.10f, 0.18f, 0.32f),
        ground = floatArrayOf(0.03f, 0.04f, 0.08f),
        sunDir = floatArrayOf(0.35f, 0.52f, 0.78f),
        sunCol = floatArrayOf(0.55f, 0.82f, 1.0f),
        lightDir = floatArrayOf(0.45f, 0.78f, 0.45f),
        lightCol = floatArrayOf(1.0f, 0.96f, 0.92f),
        ambSky = floatArrayOf(0.36f, 0.46f, 0.66f),
        ambGnd = floatArrayOf(0.16f, 0.18f, 0.26f),
        fogCol = floatArrayOf(0.06f, 0.09f, 0.18f),
        fogStart = 18f,
        fogEnd = 65f,
        roadSpec = 0.45f,
    )

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glDisable(GLES20.GL_CULL_FACE) // Safe for double-sided foliage & ribbons
        GLES20.glClearColor(0.04f, 0.06f, 0.12f, 1f)

        carProgram = Shaders.compileProgram(Shaders.LIT_VERT, Shaders.CAR_FRAG)
        cMvp = GLES20.glGetUniformLocation(carProgram, "uMVP")
        cModel = GLES20.glGetUniformLocation(carProgram, "uModel")
        cCamPos = GLES20.glGetUniformLocation(carProgram, "uCamPos")
        cBase = GLES20.glGetUniformLocation(carProgram, "uBaseColor")
        cEmissive = GLES20.glGetUniformLocation(carProgram, "uEmissive")
        cLightDir = GLES20.glGetUniformLocation(carProgram, "uLightDir")
        cLightCol = GLES20.glGetUniformLocation(carProgram, "uLightColor")
        cAmbSky = GLES20.glGetUniformLocation(carProgram, "uAmbientSky")
        cAmbGnd = GLES20.glGetUniformLocation(carProgram, "uAmbientGround")
        cFogCol = GLES20.glGetUniformLocation(carProgram, "uFogColor")
        cFogStart = GLES20.glGetUniformLocation(carProgram, "uFogStart")
        cFogEnd = GLES20.glGetUniformLocation(carProgram, "uFogEnd")
        cShininess = GLES20.glGetUniformLocation(carProgram, "uShininess")
        cSpec = GLES20.glGetUniformLocation(carProgram, "uSpecStrength")
        cRim = GLES20.glGetUniformLocation(carProgram, "uRimStrength")
        cPos = GLES20.glGetAttribLocation(carProgram, "aPos")
        cNorm = GLES20.glGetAttribLocation(carProgram, "aNormal")
        cUv = GLES20.glGetAttribLocation(carProgram, "aUv")

        worldProgram = Shaders.compileProgram(Shaders.LIT_VERT, Shaders.WORLD_FRAG)
        wMvp = GLES20.glGetUniformLocation(worldProgram, "uMVP")
        wModel = GLES20.glGetUniformLocation(worldProgram, "uModel")
        wCamPos = GLES20.glGetUniformLocation(worldProgram, "uCamPos")
        wTex = GLES20.glGetUniformLocation(worldProgram, "uTex")
        wTint = GLES20.glGetUniformLocation(worldProgram, "uTint")
        wLightDir = GLES20.glGetUniformLocation(worldProgram, "uLightDir")
        wLightCol = GLES20.glGetUniformLocation(worldProgram, "uLightColor")
        wAmbSky = GLES20.glGetUniformLocation(worldProgram, "uAmbientSky")
        wAmbGnd = GLES20.glGetUniformLocation(worldProgram, "uAmbientGround")
        wFogCol = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
        wFogStart = GLES20.glGetUniformLocation(worldProgram, "uFogStart")
        wFogEnd = GLES20.glGetUniformLocation(worldProgram, "uFogEnd")
        wSpec = GLES20.glGetUniformLocation(worldProgram, "uSpecStrength")
        wEmissiveBoost = GLES20.glGetUniformLocation(worldProgram, "uEmissiveBoost")
        wPos = GLES20.glGetAttribLocation(worldProgram, "aPos")
        wNorm = GLES20.glGetAttribLocation(worldProgram, "aNormal")
        wUv = GLES20.glGetAttribLocation(worldProgram, "aUv")

        skyProgram = Shaders.compileProgram(Shaders.SKY_VERT, Shaders.SKY_FRAG)
        sVp = GLES20.glGetUniformLocation(skyProgram, "uVP")
        sZenith = GLES20.glGetUniformLocation(skyProgram, "uZenith")
        sHorizon = GLES20.glGetUniformLocation(skyProgram, "uHorizon")
        sGround = GLES20.glGetUniformLocation(skyProgram, "uGround")
        sSunDir = GLES20.glGetUniformLocation(skyProgram, "uSunDir")
        sSunCol = GLES20.glGetUniformLocation(skyProgram, "uSunColor")
        sTime = GLES20.glGetUniformLocation(skyProgram, "uTime")
        sStars = GLES20.glGetUniformLocation(skyProgram, "uStars")
        sPos = GLES20.glGetAttribLocation(skyProgram, "aPos")

        spriteProgram = Shaders.compileProgram(Shaders.SPRITE_VERT, Shaders.SPRITE_FRAG)
        spMvp = GLES20.glGetUniformLocation(spriteProgram, "uMVP")
        spTex = GLES20.glGetUniformLocation(spriteProgram, "uTex")
        spColor = GLES20.glGetUniformLocation(spriteProgram, "uColor")
        spPos = GLES20.glGetAttribLocation(spriteProgram, "aPos")
        spUv = GLES20.glGetAttribLocation(spriteProgram, "aUv")

        // Build all 3 supercars once
        carMeshes.clear()
        CarModelType.entries.forEach { carMeshes[it] = GeometryFactory.buildCar(it) }
        skyDome = GeometryFactory.buildSkyDome()
        shadowQuad = GeometryFactory.buildUnitQuadXZ()
        billboardQuad = GeometryFactory.buildUnitBillboard()
        turntableDisc = GeometryFactory.buildTurntableDisc()
        loadedTrackId = null
        ensureTrackResources()
        lastFrameMs = SystemClock.elapsedRealtime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    private fun ensureTrackResources() {
        val currentId = engine.track.trackId
        if (loadedTrackId == currentId && textures != null && trackMeshes != null) return
        loadedTrackId = currentId
        textures = ProceduralTextures.createAll(currentId)
        trackMeshes = GeometryFactory.buildTrackMeshes(engine.track)
        val cx = engine.track.samples.map { it.pos.x }.average().toFloat()
        val cz = engine.track.samples.map { it.pos.z }.average().toFloat()
        waterPlane = GeometryFactory.buildWaterPlane(cx, cz)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = SystemClock.elapsedRealtime()
        val dt = ((now - lastFrameMs) / 1000f).coerceIn(0.001f, 0.05f)
        lastFrameMs = now

        engine.update(dt)
        ensureTrackResources()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        synchronized(engine.stateLock) {
            if (engine.sceneMode == SceneMode.SHOWROOM) {
                renderShowroom()
            } else {
                renderRaceScene()
            }
        }
    }

    private fun renderShowroom() {
        val p = showroomPalette
        // Wide graceful framing for both portrait & landscape
        val fov = if (aspect < 1f) 50f else 42f
        val camDist = if (aspect < 1f) 8.4f else 6.8f
        val camPos = Vec3(0f, 2.35f, camDist)
        val camTarget = Vec3(0f, 0.45f, 0f)
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.2f, 1200f)
        Matrix.setLookAtM(viewMatrix, 0, camPos.x, camPos.y, camPos.z, camTarget.x, camTarget.y, camTarget.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        drawSkyDome(p, stars = 0.35f)

        val tex = textures ?: return
        val disc = turntableDisc ?: return
        GLES20.glUseProgram(worldProgram)
        setWorldLighting(p, camPos)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, 0f, -0.02f, 0f)
        Matrix.rotateM(modelMatrix, 0, (engine.showroomYaw * 180f / PI.toFloat()), 0f, 1f, 0f)
        drawWorldMesh(disc, tex.turntable, 1f, 1f, 1f, spec = 0.72f, emissiveBoost = 0.42f)

        // Subtle outer studio glow halo under turntable & car livery underglow
        val liv = engine.selectedLivery
        val pulse = 0.85f + 0.15f * sin(SystemClock.elapsedRealtime() * 0.003f).toFloat()
        drawAdditiveGroundGlow(0f, 0.002f, 0f, 0f, 10.6f * pulse, 10.6f * pulse, 0.0f, 0.78f, 1.0f, 0.18f)
        drawDropShadow(0f, 0.01f, 0f, engine.showroomYaw, 1.06f)
        drawAdditiveGroundGlow(0f, 0.018f, 0f, engine.showroomYaw, 3.1f, 5.5f, liv.r, liv.g, liv.b, 0.32f * pulse)

        val demoCar = CarState(
            name = "SHOWROOM",
            isPlayer = true,
            modelType = engine.selectedCar,
            livery = engine.selectedLivery,
            uiColor = engine.selectedLivery.color,
            x = 0f, y = 0.02f, z = 0f,
            heading = engine.showroomYaw,
            wheelSpin = 0f,
            nitroActive = false,
            braking = false,
        )
        drawCar(demoCar, p, camPos)

        // Subtle overhead studio rim flare halos framing the car
        drawBillboardGlow(0f, 3.4f, -3.5f, 3.8f, 0.18f, 0.78f, 1.0f, 0.24f, camPos, camTarget)
        drawBillboardGlow(-3.6f, 2.6f, -1.8f, 2.4f, liv.r, liv.g, liv.b, 0.20f, camPos, camTarget)
        drawBillboardGlow(3.6f, 2.6f, -1.8f, 2.4f, 1.0f, 0.22f, 0.35f, 0.18f, camPos, camTarget)
    }

    private fun renderRaceScene() {
        val track = engine.track
        val palette = paletteFor(track.trackId.theme)
        val camPos = engine.camPos
        val camTgt = engine.camTarget
        // Adapt vertical FOV slightly in portrait so the road width stays exciting & clear
        val adjFov = if (aspect < 0.85f) (engine.camFov + 14f).coerceAtMost(96f) else engine.camFov
        Matrix.perspectiveM(projMatrix, 0, adjFov, aspect, 0.35f, 1000f)
        Matrix.setLookAtM(viewMatrix, 0, camPos.x, camPos.y, camPos.z, camTgt.x, camTgt.y, camTgt.z, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        val starStrength = when (track.trackId.theme) {
            TrackTheme.NEON_CYBER -> 0.85f
            TrackTheme.ALPINE_CANYON -> 0.45f
            TrackTheme.COASTAL_SUNSET -> 0.10f
        }
        drawSkyDome(palette, stars = starStrength)

        val tm = trackMeshes ?: return
        val tex = textures ?: return

        // World geometry pass
        GLES20.glUseProgram(worldProgram)
        setWorldLighting(palette, camPos)
        Matrix.setIdentityM(modelMatrix, 0)

        // Water / bay plane with gentle ocean shimmer drift
        waterPlane?.let {
            val tSec = SystemClock.elapsedRealtime() * 0.0007f
            Matrix.setIdentityM(modelMatrix, 0)
            if (track.trackId.theme == TrackTheme.COASTAL_SUNSET) {
                Matrix.translateM(modelMatrix, 0, sin(tSec) * 4.5f, sin(tSec * 1.4f) * 0.18f, cos(tSec) * 3.5f)
            }
            val wt = if (track.trackId.theme == TrackTheme.COASTAL_SUNSET) 1.0f else 0.7f
            drawWorldMesh(it, tex.water, wt, wt, wt, spec = 0.72f, emissiveBoost = 0.10f)
            Matrix.setIdentityM(modelMatrix, 0)
        }

        // Terrain apron
        drawWorldMesh(tm.terrain, tex.terrain, 1f, 1f, 1f, spec = 0.05f, emissiveBoost = 0.0f)

        // Asphalt road ribbon
        drawWorldMesh(tm.road, tex.asphalt, 1f, 1f, 1f, spec = palette.roadSpec, emissiveBoost = 0.05f)

        // Start/finish checkered line
        drawWorldMesh(tm.startLine, tex.checker, 1f, 1f, 1f, spec = 0.15f, emissiveBoost = 0.12f)

        // Raised painted curbs
        drawWorldMesh(tm.curbs, tex.curb, 1f, 1f, 1f, spec = 0.15f, emissiveBoost = 0.08f)

        // Guardrails
        val railTint = if (track.trackId.theme == TrackTheme.NEON_CYBER) floatArrayOf(0.16f, 0.88f, 1.0f) else floatArrayOf(0.80f, 0.84f, 0.90f)
        val railGlow = if (track.trackId.theme == TrackTheme.NEON_CYBER) 0.48f else 0.05f
        drawWorldMesh(tm.guardrails, tex.white, railTint[0], railTint[1], railTint[2], spec = 0.35f, emissiveBoost = railGlow)

        // Gantries
        val gantryGlow = if (track.trackId.theme == TrackTheme.NEON_CYBER) 0.65f else 0.10f
        drawWorldMesh(
            tm.gantryFrames, tex.white,
            if (track.trackId.theme == TrackTheme.NEON_CYBER) 0.15f else 0.86f,
            if (track.trackId.theme == TrackTheme.NEON_CYBER) 0.90f else 0.22f,
            if (track.trackId.theme == TrackTheme.NEON_CYBER) 1.0f else 0.26f,
            spec = 0.4f, emissiveBoost = gantryGlow,
        )
        drawWorldMesh(tm.gantryBanners, tex.checker, 1f, 1f, 1f, spec = 0.25f, emissiveBoost = 0.22f)

        // Props pass with lightweight distance frustum culling
        val cullSq = 360f * 360f
        for (prop in track.props) {
            val dx = prop.x - camPos.x
            val dz = prop.z - camPos.z
            if (dx * dx + dz * dz > cullSq && prop.type != PropType.BOULDER && prop.type != PropType.SKYSCRAPER) continue

            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, prop.x, prop.y, prop.z)
            Matrix.rotateM(modelMatrix, 0, prop.yawRad * (180f / PI.toFloat()), 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, prop.scaleX, prop.scaleY, prop.scaleZ)

            when (prop.type) {
                PropType.PALM_TREE -> {
                    drawWorldMesh(tm.palmTrunks, tex.white, 0.44f, 0.30f, 0.18f, 0.05f, 0f)
                    drawWorldMesh(tm.palmLeaves, tex.white, 0.20f, 0.56f, 0.24f, 0.08f, 0.04f)
                }
                PropType.PINE_TREE -> {
                    drawWorldMesh(tm.pineTrunks, tex.white, 0.36f, 0.22f, 0.14f, 0.04f, 0f)
                    drawWorldMesh(tm.pineLeaves, tex.white, 0.14f, 0.36f, 0.20f, 0.05f, 0f)
                }
                PropType.GRANDSTAND -> {
                    drawWorldMesh(tm.grandstands, tex.white, 0.86f, 0.88f, 0.92f, 0.2f, 0.06f)
                }
                PropType.SKYSCRAPER -> {
                    drawWorldMesh(tm.skyscrapers, tex.skyscraper, 1f, 1f, 1f, 0.4f, 0.55f)
                }
                PropType.BILLBOARD -> {
                    val c = if (prop.colorIndex % 2 == 0) floatArrayOf(0.0f, 0.90f, 1.0f) else floatArrayOf(1.0f, 0.16f, 0.62f)
                    drawWorldMesh(tm.billboards, tex.white, c[0], c[1], c[2], 0.25f, 0.85f)
                }
                PropType.LAMP_POST -> {
                    drawWorldMesh(tm.lampPosts, tex.white, 0.32f, 0.36f, 0.44f, 0.5f, 0f)
                    val lc = if (track.trackId.theme == TrackTheme.NEON_CYBER) {
                        if (prop.colorIndex == 0) floatArrayOf(0f, 0.95f, 1f) else floatArrayOf(1f, 0.15f, 0.68f)
                    } else floatArrayOf(1.0f, 0.90f, 0.65f)
                    drawWorldMesh(tm.lampBulbs, tex.white, lc[0], lc[1], lc[2], 0.1f, 1.25f)
                }
                PropType.BOULDER -> {
                    val rc = if (track.trackId.theme == TrackTheme.COASTAL_SUNSET) floatArrayOf(0.54f, 0.44f, 0.36f)
                    else floatArrayOf(0.40f, 0.44f, 0.52f)
                    drawWorldMesh(tm.boulders, tex.white, rc[0], rc[1], rc[2], 0.08f, 0f)
                }
            }
        }

        // Persistent 3D drift skid marks on asphalt
        drawSkidMarks()

        // Projected shadows, underglow neon, and forward headlight pools under all cars
        val isNight = track.trackId.theme == TrackTheme.NEON_CYBER
        for (car in engine.cars) {
            val yaw = car.heading + car.driftSlipAngle
            drawDropShadow(car.x, car.y + 0.05f, car.z, yaw, 1.06f)
            if (isNight || car.nitroActive) {
                val glowA = if (car.nitroActive) 0.42f else 0.30f
                val gr = if (car.nitroActive) 0.0f else car.livery.r
                val gg = if (car.nitroActive) 0.88f else car.livery.g
                val gb = if (car.nitroActive) 1.0f else car.livery.b
                drawAdditiveGroundGlow(car.x, car.y + 0.06f, car.z, yaw, 3.0f, 5.4f, gr, gg, gb, glowA)
            }
            // Projected headlight beam pool onto asphalt ahead of car
            val fx = sin(yaw); val fz = cos(yaw)
            val beamA = if (isNight) 0.28f else 0.11f
            drawAdditiveGroundGlow(car.x + fx * 5.2f, car.y + 0.065f, car.z + fz * 5.2f, yaw, 4.4f, 6.8f, 0.90f, 0.95f, 1.0f, beamA)
        }

        // High-detail 3D cars
        for (car in engine.cars) {
            drawCar(car, palette, camPos)
        }

        // 3D Start/Finish Gantry Countdown Lights (glowing red -> green right on the overhead arch!)
        drawGantryCountdownLights(camPos, camTgt)

        // Glowing brake flare halos blooming behind taillights when braking
        for (car in engine.cars) {
            if (!car.braking && !car.drifting) continue
            val yaw = car.heading + car.driftSlipAngle
            val fx = sin(yaw); val fz = cos(yaw)
            val rx = cos(yaw); val rz = -sin(yaw)
            for (side in listOf(-0.68f, 0.68f)) {
                drawBillboardGlow(
                    car.x - fx * 2.34f + rx * side,
                    car.y + 0.66f,
                    car.z - fz * 2.34f + rz * side,
                    1.25f, 1.0f, 0.12f, 0.18f, 0.65f, camPos, camTgt,
                )
            }
        }

        // Billboarded smoke, sparks, and nitro particles
        drawParticles(camPos, camTgt)
    }

    private fun drawSkyDome(p: ThemePalette, stars: Float = 0f) {
        val dome = skyDome ?: return
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(skyProgram)
        // Strip translation from view matrix so sky is infinite
        val rotOnly = viewMatrix.copyOf()
        rotOnly[12] = 0f; rotOnly[13] = 0f; rotOnly[14] = 0f
        Matrix.multiplyMM(skyVpMatrix, 0, projMatrix, 0, rotOnly, 0)
        GLES20.glUniformMatrix4fv(sVp, 1, false, skyVpMatrix, 0)
        GLES20.glUniform3fv(sZenith, 1, p.zenith, 0)
        GLES20.glUniform3fv(sHorizon, 1, p.horizon, 0)
        GLES20.glUniform3fv(sGround, 1, p.ground, 0)
        GLES20.glUniform3fv(sSunDir, 1, p.sunDir, 0)
        GLES20.glUniform3fv(sSunCol, 1, p.sunCol, 0)
        GLES20.glUniform1f(sTime, (SystemClock.elapsedRealtime() % 600_000L) * 0.001f)
        GLES20.glUniform1f(sStars, stars)
        dome.draw(sPos, -1, -1)
        GLES20.glDepthMask(true)
    }

    private fun setWorldLighting(p: ThemePalette, camPos: Vec3) {
        GLES20.glUniform3f(wCamPos, camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(wLightDir, 1, p.lightDir, 0)
        GLES20.glUniform3fv(wLightCol, 1, p.lightCol, 0)
        GLES20.glUniform3fv(wAmbSky, 1, p.ambSky, 0)
        GLES20.glUniform3fv(wAmbGnd, 1, p.ambGnd, 0)
        GLES20.glUniform3fv(wFogCol, 1, p.fogCol, 0)
        GLES20.glUniform1f(wFogStart, p.fogStart)
        GLES20.glUniform1f(wFogEnd, p.fogEnd)
    }

    private fun drawWorldMesh(
        mesh: Mesh,
        texId: Int,
        tr: Float,
        tg: Float,
        tb: Float,
        spec: Float,
        emissiveBoost: Float,
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(wMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(wModel, 1, false, modelMatrix, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(wTex, 0)
        GLES20.glUniform3f(wTint, tr, tg, tb)
        GLES20.glUniform1f(wSpec, spec)
        GLES20.glUniform1f(wEmissiveBoost, emissiveBoost)
        mesh.draw(wPos, wNorm, wUv)
    }

    private fun drawCar(car: CarState, p: ThemePalette, camPos: Vec3) {
        val meshes = carMeshes[car.modelType] ?: return
        GLES20.glUseProgram(carProgram)
        GLES20.glUniform3f(cCamPos, camPos.x, camPos.y, camPos.z)
        GLES20.glUniform3fv(cLightDir, 1, p.lightDir, 0)
        GLES20.glUniform3fv(cLightCol, 1, p.lightCol, 0)
        GLES20.glUniform3fv(cAmbSky, 1, p.ambSky, 0)
        GLES20.glUniform3fv(cAmbGnd, 1, p.ambGnd, 0)
        GLES20.glUniform3fv(cFogCol, 1, p.fogCol, 0)
        GLES20.glUniform1f(cFogStart, p.fogStart)
        GLES20.glUniform1f(cFogEnd, p.fogEnd)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, car.x, car.y, car.z)
        Matrix.rotateM(modelMatrix, 0, (car.heading + car.driftSlipAngle) * (180f / PI.toFloat()), 0f, 1f, 0f)
        Matrix.rotateM(modelMatrix, 0, (car.roadPitchRad + car.pitchOffset) * (180f / PI.toFloat()), 1f, 0f, 0f)
        Matrix.rotateM(modelMatrix, 0, (car.roadBankRad + car.bodyRoll) * (180f / PI.toFloat()), 0f, 0f, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(cModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(cMvp, 1, false, mvpMatrix, 0)

        // Metallic glossy clearcoat body
        drawCarPart(
            meshes.body,
            car.livery.r, car.livery.g, car.livery.b,
            0.03f, 0.03f, 0.04f,
            shininess = 72f, spec = 1.15f, rim = 0.52f,
        )
        // Livery accent stripes
        drawCarPart(
            meshes.accent,
            car.livery.accentR, car.livery.accentG, car.livery.accentB,
            0.0f, 0.0f, 0.0f,
            shininess = 48f, spec = 0.65f, rim = 0.25f,
        )
        // Tinted reflective cockpit canopy
        drawCarPart(
            meshes.glass,
            0.06f, 0.09f, 0.14f,
            0.0f, 0.02f, 0.04f,
            shininess = 128f, spec = 1.6f, rim = 0.72f,
        )
        // Matte carbon aero parts
        drawCarPart(
            meshes.carbon,
            0.10f, 0.11f, 0.14f,
            0f, 0f, 0f,
            shininess = 24f, spec = 0.35f, rim = 0.14f,
        )
        // Bright LED headlights
        drawCarPart(
            meshes.headlights,
            0.95f, 0.98f, 1.0f,
            0.85f, 0.96f, 1.0f,
            shininess = 16f, spec = 0.4f, rim = 0.1f,
        )
        // Taillights (glow intensely crimson when braking!)
        val brakeGlow = if (car.braking) 1.5f else 0.72f
        drawCarPart(
            meshes.taillights,
            1.0f, 0.08f, 0.16f,
            brakeGlow, 0.04f, 0.08f,
            shininess = 16f, spec = 0.3f, rim = 0.1f,
        )

        // 4 independent rotating & front-steering 3D wheels
        val wheelPositions = listOf(
            Triple(-0.96f, 1.38f, true),
            Triple(0.96f, 1.38f, true),
            Triple(-1.00f, -1.32f, false),
            Triple(1.00f, -1.32f, false),
        )
        val spinDeg = car.wheelSpin * (180f / PI.toFloat())
        val steerDeg = car.steerVisual * (180f / PI.toFloat())
        for ((wx, wz, isFront) in wheelPositions) {
            System.arraycopy(modelMatrix, 0, tempMatrix, 0, 16)
            Matrix.translateM(tempMatrix, 0, wx, 0.39f, wz)
            if (isFront) {
                Matrix.rotateM(tempMatrix, 0, steerDeg, 0f, 1f, 0f)
            }
            Matrix.rotateM(tempMatrix, 0, spinDeg, 1f, 0f, 0f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tempMatrix, 0)
            GLES20.glUniformMatrix4fv(cModel, 1, false, tempMatrix, 0)
            GLES20.glUniformMatrix4fv(cMvp, 1, false, mvpMatrix, 0)
            drawCarPart(meshes.tire, 0.10f, 0.10f, 0.12f, 0f, 0f, 0f, 14f, 0.2f, 0.08f)
            drawCarPart(meshes.rim, 0.76f, 0.80f, 0.88f, 0f, 0f, 0f, 84f, 1.3f, 0.45f)
        }

        // Animated twin-stage glowing Nitro exhaust flame cones (cyan plasma outer + hot white inner core)
        if (car.nitroActive) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            val pulse = 0.88f + 0.36f * sin(SystemClock.elapsedRealtime() * 0.06f).toFloat()
            for (ex in listOf(-0.42f, 0.42f)) {
                System.arraycopy(modelMatrix, 0, tempMatrix, 0, 16)
                Matrix.translateM(tempMatrix, 0, ex, 0.39f, -2.26f)
                Matrix.scaleM(tempMatrix, 0, 1.15f, 1.15f, pulse * 1.18f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tempMatrix, 0)
                GLES20.glUniformMatrix4fv(cModel, 1, false, tempMatrix, 0)
                GLES20.glUniformMatrix4fv(cMvp, 1, false, mvpMatrix, 0)
                drawCarPart(meshes.flame, 0.05f, 0.85f, 1.0f, 0.1f, 0.88f, 1.35f, 10f, 0f, 0.35f)

                // Hot bright inner core cone
                System.arraycopy(modelMatrix, 0, tempMatrix, 0, 16)
                Matrix.translateM(tempMatrix, 0, ex, 0.39f, -2.26f)
                Matrix.scaleM(tempMatrix, 0, 0.56f, 0.56f, pulse * 0.68f)
                Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, tempMatrix, 0)
                GLES20.glUniformMatrix4fv(cModel, 1, false, tempMatrix, 0)
                GLES20.glUniformMatrix4fv(cMvp, 1, false, mvpMatrix, 0)
                drawCarPart(meshes.flame, 1.0f, 0.96f, 0.82f, 1.4f, 1.3f, 0.95f, 10f, 0f, 0.1f)
            }
            GLES20.glDisable(GLES20.GL_BLEND)
        }
    }

    private fun drawCarPart(
        mesh: Mesh,
        r: Float, g: Float, b: Float,
        er: Float, eg: Float, eb: Float,
        shininess: Float, spec: Float, rim: Float,
    ) {
        GLES20.glUniform3f(cBase, r, g, b)
        GLES20.glUniform3f(cEmissive, er, eg, eb)
        GLES20.glUniform1f(cShininess, shininess)
        GLES20.glUniform1f(cSpec, spec)
        GLES20.glUniform1f(cRim, rim)
        mesh.draw(cPos, cNorm, cUv)
    }

    private fun drawDropShadow(x: Float, y: Float, z: Float, headingRad: Float, scale: Float) {
        val quad = shadowQuad ?: return
        val tex = textures ?: return
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(spriteProgram)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, headingRad * (180f / PI.toFloat()), 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, 2.75f * scale, 1f, 5.25f * scale)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(spMvp, 1, false, mvpMatrix, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex.shadow)
        GLES20.glUniform1i(spTex, 0)
        GLES20.glUniform4f(spColor, 0f, 0f, 0f, 0.85f)
        quad.draw(spPos, -1, spUv)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawParticles(camPos: Vec3, camTgt: Vec3) {
        val quad = billboardQuad ?: return
        val tex = textures ?: return
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(spriteProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex.particle)
        GLES20.glUniform1i(spTex, 0)

        val yawDeg = (kotlin.math.atan2(camPos.x - camTgt.x, camPos.z - camTgt.z) * 180f / PI.toFloat())
        for (p in engine.particles) {
            if (p.life <= 0f) continue
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            if (p.additive) {
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            } else {
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            }
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, p.x, p.y, p.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, p.size, p.size, p.size)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(spMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(spColor, p.r, p.g, p.b, p.alpha * t)
            quad.draw(spPos, -1, spUv)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawAdditiveGroundGlow(
        x: Float, y: Float, z: Float, headingRad: Float,
        scaleX: Float, scaleZ: Float,
        r: Float, g: Float, b: Float, alpha: Float,
    ) {
        val quad = shadowQuad ?: return
        val tex = textures ?: return
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(spriteProgram)

        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, headingRad * (180f / PI.toFloat()), 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, scaleX, 1f, scaleZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(spMvp, 1, false, mvpMatrix, 0)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex.particle)
        GLES20.glUniform1i(spTex, 0)
        GLES20.glUniform4f(spColor, r, g, b, alpha)
        quad.draw(spPos, -1, spUv)

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawSkidMarks() {
        val quad = shadowQuad ?: return
        val tex = textures ?: return
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(spriteProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex.shadow)
        GLES20.glUniform1i(spTex, 0)

        for (m in engine.skidMarks) {
            if (m.alpha <= 0.02f) continue
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, m.x, m.y, m.z)
            Matrix.rotateM(modelMatrix, 0, m.heading * (180f / PI.toFloat()), 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, 0.42f, 1f, 1.55f)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            GLES20.glUniformMatrix4fv(spMvp, 1, false, mvpMatrix, 0)
            GLES20.glUniform4f(spColor, 0.02f, 0.02f, 0.03f, m.alpha)
            quad.draw(spPos, -1, spUv)
        }

        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawBillboardGlow(
        x: Float, y: Float, z: Float, size: Float,
        r: Float, g: Float, b: Float, alpha: Float,
        camPos: Vec3, camTgt: Vec3,
    ) {
        val quad = billboardQuad ?: return
        val tex = textures ?: return
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(spriteProgram)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex.particle)
        GLES20.glUniform1i(spTex, 0)
        val yawDeg = (kotlin.math.atan2(camPos.x - camTgt.x, camPos.z - camTgt.z) * 180f / PI.toFloat())
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, size, size, size)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(spMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform4f(spColor, r, g, b, alpha)
        quad.draw(spPos, -1, spUv)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun drawGantryCountdownLights(camPos: Vec3, camTgt: Vec3) {
        val state = engine.currentCountdownLight
        if (state < 0) return
        val startSample = engine.track.samples.firstOrNull() ?: return
        val center = startSample.pos + startSample.up * 8.6f - startSample.forward * 0.9f
        for (idx in 0..2) {
            val offset = (idx - 1) * 2.2f
            val p = center + startSample.right * offset
            val isGo = state == 0
            val litRed = state in 1..3 && (3 - idx) >= state
            val r = if (isGo) 0.05f else if (litRed) 1.0f else 0.16f
            val g = if (isGo) 1.0f else if (litRed) 0.12f else 0.16f
            val b = if (isGo) 0.42f else if (litRed) 0.18f else 0.18f
            val a = if (isGo || litRed) 0.95f else 0.35f
            drawBillboardGlow(p.x, p.y, p.z, if (isGo || litRed) 2.5f else 1.2f, r, g, b, a, camPos, camTgt)
        }
    }
}

class RacingGLView(
    context: Context,
    engine: RaceEngine,
) : GLSurfaceView(context) {
    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        preserveEGLContextOnPause = true
        setRenderer(RacingRenderer(engine))
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}
