# Data Model: Tùy chỉnh màu sắc cho từng Snowflake Shape

**Feature**: `004-custom-shape-colors` | **Date**: 2026-12-11

## 1. Entities & Models

### 1.1 `SnowShape` (Enum / Định danh 9 hình dáng bông tuyết)

Chuẩn hóa ánh xạ giữa `flakeType` (`0..8`), khóa lưu trữ trong `SharedPreferences`, khóa `Intent` extra và tài nguyên tiêu đề.

| `flakeType` | Enum Name | `SnowSettings` Color Field | `SnowPreferences` Key | `SnowService` Intent Extra |
|-------------|-----------|----------------------------|-----------------------|----------------------------|
| `0` | `DENDRITE` | `colorDendrite` | `color_dendrite` | `EXTRA_COLOR_DENDRITE` |
| `1` | `HEXAGON` | `colorHexagon` | `color_hexagon` | `EXTRA_COLOR_HEXAGON` |
| `2` | `STAR` | `colorStar` | `color_star` | `EXTRA_COLOR_STAR` |
| `3` | `CLUSTER` | `colorCluster` | `color_cluster` | `EXTRA_COLOR_CLUSTER` |
| `4` | `DIAMOND` | `colorDiamond` | `color_diamond` | `EXTRA_COLOR_DIAMOND` |
| `5` | `STAR12` | `colorStar12` | `color_star12` | `EXTRA_COLOR_STAR12` |
| `6` | `CROSS` | `colorCross` | `color_cross` | `EXTRA_COLOR_CROSS` |
| `7` | `DUST` | `colorDust` | `color_dust` | `EXTRA_COLOR_DUST` |
| `8` | `NATURAL_SNOW` | `colorNaturalSnow` | `color_natural_snow` | `EXTRA_COLOR_NATURAL_SNOW` |

### 1.2 `SnowSettings` (Mở rộng `app/src/main/java/com/example/snowscreen/model/SnowSettings.kt`)

Bổ sung 9 trường màu `Int` (chuẩn ARGB không trong suốt `0xFFRRGGBB`, mặc định `DEFAULT_SHAPE_COLOR = 0xFFFFFFFF.toInt()`):

- `val colorDendrite: Int = DEFAULT_SHAPE_COLOR`
- `val colorHexagon: Int = DEFAULT_SHAPE_COLOR`
- `val colorStar: Int = DEFAULT_SHAPE_COLOR`
- `val colorCluster: Int = DEFAULT_SHAPE_COLOR`
- `val colorDiamond: Int = DEFAULT_SHAPE_COLOR`
- `val colorStar12: Int = DEFAULT_SHAPE_COLOR`
- `val colorCross: Int = DEFAULT_SHAPE_COLOR`
- `val colorDust: Int = DEFAULT_SHAPE_COLOR`
- `val colorNaturalSnow: Int = DEFAULT_SHAPE_COLOR`

**Helper methods trên `SnowSettings`**:
- `colorForType(flakeType: Int): Int`: Trả về màu chuẩn hóa opaque (`color or 0xFF000000.toInt()`) tương ứng `0..8`, fallback `DEFAULT_SHAPE_COLOR` nếu ngoài phạm vi.
- `withShapeColor(flakeType: Int, argb: Int): SnowSettings`: Trả về bản sao với đúng 1 hình dáng được cập nhật màu (chuẩn hóa opaque `argb or 0xFF000000.toInt()`).
- `withAllShapeColors(argb: Int): SnowSettings`: Áp dụng cùng một màu opaque cho toàn bộ 9 hình dáng (`FR-008`, `FR-007` khi truyền `DEFAULT_SHAPE_COLOR`).
- `hasCustomShapeColors(): Boolean`: Kiểm tra có ít nhất 1 trong 9 hình dáng khác `DEFAULT_SHAPE_COLOR` (dùng để hiển thị/ẩn nút khôi phục nhanh trên thẻ Snowflake Shapes).

### 1.3 `ShapeColorCodec` (Logic thuần Kotlin trong `model/ShapeColorCodec.kt`)

Xử lý chuẩn hóa màu, chuyển đổi HEX và HSV không phụ thuộc Android framework để kiểm thử đơn vị trên JVM:

- **Validation & Parsing (`parseHex(input: String): Int?`)**:
  - Cắt khoảng trắng đầu/cuối; chấp nhận có hoặc không có ký tự `#` ở đầu.
  - Chỉ chấp nhận đúng 6 ký tự hệ thập lục phân (`[0-9a-fA-F]{6}`).
  - Trả về `Int` dạng `0xFFRRGGBB` nếu hợp lệ, hoặc `null` nếu không hợp lệ.
- **Formatting (`formatHex(argb: Int): String`)**:
  - Định dạng thành chuỗi `#RRGGBB` chữ hoa (ví dụ `#FFFFFF`, `#00E5FF`).
- **HSV Conversion (`rgbToHsv(argb: Int): HsvColor` và `hsvToRgb(h: Float, s: Float, v: Float): Int`)**:
  - `h` trong `[0f, 360f)`, `s` trong `[0f, 1f]`, `v` trong `[0f, 1f]`.
  - Kết quả `hsvToRgb` luôn là ARGB opaque `0xFFRRGGBB`.
- **Curated Palette (`PRESET_COLORS: List<Int>`)**:
  - Danh sách 12–16 màu gợi ý hài hòa cho tuyết, mùa đông và lễ hội (đứng đầu là Snow White `#FFFFFF`, tiếp theo Ice Cyan `#80D8FF`, Electric Cyan `#00E5FF`, Frost Blue `#60A5FA`, Royal Blue `#3B82F6`, Mint `#34D399`, Festive Gold `#FBBF24`, Warm Amber `#FB923C`, Coral Rose `#FB7185`, Crimson `#EF4444`, Soft Pink `#F472B6`, Lavender `#C084FC`).

## 2. State & Persistence Transitions

1. **Khởi tạo / Nâng cấp từ bản cũ**:
   - Chưa có khóa `color_*` trong `SharedPreferences("snow_settings")` -> `SnowPreferences.load()` trả về `DEFAULT_SHAPE_COLOR` (`0xFFFFFFFF`) cho cả 9 hình dáng.
2. **Đổi màu ở trạng thái Pro**:
   - Đổi 1 hình dáng -> `SnowSettings.withShapeColor(type, color)` -> lưu `SnowPreferences.save(settings)` -> gửi `ACTION_UPDATE` (nếu `SnowService.isRunning`).
   - Áp dụng cho tất cả -> `SnowSettings.withAllShapeColors(color)` -> lưu & gửi `ACTION_UPDATE`.
   - Khôi phục mặc định -> `withShapeColor(type, DEFAULT_SHAPE_COLOR)` hoặc `withAllShapeColors(DEFAULT_SHAPE_COLOR)` -> lưu & gửi `ACTION_UPDATE`.
3. **Đổi Weather Preset (`GENTLE` / `BLIZZARD` / `MAGICAL`)**:
   - Chỉ cập nhật `flakeCount`, `speedMultiplier`, `sizeMultiplier`, `wind`, `weatherMode`; giữ nguyên 9 trường `color*`.
4. **Trạng thái chưa mua Pro (`!isPro`)**:
   - `SnowService.withProGates()` ép toàn bộ 9 màu về `DEFAULT_SHAPE_COLOR` khi `ACTION_START` hoặc `ACTION_UPDATE` chạy.
   - `MainActivity` hiển thị màu trắng mặc định trên `SnowflakePreviewIcon` & swatch, và mở `ProUnlockDialog(onWatchAdClick = null)` khi chạm vào tùy chọn màu.
