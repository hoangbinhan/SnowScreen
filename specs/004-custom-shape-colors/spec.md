# Feature Specification: Tùy chỉnh màu sắc cho từng Snowflake Shape

**Feature Branch**: `004-custom-shape-colors`

**Created**: 2026-12-11

**Status**: Draft

**Input**: User description: "Tôi muốn thêm tính năng có thể custom màu cho từng "Snowflake Shapes""

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Tùy chỉnh màu riêng cho từng hình dáng bông tuyết (Priority: P1)

Người dùng mở thẻ **Snowflake Shapes** trên màn hình cài đặt chính và thấy mỗi hình dáng bông tuyết (tổng cộng 9 hình dáng: Natural Snowfall, Stellar Dendrite, Hexagonal Plate, 8-Point Crystal Star, Fluffy Cluster, Diamond Tip Crystal, 12-Point Radiant Star, Cross Ice Crystal và Soft Snow Dust) đều hiển thị màu sắc hiện tại của riêng nó. Người dùng chạm vào chỉ báo màu của một hình dáng bất kỳ để chọn màu mới, thấy hình xem trước của hình dáng đó đổi màu tương ứng ngay trên danh sách, và khi hiệu ứng tuyết chạy trên màn hình, chỉ các bông tuyết thuộc hình dáng đó rơi xuống với màu mới đã chọn.

**Why this priority**: Đây là giá trị cốt lõi của tính năng: cho phép người dùng cá nhân hóa màu sắc độc lập cho từng loại bông tuyết để tạo nên các hiệu ứng thẩm mỹ đa dạng (như tuyết trắng kết hợp sao vàng, tuyết pastel nhiều màu, hoặc tông màu theo mùa lễ hội).

**Independent Test**: Chọn một hình dáng đang bật, đổi màu cho hình dáng đó sang một màu khác trắng (ví dụ xanh băng hoặc vàng), khởi động lớp phủ tuyết và xác nhận trên màn hình chỉ hình dáng đó mang màu mới trong khi các hình dáng khác vẫn giữ màu riêng của chúng.

**Acceptance Scenarios**:

1. **Given** người dùng đang ở thẻ "Snowflake Shapes", **When** quan sát danh sách 9 hình dáng bông tuyết, **Then** mỗi dòng hình dáng hiển thị màu sắc hiện hành của riêng hình dáng đó (mặc định là trắng tuyết) cùng biểu tượng xem trước thể hiện đúng màu đang chọn.
2. **Given** người dùng chạm vào tùy chọn đổi màu của một hình dáng cụ thể, **When** chọn một màu mới và xác nhận, **Then** chỉ báo màu và biểu tượng xem trước của riêng hình dáng đó cập nhật ngay sang màu mới mà không làm thay đổi màu của 8 hình dáng còn lại.
3. **Given** các hình dáng khác nhau được gán các màu khác nhau và người dùng bật nhiều hình dáng cùng lúc, **When** hiệu ứng tuyết chạy trên màn hình, **Then** từng bông tuyết hiển thị đúng màu đã cấu hình cho hình dáng của nó và vẫn giữ nguyên độ trong suốt, hiệu ứng mờ và chuyển động tự nhiên.
4. **Given** lớp phủ tuyết đang chạy trên màn hình, **When** người dùng thay đổi màu của một hình dáng đang bật, **Then** màu sắc của hình dáng đó trên lớp phủ được cập nhật tức thì mà không cần tắt rồi bật lại hiệu ứng.

---

### User Story 2 - Lưu giữ cấu hình màu và tương tác mượt mà với trạng thái bật/tắt (Priority: P2)

Người dùng có thể thoải mái bật hoặc tắt từng hình dáng bông tuyết, đóng ứng dụng và mở lại sau đó, hoặc sử dụng nút bật/tắt nhanh từ bảng cài đặt nhanh của hệ thống mà toàn bộ màu sắc đã tùy chỉnh cho từng hình dáng vẫn được giữ nguyên. Nếu người dùng muốn quay về màu trắng nguyên bản cho một hình dáng hoặc toàn bộ danh sách, họ có thể khôi phục nhanh chóng.

**Why this priority**: Người dùng bỏ công phối màu cho từng hình dáng sẽ kỳ vọng lựa chọn của họ được ghi nhớ lâu dài và không bị mất khi tắt/bật hình dáng hay khởi động lại ứng dụng, đồng thời cần lối thoát nhanh để đưa mọi thứ về mặc định ban đầu.

**Independent Test**: Đổi màu cho 2–3 hình dáng khác nhau, tắt một hình dáng rồi bật lại, đóng hoàn toàn ứng dụng và mở lại, sau đó kiểm tra danh sách hình dáng và lớp phủ tuyết để xác nhận các màu đã chọn vẫn còn nguyên; thực hiện thao tác đặt lại mặc định và xác nhận màu trở về trắng ban đầu.

**Acceptance Scenarios**:

1. **Given** người dùng đã đổi màu cho một hình dáng và sau đó tắt công tắc của hình dáng đó, **When** người dùng bật lại công tắc đó sau này, **Then** màu tùy chỉnh trước đó của hình dáng vẫn được giữ nguyên.
2. **Given** người dùng đã tùy chỉnh màu cho một hoặc nhiều hình dáng, **When** người dùng đóng ứng dụng hoặc khởi động lại thiết bị rồi bật lại hiệu ứng tuyết, **Then** toàn bộ màu sắc của từng hình dáng được khôi phục chính xác như lần cài đặt cuối cùng.
3. **Given** người dùng đã tùy chỉnh màu khác nhau cho nhiều hình dáng, **When** người dùng chọn thao tác khôi phục màu mặc định, **Then** màu sắc được đưa về trắng tuyết nguyên bản theo phạm vi thao tác (từng hình dáng hoặc tất cả hình dáng).

---

### User Story 3 - Phối màu nhanh và phân quyền gói Pro (Priority: P3)

Người dùng đã mở khóa Pro có thể nhanh chóng áp dụng một màu cho toàn bộ 9 hình dáng khi muốn đổi tông màu tổng thể. Người dùng chưa mua Pro vẫn bật/tắt cả 9 hình dáng với màu trắng tuyết mặc định như trước, và khi chạm vào tùy chọn đổi màu hình dáng sẽ được dẫn tới hộp thoại nâng cấp Pro (chỉ mở khóa qua mua gói Pro, không hỗ trợ xem quảng cáo thưởng để dùng thử).

**Why this priority**: Giúp việc tùy chỉnh cho 9 hình dáng không bị mất thời gian khi người dùng Pro muốn đổi tông màu đồng loạt, đồng thời biến tùy chỉnh màu hình dáng thành quyền lợi rõ ràng cho gói Pro.

**Independent Test**: Kiểm tra trên hai trạng thái tài khoản: (1) người dùng Pro chọn một màu rồi nhấn áp dụng cho tất cả để xác nhận cả 9 hình dáng đổi màu đồng bộ; (2) người dùng chưa mua Pro chạm vào tùy chọn màu của một hình dáng để xác nhận hộp thoại nâng cấp Pro (không có nút xem quảng cáo) xuất hiện và màu mặc định không đổi.

**Acceptance Scenarios**:

1. **Given** người dùng đã mua Pro đang mở bộ chọn màu cho một hình dáng, **When** người dùng chọn tùy chọn áp dụng màu này cho tất cả hình dáng, **Then** cả 9 hình dáng đều được cập nhật sang màu đó và lớp phủ hiển thị đồng bộ.
2. **Given** người dùng chưa mua Pro đang ở thẻ "Snowflake Shapes", **When** người dùng chạm vào chỉ báo màu của một hình dáng, **Then** hệ thống hiển thị hộp thoại nâng cấp Pro (chỉ hỗ trợ mua Pro, không có tùy chọn xem quảng cáo thưởng) và không cho phép đổi màu.
3. **Given** người dùng chưa mua Pro, **When** lớp phủ tuyết chạy, **Then** mọi hình dáng đang bật hiển thị bằng màu trắng tuyết mặc định.

---

### Edge Cases

- Người dùng chọn màu rất tối (gần đen) hoặc có độ bão hòa cao: bông tuyết vẫn hiển thị theo màu đã chọn, không bị biến mất hoàn toàn trên nền tối thông thường và giữ được đường nét nhận diện của hình dáng trên thẻ xem trước.
- Người dùng mở chọn màu cho một hình dáng đang ở trạng thái tắt (disabled): người dùng vẫn có thể xem trước hoặc thiết lập sẵn màu (hoặc hệ thống thông báo rõ), và màu đó không làm hình dáng tự động bật nếu người dùng chưa gạt công tắc; khi bật lên thì dùng ngay màu vừa đặt.
- Người dùng chuyển đổi giữa các **Weather Presets** (Gentle, Blizzard, Magical): việc đổi preset thời tiết chỉ thay đổi mật độ, tốc độ, kích thước và gió như hiện tại, không ghi đè hoặc làm mất màu tùy chỉnh của từng hình dáng mà người dùng đã chọn.
- Hình dáng **Natural Snowfall** (bao gồm cả hạt tuyết hữu cơ và vòng sáng bokeh tiền cảnh): khi người dùng đổi màu cho Natural Snowfall, cả hai thành phần thuộc hình dáng này thay đổi theo cùng màu đã chọn để giữ sự đồng nhất về mặt thị giác.
- Người dùng nhấn hủy hoặc đóng hộp thoại chọn màu mà không xác nhận: màu sắc cũ của hình dáng được giữ nguyên, không tạo thay đổi ngoài ý muốn trên lớp phủ.
- Người dùng nhập mã màu HEX không hợp lệ (sai độ dài hoặc ký tự ngoài hệ thập lục phân): hệ thống không áp dụng giá trị lỗi, giữ màu hợp lệ gần nhất và hiển thị trạng thái báo lỗi rõ ràng để người dùng chỉnh lại.
- Người dùng chưa mở khóa Pro chạm vào tùy chọn đổi màu của hình dáng: hộp thoại nâng cấp Pro được mở (chỉ có lựa chọn mua Pro, không có lựa chọn xem quảng cáo thưởng) và màu của hình dáng vẫn giữ nguyên trắng mặc định.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Hệ thống PHẢI cho phép tùy chỉnh màu sắc độc lập cho từng hình dáng trong danh sách **Snowflake Shapes** (cả 9 hình dáng hiện có: Natural Snowfall, Stellar Dendrite, Hexagonal Plate, 8-Point Crystal Star, Fluffy Cluster, Diamond Tip Crystal, 12-Point Radiant Star, Cross Ice Crystal, Soft Snow Dust).
- **FR-002**: Mỗi mục hình dáng trong thẻ **Snowflake Shapes** PHẢI hiển thị trực quan màu sắc hiện đang gán cho hình dáng đó (bao gồm cả trên biểu tượng xem trước của hình dáng và điểm chạm mở bộ chọn màu), với màu mặc định ban đầu là trắng tuyết cho tất cả hình dáng.
- **FR-003**: Hệ thống PHẢI cung cấp giao diện chọn màu bao gồm cả bảng màu gợi ý có sẵn lẫn bộ chọn màu tự do (dải chọn màu trực quan và ô nhập mã màu HEX), kèm khung xem trước màu đang chọn trước khi người dùng xác nhận áp dụng.
- **FR-004**: Khi người dùng xác nhận màu mới cho một hình dáng, hình dáng đó trên lớp phủ tuyết PHẢI hiển thị đúng màu mới ngay lập tức (nếu lớp phủ đang chạy và hình dáng đang bật) mà không ảnh hưởng tới màu của các hình dáng khác.
- **FR-005**: Hệ thống PHẢI lưu trữ bền vững màu sắc đã chọn cho từng hình dáng qua các lần tắt/bật hình dáng, dừng/khởi động hiệu ứng, đóng/mở ứng dụng, và bật/tắt từ lối tắt hệ thống.
- **FR-006**: Khi người dùng chuyển đổi các chế độ thời tiết có sẵn (**Weather Presets**: Gentle, Blizzard, Magical), hệ thống PHẢI giữ nguyên màu sắc tùy chỉnh của từng hình dáng.
- **FR-007**: Hệ thống PHẢI hỗ trợ người dùng khôi phục màu mặc định (trắng tuyết) cho từng hình dáng hoặc toàn bộ các hình dáng một cách dễ dàng.
- **FR-008**: Hệ thống PHẢI hỗ trợ tùy chọn áp dụng nhanh một màu cho toàn bộ 9 hình dáng khi người dùng muốn phối màu đồng bộ.
- **FR-009**: Tính năng tùy chỉnh màu cho từng hình dáng PHẢI chỉ dành riêng cho người dùng đã mua Pro (không mở khóa tạm thời qua quảng cáo thưởng); người dùng chưa mua Pro vẫn sử dụng tất cả hình dáng với màu trắng tuyết mặc định và khi chạm vào tùy chọn tùy chỉnh màu sẽ thấy hộp thoại nâng cấp Pro.
- **FR-010**: Giao diện tùy chỉnh màu, thông báo lỗi nhập mã HEX và các nhãn văn bản liên quan PHẢI được bản địa hóa đầy đủ theo các ngôn ngữ mà ứng dụng đang hỗ trợ.
- **FR-011**: Khi người dùng nhập mã màu HEX sai định dạng trong bộ chọn màu tự do, hệ thống PHẢI thông báo rõ ràng và ngăn việc áp dụng giá trị không hợp lệ.

### Key Entities *(include if feature involves data)*

- **Shape Color Assignment (Cấu hình màu theo hình dáng)**: Tập hợp giá trị màu sắc gắn với từng trong số 9 định danh hình dáng bông tuyết, có giá trị mặc định là trắng tuyết và được lưu giữ độc lập với trạng thái bật/tắt của từng hình dáng.
- **Color Option / Palette Entry (Lựa chọn màu)**: Đại diện cho một màu sắc mà người dùng có thể chọn (màu gợi ý hoặc màu tự chọn), bao gồm giá trị màu và nhãn mô tả phục vụ khả năng tiếp cận.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Người dùng có thể thay đổi màu cho một hình dáng bông tuyết và nhìn thấy kết quả cập nhật trên xem trước lẫn màn hình tuyết trong vòng tối đa 3 thao tác chạm và dưới 5 giây.
- **SC-002**: 100% các hình dáng đang bật (từ 1 đến toàn bộ 9 hình dáng cùng lúc với các màu khác nhau) hiển thị chính xác màu đã gán trên lớp phủ mà không bị lẫn màu giữa các loại hình dáng.
- **SC-003**: 100% cấu hình màu của cả 9 hình dáng được giữ nguyên sau khi tắt/bật công tắc hình dáng, thay đổi Weather Preset, hoặc đóng và mở lại ứng dụng.
- **SC-004**: Việc hiển thị các hình dáng với nhiều màu khác nhau vẫn duy trì chuyển động tuyết mượt mà tương đương trạng thái mặc định trên thiết bị phổ thông mà không gây giật khựng nhận thấy được.

## Assumptions

- Mỗi hình dáng bông tuyết chỉ nhận một màu đồng nhất tại một thời điểm (không phải chế độ tự đổi màu cầu vồng ngẫu nhiên cho từng hạt trong cùng một loại hình dáng), trừ phi người dùng yêu cầu mở rộng sau.
- Đối với **Natural Snowfall**, màu tùy chỉnh áp dụng thống nhất cho cả các hạt tuyết hữu cơ và lớp bokeh tiền cảnh đi kèm để giữ sự hài hòa thị giác.
- Hiệu ứng ánh sáng, độ mờ (alpha) và phân tầng xa gần vốn có của từng hình dáng vẫn được bảo toàn khi áp dụng màu tùy chỉnh, chỉ thay đổi sắc thái màu hiển thị.
- Màu sắc trên biểu tượng xem trước trong thẻ **Snowflake Shapes** phản ánh trực tiếp màu hiện hành của từng hình dáng (kể cả khi hình dáng đang tắt, có thể giảm độ nổi bật tương ứng với trạng thái tắt).
