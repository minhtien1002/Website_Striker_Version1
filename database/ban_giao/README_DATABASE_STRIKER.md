# Bàn giao Database STRIKER

Cập nhật: 20/12/2026
Phạm vi: schema SQL Server mới nhất của checkout `Website_Striker_Version1`; không chứa dữ liệu bản ghi của khách hàng/đơn hàng.

## Tệp bàn giao

- `Database_STRIKER_Complete_20261220.sql`: script cài mới mới nhất, có đủ schema 29 bảng nhưng không chèn dữ liệu tài khoản, khách hàng, đơn hàng hay dữ liệu mẫu.
- `../DATABASE_BAN_GIAO_STRIKER_20261220.zip`: gói tiện bàn giao gồm script mới nhất, migration, ERD và tài liệu. Gói ZIP là artifact phát hành, không bắt buộc commit; SQL/migration nguồn bên cạnh mới là phần cần đẩy cùng code.
- `migrations/`: các migration phục vụ nâng cấp có kiểm soát; những thay đổi mới nhất gồm tách voucher phí ship (03/12), hoàn thiện quy trình đổi/trả (15/12) và mã HEX màu sắc (20/12).
- `Tai_lieu_tong_hop_he_thong_STRIKER.docx` cùng ERD: tài liệu tham khảo; script SQL, migration và Entity trong mã nguồn là nguồn đối chiếu kỹ thuật.

## Cài mới an toàn

1. Mở SQL Server Management Studio, kết nối SQL Server và chọn `master`.
2. Chỉ chạy `Database_STRIKER_Complete_20261220.sql` trên database mới/dev/test.
3. Nếu `Database_STRIKER_Final` đã tồn tại, script dừng và giữ nguyên database đó; script không xóa hoặc ghi đè dữ liệu.
4. Cấu hình backend trỏ tới `Database_STRIKER_Final` bằng cấu hình môi trường/local của máy.
5. Vì script chỉ tạo schema, hãy khởi tạo dữ liệu danh mục và tài khoản quản trị theo quy trình local/dev riêng trước khi dùng đăng nhập hoặc bán hàng.

Script **không phải** bản sao `.bak` hay bản export dữ liệu live. Không có bản ghi tài khoản/mật khẩu/hash, khách hàng, địa chỉ, giỏ hàng, hóa đơn hoặc đơn hàng; mật khẩu `nvhoang` hiện tại không được đóng gói. Thông tin VNPay và các bí mật triển khai không thuộc gói database này.

## Cấu trúc hiện tại

Script cài mới có 29 bảng: 24 bảng nền, một bảng yêu thích sản phẩm và bốn bảng đổi/trả (gồm nhật ký trạng thái).

| Nhóm | Bảng |
|---|---|
| Tài khoản và khách hàng | `tai_khoan`, `quyen_han`, `nhan_vien`, `khach_hang`, `dia_chi_khach_hang` |
| Sản phẩm | `san_pham`, `chi_tiet_san_pham`, `anh_san_pham`, `thuong_hieu`, `danh_muc`, `chat_lieu`, `mau_sac`, `kich_co`, `khach_hang_san_pham_yeu_thich` |
| Khuyến mại | `dot_giam_gia`, `chi_tiet_dot_giam_gia`, `phieu_giam_gia`, `phieu_giam_gia_ca_nhan` |
| Giỏ hàng, hóa đơn và thanh toán | `gio_hang`, `gio_hang_chi_tiet`, `hoa_don`, `hoa_don_chi_tiet`, `lich_su_hoa_don`, `phuong_thuc_thanh_toan`, `hinh_thuc_thanh_toan` |
| Đổi/trả | `phieu_doi_tra`, `phieu_doi_tra_chi_tiet`, `anh_doi_tra`, `phieu_doi_tra_lich_su` |

Schema bao gồm người nhận và địa chỉ, mã vận đơn/đơn vị vận chuyển, voucher hàng hóa và voucher phí ship tách riêng, snapshot số tiền giảm đã áp dụng, mã HEX màu, yêu thích sản phẩm và nhật ký đổi/trả. Hãng vận chuyển lưu trực tiếp trên hóa đơn, không có bảng riêng.

## Nâng cấp database đang sử dụng

- **Không** chạy script cài mới trên database đang sử dụng. Hãy sao lưu trước, rồi so sánh schema và lịch sử triển khai để chọn migration chưa chạy; không chạy tất cả một cách mù quáng.
- Trình tự lịch sử tham khảo: các migration 10/2026 → người nhận (27/11) → yêu thích/vận đơn (30/11) → thông tin shipper (30/11) → tách voucher ship (03/12) → đổi/trả (06/12) → hoàn thiện nhật ký đổi/trả (15/12) → HEX màu (20/12).
- `migration_20261009_chinh_sua_theo_gop_y.sql`, `20261206_partial_returns.sql` và `20261215_return_workflow_completion.sql` có cập nhật dữ liệu/backfill; phải review trước khi chạy lại. Migration 15/12 chỉ ghi một snapshot trạng thái hiện tại cho phiếu cũ, không tạo lịch sử chuyển trạng thái giả.
- `sua_lech_gio_datetimeoffset.sql` là chuyển đổi dữ liệu thời gian lịch sử, không nằm trong script cài mới và chỉ chạy sau khi đã kiểm tra dữ liệu thật.
- Không dùng các bản dump cũ có lệnh xóa database thay cho script bàn giao an toàn này.

Đã đối chiếu tĩnh số bảng, cột và chuỗi migration trong checkout; không chạy script cài mới hay migration lên database live trong bước đóng gói này.
