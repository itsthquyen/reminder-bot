# 16 · Kế hoạch refactor code bot

> Lập ngày 23/12/2026. Mẫu tham khảo: `D:\HR-V5`, gói `com.globits.dailytask` và mục "Quy tắc đặt tên & kiến trúc hàm" trong `CLAUDE.md` của dự án đó.
> Kế hoạch 30 tính năng nằm ở [file 17](17-KE-HOACH-30-TINH-NANG.md). Refactor làm trước, tính năng làm sau.

## 0. Tiến độ, 23/12/2026

| Mục tiêu | Kết quả |
|---|---|
| Service chỉ là interface, code ở `service/impl` | ✅ Xong toàn bộ |
| SQL chỉ ở `repository/impl` | ✅ Xong toàn bộ |
| Câu chữ, mẫu nhận dạng ở `constants` | ✅ Gần hết. Còn 4 file có câu chữ và 9 file có mẫu nhận dạng ngoài `constants` |
| Tin nhắn chạy qua chuỗi tính năng riêng | ✅ Mỗi tính năng mới là một gói tách biệt, có thể tắt riêng |
| Hàm không quá 60 dòng | 🟡 Còn 23 file có hàm dài hơn |
| Lớp không quá 400 dòng | 🟡 Còn 6 lớp, lớn nhất là `VietnameseTimeParser` (844) và `ExpenseConversationServiceImpl` (736) |
| `ConversationServiceImpl` dưới 250 dòng (R6) | 🟡 Đang là 588 dòng |
| Không còn gói gọi vòng (R9) | 🟡 Còn 24 cặp |

Danh sách nợ chưa về 0 như R9 đặt ra. Phần còn lại nằm trong `reminder-bot/src/test/resources/code-debt.txt`. `CodeRulesTest` chặn không cho nợ tăng, và 30 tính năng mới không thêm dòng nào vào đó.

### Đợt 2, 28/12/2026

| Việc | Kết quả |
|---|---|
| Gói `planner` | 12 lớp xử lý có interface và Impl. Số 67–117 có tên trong `PlannerFeature`. Logic đọc câu rời khỏi `constants` |
| Con số nghiệp vụ, mã HTTP | Có tên trong `...Limits`, `HttpCodes`, `TimeUnits` |
| Mã việc, trạng thái, từ khóa | Có tên trong `...Codes`, `...Words`, `ResultFields` |
| Lớp quá 400 dòng | Từ 6 còn 1: `VietnameseTimeParser`, từ 844 xuống 749 dòng |
| Lớp `ConversationServiceImpl` | Tách thành nhận tin (`ConversationService`), hiểu câu (`UnderstandingService`) và việc xét trước (`FirstStepService`) |
| `CodeRulesTest` | Thêm hai luật: lớp xử lý phải có interface, mã HTTP phải có tên |

Còn lại trong `code-debt.txt`: 24 cặp gói gọi vòng, 23 file có hàm dài hơn 60 dòng, 6 file có mẫu nhận dạng ngoài `constants`.

Các con số trên là của đợt 2. Đợt 3 đã xử lý tiếp phần còn lại, kết quả ở [file 32](32-KE-HOACH-REFACTOR-DOT-3.md).

## 1. Tóm tắt

- **Service chỉ là interface.** Toàn bộ code nằm trong `service/impl/...ServiceImpl.java`, giống HR-V5.
- **Không hardcode.** Câu trả lời, mã, con số, mẫu câu và SQL đều có chỗ riêng, có tên đọc là hiểu.
- **Người dùng không thấy gì đổi.** Bot phải trả lời giống từng chữ trước và sau refactor.
- **Chia 10 bước nhỏ (R0 đến R9).** Mỗi bước chạy đủ test rồi mới sang bước sau.

## 2. Hiện trạng đo được

Đo ngày 23/12/2026 trên `reminder-bot/src/main/java`, 148 file, 23.153 dòng.

| Vấn đề | Số đo |
|---|---:|
| Service, component có code nằm thẳng trong lớp, không có interface | 44 lớp |
| Câu tiếng Việt viết thẳng trong code | khoảng 2.380 |
| Mẫu regex viết thẳng trong code | khoảng 1.670 |
| Câu SQL viết thẳng trong service và controller | khoảng 315, ở 22 file |
| Con số lớn hơn 2 viết thẳng trong code | khoảng 1.170 |
| Hàm dài hơn 60 dòng | 34, trong đó 16 hàm trên 100 dòng |
| Cặp gói gọi vòng lẫn nhau | 9 |

Các số "khoảng" do script đếm chữ, có thể lệch vài phần trăm.

**Lớp nặng nhất**

| Lớp | Dòng | Hàm dài nhất |
|---|---:|---|
| `Everyday` | 1.680 | `reminderEdits` 111 dòng |
| `SpendingService` | 1.216 | `route` 176 dòng |
| `ConversationService` | 939 | `route` 189 dòng, 15 phụ thuộc |
| `FollowUp` | 929 | `money` 128 dòng |
| `VietnameseTimeParser` | 883 | `parse` 442 dòng |
| `ChatEdits` | 557 | `handle` 198 dòng |
| `OrganizerChat` | 505 | `route` 293 dòng |

**Ví dụ hardcode gây khó sửa**

| Giá trị | Đang nằm ở đâu |
|---|---|
| Hạn 5 phút chờ xác nhận, viết là `300` | Hơn 10 chỗ trong 9 file |
| Ngưỡng cảnh báo ngân sách 80%, viết là `cap-cap/5` | 2 chỗ trong `BudgetBook` |
| Định dạng `dd/MM/yyyy` | 7 file |
| "Số tiền không hợp lệ." | 6 chỗ trong 4 file |
| `select id from app_user where id=? for update` | 11 chỗ |
| Mã `"HABIT"`, `"PROJECT"`, `"BILL"`, `"PAY"`... | 21 mã, mỗi mã nằm ở từ 2 file |

Muốn đổi hạn xác nhận từ 5 lên 10 phút, hiện phải sửa hơn 10 chỗ và rất dễ sót.

## 3. Lấy gì từ HR-V5

| HR-V5 làm | Bot sẽ làm |
|---|---|
| Mỗi module có `constants, domain, dto, job, repository, rest, service, service/impl, utils` | Theo y hệt |
| `DailyTaskService` là interface, `DailyTaskServiceImpl` chứa code | Theo y hệt |
| `DailyTaskConstants` gom mã theo nhóm; trạng thái có hành vi thì dùng enum | Theo. Ưu tiên enum vì trình biên dịch bắt được lỗi gõ sai |
| `DailyTaskApiMessages` gom câu báo, có hàm cho câu cần ghép tên | Theo, đặt tên `...Messages` |
| `DailyTaskSchedulerProperties` giữ giá trị cấu hình có mặc định | Theo |
| Tên viết đủ chữ, tránh từ đã mang nghĩa khác trong dự án | Theo |
| Một việc một hàm; hàm nhiều bản ghi gọi lại hàm một bản ghi | Theo |
| Tìm kiếm đặt tên `paging<Entity>s`, xóa đặt tên `deleteById` | Theo cho hàm mới |

**Bốn chỗ cố ý làm khác**

| HR-V5 | Bot | Vì sao |
|---|---|---|
| `@Autowired` vào trường | Giữ tiêm qua constructor như hiện tại | Thiếu phụ thuộc là báo lỗi ngay, viết test dễ hơn |
| Chỉ dùng JPQL/JPA | Giữ SQL, nhưng chuyển hết vào `repository/impl` | Đổi cả cách truy vấn cùng lúc với đổi cấu trúc thì khó tìm lỗi |
| Xóa mềm bằng `voided` | Giữ xóa thật với dữ liệu cá nhân | Trang quyền riêng tư đang hứa là xóa |
| Lớp hằng dùng chung lớn như `HrConstants` | Mỗi module một file nhỏ | File hằng quá lớn cũng khó đọc như hardcode |

## 4. Cấu trúc đích

```
vn.botnhacviec
├── common/            constants, utils dùng chung (tiền, ngày, chữ)
├── config/            cấu hình Spring và AppProperties
├── channel/           telegram, zalo và interface chung
├── language/          bộ đọc tiếng Việt (gói parser hiện nay)
├── conversation/      nhận tin, chọn bộ xử lý, nhớ ngữ cảnh, đưa lựa chọn
├── reminder/          lời nhắc, gửi nhắc
├── briefing/          bản tin sáng, tối
├── daily/             thời tiết, tin tức
├── note/              ghi chú và trợ lý AI
├── expense/           thu chi, báo cáo, chuyến đi
├── budget/  wallet/  debt/
├── personalitem/      dự án, việc, thói quen, hóa đơn, mục tiêu, liên hệ
├── personalfile/      tài liệu, ảnh, giọng nói
├── team/  user/  account/
```

Bên trong mỗi module:

```
budget/
├── constants/   BudgetConstants, BudgetMessages, BudgetPhrasePatterns
├── domain/      bản ghi dữ liệu
├── dto/         dữ liệu trả ra web
├── job/         việc chạy theo giờ (nếu có)
├── repository/  BudgetRepository
│   └── impl/    BudgetRepositoryImpl   ← SQL chỉ nằm ở đây
├── rest/        controller
├── service/     BudgetService          ← chỉ interface
│   └── impl/    BudgetServiceImpl      ← code nằm ở đây
└── utils/       hàm thuần, không gọi cơ sở dữ liệu
```

## 5. Quy tắc bắt buộc

### 5.1 Service và Impl

1. File trong `service/` chỉ là `interface`, kèm một dòng chú thích tiếng Việt cho mỗi hàm.
2. `@Service` chỉ xuất hiện trong `service/impl/`, tên lớp kết thúc bằng `Impl`.
3. Nơi khác chỉ được gọi interface, không gọi thẳng lớp Impl.
4. Controller không chứa nghiệp vụ và không chứa SQL.
5. Hàm thuần như đọc giờ, đổi số tiền đặt trong `utils`, không cần interface.
6. **Không cần Impl:** cấu hình, controller, bộ lọc web, `TimeProvider`, `ChannelRegistry`, lớp job chỉ gọi service. HR-V5 cũng để riêng những lớp kỹ thuật này.

### 5.2 Không hardcode

| Loại | Để ở đâu | Ví dụ |
|---|---|---|
| Câu trả lời cho người dùng | `<Module>Messages` | `BudgetMessages.overLimit(amount)` |
| Mã trạng thái, loại, hành động | enum trong `constants` | `PersonalItemKind.HABIT` |
| Con số thuộc nghiệp vụ | `<Module>Constants` | `BudgetConstants.WARNING_PERCENT` |
| Con số người vận hành muốn chỉnh | `AppProperties` và `application.yml` | `app.reminder.nag.interval` |
| Mẫu câu nhận dạng | `<Module>PhrasePatterns`, dạng `Pattern` biên dịch sẵn | `BudgetPhrasePatterns.SET_LIMIT` |
| Danh sách dài như ngân hàng, từ đồng nghĩa, mẫu tin | file trong `resources` | `reference/banks.csv` |
| SQL | hằng `private static final` trong `RepositoryImpl` | `LOCK_USER_SQL` |
| Tiền tố nút bấm | enum `ButtonAction` | `ButtonAction.CHOOSE_OPTION` thay cho `"opt:"` |

**Được phép viết thẳng:** `0`, `1`, `2`, chuỗi rỗng, dấu cách, nội dung log cho lập trình viên và dữ liệu trong test.

**Đặt tên theo ý nghĩa, không theo giá trị.** `CONFIRMATION_TIMEOUT` là đúng, `FIVE_MINUTES` là sai.

### 5.3 Kích thước và tên

- Lớp Impl tối đa 400 dòng, hàm tối đa 60 dòng.
- Không đặt tên chung chung như `Everyday`, `handle`, `route`, `Step`, `f`, `s`, `x`.
- Trước khi đặt tên, tìm xem từ đó đã có nghĩa khác chưa. Ví dụ `focus` đã là "ngữ cảnh đang nói", nên tính năng đếm giờ tập trung phải tên khác.

## 6. Ví dụ trước và sau

**Trước**, trong `BudgetBook.java`:

```java
String status = used > cap ? "🔴 Vượt " + money(used-cap)
        : used == cap ? "🔴 Đã hết hạn mức"
        : used >= cap-cap/5 ? "🟠 Đã dùng " + Math.round(100.0*used/cap) + "%"
        : estimate > cap ? "🟡 Có thể vượt cuối tháng" : "";
```

**Sau**, chia thành ba file:

```java
// budget/constants/BudgetConstants.java
public final class BudgetConstants {
    /** Từ mức này trở lên thì cảnh báo sắp hết hạn mức. */
    public static final int WARNING_PERCENT = 80;
    private BudgetConstants() {}
}

// budget/constants/BudgetMessages.java
public final class BudgetMessages {
    public static final String LIMIT_REACHED = "🔴 Đã hết hạn mức";
    public static final String MAY_EXCEED_THIS_MONTH = "🟡 Có thể vượt cuối tháng";
    public static String overLimit(long amount) { return "🔴 Vượt " + MoneyFormat.dong(amount); }
    public static String usedPercent(long percent) { return "🟠 Đã dùng " + percent + "%"; }
    private BudgetMessages() {}
}

// budget/service/impl/BudgetServiceImpl.java
private String describeStatus(BudgetUsage usage) {
    return switch (usage.status()) {
        case OVER_LIMIT -> BudgetMessages.overLimit(usage.overAmount());
        case LIMIT_REACHED -> BudgetMessages.LIMIT_REACHED;
        case NEAR_LIMIT -> BudgetMessages.usedPercent(usage.usedPercent());
        case MAY_EXCEED -> BudgetMessages.MAY_EXCEED_THIS_MONTH;
        case NORMAL -> "";
    };
}
```

`cap-cap/5` là phép chia số nguyên, nên khi tách thành `WARNING_PERCENT` phải có test cho hạn mức lẻ, tránh lệch 1 đồng ở mốc 80%.

## 7. Bảng chuyển lớp

Mỗi tên ở cột phải gồm một interface trong `service/` và một lớp `...Impl` trong `service/impl/`, trừ khi ghi khác.

### 7.1 Hội thoại

| Hiện tại | Chuyển thành |
|---|---|
| `ConversationService` (939) | `ConversationService` chỉ nhận tin và chạy chuỗi xử lý · `ButtonActionService` · `ChatCommandService` · `BriefingSettingService` · `AccountLinkService` |
| `Everyday` (1.680) | `ReminderPhraseTranslator` · `AgendaPhraseTranslator` · `MoneyPhraseTranslator` · `DebtPhraseTranslator` · `NotePhraseTranslator` · `SettingPhraseTranslator` · `ConversationMemoryService` · `ChoicePromptService` |
| `FollowUp` (929) | `FollowUpResolver` điều phối · `ReminderFollowUpResolver` · `MoneyFollowUpResolver` · `DebtFollowUpResolver` · `NoteFollowUpResolver` · `TopicFollowUpResolver` · `utils/FollowUpTextExtractor` |
| `ChatEdits` (557) | `ItemEditService` · `ItemDeletionService` |
| `ChatPlans` | `ReminderDraftService` |
| `ChatCoach` | `PhraseTeachingService` |
| `SharedPhrases` | `SharedPhraseService` |
| `ConversationFeedback` | `ConversationFeedbackService` |
| `ConversationFocus` | `ConversationFocusService`, số ô `-20` đến `-28` thành enum `FocusSlot` |
| `CallbackHandler` | `ReminderButtonService` |
| `GroupConversation` | `GroupConversationService` |
| `MessageSender` | `MessageSendingService` |
| `Replies` | `constants/ReminderMessages` và `utils/ReplyBuilder` |
| `Clauses`, `ChatIntent` | `utils/ClauseSplitter`, `utils/ChatIntentClassifier` |

### 7.2 Tiền

| Hiện tại | Chuyển thành |
|---|---|
| `SpendingService` (1.216) | `ExpenseConversationService` · `ExpenseEntryService` · `ExpenseReportService` · `TripService` |
| `SpendingBatch` | `ExpenseBatchService` |
| `EntryActions` | `ExpenseEntryEditService` |
| `MoneyPlans` | `MoneyPlanService` |
| `TransactionInterpreter` | `TransactionInterpreterService` |
| `FinanceMemory`, `FinancePolicy`, `FinanceDelivery` | `FinanceContextService`, `FinancePolicyService`, `FinanceReplyDeliveryService` cùng `job/FinanceReplyRetryJob` |
| `DebtBook`, `DebtLedger` | `DebtConversationService`, `DebtLedgerService` |
| `BudgetBook`, `WalletBook` | `BudgetService`, `WalletService` |
| `Organizer`, `OrganizerChat` | `PersonalItemService`, `PersonalItemConversationService` |
| `PersonalFiles` | `PersonalFileService` · `MediaRecognitionService` |
| `DebtLanguage`, `SpendingText`, `MediaMoney`, `MoneyIntent`, `XlsxWriter` | `utils` và `...PhrasePatterns` của module tương ứng |
| `ExpenseCategory`, `IncomeSource` | enum trong `constants`, từ khóa tách sang `resources/reference` |
| `FinanceController`, `DebtController`, `WalletController`, `OrganizerController`, `PersonalFileController` | `rest/`, 9 câu SQL trong `FinanceController` chuyển xuống repository |

### 7.3 Phần còn lại

| Hiện tại | Chuyển thành |
|---|---|
| `ReminderService` | `ReminderService` · `ReminderOccurrenceService` cho phần sửa một buổi |
| `DeliveryService`, `ReminderScheduler` | `ReminderDeliveryService`, `job/ReminderDispatchJob` |
| `DailyDigestJob` | `BriefingService`, `job/BriefingJob` |
| `TeamJobs` | `TeamSummaryService`, `job/TeamSummaryJob` |
| `DailyInfo` | `WeatherService` · `NewsService` · `UserPlaceService` · `DailyInfoConversationService` |
| `AssistantService`, `NoteService`, `CryptoService` | Giữ tên, tách interface và Impl. Câu nhắc cho AI chuyển vào `resources/prompts` |
| `TeamService`, `TeamNotifier` | `TeamService`, `TeamNotificationService` |
| `UserService`, `PasswordService`, `WebAuthService` | Giữ tên, tách interface và Impl |
| `DashboardService` | `DashboardService` · `DashboardCalendarService` · `DashboardTeamService`, record chuyển sang `dto` |
| `AccountGuard`, `PersonalData` | `AccountGuardService`, `PersonalDataService`, SQL chuyển xuống repository |
| `VietnameseTimeParser` | Giữ là hàm thuần; tách `parse` 442 dòng thành các bước đọc ngày, giờ, lặp lại, nhắc trước, nội dung |

## 8. Chuỗi xử lý tin nhắn

Hiện thứ tự "bộ nào đọc câu trước" nằm trong một hàm 189 dòng. Thêm tính năng là phải sửa hàm đó.

```java
public interface MessageHandler {
    /** Trả rỗng nếu câu này không thuộc phần mình. */
    Optional<BotReply> tryHandle(MessageContext context);
}
```

- Mỗi tính năng có một `MessageHandler`, thứ tự khai trong enum `HandlerOrder`.
- `ConversationServiceImpl` chỉ chạy lần lượt và dừng ở bộ đầu tiên trả lời.
- Thứ tự ban đầu chép y như hiện nay: bản nháp đang chờ → câu nói tắt → mục cá nhân → thời tiết, tin → tiền → nợ → ghi chú → lời nhắc → lớp hiểu muộn → đưa lựa chọn.
- 30 tính năng mới chỉ cần thêm một handler, không đụng vào các phần cũ.

## 9. Lưới an toàn

1. **Ảnh chụp câu trả lời.** Trước khi sửa, chạy 1.500 đoạn hội thoại, 500 câu rời và 72 hội thoại dài, rồi lưu nguyên văn mọi câu trả lời, nút bấm và số bản ghi. Sau mỗi bước, so lại từng chữ. Khác một chữ cũng dừng.
2. **11.554 test hiện có** chạy đủ sau mỗi bước, khoảng 100 giây khi chia ba phần song song.
3. **`CodeRulesTest` mới** tự đọc mã nguồn và báo lỗi khi:
   - `@Service` nằm ngoài `service/impl`, hoặc file trong `service/` không phải interface.
   - SQL nằm ngoài `repository/impl`.
   - Câu tiếng Việt, mẫu regex hoặc số lạ nằm trong Impl.
   - Hàm dài hơn 60 dòng, lớp dài hơn 400 dòng.
   - Hai gói gọi vòng lẫn nhau.
4. **Danh sách nợ chỉ được giảm.** Lúc đầu test ghi nhận số vi phạm hiện tại. Mỗi bước số này phải nhỏ đi, code mới không được thêm vi phạm.
5. **Test phá thử.** Cố ý thêm một câu hardcode để chắc rằng `CodeRulesTest` có báo.

## 10. Các bước

| Bước | Làm gì | Xong khi |
|---|---|---|
| **R0 · Chốt nền** | Commit phần train đang nằm trên máy. Sửa 3 lỗi ở mục 11. Chụp câu trả lời | Có commit làm mốc, ảnh chụp chạy lại hai lần giống nhau |
| **R1 · Khung** | Tạo `CodeRulesTest`, `ButtonAction`, `FocusSlot`, `PersonalItemKind`, `MoneyFormat`, `DateFormats`, `ConversationConstants` | 21 mã dùng nhiều nơi thành enum, số `300` chờ xác nhận còn đúng một chỗ |
| **R2 · Module nhỏ** | `budget`, `wallet`, `daily`, `user` sang cấu trúc mới | Bốn module không còn vi phạm, dùng làm mẫu cho phần sau |
| **R3 · Lời nhắc** | `reminder`, `briefing`, job. Tách `deliver` 148 dòng | Test gửi, nhắc lặp, giờ yên lặng đạt |
| **R4 · Nợ và mục cá nhân** | `debt`, `personalitem`, `personalfile` | Hai hàm 201 và 293 dòng đã tách |
| **R5 · Thu chi** | `expense`, đưa toàn bộ SQL tiền xuống repository | Không còn SQL trong service, tổng tiền khớp ảnh chụp |
| **R6 · Chuỗi xử lý** | `MessageHandler`, tách `ConversationService`, `ChatEdits` | `ConversationServiceImpl` dưới 250 dòng |
| **R7 · Lớp đời thường** | Tách `Everyday`, `FollowUp`, gom 650 mẫu regex | Điểm vẫn 1.200/0/0 và 288/12/0, không ghi sai |
| **R8 · Bộ đọc tiếng Việt** | Tách `VietnameseTimeParser.parse` | 126 câu gốc và toàn bộ test giờ đạt |
| **R9 · Ghi chú, nhóm, web** | `note`, `team`, `account`, bảng điều khiển. Gỡ hết gói gọi vòng | Danh sách nợ của `CodeRulesTest` về 0 |

Mỗi bước là một hoặc vài commit riêng, để hoàn tác từng bước được. Bước R7 khó nhất vì thứ tự mẫu câu ảnh hưởng kết quả, nên chỉ chuyển chỗ, không gộp hay "làm gọn" mẫu.

## 11. Ba lỗi cần sửa ở R0

Mình gặp khi hỏi thử bot để lập kế hoạch này:

| Câu | Bot đang làm | Phải làm |
|---|---|---|
| xe thay nhớt lúc 12000 km | **Ghi chi 12.000 đ** | Không ghi tiền, vì `km` không phải đơn vị tiền |
| mai mưa thì nhắc mình mang áo mưa | Đặt nhắc 8h dù trời có mưa hay không | Nói rõ chưa nhắc theo thời tiết được, hỏi có muốn nhắc luôn không |
| hôm nay còn tiêu được bao nhiêu | Trả lời tổng đã chi | Trả lời phần còn lại của hạn mức |

Sửa trước khi chụp câu trả lời, để ảnh chụp không giữ lại lỗi. Làm cùng lúc các lỗi ở mục 4 của [kế hoạch train 18](18-KE-HOACH-TRAIN-30-TINH-NANG.md).

## 12. Rủi ro

| Rủi ro | Cách chặn |
|---|---|
| Đổi thứ tự mẫu câu làm bot hiểu khác | So ảnh chụp từng chữ; R7 chỉ di chuyển |
| `@Transactional` mất tác dụng khi hàm gọi nội bộ trong cùng lớp | Rà 101 chỗ `@Transactional` khi tách; test hai người ghi cùng lúc |
| 26 lớp chỉ dùng được trong gói cũ, chuyển gói là lỗi biên dịch | Mở quyền qua interface, không mở thẳng lớp Impl |
| Gọi vòng giữa các service sau khi tách | Dùng sự kiện như `ReminderSent`, hoặc đưa phần chung xuống `common` |
| Web hỏng vì đổi API | Giữ nguyên đường dẫn và tên trường, có `WebFlowTest` |
| Dữ liệu cũ | R0 đến R9 không đổi bảng nào |

## 13. Không làm trong đợt refactor

- Không thêm tính năng, không đổi câu trả lời, trừ 3 lỗi ở mục 11.
- Không đổi tên bảng, cột, đường dẫn API.
- Không chuyển SQL sang JPA.
- Không đụng tới giao diện web.
