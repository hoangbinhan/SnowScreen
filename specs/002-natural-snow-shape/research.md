# Research: Thêm hiệu ứng tuyết tự nhiên vào Snowflake Shapes

**Feature**: `002-natural-snow-shape`  
**Date**: 2026-12-10  
**Source Guide**: [SNOW_EFFECT_KOTLIN_GUIDE.md](file:///E:/personal/PROJECTS/SnowScreen/neweffect/SNOW_EFFECT_KOTLIN_GUIDE.md)

## Research Tasks & Decisions

### 1. Tích hợp vào kiến trúc `SnowView` hiện tại (Classic + Natural + Bokeh)

- **Decision**: Giữ `SnowView` làm view lớp phủ duy nhất cho `SnowService`, bên trong điều phối song song:
  1. Hệ hạt pha lê cũ (8 kiểu `0..7` vẽ qua `Canvas` path/circle khi ít nhất 1 trong 8 cờ cũ bật),
  2. `SnowEngine` + `SnowLayerRenderer(SnowAtlas.createMain())` cho **Natural Snowfall**,
  3. `SnowEngine` + `SnowLayerRenderer(SnowAtlas.createBokeh())` cho **Foreground Bokeh**.
- **Rationale**:
  - Cho phép kết hợp đồng thời bất kỳ tổ hợp nào giữa 8 hình dáng cũ, Natural Snowfall và Foreground Bokeh trong cùng một cửa sổ `WindowManager` và một vòng lặp `Choreographer.FrameCallback` duy nhất.
  - Tự động thừa hưởng toàn bộ cơ chế sửa lỗi đã có ở `001-fix-overlay-bugs`: dừng vòng lặp khi tắt màn hình (`setScreenOn`), tạm dừng không nhảy thời gian (`setPaused`), gắn lại overlay sau mở khóa (`reattachOverlay`), và không cản chạm (`FLAG_NOT_TOUCHABLE`).
- **Alternatives Considered**:
  - Tạo một `View` thứ hai (`NaturalSnowView`) gắn chồng lên `WindowManager`: Tốn thêm một `Surface`/window layer trên hệ thống, dễ lệch đồng bộ `setPaused`/`reattachOverlay` và tăng nguy cơ chạm giới hạn opacity trên Android 12+.

### 2. Ánh xạ thông số từ `SnowSettings` sang `SnowConfig`

- **Decision**: Tạo bộ chuyển đổi thuần túy (`SnowConfigMapper`) ánh xạ các trường hiện có của `SnowSettings` (cộng thêm `tiltWind` từ cảm biến gia tốc) sang hai `SnowConfig` (cho Natural Snowfall và Foreground Bokeh), kết hợp cơ chế nội suy mượt (`smooth = 1 - exp(-dt / 0.6)`) có sẵn trong `SnowEngine`.
- **Rationale**:
  - Đáp ứng yêu cầu người dùng chỉ dùng một bộ điều khiển thống nhất (`Weather Presets`, `Physics & Smart Toggles`, `Configuration` sliders) mà mọi thay đổi đều tác động trực tiếp và êm dịu lên hiệu ứng mới.
  - Không làm giao diện bị trùng lặp hay phình to.
- **Mapping Formulas**:
  - `intensityNorm = ((flakeCount - 50f) / 250f).coerceIn(0f, 1f)`
  - `speedNorm = ((speedMultiplier - 0.5f) / 2.5f).coerceIn(0f, 1f)`
  - `sizeNorm = ((sizeMultiplier - 0.5f) / 1.5f).coerceIn(0f, 1f)`
  - **Main Natural Snow**:
    - `density`: nếu chỉ bật Natural (không bật hình dáng cũ) → `lerp(1.0f, 7.0f, intensityNorm)`; nếu bật cả hình dáng cũ lẫn Natural → nhân thêm hệ số chia sẻ `0.55f` (và số lượng hạt cũ lấy `50%` `flakeCount`) để tổng mật độ trên màn hình không bị gấp đôi.
    - `fallSpeed = lerp(28f, 115f, speedNorm)` (`dp/s`, tương ứng `Gentle ≈ 35`, `Magical ≈ 52`, `Blizzard ≈ 87`).
    - `sizeScale = lerp(0.65f, 1.5f, sizeNorm)` → `minRadius = 1.2f * sizeScale`, `maxRadius = 4.2f * sizeScale` (`dp`).
    - `wind = (settings.wind + tiltWind) * 28f` (`dp/s`, giữ nguyên sự cân bằng theo hướng và cảm biến nghiêng).
    - `layers`: `3` (`GENTLE`), `5` (`BLIZZARD`), `4` (`MAGICAL`/`CUSTOM`).
    - `turbParam`: `0.45f` (`GENTLE`), `0.70f` (`MAGICAL`), `0.75f` (`BLIZZARD`), `0.55f` (`CUSTOM`) → `turbulence = turbParam * 40f`, `flutter = turbParam * 5f`.
    - `gustParam`: nếu `randomWindGusts == false` → `0f`; nếu `true` → `0.30f` (`GENTLE`), `0.45f` (`MAGICAL`), `0.80f` (`BLIZZARD`), `0.50f` (`CUSTOM`) → `gusts = gustParam * 45f`.
    - `opacity = 0.95f`.
  - **Foreground Bokeh**:
    - `density = lerp(0.03f, 0.08f, intensityNorm)` (giảm mật độ để bokeh cỡ lớn xuất hiện thưa và tinh tế, không gây rối mắt).
    - `fallSpeed = main.fallSpeed * 2.2f`
    - `minRadius = 4f * sizeScale`, `maxRadius = 8f * sizeScale`
    - `layers = 2`, `opacity = 0.4f`, `wind = main.wind * 2.2f`, `gusts = main.gusts * 2.2f`, `turbulence = main.turbulence * 2.2f`, `flutter = main.flutter * 2f`, `respawnSpread = 2.8f`.
- **Alternatives Considered**:
  - Thêm bộ 4 preset riêng (`FIRST_SNOW`, `FLUFF`, `HEAVY`, `BLIZZARD`) và thanh Turbulence/Gusts riêng vào `MainActivity`: Bị trùng tên `Blizzard` với `WeatherMode.BLIZZARD` hiện có, làm rối người dùng.

### 3. Sửa lỗi tiềm ẩn khi tắt toàn bộ 8 hình dáng cũ và chỉ bật Natural / Bokeh

- **Decision**:
  1. Trong `SnowView.adjustFlakeCount()` và `onSizeChanged()` / `createFlake()`, chỉ tạo và cập nhật danh sách `snowflakes` cũ nếu `hasAnyClassicShapeEnabled()` là `true`; khi tất cả 8 hình dáng cũ tắt thì `snowflakes.clear()`.
  2. Cập nhật điều kiện `allDisabled` trong `MainActivity` (ở cả `sendUpdate()` và nút Start) để bao gồm `!enableNaturalSnow && !enableBokeh`.
- **Rationale**: Code hiện tại ở `SnowView.getEnabledFlakeType()` mặc định trả về `0` (Stellar Dendrite) khi 8 cờ cũ đều `false`. Nếu không sửa, khi người dùng tắt hết 8 hình dáng cũ để chỉ bật `Natural Snowfall`, màn hình sẽ vẫn hiện thêm cả Stellar Dendrite.
- **Alternatives Considered**: Không có; đây là hành vi bắt buộc để User Story 2 Scenario 3 hoạt động đúng.

### 4. Tăng tốc phần cứng GPU (`Canvas.drawVertices`) trong System Overlay & Quản lý Bitmap Atlas

- **Decision**:
  1. Bổ sung `WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED` vào `SnowService.overlayParams()`.
  2. Khởi tạo lười (lazy init) `SnowAtlas` / `SnowLayerRenderer` cho Natural và Bokeh chỉ khi tính năng tương ứng được bật lần đầu, và giải phóng bitmap (`bitmap.recycle()`) khi `SnowView` bị hủy hoặc khi `SnowService.onDestroy()` dọn tài nguyên (nếu không chia sẻ static).
- **Rationale**:
  - Trong `SNOW_EFFECT_KOTLIN_GUIDE.md`, đường vẽ tối ưu `Canvas.drawVertices(TRIANGLES, ...)` chỉ chạy khi `Build.VERSION.SDK_INT >= Q && canvas.isHardwareAccelerated`. Nếu thiếu `FLAG_HARDWARE_ACCELERATED` trên `WindowManager.LayoutParams`, `WindowManager` overlay có thể fallback sang software rendering (`drawBitmap` từng hạt).
  - Lazy init giúp người dùng chưa bật Natural/Bokeh không tốn RAM cho bitmap atlas; đồng thời khi bật, bitmap `512×120` (main) và `128×248` (bokeh) chỉ chiếm dưới ~400 KB RAM và không cấp phát rác mỗi khung hình.
- **Alternatives Considered**: Cấp phát tĩnh singleton suốt vòng đời app — giữ RAM ngay cả khi dịch vụ đã dừng. Lazy per-`SnowView` (hoặc tái sử dụng trong service lifecycle và recycle khi detach vĩnh viễn) cân bằng tốt nhất.

### 5. Đồng bộ cài đặt khi `ACTION_START` và bảo toàn `weatherMode` trong `SnowService`

- **Decision**:
  - Đồng bộ đầy đủ `EXTRA_NATURAL_SNOW`, `EXTRA_BOKEH`, `EXTRA_WEATHER_MODE` trong cả `ACTION_START` và `ACTION_UPDATE` của `SnowService`, đồng thời `MainActivity` gọi `snowPreferences.save(...)` trước khi gửi `ACTION_START`.
- **Rationale**: Hiện tại `SnowService.ACTION_UPDATE` khởi tạo lại `SnowSettings(...)` mà bỏ quên `weatherMode`, còn `ACTION_START` chỉ đọc từ `SnowPreferences` trong `onCreate()`. Nếu người dùng vừa chỉnh preset/shape xong nhấn Start, hoặc Service đang chạy mà update, trạng thái cần khớp 100%.

### 6. Thuật toán Perlin Curl Noise & Sprite Atlas trên `minSdk = 24`

- **Decision**: Tích hợp `PerlinNoise`, `SnowAtlas`, `SnowEngine`, `SnowLayerRenderer` hoàn toàn bằng thư viện chuẩn Kotlin + Android SDK (`android.graphics.Bitmap`, `Canvas`, `BitmapShader`, `Choreographer`), tương thích 100% từ `minSdk = 24` đến `targetSdk = 37`.
- **Rationale**:
  - Không cần thêm thư viện ngoài.
  - `drawVertices` dùng trên API 29+, fallback `drawBitmap` mượt mà trên API 24–28.
  - Cấu trúc Structure-of-Arrays (`FloatArray`) không tạo object trong vòng lặp frame, đảm bảo hiệu năng ổn định trên mọi máy Android.
