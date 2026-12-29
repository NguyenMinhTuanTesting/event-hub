# Bàn giao

## Trạng thái

- Nhánh cục bộ `audit/event-hub-comprehensive-review`, tạo từ `main` (`d62f41e`). **Chưa push, chưa tạo PR** theo chỉ đạo tập trung chạy cục bộ trước.
- Chạy cục bộ: xem [README](../README.md). Tài khoản demo giữ nguyên.

## Cần làm khi nhận bàn giao

1. Đặt `APP_JWT_SECRET` (tối thiểu 32 byte) ở mọi môi trường. Để trống thì khởi động lại là mọi người phải đăng nhập lại.
2. Database đã có dữ liệu: sao lưu, rồi chạy **một lần** `docs/sql/migrations/2026-12-audit-review.sql` trước khi khởi động bản mới. Database mới thì dùng `schema.sql`, không cần chạy.
3. Sự kiện demo từ seed cũ hiển thị lệch +7 giờ. Script không tự sửa vì không phân biệt được với dữ liệu đã nhập lại.
4. Bản công khai phải bật profile `mail`. Ở profile mặc định, email chỉ ghi ra log, kể cả link đặt lại mật khẩu.
5. Windows báo `Unable to establish loopback connection`: xem README.

## Thay đổi API

| API | Thay đổi |
| --- | --- |
| Mã thông báo | Theo đúng SRS §13; client cũ dựa vào mã cũ phải cập nhật |
| Lỗi nhập liệu | `code = VALIDATION`, `data.errors[] = {field, message}` |
| `PUT /me/password` | Trả token mới, vì token cũ bị thu hồi |
| `POST /admin/users` | Không nhận vai trò ADMIN, ATTENDEE |
| Check-in thất bại | `data` có thêm tên khách và mã vé |
| Số thập phân ở trường số nguyên | Trả 400 thay vì tự cắt |
| Mới | `/events/{id}/reviews`, `/settings/organization`, `/admin/events/{id}/cancel-summary`, `/admin/events/{id}/registrations[/counts\|/export]`, `/cashier/registrations/{code}`, `/ledger/summary`, `/ledger/events` |

Database: `events.start_at`, `end_at` cho phép trống ở bản nháp (kèm ràng buộc CHECK); nhãn `email_logs.reminder_mark` đổi định dạng.

## Cần BA xác nhận

Hành vi hiện tại được giữ theo cách đọc sát tài liệu nhất. Không có điểm nào được coi là đã chốt.

| Mã | Vấn đề | Tài liệu | Hiện tại |
| --- | --- | --- | --- |
| **Q-01** | Vé **miễn phí** đã check-in khi Admin hủy sự kiện có bị hủy và nhận email không? | BR-13: lượt còn lại chuyển Cancelled, gửi email cho tất cả; BRD §8 coi CheckedIn là trạng thái cuối | Giữ "Đã check-in", không gửi email |
| **Q-02** | Sự kiện Hidden qua giờ kết thúc | BRD §8 không có Hidden → Ongoing; BR-15 yêu cầu NoShow | Ở nguyên Hidden, vé vẫn Hợp lệ. Admin phải hiện lại sự kiện |
| Q-03 | Công nghệ | BRD §12 ghi Python + Django; repo là Spring Boot + React | Giữ theo repo |
| Q-04 | Thông báo khi quét vé Waitlisted hoặc NoShow; lượt Waitlisted khi sự kiện kết thúc | SRS không quy định | Từ chối; lượt chờ nằm ở tab "Đang hiệu lực" |
| Q-05 | Tiền phạt khi khách tự hủy trước rồi Admin mới hủy sự kiện | UC-14 và BR-13 diễn đạt khác nhau | Khóa 0đ |
| Q-06 | Link sự kiện online có công khai trước khi có vé không? | Không nêu | Công khai |
| Q-07 | Vắng thêm khi đang bị khóa có gia hạn không? | BR-16 không nêu | Có: tính lại 30 ngày từ hôm vắng gần nhất |
| Q-08 | Đăng sự kiện có giờ bắt đầu đã qua; sự kiện đã kết thúc còn hiện trong danh sách | Không nêu | Cho phép; xếp cuối danh sách |
| Q-09 | Rời danh sách chờ có bị hạn tự hủy không? | UC-10.2 và UC-09 khác nhau | Không bị |
| Q-10 | Mã giao dịch chuyển khoản có bắt buộc không? | UC-14.6 và §12 khác nhau | Không bắt buộc |
| Q-11 | Định dạng mã đăng ký và tài khoản demo | AGENTS.md khác repo | Giữ theo repo |

### Đã quyết định

| Ngày | Nội dung | Người quyết định |
| --- | --- | --- |
| 29/12/2026 | Admin hủy sự kiện thì vé có phí đã check-in được hoàn đủ và nhận EM-08 (phần có phí của Q-01) | Người yêu cầu audit. Cần cập nhật BR-13 và bảng chuyển trạng thái BRD §8: thêm CheckedIn → RefundPending |

## Việc tiếp theo

| Việc | Người phụ trách |
| --- | --- |
| Trả lời Q-01, Q-02 trước UAT | BA |
| Review nhánh, so với `deploy`, quyết định push và merge | Dev lead |
| Chạy Docker, SMTP, HTTPS trên staging | DevOps |
| UAT, camera trên iOS và Android | QA |
