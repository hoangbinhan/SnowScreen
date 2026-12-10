# Ghi chú điều tra (2026-12-10)

Môi trường: AVD `Pixel_10_Pro`, Android 17 (API 37), Google Play image. Không có One UI.

## 1. Tuyết đứng yên sau khi tắt màn hình

- Chưa tái hiện ổn định với bản cũ. Hầu hết chu kỳ tắt/bật, tuyết tự chạy lại.
- Có 1 lần số frame đứng yên (3078) khi đang khoá và sau cú vuốt mở khoá. Lần đó không kiểm tra được máy đã mở khoá thật chưa, log không có nguyên nhân. Không coi là bằng chứng chắc chắn.
- Code cũ không lắng nghe trạng thái màn hình: không có gì khởi động lại vòng vẽ nếu thiết bị làm nó dừng.
- **Đã sửa (phòng thủ)**: `SnowService` nhận `SCREEN_OFF` / `SCREEN_ON` / `USER_PRESENT`; tắt màn hình thì dừng vòng vẽ và cảm biến, bật lại thì gắn lại cửa sổ overlay và khởi động lại vòng vẽ. `SnowView` giới hạn delta mỗi frame tối đa 0,1 giây.
- **Chưa xác nhận trên One UI.**

Kiểm thử sau sửa:

- 15/15 chu kỳ khoá/mở khoá: tuyết chạy lại sau 0,9–1,5 giây. 3/3 chu kỳ không khoá màn hình cũng chạy lại.
- 0 frame khi màn tắt, luôn đúng 1 overlay, không crash.
- Ngay sau khi máy ảo vừa khởi động, 1 chu kỳ chưa có frame mới trong cửa sổ đo 1 giây; không lặp lại trong 15 chu kỳ sau.
- Pause giữ nguyên qua tắt/bật; Resume chạy lại; Stop xong tắt/bật không hiện lại (đo trên bản build trước khi thêm điều kiện keyguard và `isInteractive`).

Các chu kỳ này chứng minh không có hồi quy, **không** chứng minh lỗi trên One UI đã hết, vì bản cũ trên máy ảo cũng chạy lại được trong hầu hết trường hợp.

## 2. Không hiện trên màn hình khoá

- Đã xác nhận: khi keyguard hiện, `dumpsys window` cho overlay `mPolicyVisibility=false`, `isOnScreen=false`.
- Android ẩn cửa sổ `TYPE_APPLICATION_OVERLAY` trên keyguard; `FLAG_SHOW_WHEN_LOCKED` không có tác dụng với loại cửa sổ này.
- Hướng khả thi: sửa lại lời mô tả, hoặc thêm `WallpaperService` (live wallpaper). Mức hỗ trợ live wallpaper trên màn hình khoá One UI cần kiểm tra trước.
- **Đã sửa**: bỏ lời hứa ở app, ảnh hướng dẫn 1 và 4, trang giới thiệu, chính sách quyền riêng tư, `AGENT.md`. Các chỗ từng hứa: thẻ cảnh báo quyền và hộp thoại hướng dẫn (`MainActivity.kt`), mô tả notification channel (`SnowService.kt`), tuỳ chọn "Only Home & Lock Screen".

## 3. Không thao tác được trong Gmail (ngoài phạm vi, không sửa)

Chủ sản phẩm quyết định bỏ phần này (2026-12-10). Phần ghi chú dưới đây giữ lại để tham khảo.

- Hệ thống tự giới hạn overlay ở `alpha=0.8`, bằng ngưỡng `mMaximumObscuringOpacityForTouch`, nên cơ chế chặn "untrusted touch" của Android 12+ không phải nguyên nhân.
- Chạm xuyên qua bình thường ở các màn giới thiệu của Gmail. Màn soạn thư chưa thử được (không có tài khoản).
- Giả thuyết (chưa xác nhận): Gmail tự bỏ qua chạm khi cửa sổ bị che (`filterTouchesWhenObscured`). Nếu đúng, overlay không thể tránh được, chỉ có thể ẩn tuyết khi Gmail ở trước.

## Thay đổi thêm theo yêu cầu (2026-12-10)

- Gỡ tính năng "Only Home Screen" và quyền `PACKAGE_USAGE_STATS` (hoạt động không ổn định). Lỗi cửa sổ 4 giây của `getForegroundPackageName()` không còn.
- Lưu cấu hình (`model/SnowPreferences.kt`): hình bông tuyết, preset, công tắc và thanh trượt giữ nguyên sau khi đóng app. Service đọc cấu hình đã lưu khi khởi động, nên cũng sửa lỗi Start/khởi động lại bị về mặc định.
- `MainActivity` đặt `singleTop` để chạm thông báo không mở thêm một màn hình cũ.
- Thay dòng "developed by" bằng liên kết gửi phản hồi qua email.
- Đã thử trên máy ảo: cấu hình còn nguyên sau `force-stop`; Pause/Resume đúng; 3/3 lần tắt/bật màn hình tuyết chạy lại; liên kết email mở Gmail.
- `with-gmail-autohide.patch` được tạo trước các thay đổi này; khôi phục theo hướng dẫn bên dưới sẽ làm mất chúng.

## Lỗi khác phát hiện khi đọc code

- Máy không đặt khoá màn hình: `SCREEN_ON` và `USER_PRESENT` có thể cùng gắn lại overlay (hai lần liên tiếp, vô hại).

## Phần tự ẩn tuyết trong Gmail đã gỡ

Bản có tính năng này lưu ở `with-gmail-autohide.patch` (diff đầy đủ so với commit `2da310e`, gồm cả các sửa còn giữ). Khôi phục: `git checkout 2da310e -- app landing-page AGENT.md` rồi `git apply specs/001-fix-overlay-bugs/with-gmail-autohide.patch`.

## Cập nhật đè khi tuyết đang chạy

5/5 lần: tuyết tắt khi cài bản mới, mở app bấm Start chạy lại bình thường.
