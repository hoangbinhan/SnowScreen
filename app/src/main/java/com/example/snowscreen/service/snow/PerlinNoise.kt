package com.hoangbinhan.snowscreen.service.snow

import kotlin.math.floor

/**
 * Generates 2D Perlin noise for wind gusts/flutter and 3D analytical gradients
 * used to compute a divergence-free 2D curl field.
 */
object PerlinNoise {
    private val permBase = intArrayOf(
        151, 160, 137, 91, 90, 15, 131, 13, 201, 95, 96, 53, 194, 233, 7, 225,
        140, 36, 103, 30, 69, 142, 8, 99, 37, 240, 21, 10, 23, 190, 6, 148,
        247, 120, 234, 75, 0, 26, 197, 62, 94, 252, 219, 203, 117, 35, 11, 32,
        57, 177, 33, 88, 237, 149, 56, 87, 174, 20, 125, 136, 171, 168, 68, 175,
        74, 165, 71, 134, 139, 48, 27, 166, 77, 146, 158, 231, 83, 111, 229, 122,
        60, 211, 133, 230, 220, 105, 92, 41, 55, 46, 245, 40, 244, 102, 143, 54,
        65, 25, 63, 161, 1, 216, 80, 73, 209, 76, 132, 187, 208, 89, 18, 169,
        200, 196, 135, 130, 116, 188, 159, 86, 164, 100, 109, 198, 173, 186, 3, 64,
        52, 217, 226, 250, 124, 123, 5, 202, 38, 147, 118, 126, 255, 82, 85, 212,
        207, 206, 59, 227, 47, 16, 58, 17, 182, 189, 28, 42, 223, 183, 170, 213,
        119, 248, 152, 2, 44, 154, 163, 70, 221, 153, 101, 155, 167, 43, 172, 9,
        129, 22, 39, 253, 19, 98, 108, 110, 79, 113, 224, 232, 178, 185, 112, 104,
        218, 246, 97, 228, 251, 34, 242, 193, 238, 210, 144, 12, 191, 179, 162, 241,
        81, 51, 145, 235, 249, 14, 239, 107, 49, 192, 214, 31, 181, 199, 106, 157,
        184, 84, 204, 176, 115, 121, 50, 45, 127, 4, 150, 254, 138, 236, 205, 93,
        222, 114, 67, 29, 24, 72, 243, 141, 128, 195, 78, 66, 215, 61, 156, 180
    )

    private val perm = IntArray(512) { permBase[it and 255] }
    private val gradXTable = FloatArray(16) { grad3(it, 1f, 0f, 0f) }
    private val gradYTable = FloatArray(16) { grad3(it, 0f, 1f, 0f) }

    private fun fade(t: Float) = t * t * t * (t * (t * 6f - 15f) + 10f)
    private fun fadeDeriv(t: Float) = 30f * t * t * (t * (t - 2f) + 1f)
    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun grad3(hash: Int, x: Float, y: Float, z: Float): Float {
        val h = hash and 15
        val u = if (h < 8) x else y
        val v = when {
            h < 4 -> y
            h == 12 || h == 14 -> x
            else -> z
        }
        return (if ((h and 1) == 0) u else -u) + (if ((h and 2) == 0) v else -v)
    }

    fun perlin2(x: Float, y: Float): Float {
        val xi0 = floor(x.toDouble()).toFloat()
        val yi0 = floor(y.toDouble()).toFloat()
        val ix = xi0.toInt() and 255
        val iy = yi0.toInt() and 255
        val fx = x - xi0
        val fy = y - yi0
        val u = fade(fx)
        val v = fade(fy)

        val a = perm[ix] + iy
        val b = perm[ix + 1] + iy
        val nx0 = lerp(
            grad3(perm[perm[a]], fx, fy, 0f),
            grad3(perm[perm[b]], fx - 1f, fy, 0f),
            u
        )
        val nx1 = lerp(
            grad3(perm[perm[a + 1]], fx, fy - 1f, 0f),
            grad3(perm[perm[b + 1]], fx - 1f, fy - 1f, 0f),
            u
        )
        return lerp(nx0, nx1, v)
    }

    /** Writes (dN/dx, dN/dy) into [out][0..1] to form 2D curl (+dN/dy, -dN/dx). */
    fun perlin3GradXY(x: Float, y: Float, z: Float, out: FloatArray) {
        val xi0 = floor(x.toDouble()).toFloat()
        val yi0 = floor(y.toDouble()).toFloat()
        val zi0 = floor(z.toDouble()).toFloat()
        val ix = xi0.toInt() and 255
        val iy = yi0.toInt() and 255
        val iz = zi0.toInt() and 255
        val fx = x - xi0
        val fy = y - yi0
        val fz = z - zi0
        val u = fade(fx)
        val v = fade(fy)
        val w = fade(fz)

        val a = perm[ix] + iy
        val aa = perm[a] + iz
        val ab = perm[a + 1] + iz
        val b = perm[ix + 1] + iy
        val ba = perm[b] + iz
        val bb = perm[b + 1] + iz

        val h000 = perm[aa] and 15
        val h100 = perm[ba] and 15
        val h010 = perm[ab] and 15
        val h110 = perm[bb] and 15
        val h001 = perm[aa + 1] and 15
        val h101 = perm[ba + 1] and 15
        val h011 = perm[ab + 1] and 15
        val h111 = perm[bb + 1] and 15

        val n000 = grad3(h000, fx, fy, fz)
        val n100 = grad3(h100, fx - 1f, fy, fz)
        val n010 = grad3(h010, fx, fy - 1f, fz)
        val n110 = grad3(h110, fx - 1f, fy - 1f, fz)
        val n001 = grad3(h001, fx, fy, fz - 1f)
        val n101 = grad3(h101, fx - 1f, fy, fz - 1f)
        val n011 = grad3(h011, fx, fy - 1f, fz - 1f)
        val n111 = grad3(h111, fx - 1f, fy - 1f, fz - 1f)

        val k0 = n100 - n000
        val k1 = n010 - n000
        val k2 = n000 - n100 - n010 + n110
        val k3 = n000 - n100 - n001 + n101
        val k4 = n000 - n010 - n001 + n011
        val k5 = -n000 + n100 + n010 - n110 + n001 - n101 - n011 + n111

        fun trilinear(table: FloatArray): Float {
            val c00 = lerp(table[h000], table[h100], u)
            val c10 = lerp(table[h010], table[h110], u)
            val c01 = lerp(table[h001], table[h101], u)
            val c11 = lerp(table[h011], table[h111], u)
            return lerp(lerp(c00, c10, v), lerp(c01, c11, v), w)
        }

        out[0] = trilinear(gradXTable) + fadeDeriv(fx) * (k0 + k2 * v + k3 * w + k5 * v * w)
        out[1] = trilinear(gradYTable) + fadeDeriv(fy) * (k1 + k2 * u + k4 * w + k5 * u * w)
    }
}
