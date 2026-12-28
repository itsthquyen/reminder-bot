# 27 · Kế hoạch train ngữ cảnh: 20.000 đoạn hội thoại

> Lập ngày 28/12/2026 trên mã nguồn `e631b8a`, nối tiếp [kế hoạch 20](20-KE-HOACH-TRAIN-30000-DONG.md) và [kết quả 22](22-TRAIN-60000-DONG-30-TINH-NANG.md).
> **Đã train đủ 20.000 đoạn trong ngày**, trên nhánh `train-ngu-canh`. Đã gộp vào `develop` và deploy cùng ngày.

## Đợt sửa ghi sai, làm sau khi train

Cùng cách chấm và cùng số đoạn như bảng “Kết quả” bên dưới:

| | Đúng, hoặc hỏi lại đúng ý | Chưa hiểu | Đổi sai dữ liệu |
|---|---:|---:|---:|
| Tập khóa, vừa train xong | 87,1% | 84 đoạn | 50 đoạn (4,8%) |
| Tập khóa, sau khi sửa | **93,6%** | 49 | **17 (1,6%)** |
| Nửa tập khóa chưa từng chấm | **93,2%** | 57 | **14 (1,3%)** |

Tập đo còn 1 đoạn sai, nhưng các lỗi được sửa theo chính tập đó nên đừng lấy làm chuẩn. Toàn bộ **12.532** kiểm thử đạt.

**Đã sửa**
- **Nhớ khoản nợ.** Khoản nợ đang nói được nhớ riêng, nên “sửa thành 90k” hay “ck cho Lan rồi” vẫn đúng sau khi xem “công nợ”. Sổ có nhiều người thì bot hỏi là ai. Nhóm “rẽ rồi quay lại” ở tập khóa tăng từ 59% lên 94%.
- **Từ đệm không thành tên mục.** “Nhầm, để ở tủ” không còn tạo món tên “nhầm”, “tới 16h hãy nhắc” không còn tạo lịch tên “tới hãy”. Danh sách từ đệm ở `TalkWordsPatterns`, phải so chữ có dấu vì “thì” khác “thi”.
- **Sửa khoản đã nêu tên.** “Điều chỉnh cà phê thành 70k” hỏi sửa khoản cũ hay ghi khoản mới.
- **“Cái đầu” khi có hai lịch.** Lịch đặt trước mà tới sau thì bot hỏi lại, không tự chọn.

**Vẫn còn**
- **Mục tiêu dưới 1% chưa đạt.** Hai kiểu sai nhiều nhất ở tập khóa là “nói tiếp” (13 trên 31 đoạn sai) và “hỏi lại” (7). Chưa rõ câu nào sai, vì tập khóa không được mở ra xem.
- **“Ngày kia nữa” sau khi xem lịch mai** có lúc làm dời lịch thay vì xem ngày kia.

Các câu từng ghi sai được giữ lại trong `WrongWriteTest`.

## Kết quả ngay sau khi train

Bot chạy cả đoạn hội thoại, rồi so dữ liệu thật trong cơ sở dữ liệu. Mỗi tập lấy một nửa số đoạn, khoảng 1.000 đoạn. Các câu cuối trong hai tập này không được dùng để dạy.

| | Đúng, hoặc hỏi lại đúng ý | Chưa hiểu | Đổi sai dữ liệu |
|---|---:|---:|---:|
| Tập đo, trước | 78,8% | 177 đoạn | 30 đoạn |
| Tập đo, sau | **86,5%** | 113 | 19 |
| Tập khóa, trước | 81,9% | 134 | 54 |
| Tập khóa, sau | **87,1%** | 84 | 50 |

Toàn bộ **12.501** kiểm thử của dự án vẫn đạt.

**Thêm đoạn thì có lợi thật.** Riêng bộ đoán, chấm trên tập đo:

| Số đoạn dùng để dạy | 1.600 | 4.000 | 8.000 | 16.000 |
|---|---:|---:|---:|---:|
| Đoán đúng việc | 45% | 61% | 84% | 90% |

### So với mục tiêu ở mục 5

| Mục tiêu | Kết quả |
|---|---|
| Đúng hoặc hỏi lại đúng ý từ 80% | ✅ 87,1% |
| Điểm cũ không giảm | ✅ Mọi mức tối thiểu của bộ kiểm thử cũ vẫn đạt |
| Không tự ghi gì ở nhóm “không được làm gì” | ❌ Còn 4 trên 92 đoạn, phần lớn là than thở bị lưu thành ghi chú |
| Đổi sai dữ liệu dưới 1% | ❌ 4,8%. Trước khi train là 5,2% |
| Đúng cả bộ từ 60% | Chưa đo |

### Còn yếu lúc đó

Hai ý đầu đã được sửa ở đợt sau.

- **Sửa số nợ sau khi vừa xem “công nợ”.** Phần lõi quên đang nói về ai nên không sửa được, train thêm không giúp. Nhóm “rẽ rồi quay lại” vì vậy giảm từ 78% xuống 59% ở tập khóa. Một phần điểm trước đó là do cách chấm dễ: bot hỏi “tiền vào hay tiền ra” có kèm đúng con số cũng được tính.
- **“Cà phê có 25k cơ”** sau khi ghi hai khoản vẫn thành một khoản mới, vì phần thu chi nhận câu này trước.
- **Câu cuối đều do mình soạn và máy ghép.** Con số trên cho biết hướng, chưa phải điểm với người thật.

### Khác với kế hoạch bên dưới

- **3.417 câu gốc trong 37 tình huống,** dưới mức 4.000 đã đặt. Số câu phải làm việc khác nhau tùy hoàn cảnh là 121, chiếm 3.704 đoạn thay vì 8.000.
- **Không có hội thoại nhóm và nhật ký.** Mỗi đoạn có 2 đến 4 lượt người dùng, ngắn hơn dự kiến.
- **Không dùng hai câu trước của người dùng.** Bộ đoán chỉ nhìn câu cuối và những gì bot nhớ: việc vừa làm, chủ đề, tính năng đang dở, đang chờ giờ.
- **Không sửa bộ đoán cũ mà thêm bộ mới.** Nó đổi câu dài dòng thành câu gọn, ví dụ “nhân tiện, cái đó để thứ 6 nhé” thành “dời sang thứ 6”. Phần lõi luôn đọc trước, bộ mới chỉ chen khi phần lõi lúng túng. Thử cho nó đọc trước thì làm hỏng 330 đoạn hội thoại cũ.
- **Một nửa tập khóa đã chấm sáu lần,** nửa còn lại một lần. Câu sai trong đó không được đọc.

**Tắt nhanh:** đặt `CONTEXT_GUESS_ENABLED=false` rồi khởi động lại.

---

# Kế hoạch ban đầu

## Đọc nhanh

**Phải sửa bộ train trước, rồi mới thêm dữ liệu.** Đo trong ngày cho thấy bot chưa từng được dạy ngữ cảnh, dù bộ câu cũ có ngữ cảnh:

| Đo được | Con số | Nghĩa là |
|---|---:|---|
| Phần hội thoại đưa vào bộ đoán | chỉ câu cuối | `lastTurn()` trong `feature-data.mjs` cắt bỏ mọi câu trước |
| Câu cuối giống nhau nhưng phải làm việc khác nhau, trong 60.000 dòng | 0 | Không có dòng nào bắt bot phải nhìn ngữ cảnh |
| Như trên, trong 33.441 đoạn cũ | 9 trên 19.182 câu cuối | Gần như không có |
| Đoạn có từ 4 lượt trở lên, trong 60.000 dòng | 5.219 | Khoảng 9%, còn lại rất ngắn |

Dòng đầu là của 30 bộ đoán tính năng. Bộ đoán chung có biết chủ đề, nhưng chỉ ở mức thô như “lịch” hay “tiền”.

Thêm 20.000 đoạn vào bộ train hiện tại thì các câu trước vẫn bị bỏ đi, và kết quả gần như không đổi. Lần 60.000 dòng trước chỉ nâng phần hiểu ngay từ 13% lên 14%.

**Ba việc của đợt này**
1. Cho bộ đoán thấy ngữ cảnh.
2. Soạn 20.000 đoạn mà **không nhìn ngữ cảnh thì không trả lời đúng được**.
3. Train theo từng mốc, mốc nào không tăng điểm thì dừng.

## 1. Sửa bộ train

- [ ] **Đưa trạng thái vào bộ đoán,** ngoài câu cuối:

| Thông tin | Ví dụ |
|---|---|
| Việc vừa làm xong | vừa đặt lịch, vừa ghi chi |
| Loại mục đang nói tới | lịch, khoản chi, người nợ, ca trực |
| Bot đang hỏi gì | ngày, giờ, số tiền, chọn một mục |
| Số mục vừa hiện ra | 0, 1, nhiều |
| Cách đây bao lâu | dưới 2 phút, dưới 10 phút, lâu hơn |
| Hai câu trước của người dùng | đánh dấu riêng để không lẫn với câu cuối |

- [ ] Lấy trạng thái từ những gì bot thật sự nhớ khi chạy. Không dùng thông tin chỉ có trong tệp dữ liệu, nếu không điểm sẽ đẹp mà bot thật vẫn kém.
- [ ] Sửa giống hệt nhau ở `model.mjs` và `TextFeatures.java`. Test so hai bên đã có sẵn, cần mở rộng.
- [ ] **Nhắc dai:** sau khi đặt lịch thường, giữ ngữ cảnh để câu “nhắc tới khi mình xong nhé” có chỗ bám. Hiện đạt 14% vì thiếu bước này.
- [ ] **Trong nhóm** (danh sách chung 37%, bình chọn 27%, quỹ nhóm 1%): cho bộ đoán chạy khi có người gọi tên bot. Hiện nó chưa chạy trong nhóm, nên thêm dữ liệu cũng vô ích.
- [ ] Sửa bộ ghép câu “đảo trật tự”. Đếm bằng mẫu đơn giản đã thấy 146 trên 3.462 dòng bị méo, kiểu “bật nhắc dai cho cái cái đó hộ mình”. Số thật có thể cao hơn.

**Xong khi:** train lại trên dữ liệu cũ, điểm hiện có không giảm.

## 2. 20.000 đoạn gồm gì

Mỗi đoạn có từ 3 đến 8 lượt, tính cả lượt của bot. Chỉ chấm việc phải làm sau câu cuối.

### Theo kiểu ngữ cảnh

| Kiểu | Số đoạn | Ví dụ câu cuối |
|---|---:|---|
| Nói tiếp, bỏ bớt chữ | 4.000 | “dời sang chiều đi”, “thêm 20k nữa” |
| Chỉ vào thứ vừa nhắc | 3.000 | “cái thứ hai”, “hủy nó đi”, “khoản hôm qua ấy” |
| Sửa lời, đổi ý | 3.000 | “à nhầm, 45k”, “thôi để thứ 6” |
| Cùng một câu, khác hoàn cảnh | 3.000 | “xong rồi” sau lời nhắc, sau phiên tập trung, sau khi đóng quỹ |
| Trả lời câu bot vừa hỏi | 2.500 | “9h”, “cái đầu”, “khoảng tiếng rưỡi” |
| Rẽ sang chuyện khác rồi quay lại | 2.000 | “à lúc nãy cái lịch họp, dời mai nhé” |
| **Không được làm gì** | 1.500 | “giá mà dời được”, “nếu mua thì sao”, câu nói khi ngữ cảnh đã cũ |
| Nhiều người trong nhóm | 1.000 | Lan nói, An trả lời, chỉ một câu dành cho bot |
| **Tổng** | **20.000** | |

### Theo việc

| Lịch, nhắc | Tiền | Việc, dự án `/plan` | Nợ, ví | Nhóm, quỹ, ca | Nhắc dai | Nhà, đi chợ | Nhật ký, ghi chú | Khác |
|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 4.000 | 4.000 | 3.000 | 2.000 | 2.000 | 1.500 | 1.500 | 1.000 | 1.000 |

Các lệnh `/plan` (68–117) chưa có trong bộ dạy nào, nên cần phần riêng.

### Luật soạn

1. **Đi theo bộ.** Mỗi tình huống có 3 đến 5 đoạn dùng gần như cùng câu cuối, nhưng câu trước khác nên việc phải làm khác. Ít nhất 8.000 đoạn phải thuộc các bộ như vậy.
2. **Ít nhất 4.000 tình huống gốc.** Mỗi tình huống dùng tối đa 5 lần. Đổi tên, số tiền hay giờ không tính là tình huống mới.
3. **Lượt của bot lấy từ bot thật,** bằng cách chạy các câu trước qua bot trên máy. Không tự bịa câu trả lời của bot.
4. **Câu thật trước, câu soạn sau.** Câu thật phải được người nói đồng ý, và bỏ tên, số điện thoại, số tài khoản, địa chỉ.
5. **Không chắc thì ghi `ASK`.** Người đọc cũng phân vân thì bot phải hỏi lại.
6. **Đủ giọng nói:** 40% bình thường, 20% viết tắt hoặc không dấu, 15% miền Nam, 10% miền Trung, 15% gõ sai hoặc nói bằng giọng.

### Dạng dữ liệu

Giữ kiểu tệp `.psv` hiện có, thêm cột **bộ** và cột **trạng thái**:

```
# mã|tập|bộ|kiểu|giọng|trạng thái|các lượt (~ là bot)|việc phải làm
C-00001|dạy|xong-roi|cùng câu|chuẩn|vừa=REMIND_SENT mục=lịch|nhắc mình 9h uống thuốc >> ~09:00 uống thuốc >> xong rồi|REMINDER_DONE
C-00002|dạy|xong-roi|cùng câu|chuẩn|vừa=FOCUS_START mục=việc|tập trung viết báo cáo 25 phút >> ~Bắt đầu >> xong rồi|FOCUS_DONE
C-00003|dạy|xong-roi|cùng câu|chuẩn|vừa=không|xong rồi|ASK
```

## 3. Chia tập

| Tập | Số đoạn | Dùng để |
|---|---:|---|
| Dạy | 16.000 | Train |
| Đo | 2.000 | Xem lỗi và chỉnh giữa các mốc |
| Khóa | 2.000 | Chấm một lần ở cuối, không đọc câu sai |

**Cả một bộ phải nằm trọn trong một tập.** Nếu tách ra, bot chỉ cần nhớ mặt câu là được điểm cao. Tập khóa nên do người khác viết, vì câu cùng một người soạn thường giống nhau.

## 4. Train theo mốc

| Mốc | Tổng số đoạn | Đi tiếp khi |
|---|---:|---|
| 0 | 0, chỉ sửa bộ train | Điểm cũ không giảm |
| 1 | 2.000 | Tập đo tăng ít nhất 5 điểm so với mốc 0 |
| 2 | 5.000 | Tăng thêm ít nhất 3 điểm |
| 3 | 10.000 | Tăng thêm ít nhất 2 điểm |
| 4 | 20.000 | Chấm tập khóa |

**Không đạt thì dừng soạn thêm** và đọc 100 câu sai. Nếu lỗi do bot không nhớ, sửa mã. Nếu lỗi do thiếu kiểu nói, soạn đúng kiểu đó. Từ mốc 3 mà vẫn không tăng thì chuyển sang [AI ở đợt 3 của kế hoạch 26](26-KE-HOACH-HIEN-DAI-HOA.md#đợt-3--ai-hiểu-câu-nói). Bộ câu này vẫn dùng được để chấm AI.

## 5. Đạt khi nào

Đo trên tập khóa. Điểm xuất phát sẽ đo ở mốc 0, vì chưa có đề nào kiểm tra đúng phần này.

| Thước đo | Mục tiêu |
|---|---:|
| Làm đúng, hoặc hỏi lại có đúng ý trong các nút | từ 80% |
| Đúng **cả bộ**, tức mọi đoạn trong bộ đều đúng | từ 60% |
| Tự ghi hoặc sửa dữ liệu ở nhóm “không được làm gì” | 0 |
| Ghi sai việc ở các nhóm còn lại | dưới 1% |
| Điểm 30 tính năng, 5.007 câu thật, 12 kiểu nói | không giảm |

“Đúng cả bộ” là thước đo quan trọng nhất. Bot chỉ nhìn câu cuối thì không thể đạt.

## 6. Cách bạn train

Trong thư mục `reminder-bot`, chạy lần lượt. Muốn thêm cách nói thì sửa các tệp trong `scripts/context-talk/situations` trước.

```powershell
node scripts/context-talk/build.mjs 20000
```

```powershell
node scripts/context-talk/train.mjs --loi
```

```powershell
mvn -q "-Dskip.frontend=true" -DskipTests test-compile
```

```powershell
node scripts/context-talk/score.mjs do 2
```

| Lệnh | Làm gì |
|---|---|
| `build.mjs` | Tạo và soát các đoạn hội thoại |
| `train.mjs` | Dạy bộ đoán, `--loi` in các câu còn nhầm. Mất khoảng nửa phút |
| `score.mjs` | Cho bot chạy thật rồi cộng điểm. `do` là tập đo, `khoa` là tập khóa, `--tat` để so khi không có bộ đoán |

Thêm tình huống mới thì chạy `score.mjs day 24 --hoan-canh` để lấy hoàn cảnh bot thật sự nhớ, rồi train lại.

**Mỗi mốc làm lần lượt:** thêm đoạn → soát → tạo tệp → train → chấm → chạy toàn bộ kiểm thử → ghi điểm vào tài liệu này. Giữ lại ba tệp `.bin.gz` cũ trong `src/main/resources/model` để quay lại khi điểm giảm.

## 7. Ai làm gì

| Bạn | Claude |
|---|---|
| Góp câu thật từ chính bạn và người quen đã đồng ý, khoảng 300 câu là đáng giá | Sửa bộ train và viết ba lệnh ở mục 6 |
| Đọc ngẫu nhiên 100 đoạn mỗi mốc, đánh dấu câu nghe không giống người nói | Soạn tình huống, chia tập, chạy từng mốc |
| Nhờ một người khác viết tập khóa | Đọc câu sai ở tập đo, báo điểm thật kể cả khi giảm |

**Thứ tự nên làm:** mốc 0, rồi 2.000 đoạn đầu về lịch, tiền và nhắc dai. Xem điểm rồi mới quyết có soạn tiếp tới 20.000 hay không.
