# Data Model: Thêm hiệu ứng tuyết tự nhiên vào Snowflake Shapes

**Feature**: `002-natural-snow-shape`  
**Date**: 2026-12-10

## 1. Entities & Data Structures

### 1.1 `SnowSettings` (Model cấu hình ứng dụng)
Mở rộng `com.hoangbinhan.snowscreen.model.SnowSettings`:

| Field | Type | Default | Description |
|---|---|---|---|
| `flakeCount` | `Int` | `70` | Mật độ hạt tổng thể (`50..300`) |
| `speedMultiplier` | `Float` | `0.7f` | Hệ số tốc độ rơi (`0.5f..3.0f`) |
| `sizeMultiplier` | `Float` | `0.7f` | Hệ số kích thước hạt (`0.5f..2.0f`) |
| `wind` | `Float` | `-1.0f` | Gió nền ngang (`-3.0f..3.0f`) |
| `sensorTiltEnabled` | `Boolean` | `true` | Bật/tắt gió theo nghiêng máy |
| `randomWindGusts` | `Boolean` | `true` | Bật/tắt gió giật |
| `enableDendrite` .. `enableDust` | `Boolean` | `true` | 8 hình dáng bông tuyết pha lê cũ (`0..7`) |
| `enableNaturalSnow` | `Boolean` | `false` | **(Mới)** Bật/tắt "Natural Snowfall" (hạt hữu cơ + xoáy curl + đa tầng + bokeh tiền cảnh) |
| `weatherMode` | `WeatherMode` | `WeatherMode.GENTLE` | Preset thời tiết hiện tại (`GENTLE`, `BLIZZARD`, `MAGICAL`, `CUSTOM`) |

**Validation Rules**:
- Ít nhất 1 trong 9 tùy chọn hình dáng (`enableDendrite..enableDust`, `enableNaturalSnow`) phải là `true` để khởi động hoặc duy trì lớp phủ đang chạy.
- Nếu cả 9 tùy chọn đều `false`, giao diện ngăn bật mới (hiển thị thông báo) hoặc tự dừng lớp phủ đang chạy.

---

### 1.2 `SnowPreferences` (Lưu trữ bền vững)
Bổ sung khóa mới trong `SharedPreferences` (`"snow_settings"`):

| Key | Type | Default | Maps To |
|---|---|---|---|
| `shape_natural_snow` | `Boolean` | `false` | `SnowSettings.enableNaturalSnow` |

---

### 1.3 `SnowConfig` (Tham số mô phỏng động cơ tuyết tự nhiên)
Cấu hình đầu vào cho một phiên bản `SnowEngine` (dùng riêng cho lớp Natural Snowfall và lớp Foreground Bokeh):

| Field | Type | Unit | Description |
|---|---|---|---|
| `density` | `Float` | particles / 10,000 dp² | Mật độ hạt mục tiêu (`0f` khi tắt) |
| `fallSpeed` | `Float` | `dp/s` | Tốc độ rơi cơ sở |
| `minRadius` | `Float` | `dp` | Bán kính tối thiểu (tầng xa nhất) |
| `maxRadius` | `Float` | `dp` | Bán kính tối đa (tầng gần nhất) |
| `layers` | `Int` | count | Số tầng chiều sâu (`>= 1`, thường `2..5`) |
| `wind` | `Float` | `dp/s` | Vận tốc gió ngang nền (gồm gió cài đặt + nghiêng máy) |
| `opacity` | `Float` | `0f..1f` | Độ mờ tối đa ở tầng gần nhất |
| `gusts` | `Float` | `dp/s` | Biên độ sóng gió giật ngang + lực nâng nhẹ |
| `turbulence` | `Float` | `dp/s` | Cường độ trường xoáy 2D Curl từ Perlin 3D |
| `flutter` | `Float` | `dp` | Biên độ rung lắc vi mô theo thời gian |
| `respawnSpread` | `Float` | screen heights | Độ trải dọc khi sinh lại hạt phía trên mép màn hình |

---

### 1.4 `SnowEngine` Particle State (Structure-of-Arrays)
Trạng thái lưu trong các mảng song song (`FloatArray`) kích thước `count <= 1500` để tránh cấp phát bộ nhớ mỗi khung hình:
- **Thuộc tính ngẫu nhiên cố định theo hạt**: `randLayer`, `randSize`, `randVariant`, `randFlutterY`, `randSpeed`, `randTurb`.
- **Thuộc tính dẫn xuất theo tầng chiều sâu**: `baseFall`, `baseWind`, `gustAmp`, `turbAmp`, `flutterAmp`, `dirSign`, `turbScale`, `flutterSpeed`, `tau`, `zPhase`, `radius`, `alpha`.
- **Trạng thái động học tức thời**: `posX`, `posY`, `velX`, `targetVx`, `curlVy`, `gustLift`, `flutterPhase`, `drawX`, `drawY`.

---

### 1.5 `SnowAtlas` (Bảng sprite tạo sẵn bằng thuật toán kèm Mipmap)
- **Main Atlas (`createMain`)**: 8 biến thể hạt `64×64` tạo từ sóng sin hài (`harmonics`) + `smoothstep` falloff, mipmap `64 → 32 → 16 → 8`, `paddingScale = 1.6f`.
- **Bokeh Atlas (`createBokeh`)**: 1 biến thể `128×128` hình tròn mờ Gaussian (`exp(-4.5 * r²)`), mipmap `128 → 64 → 32 → 16 → 8`, `paddingScale = 2.8f`.
- Chọn mức mipmap phù hợp dựa trên đường kính hiển thị thực tế (`diameterPx`) của từng hạt để khử răng cưa và tối ưu băng thông GPU.

---

## 2. State Transitions

### 2.1 Chuyển đổi bật/tắt hình dáng khi lớp phủ đang chạy
1. **Classic only → Classic + Natural/Bokeh**: Khởi tạo lười `Natural` / `Bokeh` engine (nếu chưa có), giảm tỷ lệ hạt classic xuống `50%` khi kết hợp với Natural để giữ cân bằng mật độ, giữ nguyên `SnowView` đang gắn trên `WindowManager`.
2. **Natural/Bokeh only (8 classic = false)**: Dọn danh sách `snowflakes` cũ (`count = 0`), chỉ cập nhật và vẽ `mainEngine` và/hoặc `fgEngine`.
3. **All 10 shapes = false**: `MainActivity` dừng `SnowService` (`ACTION_STOP`), `SnowView` ngừng `Choreographer` và giải phóng tài nguyên khi detach.

### 2.2 Chuyển đổi thông số cấu hình
- Khi người dùng đổi `WeatherMode`, kéo thanh trượt hoặc nghiêng máy: `SnowConfigMapper` tính `SnowConfig` mới và gọi `engine.setConfig(newCfg, instant = false)`.
- Trong mỗi khung hình (`step(dt)`), `SnowEngine` nội suy mượt các thông số hiện tại về `config` mới theo hàm mũ (`1 - exp(-dt / 0.6f)`) và tự điều chỉnh số lượng hạt (`ensureCapacityAndSpawn` / `pruneAbove` / `swapRemove` khi hạt rơi quá đáy).
