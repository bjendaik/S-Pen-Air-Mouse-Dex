# S Pen Air Mouse DeX

Ứng dụng Android native viết bằng Kotlin cho S Pen Bluetooth. Dịch vụ điều khiển nhận độ dịch chuyển và trạng thái nút từ Samsung S Pen Remote SDK. Shizuku UserService chạy với UID 2000 tạo thiết bị chuột USB tương đối qua UHID hoặc uinput. Android vẽ và quản lý con trỏ hệ thống.

## Cài đặt trên Galaxy S24 Ultra

1. Build APK theo hướng dẫn bên dưới. Chép `app-debug.apk` vào điện thoại, mở tệp và cấp quyền cài từ nguồn đó nếu Android yêu cầu. Nếu dùng máy tính đã kết nối ADB, chạy `adb install -r app/build/outputs/apk/debug/app-debug.apk`. Cài đè cần dùng cùng khóa ký với bản đã cài.
2. Cài Shizuku 13 trở lên. Trong Tùy chọn nhà phát triển, bật Gỡ lỗi không dây, ghép đôi và khởi động Shizuku bằng ADB. [Tải Shizuku](https://shizuku.rikka.app/download/) · [Hướng dẫn khởi động](https://shizuku.rikka.app/guide/setup/)
3. Mở **Cài đặt → Tính năng nâng cao → S Pen → Thao tác không chạm** và kiểm tra S Pen đã kết nối. Mở ứng dụng một lần, cấp quyền **Thiết bị ở gần**, rồi chọn **Thiết lập quyền Shizuku** để cấp quyền. Tùy chọn **Tự chạy khi rút S Pen, dừng khi cắm** bật mặc định. Cho phép thông báo để xem trạng thái và dừng từ bảng thông báo.
4. Bật Samsung DeX và giữ **Ưu tiên màn hình DeX** bật để ứng dụng tự chọn màn hình ngoài.

## Build từ mã nguồn

1. Cài JDK 17. Trong Android Studio SDK Manager, cài Android SDK Platform 35, Android Build Tools 35.0.0 và NDK 27.2.12479018. Đặt `ANDROID_HOME` hoặc cấu hình `sdk.dir` trong `local.properties`.
2. Tải riêng S Pen Remote SDK 1.0.1 từ Samsung Developer. Tạo thư mục `app/libs/` và giải nén `spenremote-v1.0.1.jar` cùng `sdk-v1.0.0.jar` vào đó. Việc sử dụng SDK tuân theo điều khoản của Samsung. [Tải Samsung S Pen Remote SDK](https://developer.samsung.com/galaxy-spen-remote/download.html)
3. Từ thư mục gốc của dự án, chạy Gradle Wrapper để build APK, chạy kiểm thử và lint. Wrapper dùng Gradle 8.10.2 và lấy Shizuku API 13.1.5 từ Maven Central.

```bash
bash ./gradlew -PrequireSpenSdk=true :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```

Trên Windows, dùng `gradlew.bat` với cùng tham số. APK ký debug nằm tại `app/build/outputs/apk/debug/app-debug.apk`. Khi chưa cài JAR Samsung, có thể bỏ `-PrequireSpenSdk=true` để build bản chẩn đoán và kiểm tra chuột ảo.

## Thao tác

- **Tự chạy theo khe bút.** Khi dịch vụ theo dõi nhận tín hiệu rút S Pen, ứng dụng tự bắt đầu phiên. Khi cắm lại, ứng dụng ngắt SDK và đóng chuột ảo, còn dịch vụ theo dõi tiếp tục chờ lần rút kế tiếp. Sau khi khởi động máy, Android có thể khởi chạy lại dịch vụ theo dõi. Shizuku vẫn cần chạy bằng ADB shell. Khi giao diện ứng dụng đang đóng, SDK Samsung dùng một cửa sổ trong suốt trên màn hình điện thoại để kết nối. Bạn vẫn có thể mở giao diện cài đặt trên DeX từ biểu tượng ứng dụng. Việc nhận dữ liệu S Pen khi cửa sổ chuyển xuống nền phụ thuộc vào One UI. [Câu hỏi thường gặp về Samsung S Pen Remote SDK](https://developer.samsung.com/galaxy-spen-remote/faq.html)
- **Rê.** Khi phiên đang hoạt động, thả nút và rê bút chậm để chỉnh chính xác, quơ nhanh để đi xa. Nếu One UI chỉ cung cấp mẫu chuyển động khi giữ nút, ứng dụng chỉ di chuyển được khi nhận những mẫu đó.
- **Chuột trái.** Bấm nhanh một lần để nhấp. Giữ yên khoảng 0,26 giây để giữ nút trái, sau đó rê để kéo và nhả nút bút để thả.
- **Chuột phải.** Bấm nhanh một lần, rồi bấm lần hai trong khoảng 0,28 giây và giữ. Ứng dụng nhận cả hai lần bấm như một cử chỉ.
- **Cuộn và điều hướng.** Bật **Cuộn và điều hướng** hoặc bấm **Cuộn** trong thông báo. Giữ nút rồi rê lên để cuộn xuống, rê xuống để cuộn lên. Quét ngang sang trái để gửi Back, sang phải để gửi Next. Nhả nút trước mỗi lần điều hướng mới. Ứng dụng đang mở quyết định cách xử lý hai nút chuột này.
- **Chế độ chờ.** Sau 3 giây không rê hay bấm nút, ứng dụng luân phiên nghỉ 0,6 giây và nghe chuyển động 0,6 giây. Khi nhận chuyển động trở lại hoặc nhận nút bút, ứng dụng nghe liên tục. Sau 15 giây tính từ lần thao tác cuối, ứng dụng hủy đăng ký chuyển động và chỉ nghe nút bút. Bấm một lần để yêu cầu bật lại cảm biến, rồi thả nút và rê bút. Tùy chọn này mặc định bật trong **Màn hình và pin**. [Câu hỏi thường gặp về Samsung S Pen Remote SDK](https://developer.samsung.com/galaxy-spen-remote/faq.html)
- **Màn hình DeX.** Ứng dụng ước tính số inch từ mật độ điểm ảnh vật lý do Android cung cấp. Nếu dữ liệu đó thiếu hoặc giống mật độ giao diện mặc định, ứng dụng dùng độ phân giải màn hình. Hệ số màn hình tăng quãng đường của cú quơ nhanh.
- **Hiệu chỉnh góc 90°.** Bấm **Hiệu chỉnh góc 90°**, giữ nút bút, quét ngang khoảng 90° theo một chiều rồi thả. Ứng dụng dùng tầm đã đo và độ phân giải màn hình đích để tăng quãng rê nhanh, đồng thời giữ quãng rê chậm nhỏ để chỉnh chính xác.
- **Hiệu chỉnh tâm.** Độ nhạy, làm mượt, vùng chống rung, đảo trục và bù trôi nằm trong **Điều chỉnh chuyển động**.
- **Kết nối lại.** Nếu SDK báo ngắt, ứng dụng tự thử lại. Có thể bấm **Kết nối lại S Pen** hoặc **Nối lại bút** trong thông báo phiên. Nếu One UI cũng báo S Pen ngắt kết nối, kiểm tra pin của bút trong **Thao tác không chạm**. [Khắc phục kết nối S Pen](https://www.samsung.com/us/support/troubleshoot/TSG10003504/)

Khi màn hình điện thoại tắt, màn hình DeX đang dùng cần vẫn bật và thiết bị cần còn mở khóa. Việc bút tiếp tục gửi sự kiện khi chạy nền phụ thuộc vào One UI.
