# Nhật ký thay đổi

Ghi thay đổi đáng kể theo ngày, dùng định dạng `YYYY-MM-DD` và đặt ngày mới nhất ở trên cùng. Gộp các mục cùng ngày dưới một tiêu đề. Khi cần, nhóm các mục theo **Thêm mới**, **Thay đổi**, **Sửa lỗi** hoặc **Loại bỏ**.

## 2026-12-03

### Thêm mới

- Thêm mô hình ván cờ Kotlin và thế cờ chuẩn với Trắng đi trước.
- Thêm kiểm thử JVM cho vị trí quân trên cả 64 ô và trạng thái ban đầu của ván.
- Thêm bộ luật sinh và áp dụng nước đi hợp lệ, gồm kiểm tra vật cản, bắt quân, an toàn của vua, nhập thành, bắt tốt qua đường và phong cấp.
- Thêm kiểm thử JVM cho quân bị ghim, các cách thoát chiếu và hành vi cập nhật trạng thái sau một nước đi.
- Thêm bàn cờ tương tác cho hai người chơi chung thiết bị, chỉ báo lượt, ô được chọn, đích hợp lệ và hộp thoại phong cấp.
- Thêm kiểm thử ViewModel và kiểm thử Compose cho luồng chạm và đổi lượt.

## 2026-11-30

### Thêm mới

- Thêm yêu cầu hòa theo thế hiện tại hoặc nước dự định ở mốc 3 lần lặp và 50 nước mỗi bên.
- Tự động hòa ở mốc 5 lần lặp, 75 nước mỗi bên hoặc khi xác định được thế cờ chết.
- Thêm nút chơi lại và kiểm thử các luồng khai cuộc, kết thúc ván và chơi lại.
- Lưu ván sau mỗi nước hợp lệ và cho phép tiếp tục khi mở lại ứng dụng, bao gồm quyền nhập thành, bắt tốt qua đường và dữ liệu xét hòa.
- Thêm GitHub Actions để build, kiểm thử, phát hành APK debug theo tag và gửi tổng kết lỗi hằng ngày qua email.

## 2026-11-29

### Thêm mới

- Xác định bên thắng khi chiếu hết và kết quả hòa khi bên tới lượt hết nước hợp lệ mà vua an toàn.
- Hiển thị kết quả trên màn hình ván cờ và khóa bàn cờ khi ván kết thúc.
- Kiểm thử nhập thành, thời hạn bắt tốt qua đường, luồng chọn quân phong cấp và kết thúc ván.

## 2026-11-27

### Thêm mới

- Tạo [AGENT.md](AGENT.md) với hướng dẫn làm việc và các lệnh kiểm tra dự án.
- Ghi lại [kiến trúc Android hiện tại](docs/ARCHITECTURE.md) và [kiến trúc đề xuất cho gameplay](docs/GAMEPLAY_DESIGN.md).
- Khởi tạo nhật ký thay đổi theo ngày.
