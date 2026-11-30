# Kiến trúc hiện tại

ChessGame có một module Android Application là `:app`, khai báo trong [settings.gradle.kts](../settings.gradle.kts). Module bật Jetpack Compose và dùng Material 3. [Cấu hình module](../app/build.gradle.kts) đặt `minSdk = 24`, `compileSdk = 37` và `targetSdk = 37`. [Version catalog](../gradle/libs.versions.toml) quản lý phiên bản plugin và thư viện.

## Luồng khởi động

1. [AndroidManifest.xml](../app/src/main/AndroidManifest.xml) khai báo `MainActivity` là activity khởi chạy.
2. [MainActivity.kt](../app/src/main/java/com/example/chessgame/MainActivity.kt) bật edge-to-edge rồi gọi `setContent`.
3. `ChessGameTheme` cung cấp màu và kiểu chữ cho `Scaffold`. `GameScreen` áp dụng phần đệm từ `Scaffold` và hiển thị bàn cờ và nút tiếp tục khi tìm thấy bản lưu.
4. [Theme.kt](../app/src/main/java/com/example/chessgame/ui/theme/Theme.kt) chọn bảng màu sáng hoặc tối theo hệ thống. Từ Android 12, theme mặc định dùng màu động.
## Kiến trúc phần mềm
| Package | Thành phần và trách nhiệm |
|---|---|
| `ui/game` | `GameScreen` và `ChessBoard` hiển thị bàn cờ, lượt đi hoặc kết quả, ô được chọn và các ô đích hợp lệ. `GameViewModel` nhận thao tác chọn ô và phong cấp, rồi phát `GameUiState` qua `StateFlow`. |
| `game` | `Position` chứa bàn cờ, bên tới lượt, quyền nhập thành, ô đích bắt tốt qua đường và bộ đếm nửa nước. `GameState` giữ thế cờ hiện tại, số lần xuất hiện của từng thế cờ và kết quả. `DeadPosition` kiểm tra các thế có thể chứng minh rằng không bên nào chiếu hết được. Package dùng Kotlin thuần để kiểm thử trên JVM. |
| `data/game` | `LocalGameRepository` đọc và ghi một bản lưu có phiên bản trong bộ nhớ riêng của ứng dụng. `GameSaveCodec` lưu thế cờ, bộ đếm nửa nước, số lần lặp và kết quả hòa theo yêu cầu. |

![Sơ đồ luồng dữ liệu của kiến trúc gameplay](images/mermaid-diagram.png)

## Mã nguồn và kiểm thử

| Đường dẫn | Vai trò |
| --- | --- |
| `app/src/main/java/com/example/chessgame/` | Activity khởi chạy và gắn `GameViewModel` với màn hình ván cờ. |
| `app/src/main/java/com/example/chessgame/ui/theme/` | Cấu hình theme, bảng màu và kiểu chữ. |
| `app/src/main/res/` | Tài nguyên Android, gồm nhãn ứng dụng, biểu tượng và cấu hình sao lưu. |
| `app/src/test/` | Kiểm thử JVM cho mô hình, luật cờ và thao tác chọn ô. |
| `app/src/androidTest/` | Kiểm thử Compose cho đổi lượt, phong cấp, kết thúc ván, yêu cầu hòa và chơi lại trên thiết bị. |

Package `game` đã có các kiểu `Square`, `Piece`, `Move`, `Position` và `GameState`. Gọi `GameState.initial()` để tạo thế cờ chuẩn với 32 quân và Trắng đi trước. Kiểm thử JVM đối chiếu cả 64 ô và dữ liệu đi kèm thế cờ ban đầu.

`ChessRules.legalMoves()` sinh nước đi cho bên tới lượt, kiểm tra vật cản và mô phỏng bàn cờ để loại các nước khiến vua bị chiếu. `ChessRules.play()` tạo trạng thái mới và đổi lượt khi nước đi hợp lệ. Bộ luật xử lý nhập thành, bắt tốt qua đường và phong cấp. Khi bên tới lượt hết nước hợp lệ, vua bị chiếu dẫn đến chiếu hết và phần thắng thuộc về đối thủ. Vua an toàn dẫn đến hòa hết nước. `ChessRules.play()` giữ nguyên trạng thái khi nước đi sai hoặc ván đã kết thúc.

`MainActivity` giữ `GameViewModel` qua các lần đổi cấu hình. `GameScreen` theo dõi trạng thái theo lifecycle. Hai người chơi trên cùng thiết bị bằng cách lần lượt chọn quân của bên tới lượt rồi chạm ô đích được tô. Khi tốt tới hàng cuối, ViewModel chờ người chơi chọn hậu, xe, tượng hoặc mã trước khi đi quân và đổi lượt. Khi ván kết thúc, màn hình thay chỉ báo lượt bằng kết quả và vô hiệu hóa các ô trên bàn cờ. Nút chơi lại tạo thế khai cuộc với lượt Trắng và khởi tạo lại bộ đếm cùng lịch sử lặp thế. Khi có nước hợp lệ, yêu cầu hòa hợp lệ hoặc ván mới, ViewModel chờ repository ghi xong rồi mới công bố trạng thái mới. Repository ghi và đồng bộ tệp tạm cùng thư mục, sau đó dùng đổi tên nguyên tử để thay bản lưu. Khi mở lại, ViewModel đọc bản lưu trên luồng I/O và chờ người chơi bấm **Continue game**. Bàn cờ, lượt, quyền nhập thành, ô bắt tốt qua đường và dữ liệu xét hòa được khôi phục. Lựa chọn ô và các hộp thoại đang mở chỉ thuộc phiên hiện tại.

Theo [Luật FIDE, Điều 5.2 và Điều 9](https://handbook.fide.com/chapter/E012023), yêu cầu hòa hợp lệ ở lần thứ ba hoặc sau 50 nước mỗi bên không đi tốt hay bắt quân. Bên tới lượt có thể yêu cầu theo thế hiện tại hoặc khai báo nước hợp lệ sẽ đạt ngưỡng. Ứng dụng giữ nguyên bàn cờ khi chấp nhận nước khai báo. Lần thứ năm và mốc 75 nước mỗi bên tự động kết thúc ván, với chiếu hết được ưu tiên ở mốc 75 nước. Khi so thế lặp, bộ luật đối chiếu quân và ô, bên tới lượt, quyền nhập thành và khả năng bắt tốt qua đường hợp lệ.

Bộ nhận diện thế cờ chết chứng minh các trường hợp thiếu quân, tường tốt bị khóa vĩnh viễn, và một số chuỗi nước bắt buộc. Bộ nhận diện có thể bỏ sót thế cờ chết phức tạp cần phân tích nhiều nhánh. Xem [Hướng phát triển gameplay](GAMEPLAY_DESIGN.md) để biết luồng xử lý dự kiến.
