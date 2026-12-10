# Hướng dẫn tái tạo hiệu ứng tuyết rơi cho ứng dụng Kotlin (Android)

Tài liệu này tổng hợp đầy đủ kiến trúc, công thức toán học, bộ hằng số và mã nguồn Kotlin mẫu để bạn có thể tích hợp trực tiếp hiệu ứng tuyết rơi vào app Android (Jetpack Compose hoặc XML View / System Overlay).

---

## 1. Tổng quan cơ chế hoạt động

Hiệu ứng được chia thành **4 phần chính**:
1. **Tạo hình bông tuyết bằng thuật toán (`SnowAtlas`)**: Không dùng file ảnh PNG có sẵn mà tự sinh bitmap trắng có độ trong suốt (ARGB_8888) trong RAM kèm chuỗi **mipmap** (`64→32→16→8` và `128→64→32→16→8`).
   - **Tuyết chính**: 8 biến thể bông tuyết kích thước `64×64`, viền méo tự nhiên bằng sóng sin hài (harmonics) và làm mềm cạnh bằng `smoothstep`.
   - **Bokeh tiền cảnh**: 1 biến thể `128×128` hình tròn mờ kiểu Gaussian (`exp(-4.5 * r²)`), rơi nhanh gấp `2.2x` để tạo chiều sâu ống kính.
2. **Mô phỏng vật lý & nhiễu xoáy 3D (`SnowEngine` + `PerlinNoise`)**:
   - Dùng **Structure-of-Arrays** (`FloatArray` song song thay vì tạo hàng trăm object) để tránh rác bộ nhớ (GC).
   - Phân chia các hạt vào nhiều **tầng chiều sâu** (tầng gần to hơn, rõ hơn, rơi nhanh hơn, chịu gió mạnh hơn).
   - Tính **đạo hàm giải tích của Perlin Noise 3D** để tạo **trường xoáy 2D Curl** `(+∂N/∂y, -∂N/∂x)` giúp tuyết bay cuộn tự nhiên mà không bị tụm lại một chỗ.
   - Tạo **gió giật chạy ngang màn hình** bằng sóng Perlin 2D bước sóng `2500 dp`, kết hợp lực nâng nhẹ theo trục Y khi gió mạnh.
3. **Vẽ gộp GPU trong 1 lệnh (`SnowView`)**:
   - Dùng `Choreographer.FrameCallback` đồng bộ nhịp quét màn hình.
   - Trên Android 10+ (API ≥ 29) có tăng tốc phần cứng: gom toàn bộ hạt hiển thị vào **1 lệnh `Canvas.drawVertices(TRIANGLES, ...)`** duy nhất với `BitmapShader`.
   - Trên máy cũ hơn: dùng `Canvas.drawBitmap(...)`.

---

## 2. Bảng Preset & Quy đổi thông số

### 4 Preset mặc định
| Mood | Intensity (1..10) | Size | Wind Angle | Wind Strength | Speed (1..10) | Layers | Turbulence | Gusts |
|---|---:|:---:|---:|:---:|---:|---:|---:|---:|
| `FIRST_SNOW` | 3 | S | 180° | Calm | 2 | 3 | 0.4 | 0.3 |
| `FLUFF` | 5 | S | 240° | Gentle | 2 | 3 | 0.6 | 0.3 |
| `HEAVY` | 6 | M | 240° | Gentle | 5 | 4 | 0.5 | 0.4 |
| `BLIZZARD` | 9 | L | 240° | Gusty | 7 | 5 | 0.7 | 0.8 |

### Công thức chuyển sang `SnowConfig`
- `density = lerp(0.6f, 7.0f, (intensity - 1) / 9f)`
- `fallSpeed = lerp(25f, 115f, (speed - 1) / 9f)` (đơn vị `dp/s`)
- `sizeScale`: `S = 0.75f`, `M = 1.0f`, `L = 1.35f` → `minRadius = 1.2f * sizeScale`, `maxRadius = 4.2f * sizeScale` (`dp`)
- `wind`: `Calm = 0f`, `Gentle = 35f`, `Gusty = 80f` nhân với `sin(toRadians(windAngle))`
- `gusts = clamp(gustParam + (0.3f nếu Gusty else 0f), 0f, 1f) * 45f`
- `turbulence = clamp(turbParam, 0f, 1f) * 40f`, `flutter = clamp(turbParam, 0f, 1f) * 5f`
- **Lớp bokeh tiền cảnh**: `density = 0.15f`, `fallSpeed *= 2.2f`, `minRadius = 4f`, `maxRadius = 8f`, `layers = 2`, `opacity = 0.4f`, `wind *= 2.2f`, `gusts *= 2.2f`, `turbulence *= 2.2f`, `flutter *= 2f`, `respawnSpread = 1.5f`.

---

## 3. Mã nguồn Kotlin hoàn chỉnh

### A. `PerlinNoise.kt` — Perlin 2D & 3D Analytical Curl Noise

```kotlin
package com.example.snow

import kotlin.math.floor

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

    /** Trả về (dN/dx, dN/dy) vào mảng out[0..1] để tạo 2D curl (+dN/dy, -dN/dx). */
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
```

---

### B. `SnowAtlas.kt` — Sinh Sprite Atlas + Mipmap tự động

```kotlin
package com.example.snow

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.*
import kotlin.random.Random

class SnowAtlas(
    val bitmap: Bitmap,
    private val mipLevels: List<Array<Rect>>,
    val paddingScale: Float
) {
    fun rectFor(variantSeed: Float, diameterPx: Float): Rect {
        var level = 0
        while (level + 1 < mipLevels.size && mipLevels[level + 1][0].width().toFloat() >= diameterPx) {
            level++
        }
        val rects = mipLevels[level]
        val idx = (variantSeed * rects.size).toInt().coerceAtMost(rects.size - 1)
        return rects[idx]
    }

    companion object {
        fun createMain(rng: Random = Random(0xA11CE)): SnowAtlas {
            val harmonics = floatArrayOf(
                0f, 0f, 0.03f, 0.035f, 0f, 0.03f, 0f, 0.025f, 0f, 0.02f, 0f, 0.018f
            )
            return generate(8, 64, harmonics, 0.44f, 1.6f, rng) { r ->
                val t = ((r - 0.25f) / 0.75f).coerceIn(0f, 1f)
                1f - t * t * (3f - 2f * t)
            }
        }

        fun createBokeh(rng: Random = Random(0xB04E4)): SnowAtlas =
            generate(1, 128, floatArrayOf(), 0.46f, 2.8f, rng) { r ->
                exp((-4.5f * r * r).toDouble()).toFloat()
            }

        private fun generate(
            count: Int,
            baseSize: Int,
            harmonics: FloatArray,
            radiusScale: Float,
            paddingScale: Float,
            rng: Random,
            falloff: (Float) -> Float
        ): SnowAtlas {
            val half = baseSize / 2f
            var currentTiles = List(count) {
                val phases = FloatArray(harmonics.size) { rng.nextFloat() * (2f * PI.toFloat()) }
                FloatArray(baseSize * baseSize) { idx ->
                    val dx = (idx % baseSize) + 0.5f - half
                    val dy = (idx / baseSize) + 0.5f - half
                    val theta = atan2(dy.toDouble(), dx.toDouble()).toFloat()
                    var mod = 1f
                    for (k in harmonics.indices) {
                        val amp = harmonics[k]
                        if (amp != 0f) mod += amp * sin((k * theta + phases[k]).toDouble()).toFloat()
                    }
                    val dist = sqrt((dx * dx + dy * dy).toDouble()).toFloat()
                    falloff(dist / (radiusScale * baseSize * mod)).coerceIn(0f, 1f)
                }
            }

            val mipSizes = generateSequence(baseSize) { it / 2 }.takeWhile { it >= 8 }.toList()
            val atlasW = baseSize * count
            val atlasH = mipSizes.sum()
            val pixels = IntArray(atlasW * atlasH)
            val rectsList = ArrayList<Array<Rect>>(mipSizes.size)

            var yOffset = 0
            mipSizes.forEachIndexed { levelIdx, sz ->
                if (levelIdx > 0) {
                    val prevSz = sz * 2
                    currentTiles = currentTiles.map { src ->
                        FloatArray(sz * sz) { i ->
                            val sx = (i % sz) * 2
                            val sy = (i / sz) * 2
                            (src[sy * prevSz + sx] + src[sy * prevSz + sx + 1] +
                                src[(sy + 1) * prevSz + sx] + src[(sy + 1) * prevSz + sx + 1]) * 0.25f
                        }
                    }
                }
                val rowRects = Array(count) { v ->
                    val xOff = v * sz
                    val tile = currentTiles[v]
                    for (py in 0 until sz) {
                        for (px in 0 until sz) {
                            val alpha = (tile[py * sz + px] * 255f).toInt().coerceIn(0, 255)
                            pixels[(yOffset + py) * atlasW + xOff + px] = (alpha shl 24) or 0x00FFFFFF
                        }
                    }
                    Rect(xOff, yOffset, xOff + sz, yOffset + sz)
                }
                rectsList.add(rowRects)
                yOffset += sz
            }

            val bmp = Bitmap.createBitmap(pixels, atlasW, atlasH, Bitmap.Config.ARGB_8888)
            return SnowAtlas(bmp, rectsList, paddingScale)
        }
    }
}
```

---

### C. `SnowEngine.kt` — Mô phỏng hạt tuyết & gió xoáy

```kotlin
package com.example.snow

import kotlin.math.*
import kotlin.random.Random

data class SnowConfig(
    val density: Float,
    val fallSpeed: Float,
    val minRadius: Float,
    val maxRadius: Float,
    val layers: Int,
    val wind: Float,
    val opacity: Float,
    val gusts: Float,
    val turbulence: Float,
    val flutter: Float,
    val respawnSpread: Float = 0f
)

class SnowEngine(private var config: SnowConfig, private val dpDensity: Float, seed: Int = 1) {
    private val rng = Random(seed)
    var width = 0f; private set
    var height = 0f; private set
    var count = 0; private set

    private var curFallSpeed = config.fallSpeed
    private var curWind = config.wind
    private var curGusts = config.gusts
    private var curTurbulence = config.turbulence
    private var curFlutter = config.flutter
    private var curMinRadius = config.minRadius
    private var curMaxRadius = config.maxRadius
    private var curOpacity = config.opacity

    private var timeP = 0f; private var timeQ = 0f; private var timeR = 0f
    private var windSign = 1f; private var frameCount = 0; private var noiseStride = 1
    private val curlTmp = FloatArray(2)

    private var randLayer = FloatArray(0); private var randSize = FloatArray(0)
    var randVariant = FloatArray(0); private set
    private var randFlutterY = FloatArray(0); private var randSpeed = FloatArray(0)
    private var randTurb = FloatArray(0)

    private var baseFall = FloatArray(0); private var baseWind = FloatArray(0)
    private var gustAmp = FloatArray(0); private var turbAmp = FloatArray(0)
    private var flutterAmp = FloatArray(0); private var dirSign = FloatArray(0)
    private var turbScale = FloatArray(0); private var flutterSpeed = FloatArray(0)
    private var tau = FloatArray(0); private var zPhase = FloatArray(0)
    var radius = FloatArray(0); private set
    var alpha = FloatArray(0); private set

    private var posX = FloatArray(0); private var posY = FloatArray(0)
    private var velX = FloatArray(0); private var targetVx = FloatArray(0)
    private var curlVy = FloatArray(0); private var gustLift = FloatArray(0)
    private var flutterPhase = FloatArray(0)
    var drawX = FloatArray(0); private set
    var drawY = FloatArray(0); private set

    private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

    private fun gustWave(phase: Float): Float {
        val t = ((PerlinNoise.perlin2(phase, 91.7f) - 0.1f) / 0.35f).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun targetCount(): Int {
        if (width <= 0f || height <= 0f || config.density <= 0f) return 0
        val wDp = width / dpDensity
        val hDp = height / dpDensity
        return ((wDp * hDp / 10000f) * config.density).roundToInt().coerceAtMost(1500)
    }

    fun resize(w: Int, h: Int) {
        val fw = w.toFloat(); val fh = h.toFloat()
        if (fw == width && fh == height) return
        if (width > 0f && height > 0f) {
            val sx = fw / width; val sy = fh / height
            for (i in 0 until count) { posX[i] *= sx; posY[i] *= sy }
        }
        width = fw; height = fh
        ensureCapacityAndSpawn()
        for (i in 0 until count) updateFlutterDraw(i)
    }

    fun setConfig(newCfg: SnowConfig, instant: Boolean = false) {
        config = newCfg
        if (instant || count == 0) {
            curFallSpeed = newCfg.fallSpeed; curWind = newCfg.wind; curGusts = newCfg.gusts
            curTurbulence = newCfg.turbulence; curFlutter = newCfg.flutter
            curMinRadius = newCfg.minRadius; curMaxRadius = newCfg.maxRadius; curOpacity = newCfg.opacity
        }
        if (instant) for (i in 0 until count) recomputeParams(i)
        val target = targetCount()
        pruneAbove(target)
        ensureCapacityAndSpawn()
    }

    private fun recomputeParams(i: Int) {
        val layers = config.layers.coerceAtLeast(1)
        val layerT = if (layers == 1) 1f else {
            min((randLayer[i] * layers).toInt(), layers - 1) / (layers - 1f)
        }
        val depthScale = lerp(0.4f, 1f, layerT) * dpDensity
        baseFall[i] = curFallSpeed * depthScale * lerp(0.75f, 1.25f, randSpeed[i])
        baseWind[i] = curWind * depthScale
        gustAmp[i] = curGusts * depthScale
        turbAmp[i] = curTurbulence * depthScale
        turbScale[i] = lerp(0.6f, 1.4f, randTurb[i])
        dirSign[i] = if (abs(curWind) < 1f) 0f else sign(curWind)
        flutterAmp[i] = curFlutter * dpDensity * lerp(0.5f, 1f, layerT)
        flutterSpeed[i] = lerp(0.25f, 0.6f, randSize[i])
        tau[i] = lerp(0.15f, 0.35f, randSize[i])
        zPhase[i] = 37.3f * layerT
        radius[i] = lerp(curMinRadius, curMaxRadius, layerT) * lerp(0.8f, 1.2f, randSize[i]) * dpDensity
        alpha[i] = curOpacity * lerp(0.25f, 1f, layerT)
    }

    private fun initParticle(i: Int) {
        randLayer[i] = rng.nextFloat(); randSize[i] = rng.nextFloat()
        randVariant[i] = rng.nextFloat(); randFlutterY[i] = rng.nextFloat() * 256f
        flutterPhase[i] = rng.nextFloat() * 256f; randSpeed[i] = rng.nextFloat()
        randTurb[i] = rng.nextFloat(); posX[i] = rng.nextFloat() * width
        recomputeParams(i)
        sampleCurl(i)
        velX[i] = targetVx[i]
    }

    private fun sampleCurl(i: Int) {
        val xDp = posX[i] / dpDensity; val yDp = posY[i] / dpDensity
        PerlinNoise.perlin3GradXY(xDp / 180f, yDp / 180f, timeP + zPhase[i], curlTmp)
        val s = if (dirSign[i] == 0f) windSign else dirSign[i]
        val gust = gustWave(timeQ - (xDp * s) / 2500f) * gustAmp[i] * turbScale[i]
        targetVx[i] = baseWind[i] + s * gust + curlTmp[1] * turbAmp[i] * turbScale[i]
        curlVy[i] = -curlTmp[0] * turbAmp[i] * turbScale[i] * 0.5f
        gustLift[i] = gust * 0.5f
    }

    private fun updateFlutterDraw(i: Int) {
        val ph = flutterPhase[i]; val b = randFlutterY[i]; val amp = flutterAmp[i]
        drawX[i] = posX[i] + PerlinNoise.perlin2(ph, b) * amp
        drawY[i] = posY[i] + PerlinNoise.perlin2(ph, b + 101.3f) * amp * 0.5f
    }

    private fun swapRemove(i: Int) {
        val last = count - 1
        if (i != last) {
            randLayer[i] = randLayer[last]; randSize[i] = randSize[last]
            randVariant[i] = randVariant[last]; randFlutterY[i] = randFlutterY[last]
            randSpeed[i] = randSpeed[last]; randTurb[i] = randTurb[last]
            baseFall[i] = baseFall[last]; baseWind[i] = baseWind[last]
            gustAmp[i] = gustAmp[last]; turbAmp[i] = turbAmp[last]
            flutterAmp[i] = flutterAmp[last]; dirSign[i] = dirSign[last]
            turbScale[i] = turbScale[last]; flutterSpeed[i] = flutterSpeed[last]
            tau[i] = tau[last]; zPhase[i] = zPhase[last]
            radius[i] = radius[last]; alpha[i] = alpha[last]
            posX[i] = posX[last]; posY[i] = posY[last]
            velX[i] = velX[last]; targetVx[i] = targetVx[last]
            curlVy[i] = curlVy[last]; gustLift[i] = gustLift[last]
            flutterPhase[i] = flutterPhase[last]; drawX[i] = drawX[last]; drawY[i] = drawY[last]
        }
        count = last
    }

    private fun pruneAbove(target: Int) {
        var i = 0
        while (i < count && count > target) {
            if (drawY[i] + radius[i] < 0f) swapRemove(i) else i++
        }
    }

    private fun ensureCapacityAndSpawn() {
        val target = targetCount()
        if (count >= target) return
        if (target > posX.size) {
            randLayer = randLayer.copyOf(target); randSize = randSize.copyOf(target)
            randVariant = randVariant.copyOf(target); randFlutterY = randFlutterY.copyOf(target)
            randSpeed = randSpeed.copyOf(target); randTurb = randTurb.copyOf(target)
            baseFall = baseFall.copyOf(target); baseWind = baseWind.copyOf(target)
            gustAmp = gustAmp.copyOf(target); turbAmp = turbAmp.copyOf(target)
            flutterAmp = flutterAmp.copyOf(target); dirSign = dirSign.copyOf(target)
            turbScale = turbScale.copyOf(target); flutterSpeed = flutterSpeed.copyOf(target)
            tau = tau.copyOf(target); zPhase = zPhase.copyOf(target)
            radius = radius.copyOf(target); alpha = alpha.copyOf(target)
            posX = posX.copyOf(target); posY = posY.copyOf(target)
            velX = velX.copyOf(target); targetVx = targetVx.copyOf(target)
            curlVy = curlVy.copyOf(target); gustLift = gustLift.copyOf(target)
            flutterPhase = flutterPhase.copyOf(target); drawX = drawX.copyOf(target); drawY = drawY.copyOf(target)
        }
        val span = height * (config.respawnSpread + 1.3f)
        for (i in count until target) {
            initParticle(i)
            posY[i] = -(radius[i] + flutterAmp[i] * 0.5f) - rng.nextFloat() * span
            updateFlutterDraw(i)
        }
        count = target
    }

    fun step(dtRaw: Float) {
        if (width <= 0f || height <= 0f) return
        val dt = dtRaw.coerceIn(0f, 0.1f)
        val smooth = 1f - exp((-dt / 0.6f).toDouble()).toFloat()
        curFallSpeed = lerp(curFallSpeed, config.fallSpeed, smooth)
        curWind = lerp(curWind, config.wind, smooth)
        curGusts = lerp(curGusts, config.gusts, smooth)
        curTurbulence = lerp(curTurbulence, config.turbulence, smooth)
        curFlutter = lerp(curFlutter, config.flutter, smooth)
        curMinRadius = lerp(curMinRadius, config.minRadius, smooth)
        curMaxRadius = lerp(curMaxRadius, config.maxRadius, smooth)
        curOpacity = lerp(curOpacity, config.opacity, smooth)

        timeP = (timeP + 0.07f * dt) % 256f
        timeQ = (timeQ + 0.20f * dt) % 256f
        timeR = (timeR + 0.02f * dt) % 256f
        if (gustWave(timeQ - (width / dpDensity) * 0.5f / 2500f) <= 0f) {
            windSign = if (PerlinNoise.perlin2(timeR, 57.3f) >= 0f) 1f else -1f
        }

        frameCount++
        noiseStride = if (dt > 0f) (0.05f / dt).toInt().coerceIn(1, 8) else 1
        ensureCapacityAndSpawn()
        val target = targetCount()
        if (count > target) pruneAbove(target)

        var i = 0
        while (i < count) {
            if ((frameCount + i) % noiseStride == 0) sampleCurl(i)
            val blend = 1f - exp((-dt / tau[i]).toDouble()).toFloat()
            velX[i] += (targetVx[i] - velX[i]) * blend
            posX[i] += velX[i] * dt

            val vy = max(baseFall[i] + curlVy[i], baseFall[i] * 0.25f) - gustLift[i]
            posY[i] += vy * dt
            flutterPhase[i] = (flutterPhase[i] + flutterSpeed[i] * dt) % 256f

            val margin = radius[i] + flutterAmp[i]
            if (posX[i] > width + margin) posX[i] -= width + margin * 2f
            else if (posX[i] < -margin) posX[i] += width + margin * 2f

            if (posY[i] - radius[i] > height) {
                if (count > target) { swapRemove(i); continue }
                initParticle(i)
                posY[i] = -(radius[i] + flutterAmp[i] * 0.5f) - rng.nextFloat() * height * (config.respawnSpread + 0.3f)
                updateFlutterDraw(i)
            }
            i++
        }
        for (idx in 0 until count) updateFlutterDraw(idx)
    }
}
```

---

### D. `SnowView.kt` — Custom View & Batch Renderer (tích hợp được cả vào Compose `AndroidView`)

```kotlin
package com.example.snow

import android.content.Context
import android.graphics.*
import android.os.Build
import android.view.Choreographer
import android.view.View
import kotlin.math.roundToInt

class SnowLayerRenderer(private val atlas: SnowAtlas) {
    private val shaderPaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
        shader = BitmapShader(atlas.bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    }
    private val fallbackPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val dstRect = RectF()
    private var verts = FloatArray(0)
    private var uvs = FloatArray(0)
    private var colors = IntArray(0)
    private var indices = ShortArray(0)
    private val quadOrder = intArrayOf(0, 1, 2, 0, 2, 3)

    fun draw(canvas: Canvas, engine: SnowEngine, viewHeight: Float) {
        val n = engine.count
        if (n == 0) return

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !canvas.isHardwareAccelerated) {
            for (i in 0 until n) {
                val r = engine.radius[i] * atlas.paddingScale
                val cy = engine.drawY[i]
                if (cy + r < 0f || cy - r > viewHeight) continue
                val cx = engine.drawX[i]
                dstRect.set(cx - r, cy - r, cx + r, cy + r)
                fallbackPaint.alpha = (engine.alpha[i] * 255f).roundToInt().coerceIn(0, 255)
                val src = atlas.rectFor(engine.randVariant[i], r * 2f)
                canvas.drawBitmap(atlas.bitmap, src, dstRect, fallbackPaint)
            }
            return
        }

        if (n * 4 > colors.size) {
            verts = FloatArray(n * 8)
            uvs = FloatArray(n * 8)
            colors = IntArray(n * 4)
            indices = ShortArray(n * 6) { k ->
                ((k / 6) * 4 + quadOrder[k % 6]).toShort()
            }
        }

        var vis = 0
        for (i in 0 until n) {
            val r = engine.radius[i] * atlas.paddingScale
            val cy = engine.drawY[i]
            if (cy + r < 0f || cy - r > viewHeight) continue
            val cx = engine.drawX[i]
            val src = atlas.rectFor(engine.randVariant[i], r * 2f)
            val base = vis * 8
            verts[base] = cx - r; verts[base + 1] = cy - r
            verts[base + 2] = cx + r; verts[base + 3] = cy - r
            verts[base + 4] = cx + r; verts[base + 5] = cy + r
            verts[base + 6] = cx - r; verts[base + 7] = cy + r

            uvs[base] = src.left.toFloat(); uvs[base + 1] = src.top.toFloat()
            uvs[base + 2] = src.right.toFloat(); uvs[base + 3] = src.top.toFloat()
            uvs[base + 4] = src.right.toFloat(); uvs[base + 5] = src.bottom.toFloat()
            uvs[base + 6] = src.left.toFloat(); uvs[base + 7] = src.bottom.toFloat()

            val c = ((engine.alpha[i] * 255f).roundToInt().coerceIn(0, 255) shl 24) or 0x00FFFFFF
            colors.fill(c, vis * 4, vis * 4 + 4)
            vis++
        }
        if (vis > 0) {
            canvas.drawVertices(
                Canvas.VertexMode.TRIANGLES,
                vis * 8, verts, 0, uvs, 0, colors, 0, indices, 0, vis * 6, shaderPaint
            )
        }
    }
}

class SnowView(context: Context, mainCfg: SnowConfig, fgCfg: SnowConfig) : View(context), Choreographer.FrameCallback {
    private val density = resources.displayMetrics.density
    val mainEngine = SnowEngine(mainCfg, density, seed = 1)
    val fgEngine = SnowEngine(fgCfg, density, seed = 2)
    private val mainRenderer = SnowLayerRenderer(SnowAtlas.createMain())
    private val fgRenderer = SnowLayerRenderer(SnowAtlas.createBokeh())
    private var lastNs = 0L
    private var running = false

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        running = true
        lastNs = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDetachedFromWindow() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        mainEngine.resize(w, h)
        fgEngine.resize(w, h)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        Choreographer.getInstance().postFrameCallback(this)
        if (lastNs != 0L) {
            val dt = (frameTimeNanos - lastNs) / 1_000_000_000f
            mainEngine.step(dt)
            fgEngine.step(dt)
        }
        lastNs = frameTimeNanos
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val h = height.toFloat()
        mainRenderer.draw(canvas, mainEngine, h)
        fgRenderer.draw(canvas, fgEngine, h)
    }
}
```

---

## 4. Cách nhúng vào App Kotlin của bạn

### Cách 1: Nhúng làm nền trong Jetpack Compose (`AndroidView`)
```kotlin
@Composable
fun SnowOverlayBox(modifier: Modifier = Modifier) {
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            val mainCfg = SnowConfig(
                density = 4.0f, fallSpeed = 65f, minRadius = 1.2f, maxRadius = 4.2f,
                layers = 4, wind = -30f, opacity = 0.95f, gusts = 18f,
                turbulence = 20f, flutter = 2.5f
            )
            val fgCfg = mainCfg.copy(
                density = 0.15f, fallSpeed = 143f, minRadius = 4f, maxRadius = 8f,
                layers = 2, opacity = 0.4f, respawnSpread = 1.5f
            )
            SnowView(context, mainCfg, fgCfg)
        }
    )
}
```

### Cách 2: Hiển thị đè lên toàn màn hình hệ thống (`WindowManager`)
Cần quyền `<uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />` và mở cài đặt cấp quyền qua `Settings.ACTION_MANAGE_OVERLAY_PERMISSION`, sau đó gắn `SnowView` với `LayoutParams`:
- `type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY`
- `flags = FLAG_NOT_FOCUSABLE or FLAG_NOT_TOUCHABLE or FLAG_LAYOUT_IN_SCREEN or FLAG_LAYOUT_NO_LIMITS or FLAG_HARDWARE_ACCELERATED`
- `format = PixelFormat.TRANSLUCENT`
- `alpha = 0.8f` (trên Android 12+ giới hạn thêm bằng `InputManager.maximumObscuringOpacityForTouch`).
