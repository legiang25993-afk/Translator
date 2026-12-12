# Offline Translator — Ứng dụng Dịch Ngoại Tuyến cho Android

Ứng dụng dịch thuật chạy **100% ngoại tuyến (offline)** trên thiết bị Android, xây dựng bằng **Kotlin**, **Jetpack Compose (Material 3)** và **Google ML Kit On-Device AI**.

## Tính năng chính
- **Dịch văn bản ngoại tuyến hoàn toàn**: Sử dụng mô hình dịch máy trên thiết bị (Google ML Kit Translate), không cần kết nối mạng sau khi đã tải gói ngôn ngữ (~30 MB/ngôn ngữ).
- **Dịch qua Camera & Ảnh (Offline OCR)**: Chụp ảnh trực tiếp hoặc chọn ảnh từ thư viện để trích xuất văn bản hoàn toàn ngoại tuyến (hỗ trợ chữ Latinh/Tiếng Việt, Tiếng Trung, Tiếng Nhật, Tiếng Hàn) và tự động dịch ngay lập tức.
- **Nhập giọng nói ngoại tuyến (Offline Voice Input)**: Nhập văn bản bằng giọng nói với cờ ưu tiên nhận diện ngoại tuyến (`EXTRA_PREFER_OFFLINE`), tự động dịch ngay sau khi nói.
- **Tự động phát hiện ngôn ngữ (Offline)**: Nhận diện ngôn ngữ đầu vào ngay trên máy với ML Kit Language ID.
- **Quản lý gói ngôn ngữ**: Tải mới hoặc xóa gói ngôn ngữ ngay trong ứng dụng, có tùy chọn chỉ tải qua Wi-Fi.
- **Đọc văn bản (Text-to-Speech)**, **Lịch sử & Yêu thích** lưu nội bộ.

## Cách 1: Tự động tạo file `.apk` bằng GitHub Actions (Không cần máy tính)
1. Tạo một tài khoản miễn phí tại [github.com](https://github.com) và tạo một kho lưu trữ (Repository) mới (Public hoặc Private đều được).
2. Giải nén tệp `OfflineTranslatorAndroid.zip`, sau đó tải **toàn bộ các tệp và thư mục bên trong** `OfflineTranslatorAndroid/` (bao gồm cả thư mục `.github/workflows/build-apk.yml`) lên nhánh `main` của kho lưu trữ.
3. Chuyển sang tab **Actions** trên GitHub → chọn quy trình **Build Android APK** (nếu chưa tự chạy, nhấn **Run workflow**).
4. Chờ khoảng 2–3 phút cho đến khi hiện dấu tích xanh (✓).
5. Bấm vào lượt chạy vừa xong → kéo xuống mục **Artifacts** → tải tệp `OfflineTranslator-APK` về điện thoại.
6. Giải nén tệp vừa tải sẽ có `app-debug.apk` → mở lên để cài đặt (bật cho phép cài ứng dụng từ nguồn không xác định nếu Android yêu cầu).

## Cách 2: Biên dịch bằng Android Studio trên máy tính
1. Giải nén tệp `OfflineTranslatorAndroid.zip` và mở thư mục `OfflineTranslatorAndroid` bằng **Android Studio** (Ladybug trở lên, JDK 17).
2. Chờ Gradle đồng bộ xong, sau đó nhấn **Run (▶)** để cài trực tiếp qua cáp USB, hoặc chọn **Build → Build Bundle(s) / APK(s) → Build APK(s)** để xuất `app/build/outputs/apk/debug/app-debug.apk`.

## Thiết lập để dùng 100% Offline sau khi cài
1. **Gói dịch văn bản**: Mở ứng dụng (khi có mạng lần đầu), vào tab **Gói ngôn ngữ** và tải các ngôn ngữ bạn cần.
2. **Dịch Camera / Ảnh (OCR)**: Đã đóng gói sẵn trong APK — dùng offline ngay mà không cần tải thêm.
3. **Nhập giọng nói Offline**: Trên điện thoại Android, vào **Cài đặt → Hệ thống → Ngôn ngữ & nhập liệu → Nhập liệu bằng giọng nói của Google → Nhận dạng giọng nói ngoại tuyến** và tải gói ngôn ngữ muốn nói.
