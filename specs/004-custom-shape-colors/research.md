# Research: Tùy chỉnh màu sắc cho từng Snowflake Shape

**Feature**: `004-custom-shape-colors` | **Date**: 2026-12-11

## 1. Pha màu cho 8 hình dáng pha lê cổ điển trong `SnowView`

- **Decision**: Lưu màu dạng `Int` ARGB chuẩn hóa alpha `0xFFRRGGBB` cho từng hình dáng trong `SnowSettings` và cập nhật trực tiếp `paint.color` / `strokePaint.color` theo `flake.flakeType` trong vòng lặp `SnowView.onDraw` trước khi gán `alpha`.
- **Rationale**:
  - Không tạo bất kỳ đối tượng `Paint` hay `ColorFilter` mới nào trong `onDraw` (giữ zero-allocation ở 60+ fps).
  - Trong Android `Paint`, gán `paint.color = ...` sẽ ghi đè byte alpha của `Paint`, do đó bắt buộc phải gán `color` trước rồi mới gán `paint.alpha = flake.alpha` và `strokePaint.alpha = (flake.alpha * 230) / 255`.
  - Khi màu của hình dáng bằng mặc định `Color.WHITE` (`0xFFFFFFFF`), `strokePaint` giữ nguyên sắc trắng hơi lạnh `Color.rgb(240, 245, 255)` như hiện tại để đảm bảo 0% sai lệch thị giác so với phiên bản trước.
- **Alternatives considered**:
  - Tạo mảng 8 cặp `Paint` cố định: tốn thêm 16 đối tượng `Paint` đồng bộ theo `updateSettings`; không cần thiết vì chỉ có 2 trường `color` và `alpha` thay đổi mỗi hạt.

## 2. Pha màu cho Natural Snowfall & Foreground Bokeh trong `SnowLayerRenderer`

- **Decision**: Truyền `tintColor: Int` vào `SnowLayerRenderer.draw(canvas, engine, viewHeight, tintColor)` (hoặc `setTintColor(color: Int)`), dùng `LightingColorFilter(tintColor or 0xFF000000.toInt(), 0)` cho `shaderPaint` và `fallbackPaint` khi `tintColor != Color.WHITE`, và đặt `colorFilter = null` khi là `Color.WHITE`.
- **Rationale**:
  - `SnowAtlas` sinh sẵn các pixel trắng thuần (`(alpha shl 24) or 0x00FFFFFF`). Với nguồn màu trắng, phép nhân kênh của `LightingColorFilter(mul, 0)` biến RGB `(255, 255, 255)` thành đúng `(R, G, B)` của `tintColor` mà **không làm biến đổi kênh alpha** của hạt tuyết mềm hay vòng bokeh.
  - Hoạt động đồng nhất trên cả đường GPU `Canvas.drawVertices` (API 29+) lẫn đường `Canvas.drawBitmap` (API 24–28 và software canvas).
  - Không phải tái tạo `Bitmap` trong `SnowAtlas`, tránh giật khung hình và rác bộ nhớ khi người dùng đổi màu liên tục lúc hiệu ứng đang chạy.
  - Chỉ khởi tạo `LightingColorFilter` mới khi `tintColor` thực sự thay đổi so với giá trị đã cache trước đó.
- **Alternatives considered**:
  - Tái tạo `SnowAtlas` theo màu mới: chậm (~15–30ms CPU + cấp phát mảng pixel lớn), dễ gây khựng nếu người dùng đổi màu nhanh.
  - Chỉ dùng mảng vertex `colors` trong `drawVertices`: không tự áp dụng cho nhánh fallback API 24–28, gây lệch hành vi giữa các phiên bản Android.

## 3. Bộ chọn màu kết hợp (Bảng màu gợi ý + HSV tự do + Mã HEX) trong Jetpack Compose

- **Decision**: Tự xây dựng composable `ShapeColorPickerDialog` và lớp tiện ích thuần Kotlin `ShapeColorCodec` (xử lý HEX parsing/formatting, HSV↔RGB, chuẩn hóa opaque ARGB) không dùng thư viện ngoài.
- **Rationale**:
  - Dự án hiện không dùng thư viện color-picker bên thứ ba; tự viết bằng Compose `Canvas` + `pointerInput` + `OutlinedTextField` (Material 3) giữ dung lượng APK tối thiểu và khớp hoàn toàn theme tối xanh băng (`#0F172A`, `#1E293B`, `#00E5FF`).
  - Tách phần chuyển đổi HSV↔RGB và kiểm tra hợp lệ HEX (`#RRGGBB`, chấp nhận có hoặc không có `#`, bỏ qua khoảng trắng đầu/cuối, không phân biệt hoa/thường) vào `ShapeColorCodec` thuần Kotlin giúp viết unit test JUnit 4 chạy trực tiếp trên JVM.
  - Khi người dùng nhập chuỗi HEX không hợp lệ trong ô văn bản, hiển thị trạng thái lỗi inline (`isError = true` + thông báo lỗi bản địa hóa) và vô hiệu hóa nút xác nhận ("Áp dụng" / "Áp dụng cho tất cả") để tuân thủ `FR-011`, đồng thời giữ nguyên màu xem trước hợp lệ gần nhất cho đến khi nhập hợp lệ hoặc chọn từ bảng màu/thanh HSV.
- **Alternatives considered**:
  - Thêm dependency bên thứ ba (như compose-color-picker): tăng phụ thuộc ngoài cho một component đơn giản (~200 dòng Compose + Canvas) và khó đồng bộ chính xác nút "Áp dụng cho tất cả" / "Khôi phục trắng" đặc thù của SnowScreen.

## 4. Phân quyền Pro & Tương thích ngược với Quick Settings Tile / Weather Presets

- **Decision**:
  - Thêm cờ trạng thái mở hộp thoại Pro riêng `showShapeColorProDialog` trong `MainActivity` dùng `ProUnlockDialog` với `onWatchAdClick = null` và `origin = "shape_colors"` (nhất quán với `showPhysicsProDialog` dùng `origin = "physics"`).
  - Bổ sung bước cưỡng chế vào `SnowService.withProGates()`: nếu `!ProPreferences(this@SnowService).isProUnlocked`, ép toàn bộ 9 màu hình dáng về `SnowSettings.DEFAULT_SHAPE_COLOR` (`0xFFFFFFFF`).
  - Giữ nguyên logic `WeatherMode` presets (`GENTLE`, `BLIZZARD`, `MAGICAL`) chỉ thay đổi mật độ, tốc độ, kích thước và gió (`FR-006`).
- **Rationale**:
  - Đảm bảo `SnowTileService` (bật tuyết khi app không mở) hay intent bên ngoài không bao giờ vượt qua khóa Pro mua đứt.
  - Người dùng nâng cấp từ bản cũ chưa có khóa màu trong `SharedPreferences` mặc định nhận `0xFFFFFFFF` (trắng tuyết), không thay đổi trải nghiệm miễn phí hiện hành.
  - Khi người dùng từng tùy chỉnh màu lúc có Pro và khôi phục giao dịch trên thiết bị, `SnowPreferences` đọc lại đúng màu đã lưu.
- **Alternatives considered**:
  - Kiểm tra Pro chỉ ở lớp UI: không an toàn nếu `SnowTileService` hoặc `SnowService` nhận dữ liệu cũ từ đĩa khi trạng thái Pro thay đổi.
