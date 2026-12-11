# Data Model: Nâng cấp các hiệu ứng tuyết còn lại (`005-natural-classic-effects`)

## 1. Cấu hình người dùng mở rộng ([SnowSettings.kt](file:///E:/personal/PROJECTS/SnowScreen/app/src/main/java/com/example/snowscreen/model/SnowSettings.kt))

| Field | Type | Default | Persistence Key | Mô tả & Ràng buộc |
|---|---|---|---|---|
| `enable3dSnow` | `Boolean` | `false` (2D mặc định) | `enable_3d_snow` | Bật/tắt hiệu ứng nghiêng/lật 3D & lấp lánh dịu. Miễn phí luôn là `false` (2D); chỉ có hiệu lực khi `isPro == true`. |

*Ghi chú*: Các trường sẵn có (`enableDendrite`..`enableDust`, `enableNaturalSnow`, `colorDendrite`..`colorNaturalSnow`, `flakeCount`, `speedMultiplier`, `sizeMultiplier`, `wind`, `sensorTiltEnabled`, `randomWindGusts`, `weatherMode`) giữ nguyên hoàn toàn tên biến, khóa lưu `SharedPreferences` và giá trị mặc định.

## 2. Phân nhóm hình thái & Tỷ lệ tự nhiên (`CrystalShapeProfile`)

| `flakeType` | Tên hiệu ứng | Nhóm chuyển động | Tỷ lệ bán kính tự nhiên | Tốc độ xoay 2D | Hành vi 3D khi bật | Đặc điểm kết cấu sprite (4 biến thể/loại) |
|---|---|---|---|---|---|---|
| `0` | Stellar Dendrite | Crystalline | `1.05f` | Vừa | Nghiêng phối cảnh + lấp lánh dịu | 6 nhánh thuôn nhọn dần ra đầu, 2–3 tầng nhánh phụ lông vũ bất đối xứng nhẹ, lõi băng mờ sáng |
| `1` | Hexagonal Plate | Crystalline | `0.95f` | Chậm–vừa | Nghiêng phối cảnh + lấp lánh dịu | Các lớp tấm lục giác đồng tâm bán trong suốt, viền mềm và gân tinh thể tỏa nhẹ |
| `2` | 8-Point Crystal Star | Crystalline | `1.00f` | Vừa | Nghiêng phối cảnh + lấp lánh dịu | 8 tia sáng thon có lõi rực nhẹ, tia chéo phụ thanh hơn tia chính, hào quang dịu |
| `3` | Fluffy Cluster | Amorphous | `1.12f` | Rất chậm (`0.15x`) | Thở sáng/tỷ lệ nhẹ (không lật cạnh cứng) | Cụm 4–6 búi bông Gaussian bất đối xứng chồng lớp tạo cảm giác xốp mềm như cụm tuyết thật |
| `4` | Diamond Tip Crystal | Crystalline | `1.02f` | Vừa | Nghiêng phối cảnh + lấp lánh dịu | 6 trục thon với đầu tinh thể hình thoi bán trong suốt có viền mềm phát sáng |
| `5` | 12-Point Radiant Star | Crystalline | `1.05f` | Vừa | Nghiêng phối cảnh + lấp lánh dịu | 12 tia dài/ngắn đan xen thuôn nhọn kèm quầng sáng sao dịu ở trung tâm |
| `6` | Cross Ice Crystal | Crystalline | `0.96f` | Vừa | Nghiêng phối cảnh + lấp lánh dịu | 4 trục chính thanh mảnh + 4 tia phụ chéo và đầu giọt sương mềm |
| `7` | Soft Snow Dust | Amorphous | `0.66f` | `0f` (chỉ trôi) | Nhịp sáng sương nhẹ | Hạt sương tròn tán sắc đa tầng mịn màng với quầng sáng Gaussian dịu mắt |

## 3. Ánh xạ cấu hình hiệu ứng (`MappedSnowConfigs` trong `SnowConfigMapper.kt`)

| Field | Type | Nguồn tính toán | Ràng buộc |
|---|---|---|---|
| `classicCount` | `Int` | Giữ nguyên để tương thích backward tests (`0` khi 8 shape tắt, `flakeCount` hoặc `0.5 * flakeCount` khi phối hợp `Natural Snowfall`) | Bảo toàn 100% hành vi contract cũ |
| `classicConfig` | `SnowConfig?` | `null` nếu cả 8 shape đều tắt; ngược lại dùng chung dải `fallSpeed`, `wind`, `gusts`, `turbulence`, `flutter`, `layers` với `Natural Snowfall`, `density` tỷ lệ theo `flakeCount` (`sharedScale = if (hasNatural) 0.50f else 1.0f`) và danh sách `enabledTypes` | Đảm bảo phân bổ 50/50 khi chạy chung với Natural Snowfall (`FR-005`) |
| `mainConfig` | `SnowConfig?` | Giữ nguyên cấu hình cho `Natural Snowfall` (`sharedScale = if (hasClassic) 0.55f else 1.0f`) | Không suy giảm chất lượng Natural Snowfall |
| `bokehConfig` | `SnowConfig?` | Chỉ bật khi `enableNaturalSnow == true` | Giữ độc lập như thiết kế gốc (`FR-003`) |

## 4. Thuộc tính hạt mở rộng trong `SnowEngine` (SoA Arrays)

Ngoài các mảng sẵn có (`posX`, `posY`, `drawX`, `drawY`, `radius`, `alpha`, `randVariant`, ...), mỗi hạt thuộc nhóm Classic còn có:

- `particleType[i]: Int` — thuộc tập các `flakeType` (`0..7`) đang bật trong `enabledTypes`; tự động làm mới hợp lệ khi người dùng bật/tắt bớt shape.
- `rotAngle[i]: Float` — góc xoay phẳng (độ/radian) cập nhật mượt theo thời gian & lực xoáy gió cục bộ.
- `rotSpeed[i]: Float` — vận tốc góc khởi tạo theo nhóm (`Crystalline` vs `Amorphous`).
- `tiltPhase[i]: Float`, `tiltSpeed[i]: Float` — pha nghiêng 3D dùng khi `enable3dSnow == true` (tạo hệ số co hẹp phối cảnh `0.35f..1.0f` và độ lấp lánh alpha nhẹ cho nhóm `Crystalline`).
- `edgeAlpha(y, viewHeight)` — hệ số làm mờ êm khi hạt đi vào ở sát mép trên (`0..fadeTop`) và chuẩn bị ra khỏi mép dưới (`viewHeight - fadeBottom .. viewHeight`).

## 5. Sơ đồ trạng thái công tắc 3D & Pro Gate

```text
[User toggles 3D switch / Starts Service]
   ├── isPro == false ──► MainActivity: Thẻ Physics bị phủ lớp khóa Pro -> Tap mở ProUnlockDialog (purchase-only)
   │                  ──► SnowService.withProGates(): Ép enable3dSnow = false (2D mặc định)
   └── isPro == true  ──► Switch cho phép bật/tắt -> Lưu enable_3d_snow vào SnowPreferences
                      ├── enable3dSnow == false ──► Chạy chế độ 2D mềm mại (xoay phẳng + curl/flutter)
                      └── enable3dSnow == true  ──► Bật nghiêng/lật 3D & ánh lấp lánh dịu trên lớp phủ
```
