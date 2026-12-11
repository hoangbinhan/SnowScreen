# Đặc tả tính năng: Tự động ẩn Overlay trên các màn hình nhạy cảm ("Google Screens Guard")

Tài liệu đặc tả kỹ thuật đầy đủ để tích hợp tính năng tự động ẩn lớp phủ overlay khi người dùng mở các màn hình chặn cảm ứng (`filterTouchesWhenObscured`) của Google hoặc hệ thống Android.

---

## 1. Mục tiêu & Bài toán cần giải quyết

Trên Android, một số ứng dụng hệ thống và ứng dụng Google (trình cấp quyền, trình cài đặt APK, Play Store, Google Wallet, Gmail, Google App, v.v.) bật cờ bảo mật chặn sự kiện chạm khi phát hiện có cửa sổ `TYPE_APPLICATION_OVERLAY` hiển thị đè lên phía trên — khiến người dùng **bấm nút không ăn** dù overlay đã đặt `FLAG_NOT_TOUCHABLE` và `alpha <= 0.8`.

Tính năng **Google Screens Guard** giải quyết vấn đề này bằng cách:
1. Xin quyền **Usage Access** (không bắt buộc — nếu người dùng từ chối thì tính năng chỉ đơn giản không kích hoạt, app vẫn chạy bình thường).
2. Theo dõi sự kiện chuyển ứng dụng nền trước (`ACTIVITY_RESUMED`) theo chu kỳ thích ứng tiết kiệm pin.
3. Ngay lập tức ẩn hoàn toàn (`View.INVISIBLE`, `alpha = 0f`) và tạm dừng vòng lặp render khi người dùng vào màn hình nằm trong danh sách bảo vệ; tự động hiện mượt lại (`400 ms` fade-in) khi rời khỏi màn hình đó.

---

## 2. Yêu cầu quyền & Cấu hình AndroidManifest

### `AndroidManifest.xml`
```xml
<uses-permission
    android:name="android.permission.PACKAGE_USAGE_STATS"
    tools:ignore="ProtectedPermissions" />
```

### Mở màn hình cài đặt cấp quyền (Intent)
```kotlin
fun openUsageAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
        data = Uri.parse("package:${context.packageName}")
    }
    context.startActivity(intent)
}
```
> Lưu ý: Một số ROM Android không hỗ trợ `data = package:...` cho `ACTION_USAGE_ACCESS_SETTINGS`; nên fallback sang `Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)` không có `data` nếu `startActivity` ném `ActivityNotFoundException`.

### Kiểm tra trạng thái quyền
- API ≥ 29 (`Build.VERSION_CODES.Q`): `AppOpsManager.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED`
- API < 29: `AppOpsManager.checkOpNoThrow("android:get_usage_stats", Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED`

---

## 3. Danh sách màn hình bảo vệ (Blocklist)

Chia làm 2 tập hợp để khớp chính xác theo **cả gói (package)** hoặc **từng màn hình cụ thể (`packageName`, `className`)**:

### Tập A — Chặn toàn bộ ứng dụng theo `packageName`
- `com.android.vending` (Google Play Store)
- `com.google.android.gms` (Google Play Services — ví dụ hộp thoại đăng nhập, thanh toán, autofill)
- `com.google.android.permissioncontroller` (Hộp thoại cấp quyền Android Google)
- `com.android.permissioncontroller` (Hộp thoại cấp quyền AOSP)
- `com.google.android.packageinstaller` (Trình cài đặt gói Google)
- `com.android.packageinstaller` (Trình cài đặt gói AOSP)

### Tập B — Chặn theo cặp `(packageName, className)`
| Package | Activity Class |
|---|---|
| `com.google.android.googlequicksearchbox` | `com.google.android.apps.search.googleapp.activity.GoogleAppActivity` |
| `com.google.android.gm` | `com.google.android.apps.gmail.libraries.mailactivity.MailActivityGmail` |
| `com.google.android.apps.docs` | `com.google.android.apps.docs.drive.app.navigation.NavigationActivity` |
| `com.google.android.apps.docs.editors.docs` | `com.google.android.apps.docs.editors.homescreen.HomescreenActivity` |
| `com.google.android.calendar` | `com.google.android.calendar.allinone.AllInOneCalendarActivity` |
| `com.google.android.contacts` | `com.google.android.apps.contacts.activities.PeopleActivity` |
| `com.google.android.apps.walletnfcrel` | `com.google.android.apps.wallet.main.WalletActivity` |

**Quy tắc khớp**:
```kotlin
val isBlocked = current != null && (
    current.packageName in BLOCKED_PACKAGES ||
    current in BLOCKED_ACTIVITIES
)
```

---

## 4. Thuật toán theo dõi nền trước (Polling State Machine)

Thay vì polling liên tục tốc độ cao gây hao pin, bộ giám sát (`ForegroundScreenMonitor`) dùng `Handler` trên main looper với **3 mức chu kỳ thích ứng**:

1. **Khi không có quyền Usage Access**:
   - Đưa trạng thái về `currentForeground = null` (bỏ ẩn overlay nếu đang ẩn), reset `lastQueryTs = 0L`.
   - Hẹn lần kiểm tra tiếp theo sau **`5000 ms`** (để tự nhận biết nếu người dùng vừa bật quyền trong Settings).
2. **Khi màn hình tắt hoặc đang ở màn hình khóa (Keyguard)**:
   - Dừng hẳn vòng lặp polling (`handler.removeCallbacks`), reset `currentForeground = null`.
   - Chỉ khởi chạy lại polling khi màn hình bật **và** đã mở khóa.
3. **Khi đang hoạt động (có quyền + màn hình mở khóa)**:
   - Lần đầu tiên (hoặc nếu `lastQueryTs == 0L` hoặc `lastQueryTs > now`): truy vấn cửa sổ **`now - 86_400_000 ms`** (24 giờ gần nhất) bằng `UsageStatsManager.queryEvents(start, now)`.
   - Các lần sau: truy vấn tăng dần từ `lastQueryTs` đến `now`.
   - Duyệt toàn bộ sự kiện, cập nhật `lastQueryTs = event.timeStamp + 1`. Với mỗi sự kiện có `event.eventType == UsageEvents.Event.ACTIVITY_RESUMED` (`1`), lưu lại `(event.packageName, event.className ?: "")`.
   - Nếu `(packageName, className)` mới khác trạng thái trước đó:
     - Ghi nhận mốc `lastSwitchElapsedMs = SystemClock.elapsedRealtime()`.
     - Gọi callback `onForegroundChanged(component)`.
   - **Chọn độ trễ cho tick tiếp theo**:
     - Nếu `SystemClock.elapsedRealtime() - lastSwitchElapsedMs < 10_000 ms` (vừa chuyển app trong vòng 10 giây): poll nhanh mỗi **`300 ms`** để ẩn/hiện tức thì.
     - Nếu đã ở yên trong cùng app quá 10 giây: giảm tốc độ xuống **`1000 ms`** để tiết kiệm pin.

---

## 5. Hành vi ẩn/hiện Overlay (UX & Hiệu năng)

Khi trạng thái `blocked` thay đổi:
- **Chuyển sang `blocked = true` (vào màn hình Google/hệ thống)**:
  1. Hủy ngay animation đang chạy (`overlayView.animate().cancel()`).
  2. Đặt `overlayView.alpha = 0f` và `overlayView.visibility = View.INVISIBLE` **ngay lập tức (0 ms)** để hệ thống ngừng coi cửa sổ đang che vùng chạm.
  3. Tạm dừng vòng lặp vẽ `Choreographer` (`setPaused(true)`) để không tiêu tốn CPU/GPU khi đang ẩn.
- **Chuyển sang `blocked = false` (rời khỏi màn hình bảo vệ)**:
  1. Đặt `overlayView.visibility = View.VISIBLE`.
  2. Chạy hiệu ứng hiện dần `overlayView.animate().alpha(1f).setDuration(400L)` (400 ms).
  3. Tiếp tục vòng lặp vẽ `Choreographer` (`setPaused(false)`).

> Lưu ý: Không gọi `WindowManager.removeView()` rồi `addView()` lại mỗi lần chuyển app để tránh giật khung hình và tránh mất trạng thái hạt đang rơi; chỉ đổi `visibility = View.INVISIBLE` + dừng render.

---

## 6. Giao diện người dùng (UI Flow gợi ý)

- **Trạng thái hiển thị**:
  - Chưa cấp quyền: Hiện thẻ thông báo/nút **"Google screens"** với mô tả *"On some Google screens, buttons don't work while it snows. Let [AppName] see which app is open, and the overlay will hide there by itself."* + nút mở Settings.
  - Đã cấp quyền: Hiện trạng thái **"Allowed"** (hoặc badge đã bật) và ẩn banner nhắc nhở.
- **Cập nhật trạng thái quyền**: Gọi `hasUsageAccessPermission()` lại trong `ON_RESUME` của Activity chính vì người dùng sẽ quay lại app sau khi bật công tắc trong Settings hệ thống.

---

## 7. Mã nguồn tham chiếu Kotlin (Ready-to-use)

```kotlin
package com.example.overlayguard

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.view.View

data class ScreenComponent(val packageName: String, val className: String)

object SensitiveScreenRules {
    val blockedPackages = setOf(
        "com.android.vending",
        "com.google.android.gms",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.google.android.packageinstaller",
        "com.android.packageinstaller",
    )

    val blockedActivities = setOf(
        ScreenComponent("com.google.android.googlequicksearchbox", "com.google.android.apps.search.googleapp.activity.GoogleAppActivity"),
        ScreenComponent("com.google.android.gm", "com.google.android.apps.gmail.libraries.mailactivity.MailActivityGmail"),
        ScreenComponent("com.google.android.apps.docs", "com.google.android.apps.docs.drive.app.navigation.NavigationActivity"),
        ScreenComponent("com.google.android.apps.docs.editors.docs", "com.google.android.apps.docs.editors.homescreen.HomescreenActivity"),
        ScreenComponent("com.google.android.calendar", "com.google.android.calendar.allinone.AllInOneCalendarActivity"),
        ScreenComponent("com.google.android.contacts", "com.google.android.apps.contacts.activities.PeopleActivity"),
        ScreenComponent("com.google.android.apps.walletnfcrel", "com.google.android.apps.wallet.main.WalletActivity"),
    )

    fun isSensitive(component: ScreenComponent?): Boolean {
        if (component == null) return false
        return component.packageName in blockedPackages || component in blockedActivities
    }
}

class ForegroundScreenMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val usageStatsManager = appContext.getSystemService(UsageStatsManager::class.java)
    private val appOpsManager = appContext.getSystemService(AppOpsManager::class.java)
    private val handler = Handler(Looper.getMainLooper())

    private var lastQueryTimestamp = 0L
    private var currentComponent: ScreenComponent? = null
    private var lastChangeElapsedMs = 0L
    private var listener: ((ScreenComponent?) -> Unit)? = null

    private val pollRunnable = object : Runnable {
        override fun run() {
            val delayMs = if (hasUsageAccess()) {
                val now = System.currentTimeMillis()
                if (lastQueryTimestamp == 0L || lastQueryTimestamp > now) {
                    lastQueryTimestamp = now - 86_400_000L
                }
                val events = usageStatsManager?.queryEvents(lastQueryTimestamp, now)
                var latest: ScreenComponent? = null
                if (events != null) {
                    val event = UsageEvents.Event()
                    while (events.getNextEvent(event)) {
                        lastQueryTimestamp = event.timeStamp + 1L
                        if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                            latest = ScreenComponent(
                                packageName = event.packageName,
                                className = event.className.orEmpty(),
                            )
                        }
                    }
                }
                if (latest != null && latest != currentComponent) {
                    currentComponent = latest
                    lastChangeElapsedMs = SystemClock.elapsedRealtime()
                    listener?.invoke(latest)
                }
                if (SystemClock.elapsedRealtime() - lastChangeElapsedMs < 10_000L) 300L else 1_000L
            } else {
                if (currentComponent != null) {
                    currentComponent = null
                    lastQueryTimestamp = 0L
                    listener?.invoke(null)
                }
                5_000L
            }
            handler.postDelayed(this, delayMs)
        }
    }

    fun hasUsageAccess(): Boolean {
        val mgr = appOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            mgr.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName)
        } else {
            @Suppress("DEPRECATION")
            mgr.checkOpNoThrow("android:get_usage_stats", Process.myUid(), appContext.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun start(onChanged: (ScreenComponent?) -> Unit) {
        stop()
        listener = onChanged
        lastQueryTimestamp = 0L
        currentComponent = null
        lastChangeElapsedMs = SystemClock.elapsedRealtime()
        handler.post(pollRunnable)
    }

    fun stop() {
        handler.removeCallbacks(pollRunnable)
        listener = null
    }
}

fun applyOverlayGuardVisibility(overlayView: View, blocked: Boolean, onPausedChanged: (Boolean) -> Unit) {
    overlayView.animate().cancel()
    if (blocked) {
        overlayView.alpha = 0f
        overlayView.visibility = View.INVISIBLE
        onPausedChanged(true)
    } else {
        overlayView.visibility = View.VISIBLE
        overlayView.animate().alpha(1f).setDuration(400L).start()
        onPausedChanged(false)
    }
}
```
