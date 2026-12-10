# Internal Interface Contracts: UI ↔ Preferences ↔ SnowService

**Feature**: `002-natural-snow-shape`  
**Date**: 2026-12-10

## 1. UI Contract — "Snowflake Shapes" Card (`MainActivity`)

Thẻ **"Snowflake Shapes"** hiển thị tổng cộng **9 `ShapeToggleRow`** (tất cả đều khả dụng miễn phí, không khóa Pro), với tùy chọn mới **Natural Snowfall** (gộp cả tuyết hữu cơ đa tầng + xoáy/gió giật + lớp bokeh tiền cảnh thưa dịu) đặt ở đầu danh sách kèm nhãn **`NEW`**:

| Thứ tự | `flakeType` | Title | Badge | Subtitle | Backing Field |
|---|---|---|---|---|---|
| 1 | `8` | `Natural Snowfall` | `NEW` | `Organic flakes, swirl & subtle bokeh` | `enableNaturalSnow` |
| 2–9 | `0..7` | (8 hình dáng pha lê hiện có) | — | (giữ nguyên) | `enableDendrite .. enableDust` |

### Preview Icon Contract (`SnowflakePreviewIcon`)
- `flakeType = 8`: Vẽ minh họa cụm hạt tuyết hữu cơ viền mềm/phân tầng kích thước kèm quầng bokeh mờ nhẹ trên nền xanh băng.

### Guard Rules
- **Start button**: Kiểm tra `allDisabled = !(enableDendrite || ... || enableDust || enableNaturalSnow)`. Nếu `true`, hiện toast `"Turn on at least one snowflake shape"` và không khởi động dịch vụ.
- **Live toggle (`sendUpdate`)**:
  1. Lưu toàn bộ `SnowSettings` (bao gồm `enableNaturalSnow`, `weatherMode`) vào `SnowPreferences`.
  2. Nếu `allDisabled == true` và `SnowService.isRunning == true` → gửi `ACTION_STOP`.
  3. Nếu `SnowService.isRunning == true` → gửi `ACTION_UPDATE` với đầy đủ extras.
- **Start action**: Gọi `snowPreferences.save(...)` trước khi gửi `ACTION_START` kèm đầy đủ extras để đảm bảo trạng thái khớp ngay cả khi dịch vụ khởi tạo từ `onCreate()`.

---

## 2. Service Intent Contract (`SnowService`)

### New Intent Extras
| Constant | Key String | Type | Default |
|---|---|---|---|
| `EXTRA_NATURAL_SNOW` | `"EXTRA_NATURAL_SNOW"` | `Boolean` | `currentSettings.enableNaturalSnow` |
| `EXTRA_WEATHER_MODE` | `"EXTRA_WEATHER_MODE"` | `String` (`WeatherMode.name`) | `currentSettings.weatherMode.name` |

### Actions Behavior
- **`ACTION_START`**: Đọc extras (fallback về `SnowPreferences.load()`) để khởi tạo `currentSettings` chính xác trước khi tạo `SnowView`, đảm bảo các thay đổi mới nhất trước khi bấm Start có hiệu lực ngay.
- **`ACTION_UPDATE`**: Cập nhật toàn bộ các trường của `currentSettings` (giữ nguyên `weatherMode` nếu extra không truyền, hoặc nhận `EXTRA_WEATHER_MODE` mới) rồi gọi `snowView?.updateSettings(currentSettings)`.
- **`overlayParams()`**: Giữ nguyên `FLAG_NOT_TOUCHABLE or FLAG_NOT_FOCUSABLE or FLAG_LAYOUT_IN_SCREEN or FLAG_LAYOUT_NO_LIMITS or FLAG_SHOW_WHEN_LOCKED` và bổ sung `FLAG_HARDWARE_ACCELERATED` để kích hoạt batch rendering `Canvas.drawVertices` trên API 29+.

---

## 3. `SnowConfigMapper` Contract (Pure Function)

Chuyển đổi từ `(settings: SnowSettings, tiltWind: Float)` → `MappedSnowConfigs(classicCount: Int, mainConfig: SnowConfig?, bokehConfig: SnowConfig?)`:
- `classicCount`:
  - `0` nếu cả 8 hình dáng cũ đều tắt.
  - `(settings.flakeCount * 0.5f).roundToInt()` nếu vừa bật ít nhất 1 hình dáng cũ vừa bật `enableNaturalSnow`.
  - `settings.flakeCount` nếu bật hình dáng cũ và tắt `enableNaturalSnow`.
- `mainConfig`: `null` khi `!settings.enableNaturalSnow`; ngược lại trả về `SnowConfig` ánh xạ từ `flakeCount`, `speedMultiplier`, `sizeMultiplier`, `wind + tiltWind`, `randomWindGusts`, `weatherMode` (nhân hệ số mật độ `0.55f` khi đang kết hợp với hình dáng cũ).
- `bokehConfig`: `null` khi `!settings.enableNaturalSnow`; ngược lại trả về `SnowConfig` bokeh tiền cảnh mật độ thưa (`lerp(0.03f, 0.08f, intensityNorm)`, `respawnSpread = 2.8f`, tốc độ/gió/nhiễu loạn `2.2x`, `layers = 2`, `opacity = 0.4f`).
