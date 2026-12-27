package com.example.game

import com.example.data.TrackId
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-6f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )
}

data class TrackSample(
    val index: Int,
    val s: Float,         // cumulative arc length from start
    val pos: Vec3,
    val forward: Vec3,    // unit tangent
    val right: Vec3,      // unit right perpendicular on banked plane
    val up: Vec3,         // unit up perpendicular on banked plane
    val headingRad: Float,
    val curvature: Float, // signed turn rate (+ right, - left)
    val bankRad: Float,
    val curbLeft: Boolean,
    val curbRight: Boolean,
)

enum class PropType {
    PALM_TREE,
    PINE_TREE,
    SKYSCRAPER,
    GRANDSTAND,
    LAMP_POST,
    BOULDER,
    BILLBOARD,
}

data class TrackProp(
    val type: PropType,
    val x: Float,
    val y: Float,
    val z: Float,
    val yawRad: Float,
    val scaleX: Float,
    val scaleY: Float,
    val scaleZ: Float,
    val colorIndex: Int,
)

data class GantryArch(
    val sampleIndex: Int,
    val isStartFinish: Boolean,
)

class TrackData(
    val trackId: TrackId,
    val samples: List<TrackSample>,
    val totalLength: Float,
    val halfWidth: Float,
    val props: List<TrackProp>,
    val gantries: List<GantryArch>,
    val miniMapOutline: List<Pair<Float, Float>>, // normalized 0..1 coordinates
    private val minX: Float,
    private val maxX: Float,
    private val minZ: Float,
    private val maxZ: Float,
) {
    fun sampleAtS(rawS: Float): TrackSample {
        var s = rawS % totalLength
        if (s < 0f) s += totalLength
        // Binary search
        var lo = 0
        var hi = samples.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (samples[mid].s <= s) lo = mid else hi = mid - 1
        }
        return samples[lo]
    }

    fun normalizeForMiniMap(x: Float, z: Float): Pair<Float, Float> {
        val span = max(maxX - minX, maxZ - minZ).coerceAtLeast(1f)
        val padX = (span - (maxX - minX)) * 0.5f
        val padZ = (span - (maxZ - minZ)) * 0.5f
        val nx = (x - minX + padX) / span
        val nz = (z - minZ + padZ) / span
        return Pair(nx.coerceIn(0.05f, 0.95f), nz.coerceIn(0.05f, 0.95f))
    }

    /**
     * Finds the nearest track sample index to a world (x, z), searching around a hint index first.
     */
    fun findNearestSampleIndex(x: Float, z: Float, hintIndex: Int, searchWindow: Int = 28): Int {
        val n = samples.size
        var bestIdx = hintIndex.floorMod(n)
        var bestDistSq = Float.MAX_VALUE
        for (offset in -searchWindow..searchWindow) {
            val idx = (hintIndex + offset).floorMod(n)
            val p = samples[idx].pos
            val dx = x - p.x
            val dz = z - p.z
            val d2 = dx * dx + dz * dz
            if (d2 < bestDistSq) {
                bestDistSq = d2
                bestIdx = idx
            }
        }
        // Fallback full scan if drifted very far
        if (bestDistSq > 1600f) {
            for (idx in 0 until n) {
                val p = samples[idx].pos
                val dx = x - p.x
                val dz = z - p.z
                val d2 = dx * dx + dz * dz
                if (d2 < bestDistSq) {
                    bestDistSq = d2
                    bestIdx = idx
                }
            }
        }
        return bestIdx
    }

    companion object {
        private fun Int.floorMod(mod: Int): Int {
            val r = this % mod
            return if (r < 0) r + mod else r
        }

        private fun catmullRom(p0: Vec3, p1: Vec3, p2: Vec3, p3: Vec3, t: Float): Vec3 {
            val t2 = t * t
            val t3 = t2 * t
            val x = 0.5f * ((2f * p1.x) +
                (-p0.x + p2.x) * t +
                (2f * p0.x - 5f * p1.x + 4f * p2.x - p3.x) * t2 +
                (-p0.x + 3f * p1.x - 3f * p2.x + p3.x) * t3)
            val y = 0.5f * ((2f * p1.y) +
                (-p0.y + p2.y) * t +
                (2f * p0.y - 5f * p1.y + 4f * p2.y - p3.y) * t2 +
                (-p0.y + 3f * p1.y - 3f * p2.y + p3.y) * t3)
            val z = 0.5f * ((2f * p1.z) +
                (-p0.z + p2.z) * t +
                (2f * p0.z - 5f * p1.z + 4f * p2.z - p3.z) * t2 +
                (-p0.z + 3f * p1.z - 3f * p2.z + p3.z) * t3)
            return Vec3(x, y, z)
        }

        fun build(trackId: TrackId): TrackData {
            val controlPoints = when (trackId) {
                TrackId.MONACO_BAY -> listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(0f, 0f, -120f),
                    Vec3(45f, 3f, -240f),
                    Vec3(150f, 7f, -290f),
                    Vec3(260f, 4f, -230f),
                    Vec3(315f, 2f, -120f),
                    Vec3(260f, 6f, 0f),
                    Vec3(195f, 10f, 95f),
                    Vec3(240f, 7f, 210f),
                    Vec3(155f, 2f, 295f),
                    Vec3(45f, 0f, 240f),
                    Vec3(0f, 0f, 125f),
                )
                TrackId.REDLINE_PASS -> listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(0f, 4f, -135f),
                    Vec3(65f, 14f, -270f),
                    Vec3(195f, 20f, -315f),
                    Vec3(325f, 11f, -225f),
                    Vec3(290f, 3f, -90f),
                    Vec3(215f, 6f, 5f),
                    Vec3(300f, 14f, 125f),
                    Vec3(265f, 18f, 255f),
                    Vec3(140f, 9f, 325f),
                    Vec3(30f, 2f, 260f),
                    Vec3(-35f, 0f, 130f),
                )
                TrackId.NEO_TOKYO -> listOf(
                    Vec3(0f, 0f, 0f),
                    Vec3(0f, 0f, -150f),
                    Vec3(-30f, 8f, -275f),
                    Vec3(90f, 14f, -345f),
                    Vec3(240f, 8f, -300f),
                    Vec3(305f, 0f, -180f),
                    Vec3(230f, 0f, -80f),
                    Vec3(320f, 6f, 45f),
                    Vec3(295f, 12f, 195f),
                    Vec3(175f, 6f, 300f),
                    Vec3(55f, 0f, 270f),
                    Vec3(0f, 0f, 140f),
                )
            }

            val subdivisions = 26
            val rawPts = ArrayList<Vec3>(controlPoints.size * subdivisions)
            val cpCount = controlPoints.size
            for (i in 0 until cpCount) {
                val p0 = controlPoints[(i - 1 + cpCount) % cpCount]
                val p1 = controlPoints[i]
                val p2 = controlPoints[(i + 1) % cpCount]
                val p3 = controlPoints[(i + 2) % cpCount]
                for (j in 0 until subdivisions) {
                    rawPts.add(catmullRom(p0, p1, p2, p3, j.toFloat() / subdivisions))
                }
            }

            val n = rawPts.size
            val arcLengths = FloatArray(n)
            var total = 0f
            for (i in 0 until n) {
                arcLengths[i] = total
                val next = rawPts[(i + 1) % n]
                total += (next - rawPts[i]).length()
            }

            // Compute signed curvature and smooth banking
            val rawCurv = FloatArray(n)
            for (i in 0 until n) {
                val prev = rawPts[(i - 2 + n) % n]
                val curr = rawPts[i]
                val next = rawPts[(i + 2) % n]
                val d1 = (curr - prev).normalized()
                val d2 = (next - curr).normalized()
                val crossY = d1.x * d2.z - d1.z * d2.x
                rawCurv[i] = crossY
            }

            val samples = ArrayList<TrackSample>(n)
            var minX = Float.MAX_VALUE
            var maxX = -Float.MAX_VALUE
            var minZ = Float.MAX_VALUE
            var maxZ = -Float.MAX_VALUE

            for (i in 0 until n) {
                val p = rawPts[i]
                if (p.x < minX) minX = p.x
                if (p.x > maxX) maxX = p.x
                if (p.z < minZ) minZ = p.z
                if (p.z > maxZ) maxZ = p.z

                val prev = rawPts[(i - 1 + n) % n]
                val next = rawPts[(i + 1) % n]
                val forward = (next - prev).normalized()
                val worldUp = Vec3(0f, 1f, 0f)
                val flatRight = forward.cross(worldUp).normalized()

                // Smoothed curvature for banking & apex curbs
                var curvSum = 0f
                for (k in -3..3) curvSum += rawCurv[(i + k + n) % n]
                val curv = curvSum / 7f

                // Banking slightly leans inward into corners
                val bankRad = (curv * 1.4f).coerceIn(-0.14f, 0.14f)
                val cosB = cos(bankRad)
                val sinB = sin(bankRad)
                val upFromFlat = flatRight.cross(forward).normalized()
                val right = (flatRight * cosB + upFromFlat * sinB).normalized()
                val up = (upFromFlat * cosB - flatRight * sinB).normalized()

                val headingRad = atan2(forward.x, forward.z)
                val curbLeft = curv < -0.045f
                val curbRight = curv > 0.045f

                samples.add(
                    TrackSample(
                        index = i,
                        s = arcLengths[i],
                        pos = p,
                        forward = forward,
                        right = right,
                        up = up,
                        headingRad = headingRad,
                        curvature = curv,
                        bankRad = bankRad,
                        curbLeft = curbLeft,
                        curbRight = curbRight,
                    )
                )
            }

            // Build gantries (start/finish + 2 sector arches)
            val gantries = listOf(
                GantryArch(0, isStartFinish = true),
                GantryArch(n / 3, isStartFinish = false),
                GantryArch((n * 2) / 3, isStartFinish = false),
            )

            // Build rich deterministic roadside props
            val props = buildProps(trackId, samples, trackId.roadHalfWidth)

            // Build normalized minimap outline
            val span = max(maxX - minX, maxZ - minZ).coerceAtLeast(1f)
            val padX = (span - (maxX - minX)) * 0.5f
            val padZ = (span - (maxZ - minZ)) * 0.5f
            val outline = samples.filterIndexed { idx, _ -> idx % 3 == 0 }.map { s ->
                Pair(
                    ((s.pos.x - minX + padX) / span).coerceIn(0.05f, 0.95f),
                    ((s.pos.z - minZ + padZ) / span).coerceIn(0.05f, 0.95f),
                )
            }

            return TrackData(
                trackId = trackId,
                samples = samples,
                totalLength = total,
                halfWidth = trackId.roadHalfWidth,
                props = props,
                gantries = gantries,
                miniMapOutline = outline,
                minX = minX,
                maxX = maxX,
                minZ = minZ,
                maxZ = maxZ,
            )
        }

        private fun hashFloat(seed: Int): Float {
            var x = seed * 374761393 + 668265263
            x = (x xor (x ushr 13)) * 1274126177
            x = x xor (x ushr 16)
            return (x and 0x7fffffff).toFloat() / 0x7fffffff.toFloat()
        }

        private fun isTooCloseToTrack(
            px: Float,
            pz: Float,
            samples: List<TrackSample>,
            minClearance: Float,
        ): Boolean {
            val minSq = minClearance * minClearance
            for (i in samples.indices step 4) {
                val sp = samples[i].pos
                val dx = px - sp.x
                val dz = pz - sp.z
                if (dx * dx + dz * dz < minSq) return true
            }
            return false
        }

        private fun buildProps(
            trackId: TrackId,
            samples: List<TrackSample>,
            halfWidth: Float,
        ): List<TrackProp> {
            val list = ArrayList<TrackProp>(400)
            val n = samples.size

            // Grandstands near start/finish straight
            for (i in listOf(4, 10, n - 8, n - 14)) {
                val s = samples[(i + n) % n]
                val side = if (i % 2 == 0) 1f else -1f
                val dist = halfWidth + 14.5f
                val pos = s.pos + s.right * (side * dist)
                list.add(
                    TrackProp(
                        type = PropType.GRANDSTAND,
                        x = pos.x,
                        y = pos.y - 0.5f,
                        z = pos.z,
                        yawRad = s.headingRad + if (side > 0f) -PI.toFloat() / 2f else PI.toFloat() / 2f,
                        scaleX = 1f,
                        scaleY = 1f,
                        scaleZ = 1f,
                        colorIndex = (i and 3),
                    )
                )
            }

            // Streetlamp poles lining both sides of track evenly
            for (i in 0 until n step 7) {
                val s = samples[i]
                for (side in listOf(-1f, 1f)) {
                    val dist = halfWidth + 2.4f
                    val pos = s.pos + s.right * (side * dist)
                    list.add(
                        TrackProp(
                            type = PropType.LAMP_POST,
                            x = pos.x,
                            y = pos.y,
                            z = pos.z,
                            yawRad = s.headingRad + if (side > 0f) 0f else PI.toFloat(),
                            scaleX = 1f,
                            scaleY = 1f,
                            scaleZ = 1f,
                            colorIndex = i % 2,
                        )
                    )
                }
            }

            // Environmental props per track theme
            val stride = if (trackId == TrackId.NEO_TOKYO) 3 else 4
            for (i in 0 until n step stride) {
                val s = samples[i]
                for (side in listOf(-1f, 1f)) {
                    val seed = i * 31 + (if (side > 0f) 17 else 97)
                    val r = hashFloat(seed)
                    val r2 = hashFloat(seed + 5)
                    val r3 = hashFloat(seed + 13)
                    val dist = when (trackId.theme) {
                        com.example.data.TrackTheme.NEON_CYBER -> halfWidth + 14f + r * 28f
                        else -> halfWidth + 7.5f + r * 30f
                    }
                    val pos = s.pos + s.right * (side * dist)
                    if (isTooCloseToTrack(pos.x, pos.z, samples, halfWidth + 6.5f)) continue

                    when (trackId.theme) {
                        com.example.data.TrackTheme.COASTAL_SUNSET -> {
                            val type = if (r2 > 0.2f) PropType.PALM_TREE else PropType.BOULDER
                            list.add(
                                TrackProp(
                                    type = type,
                                    x = pos.x,
                                    y = pos.y - 0.6f,
                                    z = pos.z,
                                    yawRad = r3 * 6.28f,
                                    scaleX = 0.85f + r * 0.65f,
                                    scaleY = 0.8f + r2 * 0.7f,
                                    scaleZ = 0.85f + r * 0.65f,
                                    colorIndex = (r * 4f).toInt(),
                                )
                            )
                        }
                        com.example.data.TrackTheme.ALPINE_CANYON -> {
                            val type = when {
                                r2 > 0.24f -> PropType.PINE_TREE
                                else -> PropType.BOULDER
                            }
                            list.add(
                                TrackProp(
                                    type = type,
                                    x = pos.x,
                                    y = pos.y - 0.8f,
                                    z = pos.z,
                                    yawRad = r3 * 6.28f,
                                    scaleX = 0.9f + r * 0.8f,
                                    scaleY = 0.85f + r2 * 1.15f,
                                    scaleZ = 0.9f + r * 0.8f,
                                    colorIndex = (r * 3f).toInt(),
                                )
                            )
                        }
                        com.example.data.TrackTheme.NEON_CYBER -> {
                            val type = if (r2 > 0.14f) PropType.SKYSCRAPER else PropType.BILLBOARD
                            list.add(
                                TrackProp(
                                    type = type,
                                    x = pos.x,
                                    y = pos.y - 12f,
                                    z = pos.z,
                                    yawRad = s.headingRad,
                                    scaleX = 0.85f + r * 1.1f,
                                    scaleY = 0.75f + r2 * 2.1f,
                                    scaleZ = 0.85f + r3 * 1.1f,
                                    colorIndex = (r * 5f).toInt(),
                                )
                            )
                        }
                    }
                }
            }

            // Extra outer dramatic skyline / mountain silhouette ring
            val ringCount = if (trackId == TrackId.NEO_TOKYO) 38 else 26
            val cx = samples.map { it.pos.x }.average().toFloat()
            val cz = samples.map { it.pos.z }.average().toFloat()
            for (k in 0 until ringCount) {
                val angle = (k.toFloat() / ringCount) * (PI.toFloat() * 2f)
                val r = hashFloat(k * 99 + 11)
                val radius = 380f + r * 160f
                val bx = cx + cos(angle) * radius
                val bz = cz + sin(angle) * radius
                if (trackId == TrackId.NEO_TOKYO) {
                    list.add(
                        TrackProp(
                            type = PropType.SKYSCRAPER,
                            x = bx,
                            y = -20f,
                            z = bz,
                            yawRad = -angle,
                            scaleX = 2.6f + r * 2.4f,
                            scaleY = 2.8f + hashFloat(k * 41) * 4.2f,
                            scaleZ = 2.6f + r * 2.0f,
                            colorIndex = k % 5,
                        )
                    )
                } else {
                    list.add(
                        TrackProp(
                            type = PropType.BOULDER,
                            x = bx,
                            y = -18f,
                            z = bz,
                            yawRad = angle,
                            scaleX = 16f + r * 18f,
                            scaleY = 14f + hashFloat(k * 73) * 26f,
                            scaleZ = 16f + r * 18f,
                            colorIndex = k % 3,
                        )
                    )
                }
            }

            return list
        }
    }
}
