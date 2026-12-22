# Nguồn và giấy phép của bộ hội thoại 30 tính năng

Cột "nguồn" trong mỗi file `.psv` ghi rõ từng đoạn lấy từ đâu. "tự soạn" là câu do dự án này viết, tên và số đều giả.

| Mã nguồn | Bộ dữ liệu | Giấy phép | Phần đã dùng |
|---|---|---|---|
| `massive` | [MASSIVE 1.0, tiếng Việt](https://huggingface.co/datasets/AmazonScience/massive), Amazon Science, lấy qua bản [mteb/amazon_massive_intent](https://huggingface.co/datasets/mteb/amazon_massive_intent) | CC BY 4.0 | Chỉ tập train. Tập validation và test giữ làm thước đo |
| `tatoeba` | [Tatoeba](https://tatoeba.org/vi/downloads), câu tiếng Việt của cộng đồng Tatoeba | CC BY 2.0 FR | Câu 12–80 ký tự, chia theo chủ đề |
| `wildchat` | [WildChat-1M](https://huggingface.co/datasets/allenai/WildChat-1M), Allen Institute for AI | ODC-BY 1.0 | Lời người dùng tiếng Việt, đã bỏ câu có tên riêng, liên kết, số dài |
| `sms` | [vietnamese_sms_dataset](https://huggingface.co/datasets/trannguyenthaituan/vietnamese_sms_dataset) | CC BY 4.0 | Tin OTP, ngân hàng, quảng cáo. Chỗ đã che được thay bằng giá trị giả |
| `vietmed` | [VietMed](https://huggingface.co/datasets/leduckhai/VietMed) | MIT | Đoạn chữ của lời nói về bệnh và thuốc |

Thay đổi so với bản gốc: chuẩn hóa khoảng trắng và dấu câu, lọc nội dung không phù hợp, ghép vào sau câu mở đầu tự soạn, gắn việc bot phải làm.

Tải về ngày 23/12/2026. Tạo lại bộ này:

```
node scripts/context-corpus/filter-real.mjs <thư mục tải về> scripts/context-corpus/real
node scripts/context-corpus/build.mjs
```
