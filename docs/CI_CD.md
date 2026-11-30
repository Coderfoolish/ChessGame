# CI/CD ChessGame

GitHub Actions build APK debug và chạy unit test JVM khi mở pull request vào
`master`, push lên `master`, push tag bắt đầu bằng `v`, hoặc chạy thủ công
workflow **Android CI/CD**. Tải APK và báo cáo kiểm thử từ mục **Artifacts** của
lần chạy tương ứng.

Để phân phối một bản debug, push tag như `v1.0.1` từ commit muốn phát hành.
Khi build và kiểm thử đạt, workflow đính kèm APK vào GitHub Releases dưới dạng
pre-release. Đây là APK ký debug cho mục đích thử nghiệm nội bộ.

## Email lúc 7 giờ sáng

Trong GitHub **Settings → Secrets and variables → Actions**, đặt:

- Variable `CI_REPORT_TO` thành địa chỉ Gmail nhận báo cáo.
- Secret `CI_SMTP_USERNAME` thành địa chỉ Gmail gửi thư.
- Secret `CI_SMTP_APP_PASSWORD` thành mật khẩu ứng dụng của tài khoản gửi.
  Tài khoản gửi cần bật xác minh hai bước và được phép tạo mật khẩu ứng dụng.

Lịch chạy dùng 00:00 UTC, tương ứng 07:00 giờ Việt Nam. GitHub có thể chạy
workflow trễ khi hàng đợi bận. Workflow gửi tổng kết của các lượt Android CI/CD
kết thúc trong 24 giờ trước lúc chạy, kèm phần cuối log lỗi cho tối đa 10 lượt
và liên kết đến mọi lượt lỗi trong khoảng đó. Báo cáo vẫn được gửi khi có 0 lỗi.

Sau khi các workflow có mặt trên nhánh mặc định, dùng **Actions → Daily CI/CD
email → Run workflow** để xác minh mail đến hộp thư. Log chi tiết vẫn có thể xem
từ trang của từng lượt chạy.
