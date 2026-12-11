# Contract: UI, Service & Analytics for Custom Shape Colors

**Feature**: `004-custom-shape-colors` | **Date**: 2026-12-11

## 1. UI Contract — Snowflake Shapes Card & Color Picker (`MainActivity` + `ShapeColorPickerDialog`)

### 1.1 `ShapeToggleRow` Interaction
- Mỗi trong 9 dòng của thẻ **Snowflake Shapes** (`Natural Snowfall`, `Stellar Dendrite`, `Hexagonal Plate`, `8-Point Crystal Star`, `Fluffy Cluster`, `Diamond Tip Crystal`, `12-Point Radiant Star`, `Cross Ice Crystal`, `Soft Snow Dust`) hiển thị:
  1. `SnowflakePreviewIcon(flakeType, color = displayedColor, enabled = checked)`: icon xem trước vẽ bằng màu hiển thị hiện hành (nếu `!checked`, giảm độ nổi bật thị giác nhưng vẫn giữ sắc màu đã gán để người dùng nhận biết; nếu `!isPro`, `displayedColor` là trắng mặc định).
  2. **Color Swatch Trigger**: nút tròn/viên màu hiển thị `displayedColor` với viền tương phản (để ngay cả màu `#000000` hoặc `#FFFFFF` đều thấy rõ ranh giới trên nền tối `#1E293B`).
  3. **Switch**: công tắc bật/tắt hình dáng (hoạt động độc lập, không tự đổi khi chỉ chỉnh màu).
- **Hành vi khi chạm vào Color Swatch Trigger (hoặc `SnowflakePreviewIcon`)**:
  - Nếu `isPro == true`: mở `ShapeColorPickerDialog` cho đúng `flakeType` đó với màu khởi tạo là màu hiện đang lưu của hình dáng.
  - Nếu `isPro == false`: không mở bộ chọn màu; đặt `showShapeColorProDialog = true` để mở `ProUnlockDialog` ở chế độ **chỉ mua Pro** (`onWatchAdClick = null`).
- **Thao tác khôi phục trên thẻ Snowflake Shapes**:
  - Khi `isPro == true` và `hasCustomShapeColors() == true`, phần tiêu đề thẻ **Snowflake Shapes** hiển thị nút phụ gọn nhẹ ("Đặt lại màu" / "Reset colors") để đưa cả 9 hình dáng về trắng mặc định trong 1 chạm, đồng thời lưu và phát `ACTION_UPDATE` nếu dịch vụ đang chạy.

### 1.2 `ShapeColorPickerDialog` Contract
- **Inputs**:
  - `flakeType: Int` (`0..8`)
  - `shapeTitle: String`
  - `initialColor: Int` (ARGB `0xFFRRGGBB`)
- **Callbacks**:
  - `onDismiss: () -> Unit` — đóng hộp thoại, không lưu và không thay đổi màu hiện tại.
  - `onApplySingle: (Int) -> Unit` — áp dụng màu hợp lệ cho `flakeType`, lưu vào `SnowPreferences` và gửi `ACTION_UPDATE` nếu dịch vụ đang chạy.
  - `onApplyAll: (Int) -> Unit` — áp dụng màu hợp lệ cho toàn bộ 9 hình dáng, lưu và gửi `ACTION_UPDATE` nếu dịch vụ đang chạy.
- **Validation & Controls**:
  - Bảng màu gợi ý (`ShapeColorCodec.PRESET_COLORS`): chạm 1 ô swatch cập nhật ngay `stagedColor`, đồng bộ lại thanh Hue, bảng SV và chuỗi `#RRGGBB` trong ô HEX (xóa trạng thái lỗi HEX nếu đang có).
  - Bộ chọn HSV (SV panel + Hue bar): kéo hoặc chạm cập nhật `stagedColor` theo thời gian thực và đồng bộ chuỗi `#RRGGBB` (xóa trạng thái lỗi HEX).
  - Ô nhập mã HEX (`OutlinedTextField`): người dùng gõ mã màu; nếu `ShapeColorCodec.parseHex(text)` trả về màu hợp lệ thì cập nhật `stagedColor`, thanh Hue/SV và tắt cờ lỗi; nếu không hợp lệ thì bật `isHexError = true`, giữ nguyên `stagedColor` hợp lệ gần nhất cho khung xem trước, hiển thị thông báo lỗi bản địa hóa và vô hiệu hóa nút **Apply** / **Apply to all**.
  - Nút **Reset to White**: đặt nhanh `stagedColor = 0xFFFFFFFF`, đồng bộ HSV & `#FFFFFF` (hoặc áp dụng ngay tùy thiết kế thống nhất; đặt `stagedColor = 0xFFFFFFFF` ngay trong picker giúp người dùng thấy rõ kết quả trước khi nhấn Apply hoặc Apply to all).

## 2. Service & Intent Contract (`SnowIntents` & `SnowService`)

### 2.1 Intent Extras (`SnowService` companion constants)
`putSnowSettings(settings)` ghi và `SnowService.applyIntentExtras(intent, base)` đọc đủ 9 extra kiểu `Int` (mặc định fallback về `base.color*`):
- `EXTRA_COLOR_DENDRITE = "extra_color_dendrite"`
- `EXTRA_COLOR_HEXAGON = "extra_color_hexagon"`
- `EXTRA_COLOR_STAR = "extra_color_star"`
- `EXTRA_COLOR_CLUSTER = "extra_color_cluster"`
- `EXTRA_COLOR_DIAMOND = "extra_color_diamond"`
- `EXTRA_COLOR_STAR12 = "extra_color_star12"`
- `EXTRA_COLOR_CROSS = "extra_color_cross"`
- `EXTRA_COLOR_DUST = "extra_color_dust"`
- `EXTRA_COLOR_NATURAL_SNOW = "extra_color_natural_snow"`

### 2.2 Pro Gate Enforcement (`SnowService.withProGates()`)
- Đọc `ProPreferences(this@SnowService).isProUnlocked`.
- Nếu `false`: ép `sensorTiltEnabled = false`, `randomWindGusts = false`, và toàn bộ 9 trường `color* = SnowSettings.DEFAULT_SHAPE_COLOR` (`0xFFFFFFFF`).
- Quy tắc này áp dụng đồng nhất cho cả `MainActivity` lẫn `SnowTileService` (vì tile gọi `SnowService.ACTION_START` kèm `SnowPreferences.load()`).

### 2.3 Rendering Contract (`SnowView` & `SnowLayerRenderer`)
- **Classic shapes (`0..7`)**: mỗi hạt khi vẽ lấy `settings.colorForType(flake.flakeType)`, đặt màu lên `paint` và `strokePaint` trước khi áp `flake.alpha` (độ mờ tầng sâu và hiệu ứng tan chảy giữ nguyên).
- **Natural Snowfall + Foreground Bokeh (`8`)**: `SnowView.onDraw` truyền `settings.colorNaturalSnow` vào cả `mainRenderer.draw(...)` và `fgRenderer.draw(...)`. `SnowLayerRenderer` dùng `LightingColorFilter(opaqueRgb, 0)` khi khác trắng và `null` khi bằng trắng.

## 3. Analytics & Paywall Contract

- Khi `showShapeColorProDialog` mở: gọi `analytics.paywallViewed("shape_colors")`.
- Khi nhấn mua Pro / khôi phục mua từ hộp thoại này: truyền `origin = "shape_colors"` vào `onRequestPurchase("shape_colors")` và `billingManager.queryPurchases(origin = "shape_colors")`.
- Khuyến nghị cập nhật [analytics-events.md](file:///E:/personal/PROJECTS/SnowScreen/specs/003-viral-growth-batch1/contracts/analytics-events.md) hoặc ghi nhận `shape_colors` như giá trị `origin` hợp lệ mới của phễu paywall.
