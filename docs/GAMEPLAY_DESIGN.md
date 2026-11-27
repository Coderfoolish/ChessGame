# Hướng phát triển gameplay

Tài liệu này mô tả kiến trúc đề xuất cho gameplay. Xem [Kiến trúc hiện tại](ARCHITECTURE.md) để tra cứu phần đã triển khai.

## Phân chia trách nhiệm

| Thành phần | Trách nhiệm đề xuất |
| --- | --- |
| Giao diện Compose | Hiển thị bàn cờ 8×8, quân cờ, ô đang chọn, nước đi hợp lệ và kết quả. Chuyển thao tác của người chơi thành sự kiện. |
| ViewModel ván đấu | Quản lý lựa chọn trên bàn cờ và phát trạng thái UI bất biến. Chuyển yêu cầu đi quân cho bộ luật và cập nhật UI từ kết quả. |
| Mô hình và luật cờ | Dùng Kotlin thuần để biểu diễn bàn cờ, lượt đi và trạng thái ván. Kiểm tra nước đi và trả về trạng thái mới khi nước đi hợp lệ. |

Có thể đặt các thành phần trong module `:app`, với `ui/game` dành cho giao diện và ViewModel, còn `game` dành cho mô hình và luật cờ. Phần luật cờ độc lập với Android và Compose để có thể kiểm thử trên JVM.

## Luồng xử lý một nước đi

1. Người chơi chọn quân và ô đích. Giao diện chuyển thao tác cho ViewModel.
2. ViewModel yêu cầu bộ luật kiểm tra nước đi dựa trên trạng thái hiện tại.
3. Nếu hợp lệ, bộ luật trả về trạng thái ván mới và ViewModel phát trạng thái UI tương ứng. Nếu không hợp lệ, vị trí quân và lượt đi giữ nguyên.
4. Compose hiển thị lại bàn cờ, lượt đi và kết quả từ trạng thái UI.

Khi bổ sung luật, viết kiểm thử JVM cho các nước đi hợp lệ và không hợp lệ, trường hợp vua bị chiếu và các nước đi đặc biệt được triển khai. Dùng kiểm thử Compose cho luồng chọn quân, chọn ô đích và hiển thị kết quả khi giao diện bàn cờ đã có.
