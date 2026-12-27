package com.example.game

import android.opengl.GLES20
import com.example.data.CarModelType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class Mesh(
    val vertexBuffer: FloatBuffer, // stride 8 floats: pos(3), normal(3), uv(2)
    val indexBuffer: ShortBuffer,
    val indexCount: Int,
) {
    fun draw(posLoc: Int, normLoc: Int, uvLoc: Int) {
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 3, GLES20.GL_FLOAT, false, 32, vertexBuffer)

        if (normLoc >= 0) {
            vertexBuffer.position(3)
            GLES20.glEnableVertexAttribArray(normLoc)
            GLES20.glVertexAttribPointer(normLoc, 3, GLES20.GL_FLOAT, false, 32, vertexBuffer)
        }
        if (uvLoc >= 0) {
            vertexBuffer.position(6)
            GLES20.glEnableVertexAttribArray(uvLoc)
            GLES20.glVertexAttribPointer(uvLoc, 2, GLES20.GL_FLOAT, false, 32, vertexBuffer)
        }

        indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indexBuffer)
    }

    companion object {
        fun fromArrays(verts: FloatArray, indices: ShortArray): Mesh {
            val vb = ByteBuffer.allocateDirect(verts.size * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer()
            vb.put(verts).position(0)
            val ib = ByteBuffer.allocateDirect(indices.size * 2)
                .order(ByteOrder.nativeOrder()).asShortBuffer()
            ib.put(indices).position(0)
            return Mesh(vb, ib, indices.size)
        }
    }
}

class MeshBuilder {
    private val verts = ArrayList<Float>(1024)
    private val idx = ArrayList<Short>(1536)

    private fun addVertex(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float): Short {
        val i = (verts.size / 8).toShort()
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(u); verts.add(v)
        return i
    }

    fun addTri(a: Vec3, b: Vec3, c: Vec3, ua: Float = 0f, va: Float = 0f, ub: Float = 1f, vb: Float = 0f, uc: Float = 0f, vc: Float = 1f) {
        val n = (b - a).cross(c - a).normalized()
        val ia = addVertex(a.x, a.y, a.z, n.x, n.y, n.z, ua, va)
        val ib = addVertex(b.x, b.y, b.z, n.x, n.y, n.z, ub, vb)
        val ic = addVertex(c.x, c.y, c.z, n.x, n.y, n.z, uc, vc)
        idx.add(ia); idx.add(ib); idx.add(ic)
    }

    fun addQuad(a: Vec3, b: Vec3, c: Vec3, d: Vec3, u0: Float = 0f, v0: Float = 0f, u1: Float = 1f, v1: Float = 1f) {
        val n = (b - a).cross(c - a).normalized()
        val ia = addVertex(a.x, a.y, a.z, n.x, n.y, n.z, u0, v0)
        val ib = addVertex(b.x, b.y, b.z, n.x, n.y, n.z, u1, v0)
        val ic = addVertex(c.x, c.y, c.z, n.x, n.y, n.z, u1, v1)
        val id = addVertex(d.x, d.y, d.z, n.x, n.y, n.z, u0, v1)
        idx.add(ia); idx.add(ib); idx.add(ic)
        idx.add(ia); idx.add(ic); idx.add(id)
    }

    fun addQuadWithNormals(
        a: Vec3, na: Vec3, ua: Float, va: Float,
        b: Vec3, nb: Vec3, ub: Float, vb: Float,
        c: Vec3, nc: Vec3, uc: Float, vc: Float,
        d: Vec3, nd: Vec3, ud: Float, vd: Float,
    ) {
        val ia = addVertex(a.x, a.y, a.z, na.x, na.y, na.z, ua, va)
        val ib = addVertex(b.x, b.y, b.z, nb.x, nb.y, nb.z, ub, vb)
        val ic = addVertex(c.x, c.y, c.z, nc.x, nc.y, nc.z, uc, vc)
        val id = addVertex(d.x, d.y, d.z, nd.x, nd.y, nd.z, ud, vd)
        idx.add(ia); idx.add(ib); idx.add(ic)
        idx.add(ia); idx.add(ic); idx.add(id)
    }

    fun addBox(cx: Float, cy: Float, cz: Float, sx: Float, sy: Float, sz: Float, uvScaleX: Float = 1f, uvScaleY: Float = 1f) {
        val hx = sx * 0.5f
        val hy = sy * 0.5f
        val hz = sz * 0.5f
        val p000 = Vec3(cx - hx, cy - hy, cz - hz)
        val p100 = Vec3(cx + hx, cy - hy, cz - hz)
        val p110 = Vec3(cx + hx, cy + hy, cz - hz)
        val p010 = Vec3(cx - hx, cy + hy, cz - hz)
        val p001 = Vec3(cx - hx, cy - hy, cz + hz)
        val p101 = Vec3(cx + hx, cy - hy, cz + hz)
        val p111 = Vec3(cx + hx, cy + hy, cz + hz)
        val p011 = Vec3(cx - hx, cy + hy, cz + hz)

        addQuad(p001, p101, p111, p011, 0f, uvScaleY, uvScaleX, 0f) // +Z front
        addQuad(p100, p000, p010, p110, 0f, uvScaleY, uvScaleX, 0f) // -Z back
        addQuad(p011, p111, p110, p010, 0f, 0f, uvScaleX, uvScaleY) // +Y top
        addQuad(p000, p100, p101, p001, 0f, 0f, uvScaleX, uvScaleY) // -Y bottom
        addQuad(p101, p100, p110, p111, 0f, uvScaleY, uvScaleX, 0f) // +X right
        addQuad(p000, p001, p011, p010, 0f, uvScaleY, uvScaleX, 0f) // -X left
    }

    /** Adds a sculpted trapezoidal prism along Z (car body sections!). */
    fun addWedgeSection(
        z0: Float, z1: Float,
        wBot0: Float, wTop0: Float, yBot0: Float, yTop0: Float,
        wBot1: Float, wTop1: Float, yBot1: Float, yTop1: Float,
        closeFront: Boolean = true,
        closeBack: Boolean = true,
    ) {
        val bl0 = Vec3(-wBot0, yBot0, z0)
        val br0 = Vec3(wBot0, yBot0, z0)
        val tl0 = Vec3(-wTop0, yTop0, z0)
        val tr0 = Vec3(wTop0, yTop0, z0)
        val bl1 = Vec3(-wBot1, yBot1, z1)
        val br1 = Vec3(wBot1, yBot1, z1)
        val tl1 = Vec3(-wTop1, yTop1, z1)
        val tr1 = Vec3(wTop1, yTop1, z1)

        // Top
        addQuad(tl1, tr1, tr0, tl0)
        // Bottom
        addQuad(bl0, br0, br1, bl1)
        // Right
        addQuad(br1, br0, tr0, tr1)
        // Left
        addQuad(bl0, bl1, tl1, tl0)
        if (closeFront) addQuad(bl1, br1, tr1, tl1)
        if (closeBack) addQuad(br0, bl0, tl0, tr0)
    }

    fun addCylinderZ(cx: Float, cy: Float, cz: Float, r: Float, halfLen: Float, segs: Int, axisX: Boolean = true) {
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / segs) * (PI.toFloat() * 2f)
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            if (axisX) {
                // Wheel axle along X axis
                val p00 = Vec3(cx - halfLen, cy + c0 * r, cz + s0 * r)
                val p01 = Vec3(cx - halfLen, cy + c1 * r, cz + s1 * r)
                val p10 = Vec3(cx + halfLen, cy + c0 * r, cz + s0 * r)
                val p11 = Vec3(cx + halfLen, cy + c1 * r, cz + s1 * r)
                val n0 = Vec3(0f, c0, s0)
                val n1 = Vec3(0f, c1, s1)
                addQuadWithNormals(p00, n0, 0f, 0f, p10, n0, 1f, 0f, p11, n1, 1f, 1f, p01, n1, 0f, 1f)
                // Caps
                addTri(Vec3(cx + halfLen, cy, cz), p10, p11)
                addTri(Vec3(cx - halfLen, cy, cz), p01, p00)
            } else {
                // Upright cylinder along Y axis
                val p00 = Vec3(cx + c0 * r, cy - halfLen, cz + s0 * r)
                val p01 = Vec3(cx + c1 * r, cy - halfLen, cz + s1 * r)
                val p10 = Vec3(cx + c0 * r, cy + halfLen, cz + s0 * r)
                val p11 = Vec3(cx + c1 * r, cy + halfLen, cz + s1 * r)
                val n0 = Vec3(c0, 0f, s0)
                val n1 = Vec3(c1, 0f, s1)
                addQuadWithNormals(p00, n0, 0f, 0f, p01, n1, 1f, 0f, p11, n1, 1f, 1f, p10, n0, 0f, 1f)
            }
        }
    }

    fun addCone(cx: Float, cy: Float, cz: Float, rBot: Float, height: Float, segs: Int, pointForwardZ: Boolean = false) {
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / segs) * (PI.toFloat() * 2f)
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            if (pointForwardZ) {
                val p0 = Vec3(cx + c0 * rBot, cy + s0 * rBot, cz)
                val p1 = Vec3(cx + c1 * rBot, cy + s1 * rBot, cz)
                val tip = Vec3(cx, cy, cz + height)
                addTri(p0, p1, tip)
            } else {
                val p0 = Vec3(cx + c0 * rBot, cy, cz + s0 * rBot)
                val p1 = Vec3(cx + c1 * rBot, cy, cz + s1 * rBot)
                val tip = Vec3(cx, cy + height, cz)
                addTri(p1, p0, tip)
            }
        }
    }

    fun build(): Mesh {
        return Mesh.fromArrays(verts.toFloatArray(), idx.toShortArray())
    }
}

/** Holds all separate sub-meshes of a supercar so each gets authentic material shading. */
class CarMeshSet(
    val body: Mesh,
    val glass: Mesh,
    val carbon: Mesh,
    val accent: Mesh,
    val headlights: Mesh,
    val taillights: Mesh,
    val tire: Mesh,
    val rim: Mesh,
    val flame: Mesh,
)

class TrackMeshSet(
    val road: Mesh,
    val curbs: Mesh,
    val guardrails: Mesh,
    val terrain: Mesh,
    val startLine: Mesh,
    val gantryFrames: Mesh,
    val gantryBanners: Mesh,
    val palmTrunks: Mesh,
    val palmLeaves: Mesh,
    val pineTrunks: Mesh,
    val pineLeaves: Mesh,
    val grandstands: Mesh,
    val skyscrapers: Mesh,
    val billboards: Mesh,
    val lampPosts: Mesh,
    val lampBulbs: Mesh,
    val boulders: Mesh,
)

object GeometryFactory {

    fun buildCar(type: CarModelType): CarMeshSet {
        val body = MeshBuilder()
        val glass = MeshBuilder()
        val carbon = MeshBuilder()
        val accent = MeshBuilder()
        val head = MeshBuilder()
        val tail = MeshBuilder()

        when (type) {
            CarModelType.APEX_GT -> {
                // Sleek widebody GT3 mid-engine coupe (faces +Z)
                // Main lower chassis
                body.addWedgeSection(-2.22f, -1.05f, 1.04f, 0.98f, 0.24f, 0.78f, 1.06f, 1.00f, 0.22f, 0.82f)
                body.addWedgeSection(-1.05f, 0.95f, 1.00f, 0.96f, 0.22f, 0.78f, 1.03f, 0.96f, 0.22f, 0.74f)
                body.addWedgeSection(0.95f, 2.15f, 1.05f, 0.94f, 0.22f, 0.72f, 0.92f, 0.78f, 0.20f, 0.48f)
                // Flared muscular wheel arches
                body.addBox(-0.98f, 0.48f, 1.38f, 0.24f, 0.34f, 1.02f)
                body.addBox(0.98f, 0.48f, 1.38f, 0.24f, 0.34f, 1.02f)
                body.addBox(-1.02f, 0.52f, -1.32f, 0.28f, 0.38f, 1.12f)
                body.addBox(1.02f, 0.52f, -1.32f, 0.28f, 0.38f, 1.12f)
                // Roof & fastback spine
                body.addWedgeSection(-1.45f, -0.35f, 0.72f, 0.62f, 0.74f, 1.14f, 0.74f, 0.64f, 0.78f, 1.16f)
                // Racing stripe accent
                accent.addBox(0f, 0.63f, 1.56f, 0.26f, 0.04f, 1.18f)
                accent.addBox(0f, 1.16f, -0.18f, 0.26f, 0.04f, 0.95f)
                accent.addBox(0f, 0.80f, -1.68f, 0.28f, 0.04f, 0.95f)
                // Glass cockpit canopy
                glass.addWedgeSection(-0.55f, 0.92f, 0.72f, 0.60f, 0.74f, 1.12f, 0.78f, 0.60f, 0.70f, 0.78f)
                glass.addBox(0f, 0.90f, -0.05f, 1.32f, 0.30f, 0.78f)
                // Carbon front splitter, side skirts, rear diffuser, GT wing
                carbon.addBox(0f, 0.17f, 2.18f, 2.02f, 0.07f, 0.38f)
                carbon.addBox(-1.02f, 0.19f, 0.0f, 0.16f, 0.09f, 2.15f)
                carbon.addBox(1.02f, 0.19f, 0.0f, 0.16f, 0.09f, 2.15f)
                carbon.addBox(0f, 0.24f, -2.24f, 1.88f, 0.24f, 0.24f)
                // Rear wing uprights + blade + endplates
                carbon.addBox(-0.62f, 1.00f, -2.02f, 0.06f, 0.48f, 0.24f)
                carbon.addBox(0.62f, 1.00f, -2.02f, 0.06f, 0.48f, 0.24f)
                carbon.addBox(0f, 1.25f, -2.08f, 2.18f, 0.07f, 0.42f)
                accent.addBox(-1.10f, 1.25f, -2.08f, 0.04f, 0.24f, 0.46f)
                accent.addBox(1.10f, 1.25f, -2.08f, 0.04f, 0.24f, 0.46f)
                // Side mirrors
                carbon.addBox(-1.08f, 0.79f, 0.46f, 0.24f, 0.10f, 0.16f)
                carbon.addBox(1.08f, 0.79f, 0.46f, 0.24f, 0.10f, 0.16f)
                // LED headlights & twin blade taillights
                head.addBox(-0.70f, 0.50f, 2.10f, 0.36f, 0.09f, 0.14f)
                head.addBox(0.70f, 0.50f, 2.10f, 0.36f, 0.09f, 0.14f)
                tail.addBox(-0.68f, 0.66f, -2.22f, 0.52f, 0.10f, 0.09f)
                tail.addBox(0.68f, 0.66f, -2.22f, 0.52f, 0.10f, 0.09f)
            }
            CarModelType.VOLT_RS -> {
                // Futuristic wedge EV hypercar
                body.addWedgeSection(-2.18f, -0.80f, 1.06f, 0.96f, 0.22f, 0.72f, 1.04f, 0.98f, 0.20f, 0.76f)
                body.addWedgeSection(-0.80f, 1.05f, 1.02f, 0.92f, 0.20f, 0.74f, 1.06f, 0.92f, 0.18f, 0.66f)
                body.addWedgeSection(1.05f, 2.28f, 1.06f, 0.88f, 0.18f, 0.64f, 0.86f, 0.70f, 0.18f, 0.38f)
                // Bubble canopy
                glass.addWedgeSection(-0.85f, 0.95f, 0.74f, 0.56f, 0.68f, 1.08f, 0.78f, 0.56f, 0.64f, 0.70f)
                glass.addWedgeSection(-1.60f, -0.85f, 0.70f, 0.44f, 0.68f, 0.78f, 0.74f, 0.56f, 0.68f, 1.08f)
                // Accent blade trim
                accent.addBox(0f, 0.44f, 2.22f, 1.62f, 0.05f, 0.16f)
                accent.addBox(-1.02f, 0.42f, 0.1f, 0.06f, 0.12f, 2.6f)
                accent.addBox(1.02f, 0.42f, 0.1f, 0.06f, 0.12f, 2.6f)
                // Aero split spoiler & deep diffuser
                carbon.addBox(0f, 0.16f, 2.30f, 1.98f, 0.06f, 0.42f)
                carbon.addBox(0f, 0.22f, -2.20f, 1.92f, 0.22f, 0.26f)
                carbon.addBox(-0.68f, 0.92f, -2.02f, 0.58f, 0.06f, 0.36f)
                carbon.addBox(0.68f, 0.92f, -2.02f, 0.58f, 0.06f, 0.36f)
                carbon.addBox(-0.78f, 0.80f, -1.96f, 0.06f, 0.26f, 0.22f)
                carbon.addBox(0.78f, 0.80f, -1.96f, 0.06f, 0.26f, 0.22f)
                // Full-width cyber LED lightbars
                head.addBox(0f, 0.41f, 2.26f, 1.62f, 0.07f, 0.10f)
                tail.addBox(0f, 0.64f, -2.20f, 1.88f, 0.09f, 0.09f)
            }
            CarModelType.PHANTOM_V12 -> {
                // Long-nose dramatic V12 prototype hypercar
                body.addWedgeSection(-2.26f, -1.10f, 1.08f, 1.00f, 0.24f, 0.80f, 1.04f, 0.96f, 0.22f, 0.80f)
                body.addWedgeSection(-1.10f, 0.65f, 1.02f, 0.92f, 0.22f, 0.78f, 1.04f, 0.94f, 0.22f, 0.78f)
                body.addWedgeSection(0.65f, 2.38f, 1.06f, 0.92f, 0.22f, 0.74f, 0.88f, 0.74f, 0.20f, 0.44f)
                // Prominent roof air scoop & dorsal shark fin
                body.addBox(0f, 1.19f, -0.55f, 0.28f, 0.18f, 0.78f)
                carbon.addBox(0f, 0.98f, -1.48f, 0.05f, 0.40f, 1.15f)
                // Glass visor wrap
                glass.addWedgeSection(-0.85f, 0.55f, 0.72f, 0.56f, 0.76f, 1.14f, 0.76f, 0.56f, 0.74f, 0.78f)
                // Wide haunches
                body.addBox(-1.04f, 0.52f, -1.35f, 0.30f, 0.40f, 1.18f)
                body.addBox(1.04f, 0.52f, -1.35f, 0.30f, 0.40f, 1.18f)
                // Metallic accent stripes
                accent.addBox(-0.24f, 0.66f, 1.52f, 0.14f, 0.04f, 1.48f)
                accent.addBox(0.24f, 0.66f, 1.52f, 0.14f, 0.04f, 1.48f)
                // Swan-neck mega wing
                carbon.addBox(0f, 0.17f, 2.40f, 2.04f, 0.07f, 0.42f)
                carbon.addBox(-0.56f, 1.08f, -2.08f, 0.06f, 0.58f, 0.22f)
                carbon.addBox(0.56f, 1.08f, -2.08f, 0.06f, 0.58f, 0.22f)
                carbon.addBox(0f, 1.32f, -2.18f, 2.28f, 0.07f, 0.46f)
                accent.addBox(-1.14f, 1.32f, -2.18f, 0.04f, 0.28f, 0.52f)
                accent.addBox(1.14f, 1.32f, -2.18f, 0.04f, 0.28f, 0.52f)
                carbon.addBox(0f, 0.24f, -2.28f, 1.96f, 0.26f, 0.28f)
                // Quad LED eyes & wide boomerang taillights
                head.addBox(-0.70f, 0.48f, 2.30f, 0.34f, 0.09f, 0.14f)
                head.addBox(0.70f, 0.48f, 2.30f, 0.34f, 0.09f, 0.14f)
                tail.addBox(-0.72f, 0.68f, -2.26f, 0.58f, 0.11f, 0.09f)
                tail.addBox(0.72f, 0.68f, -2.26f, 0.58f, 0.11f, 0.09f)
            }
        }

        // Detailed wheel + metallic rim meshes (shared for crisp rotation)
        val tire = MeshBuilder().apply {
            addCylinderZ(0f, 0f, 0f, 0.39f, 0.21f, 16, axisX = true)
        }.build()
        val rim = MeshBuilder().apply {
            addCylinderZ(0f, 0f, 0f, 0.24f, 0.22f, 10, axisX = true)
            // 5 spokes extruded slightly out for visible spinning motion
            for (s in 0 until 5) {
                val a = (s.toFloat() / 5f) * (PI.toFloat() * 2f)
                val dy = cos(a) * 0.13f
                val dz = sin(a) * 0.13f
                addBox(0.22f, dy, dz, 0.03f, 0.06f, 0.06f)
                addBox(-0.22f, dy, dz, 0.03f, 0.06f, 0.06f)
            }
        }.build()

        val flame = MeshBuilder().apply {
            addCone(0f, 0f, 0f, 0.20f, -1.65f, 8, pointForwardZ = true)
        }.build()

        return CarMeshSet(
            body = body.build(),
            glass = glass.build(),
            carbon = carbon.build(),
            accent = accent.build(),
            headlights = head.build(),
            taillights = tail.build(),
            tire = tire,
            rim = rim,
            flame = flame,
        )
    }

    fun buildTrackMeshes(track: TrackData): TrackMeshSet {
        val road = MeshBuilder()
        val curbs = MeshBuilder()
        val guardrails = MeshBuilder()
        val terrain = MeshBuilder()
        val startLine = MeshBuilder()
        val gantryFrames = MeshBuilder()
        val gantryBanners = MeshBuilder()

        val samples = track.samples
        val n = samples.size
        val hw = track.halfWidth
        val curbW = 1.35f
        val railDist = hw + 1.8f
        val skirtDist = hw + 85f
        var vAccum = 0f

        for (i in 0 until n) {
            val s0 = samples[i]
            val s1 = samples[(i + 1) % n]
            val segLen = (s1.pos - s0.pos).length()
            val v0 = vAccum
            val v1 = vAccum + segLen * 0.095f
            vAccum = v1

            val rl0 = s0.pos - s0.right * hw
            val rr0 = s0.pos + s0.right * hw
            val rl1 = s1.pos - s1.right * hw
            val rr1 = s1.pos + s1.right * hw

            road.addQuadWithNormals(
                rl0, s0.up, 0f, v0,
                rr0, s0.up, 1f, v0,
                rr1, s1.up, 1f, v1,
                rl1, s1.up, 0f, v1,
            )

            // Raised curbs along both sides for crisp visual width & turn apexes
            val cLift = 0.08f
            val clOuter0 = rl0 - s0.right * curbW + s0.up * cLift
            val clOuter1 = rl1 - s1.right * curbW + s1.up * cLift
            curbs.addQuadWithNormals(
                clOuter0, s0.up, 0f, v0 * 2.1f,
                rl0 + s0.up * 0.03f, s0.up, 1f, v0 * 2.1f,
                rl1 + s1.up * 0.03f, s1.up, 1f, v1 * 2.1f,
                clOuter1, s1.up, 0f, v1 * 2.1f,
            )

            val crOuter0 = rr0 + s0.right * curbW + s0.up * cLift
            val crOuter1 = rr1 + s1.right * curbW + s1.up * cLift
            curbs.addQuadWithNormals(
                rr0 + s0.up * 0.03f, s0.up, 0f, v0 * 2.1f,
                crOuter0, s0.up, 1f, v0 * 2.1f,
                crOuter1, s1.up, 1f, v1 * 2.1f,
                rr1 + s1.up * 0.03f, s1.up, 0f, v1 * 2.1f,
            )

            // Continuous low-profile Armco guardrails
            val railH = 0.98f
            for (side in listOf(-1f, 1f)) {
                val base0 = s0.pos + s0.right * (side * railDist)
                val base1 = s1.pos + s1.right * (side * railDist)
                val top0 = base0 + s0.up * railH
                val top1 = base1 + s1.up * railH
                val innerNorm = s0.right * (-side)
                if (side > 0f) {
                    guardrails.addQuadWithNormals(base0, innerNorm, 0f, 0f, top0, innerNorm, 0f, 1f, top1, innerNorm, 1f, 1f, base1, innerNorm, 1f, 0f)
                } else {
                    guardrails.addQuadWithNormals(top0, innerNorm, 0f, 1f, base0, innerNorm, 0f, 0f, base1, innerNorm, 1f, 0f, top1, innerNorm, 1f, 1f)
                }
            }

            // Sweeping outer terrain apron sloping subtly down away from track
            val dropY = -1.6f
            val sl0 = s0.pos - s0.right * skirtDist + Vec3(0f, dropY, 0f)
            val sl1 = s1.pos - s1.right * skirtDist + Vec3(0f, dropY, 0f)
            val sr0 = s0.pos + s0.right * skirtDist + Vec3(0f, dropY, 0f)
            val sr1 = s1.pos + s1.right * skirtDist + Vec3(0f, dropY, 0f)
            terrain.addQuadWithNormals(
                sl0, Vec3(0f, 1f, 0f), 0f, v0 * 0.45f,
                clOuter0 - s0.up * 0.1f, s0.up, 3.5f, v0 * 0.45f,
                clOuter1 - s1.up * 0.1f, s1.up, 3.5f, v1 * 0.45f,
                sl1, Vec3(0f, 1f, 0f), 0f, v1 * 0.45f,
            )
            terrain.addQuadWithNormals(
                crOuter0 - s0.up * 0.1f, s0.up, 0f, v0 * 0.45f,
                sr0, Vec3(0f, 1f, 0f), 3.5f, v0 * 0.45f,
                sr1, Vec3(0f, 1f, 0f), 3.5f, v1 * 0.45f,
                crOuter1 - s1.up * 0.1f, s1.up, 0f, v1 * 0.45f,
            )
        }

        // Crisp checkered start/finish strip flush over road at sample 0
        run {
            val s0 = samples[0]
            val s1 = samples[1]
            val l0 = s0.pos - s0.right * hw + s0.up * 0.04f
            val r0 = s0.pos + s0.right * hw + s0.up * 0.04f
            val l1 = s1.pos - s1.right * hw + s1.up * 0.04f
            val r1 = s1.pos + s1.right * hw + s1.up * 0.04f
            startLine.addQuadWithNormals(
                l0, s0.up, 0f, 0f,
                r0, s0.up, 3f, 0f,
                r1, s1.up, 3f, 0.5f,
                l1, s1.up, 0f, 0.5f,
            )
        }

        // Overhead gantry arches (Start/Finish checkered truss + glowing sector arches)
        for (g in track.gantries) {
            val s = samples[g.sampleIndex]
            val h = 9.5f
            val span = hw + 2.2f
            val postL = s.pos - s.right * span
            val postR = s.pos + s.right * span
            addOrientedBox(gantryFrames, postL + s.up * (h * 0.5f), s.right, s.up, s.forward, 1.1f, h, 1.1f)
            addOrientedBox(gantryFrames, postR + s.up * (h * 0.5f), s.right, s.up, s.forward, 1.1f, h, 1.1f)
            val target = if (g.isStartFinish) gantryBanners else gantryFrames
            addOrientedBox(target, s.pos + s.up * (h - 0.8f), s.right, s.up, s.forward, span * 2f + 1.2f, 2.0f, 1.4f)
        }

        // Shared unit prop meshes (rendered instanced via model matrices for silky 60fps!)
        val palmTrunks = MeshBuilder().apply {
            addCylinderZ(0f, 3.8f, 0f, 0.34f, 3.8f, 7, axisX = false)
        }.build()
        val palmLeaves = MeshBuilder().apply {
            for (k in 0 until 6) {
                val a = (k.toFloat() / 6f) * (PI.toFloat() * 2f)
                val dx = cos(a); val dz = sin(a)
                val side = Vec3(-dz, 0f, dx) * 0.72f
                val tip = Vec3(dx * 3.8f, 6.2f, dz * 3.8f)
                val base = Vec3(0f, 7.6f, 0f)
                val mid = Vec3(dx * 2.1f, 8.2f, dz * 2.1f)
                addTri(base, mid - side, mid + side)
                addTri(mid - side, tip, mid + side)
            }
        }.build()

        val pineTrunks = MeshBuilder().apply {
            addCylinderZ(0f, 1.8f, 0f, 0.40f, 1.8f, 6, axisX = false)
        }.build()
        val pineLeaves = MeshBuilder().apply {
            addCone(0f, 2.2f, 0f, 2.9f, 5.2f, 7)
            addCone(0f, 4.8f, 0f, 2.2f, 4.6f, 7)
            addCone(0f, 7.1f, 0f, 1.4f, 3.6f, 7)
        }.build()

        val grandstands = MeshBuilder().apply {
            addBox(0f, 2.0f, 0f, 26f, 4.0f, 8.0f)
            addBox(0f, 4.8f, -1.5f, 26f, 2.6f, 5.0f)
            addBox(0f, 8.4f, -0.5f, 27f, 0.55f, 8.6f)
            addBox(-12f, 6.0f, 2.8f, 0.5f, 4.8f, 0.5f)
            addBox(12f, 6.0f, 2.8f, 0.5f, 4.8f, 0.5f)
        }.build()

        val skyscrapers = MeshBuilder().apply {
            addBox(0f, 22f, 0f, 16f, 44f, 16f, uvScaleX = 1f, uvScaleY = 1.5f)
        }.build()

        val billboards = MeshBuilder().apply {
            addBox(0f, 12f, 0f, 12f, 6f, 1.0f)
            addBox(-4.5f, 6f, 0f, 0.7f, 12f, 0.7f)
            addBox(4.5f, 6f, 0f, 0.7f, 12f, 0.7f)
        }.build()

        val lampPosts = MeshBuilder().apply {
            addCylinderZ(0f, 3.6f, 0f, 0.14f, 3.6f, 6, axisX = false)
            addBox(-0.9f, 7.1f, 0f, 1.9f, 0.16f, 0.22f)
        }.build()
        val lampBulbs = MeshBuilder().apply {
            addBox(-1.65f, 6.95f, 0f, 0.65f, 0.18f, 0.34f)
        }.build()

        val boulders = MeshBuilder().apply {
            addCone(0f, 0f, 0f, 2.2f, 3.1f, 6)
            addBox(0.4f, 0.7f, -0.2f, 2.4f, 1.6f, 2.2f)
        }.build()

        return TrackMeshSet(
            road = road.build(),
            curbs = curbs.build(),
            guardrails = guardrails.build(),
            terrain = terrain.build(),
            startLine = startLine.build(),
            gantryFrames = gantryFrames.build(),
            gantryBanners = gantryBanners.build(),
            palmTrunks = palmTrunks,
            palmLeaves = palmLeaves,
            pineTrunks = pineTrunks,
            pineLeaves = pineLeaves,
            grandstands = grandstands,
            skyscrapers = skyscrapers,
            billboards = billboards,
            lampPosts = lampPosts,
            lampBulbs = lampBulbs,
            boulders = boulders,
        )
    }

    private fun addOrientedBox(
        mb: MeshBuilder,
        center: Vec3,
        right: Vec3,
        up: Vec3,
        fwd: Vec3,
        sx: Float,
        sy: Float,
        sz: Float,
    ) {
        val hx = right * (sx * 0.5f)
        val hy = up * (sy * 0.5f)
        val hz = fwd * (sz * 0.5f)
        val p000 = center - hx - hy - hz
        val p100 = center + hx - hy - hz
        val p110 = center + hx + hy - hz
        val p010 = center - hx + hy - hz
        val p001 = center - hx - hy + hz
        val p101 = center + hx - hy + hz
        val p111 = center + hx + hy + hz
        val p011 = center - hx + hy + hz
        mb.addQuad(p001, p101, p111, p011)
        mb.addQuad(p100, p000, p010, p110)
        mb.addQuad(p011, p111, p110, p010)
        mb.addQuad(p000, p100, p101, p001)
        mb.addQuad(p101, p100, p110, p111)
        mb.addQuad(p000, p001, p011, p010)
    }

    fun buildSkyDome(): Mesh {
        val mb = MeshBuilder()
        val latSegs = 14
        val lonSegs = 24
        val r = 680f
        for (i in 0 until latSegs) {
            val phi0 = -PI.toFloat() * 0.5f + (i.toFloat() / latSegs) * PI.toFloat()
            val phi1 = -PI.toFloat() * 0.5f + ((i + 1).toFloat() / latSegs) * PI.toFloat()
            for (j in 0 until lonSegs) {
                val th0 = (j.toFloat() / lonSegs) * (PI.toFloat() * 2f)
                val th1 = ((j + 1).toFloat() / lonSegs) * (PI.toFloat() * 2f)
                val p00 = Vec3(cos(phi0) * cos(th0) * r, sin(phi0) * r, cos(phi0) * sin(th0) * r)
                val p10 = Vec3(cos(phi0) * cos(th1) * r, sin(phi0) * r, cos(phi0) * sin(th1) * r)
                val p11 = Vec3(cos(phi1) * cos(th1) * r, sin(phi1) * r, cos(phi1) * sin(th1) * r)
                val p01 = Vec3(cos(phi1) * cos(th0) * r, sin(phi1) * r, cos(phi1) * sin(th0) * r)
                // Inward winding
                mb.addQuad(p00, p01, p11, p10)
            }
        }
        return mb.build()
    }

    fun buildUnitQuadXZ(): Mesh {
        val mb = MeshBuilder()
        mb.addQuad(
            Vec3(-0.5f, 0f, -0.5f),
            Vec3(0.5f, 0f, -0.5f),
            Vec3(0.5f, 0f, 0.5f),
            Vec3(-0.5f, 0f, 0.5f),
            0f, 0f, 1f, 1f,
        )
        return mb.build()
    }

    fun buildUnitBillboard(): Mesh {
        val mb = MeshBuilder()
        mb.addQuad(
            Vec3(-0.5f, -0.5f, 0f),
            Vec3(0.5f, -0.5f, 0f),
            Vec3(0.5f, 0.5f, 0f),
            Vec3(-0.5f, 0.5f, 0f),
            0f, 0f, 1f, 1f,
        )
        return mb.build()
    }

    fun buildWaterPlane(cx: Float, cz: Float): Mesh {
        val mb = MeshBuilder()
        val s = 900f
        val y = -4.2f
        mb.addQuadWithNormals(
            Vec3(cx - s, y, cz - s), Vec3(0f, 1f, 0f), 0f, 0f,
            Vec3(cx + s, y, cz - s), Vec3(0f, 1f, 0f), 42f, 0f,
            Vec3(cx + s, y, cz + s), Vec3(0f, 1f, 0f), 42f, 42f,
            Vec3(cx - s, y, cz + s), Vec3(0f, 1f, 0f), 0f, 42f,
        )
        return mb.build()
    }

    fun buildTurntableDisc(): Mesh {
        val mb = MeshBuilder()
        val segs = 40
        val r = 4.6f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * (PI.toFloat() * 2f)
            val a1 = ((i + 1).toFloat() / segs) * (PI.toFloat() * 2f)
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val center = Vec3(0f, 0f, 0f)
            val p0 = Vec3(c0 * r, 0f, s0 * r)
            val p1 = Vec3(c1 * r, 0f, s1 * r)
            mb.addTri(
                center, p1, p0,
                0.5f, 0.5f,
                0.5f + c1 * 0.5f, 0.5f + s1 * 0.5f,
                0.5f + c0 * 0.5f, 0.5f + s0 * 0.5f,
            )
        }
        return mb.build()
    }
}
