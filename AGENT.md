# Hướng dẫn làm việc với ChessGame

ChessGame là ứng dụng Android viết bằng Kotlin, dùng Jetpack Compose và Material 3 trong module `:app`.

- Đọc [Kiến trúc hiện tại](docs/ARCHITECTURE.md) trước khi sửa cấu trúc hoặc luồng chạy.
- Tham khảo [Hướng phát triển gameplay](docs/GAMEPLAY_DESIGN.md) khi triển khai bàn cờ, luật cờ hoặc trạng thái ván đấu.
- Dùng theme hiện có trong `ui/theme` cho giao diện Compose. Khi thêm dependency, quản lý phiên bản trong `gradle/libs.versions.toml`.
- Khi thay đổi hành vi, chạy kiểm tra phù hợp từ thư mục gốc. Dùng `.\gradlew.bat :app:testDebugUnitTest` cho kiểm thử JVM và `.\gradlew.bat :app:assembleDebug` để kiểm tra build. Dùng `.\gradlew.bat :app:connectedDebugAndroidTest` cho kiểm thử thiết bị khi có emulator hoặc thiết bị Android kết nối.
- Cập nhật tài liệu kiến trúc nếu thay đổi làm khác cấu trúc hoặc luồng xử lý. Ghi các thay đổi đáng kể vào [CHANGELOG.md](CHANGELOG.md), theo ngày `YYYY-MM-DD` và đặt ngày mới nhất ở trên cùng.
