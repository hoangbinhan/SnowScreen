# Quickstart & Validation Guide: Nâng cấp các hiệu ứng tuyết còn lại (`005-natural-classic-effects`)

Tài liệu này mô tả các bước xác minh tự động và thủ công để chứng minh 8 hiệu ứng ngoài **Natural Snowfall** đã tự nhiên, mượt mà, hỗ trợ 2D miễn phí / 3D Pro và không gây hồi quy.

## 1. Kiểm thử tự động trên JVM & Build kiểm tra

Chạy từ thư mục gốc repository (Windows PowerShell):

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

**Kết quả kỳ vọng**:
- Tất cả các bộ test trong `SnowSettingsTest`, `ShapeColorCodecTest`, `SnowConfigMapperTest`, `SnowEngineTest`, `PerlinNoiseTest` đều xanh (**0 failed / 0 skipped**).
- `assembleDebug` biên dịch thành công trên `compileSdk = 37` mà không có lỗi Compose/lint/Kotlin.

## 2. Xác minh trực quan & tương tác trên thiết bị / Emulator

### Kịch bản A — Kiểm tra từng hiệu ứng ở chế độ 2D mặc định (Miễn phí)
1. Cài đặt APK (`release` hoặc test trạng thái free) và mở ứng dụng.
2. Kiểm tra thẻ **Snowflake Shapes**: toàn bộ 8 biểu tượng xem trước (`Stellar Dendrite` → `Soft Snow Dust`) hiển thị phong cách mềm có ánh băng/cụm bông/bụi sương khớp nhau.
3. Tắt **Natural Snowfall**, bật lần lượt từng hiệu ứng một (ví dụ `Stellar Dendrite`, rồi `Hexagonal Plate`, `Fluffy Cluster`, `Soft Snow Dust`) và bấm **Start Snow**.
4. **Kỳ vọng**:
   - Mỗi hiệu ứng giữ rõ hình thái riêng nhưng viền mềm mại, không còn nét gãy `2px` thô cứng; trên cùng một màn hình có ít nhất 3–4 biến thể tinh tế khác nhau.
   - `Fluffy Cluster` trông như cụm bông xốp nhiều tầng; `Soft Snow Dust` trông như hạt bụi sương phát sáng mịn nhỏ hơn tinh thể lớn.
   - Chuyển động rơi theo luồng xoáy tự nhiên, vào êm từ mép trên và tan mờ dịu ở sát mép dưới thay vì tắt ngang giữa màn hình.
   - Các tinh thể xoay 2D dịu nhẹ; `Fluffy Cluster` và `Soft Snow Dust` trôi êm không xoay cứng.

### Kịch bản B — Kiểm tra công tắc 3D & Khóa Pro
1. Cuộn xuống thẻ **Physics & Smart Toggles**.
2. **Với tài khoản Free** (verify trên bản non-debug hoặc trạng thái chưa Pro): thẻ Physics bị khóa; bấm vào thấy hộp thoại mở khóa Pro chỉ có tùy chọn mua Pro một lần (không có nút xem quảng cáo), công tắc 3D không hoạt động ngầm và lớp phủ luôn chạy ở 2D.
3. **Với tài khoản Pro** (hoặc bản Debug): thấy công tắc hiệu ứng **3D** mặc định ở trạng thái **TẮT** (2D). Bật công tắc **3D** khi hiệu ứng đang chạy.
4. **Kỳ vọng**: Lớp phủ cập nhật tức thì (không cần Stop/Start); các tinh thể có thêm hiệu ứng nghiêng/lật phối cảnh 3D và ánh lấp lánh dịu khi xoay góc. Đóng hẳn ứng dụng và mở lại để xác nhận trạng thái bật/tắt của công tắc 3D được lưu bền vững.

### Kịch bản C — Phối hợp đa hiệu ứng, Màu tùy chỉnh & Hiệu năng
1. Bật đồng thời 4–8 hiệu ứng cùng với **Natural Snowfall**, gán màu tùy chỉnh khác nhau cho 2–3 loại (ví dụ xanh băng `#80D8FF`, vàng ấm `#FFD54F`) và chọn preset `Blizzard`.
2. **Kỳ vọng**:
   - Mật độ tổng thể cân bằng (~50/50 giữa `Natural Snowfall` và nhóm 8 hiệu ứng), không rối đặc màn hình.
   - Màu sắc được nhuộm đồng nhất từ lõi sáng ra quầng mờ bên ngoài.
   - Kéo cuộn qua lại các ứng dụng khác (Trình duyệt / Màn hình chính) trong 60 giây: chạm xuyên suốt bình thường, chuyển động duy trì mượt **50–60 fps** trên Android 10+ và ổn định không giật lag trên máy đời cũ hơn.
