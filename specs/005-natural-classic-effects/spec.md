# Feature Specification: Nâng cấp các hiệu ứng tuyết còn lại trở nên tự nhiên hơn

**Feature Branch**: `005-natural-classic-effects`

**Created**: 2026-12-11

**Status**: Draft

**Input**: User description: "Ngoài trừ effect \"Natrual Snowfall\" ra thì các effect còn lại trông nó khá là thô, cảm giác nó không có tự nhiên, natural lắm, nó giống như những hình vẽ hơn. Vì vậy hãy brainstorm có thể update các effect cho nó natural hơn được không? có thể tham khảo code của effect \"Natrual Snowfall\" để hiểu sâu thêm"

## Clarifications

### Session 2026-12-11

- Q: Khi người dùng bật nhiều hiệu ứng cùng lúc (hoặc bật kèm Natural Snowfall), tổng mật độ hạt trên màn hình nên phân bổ theo nguyên tắc nào? → A: Giữ tổng ngân sách hạt cân bằng theo thanh chỉnh Intensity và chia đều cho các hiệu ứng pha lê đang bật (cân bằng khoảng 50/50 khi chạy chung với Natural Snowfall).
- Q: Khi người dùng Pro chọn màu tùy chỉnh cho một trong 8 hiệu ứng mới, màu đó nên hiển thị hòa trộn như thế nào trên tinh thể và hào quang xung quanh? → A: Nhuộm màu đồng nhất theo độ sáng và độ trong suốt (tâm sáng rực cùng tông màu chọn, quầng mờ ngoài tan dần cùng màu đó).
- Q: Chuyển động xoay, độ nghiêng 3D và độ lấp lánh ánh sáng nên hoạt động thế nào giữa các hình tinh thể sắc cạnh với dạng cụm bông hay bụi tuyết? → A: Hỗ trợ cả 2 chế độ: chế độ 2D là mặc định và miễn phí cho mọi người dùng; hiệu ứng nghiêng/lật 3D là tính năng Pro có công tắc (switch) bật/tắt riêng (tính năng lấp lánh/nghiêng theo đặc trưng nhóm hình thái khi bật).
- Q: Công tắc bật/tắt hiệu ứng 3D nên đặt ở thẻ nào trên màn hình chính và mở khóa theo hình thức Pro nào? → A: Đặt trong thẻ Physics & Smart Toggles, chỉ mở khóa khi mua Pro một lần (không xem quảng cáo mở tạm).
- Q: Tiêu chí độ mượt khung hình và cách chuyển tiếp xuất hiện/biến mất ở mép màn hình nên đặt chuẩn như thế nào để vừa đẹp vừa tiết kiệm pin trên mọi máy? → A: Cân chỉnh tỷ lệ kích thước tự nhiên theo từng loại (bụi tuyết mịn nhỏ hơn tinh thể lớn), xuất hiện êm từ mép trên và chỉ tan mờ dịu ở sát mép dưới; duy trì 50–60 khung hình/giây trên thiết bị phổ thông Android 10+ và tự điều tiết tải an toàn trên thiết bị đời cũ.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Trải nghiệm hình ảnh và chuyển động tự nhiên cho 8 hiệu ứng còn lại (Priority: P1)

Người dùng mở ứng dụng, bật bất kỳ hiệu ứng nào trong 8 tùy chọn ngoài **Natural Snowfall** (Stellar Dendrite, Hexagonal Plate, 8-Point Crystal Star, Fluffy Cluster, Diamond Tip Crystal, 12-Point Radiant Star, Cross Ice Crystal, Soft Snow Dust) và khởi động lớp phủ tuyết. Thay vì nhìn thấy các hình vẽ nét cứng, đồng đều và bay theo quỹ đạo sin lặp đi lặp lại, người dùng quan sát thấy các hạt tuyết và tinh thể băng có viền mềm, độ trong suốt chuyển tiếp dịu mắt, biến thể tự nhiên và chuyển động rơi sống động hòa quyện tự nhiên lên màn hình.

**Why this priority**: Đây là mục tiêu cốt lõi giải quyết trực tiếp cảm giác "thô, giống hình vẽ" của 8 hiệu ứng hiện có để đạt chất lượng thẩm mỹ tương xứng với **Natural Snowfall**.

**Independent Test**: Tắt **Natural Snowfall**, bật lần lượt từng hiệu ứng trong 8 hiệu ứng còn lại, chạy lớp phủ trong 30 giây và kiểm tra hình dáng, độ mềm viền, biến thể hạt và chuyển động rơi đều tự nhiên, không còn cảm giác nét vẽ thô cứng.

**Acceptance Scenarios**:

1. **Given** người dùng bật bất kỳ hiệu ứng nào trong 8 tùy chọn ngoài **Natural Snowfall**, **When** khởi động lớp phủ tuyết, **Then** các bông tuyết và hạt tuyết hiển thị mềm mại, có chiều sâu ánh sáng/độ mờ tự nhiên và giữ được đặc trưng nhận diện riêng của từng loại thay vì trông như nét vẽ phẳng đơn điệu.
2. **Given** lớp phủ đang chạy với một trong 8 hiệu ứng trên, **When** quan sát chuyển động rơi theo thời gian, **Then** các hạt chuyển động theo luồng xoáy tự nhiên, gió giật theo đợt có lực nâng nhẹ, rung lắc vi mô và đồng bộ với hình ảnh mềm mại mới thay vì bay theo quỹ đạo sin lặp lại máy móc.
3. **Given** người dùng đang dùng chế độ mặc định (chưa bật hiệu ứng 3D), **When** bật bất kỳ hiệu ứng nào trong 8 hiệu ứng mới, **Then** hệ thống hiển thị chuyển động 2D mềm mại (xoay phẳng dịu với tinh thể, trôi êm với cụm bông/bụi tuyết) miễn phí cho mọi người dùng; **When** người dùng Pro bật công tắc hiệu ứng 3D, **Then** các tinh thể hiển thị thêm độ nghiêng/lật không gian 3D và ánh lấp lánh theo góc sáng.
4. **Given** người dùng bật riêng **Fluffy Cluster** hoặc **Soft Snow Dust**, **When** quan sát trên màn hình nền tối và sáng, **Then** cụm tuyết bông và bụi tuyết thể hiện cảm giác xốp mờ / hạt sương phát sáng mịn màng thay vì những vòng tròn đặc cứng.

---

### User Story 2 - Giữ bản sắc từng loại tinh thể và biểu tượng xem trước đồng bộ (Priority: P2)

Khi người dùng kết hợp nhiều hiệu ứng cùng lúc hoặc dùng song song với **Natural Snowfall**, mỗi hiệu ứng vẫn dễ phân biệt theo đặc trưng thẩm mỹ mới, đồng thời biểu tượng xem trước trong danh sách "Snowflake Shapes" phản ánh trung thực diện mạo tự nhiên đã nâng cấp và hiển thị chính xác màu tùy chỉnh (nếu người dùng đã mở khóa màu sắc).

**Why this priority**: Việc nâng cấp giúp các hiệu ứng tự nhiên hơn nhưng không được làm mất đi sự đa dạng giữa 8 lựa chọn hay phá vỡ tính năng tùy chỉnh màu sắc theo từng loại.

**Independent Test**: Mở thẻ "Snowflake Shapes", kiểm tra toàn bộ 8 biểu tượng xem trước ở cả trạng thái mặc định trắng và trạng thái đã đổi màu tùy chỉnh; bật kết hợp 2–3 hiệu ứng cùng với **Natural Snowfall** trên lớp phủ để xác nhận khả năng phân biệt và phối màu chính xác.

**Acceptance Scenarios**:

1. **Given** người dùng mở màn hình cài đặt chính và cuộn tới thẻ "Snowflake Shapes", **When** nhìn vào 8 tùy chọn ngoài **Natural Snowfall**, **Then** mỗi biểu tượng xem trước thể hiện đúng phong cách mới của hiệu ứng đó và nhận đúng màu đang cấu hình.
2. **Given** người dùng đã tùy chỉnh màu riêng cho một hiệu ứng (ví dụ màu xanh băng cho Stellar Dendrite và màu vàng ấm cho 12-Point Radiant Star), **When** chạy lớp phủ, **Then** từng hiệu ứng hiển thị đồng nhất theo đúng tông màu đã chọn (lõi giữ sắc thái sáng theo mật độ hạt, quầng mờ ngoài tan dần cùng màu đó).

---

### User Story 3 - Phản hồi mượt mà với Preset thời tiết, cảm biến và thanh điều chỉnh (Priority: P3)

Người dùng thay đổi Weather Presets (`Gentle`, `Blizzard`, `Magical`), các công tắc Physics (`Tilt Sensor Wind`, `Random Wind Gusts`) và các thanh kéo mật độ, tốc độ, kích thước, gió khi đang chạy các hiệu ứng mới nâng cấp. Lớp phủ phản hồi mượt mà, phân tầng chiều sâu hợp lý theo kích thước màn hình mà không tụt hiệu năng hay cản trở thao tác chạm.

**Why this priority**: Đảm bảo hệ thống điều khiển sẵn có vận hành nhất quán trên toàn bộ các hiệu ứng và duy trì độ mượt tương đương **Natural Snowfall**.

**Independent Test**: Chạy từng hiệu ứng cùng chế độ `Blizzard` và `Gentle`, thay đổi liên tục thanh kéo tốc độ/kích thước/gió và nghiêng máy, quan sát chuyển tiếp mượt mà và kiểm tra thao tác chạm/cuộn trên ứng dụng khác vẫn bình thường.

**Acceptance Scenarios**:

1. **Given** một hoặc nhiều trong 8 hiệu ứng đang chạy, **When** người dùng chuyển đổi giữa `Gentle`, `Blizzard`, `Magical` hoặc kéo thanh chỉnh, **Then** tốc độ, mật độ, kích thước và độ mạnh gió chuyển tiếp êm dịu, đồng nhất trên các thiết bị có mật độ điểm ảnh khác nhau.
2. **Given** người dùng đang xem thẻ **Physics & Smart Toggles**, **When** bật/tắt `Tilt Sensor Wind`, `Random Wind Gusts` hoặc công tắc hiệu ứng **3D**, **Then** người dùng Pro thấy hướng gió, gió giật và hiệu ứng nghiêng/lấp lánh 3D phản hồi tức thì trên lớp phủ và được lưu giữa các phiên; người dùng chưa mua Pro thấy thẻ khóa và được mời nâng cấp Pro (chỉ mua một lần, không mở tạm bằng quảng cáo).

---

### Edge Cases

- Điều gì xảy ra khi người dùng bật đồng thời cả 8 hiệu ứng pha lê lẫn **Natural Snowfall** với mật độ tối đa? Hệ thống phải duy trì độ mượt khung hình ổn định và cân bằng tổng số lượng hạt hợp lý.
- Điều gì xảy ra khi các hạt tuyết ở tầng rất xa (kích thước nhỏ) hoặc rất gần (kích thước lớn)? Hạt nhỏ không bị vỡ nét hay nhấp nháy răng cưa khó chịu, còn hạt lớn giữ được độ mềm hài hòa, không che cứng nội dung người dùng đang đọc.
- Điều gì xảy ra khi thiết bị xoay ngang/dọc hoặc có kích thước màn hình khác nhau? Kích thước hiển thị và phân bố hạt phải tự điều chỉnh cân đối theo kích thước vật lý của màn hình.
- Điều gì xảy ra nếu người dùng chưa mở khóa Pro và toàn bộ hiệu ứng vẫn dùng sắc trắng mặc định? Diện mạo tự nhiên mới vẫn hiển thị đầy đủ miễn phí cho mọi người dùng, trong khi màu tùy chỉnh vẫn tuân theo quy tắc mở khóa hiện hành.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Hệ thống PHẢI nâng cấp toàn diện cả **vật lý chuyển động** lẫn **hình ảnh hiển thị** cho 8 hiệu ứng ngoài **Natural Snowfall** (Stellar Dendrite, Hexagonal Plate, 8-Point Crystal Star, Fluffy Cluster, Diamond Tip Crystal, 12-Point Radiant Star, Cross Ice Crystal, Soft Snow Dust), giúp chúng sở hữu luồng rơi cuộn xoáy, gió giật kèm lực nâng nhẹ, rung lắc vi mô và tỷ lệ hiển thị nhất quán theo mật độ màn hình như **Natural Snowfall**.
- **FR-002**: Diện mạo trực quan của 8 hiệu ứng PHẢI theo định hướng **pha lê hữu cơ viền mềm & phát sáng nhẹ với nhiều biến thể** — giữ rõ khung nhận diện đặc trưng của từng loại tinh thể/hạt tuyết, thay thế nét vẽ phẳng cứng bằng cạnh thuôn mềm, hào quang băng bán trong suốt, đồng thời thể hiện **Fluffy Cluster** như cụm bông xốp chồng lớp và **Soft Snow Dust** như hạt sương phát sáng mịn màng; khi áp dụng màu tùy chỉnh Pro, màu PHẢI được nhuộm đồng nhất theo cường độ sáng và độ trong suốt của từng vùng hạt (không giữ lõi trắng lệch tông).
- **FR-003**: Phân tầng chiều sâu của 8 hiệu ứng PHẢI sử dụng **chiều sâu đa tầng liên tục kết hợp độ mờ theo khoảng cách, tỷ lệ kích thước tự nhiên theo từng loại và chuyển tiếp mép mượt mà** — các hạt ở xa nhỏ, chậm và dịu vào nền; các hạt gần lớn hơn, rõ độ sâu hoặc hơi nhòe ống kính nhẹ ở lớp cận cảnh; các loại mịn như **Soft Snow Dust** có tỷ lệ kích thước mảnh hơn các tinh thể lớn như **Stellar Dendrite** hay **Fluffy Cluster**; hạt đi vào êm từ phía trên và chỉ tan mờ dịu khi tiến sát mép dưới thay vì biến mất tuyến tính giữa màn hình, đồng thời vẫn giữ tùy chọn Foreground Bokeh của **Natural Snowfall** hoạt động độc lập như hiện tại.
- **FR-004**: Mỗi hiệu ứng PHẢI có độ biến thiên tự nhiên giữa các hạt trên màn hình (ví dụ khác biệt tinh tế về hình thái, góc nghiêng/lật, độ sáng lấp lánh hoặc kích thước) thay vì mọi hạt giống hệt nhau một khuôn mẫu.
- **FR-005**: Hệ thống PHẢI bảo toàn đầy đủ khả năng bật/tắt độc lập và kết hợp đồng thời giữa bất kỳ tổ hợp nào của 8 hiệu ứng với **Natural Snowfall**, phân bổ tổng mật độ hạt cân bằng theo thanh chỉnh Intensity (chia đều tỷ lệ giữa các loại trong 8 hiệu ứng đang bật và cân bằng khoảng 50/50 khi bật kèm **Natural Snowfall**), đồng thời giữ nguyên khả năng tùy chỉnh màu sắc riêng theo từng loại đã có.
- **FR-006**: Biểu tượng xem trước của 8 hiệu ứng trong danh sách "Snowflake Shapes" và hộp thoại chọn màu PHẢI được cập nhật đồng bộ với phong cách tự nhiên mới nhưng vẫn rõ ràng ở kích thước nhỏ.
- **FR-007**: Toàn bộ các điều khiển sẵn có gồm Weather Presets (`Gentle`, `Blizzard`, `Magical`), các thanh chỉnh cấu hình và công tắc vật lý (`Tilt Sensor Wind`, `Random Wind Gusts`) PHẢI điều khiển chính xác và chuyển tiếp mượt mà trên các hiệu ứng đã nâng cấp.
- **FR-008**: Diện mạo 2D tự nhiên mới của 8 hiệu ứng PHẢI khả dụng miễn phí cho mọi người dùng và duy trì thao tác chạm xuyên suốt qua lớp phủ; công tắc **hiệu ứng 3D**, tùy chỉnh màu sắc và các thanh chỉnh chi tiết tuân theo quy tắc mở khóa Pro hiện hành.
- **FR-009**: Hệ thống PHẢI bổ sung công tắc bật/tắt **hiệu ứng 3D** bên trong thẻ **Physics & Smart Toggles** (mặc định tắt ở chế độ **2D miễn phí** cho mọi người dùng); khi tắt, các tinh thể xoay 2D nhẹ nhàng còn cụm bông và bụi tuyết trôi êm không xoay cứng; khi bật bởi người dùng **Pro** (chỉ mở khóa bằng mua Pro một lần, không hỗ trợ mở tạm qua quảng cáo), hiệu ứng bổ sung độ nghiêng/lật 3D và ánh sáng lấp lánh dịu theo góc rơi, đồng thời lưu trạng thái công tắc giữa các phiên và tự động đưa về 2D nếu chưa mở khóa Pro.

### Key Entities *(include if feature involves data)*

- **Hiệu ứng tuyết nâng cấp (Enhanced Classic Snow Effects)**: 8 loại hạt tuyết/tinh thể ngoài Natural Snowfall, mỗi loại mang cấu trúc hình thái đặc trưng, nhiều biến thể vi mô và thuộc tính ánh sáng/độ mềm theo chiều sâu.
- **Phân tầng chiều sâu & Trường chuyển động (Depth Layering & Motion Field)**: Mô hình phân bổ hạt theo khoảng cách gần–xa, quy đổi tốc độ, kích thước, độ mờ và độ nhạy gió nhất quán trên các kích cỡ màn hình.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Toàn bộ 8 hiệu ứng ngoài **Natural Snowfall** thể hiện hiệu ứng viền mềm, sắc thái tự nhiên và biến thể giữa các hạt thay vì nét vẽ đồng nhất thô cứng, được xác nhận qua kiểm thử trực quan trên nền tối và nền sáng ở kích thước nhỏ lẫn lớn.
- **SC-002**: Khi chạy lớp phủ ở cấu hình tối đa (kể cả khi kết hợp **Natural Snowfall** với nhiều hiệu ứng pha lê khác và bật hiệu ứng 3D), chuyển động rơi duy trì mức khung hình mượt mà **50–60 khung hình/giây** trên thiết bị tầm trung chạy Android 10 trở lên (và tự điều tiết tải an toàn, không treo hay giật lag trên các phiên bản Android cũ hơn được hỗ trợ), không tụm hạt bất thường trong ít nhất 60 giây quan sát và không cản trở thao tác chạm bên dưới.
- **SC-003**: 100% các tính năng liên kết hiện có (bật/tắt từng hiệu ứng, tùy chỉnh màu Pro cho từng hiệu ứng, Weather Presets, cảm biến nghiêng, gió giật và lưu trạng thái) tiếp tục hoạt động chính xác không hồi quy.
- **SC-004**: Người dùng có thể phân biệt trực quan từng loại trong 8 hiệu ứng khi bật riêng lẻ hoặc phối hợp, đồng thời biểu tượng xem trước trong ứng dụng khớp với hình ảnh thực tế trên lớp phủ.

## Assumptions

- Hiệu ứng **Natural Snowfall** hiện tại đã đạt chuẩn thẩm mỹ mong muốn và được dùng làm thước đo tham chiếu về độ tự nhiên, độ mượt và chiều sâu; không làm suy giảm chất lượng của **Natural Snowfall**, và lớp Foreground Bokeh vẫn gắn với **Natural Snowfall** để người dùng toàn quyền bật/tắt tách biệt như trước.
- Danh sách 8 hiệu ứng trong "Snowflake Shapes" giữ nguyên tên gọi, khóa lưu trữ và thứ tự hiện tại để không làm mất thiết lập người dùng đang dùng từ các phiên bản trước.
- Tính năng tùy chỉnh màu theo từng shape từ bản cập nhật trước tiếp tục áp dụng thống nhất lên diện mạo mới của cả 8 hiệu ứng.
