# Research: Nâng cấp các hiệu ứng tuyết còn lại trở nên tự nhiên hơn (`005-natural-classic-effects`)

**Date**: 2026-12-11 | **Spec**: [spec.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/spec.md)

## 1. Kiến trúc vẽ 8 hiệu ứng mới (Crystal Atlas Mipmap vs. Vẽ Vector mỗi khung hình)

- **Decision**: Mở rộng mô hình **procedural mipmapped sprite atlas + GPU batched quads** từ [SnowAtlas.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/service/snow/SnowAtlas.kt) và [SnowLayerRenderer.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/service/snow/SnowLayerRenderer.kt) để render toàn bộ 8 hiệu ứng pha lê/bụi tuyết, thay thế hoàn toàn vòng lặp `canvas.drawLine` / `canvas.drawCircle` / `canvas.drawPath` trên CPU mỗi khung hình trong [SnowView.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/service/SnowView.kt).
- **Rationale**:
  - Giảm số lượng lệnh vẽ CPU từ hàng nghìn lệnh/khung hình xuống **1 lần `Canvas.drawVertices`** trên Android 10+ (API 29+), giúp đạt mục tiêu **50–60 fps** kể cả ở mật độ tối đa (`SC-002`).
  - Cho phép bake trước các họa tiết phức tạp với độ chuyển mượt alpha: nhánh thuôn nhọn đa cấp, quầng sáng băng bán trong suốt, nhiều lớp lục giác đồng tâm, cụm bông Gaussian nhiều tầng (`Fluffy Cluster`) và hạt sương phát sáng mịn (`Soft Snow Dust`).
  - Chuỗi mipmap (`80px → 40px → 20px → 10px` hoặc `64px → 32px → 16px → 8px`) tự động khử răng cưa và làm dịu hạt ở lớp xa mà không cần blur runtime tốn GPU.
  - Mỗi loại trong 8 hiệu ứng có **4 biến thể vi mô** (ví dụ biến thiên độ dài nhánh phụ, góc chệch hữu cơ nhẹ, số/bố cục búp bông, độ rực tâm) với chi phí bộ nhớ thấp (~1.0–1.5 MB trong 1 bitmap duy nhất kích thước nằm gọn dưới giới hạn texture `2048×2048` của mọi GPU Android từ API 24).
- **Alternatives considered**:
  - *Giữ vẽ Canvas `Paint` + `BlurMaskFilter` / `RadialGradient` mỗi frame*: Bị từ chối vì tạo tải CPU/GPU lớn, `BlurMaskFilter` không ổn định trên một số hardware-accelerated Canvas và không tạo được nhiều biến thể pha lê phức tạp ở 60 fps.
  - *Đóng gói ảnh PNG sẵn trong `res/drawable`*: Bị từ chối vì làm phình APK, khó tùy chỉnh mipmap khít tỷ lệ và mất tính đồng nhất quy trình tạo hạt thuần mã nguồn như `SnowAtlas`.

## 2. Cơ chế nhuộm màu đồng nhất Pro theo từng shape trong GPU Batch

- **Decision**: Lưu toàn bộ pixel trong atlas dưới dạng trắng tinh khiết mang kênh độ mờ `(alpha shl 24) or 0x00FFFFFF` giống `SnowAtlas`; khi vẽ nhiều loại hiệu ứng khác màu đồng thời, dùng cơ chế nhuộm màu theo từng loại hiệu ứng (`LightingColorFilter(normalizedColor, 0)` theo nhóm màu/loại đang bật trên API 24–28, hoặc kiểm chứng `drawVertices` / group pass theo `tintColor` riêng biệt trên API 29+).
- **Rationale**:
  - Đáp ứng **FR-002** (tâm sáng rực cùng tông màu chọn, quầng ngoài tan dần cùng màu đó, không lệch sang lõi trắng) và tương thích 100% với **004-custom-shape-colors** ([ShapeColorCodec.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/model/ShapeColorCodec.kt), [SnowSettings.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/model/SnowSettings.kt)).
  - Khi nhiều hạt có cùng màu (phổ biến nhất là tất cả dùng trắng mặc định, hoặc 2–4 màu Pro), gom lô theo màu giúp số lần `drawVertices` tối đa chỉ bằng số màu phân biệt đang bật (`1..8`), vừa đảm bảo kết quả màu giống hệt `LightingColorFilter` của **Natural Snowfall**, vừa tránh sai khác phối màu vertex trên các driver GPU Android khác nhau.
- **Alternatives considered**:
  - *Dựa hoàn toàn vào `colors[]` đỉnh trong `drawVertices` mà bỏ qua fallback API 24–28*: `Canvas.drawBitmap` ở fallback API 24–28 vẫn cần `LightingColorFilter` theo từng màu, nên đồng bộ dùng `LightingColorFilter` cho từng lô màu giúp API 24–28 và API 29+ hiển thị nhất quán tuyệt đối.

## 3. Dùng chung động lực học `SnowEngine` & mở rộng xoay 2D / nghiêng 3D

- **Decision**: Mở rộng [SnowEngine.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/service/snow/SnowEngine.kt) (hoặc trích phần lõi trường xoáy Perlin + gió giật + micro-flutter để chạy thêm pool hạt cho 8 hiệu ứng cổ điển) kèm các mảng SoA tùy chọn: `shapeType`, `rotAngle`, `rotSpeed`, `tiltPhase`, `tiltSpeed`, `edgeFade` và hệ số `perTypeRadiusScale`.
- **Rationale**:
  - Đảm bảo **FR-001** và **FR-007**: 8 hiệu ứng có chung trường xoáy `PerlinNoise.perlin3GradXY`, sóng gió giật `gustWave`, lực nâng `gustLift`, micro-flutter, nội suy cấu hình mượt (`exp(-dt / 0.6f)`) và chuẩn hóa theo `dpDensity`.
  - Hỗ trợ trực tiếp chế độ **2D mặc định miễn phí** (`rotAngle` xoay nhẹ đối với tinh thể 0,1,2,4,5,6; giữ trôi êm không xoay cứng đối với `Cluster` type 3 và `Dust` type 7) và chế độ **3D Pro** (`FR-009`: co nén phối cảnh theo trục nghiêng `tiltPhase` và ánh lấp lánh dịu khi mặt tinh thể đối diện góc nhìn, còn `Cluster`/`Dust` chỉ thở sáng/tỷ lệ nhẹ).
  - Trong bộ dựng lưới quad của renderer, xoay 4 đỉnh quanh tâm hạt bằng `(cosA, sinA)` và thu hẹp nhẹ trục nghiêng 3D chỉ tốn vài phép nhân float trên mỗi hạt (zero allocation), không cần `canvas.save()`/`restore()`.
- **Alternatives considered**:
  - *Viết lại một engine thứ hai hoàn toàn tách biệt cho 8 shape*: Bị từối vì trùng lặp toàn bộ thuật toán Perlin curl, gust wave, resize, prune và dễ gây lệch cảm giác gió giữa Natural Snowfall với 8 shape khi chạy chung.

## 4. Phân bổ mật độ, kích thước tương đối theo loại & điều tiết tải thiết bị cũ

- **Decision**:
  - Mở rộng [SnowConfigMapper.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/service/snow/SnowConfigMapper.kt) trả về thêm `classicConfig: SnowConfig?` cân đối từ `flakeCount`, giữ nguyên `classicCount` để không phá vỡ bất kỳ contract/unit test hiện có ([SnowConfigMapperTest.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/test/java/com/example/snowscreen/service/snow/SnowConfigMapperTest.kt)). Khi bật cùng `Natural Snowfall`, mật độ cả 2 nhóm giữ cân bằng ~50/50 (`FR-005`).
  - Áp dụng hệ số kích thước tự nhiên theo từng loại (`FR-003`): `Soft Snow Dust` (~`0.65x`), nhóm tinh thể vừa (`0.88x–1.05x`), `Fluffy Cluster` (~`1.10x`), kết hợp làm mờ êm ở mép trên (`~20dp`) và mép dưới (`~44dp`) thay cho `isMelting` giữa màn hình.
  - Trên API `< 29` (đường vẽ `drawBitmap` không gộp vertex batch) hoặc thiết bị có `noiseStride` cao, giới hạn mật độ tối đa hợp lý để không làm tụt khung hình hay giật thao tác chạm (`SC-002`).
- **Alternatives considered**:
  - *Giữ biến đếm `classicCount` cũ rồi chia tuyến tính mỗi frame*: Bị từối vì mật độ không tỷ lệ chuẩn theo diện tích màn hình (`wDp * hDp`) như `SnowEngine`, khiến máy bảng/màn hình to bị thưa hơn điện thoại nhỏ.

## 5. Vị trí công tắc 3D, khóa Pro & đồng bộ UI Preview

- **Decision**:
  - Thêm `enable3dSnow: Boolean = false` vào `SnowSettings`, lưu `enable_3d_snow` trong `SnowPreferences`, truyền qua `SnowIntents` / `SnowService.EXTRA_3D_SNOW`, và ép `enable3dSnow = false` trong `SnowService.withProGates()` khi `!isPro`.
  - Đặt công tắc **3D Snowfall Effect** bên trong thẻ **Physics & Smart Toggles** trong [MainActivity.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/MainActivity.kt), thừa hưởng nguyên vẹn lớp phủ khóa Pro (`showPhysicsProDialog`, `onWatchAdClick = null`, mua Pro một lần) và cập nhật danh sách lợi ích trong [ProUnlockDialog.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/ui/ProUnlockDialog.kt).
  - Nâng cấp `SnowflakePreviewIcon` trong `MainActivity.kt` cho 8 `flakeType` (0..7) để phản ánh hình thái mềm có quầng sáng/nhánh phụ/bụi phát sáng ở kích thước `24.dp` (hòa màu mượt với `Color(colorArgb)` và dùng chung cho cả màn hình chính lẫn [ShapeColorPickerDialog.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/ui/ShapeColorPickerDialog.kt)).
- **Alternatives considered**:
  - *Tạo dialog Pro thứ 4 riêng cho nút 3D*: Bị từ chối vì thẻ Physics & Smart Toggles đã có sẵn lớp phủ khóa Pro purchase-only; đặt chung giúp UI gọn và nhất quán nhất cho người dùng.
