# Kiến trúc hiện tại

ChessGame có một module Android Application là `:app`, khai báo trong [settings.gradle.kts](../settings.gradle.kts). Module bật Jetpack Compose và dùng Material 3. [Cấu hình module](../app/build.gradle.kts) đặt `minSdk = 24`, `compileSdk = 37` và `targetSdk = 37`. [Version catalog](../gradle/libs.versions.toml) quản lý phiên bản plugin và thư viện.

## Luồng khởi động

1. [AndroidManifest.xml](../app/src/main/AndroidManifest.xml) khai báo `MainActivity` là activity khởi chạy.
2. [MainActivity.kt](../app/src/main/java/com/example/chessgame/MainActivity.kt) bật edge-to-edge rồi gọi `setContent`.
3. `ChessGameTheme` cung cấp màu và kiểu chữ cho `Scaffold`. `Greeting` áp dụng phần đệm từ `Scaffold` và hiển thị “Hello Android!”.
4. [Theme.kt](../app/src/main/java/com/example/chessgame/ui/theme/Theme.kt) chọn bảng màu sáng hoặc tối theo hệ thống. Từ Android 12, theme mặc định dùng màu động.

## Mã nguồn và kiểm thử

| Đường dẫn | Vai trò |
| --- | --- |
| `app/src/main/java/com/example/chessgame/` | Activity khởi chạy, composable chào mừng và Compose Preview. |
| `app/src/main/java/com/example/chessgame/ui/theme/` | Cấu hình theme, bảng màu và kiểu chữ. |
| `app/src/main/res/` | Tài nguyên Android, gồm nhãn ứng dụng, biểu tượng và cấu hình sao lưu. |
| `app/src/test/` | Kiểm thử JVM mẫu. |
| `app/src/androidTest/` | Kiểm thử thiết bị mẫu. |

Ứng dụng hiện ở màn hình chào mừng. Bàn cờ, luật di chuyển, trạng thái ván đấu, điều hướng và lưu ván chưa được triển khai. Xem [Hướng phát triển gameplay](GAMEPLAY_DESIGN.md) để biết cách tổ chức mã khi thêm gameplay.
