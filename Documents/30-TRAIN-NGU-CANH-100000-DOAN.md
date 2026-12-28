# 30. Train thêm 100.000 đoạn ngữ cảnh

> Làm ngày 28/12/2026, nối tiếp [bộ 50.000 đoạn](29-TRAIN-NGU-CANH-50000-DOAN.md).

## Bộ mới có gì

| | Trước | Sau |
|---|---:|---:|
| Số đoạn | 70.000 | **170.000** |
| Tình huống | 71 | **101** |
| Câu gốc | 7.565 | **10.105** |

- Có 46.935 đoạn dài từ 4 đến 6 lượt: xen lịch, chi tiêu, nợ, thời tiết, giá vàng rồi quay lại chuyện cũ.
- Không đoạn nào trùng hai bộ trước. Không câu cuối nào của tập khóa có trong phần dạy.

## Kết quả trên tập khóa

| | Đúng, hoặc hỏi lại đúng ý | Chưa hiểu | Đổi sai dữ liệu |
|---|---:|---:|---:|
| Bộ 3, bản trước | 88,3% | 138 | 30 (2,1%) |
| Bộ 3, bản này | **92,1%** | 97 | **17 (1,2%)** |
| Bộ 2, trước → sau | 94,1% → **95,6%** | 60 → 40 | 20 → 20 |
| Bộ 1, đợt trước → sau | 94,9% → **95,7%** | 40 → 35 | 13 → 10 |

Bộ 3 chấm 1.435 đoạn khóa chưa từng chấm trước đó. Toàn bộ 12.649 kiểm thử đạt.

## Lỗi phần lõi đã sửa

- “Dạo này hay quên lắm, đừng nhắc vụ đó nữa” từng **bật** nhắc dai.
- “Nhắc mãi nhé” từng bị hiểu là “mai”.
- “Nhầm ngày hết rồi, xóa lịch đó” từng bị lấy làm tên lịch.
- “19h thứ 2 cúng rằm” từng bị dời sang ngày rằm.
- “Nhớ là 75k cơ”, “sửa giá lại 25k” từng thành ghi chú hoặc khoản mới.
- “Bằng lái để ở ngăn kéo” từng làm đổi chỗ cái kéo vừa nói trước đó.
- “Không để nóc tủ lạnh nữa, ở két sắt rồi” từng lưu lại đúng chỗ cũ.

## Còn yếu

- Ghi sai vẫn trên mục tiêu 1%.
- Trong 3.000 việc mới chưa từng dạy, bộ đoán tưởng nhầm 72 câu là câu nói tiếp (đợt trước 46). Phần lõi đọc trước nên phần lớn không gây hại.
- Chưa có hội thoại nhóm và câu nhắn thật. Câu vẫn do mình soạn và máy ghép.

## Tự train tiếp

Sửa `reminder-bot/scripts/context-talk/situations-3`, rồi chạy trong thư mục `reminder-bot`:

```powershell
node scripts/context-talk/build.mjs 100000 --bo3
```

```powershell
node scripts/context-talk/train.mjs --loi
```

```powershell
mvn -q "-Dskip.frontend=true" -DskipTests test-compile
```

```powershell
node scripts/context-talk/score.mjs do 7 --bo3
```
