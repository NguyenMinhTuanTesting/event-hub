# Báo cáo audit tổng hợp EventHub

**Kết luận:** các lỗi nghiêm trọng tìm thấy đã được sửa và kiểm chứng trên máy cục bộ. Hệ thống sẵn sàng cho UAT, **chưa sẵn sàng cho production**: chưa chạy Docker, chưa gửi email thật, chưa thử camera trên điện thoại, và còn quyết định nghiệp vụ ảnh hưởng trạng thái vé (Q-01, Q-02).

## Phạm vi

Toàn bộ backend (Spring Boot, 206 file Java), frontend (React), SQL, Docker Compose trên nhánh `main` (`d62f41e`), đối chiếu BRD và SRS. Không xem nhánh `deploy` (`a02ebee`).

## Mức đáp ứng yêu cầu

| Nhóm | Tổng | PASS | PARTIAL | FAIL | NOT IMPLEMENTED | NOT TESTED | BLOCKED |
| --- | --- | --- | --- | --- | --- | --- | --- |
| Chức năng (FR) | 30 | 23 | 7 | 0 | 0 | 0 | 0 |
| Quy tắc nghiệp vụ (BR) | 20 | 18 | 2 | 0 | 0 | 0 | 0 |
| Phi chức năng (NFR) | 10 | 7 | 2 | 0 | 1 | 0 | 0 |
| Công nghệ (BRD §12) | 1 | 0 | 0 | 0 | 0 | 0 | 1 |
| **Tổng** | **61** | **48** | **11** | **0** | **1** | **0** | **1** |

Chi tiết: [REQUIREMENT_TRACEABILITY_MATRIX.md](REQUIREMENT_TRACEABILITY_MATRIX.md).

## Tổng hợp lỗi

| Mức | Đã sửa | Còn lại |
| --- | --- | --- |
| Critical | 2 | 0 |
| High | 10 | 0 |
| Medium | 21 | 0 |
| Low | 6 | 0 |

Đếm theo dòng trong [BUG_FIX_LOG.md](BUG_FIX_LOG.md); một dòng có thể gộp vài lỗi cùng loại. "Còn lại" không gồm các điểm chờ BA quyết định và rủi ro dưới đây.

## Đánh giá theo mảng

| Mảng | Bản gốc | Hiện tại |
| --- | --- | --- |
| Nghiệp vụ | Đủ khung, sai ở nhiều nhánh phụ | Đúng SRS ở các luồng đã test |
| Đồng thời | Bán vượt chỗ | Có test cho đăng ký, thu tiền, check-in, mã phiếu |
| Bảo mật | Khóa JWT trong mã nguồn; token của tài khoản khóa vẫn dùng được | Đã sửa; chưa giới hạn đăng nhập sai |
| Dữ liệu | Seed ghi giờ Việt Nam vào cột hiểu là UTC | Seed đã sửa; dữ liệu cũ không tự sửa |
| Kiểm thử | 6 unit test | 118 test tự động |

## Rủi ro còn lại

| Rủi ro | Mức | Xử lý | Người phụ trách |
| --- | --- | --- | --- |
| Khóa JWT cũ còn trong lịch sử Git | Cao nếu đã deploy bản cũ | Đặt `APP_JWT_SECRET` mới ở mọi môi trường | DevOps |
| Hủy sự kiện: khách vé miễn phí đã check-in không nhận email | Thấp | Q-01 | BA |
| Dò mật khẩu không giới hạn | Trung bình | E-01 | Chủ dự án |
| Nhánh `deploy` có thể xung đột khi gộp | Trung bình | Dev so sánh trước khi merge | Dev lead |
| Thay đổi lớn (275 file), khó review một lần | Trung bình | Review theo từng commit | Dev lead |
