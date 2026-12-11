# Implementation Plan: Nâng cấp các hiệu ứng tuyết còn lại trở nên tự nhiên hơn

**Branch**: `005-natural-classic-effects` | **Date**: 2026-12-11 | **Spec**: [spec.md](file:///E:/personal/PROJECTS/SnowScreen/specs/005-natural-classic-effects/spec.md)

**Input**: Feature specification from `/specs/005-natural-classic-effects/spec.md`

## Summary

Nâng cấp toàn diện cả **vật lý chuyển động** lẫn **hình ảnh hiển thị** cho 8 hiệu ứng tuyết ngoài **Natural Snowfall** (Stellar Dendrite, Hexagonal Plate, 8-Point Crystal Star, Fluffy Cluster, Diamond Tip Crystal, 12-Point Radiant Star, Cross Ice Crystal, Soft Snow Dust) nhằm loại bỏ cảm giác nét vẽ thô cứng và chuyển động sin lặp lại. Giải pháp mở rộng kiến trúc mipmap sprite atlas và GPU batch renderer từ `Natural Snowfall` sang một **Crystal Sprite Atlas** (4 biến thể vi mô mỗi loại, cạnh thuôn mềm, quầng sáng băng trong suốt, cụm bông Gaussian và hạt bụi phát sáng mịn), đồng thời cho 8 hiệu ứng chạy trên trường xoáy Perlin curl, gió giật có lực nâng và phân tầng chiều sâu liên tục chuẩn hóa theo `dpDensity`. Chế độ **2D mềm mại** là mặc định miễn phí cho mọi người dùng, còn chế độ **3D nghiêng/lật & lấp lánh** được bổ sung dưới dạng công tắc **Pro-only** (mua một lần) bên trong thẻ **Physics & Smart Toggles**.

## Technical Context

**Language/Version**: Kotlin `2.2.10` (JVM target 17) trên Android Gradle Plugin `9.4.1`

**Primary Dependencies**: Jetpack Compose Material 3 (`composeBom 2026.02.01`), Android Graphics (`Bitmap`, `BitmapShader`, `Canvas.drawVertices`, `LightingColorFilter`), Google Play Billing `8.0.0`, Google Mobile Ads `24.4.0`, Firebase Remote Config / Analytics (không thêm thư viện bên thứ ba mới)

**Storage**: `SharedPreferences` (`snow_settings` qua `SnowPreferences`) để lưu trạng thái bật/tắt `enable_3d_snow` cùng các thiết lập shape và màu hiện có

**Testing**: JUnit 4 (`4.13.2`) JVM unit tests (`SnowEngineTest`, `SnowConfigMapperTest`, `SnowSettingsTest`, `CrystalShapeCatalogTest`), Debug APK build (`assembleDebug`), và kiểm thử trực quan thủ công trên thiết bị/emulator

**Target Platform**: Android (`minSdk = 24`, `compileSdk = 37`, `targetSdk = 37`), hỗ trợ cả nhánh GPU `Canvas.drawVertices` (API 29+) lẫn `Canvas.drawBitmap` (API 24–28) trên `WindowManager` overlay

**Project Type**: Native Android mobile application (Compose UI + Foreground Overlay Service)

**Performance Goals**: Đạt **50–60 fps** ổn định ở cấu hình tối đa trên thiết bị tầm trung Android 10+, không cấp phát bộ nhớ trong `doFrame`/`onDraw`, và tự điều tiết tải an toàn trên thiết bị API 24–28

**Constraints**: Không làm suy giảm chất lượng **Natural Snowfall** hay **Foreground Bokeh**; giữ nguyên tên gọi/khóa lưu của 8 shape và tương thích 100% với tính năng tùy chỉnh màu Pro (`004-custom-shape-colors`); giữ `FLAG_NOT_TOUCHABLE` xuyên chạm hoàn toàn

**Scale/Scope**: 8 loại hiệu ứng × 4 biến thể vi mô (32 ô sprite + chuỗi mipmap trong 1 bitmap nhỏ gọn < 1.5 MB), tối đa ~1500 hạt mỗi engine, chỉnh sửa trải dài các tầng `model`, `service/snow`, `service`, `ui`, `res/values*` và `test`

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

Tệp `.specify/memory/constitution.md` hiện là mẫu placeholder chưa tùy biến dự án. Các nguyên tắc kỹ thuật suy ra từ hiện trạng codebase được áp dụng như cổng kiểm soát nội bộ:
- **Zero-Allocation Render Loop**: Không tạo mới đối tượng (`Paint`, `Path`, `RectF`, list tạm) trong `doFrame` / `onDraw` — **PASS** (dùng mảng SoA nguyên thủy trong `SnowEngine` và mảng đỉnh tái sử dụng trong `SnowLayerRenderer` / `CrystalLayerRenderer`).
- **Backward-Compatible Settings & Pro Gate**: Mọi tùy chọn mới mặc định an toàn (`enable3dSnow = false` = 2D miễn phí) và luôn được ép về mặc định ở `SnowService.withProGates()` khi `!isPro` — **PASS**.
- **No Unnecessary Dependencies / Minimal APK Size**: Không thêm dependency mới hay file ảnh bitmap nặng vào APK — sinh procedural sprite hoàn toàn bằng Kotlin thuần — **PASS**.
- **Testability**: Thuật toán phân bổ mật độ, kích thước tương đối, động lực xoay/3D, và mã hóa settings/preferences đều có JUnit unit test chạy trên JVM — **PASS**.

## Project Structure

### Documentation (this feature)

```text
specs/005-natural-classic-effects/
├── plan.md              # This file (/speckit-plan command output)
├── research.md          # Phase 0 output (/speckit-plan command)
├── data-model.md        # Phase 1 output (/speckit-plan command)
├── quickstart.md        # Phase 1 output (/speckit-plan command)
├── contracts/           # Phase 1 output (/speckit-plan command)
│   └── ui-service-contract.md
└── tasks.md             # Phase 2 output (/speckit-tasks command - NOT created by /speckit-plan)
```

### Source Code (repository root)

```text
app/src/
├── main/
│   ├── java/com/example/snowscreen/
│   │   ├── MainActivity.kt                      # Nâng cấp 8 SnowflakePreviewIcon, thêm công tắc 3D trong Physics & Smart Toggles
│   │   ├── model/
│   │   │   ├── SnowSettings.kt                  # Thêm enable3dSnow: Boolean = false
│   │   │   └── SnowPreferences.kt               # Lưu/đọc KEY_3D_SNOW ("enable_3d_snow")
│   │   ├── service/
│   │   │   ├── SnowIntents.kt                   # Truyền EXTRA_3D_SNOW
│   │   │   ├── SnowService.kt                   # Đọc EXTRA_3D_SNOW, ép false trong withProGates() khi !isPro
│   │   │   ├── SnowView.kt                      # Thay vòng vẽ vector 8 shape bằng classicEngine + CrystalAtlas + CrystalLayerRenderer
│   │   │   └── snow/
│   │   │       ├── CrystalAtlas.kt              # [MỚI] Sinh sprite atlas mipmap (8 shape x 4 biến thể mềm mại + glowing halo)
│   │   │       ├── CrystalLayerRenderer.kt      # [MỚI] Render batched quad xoay 2D + nghiêng 3D + lấp lánh + nhuộm màu theo shape
│   │   │       ├── SnowAtlas.kt                 # Giữ nguyên Natural Snowfall & Bokeh atlas
│   │   │       ├── SnowConfig.kt / SnowConfigMapper.kt  # Thêm classicConfig (cân đối 50/50, 3D flag, độ mượt, tỷ lệ shape)
│   │   │       ├── SnowEngine.kt                # Mở rộng xoay 2D, nghiêng 3D/shimmer, chọn shapeType ngẫu nhiên & làm mờ mép
│   │   │       └── PerlinNoise.kt               # Giữ nguyên dùng chung cho cả Natural & Classic
│   │   └── ui/
│   │       └── ProUnlockDialog.kt               # Thêm mô tả quyền lợi hiệu ứng 3D vào danh sách tính năng Pro
│   └── res/
│       └── values{,-vi,-es,-in,-ja,-pt-rBR,-ru}/strings.xml  # Chuỗi tên/mô tả công tắc 3D & Pro feature 3D cho 7 ngôn ngữ
└── test/java/com/example/snowscreen/
    ├── model/SnowSettingsTest.kt                # Kiểm tra default enable3dSnow = false và contract lưu trữ
    └── service/snow/
        ├── SnowConfigMapperTest.kt              # Kiểm tra classicConfig cân bằng với Natural Snowfall & preset
        └── SnowEngineTest.kt                    # Kiểm tra xoay 2D, nghiêng 3D, per-type sizing & lọc enabledTypes
```

**Structure Decision**: Giữ nguyên cấu trúc gói thực tế `app/src/main/java/com/example/snowscreen/...` (package `com.hoangbinhan.snowscreen.*`), tách phần sinh kết cấu (`CrystalAtlas`) và vẽ lô đỉnh xoay/nghiêng (`CrystalLayerRenderer`) ngay trong gói `service/snow/` cạnh `SnowAtlas` và `SnowLayerRenderer` để tái sử dụng trọn vẹn `SnowEngine` và `PerlinNoise` mà không làm phình `SnowView.kt`.

## Phase 1 Post-Design Constitution Re-Check

- Mọi luồng dữ liệu từ Compose UI → `SnowSettings` → `SnowPreferences` / `SnowIntents` → `SnowService.withProGates()` → `SnowConfigMapper` → `SnowEngine` → `CrystalLayerRenderer` đều thuần nhất, không có vòng lặp ẩn hay cấp phát bộ nhớ trong `doFrame`/`onDraw`.
- Toàn bộ hành vi mới đều tách biệt và có unit test độc lập cho cấu hình, phân bổ mật độ, vật lý 2D/3D và logic Pro gate. **GATE PASSED**.
