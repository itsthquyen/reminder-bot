# 32 · Kế hoạch refactor đợt 3

> Lập ngày 29/12/2026, đo trên bản `a8cc290` (nhánh `develop`). **Đã làm xong cả bảy đợt A đến G trong ngày**, kết quả ở mục 0.
> Từ mục 1 trở đi là kế hoạch ban đầu, giữ nguyên để đối chiếu.
> Tiếp nối [file 16](16-KE-HOACH-REFACTOR.md). Các quy tắc ở mục 5 của file đó vẫn giữ nguyên.

## 0. Kết quả

| Vấn đề | Trước | Mục tiêu | Sau |
|---|---:|---:|---:|
| Cụm gói dính nhau lớn nhất | 31 gói | Không còn | **Không còn** |
| Cặp gói gọi vòng trực tiếp | 26 | 0 | **0** |
| Hàm có hơn 40 nhánh rẽ | 30 | 0 | **0** |
| Hàm có hơn 20 nhánh rẽ | 88 | Dưới 30 | **29**, nhiều nhất 28 nhánh |
| Hàm dài hơn 60 dòng | 30 | 0 | **0** |
| Lớp dài hơn 400 dòng | 1 | 0 | **0** |
| Lớp cần hơn 10 thành phần khác | 12 | 0 | **0** |
| Dòng dài hơn 160 ký tự, không tính `constants` | 1.735 | 0 | **1**, là một dòng XML của tệp Excel |
| Gói tự ghi vào `spending_entry` | 8 | 1 | **2** (`ledger` và `expense`), cộng phần xuất và xóa dữ liệu cá nhân |
| Hằng tên chung chung như `HANDLE_PATTERN` | 186 | | **0** |
| Hằng có đuôi số như `..._2` | 274 | | **215** |

**Bot vẫn trả lời như cũ.** Bản cuối: 12.653 kiểm thử đạt. Sau mỗi đợt, mọi câu trả lời và dữ liệu ghi xuống được so với bản gốc: toàn bộ kiểm thử, cộng khoảng 9.000 đoạn hội thoại nối tiếp. Bộ đọc ngày giờ được so riêng trên 603.307 câu, mỗi câu ở 3 thời điểm.

**Làm khác kế hoạch**

| Kế hoạch | Đã làm | Vì sao |
|---|---|---|
| F dùng Spotless | Ngắt dòng dài bằng script, chỉ thêm xuống dòng | Bộ định dạng sẵn có sẽ viết lại gần hết các tệp, khó đọc phần khác nhau |
| G khai `service`, `dto` là phần mở | Mở mọi gói con, và viết luật riêng cấm chạm `impl` của gói khác | Spring Modulith tính gói con `impl` chung với `service`, nên khai theo kế hoạch thì không chặn được gì. Đã thử phá để kiểm chứng |

**Chưa sạch hết**

- 29 hàm còn 21 đến 28 nhánh.
- 215 hằng có đuôi số, và nhiều hằng vẫn đặt tên theo vài chữ đầu của câu, như `SUA_DOI_LAI_CAI`.
- 3 tệp còn mẫu nhận dạng ghép lúc chạy nên nằm ngoài `constants`, và 1 chỗ câu chữ trong `ReminderServiceImpl`.
- Chưa chạy bộ câu mẫu của Duckling. Đó là việc thêm tính năng, không phải refactor.

**Công cụ để lại:** `scripts/reply-snapshot.sh` (so câu trả lời trước và sau khi sửa), `CodeRulesTest` và `ModuleBoundaryTest`.

## 1. Tóm tắt

Hai đợt trước đã xong phần **vỏ**: service là interface, SQL và câu chữ có chỗ riêng, lớp không còn quá dài. Đợt 3 sửa phần **ruột**, gồm ba việc:

1. **Gỡ cụm gói dính nhau.** 31 trên 51 gói đang phụ thuộc vòng vào nhau, nên sửa một gói có thể làm hỏng gói tưởng như không liên quan.
2. **Chia các hàm "nếu... thì..." khổng lồ thành luật nhỏ.** 30 hàm có hơn 40 nhánh rẽ. Hàm đọc ngày giờ có 196 nhánh.
3. **Dựng hàng rào tốt hơn trước khi sửa.** `CodeRulesTest` chưa thấy được hai vấn đề trên.

Người dùng không thấy gì đổi. Bot phải trả lời giống từng chữ trước và sau.

## 2. Hiện trạng đo được

1.406 file, khoảng 85.000 dòng Java, 51 gói.

| Vấn đề | Bây giờ | Mục tiêu |
|---|---:|---:|
| Cụm gói dính nhau lớn nhất | 31 gói | Không còn cụm nào |
| Cặp gói gọi vòng trực tiếp | 26 | 0 |
| Hàm có hơn 40 nhánh rẽ | 30 | 0 |
| Hàm có hơn 20 nhánh rẽ | 88 | Dưới 30 |
| Hàm dài hơn 60 dòng | 30 | 0 |
| Lớp cần hơn 10 thành phần khác | 12, nhiều nhất 29 | 0 |
| Dòng mã dài hơn 160 ký tự, không tính `constants` | 1.735 | 0 |
| Gói tự viết SQL vào bảng thu chi `spending_entry` | 8 | 1, cộng phần xuất và xóa dữ liệu cá nhân |

"Nhánh rẽ" đếm `if`, `for`, `while`, `case`, `catch`, `&&`, `||` và `?:`, do script đọc chữ nên có thể lệch chút ít.

### Vì sao `CodeRulesTest` chưa thấy

| Chỗ hở | Hậu quả |
|---|---|
| Chỉ đếm từng cặp gói, không tìm vòng dài A → B → C → A | Báo 24 cặp, không báo cụm 31 gói |
| Chỉ đọc dòng `import`, bỏ sót 11 chỗ viết tên gói đầy đủ trong mã | Sót 2 cặp |
| Chỉ nhận hàm có phần khai báo nằm trên một dòng | Báo 27 hàm dài, thực tế là 30 |
| Không đo nhánh rẽ và độ dài dòng | Hàm 21 dòng mà 45 nhánh (`ClauseSplitter.pair`) vẫn qua |

### Các hàm nặng nhất

| Hàm | Nhánh | Dòng |
|---|---:|---:|
| `VietnameseTimeParser.parse` | 196 | 441 |
| `ItemEditServiceImpl.handle` | 158 | 197 |
| `MoneyFollowUpResolverImpl.money` | 146 | 138 |
| `DebtTurnServiceImpl.handleTurn` | 125 | 136 |
| `ReminderFollowUpResolverImpl.reminder` | 121 | 113 |
| `ExpenseReportServiceImpl.summary` | 98 | 134 |
| `ExpenseTurnServiceImpl.route` | 97 | 116 |
| `MoneyPlanServiceImpl.parse` | 96 | 153 |
| `ExpenseEntryEditServiceImpl.handle` | 90 | 119 |

## 3. Học gì từ mã nguồn mở

| Dự án | Họ làm gì | Mình lấy gì |
|---|---|---|
| [olebedev/when](https://github.com/olebedev/when) (Go, đọc ngày giờ) | Mỗi mẫu câu là một luật nhỏ: tìm chỗ khớp, rồi điền giờ, ngày vào một bản nháp chung. `Parse` chỉ gom kết quả | Cách chia `VietnameseTimeParser` |
| [facebook/duckling](https://github.com/facebook/duckling/tree/main/Duckling/Time/VI) (Haskell) | Có sẵn khoảng 70 luật thời gian **tiếng Việt**, mỗi luật có tên, kèm bộ câu mẫu | Đặt tên cho luật, và dùng bộ câu mẫu của họ để soi câu bot chưa hiểu |
| [TelegramBots, phần abilities](https://github.com/rubenlagus/TelegramBots/tree/master/telegrambots-abilities) | Một tin đi qua dãy bước có tên: kiểm quyền, kiểm nơi gửi, chọn việc, chạy | Cách chia `ConversationServiceImpl` |
| [RasaHQ/rasa](https://github.com/RasaHQ/rasa/blob/3.6.x/rasa/core/policies/ensemble.py) (Python) | Nhiều bộ đoán cùng trả lời, một nơi duy nhất chọn, thứ tự ưu tiên viết rõ | Viết rõ thứ tự ưu tiên ở một chỗ. Chưa lấy phần chấm điểm |
| [spring-modulith](https://github.com/spring-projects/spring-modulith) và [ví dụ cửa hàng sách](https://github.com/sivaprasadreddy/spring-modular-monolith) | Mỗi gói chỉ mở ra một phần cho gói khác, nói chuyện bằng sự kiện, test chặn gọi vòng | Sự kiện giữa các gói, và bài kiểm tra ranh giới ở bước cuối |
| [ArchUnit](https://github.com/TNG/ArchUnit) | Kiểm cấu trúc bằng mã đã biên dịch. Có chế độ ghi lại lỗi cũ, chỉ chặn lỗi mới | Tìm được cả vòng dài lẫn tên gói viết thẳng |
| [Spotless](https://github.com/diffplug/spotless/tree/main/plugin-maven) | Định dạng mã tự động, có chế độ chỉ áp lên file vừa sửa | Dứt điểm dòng quá dài mà không phải sửa cả kho một lần |

**Mẫu tốt có sẵn trong chính bot:** `FeatureHandler`. 32 tính năng mới đều theo khuôn này, thêm một tính năng không phải sửa bộ điều phối. Phần cũ (nhắc việc, thu chi, nợ, ghi chú) chưa theo.

**Bốn chỗ cố ý không làm theo**

| Không làm | Vì sao |
|---|---|
| Bỏ interface + Impl như ví dụ cửa hàng sách | Dự án đã chốt quy tắc service là interface, code ở Impl |
| Thay bộ đọc giờ bằng thư viện ngoài | `when` không có tiếng Việt. Duckling viết bằng Haskell, phải chạy thêm một dịch vụ |
| Cho các bộ xử lý chấm điểm rồi chọn điểm cao nhất như Rasa | Sẽ đổi cách bot hiểu câu. Đó là việc về hành vi, không phải refactor |
| Dùng sự kiện chạy sau khi lưu, kiểu mặc định của Modulith, cho việc gộp tài khoản | Lỗi giữa chừng thì dữ liệu chỉ chuyển được một nửa. Phải chạy trong cùng giao dịch như hiện nay |

## 4. Các đợt

Thứ tự này có lý do: có hàng rào mới dám sửa ruột, gỡ vòng xong thì chia hàm mới dễ.

### Đợt A · Hàng rào (nhỏ, làm trước tiên)

| # | Việc | Xong khi |
|---|---|---|
| A1 | **Ảnh chụp câu trả lời.** Chạy toàn bộ hội thoại có sẵn, lưu từng câu bot trả lời và dữ liệu đã ghi. Sau mỗi bước thì chạy lại và so | Chạy hai lần liền cho kết quả giống hệt |
| A2 | `CodeRulesTest` tìm cả cụm gói gọi vòng (vòng dài), không chỉ từng cặp. Không cần ArchUnit ở bước này | Cố tình thêm một vòng thì test báo đỏ |
| A3 | `CodeRulesTest` đếm thêm: nhánh rẽ (tối đa 20), dòng dài (tối đa 160), số thành phần một lớp cần (tối đa 10), tên gói viết thẳng, hàm khai báo nhiều dòng | Nợ mới hiện đủ trong `code-debt.txt` |

A1 quan trọng nhất. Test hiện tại kiểm bot **hiểu đúng** hay không, nhưng không phải câu nào cũng kiểm từng chữ trả lời.

`code-debt.txt` sẽ **tăng** ở A3, vì giờ mới thấy hết nợ. Sau đó chỉ được giảm.

### Đợt B · Gỡ cụm gói dính nhau (lớn)

Mình đã mô phỏng trên mã thật: dời lớp, bỏ phụ thuộc rồi tính lại.

| # | Việc | Cặp vòng | Cụm lớn nhất |
|---|---|---:|---:|
| | Hiện tại | 26 | 31 |
| B1 | Mỗi gói tự đăng ký việc chạy định kỳ, bỏ `SchedulingConfig` gọi hết mọi gói | 23 | 29 |
| B2 | `AppProperties` chia theo gói. `AuthInterceptor` về `account` | 21 | 24 |
| B3 | Gộp tài khoản: `UserServiceImpl` chỉ phát sự kiện `AccountsMerged`, mỗi gói tự chuyển dữ liệu của mình | 15 | 24 |
| B4 | `channel` có interface nhận tin của riêng nó, `conversation` cài đặt interface đó | 13 | 22 |
| B5 | Gói mới `messaging`: gửi tin, dựng câu trả lời | 12 | 23 |
| B6 | Đưa lớp lạc chỗ về đúng gói: `PlainTalkDetector` về `language`, góp ý ra gói `feedback`, API dạy câu rời `AccountController` | 8 | 23 |
| B7 | `reminder` hỏi "nội dung kèm theo" qua interface của nó, không gọi thẳng nhóm, dự án, kế hoạch | 3 | 10 |
| B8 | Tách `expense` thành **sổ** (`ledger`: ghi, đọc, tính) và **phần nói chuyện** | 1 | 9 |
| B9 | Gỡ nốt `wallet` ↔ `expense`, cụm 9 gói quanh `account`, `messaging`, `reminder` và cụm 3 gói `calendarfeed`, `conversation`, `planner` | 0 | Không còn |

- **B3 đã có sẵn đường đi.** `journal` và `account` đang nghe `AccountsMerged`. Sự kiện cần mang thêm mã không gian cá nhân, vì lời nhắc chuyển theo mã đó.
- **B5 làm cụm tăng 1** vì sinh thêm một gói. Đây là bước đệm để B7 tách được.
- **B8 lớn nhất và rủi ro nhất** vì đụng tới tiền. Khi xong, bảy gói khác không còn tự viết SQL vào `spending_entry`. Phần xuất và xóa dữ liệu cá nhân được giữ ngoại lệ.
- **B9 chưa mô phỏng được cách gỡ,** phải xem lại sau B8.

### Đợt C · Bộ đọc ngày giờ (vừa)

`VietnameseTimeParser` còn 749 dòng, là lớp duy nhất quá 400 dòng. Chia theo cách của `when`:

```
language/time/
├── TimeRule             interface: apply(câu, bản nháp)
├── TimeDraft            bản nháp: ngày, giờ, buổi, lặp lại, nhắc trước, phần chữ còn lại
├── rule/                RemindBeforeRule, IntervalRule, YearlyRule, StartDateRule,
│                        RelativeTimeRule, MonthlyRule, DailyRule, WeeklyRule,
│                        CalendarDateRule, ClockRule ...
└── VietnameseTimeParser chạy các luật theo thứ tự cố định, rồi ghép kết quả
```

- Hàm hiện tại đã đánh số từng phần bằng chú thích, nên mỗi phần thành một luật.
- **Giữ nguyên thứ tự luật.** Nhiều luật chỉ chạy khi luật trước chưa điền gì.
- Các câu trong `VietnameseCorpusTest` phải ra kết quả y hệt trước khi đi tiếp.
- **Để riêng, không trộn vào refactor:** lấy bộ câu mẫu tiếng Việt của Duckling chạy thử, câu nào bot chưa hiểu thì ghi thành danh sách tính năng. Mã của họ theo giấy phép kiểu BSD, chép câu mẫu thì phải ghi nguồn.

### Đợt D · Chia các hàm nhiều nhánh (lớn, làm từng hàm)

Mỗi khối `if (mẫu khớp) { làm; return; }` thành một luật nhỏ có tên, xếp trong một danh sách theo thứ tự:

```java
/** Một cách hiểu câu sửa mục. Trả rỗng khi câu không thuộc luật này. */
interface ItemEditRule {
    Optional<OutgoingMessage> apply(ItemEditTurn turn);
}
```

| Lượt | Hàm | Vì sao xếp ở đây |
|---|---|---|
| D1 | `ItemEditServiceImpl.handle` | Nhiều nhánh nhất, không đụng tiền: dùng làm mẫu |
| D2 | `ReminderFollowUpResolver`, `ReminderPhraseTranslator`, `TopicFollowUpResolver`, `EverydayPhraseService` | Cùng dạng với D1 |
| D3 | `ExpenseReportServiceImpl.summary`, `BudgetServiceImpl.handle`, `DailyInfoServiceImpl.reply` | Chủ yếu là đọc và trình bày |
| D4 | `MoneyFollowUpResolver`, `DebtTurnService`, `ExpenseTurnService`, `ExpenseEntryEditService`, `MoneyPlanService` | Ghi tiền, để sau cùng khi đã quen tay |

Mỗi lượt là một commit riêng, chạy A1 rồi mới sang hàm kế tiếp.

### Đợt E · Cửa vào của tin nhắn (vừa)

`ConversationServiceImpl` cần 29 thành phần, `UnderstandingServiceImpl` cần 22.

- **Nút bấm:** thêm interface `ButtonHandler { boolean accepts(data); void press(...) }`. Mỗi gói tự nhận nút của mình, thay cho chuỗi `if (data.startsWith(...))`.
- **Tin nhắn:** một dãy bước có tên và thứ tự rõ: chặn → tìm người dùng → tệp → nút → câu đang hỏi dở → từng việc trong câu.
- Bỏ được hai chỗ `@Lazy` đang dùng để né vòng phụ thuộc.
- Mục tiêu: không lớp nào cần quá 10 thành phần.

### Đợt F · Dễ đọc (nhỏ, chạy kèm các đợt trên)

- **Định dạng:** dùng Spotless ở chế độ chỉ áp lên file vừa sửa. Commit định dạng **tách riêng** với commit sửa mã để còn đọc được phần khác nhau.
- **Tên hằng:** 274 hằng có đuôi số như `..._2` và 186 hằng tên chung như `HANDLE_PATTERN`. Nhiều tên chỉ chép vài chữ đầu của câu, như `SUA_DOI_LAI_CAI`. Đổi sang tên nói ý nghĩa, ví dụ `EDIT_WITHOUT_TARGET`, khi làm tới hàm dùng nó.
- **Test:** chuyển test về đúng gói. Hiện 33 file nằm chung ở gói gốc, và vài gói test còn mang tên cũ như `spending`, `parser`.

### Đợt G · Khóa lại (nhỏ)

Khi không còn vòng, thêm `spring-modulith` 2.2 chỉ khi test. Bản này dựng trên Spring Boot 4.2, đúng bản bot đang dùng. Mặc định nó coi mọi gói con là riêng tư, nên phải khai `service` và `dto` là phần mở ra ngoài. Đưa vào sớm hơn sẽ báo lỗi hàng loạt mà không giúp gì.

## 5. Cách làm từng bước

1. Mỗi bước một commit, **chỉ dời hoặc tách**, không sửa hành vi. Gặp lỗi có sẵn thì ghi lại, sửa ở commit khác.
2. Sau mỗi bước: biên dịch, `CodeRulesTest`, ảnh chụp A1 giống hệt.
3. Sau mỗi đợt: chạy đủ kiểm thử (đang là 12.649 ca) và chạy trên PostgreSQL.
4. Không đổi cấu trúc cơ sở dữ liệu trong đợt này, nên quay lại bản cũ chỉ cần đổi tệp.
5. Deploy sau từng đợt, không gộp nhiều đợt vào một lần.

## 6. Rủi ro

| Rủi ro | Cách giữ |
|---|---|
| Đổi thứ tự luật làm bot hiểu khác đi | A1 so từng câu. Danh sách luật có thứ tự cố định, có test giữ thứ tự |
| Gộp tài khoản bị thiếu dữ liệu ở B3 | Sự kiện chạy trong cùng giao dịch. `PersonalDataCoverageTest` đang kiểm danh sách bảng, thêm ca gộp có đủ loại dữ liệu |
| Sai số tiền ở B8 và D4 | So cả dữ liệu ghi xuống, không chỉ câu trả lời |
| Sửa trùng chỗ với Codex | B và D đụng rất nhiều file: chỉ một bên làm tại một thời điểm, commit xong mới đổi bên |
| Nhiều lớp nhỏ quá hóa khó theo | Luật chỉ tách khi có tên nói được ý nghĩa. Luật một dòng gom chung theo nhóm |

## 7. Nên bắt đầu từ đâu

**Đợt A, rồi B1 đến B4, rồi D1.** Phần này rủi ro thấp, không đụng tiền, giảm được một nửa số cặp vòng và cho một mẫu chuẩn để làm các hàm còn lại.

Nếu chỉ muốn làm một thứ, hãy làm A1: nó giúp mọi lần sửa sau an toàn hơn, kể cả khi thêm tính năng.

## 8. Việc còn lại ngoài refactor

- ~~Bản `a8cc290` chưa thử trên PostgreSQL và chưa deploy.~~ Đã thử và deploy ngày 29/12/2026, trước đợt B.
- Cảnh báo khi bot hỏng, bản sao lưu ngoài máy chủ và kiểm thử tự động trên GitHub vẫn chưa có, xem đợt 1 của [file 26](26-KE-HOACH-HIEN-DAI-HOA.md).
- Máy chủ khởi động chậm, có lần ngắt gần 3 phút, chưa rõ vì sao.
- Ghi sai dữ liệu còn 1,2% trên tập khóa, mục tiêu là dưới 1%. Xem [file 30](30-TRAIN-NGU-CANH-100000-DOAN.md).
