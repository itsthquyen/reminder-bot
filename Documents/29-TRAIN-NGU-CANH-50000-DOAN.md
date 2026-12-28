# 29. Train thêm 50.000 đoạn ngữ cảnh

> Làm ngày 28/12/2026 trên nhánh `train-ngu-canh`, nối tiếp [bộ 20.000 đoạn](27-KE-HOACH-TRAIN-NGU-CANH-20000-DOAN.md). Đã gộp vào `develop` và deploy cùng ngày. Nối tiếp ở [30](30-TRAIN-NGU-CANH-100000-DOAN.md).

## Bộ mới có gì

| | Bộ 1 | Bộ 1 và 2 |
|---|---:|---:|
| Số đoạn | 20.000 | **70.000** |
| Tình huống | 37 | **71** |
| Câu gốc | 3.417 | **7.565** |
| Việc nói tiếp bộ đoán biết | 37 | **62** |

- Không đoạn nào của bộ 2 trùng bộ 1. Không câu cuối nào của tập khóa có trong phần dạy.
- Mỗi đoạn có 2 đến 4 lượt: 21.606 đoạn hai lượt, 23.603 đoạn ba lượt, 4.791 đoạn bốn lượt.
- **Việc mới:** lùi hoặc sớm hơn một khoảng, đổi tên, lặp hằng tuần, thêm hoặc bớt tiền, trả một phần nợ, vay thêm, giá vàng sang đô la, tin nhắn ngắn hơn hay lịch sự hơn, đọc lại nhật ký, thêm phút tập trung, ngừng thuốc, đóng tiền phòng.
- **Hoàn cảnh mới:** bot nhớ chuyện nói trước đó dù đã rẽ sang chuyện khác, và nhớ chiều nợ để hiểu “trả rồi” là ai trả ai.

## Kết quả

Bot chạy cả đoạn hội thoại rồi so dữ liệu thật. Hai dòng đầu dùng cùng mã nguồn, chỉ khác bộ đoán.

| Tập khóa | Đúng, hoặc hỏi lại đúng ý | Chưa hiểu | Đổi sai dữ liệu |
|---|---:|---:|---:|
| Bộ 2, bộ đoán cũ | 89,6% | 114 đoạn | 27 đoạn |
| Bộ 2, bộ đoán mới, lần chấm đầu | 93,8% | 59 | 26 |
| Bộ 2, sau khi sửa thêm một lỗi | **94,2%** | 59 | **20 (1,5%)** |
| Bộ 1, trước đợt này | 93,6% | 49 | 17 |
| Bộ 1, sau đợt này | **94,9%** | 40 | **13 (1,3%)** |

Bộ 2 chấm 1.361 đoạn, bằng một phần tư tập khóa. Bộ 1 chấm 1.039 đoạn, như các lần trước. Toàn bộ **12.543** kiểm thử đạt.

**Train giúp hiểu nhiều hơn, còn ghi sai giảm là nhờ sửa phần lõi.** Số đoạn chưa hiểu giảm một nửa khi đổi bộ đoán, nhưng số đoạn ghi sai gần như không đổi (27 còn 26).

## Lỗi của phần lõi tìm ra nhờ bộ mới

- “Khoản nợ lúc nãy là 250k” nói sau khi ghi cà phê từng sửa nhầm khoản cà phê.
- “Không phải két sắt, để ở balo” từng nhặt đúng chỗ vừa bị phủ định.
- “Bạn mình mua có 40k” từng bị ghi thành khoản chi của mình.
- “Dịch qua sang thứ 2” từng làm mất giờ hẹn, vì “sang” bị hiểu là buổi sáng.
- “Đổi tên thành chuyển nhà” từng mất chữ “nhà”.
- “Lưu đúng chưa, đọc lại coi” từng bị lưu thành ghi chú.
- “Ok bạn”, “hay quá” từng bị trả lời “mình chưa thấy thời gian”.

## Còn yếu

- **Ghi sai chưa xuống dưới 1%.**
- **Chưa có hội thoại nhóm, chưa có đoạn dài hơn 4 lượt.**
- **Câu do mình soạn và máy ghép,** chưa có câu nhắn thật. Đây là thứ đáng bổ sung nhất, hơn là thêm số dòng.
- Việc mới dễ lẫn với lời kể, như “sếp hay đến trễ 30 phút”, thì bot hỏi “ý bạn là…?” chứ không tự làm.
- Trong 3.000 việc mới chưa từng dạy, bộ đoán tưởng nhầm 46 câu là câu nói tiếp. Phần lõi đọc trước nên phần lớn không gây hại.

## Tự train tiếp

Sửa các tệp trong `reminder-bot/scripts/context-talk/situations-2`, rồi chạy trong thư mục `reminder-bot`:

```powershell
node scripts/context-talk/build.mjs 50000 --bo2
```

```powershell
node scripts/context-talk/train.mjs --loi
```

```powershell
mvn -q "-Dskip.frontend=true" -DskipTests test-compile
```

```powershell
node scripts/context-talk/score.mjs do 4 --bo2
```

Thêm tình huống mới thì chạy `score.mjs day 33 --bo2 --hoan-canh` để lấy hoàn cảnh bot thật sự nhớ, rồi train lại. Tắt nhanh bộ đoán bằng `CONTEXT_GUESS_ENABLED=false`.
