# Implementation Plan: Tùy chỉnh màu sắc cho từng Snowflake Shape

**Branch**: `004-custom-shape-colors` | **Date**: 2026-12-11 | **Spec**: [spec.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/spec.md)

**Input**: Feature specification from `/specs/004-custom-shape-colors/spec.md`

## Summary

Cho phép người dùng **Pro** (mở khóa bằng mua gói Pro, không hỗ trợ quảng cáo thưởng) tùy chỉnh màu sắc độc lập cho từng trong 9 hình dáng bông tuyết trong thẻ **Snowflake Shapes** (bao gồm 8 hình dáng pha lê cổ điển và **Natural Snowfall** kèm bokeh tiền cảnh).

Về mặt kỹ thuật, tính năng mở rộng `SnowSettings`, `SnowPreferences`, `SnowIntents` và `SnowService` để lưu trữ, truyền tải và cưỡng chế quyền Pro cho 9 giá trị màu ARGB chuẩn hóa (`0xFFRRGGBB`, mặc định trắng tuyết `0xFFFFFFFF`). Trên lớp phủ:
- 8 hình dáng pha lê cổ điển được tô màu trực tiếp trên `Paint` trong `SnowView.onDraw` mà không cấp phát thêm bộ nhớ trong vòng lặp khung hình.
- **Natural Snowfall** (cả lớp hạt chính lẫn bokeh tiền cảnh) được pha màu qua `LightingColorFilter` trong `SnowLayerRenderer` dùng lại nguyên `SnowAtlas` hiện có, hoạt động đồng nhất trên cả `Canvas.drawVertices` (API 29+) lẫn `Canvas.drawBitmap` (API 24–28).
- Giao diện người dùng bổ sung chỉ báo màu tương tác trên từng `ShapeToggleRow`, cập nhật `SnowflakePreviewIcon` theo màu thực tế và cung cấp hộp thoại `ShapeColorPickerDialog` tự xây dựng bằng Jetpack Compose gồm bảng màu gợi ý, bộ chọn màu HSV tự do, ô nhập mã HEX có kiểm tra hợp lệ, cùng nút **Áp dụng cho tất cả** và **Khôi phục mặc định**.

## Technical Context

**Language/Version**: Kotlin `2.2.10` (JVM target 11)  
**Primary Dependencies**: Jetpack Compose Material 3 (`composeBom 2026.02.01`), AndroidX Core KTX `1.19.1`, Android Graphics (`Canvas`, `Paint`, `LightingColorFilter`), Play Billing `8.0.0`, Firebase Analytics (không thêm thư viện bên thứ ba mới)  
**Storage**: `SharedPreferences` (`"snow_settings"` qua `SnowPreferences` lưu 9 khóa `color_*` kiểu `Int`; `"snow_screen_pro_prefs"` qua `ProPreferences`)  
**Testing**: JUnit 4 (`4.13.2`) cho unit test JVM (`.\gradlew.bat testDebugUnitTest`) + build & manual E2E verification (`.\gradlew.bat assembleDebug`)  
**Target Platform**: Android (`minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`)  
**Project Type**: Mobile app (single Android module `:app`)  
**Performance Goals**: Duy trì khung hình mượt mà 60+ fps khi bật nhiều màu đồng thời; 0 cấp phát đối tượng trong vòng lặp vẽ `SnowView.onDraw` và `SnowLayerRenderer.draw`; không tái tạo `SnowAtlas` bitmap khi đổi màu  
**Constraints**: Không làm gián đoạn tương tác chạm màn hình (`FLAG_NOT_TOUCHABLE` / `FLAG_NOT_FOCUSABLE`), giữ nguyên quy tắc khóa Pro (mua đứt, không quảng cáo mở khóa tạm thời) ở cả UI lẫn `SnowService` (bao gồm `SnowTileService`), giữ nguyên hành vi `Weather Presets` không ghi đè màu, bản địa hóa đủ 7 bộ tài nguyên `values*` hiện có  
**Scale/Scope**: 9 hình dáng bông tuyết, 1 màn hình chính + 1 dialog chọn màu mới + 7 ngôn ngữ (`en`, `es`, `in`, `ja`, `pt-rBR`, `ru`, `vi`), chạm khoảng 8–10 tệp hiện có và thêm 2 tệp mới (`ShapeColorCodec`, `ShapeColorPickerDialog`) + unit tests

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- `.specify/memory/constitution.md` hiện vẫn là tệp mẫu placeholder chưa định nghĩa nguyên tắc riêng cho dự án, vì vậy không có điều khoản hiến chương cụ thể để đối chiếu tự động.
- Áp dụng các cổng kiểm soát chất lượng kỹ thuật chuẩn của SnowScreen (nhất quán với `002-natural-snow-shape` và `003-viral-growth-batch1`):
  - **Pro & Revenue Gate**: Quyền sử dụng màu tùy chỉnh được kiểm soát chặt ở cả UI (`MainActivity` mở `ProUnlockDialog` với `onWatchAdClick = null`) và tầng service (`SnowService.withProGates()` ép trắng mặc định nếu chưa Pro). -> **PASS**
  - **Zero-Allocation Rendering Gate**: Không tạo `Paint`, `ColorFilter` hay `Bitmap` mới mỗi khung hình; `LightingColorFilter` chỉ cập nhật khi màu thay đổi. -> **PASS**
  - **Testability & Simplicity Gate**: Tách logic xử lý HEX, chuyển đổi HSV↔RGB và ánh xạ màu trong `SnowSettings` thành Kotlin thuần (`ShapeColorCodec`) không phụ thuộc Android framework để unit test 100% trên JVM. -> **PASS**
  - **Backward Compatibility Gate**: Người dùng cũ nâng cấp mặc định nhận trắng tuyết (`0xFFFFFFFF`); đổi Weather Preset không làm mất màu hình dáng; Quick Settings Tile hoạt động bình thường. -> **PASS**

*Post-Phase 1 Re-check*: Thiết kế trong [research.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/research.md), [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/data-model.md) và [ui-service-contract.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/contracts/ui-service-contract.md) giữ nguyên 1 module `:app`, không thêm thư viện ngoài, tách `ShapeColorCodec` cho JVM tests, và cưỡng chế Pro gate tại `SnowService` -> **PASS**.

## Project Structure

### Documentation (this feature)

```text
specs/004-custom-shape-colors/
├── plan.md                              # File này (/speckit-plan)
├── research.md                          # Phase 0: quyết định rendering, color picker & Pro gate
├── data-model.md                        # Phase 1: mở rộng SnowSettings, ShapeColorCodec & persistence
├── quickstart.md                        # Phase 1: hướng dẫn build, unit test & E2E verification
├── contracts/
│   └── ui-service-contract.md           # Phase 1: hợp đồng UI, Intent extras, rendering & analytics
├── checklists/
│   └── requirements.md                  # Checklist chất lượng đặc tả
└── tasks.md                             # Tạo ở bước /speckit-tasks
```

### Source Code (repository root)

```text
app/src/
├── main/
│   ├── java/com/example/snowscreen/
│   │   ├── MainActivity.kt              # State 9 màu, ShapeToggleRow có swatch + preview màu, nút reset, showShapeColorProDialog
│   │   ├── model/
│   │   │   ├── SnowSettings.kt          # Thêm 9 trường color* (mặc định trắng) + helpers colorForType / withShapeColor / withAllShapeColors
│   │   │   ├── SnowPreferences.kt       # Đọc/ghi 9 khóa color_* trong SharedPreferences
│   │   │   └── ShapeColorCodec.kt       # [MỚI] Bảng màu gợi ý, parse/format HEX, chuyển đổi HSV↔RGB thuần Kotlin
│   │   ├── ui/
│   │   │   ├── ProUnlockDialog.kt       # (Tùy chọn bổ sung dòng quyền lợi màu sắc trong checklist Pro)
│   │   │   └── ShapeColorPickerDialog.kt # [MỚI] Dialog Compose: xem trước, swatch gợi ý, HSV picker, ô HEX, Reset & Apply All
│   │   └── service/
│   │       ├── SnowIntents.kt           # Đẩy 9 EXTRA_COLOR_* vào Intent
│   │       ├── SnowService.kt           # Định nghĩa EXTRA_COLOR_*, đọc trong applyIntentExtras, ép trắng trong withProGates()
│   │       ├── SnowView.kt              # Tô màu cho từng flakeType 0..7 và truyền colorNaturalSnow cho renderer
│   │       └── snow/
│   │           └── SnowLayerRenderer.kt # Áp dụng LightingColorFilter theo tintColor cho Natural Snow & Bokeh
│   └── res/
│       ├── values/strings.xml           # Chuỗi UI chọn màu, lỗi HEX, reset, apply all, mô tả tiếp cận
│       ├── values-es/strings.xml        # Bản dịch tiếng Tây Ban Nha
│       ├── values-in/strings.xml        # Bản dịch tiếng Indonesia
│       ├── values-ja/strings.xml        # Bản dịch tiếng Nhật
│       ├── values-pt-rBR/strings.xml    # Bản dịch tiếng Bồ Đào Nha (Brazil)
│       ├── values-ru/strings.xml        # Bản dịch tiếng Nga
│       └── values-vi/strings.xml        # Bản dịch tiếng Việt
└── test/java/com/example/snowscreen/    # (Theo cấu trúc thư mục test hiện có của repo)
    ├── model/
    │   ├── ShapeColorCodecTest.kt       # [MỚI] Test HEX parsing/validation, HSV↔RGB, opaque normalization
    │   └── SnowSettingsTest.kt          # [MỚI] Test colorForType, withShapeColor, withAllShapeColors, hasCustomShapeColors
    └── service/snow/                    # Các test hiện có (SnowConfigMapperTest, SnowEngineTest, PerlinNoiseTest)
```

*(Lưu ý: Cây thư mục vật lý dùng `com/example/snowscreen/...` trong khi `package` Kotlin bên trong là `com.hoangbinhan.snowscreen.*`, cần giữ đúng quy ước hiện hành của repository.)*

**Structure Decision**: Giữ nguyên kiến trúc single-module Android (`:app`) hiện có; đặt logic màu thuần Kotlin vào `model/ShapeColorCodec.kt`, UI dialog vào `ui/ShapeColorPickerDialog.kt` tương tự `ui/ProUnlockDialog.kt`, và mở rộng trực tiếp mô hình `SnowSettings` / `SnowPreferences` / `SnowService` / `SnowView` / `SnowLayerRenderer`.

## Complexity Tracking

> Không có vi phạm cổng kiểm soát nào cần ngoại lệ. (Lưu ý duy nhất: `.specify/memory/constitution.md` vẫn là tệp mẫu trống nên dùng cổng kiểm soát kỹ thuật thực tế của repo như `002` và `003`.)
