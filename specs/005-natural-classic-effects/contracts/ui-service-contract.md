# Contracts: Giao tiếp UI – Service – Renderer (`005-natural-classic-effects`)

## 1. Hợp đồng Intent Extras (`SnowService` & `SnowIntents`)

Bổ sung extra truyền cấu hình chế độ 3D từ `MainActivity` (và các caller sử dụng `putSnowSettings`) tới `SnowService`:

| Constant Name | Type | Default Fallback | Pro Rule |
|---|---|---|---|
| `SnowService.EXTRA_3D_SNOW` (`"EXTRA_3D_SNOW"`) | `Boolean` | `base.enable3dSnow` (`false`) | `SnowService.withProGates()` PHẢI ép thành `false` nếu `!ProPreferences(this).isProUnlocked`. |

## 2. Hợp đồng SharedPreferences (`SnowPreferences`)

| Key Name | Type | Default | Ghi chú |
|---|---|---|---|
| `enable_3d_snow` | `Boolean` | `false` | Lưu ở `apply()`; tự động giữ `false` cho người dùng nâng cấp từ bản cũ (`FR-009`). |

## 3. Hợp đồng giao diện (`MainActivity` & `ProUnlockDialog`)

1. **Thẻ `Physics & Smart Toggles` (`MainActivity.kt`)**:
   - Giữ nguyên 2 công tắc hiện có (`Tilt Sensor Wind`, `Random Wind Gusts`).
   - Bổ sung công tắc thứ 3: **3D Crystal Effect** (icon biểu thị hiệu ứng không gian, tiêu đề & mô tả ngắn giải thích nghiêng 3D & lấp lánh tinh thể).
   - Nằm trong vùng chịu tác động của lớp phủ khóa Pro (`if (!isPro)`) — bấm bất kỳ đâu khi chưa Pro sẽ mở `showPhysicsProDialog` với `onWatchAdClick = null` (mua Pro một lần, không mở tạm bằng quảng cáo).
   - Khi bật/tắt công tắc (khi `isPro == true`), gọi `sendUpdate()` để cập nhật ngay lớp phủ đang chạy và lưu `SnowPreferences` (giữ `selectedWeather` hoặc chuyển `WeatherMode.CUSTOM` đồng bộ với `Tilt` và `Gusts`).
2. **Thẻ `Snowflake Shapes` (`MainActivity.kt`) & Hộp thoại chọn màu (`ShapeColorPickerDialog`)**:
   - `SnowflakePreviewIcon(flakeType, color, enabled)` cho `flakeType in 0..7` giữ nguyên chữ ký hàm, chỉ nâng cấp phần vẽ Canvas để thể hiện phong cách mềm mại có quầng sáng/nhánh phụ/cụm bông/bụi sương khớp với diện mạo trên lớp phủ và vẫn rõ nét ở kích thước `24.dp`.
   - Nhấn vào icon màu vẫn giữ nguyên hành vi chỉnh màu (khi `isPro == true`) hoặc mở paywall `shape_colors` (khi `isPro == false`).
3. **`ProUnlockDialog`**:
   - Bổ sung dòng lợi ích `R.string.pro_feature_3d_snow` vào thẻ tính năng Pro.

## 4. Hợp đồng kiểm soát chất lượng Rendering (`CrystalAtlas`, `SnowEngine`, `CrystalLayerRenderer`)

- `CrystalAtlas.create()` tạo 1 `Bitmap` (`ARGB_8888`, pixel màu trắng mang alpha `(a shl 24) or 0x00FFFFFF`) với 8 hàng/nhóm shape × 4 biến thể + chuỗi mipmap kích thước nhỏ dần (`>= 8px`), hỗ trợ `rectFor(flakeType, variantSeed, diameterPx)` và `recycle()`.
- `SnowView`:
  - Khởi tạo lười `classicEngine` & `classicRenderer` khi `classicConfig != null`, đồng thời `release()` giải phóng sạch cả `classicRenderer` cùng `mainRenderer` / `fgRenderer`.
  - Hỗ trợ đổi bật/tắt shape theo thời gian thực qua `updateSettings`: các hạt thuộc shape vừa tắt được gán lại ngay sang một shape đang bật mà không làm giật màn hình; khi tất cả 8 shape tắt, `classicEngine?.clear()`.
  - `WeatherMode` presets (`GENTLE`, `BLIZZARD`, `MAGICAL`) tiếp tục không ghi đè `enable3dSnow` hay `shapeColors`.
