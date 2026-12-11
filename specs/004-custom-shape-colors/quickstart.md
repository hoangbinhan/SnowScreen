# Quickstart Validation Guide: Custom Shape Colors

**Feature**: `004-custom-shape-colors` | **Date**: 2026-12-11

## Prerequisites

- Android SDK configured, JDK 11+ available.
- Device or emulator running Android API 24+ (khuyến nghị test trên ít nhất 1 thiết bị API 29+ để xác nhận đường `drawVertices`, và nếu có thể kiểm tra thêm API 24–28 hoặc software path).
- Lưu ý quan trọng về Pro flag: `ProPreferences.isProUnlocked` trả về `true` mặc định trên bản `debug` (`BuildConfig.DEBUG`) để dễ kiểm thử tính năng Pro; để kiểm tra hành vi **khóa Pro trên bản non-Pro**, cần kiểm tra biến thể `release` (hoặc mô phỏng tạm trạng thái non-Pro trong quá trình test).

## 1. Automated Build & Unit Tests

Chạy từ thư mục gốc repository:

```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

**Expected outcome**:
- Toàn bộ unit test hiện có (`SnowConfigMapperTest`, `SnowEngineTest`, `PerlinNoiseTest`) và unit test mới (`ShapeColorCodecTest`, `SnowSettingsTest`) PASS 100%.
- `assembleDebug` build thành công không lỗi biên dịch hay lint tài nguyên đa ngôn ngữ.

## 2. End-to-End Verification Scenarios

### Scenario A — Tùy chỉnh màu riêng từng hình dáng (Pro / Debug build)
1. Mở ứng dụng, cấp quyền overlay nếu chưa có.
2. Cuộn tới thẻ **Snowflake Shapes**, đảm bảo ít nhất 2 hình dáng đang bật (ví dụ **Natural Snowfall** và **Stellar Dendrite**).
3. Chạm vào chỉ báo màu của **Stellar Dendrite** -> chọn màu vàng từ bảng màu gợi ý -> nhấn **Apply**.
4. Chạm vào chỉ báo màu của **Natural Snowfall** -> kéo thanh Hue/SV hoặc nhập `#80D8FF` vào ô HEX -> nhấn **Apply**.
5. Nhấn **Start Snow**.
- **Verify**: Trên màn hình, **Stellar Dendrite** rơi màu vàng, **Natural Snowfall** (cả hạt tuyết hữu cơ lẫn vòng bokeh tiền cảnh) hiển thị màu xanh băng `#80D8FF`, các hình dáng chưa đổi vẫn giữ màu trắng; không bị lẫn màu giữa các loại.

### Scenario B — Cập nhật trực tiếp (Hot Update), Lưu bền vững & Weather Presets
1. Trong khi tuyết đang chạy ở Scenario A, quay lại app và đổi màu **Stellar Dendrite** sang đỏ (`#EF4444`) hoặc nhấn **Apply to all**.
- **Verify**: Lớp phủ trên màn hình đổi màu tức thì không cần bấm Stop/Start lại.
2. Chuyển qua lại các **Weather Presets** (`Gentle`, `Blizzard`, `Magical`).
- **Verify**: Tốc độ/mật độ/gió thay đổi theo preset, nhưng màu tùy chỉnh của các hình dáng vẫn giữ nguyên.
3. Tắt rồi bật lại công tắc một hình dáng, sau đó đóng hoàn toàn ứng dụng (force-stop / swipe away) và bật lại tuyết bằng nút Start hoặc Quick Settings Tile.
- **Verify**: Toàn bộ màu đã chọn vẫn được khôi phục nguyên vẹn.
4. Nhấn nút khôi phục màu mặc định (trong dialog hoặc trên thẻ Snowflake Shapes).
- **Verify**: Màu trở về trắng tuyết `#FFFFFF`.

### Scenario C — Kiểm tra nhập HEX sai định dạng
1. Mở bộ chọn màu của một hình dáng bất kỳ.
2. Nhập vào ô HEX các giá trị lỗi như `123`, `#ZZZZZZ`, `1234567`.
- **Verify**: Ô nhập hiển thị trạng thái lỗi rõ ràng, khung xem trước không bị hỏng, và nút **Apply** / **Apply to all** bị vô hiệu hóa cho đến khi nhập lại mã HEX hợp lệ hoặc chọn màu từ bảng màu/thanh trượt.

### Scenario D — Kiểm tra khóa Pro (Non-Pro behavior)
1. Chạy bản build non-Pro chưa mua gói Pro.
2. Chạm vào chỉ báo màu của một hình dáng trong **Snowflake Shapes**.
- **Verify**: Mở `ProUnlockDialog` với nút mua Pro và khôi phục giao dịch, **không** có nút xem quảng cáo mở khóa tạm thời.
3. Bật hiệu ứng tuyết.
- **Verify**: Toàn bộ hình dáng chạy bằng màu trắng mặc định.
