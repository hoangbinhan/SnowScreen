# Implementation Plan: Thêm hiệu ứng tuyết tự nhiên vào Snowflake Shapes

**Branch**: `002-natural-snow-shape` | **Date**: 2026-12-10 | **Spec**: [spec.md](file:///E:/personal/PROJECTS/SnowScreen/specs/002-natural-snow-shape/spec.md)  
**Input**: Feature specification from `/specs/002-natural-snow-shape/spec.md`

## Summary

Tích hợp hiệu ứng tuyết rơi tự nhiên từ [SNOW_EFFECT_KOTLIN_GUIDE.md](file:///E:/personal/PROJECTS/SnowScreen/neweffect/SNOW_EFFECT_KOTLIN_GUIDE.md) vào thẻ **Snowflake Shapes** dưới dạng hai tùy chọn miễn phí hoạt động độc lập và kết hợp được với 8 hình dáng pha lê hiện có:
1. **Natural Snowfall**: Tuyết hữu cơ viền mềm (8 biến thể tự sinh bằng sóng sin hài + mipmap), mô phỏng đa tầng chiều sâu với trường xoáy Perlin 3D Curl, rung lắc vi mô và sóng gió giật.
2. **Foreground Bokeh**: Lớp vòng sáng mờ kiểu ống kính rơi nhanh ở tiền cảnh (`~2.2x`) tạo chiều sâu không gian.

Giải pháp giữ nguyên kiến trúc một `SnowView` duy nhất trong `SnowService` (bổ sung `FLAG_HARDWARE_ACCELERATED` để kích hoạt batch rendering `Canvas.drawVertices` trên Android 10+), dùng `SnowConfigMapper` để ánh xạ đồng bộ `WeatherMode`, thanh chỉnh `Configuration`, `Tilt Sensor Wind` và `Random Wind Gusts` sang hai `SnowEngine` với nội suy mượt mà.

## Technical Context

**Language/Version**: Kotlin `2.2.10` (JVM target 11)  
**Primary Dependencies**: AndroidX Core KTX, Jetpack Compose Material 3 (`composeBom 2026.02.01`), Android SDK (`android.graphics.Bitmap`, `Canvas`, `BitmapShader`, `Choreographer`, `WindowManager`), JUnit 4 (`4.13.2`)  
**Storage**: `SharedPreferences` (`"snow_settings"` qua `SnowPreferences`)  
**Testing**: JUnit 4 unit tests (`./gradlew testDebugUnitTest`) + Android Instrumentation / manual emulator validation (`./gradlew assembleDebug`)  
**Target Platform**: Android (`minSdk = 24`, `targetSdk = 37`, `compileSdk = 37`); GPU `Canvas.drawVertices` trên API 29+, `Canvas.drawBitmap` fallback trên API 24–28  
**Project Type**: Android single-module mobile application (`:app`)  
**Performance Goals**: Duy trì chuyển động mượt mà ở nhịp màn hình (60+ fps), không tạo rác bộ nhớ (GC) trong vòng lặp frame nhờ Structure-of-Arrays (`FloatArray`), giới hạn tối đa `1500` hạt/engine, atlas bitmap gọn nhẹ (< 500 KB RAM)  
**Constraints**: Không cản trở thao tác chạm (`FLAG_NOT_TOUCHABLE` / `FLAG_NOT_FOCUSABLE`), tuân thủ vòng đời tắt/bật màn hình & màn hình khóa của `SnowService`, không thêm thư viện ngoài, giữ tương thích ngược cho người dùng đang nâng cấp  
**Scale/Scope**: 1 module Android (`app`), mở rộng UI (`MainActivity.kt`), model/persistence (`SnowSettings.kt`, `SnowPreferences.kt`), service/rendering (`SnowService.kt`, `SnowView.kt` + 4 thành phần engine/noise/atlas/mapper mới) và bộ unit tests cho phần logic thuần túy

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

- `.specify/memory/constitution.md` hiện chỉ chứa mẫu placeholder chưa định nghĩa nguyên tắc riêng cho dự án.
- Áp dụng các cổng kiểm soát chuẩn của dự án để đảm bảo chất lượng thiết kế:
  - **Zero Regression Gate**: Không phá vỡ 8 hình dáng cũ, hệ thống Pro/Ads, hay cơ chế sửa lỗi overlay (`001-fix-overlay-bugs`: screen off/on, lockscreen, touch pass-through). -> **PASS**
  - **Simplicity & Modularity Gate**: Tách riêng phần toán học/mô phỏng thuần túy (`PerlinNoise`, `SnowEngine`, `SnowConfigMapper`) khỏi Android `View`/`Bitmap` để dễ kiểm thử đơn vị mà không cần thêm layer phức tạp dư thừa. -> **PASS**
  - **Testability Gate**: Toàn bộ công thức ánh xạ thông số, Perlin curl gradient và bước mô phỏng hạt phải có unit test chạy trực tiếp trên JVM. -> **PASS**

*Post-Phase 1 Re-check*: Thiết kế trong `data-model.md` và `contracts/ui-service-contract.md` giữ nguyên một `SnowView`, không thêm service hay dependency ngoài, tách rạch ròi `SnowConfigMapper` và `SnowEngine` để unit test trực tiếp -> **PASS**.

## Project Structure

### Documentation (this feature)

```text
specs/002-natural-snow-shape/
├── plan.md                              # File này
├── research.md                          # Quyết định kỹ thuật & công thức ánh xạ
├── data-model.md                        # Mở rộng SnowSettings, SnowPreferences, SnowEngine, SnowAtlas
├── quickstart.md                        # Hướng dẫn build, test và nghiệm thu E2E
├── contracts/
│   └── ui-service-contract.md           # Hợp đồng UI, Intent Extras & SnowConfigMapper
└── tasks.md                             # Tạo ở bước /speckit-tasks
```

### Source Code (repository root)

```text
app/src/
├── main/java/com/example/snowscreen/
│   ├── MainActivity.kt                  # Thêm 2 ShapeToggleRow (8, 9), preview icon, allDisabled & Intent extras
│   ├── model/
│   │   ├── SnowSettings.kt              # Thêm enableNaturalSnow, enableBokeh
│   │   └── SnowPreferences.kt           # Lưu/khôi phục shape_natural_snow, shape_bokeh
│   └── service/
│       ├── SnowService.kt               # Thêm EXTRA_NATURAL_SNOW, EXTRA_BOKEH, EXTRA_WEATHER_MODE, FLAG_HARDWARE_ACCELERATED
│       ├── SnowView.kt                  # Kết hợp vẽ classic (khi bật) + mainRenderer/fgRenderer (lazy init + recycle)
│       └── snow/                        # Package nội bộ cho hiệu ứng tuyết tự nhiên
│           ├── PerlinNoise.kt           # Perlin 2D & 3D analytical curl gradient
│           ├── SnowAtlas.kt             # Procedural bitmap atlas + mipmap generator (Main & Bokeh)
│           ├── SnowEngine.kt            # Structure-of-Arrays physics simulation (curl, gusts, depth, flutter)
│           ├── SnowLayerRenderer.kt     # Hardware drawVertices / fallback drawBitmap renderer
│           └── SnowConfigMapper.kt      # Pure mapper từ (SnowSettings, tiltWind) -> Classic/Main/Bokeh configs
└── test/java/com/example/snowscreen/
    └── service/snow/
        ├── PerlinNoiseTest.kt           # Kiểm tra giới hạn giá trị và tính ổn định gradient
        ├── SnowConfigMapperTest.kt      # Kiểm tra ánh xạ presets, sliders, tilt, gusts & density balancing
        └── SnowEngineTest.kt            # Kiểm tra spawn/resize/step/prune và giới hạn hạt
```

**Structure Decision**: Giữ nguyên cấu trúc single-module Android (`app/src/main/java/com/example/snowscreen/...`, chú ý package khai báo thực tế trong các file là `com.hoangbinhan.snowscreen.*` dù thư mục trên đĩa đang là `com/example/snowscreen/`). Các lớp mới đặt gọn trong `service/snow/` với package `com.hoangbinhan.snowscreen.service.snow` để đồng bộ với `SnowService` và `SnowView`.

## Complexity Tracking

Không có vi phạm Constitution Check nào cần giải trình.
