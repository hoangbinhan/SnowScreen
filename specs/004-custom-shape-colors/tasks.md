---

description: "Task list for implementing Custom Shape Colors in SnowScreen"
---

# Tasks: Tùy chỉnh màu sắc cho từng Snowflake Shape

**Input**: Design documents from `/specs/004-custom-shape-colors/`  
**Prerequisites**: [plan.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/plan.md), [spec.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/spec.md), [research.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/research.md), [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/data-model.md), [ui-service-contract.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/contracts/ui-service-contract.md)

**Tests**: Unit tests cho logic thuần Kotlin (`ShapeColorCodec`, `SnowSettings`) và kiểm tra build/nghiệm thu E2E được đặt ở pha hoàn thiện cuối cùng để xác minh toàn diện.

**Organization**: Các tác vụ được chia theo từng User Story (`US1`, `US2`, `US3`) để có thể triển khai và kiểm thử độc lập từng lát cắt giá trị.

## Format: `[ID] [P?] [Story?] Description with file path`

- **[P]**: Có thể thực hiện song song (khác tệp, không phụ thuộc tác vụ chưa xong cùng pha)
- **[Story]**: Gắn nhãn User Story tương ứng (`[US1]`, `[US2]`, `[US3]`)

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: Xác minh nền tảng build hiện tại và bổ sung chuỗi văn bản gốc tiếng Anh để các pha UI biên dịch sạch.

- [X] T001 Verify baseline unit tests and debug APK build pass via `.\gradlew.bat testDebugUnitTest assembleDebug` at repository root
- [X] T002 Add English base string resources for shape color picker, HEX validation error, reset/apply-all labels, accessibility descriptions, and Pro perk bullet in `app/src/main/res/values/strings.xml`

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Xây dựng mô hình màu thuần Kotlin, mở rộng `SnowSettings` cho 9 hình dáng và nối kênh truyền `Intent` sang `SnowService`.

**⚠️ CRITICAL**: Toàn bộ User Story (US1–US3) đều phụ thuộc các mô hình và kênh truyền này.

- [X] T003 [P] Create pure-Kotlin color utility `ShapeColorCodec` implementing `ShapeColorCodec.PRESET_COLORS`, `ShapeColorCodec.parseHex`, `ShapeColorCodec.formatHex`, `ShapeColorCodec.rgbToHsv`, and `ShapeColorCodec.hsvToRgb` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/data-model.md) in `app/src/main/java/com/example/snowscreen/model/ShapeColorCodec.kt`
- [X] T004 [P] Add `SnowShape` (`SnowShape.flakeType` `0..8`) and the 9 shape color fields (`SnowSettings.colorDendrite`, `SnowSettings.colorHexagon`, `SnowSettings.colorStar`, `SnowSettings.colorCluster`, `SnowSettings.colorDiamond`, `SnowSettings.colorStar12`, `SnowSettings.colorCross`, `SnowSettings.colorDust`, `SnowSettings.colorNaturalSnow`) with `DEFAULT_SHAPE_COLOR`, `colorForType`, `withShapeColor`, `withAllShapeColors`, and `hasCustomShapeColors` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/data-model.md) in `app/src/main/java/com/example/snowscreen/model/SnowSettings.kt`
- [X] T005 Define all 9 `EXTRA_COLOR_*` constants and parse them in `applyIntentExtras` per [ui-service-contract.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/contracts/ui-service-contract.md) in `app/src/main/java/com/example/snowscreen/service/SnowService.kt` (depends on T004)
- [X] T006 Write all 9 `EXTRA_COLOR_*` extras in `putSnowSettings` in `app/src/main/java/com/example/snowscreen/service/SnowIntents.kt` (depends on T005)

**Checkpoint**: Mô hình màu và hợp đồng truyền thông số giữa UI và `SnowService` đã sẵn sàng.

---

## Phase 3: User Story 1 - Tùy chỉnh màu riêng cho từng hình dáng bông tuyết (Priority: P1) 🎯 MVP

**Goal**: Cho phép chọn màu riêng cho bất kỳ hình dáng nào trong 9 hình dáng bông tuyết (bảng màu gợi ý, thanh Hue/SV, nhập HEX), cập nhật biểu tượng xem trước ngay lập tức và hiển thị đúng màu trên lớp phủ tuyết (kể cả cập nhật nóng khi tuyết đang rơi).

**Independent Test**: Bật ít nhất 2 hình dáng (ví dụ Stellar Dendrite và Natural Snowfall), mở chọn màu đổi mỗi hình dáng sang màu khác nhau (qua bảng màu và qua HEX/HSV), nhấn Start Snow và xác nhận mỗi hình dáng rơi đúng màu đã chọn; đổi màu khi tuyết đang chạy để xác nhận cập nhật tức thì.

### Implementation for User Story 1

- [X] T007 [P] [US1] Add `tintColor: Int` support to `SnowLayerRenderer.draw` using cached `LightingColorFilter` (null filter when `Color.WHITE`) for both `Canvas.drawVertices` and `Canvas.drawBitmap` paths in `app/src/main/java/com/example/snowscreen/service/snow/SnowLayerRenderer.kt`
- [X] T008 [US1] Apply per-flake `settings.colorForType(flake.flakeType)` to `paint` and `strokePaint` (assigning `color` before `alpha`, keeping cool-white stroke for `Color.WHITE`) and pass `settings.colorNaturalSnow` to `mainRenderer.draw` and `fgRenderer.draw` in `app/src/main/java/com/example/snowscreen/service/SnowView.kt` (depends on T004, T007)
- [X] T009 [P] [US1] Create `ShapeColorPickerDialog` composable with live `SnowflakePreviewIcon`, `ShapeColorCodec.PRESET_COLORS` grid, interactive Hue bar and Saturation-Value canvas picker, and `#RRGGBB` HEX `OutlinedTextField` using `ShapeColorCodec.parseHex` inline error validation that disables Apply when invalid in `app/src/main/java/com/example/snowscreen/ui/ShapeColorPickerDialog.kt` (depends on T002, T003)
- [X] T010 [US1] Update `SnowflakePreviewIcon` to accept a custom `color` (dimmed when unchecked) and update `ShapeToggleRow` with a contrast-bordered color swatch button and preview click trigger in `app/src/main/java/com/example/snowscreen/MainActivity.kt`
- [X] T011 [US1] Wire 9 shape color state holders, `currentSnowSettings()`, and `ShapeColorPickerDialog` single-shape apply with immediate `sendUpdate()` in `app/src/main/java/com/example/snowscreen/MainActivity.kt` (depends on T004, T006, T008, T009, T010)

**Checkpoint**: User Story 1 (MVP) hoạt động trọn vẹn — chọn màu riêng cho từng hình dáng và thấy kết quả tức thì trên xem trước lẫn lớp phủ.

---

## Phase 4: User Story 2 - Lưu giữ cấu hình màu và tương tác mượt mà với trạng thái bật/tắt (Priority: P2)

**Goal**: Bảo toàn toàn bộ màu của 9 hình dáng qua tắt/bật công tắc hình dáng, chuyển đổi Weather Presets, đóng/mở ứng dụng và Quick Settings Tile; đồng thời hỗ trợ khôi phục màu trắng mặc định cho từng hình dáng hoặc cả danh sách.

**Independent Test**: Đổi màu 2–3 hình dáng, tắt rồi bật lại công tắc hình dáng, đổi qua lại các Weather Presets, đóng hoàn toàn app và bật tuyết lại từ app hoặc Quick Settings Tile để xác nhận màu vẫn còn; nhấn khôi phục mặc định để xác nhận màu trở về trắng `#FFFFFF`.

### Implementation for User Story 2

- [X] T012 [P] [US2] Persist and restore all 9 shape color keys (`color_dendrite` through `color_natural_snow`, defaulting to `SnowSettings.DEFAULT_SHAPE_COLOR`) in `load()` and `save()` per [data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/data-model.md) in `app/src/main/java/com/example/snowscreen/model/SnowPreferences.kt`
- [X] T013 [P] [US2] Add a "Reset to White" quick action inside `ShapeColorPickerDialog` that stages `#FFFFFF` and syncs HSV and HEX controls in `app/src/main/java/com/example/snowscreen/ui/ShapeColorPickerDialog.kt`
- [X] T014 [US2] Save shape color changes immediately to `SnowPreferences`, add a card-level "Reset colors" button in the Snowflake Shapes header when `hasCustomShapeColors()` is true, and ensure shape switches and `WeatherMode` presets preserve shape colors in `app/src/main/java/com/example/snowscreen/MainActivity.kt` (depends on T011, T012, T013)

**Checkpoint**: Màu tùy chỉnh bền vững qua mọi thao tác bật/tắt, preset thời tiết và khởi động lại ứng dụng/dịch vụ.

---

## Phase 5: User Story 3 - Phối màu nhanh và phân quyền gói Pro (Priority: P3)

**Goal**: Cho phép người dùng Pro áp dụng nhanh 1 màu cho toàn bộ 9 hình dáng; đảm bảo người dùng chưa mua Pro dùng miễn phí màu trắng mặc định và thấy hộp thoại nâng cấp Pro (chỉ mua Pro, không quảng cáo thưởng) khi chạm vào tùy chọn đổi màu.

**Independent Test**: (1) Trên trạng thái Pro, chọn màu và nhấn "Apply to all" để xác nhận cả 9 hình dáng đổi đồng bộ. (2) Trên trạng thái non-Pro, chạm vào chỉ báo màu để xác nhận `ProUnlockDialog` xuất hiện không có nút xem quảng cáo, và khi chạy tuyết qua nút Start hoặc Quick Settings Tile mọi hình dáng hiển thị màu trắng mặc định.

### Implementation for User Story 3

- [X] T015 [P] [US3] Add `onApplyAll: (Int) -> Unit` action button (disabled when HEX input is invalid) to `ShapeColorPickerDialog` in `app/src/main/java/com/example/snowscreen/ui/ShapeColorPickerDialog.kt`
- [X] T016 [P] [US3] Enforce Pro gating in `SnowService.withProGates()` by resetting all 9 `SnowSettings.color*` fields ([data-model.md](file:///E:/personal/PROJECTS/SnowScreen/specs/004-custom-shape-colors/data-model.md)) to `SnowSettings.DEFAULT_SHAPE_COLOR` when `!ProPreferences(this@SnowService).isProUnlocked` in `app/src/main/java/com/example/snowscreen/service/SnowService.kt`
- [X] T017 [P] [US3] Add the shape color customization feature bullet (`pro_feature_shape_colors`) to the Pro checklist in `app/src/main/java/com/example/snowscreen/ui/ProUnlockDialog.kt`
- [X] T018 [US3] Wire `onApplyAll` (via `withAllShapeColors`), enforce `isPro` preview fallback (`DEFAULT_SHAPE_COLOR`) and card Reset visibility, and open purchase-only `ProUnlockDialog` (`onWatchAdClick = null`, `origin = "shape_colors"`, `analytics.paywallViewed("shape_colors")`) via `showShapeColorProDialog` in `app/src/main/java/com/example/snowscreen/MainActivity.kt` (depends on T014, T015, T017)

**Checkpoint**: Cả 3 User Stories hoàn chỉnh và tuân thủ đầy đủ chính sách Pro của ứng dụng.

---

## Phase 6: Polish & Cross-Cutting Concerns

**Purpose**: Kiểm thử đơn vị phần logic màu, bản địa hóa đủ 6 ngôn ngữ còn lại và xác minh toàn bộ hệ thống theo `quickstart.md`.

- [X] T019 [P] Add unit tests for `ShapeColorCodec` (valid/invalid HEX parsing, uppercase formatting, HSV-RGB round-trip, opaque normalization) in `app/src/test/java/com/example/snowscreen/model/ShapeColorCodecTest.kt`
- [X] T020 [P] Add unit tests for `SnowSettings` color helpers (`colorForType`, `withShapeColor`, `withAllShapeColors`, `hasCustomShapeColors`) in `app/src/test/java/com/example/snowscreen/model/SnowSettingsTest.kt`
- [X] T021 [P] Translate shape color picker, error, reset, apply-all, and Pro feature strings into Vietnamese in `app/src/main/res/values-vi/strings.xml` (depends on T002)
- [X] T022 [P] Translate shape color picker, error, reset, apply-all, and Pro feature strings into Spanish in `app/src/main/res/values-es/strings.xml` (depends on T002)
- [X] T023 [P] Translate shape color picker, error, reset, apply-all, and Pro feature strings into Indonesian in `app/src/main/res/values-in/strings.xml` (depends on T002)
- [X] T024 [P] Translate shape color picker, error, reset, apply-all, and Pro feature strings into Japanese in `app/src/main/res/values-ja/strings.xml` (depends on T002)
- [X] T025 [P] Translate shape color picker, error, reset, apply-all, and Pro feature strings into Brazilian Portuguese in `app/src/main/res/values-pt-rBR/strings.xml` (depends on T002)
- [X] T026 [P] Translate shape color picker, error, reset, apply-all, and Pro feature strings into Russian in `app/src/main/res/values-ru/strings.xml` (depends on T002)
- [X] T027 Run `.\gradlew.bat testDebugUnitTest` and `.\gradlew.bat assembleDebug`, and execute end-to-end verification scenarios per `specs/004-custom-shape-colors/quickstart.md`

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (Phase 1)**: Không phụ thuộc — bắt đầu ngay (`T001` → `T002`).
- **Foundational (Phase 2)**: Phụ thuộc Phase 1 (`T002`) — CHẶN toàn bộ User Story cho đến khi hoàn tất `T003`–`T006`.
- **User Story 1 (Phase 3 - P1)**: Phụ thuộc Phase 2 (`T003`, `T004`, `T006`). Là lát cắt MVP hoàn chỉnh đầu tiên.
- **User Story 2 (Phase 4 - P2)**: Phụ thuộc `T011` (US1) để nối tiếp `MainActivity.kt` và `ShapeColorPickerDialog.kt`; `T012` (`SnowPreferences.kt`) có thể làm song song sớm hơn nếu muốn.
- **User Story 3 (Phase 5 - P3)**: Phụ thuộc `T014` (US2) tại `MainActivity.kt`; các phần độc lập (`T015`, `T016`, `T017`) chạy song song được.
- **Polish (Phase 6)**: Unit tests (`T019`, `T020`) có thể chạy ngay sau `T003`–`T004`; bản địa hóa (`T021`–`T026`) chạy song song ngay sau `T002`; `T027` chạy cuối cùng sau khi mọi pha hoàn tất.

### Parallel Opportunities

- **Phase 2**: `T003` (`ShapeColorCodec.kt`) và `T004` (`SnowSettings.kt`) chạy song song.
- **Phase 3 (US1)**: `T007` (`SnowLayerRenderer.kt`) và `T009` (`ShapeColorPickerDialog.kt`) chạy song song sau Phase 2.
- **Phase 4 (US2)**: `T012` (`SnowPreferences.kt`) và `T013` (`ShapeColorPickerDialog.kt`) chạy song song.
- **Phase 5 (US3)**: `T015` (`ShapeColorPickerDialog.kt`), `T016` (`SnowService.kt`), và `T017` (`ProUnlockDialog.kt`) chạy song song.
- **Phase 6 (Polish)**: `T019`, `T020`, và tất cả 6 tệp dịch `T021`–`T026` chạy song song hoàn toàn.

---

## Parallel Example: User Story 1

```text
# Sau khi xong Phase 2, có thể chạy song song:
- T007 [P] [US1]: LightingColorFilter trong SnowLayerRenderer.kt
- T009 [P] [US1]: Dialog Compose ShapeColorPickerDialog.kt

# Tiếp theo tuần tự:
- T008 [US1]: Cập nhật SnowView.kt (dùng T004, T007)
- T010 [US1] -> T011 [US1]: Cập nhật SnowflakePreviewIcon, ShapeToggleRow & nối state trong MainActivity.kt
```

---

## Implementation Strategy

### MVP First (User Story 1 Only)

1. Hoàn tất Phase 1 (`T001`–`T002`) và Phase 2 (`T003`–`T006`).
2. Hoàn tất Phase 3 (`T007`–`T011` — User Story 1).
3. **STOP and VALIDATE**: Chạy app debug, đổi màu riêng cho các hình dáng và kiểm tra trực tiếp trên lớp phủ tuyết.

### Incremental Delivery

1. Setup + Foundational → Nền tảng dữ liệu & IPC sẵn sàng.
2. Add User Story 1 → Kiểm thử độc lập MVP (tùy chỉnh màu từng hình dáng + hot update).
3. Add User Story 2 → Kiểm thử độc lập lưu trữ bền vững, preset thời tiết & khôi phục trắng.
4. Add User Story 3 → Kiểm thử độc lập Apply to All & phân quyền Pro (mua đứt).
5. Polish → Unit test JVM (`ShapeColorCodecTest`, `SnowSettingsTest`), dịch đủ 6 ngôn ngữ, chạy `testDebugUnitTest` + `assembleDebug` + E2E theo `quickstart.md`.
