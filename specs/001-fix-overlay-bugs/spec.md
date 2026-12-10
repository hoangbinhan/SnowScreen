# Feature Specification: Sửa lỗi lớp phủ tuyết (đứng hình, màn hình khoá)

**Feature Branch**: `001-fix-overlay-bugs`

**Created**: 2026-12-10

**Status**: Draft

**Input**: User description: "Feedback từ người dùng (Android 17, Samsung S25U, OneUI 9.0, đã đặt pin 'unrestricted' nhưng không đổi): (1) tuyết đứng yên sau khi bấm nút nguồn tắt màn hình, chỉ chạy lại khi mở lại app; (2) tuyết không hiện trên màn hình khoá; (3) khi đang bật tuyết không thao tác được trong Gmail, còn web trong Chrome thì bình thường. Điều tra và fix, test trên máy ảo."

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Tuyết tiếp tục rơi sau khi tắt/bật màn hình (Priority: P1)

Người dùng đang bật tuyết, bấm nút nguồn để tắt màn hình, một lúc sau mở lại và thấy tuyết vẫn rơi mà không phải mở app.

**Why this priority**: Đây là chức năng cốt lõi. Tuyết đứng yên trên màn hình trông như máy bị treo, và tắt/bật màn hình là việc xảy ra hàng chục lần mỗi ngày.

**Independent Test**: Bật tuyết, về màn hình chính, tắt màn hình, bật lại, mở khoá và quan sát tuyết, không mở app.

**Acceptance Scenarios**:

1. **Given** tuyết đang rơi, **When** người dùng tắt màn hình rồi bật lại và mở khoá, **Then** tuyết chuyển động trở lại trong vòng 2 giây mà không cần mở app.
2. **Given** màn hình đã tắt lâu (từ vài phút trở lên), **When** bật lại, **Then** tuyết chuyển động bình thường, không bị trống màn hình hoặc dồn thành một dải ở mép trên.
3. **Given** người dùng đã tạm dừng tuyết từ thông báo, **When** tắt rồi bật màn hình, **Then** tuyết vẫn ở trạng thái tạm dừng.
4. **Given** màn hình đang tắt, **When** tuyết đang bật, **Then** app không tiếp tục vẽ hoạt ảnh.

---

### User Story 2 - Hành vi trên màn hình khoá đúng với lời quảng cáo (Priority: P2)

Người dùng biết chính xác tuyết có hiện trên màn hình khoá hay không, và nếu app nói có thì phải thấy.

**Why this priority**: App đang hứa hiển thị trên màn hình khoá nhưng thiết bị đời mới không cho lớp phủ thông thường làm việc đó. Ít nghiêm trọng hơn lỗi đứng hình vì không cản trở việc dùng máy.

**Independent Test**: Bật tuyết, khoá máy, bật màn hình và so sánh những gì thấy với mô tả trong app.

**Acceptance Scenarios**:

1. **Given** người dùng đọc bất kỳ nội dung nào trong app (cảnh báo quyền, hướng dẫn cấp quyền, thông báo, tên tuỳ chọn), **Then** không chỗ nào nói tuyết hiện trên màn hình khoá.
2. **Given** người dùng đọc trang giới thiệu hoặc chính sách quyền riêng tư, **Then** không chỗ nào nói tuyết hiện trên màn hình khoá.

---

### Edge Cases

- Tắt/bật màn hình liên tiếp rất nhanh: chỉ có một lớp tuyết, không bị nhân đôi.
- Quyền hiển thị trên app khác bị thu hồi trong lúc màn hình tắt: app không bị crash.
- Thiết bị không đặt khoá màn hình: tuyết vẫn chạy lại khi bật màn hình.
- Người dùng bấm Stop trong lúc màn hình tắt hoặc đang khoá: tuyết không tự xuất hiện lại.

## Requirements *(mandatory)*

### Functional Requirements

- **FR-001**: Hoạt ảnh tuyết MUST tự chạy lại sau khi màn hình được bật lại hoặc được mở khoá, không cần người dùng mở app.
- **FR-002**: Hệ thống MUST ngừng hoạt ảnh và ngừng đọc cảm biến nghiêng khi màn hình tắt.
- **FR-003**: Hệ thống MUST giữ nguyên trạng thái tạm dừng/đang chạy và cấu hình tuyết qua các lần tắt/bật màn hình.
- **FR-004**: App, trang giới thiệu và chính sách quyền riêng tư MUST NOT hứa tuyết hiện trên màn hình khoá.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Qua 10 chu kỳ tắt/bật màn hình liên tiếp, tuyết chạy lại trong vòng 2 giây ở cả 10 lần mà không mở app.
- **SC-002**: Không còn chỗ nào trong app hứa một hành vi mà thiết bị thử nghiệm không thực hiện được.
- **SC-003**: Không có phản hồi mới về tuyết đứng yên sau khi tắt màn hình trong 30 ngày sau khi phát hành bản sửa.

## Assumptions

- Quyết định của chủ sản phẩm (2026-12-10): bỏ lời hứa về màn hình khoá (không làm hình nền động).
- **Ngoài phạm vi** theo quyết định của chủ sản phẩm (2026-12-10): lỗi không thao tác được trong Gmail. Không làm tính năng tự ẩn tuyết.
- Nội dung trên Google Play và việc triển khai trang giới thiệu do chủ sản phẩm thực hiện.
- Quyết định của chủ sản phẩm (2026-12-10): gỡ tính năng "Only Home Screen"; cấu hình tuyết phải được lưu qua các lần đóng app.
- Việc kiểm thử thực hiện trên máy ảo Pixel chạy Android 17; giao diện OneUI 9.0 của Samsung không mô phỏng được. SC-001 cần được người dùng báo lỗi (hoặc một máy Samsung thật) xác nhận.
- Lỗi đứng hình chưa tái hiện ổn định trên máy ảo, nên bản sửa là cơ chế tự phục hồi chủ động.
- Cài đặt pin "unrestricted" của người dùng đã đúng; bản sửa không yêu cầu người dùng đổi thêm cài đặt pin.
- Không thay đổi cách hiển thị quảng cáo, mua Pro hay các hiệu ứng tuyết hiện có.
