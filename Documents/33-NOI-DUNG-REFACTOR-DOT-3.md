# Nội dung bản refactor đợt 3 (29/12/2026)

Gồm các commit từ `0527b98` đến `ce02a88`: 778 tệp thay đổi so với `a8cc290`.
Bot trả lời như cũ, không có lệnh mới và không đổi cấu trúc cơ sở dữ liệu.
Lý do và cách làm nằm ở [kế hoạch 32](32-KE-HOACH-REFACTOR-DOT-3.md).

| Đợt | Commit | Nội dung |
|---|---|---|
| A | `0527b98` | Công cụ chụp câu trả lời để so trước và sau; `CodeRulesTest` đếm thêm hàm nhiều nhánh, dòng dài, lớp cần quá nhiều thành phần, gói gọi vòng |
| B | `713cb7f` `b485820` `19ac389` | Tách cấu hình, việc định kỳ và gộp tài khoản về từng gói; thêm gói `guard`, `messaging`, `ledger`, `feedback`; cụm 31 gói gọi vòng về 0; khoản ghi vào sổ thu chi đi qua `ledger` |
| C | `dc160dc` | Bộ đọc ngày giờ chia thành 20 luật nhỏ có tên |
| D | `202448b` `af719ed` `7946bea` `b726310` `a831e9d` `422f4e5` `3fb3cdc` | Tách các hàm dài về lịch, tiền, nợ, ghi chú, nhóm, thời tiết; thêm 17 service; không còn hàm quá 60 dòng, lớp quá 400 dòng |
| E | `3a19350` `8e1ced8` | Mỗi nhóm nút là một `ButtonHandler`; bỏ `@Lazy`; không còn lớp nào cần quá 10 thành phần |
| F | `11d8354` `c08430f` `787252a` `a7e1bd7` | Chữ và đơn vị có tên, ngắt dòng dài, đặt lại tên 171 hằng, 45 lớp kiểm thử về đúng gói |
| G | `6505449` | `ModuleBoundaryTest` chặn gói gọi vòng và chặn dùng `impl` của gói khác |
| Tài liệu | `ce02a88` | Kết quả đợt 3, quy tắc và công cụ mới trong README |

## Đã kiểm tra trước khi push

- 12.653 kiểm thử, không ca nào hỏng.
- Khoảng 9.000 đoạn hội thoại trả lời giống hệt bản cũ.
- Bộ đọc ngày giờ cho kết quả giống hệt trên 603.307 câu, mỗi câu thử ở 3 thời điểm.
- PostgreSQL 17: 941/941 ca đạt, khởi động được trên bản sao dữ liệu thật.

## Còn lại

- 29 hàm có 21–28 nhánh, 215 hằng tên còn đánh số.
- Bảng `spending_entry` còn được ghi ở hai gói `ledger` và `expense`.
