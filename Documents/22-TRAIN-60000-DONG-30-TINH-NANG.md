# 22 · Train 60.000 dòng cho 30 tính năng

> Làm ngày 23/12/2026, nối tiếp [kế hoạch 20](20-KE-HOACH-TRAIN-30000-DONG.md). Đang nằm trên máy này, chưa đưa lên VPS.

## Kết quả

Chấm trên 4.868 đoạn thuộc các cách nói **không dùng để dạy**:

| | Trước | Sau |
|---|---:|---:|
| Hiểu ngay | 13% | 14% |
| Hỏi lại, trong các nút có đúng việc cần làm | 0% | 38% |
| **Cộng lại** | **13%** | **52%** |
| Hỏi lại nhưng không nút nào đúng | 0% | 18% |
| Bó tay | 80% | 23% |
| Ghi hoặc làm sai việc | 334 đoạn | 306 đoạn |

Câu nói chuẩn của 30 tính năng và 5.007 câu thật vẫn giữ điểm cũ; bài 12 kiểu nói giảm nhẹ từ 87% xuống 85%. Các câu trong đề đo do mình viết, nên con số này cho biết hướng tăng, chưa phải điểm với người dùng thật.

**Theo tính năng, sau khi train**

| Khá (từ 65%) | Trung bình (45–64%) | Yếu (dưới 45%) |
|---|---|---|
| 28 Cài web 82% · 23 Báo mưa 77% · 03 Nhắc theo trời 76% · 25 Soạn tin 73% · 11 Chi bất thường 70% · 05 Xe 68% · 29 Giọng nói 68% · 30 AI 68% | 02 · 20 · 06 · 07 · 18 · 24 · 13 · 08 · 12 · 16 · 15 · 10 · 09 | 14 Ngân hàng tự động 41% · 04 Nối lịch 41% · 19 Danh sách chung 37% · 22 Giá vàng 33% · 21 Thẻ ôn 30% · 26 Bình chọn 27% · 01 Nhắc dai 14% · 17 Nhật ký 7% · 27 Quỹ nhóm 1% |

## 60.000 dòng gồm gì

- **Mỗi tính năng 2.000 dòng,** có câu mở đầu làm ngữ cảnh, câu cuối nói theo 10 kiểu. Không dòng nào trùng nhau.
- **3.406 câu gốc:** 2.292 câu mới viết, 1.114 câu của bộ 33.000 đoạn cũ được nói lại theo kiểu khác. Mỗi câu dùng tối đa 20 lần.
- **Một phần mười câu gốc mới để riêng để đo.** Phần đề cất riêng của bộ cũ không được dùng để dạy.

## Bot làm gì khác

- Đang nói dở một tính năng mà câu kế tiếp tính năng không hiểu, bot đoán xem đó là việc nào **trong tính năng đó**, rồi đưa tối đa 3 câu chuẩn để bấm. Ví dụ đang nói tiền trọ mà nhắn "một đứa mấy tiền vậy".
- Có đổi dữ liệu thì luôn phải bấm. Chỉ câu xem mà rất chắc mới trả lời luôn.
- Số trong nút là số người dùng nói, không phải số trong câu mẫu.
- Phần lõi luôn được hiểu trước. Bộ đoán chỉ xen khi lõi chịu thua hoặc trả lời lửng.

## Còn yếu, vì sao

- **Món trong nhóm chat (19, 26, 27) chưa dùng bộ đoán.** Nhóm đông người nói chuyện, bot hỏi lại nhiều sẽ thành phiền. Muốn làm thì chỉ nên hỏi khi có người gọi tên bot.
- **Nhật ký:** đang mở nhật ký thì câu nào cũng giống bài viết, bot khó biết đâu là lệnh.
- **Nhắc dai:** sau khi đặt lịch thường, bot không biết câu kế tiếp nói về nhắc dai.
- **Từ đồng nghĩa hẳn** như "offline" với "mất mạng": bộ đoán chỉ biết khi từng thấy trong câu dạy. Vì vậy câu thật của người dùng quý hơn câu do máy ghép.

## Chạy lại

Trong thư mục `reminder-bot`:

```
node scripts/feature-talk/build.mjs
node scripts/intent-model/train.mjs
```

Câu gốc nằm ở `scripts/feature-talk/shapes`, câu chuẩn cho từng việc ở `src/main/resources/model/feature-commands.tsv` (tự sinh). Tắt cả hai bộ đoán bằng `PHRASE_GUESS_ENABLED=false`.
