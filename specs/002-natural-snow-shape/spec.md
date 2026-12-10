# Feature Specification: Thêm hiệu ứng tuyết tự nhiên vào Snowflake Shapes

**Feature Branch**: `002-natural-snow-shape`

**Created**: 2026-12-10

**Status**: Draft

**Input**: User description: "đọc file @[neweffect/SNOW_EFFECT_KOTLIN_GUIDE.md] tôi muốn thêm effect này vào trong \"snowflake shapes\""

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Bật Tuyết Tự Nhiên và Bokeh Tiền Cảnh từ Snowflake Shapes (Priority: P1)

Người dùng mở ứng dụng, kéo tới thẻ "Snowflake Shapes" và thấy hai lựa chọn mới bên cạnh các hình dáng hiện có: **Natural Snowfall** (hạt tuyết hữu cơ viền mềm với chuyển động xoáy tự nhiên) và **Foreground Bokeh** (lớp vòng sáng tuyết mờ tiền cảnh tạo chiều sâu ống kính). Người dùng có thể bật một hoặc cả hai lựa chọn này và khởi động lớp phủ để thấy hiệu ứng tuyết chân thực trên toàn màn hình.

**Why this priority**: Đây là giá trị cốt lõi người dùng yêu cầu: tiếp cận ngay hiệu ứng tuyết mới từ mục "Snowflake Shapes" với sự linh hoạt cao (dùng trọn vẹn cả hiệu ứng, chỉ dùng tuyết tự nhiên không bị vòng mờ che nội dung, hoặc kết hợp bokeh với các hình dáng pha lê cũ).

**Independent Test**: Mở ứng dụng, bật "Natural Snowfall" và/hoặc "Foreground Bokeh" trong "Snowflake Shapes", nhấn bắt đầu hiệu ứng tuyết và quan sát lớp phủ hiển thị đúng các lớp hạt tương ứng.

**Acceptance Scenarios**:

1. **Given** người dùng đang ở màn hình cài đặt chính, **When** cuộn tới thẻ "Snowflake Shapes", **Then** người dùng nhìn thấy hai tùy chọn mới là "Natural Snowfall" và "Foreground Bokeh" kèm biểu tượng xem trước, tiêu đề và mô tả ngắn đồng bộ với 8 tùy chọn hình dáng hiện có.
2. **Given** tùy chọn "Natural Snowfall" đang bật và lớp phủ đang chạy, **When** người dùng quan sát màn hình, **Then** màn hình hiển thị các hạt tuyết trắng viền mềm có hình dáng hữu cơ biến thiên tự nhiên (nhiều biến thể khác nhau) phân bổ qua nhiều tầng xa gần.
3. **Given** tùy chọn "Foreground Bokeh" đang bật và lớp phủ đang chạy, **When** người dùng quan sát màn hình, **Then** xuất hiện các hạt bokeh tròn mờ kích thước lớn hơn rơi nhanh hơn ở lớp tiền cảnh với độ trong suốt dịu mắt, tạo cảm giác chiều sâu ống kính.
4. **Given** lớp phủ tuyết đang chạy, **When** người dùng bật hoặc tắt "Natural Snowfall" hoặc "Foreground Bokeh", **Then** lớp phủ trên màn hình cập nhật tức thì mà không cần dừng hay khởi động lại dịch vụ.

---

### User Story 2 - Trải nghiệm chuyển động xoáy, gió giật và kết hợp mượt mà với hình dáng cũ (Priority: P2)

Khi "Natural Snowfall" hoặc "Foreground Bokeh" hoạt động, người dùng cảm nhận tuyết rơi sống động nhờ luồng bay cuộn xoáy tự nhiên, các đợt gió giật ngang màn hình và sự phân tầng chiều sâu. Người dùng cũng có thể kết hợp đồng thời các tùy chọn mới với 8 hình dáng bông tuyết pha lê có sẵn hoặc tắt toàn bộ hình dáng cũ để chỉ dùng hiệu ứng tự nhiên mới.

**Why this priority**: Chuyển động xoáy tự nhiên, gió giật và khả năng kết hợp tự do trong "Snowflake Shapes" mang lại trải nghiệm thẩm mỹ trọn vẹn và không làm mất thói quen tùy biến hiện có của người dùng.

**Independent Test**: Bật "Natural Snowfall" + "Foreground Bokeh" (thử cả khi bật kèm hình dáng cũ và khi tắt hết hình dáng cũ), quan sát trong 30 giây để xác nhận sự khác biệt giữa các tầng chiều sâu, chuyển động xoáy, gió giật và tính hài hòa khi trộn lớp.

**Acceptance Scenarios**:

1. **Given** "Natural Snowfall" đang chạy, **When** quan sát trong điều kiện bình thường, **Then** các hạt ở tầng gần to hơn, rõ nét hơn, rơi nhanh hơn và chịu gió mạnh hơn các hạt ở tầng xa; các hạt bay lượn mềm mại theo luồng xoáy không khí và không bị tụm lại một chỗ.
2. **Given** "Natural Snowfall" và/hoặc "Foreground Bokeh" được bật cùng với một số hình dáng cũ (như Stellar Dendrite), **When** lớp phủ chạy, **Then** cả hình dáng pha lê cũ lẫn tuyết tự nhiên / bokeh mới đều hiển thị đồng thời hài hòa trên màn hình.
3. **Given** người dùng tắt cả 8 hình dáng cũ và chỉ bật "Natural Snowfall" cùng "Foreground Bokeh", **When** lớp phủ chạy, **Then** màn hình chỉ hiển thị trọn vẹn hiệu ứng tuyết tự nhiên đa tầng kèm bokeh tiền cảnh.

---

### User Story 3 - Điều khiển đồng bộ bằng Preset, Thanh chỉnh và Lưu trạng thái (Priority: P3)

Người dùng sử dụng các nút Weather Presets (Gentle, Blizzard, Magical), Physics & Smart Toggles (Tilt Sensor Wind, Random Wind Gusts) và các thanh chỉnh Configuration (mật độ, tốc độ, kích thước, gió) để điều chỉnh hiệu ứng tuyết mới theo thời gian thực. Mọi lựa chọn bật/tắt trong "Snowflake Shapes" đều được lưu lại giữa các phiên mở ứng dụng.

**Why this priority**: Sử dụng chung hệ thống điều khiển sẵn có giúp người dùng không bị rối bởi hai bộ thanh chỉnh trùng lặp, mọi nút bấm trên màn hình đều có tác dụng nhất quán trên cả hiệu ứng mới và cũ.

**Independent Test**: Bật "Natural Snowfall" và "Foreground Bokeh", chuyển đổi giữa các Weather Presets, thay đổi thanh trượt và bật/tắt gió giật/nghiêng máy để kiểm tra hiệu ứng phản hồi tức thì; sau đó đóng hẳn ứng dụng và mở lại để xác nhận trạng thái được lưu.

**Acceptance Scenarios**:

1. **Given** hiệu ứng mới đang chạy, **When** người dùng chọn các Weather Presets (Gentle, Blizzard, Magical) hoặc điều chỉnh các thanh mật độ, tốc độ, kích thước, gió, **Then** hiệu ứng tuyết tự nhiên và bokeh tiền cảnh chuyển tiếp mượt mà sang thông số mới (mật độ, tốc độ rơi, kích thước, gió, độ xoáy và gió giật tương ứng).
2. **Given** hiệu ứng mới đang chạy, **When** người dùng bật/tắt "Random Wind Gusts" hoặc "Tilt Sensor Wind", **Then** gió giật theo đợt hoặc độ nghiêng thiết bị tác động trực tiếp lên hướng bay và nhịp nâng nhẹ của tuyết tự nhiên và bokeh.
3. **Given** người dùng đã bật "Natural Snowfall" và/hoặc "Foreground Bokeh", **When** đóng hoàn toàn ứng dụng và mở lại, **Then** trạng thái đã chọn vẫn được khôi phục chính xác.

---

### Edge Cases

- Điều gì xảy ra nếu người dùng tắt toàn bộ tất cả các lựa chọn trong "Snowflake Shapes" (cả 8 hình dáng cũ lẫn 2 lựa chọn mới)? Hệ thống xử lý an toàn, không lỗi hay treo ứng dụng và giữ hành vi dự phòng nhất quán với cơ chế hiện tại của ứng dụng.
- Điều gì xảy ra khi người dùng xoay ngang/dọc màn hình hoặc kích thước vùng hiển thị thay đổi khi hiệu ứng mới đang chạy? Các hạt tuyết và bokeh tự điều chỉnh vị trí và số lượng phù hợp theo kích thước màn hình mới mà không bị trống khung hình hay kẹt ngoài mép.
- Điều gì xảy ra khi chuyển đổi liên tục giữa các preset hoặc bật/tắt nhanh trong "Snowflake Shapes"? Các thông số tốc độ, gió, kích thước chuyển tiếp mượt mà, không gây giật khựng đột ngột.
- Điều gì xảy ra trên thiết bị có độ phân giải màn hình khác nhau hoặc thiết bị Android đời cũ hơn? Hạt tuyết giữ kích thước trực quan tương đương theo tỷ lệ màn hình và duy trì hiển thị ổn định trên các phiên bản hệ điều hành được ứng dụng hỗ trợ.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Hệ thống PHẢI bổ sung hai tùy chọn mới là **Natural Snowfall** và **Foreground Bokeh** vào bên trong thẻ "Snowflake Shapes" trên màn hình cấu hình chính, miễn phí cho mọi người dùng tương tự 8 tùy chọn hình dáng hiện có.
- **FR-002**: Khi **Natural Snowfall** được bật, hệ thống PHẢI hiển thị các hạt tuyết trắng với hình dáng hữu cơ viền mềm (nhiều biến thể tự nhiên khác nhau) và chuyển động vật lý đa tầng gồm: phân tầng chiều sâu (tầng gần to hơn, rõ hơn, rơi nhanh hơn, chịu gió mạnh hơn), luồng bay cuộn xoáy tự nhiên tránh tụm hạt, độ rung lắc nhẹ từng hạt và gió giật theo vùng kèm lực nâng nhẹ.
- **FR-003**: Khi **Foreground Bokeh** được bật, hệ thống PHẢI hiển thị lớp hạt bokeh tròn mờ tiền cảnh rơi nhanh hơn lớp tuyết chính (gấp khoảng hơn 2 lần tốc độ và độ chịu gió) với độ mờ mềm kiểu ống kính để tạo chiều sâu không gian.
- **FR-004**: Cả **Natural Snowfall** và **Foreground Bokeh** PHẢI hoạt động độc lập và có thể kết hợp đồng thời với bất kỳ tổ hợp nào của 8 hình dáng bông tuyết hiện có trong "Snowflake Shapes".
- **FR-005**: Khi bật hoặc tắt **Natural Snowfall** hay **Foreground Bokeh**, lớp phủ tuyết đang hoạt động PHẢI cập nhật ngay lập tức mà không cần người dùng dừng và khởi động lại hiệu ứng.
- **FR-006**: Hệ thống PHẢI ánh xạ trực tiếp và mượt mà các điều khiển hiện có của ứng dụng — gồm Weather Presets (`Gentle`, `Blizzard`, `Magical`), các thanh chỉnh cấu hình (mật độ, tốc độ rơi, kích thước, hướng/độ mạnh gió) và các nút vật lý (`Tilt Sensor Wind`, `Random Wind Gusts`) — để điều khiển cường độ, tốc độ, kích thước, hướng gió, độ xoáy và gió giật của hiệu ứng mới với chuyển tiếp êm dịu.
- **FR-007**: Hệ thống PHẢI lưu trữ trạng thái bật/tắt của cả **Natural Snowfall** và **Foreground Bokeh** để khôi phục chính xác khi mở lại ứng dụng hoặc khi dịch vụ lớp phủ tự khởi động lại.
- **FR-008**: Hiệu ứng mới PHẢI tuân thủ giới hạn mật độ hạt hợp lý theo diện tích màn hình và giữ nguyên khả năng tương tác chạm xuyên qua lớp phủ tới mọi ứng dụng bên dưới.

### Key Entities *(include if feature involves data)*

- **Tùy chọn hình dáng mới (Natural Snowfall & Foreground Bokeh Toggles)**: Hai lựa chọn bổ sung trong "Snowflake Shapes", mỗi lựa chọn gồm trạng thái bật/tắt được lưu trữ, biểu tượng xem trước minh họa, tiêu đề và mô tả ngắn.
- **Cấu hình hiệu ứng tuyết tự nhiên (Natural Snow Configuration)**: Tập tham số được quy đổi từ các thiết lập hiện tại của người dùng (mật độ, tốc độ rơi, dải kích thước, số tầng chiều sâu, gió nền, gió giật, độ xoáy nhiễu loạn và độ rung lắc) cho cả lớp tuyết chính và lớp bokeh tiền cảnh.
- **Hạt tuyết tự nhiên & Hạt bokeh (Natural Snow & Bokeh Particles)**: Các phần tử hiển thị trên lớp phủ, mang thuộc tính tầng chiều sâu, biến thể hình dáng, kích thước, độ trong suốt, vị trí và vận tốc tức thời.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Người dùng có thể tìm thấy và bật/tắt "Natural Snowfall" hoặc "Foreground Bokeh" trong thẻ "Snowflake Shapes", và quan sát thay đổi xuất hiện trên lớp phủ trong vòng 2 giây.
- **SC-002**: Khi thay đổi Weather Presets hoặc kéo các thanh chỉnh tốc độ, kích thước, mật độ, gió, người dùng nhìn thấy hiệu ứng tuyết tự nhiên và bokeh chuyển tiếp mượt mà sang trạng thái mới trong vòng 2 giây mà không bị giật cục hay nhảy vị trí đột ngột.
- **SC-003**: 100% trạng thái bật/tắt của "Natural Snowfall" và "Foreground Bokeh" được bảo toàn sau khi đóng hoàn toàn ứng dụng và mở lại.
- **SC-004**: Lớp phủ vẫn duy trì chuyển động ổn định và cho phép người dùng chạm, cuộn, gõ phím bình thường trên mọi ứng dụng bên dưới trong suốt quá trình hiển thị hiệu ứng mới.

## Assumptions

- Hai lựa chọn mới mặc định ở trạng thái tắt khi người dùng mới nâng cấp từ phiên bản cũ để không tự ý thay đổi giao diện tuyết quen thuộc trước đó; người dùng có thể tự bật một hoặc cả hai trong "Snowflake Shapes".
- Các thiết lập chỉnh tay chi tiết trong thẻ "Configuration" tiếp tục tuân theo cơ chế mở khóa Pro hiện tại của ứng dụng, trong khi 2 nút bật/tắt trong "Snowflake Shapes", Weather Presets và Physics Toggles miễn phí cho tất cả người dùng.
- Các hạt tuyết tự nhiên và bokeh sử dụng sắc trắng tự nhiên với độ trong suốt theo tầng chiều sâu đúng tinh thần tài liệu hướng dẫn.
- Vòng đời lớp phủ khi tắt/bật màn hình hoặc hiển thị trên màn hình khóa tiếp tục hoạt động đồng bộ như phần còn lại của ứng dụng.
