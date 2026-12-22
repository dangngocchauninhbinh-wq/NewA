# Đấu Trường Bỏ Túi (PocketRogue)

Ứng dụng Android (Kotlin + Jetpack Compose + WebView) đóng gói đầy đủ trò chơi **Đấu Trường Bỏ Túi: Rogue** từ kho gốc `PocketRogue`.

## Tính năng được giữ nguyên & nâng cấp cho Android
- Toàn bộ giao diện, lối chơi, hệ thống lưu (`localStorage` / `IndexedDB`) và trình tạo nội dung (quái thú, bóng, vật phẩm, trainer, nền, kỹ năng) từ `index.html`.
- Chọn ảnh sprite, GIF và tệp sao lưu JSON thông qua bộ chọn tệp an toàn của Android (không cần quyền truy cập bộ nhớ rộng).
- Hỗ trợ xuất tệp sao lưu JSON trực tiếp ra bộ nhớ máy qua hộp thoại lưu tệp hệ thống.
- Chế độ toàn màn hình hiện đại, xử lý `alert` / `confirm` / `prompt`, biểu tượng ứng dụng tùy chỉnh và nút Back đưa app xuống nền để tránh thoát nhầm khi đang chơi.

## Tạo APK
- Trong AI Studio: vào menu cài đặt để tải tệp **APK / AAB**.
- Cục bộ: chạy `./gradlew assembleDebug` — tệp APK nằm tại `app/build/outputs/apk/debug/app-debug.apk`.
