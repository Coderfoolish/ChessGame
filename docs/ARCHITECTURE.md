# Kiến trúc hiện tại

ChessGame có một module Android Application là `:app`, khai báo trong [settings.gradle.kts](../settings.gradle.kts). Module bật Jetpack Compose và dùng Material 3. [Cấu hình module](../app/build.gradle.kts) đặt `minSdk = 24`, `compileSdk = 37` và `targetSdk = 37`. [Version catalog](../gradle/libs.versions.toml) quản lý phiên bản plugin và thư viện.

## Luồng khởi động

1. [AndroidManifest.xml](../app/src/main/AndroidManifest.xml) khai báo `MainActivity` là activity khởi chạy.
2. [MainActivity.kt](../app/src/main/java/com/example/chessgame/MainActivity.kt) bật edge-to-edge rồi gọi `setContent`.
3. `ChessGameTheme` cung cấp màu và kiểu chữ cho `Scaffold`. `Greeting` áp dụng phần đệm từ `Scaffold` và hiển thị “Hello Android!”.
4. [Theme.kt](../app/src/main/java/com/example/chessgame/ui/theme/Theme.kt) chọn bảng màu sáng hoặc tối theo hệ thống. Từ Android 12, theme mặc định dùng màu động.
## Kiến trúc phần mềm
| Package | Thành phần và trách nhiệm |
|---|---|
| `ui/game` | `GameScreen` và `ChessBoard` hiển thị bàn cờ, lượt đi và kết quả. `GameViewModel` nhận thao tác chọn ô, phong cấp và chơi lại, rồi phát `GameUiState` qua `StateFlow`. |
| `game` | `Position` chứa bàn cờ, bên tới lượt, quyền nhập thành, ô đích bắt tốt qua đường và bộ đếm nửa nước. `GameState` giữ thế cờ hiện tại. Package dùng Kotlin thuần để kiểm thử trên JVM. |
| `data/game` | Bổ sung khi triển khai lưu ván. Repository lưu và phục hồi ván đang chơi, bao gồm lịch sử cần để xét lặp thế cờ sau khi mở lại ứng dụng. |

![Sơ đồ luồng dữ liệu của kiến trúc gameplay](images/mermaid-diagram.png)

## Mã nguồn và kiểm thử

| Đường dẫn | Vai trò |
| --- | --- |
| `app/src/main/java/com/example/chessgame/` | Activity khởi chạy, composable chào mừng và Compose Preview. |
| `app/src/main/java/com/example/chessgame/ui/theme/` | Cấu hình theme, bảng màu và kiểu chữ. |
| `app/src/main/res/` | Tài nguyên Android, gồm nhãn ứng dụng, biểu tượng và cấu hình sao lưu. |
| `app/src/test/` | Kiểm thử JVM mẫu. |
| `app/src/androidTest/` | Kiểm thử thiết bị mẫu. |

Ứng dụng hiện ở màn hình chào mừng. Package `game` đã có các kiểu `Square`, `Piece`, `Move`, `Position` và `GameState`. Gọi `GameState.initial()` để tạo thế cờ chuẩn với 32 quân và Trắng đi trước. Kiểm thử JVM đối chiếu cả 64 ô và dữ liệu đi kèm thế cờ ban đầu.

`ChessRules.legalMoves()` sinh nước đi cho bên tới lượt, kiểm tra vật cản và mô phỏng bàn cờ để loại các nước khiến vua bị chiếu. `ChessRules.play()` tạo trạng thái mới và đổi lượt khi nước đi hợp lệ. Nếu nước đi sai, hàm trả về trạng thái gốc. Bộ luật xử lý cả nhập thành, bắt tốt qua đường và phong cấp.

Các dòng `ui/game` và `data/game` trong bảng trên mô tả thiết kế dự kiến. Lịch sử và kết quả ván thuộc các bước tiếp theo. Xem [Hướng phát triển gameplay](GAMEPLAY_DESIGN.md) để biết luồng xử lý dự kiến.
