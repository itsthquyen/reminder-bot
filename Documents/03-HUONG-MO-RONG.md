# 🚀 HƯỚNG MỞ RỘNG: CÁ NHÂN → NHÓM → TRUNG TÂM / GIA SƯ

> Phiên bản 1.0, 15/12/2026
> Đi kèm [`01-KE-HOACH-CHI-TIET.md`](01-KE-HOACH-CHI-TIET.md) (lõi kỹ thuật) và [`02-HUONG-DAN-CAU-HINH.md`](02-HUONG-DAN-CAU-HINH.md) (cấu hình nền tảng).
> File này là **lộ trình sản phẩm 6 tháng**. Nếu khác với file 01, **làm theo file này**.

---

## Mục lục
1. [Tầm nhìn & lý do chọn hướng](#1-tầm-nhìn--lý-do-chọn-hướng)
2. [Tổng quan 3 giai đoạn](#2-tổng-quan-3-giai-đoạn)
3. [Giai đoạn 1: Bot nhắc việc cá nhân](#3-giai-đoạn-1-bot-nhắc-việc-cá-nhân-tháng-1)
4. [Giai đoạn 2: Nhóm + Zalo](#4-giai-đoạn-2-nhóm--zalo-tháng-2)
5. [Giai đoạn 3: Trung tâm / gia sư](#5-giai-đoạn-3-trung-tâm--gia-sư-tháng-36)
6. [Kiến trúc để mở rộng](#6-kiến-trúc-để-mở-rộng)
7. [Database bổ sung theo giai đoạn](#7-database-bổ-sung-theo-giai-đoạn)
8. [Lịch làm việc 6 tháng](#8-lịch-làm-việc-6-tháng)
9. [Chỉ số đo & cổng quyết định](#9-chỉ-số-đo--cổng-quyết-định)
10. [Rủi ro riêng của hướng mở rộng](#10-rủi-ro-riêng-của-hướng-mở-rộng)
11. [Những thứ CHƯA làm (để sau)](#11-những-thứ-chưa-làm-để-sau)

---

## 1. Tầm nhìn & lý do chọn hướng

**Tầm nhìn:** *Hệ thống nhắc việc và giữ liên lạc qua Zalo/Telegram cho trung tâm dạy thêm và gia sư ở Việt Nam*, bắt đầu từ một bot nhắc việc cá nhân.

| Câu hỏi | Trả lời |
|---|---|
| Vì sao không dừng ở bot cá nhân? | Người dùng cá nhân ít chịu trả tiền vì đã có nhiều app miễn phí |
| Vì sao làm cá nhân và nhóm trước? | Để **xây và chạy thử phần lõi** (hẹn giờ, gửi tin đa kênh, đọc tiếng Việt) với người thật, gần như không tốn chi phí tìm khách |
| Vì sao chọn trung tâm / gia sư? | Nhu cầu rõ (nhắc lịch học, nhắc học phí, báo đổi lịch). Phụ huynh dùng Zalo. Nhiều sinh viên đi dạy gia sư nên dễ hiểu và dễ tiếp cận khách hàng. Trung tâm nhỏ ít có phần mềm riêng |
| Phần lõi tái sử dụng được bao nhiêu? | Khoảng 70%: scheduler, adapter Telegram/Zalo, parser, thanh toán. Phần làm thêm: workspace, web dashboard, quản lý học sinh/lớp/học phí |

---

## 2. Tổng quan 3 giai đoạn

```
 THÁNG 1            THÁNG 2                   THÁNG 3        THÁNG 4–5              THÁNG 6
┌──────────┐    ┌────────────────────┐    ┌───────────┐  ┌────────────────────┐  ┌────────────┐
│ CÁ NHÂN  │ →  │ NHÓM + ZALO        │ →  │ PHỎNG VẤN │→ │ BẢN TRUNG TÂM      │→ │ THU PHÍ    │
│ Telegram │    │ giao việc, tiến độ │    │ 5–10 trung│  │ web dashboard, lịch│  │ 3–5 khách  │
│ tự dùng  │    │ 50–100 sinh viên   │    │ tâm/gia sư│  │ học, học phí, Zalo │  │ trả tiền   │
└──────────┘    └────────────────────┘    └───────────┘  └────────────────────┘  └────────────┘
   Hướng 1             Hướng 2                         Hướng 3
```

**Thay đổi so với file 01:**
- Thứ tự nền tảng đổi thành **Telegram → Zalo → Messenger**. Zalo lên trước vì phụ huynh và trung tâm dùng Zalo. Messenger để sau tháng 6, chỉ làm khi khách yêu cầu.
- Database có **workspace** từ ngày đầu (mục 6–7).
- Thêm **web dashboard** từ tháng 2 (bản xem tiến độ nhóm), mở rộng ở tháng 4–5.

---

## 3. Giai đoạn 1: Bot nhắc việc cá nhân (tháng 1)

**Mục tiêu:** bạn tự dùng mỗi ngày. Phần lõi chạy ổn định.

### Tính năng
Làm theo file 01, mục 2: **F1–F13** (tạo nhắc bằng câu tiếng Việt, xác nhận, hoãn, danh sách, nhắc lặp, tóm tắt sáng, giờ yên lặng).

### Điểm khác so với file 01
- Khi người dùng `/start` → tự tạo **workspace cá nhân** (`type = PERSONAL`), người dùng là `OWNER`.
- Mọi nhắc đều gắn `workspace_id`.
- Viết **REST API nội bộ** song song với lệnh chat (ví dụ `GET /api/workspaces/{id}/reminders`) để tháng 2 có web.

### Điều kiện chuyển sang giai đoạn 2
- [ ] Bạn đã dùng bot liên tục ≥ 14 ngày
- [ ] Parser đúng ≥ 95% câu bạn nhắn (ghi lại câu sai để thêm test)
- [ ] Không mất nhắc nào sau khi restart server
- [ ] Đã chạy trên VPS với Docker

---

## 4. Giai đoạn 2: Nhóm + Zalo (tháng 2)

**Mục tiêu:** 50–100 sinh viên dùng thật. Chế độ nhóm hoạt động. Zalo kết nối xong.

### 4.1 Chế độ nhóm (Telegram trước)
| # | Tính năng | Cách dùng |
|---|---|---|
| G1 | Tạo workspace nhóm | Thêm bot vào nhóm Telegram → bot tự tạo workspace `GROUP`, người thêm bot là `OWNER` |
| G2 | Giao việc | `@Nam làm slide deadline thứ 5 20h` hoặc `/giao @Nam làm slide thứ 5` |
| G3 | Nhắc theo người | Bot nhắn riêng Nam trước deadline 1 ngày và 2 giờ. Nam bấm **✔️ Xong** → bot báo nhóm |
| G4 | Tiến độ | `/tiendo` → danh sách việc: ✅ xong / ⏳ đang làm / 🔴 trễ |
| G5 | Việc của tôi | `/cuatoi` (nhắn riêng bot) → việc của bạn ở mọi nhóm |
| G6 | Báo trễ hạn | Quá deadline chưa xong → bot nhắc người đó + thông báo nhẹ trong nhóm |
| G7 | Tổng kết tuần | Tối Chủ nhật: tuần này nhóm xong bao nhiêu việc, ai đóng góp nhiều |
| G8 | Trang tiến độ web | `/web` → link (có mã bảo mật, hết hạn sau 7 ngày) mở trang xem tiến độ nhóm, chỉ đọc |

> **Lưu ý nền tảng:** Bot Telegram vào nhóm được. **Zalo OA và Page Messenger thường không tham gia nhóm chat được** như Telegram. Vì vậy trên Zalo, chế độ nhóm hoạt động theo kiểu **mỗi thành viên nhận nhắc riêng** và xem tiến độ qua trang web (G8).

### 4.2 Kết nối Zalo
- Làm theo file 02, mục 3. Thử **Zalo Bot** trước, không được thì dùng **Zalo OA**.
- `/lienket` để gộp tài khoản Telegram và Zalo của cùng một người.
- Áp dụng chiến lược khung tương tác (file 01, mục 9).

### 4.3 Web bản đầu
- **Backend:** REST API trên chính project Spring Boot.
- **Frontend:** **React + Vite** (nếu bạn quen React), hoặc Flutter Web nếu muốn tận dụng Flutter. Tháng 2 chỉ cần **1 trang** tiến độ nhóm.
- **Đăng nhập:** chưa cần. Dùng link có mã bảo mật (G8). Đăng nhập thật để tháng 4.

### 4.4 Tìm người dùng (tháng 2)
- Dùng cho chính nhóm bài tập lớn của bạn → mỗi thành viên là một người dùng mới.
- Đăng vào nhóm lớp, khoa, CLB; quay video 15 giây cảnh *"giao việc trong nhóm, bot tự nhắc"*.
- Hỏi 5 người dùng tích cực nhất: *"Nếu bot biến mất, bạn có tiếc không? Vì sao?"*

### Điều kiện chuyển sang giai đoạn 3
- [ ] ≥ 50 người dùng, ≥ 10 nhóm hoạt động
- [ ] ≥ 30% người dùng vẫn dùng sau 2 tuần
- [ ] Zalo gửi nhắc ổn định ≥ 1 tuần

---

## 5. Giai đoạn 3: Trung tâm / gia sư (tháng 3–6)

### 5.1 Tháng 3: Phỏng vấn khách hàng TRƯỚC khi code

**Đây là bước quan trọng nhất của giai đoạn 3.** Không code tính năng trung tâm trước khi nói chuyện với ít nhất 5 người.

**Phỏng vấn ai:**
- 3–5 **gia sư tự do** (bạn bè, nhóm Facebook gia sư)
- 3–5 **trung tâm nhỏ** (tiếng Anh, toán, luyện thi) gần trường hoặc nhà bạn
- 2–3 **phụ huynh**

**Bộ câu hỏi (hỏi về việc đã xảy ra, không hỏi "bạn có muốn…"):**
1. Anh/chị đang quản lý lịch học của học sinh bằng gì? (sổ, Excel, Zalo, phần mềm…)
2. Tuần vừa rồi có học sinh nào nghỉ mà không báo không? Chuyện đó xảy ra bao lâu một lần?
3. Khi cần đổi lịch hoặc nghỉ, anh/chị báo cho phụ huynh thế nào? Mất bao lâu?
4. Thu học phí thế nào? Tháng trước có bao nhiêu phụ huynh đóng trễ? Anh/chị nhắc ra sao?
5. Mỗi tuần anh/chị mất bao nhiêu thời gian cho việc nhắn tin, nhắc nhở, tính học phí?
6. Đã từng dùng phần mềm quản lý trung tâm nào chưa? Vì sao dùng hoặc bỏ?
7. Nếu một công cụ tự nhắc lịch và nhắc học phí qua Zalo, cái gì là **bắt buộc phải có**?
8. Hiện anh/chị trả tiền cho công cụ nào hằng tháng? Bao nhiêu?
9. (Cuối buổi) Nếu tháng sau có bản dùng thử miễn phí, anh/chị có muốn dùng không? Cho em xin số Zalo để gửi.

**Ghi lại** vào bảng: tên, loại, số học sinh, vấn đề lớn nhất, đang dùng gì, có đồng ý dùng thử không.

**Cổng quyết định cuối tháng 3:**
| Kết quả | Quyết định |
|---|---|
| ≥ 3 nơi đồng ý dùng thử, cùng kêu về **nhắc lịch / học phí** | ✅ Làm bản trung tâm như mục 5.3 |
| Họ kêu về vấn đề khác (ví dụ chấm bài, tuyển sinh) | 🔄 Điều chỉnh tính năng theo vấn đề đó |
| < 2 nơi quan tâm | 🔄 Thử ngách khác cùng mô hình: spa/nail, phòng gym, nha khoa (nhắc lịch hẹn) |

### 5.2 Chân dung khách hàng
| Nhân vật | Mô tả | Cần gì nhất |
|---|---|---|
| **Gia sư tự do** | Sinh viên/giáo viên, 5–20 học sinh, dạy tại nhà | Nhắc lịch, đổi lịch nhanh, tính học phí theo buổi |
| **Chủ trung tâm nhỏ** | 50–300 học sinh, 2–10 giáo viên | Bớt việc nhắn tin, thu học phí đúng hạn, theo dõi điểm danh |
| **Giáo viên ở trung tâm** | Dạy nhiều lớp | Điểm danh nhanh trên điện thoại, giao bài tập |
| **Phụ huynh** | Bận, dùng Zalo | Biết con có đi học không, nhận thông báo học phí rõ ràng, chuyển khoản dễ |
| **Học sinh** | Cấp 2–3, dùng Zalo/Telegram | Nhắc lịch học, nhắc làm bài |

### 5.3 Tính năng bản trung tâm (tháng 4–5)

**A. Quản lý cơ bản (web dashboard)**
| # | Tính năng |
|---|---|
| C1 | Tạo trung tâm (workspace `CENTER`), mời giáo viên (vai trò `ADMIN` / `TEACHER`) |
| C2 | Danh sách học sinh + phụ huynh (nhập tay hoặc **nhập từ file Excel**) |
| C3 | Lớp học: tên, giáo viên, học phí (theo tháng hoặc theo buổi), học sinh trong lớp |
| C4 | Lịch học lặp lại (ví dụ T2-T4-T6 18h–19h30), tự sinh các buổi học |

**B. Nhắc tự động (giá trị chính)**
| # | Tính năng |
|---|---|
| C5 | Nhắc lịch học cho học sinh/phụ huynh trước X giờ (trung tâm tự chọn) |
| C6 | **Báo nghỉ / đổi lịch hàng loạt:** bấm 1 nút → mọi phụ huynh trong lớp nhận tin |
| C7 | Nhắc làm bài tập: giáo viên nhắn bot "lớp 9A: làm bài 1–5 trang 30, hạn thứ 6" |
| C8 | Phụ huynh bấm **"Xin nghỉ buổi này"** ngay trong tin nhắc → trung tâm thấy trên dashboard |

**C. Điểm danh & học phí**
| # | Tính năng |
|---|---|
| C9 | Điểm danh: giáo viên mở danh sách trong bot hoặc web, bấm có mặt/vắng → vắng thì tự nhắn phụ huynh |
| C10 | Tính học phí tháng tự động (theo tháng hoặc theo số buổi có mặt) |
| C11 | Gửi phiếu học phí cho phụ huynh qua Zalo, kèm **mã VietQR vào tài khoản của trung tâm** |
| C12 | Đánh dấu đã đóng: **thủ công** (bản đầu) → **tự động** khi trung tâm kết nối SePay/Casso của họ (bản sau) |
| C13 | Nhắc nợ học phí tự động (sau 3, 7, 14 ngày), giọng lịch sự, trung tâm sửa được mẫu |

**D. Báo cáo**
| # | Tính năng |
|---|---|
| C14 | Dashboard: hôm nay có lớp nào, ai vắng, ai chưa đóng học phí |
| C15 | Báo cáo tháng cho phụ huynh: số buổi đi học, nhận xét của giáo viên |

### 5.4 Kết nối phụ huynh với Zalo (luồng quan trọng nhất)
```
Trung tâm thêm học sinh "Nguyễn Văn An", phụ huynh SĐT 09xx
 → Hệ thống tạo mã liên kết (ví dụ AN-4821) + mã QR
 → Trung tâm gửi phụ huynh: "Quét mã, quan tâm Zalo của trung tâm và nhắn AN-4821"
 → Phụ huynh nhắn mã → hệ thống gắn tài khoản Zalo vào hồ sơ phụ huynh
 → Từ đó phụ huynh nhận nhắc lịch, học phí, điểm danh qua Zalo
```
> **Vấn đề khung tương tác của Zalo OA:** tin tư vấn chỉ gửi được trong một khung thời gian sau khi phụ huynh tương tác. Với trung tâm cần gửi chắc chắn (học phí, nghỉ học), dùng **ZNS**: gửi theo số điện thoại bằng mẫu đã duyệt, tính phí theo tin. **Đưa chi phí ZNS vào giá gói** (mục 5.6). Bản đầu có thể dùng song song: phụ huynh tương tác thường xuyên thì gửi tin tư vấn miễn phí, quá khung thì dùng ZNS.

### 5.5 Web dashboard (tháng 4–5)
| Trang | Nội dung |
|---|---|
| Đăng nhập | Email + mã OTP, hoặc đăng nhập Telegram/Zalo. Dùng JWT |
| Tổng quan | Lớp hôm nay, học sinh vắng, học phí chưa đóng, tin nhắn đã gửi |
| Học sinh | Danh sách, thêm/sửa, nhập Excel, trạng thái liên kết Zalo của phụ huynh |
| Lớp & lịch | Tạo lớp, lịch lặp, xem lịch tuần |
| Điểm danh | Theo buổi |
| Học phí | Phiếu theo tháng, trạng thái đóng, gửi nhắc |
| Mẫu tin nhắn | Sửa câu chữ nhắc lịch, học phí, nghỉ học |
| Cài đặt | Thông tin trung tâm, tài khoản ngân hàng, giáo viên, gói dịch vụ |

### 5.6 Bảng giá cho trung tâm (thử nghiệm, điều chỉnh sau phỏng vấn)
| Gói | Giá đề xuất | Giới hạn |
|---|---|---|
| **Dùng thử** | 0đ / 30 ngày | Đủ tính năng |
| **Gia sư** | 99.000đ/tháng | ≤ 20 học sinh, 1 giáo viên |
| **Trung tâm nhỏ** | 299.000đ/tháng | ≤ 150 học sinh, ≤ 5 giáo viên |
| **Trung tâm** | 599.000đ/tháng | ≤ 500 học sinh, không giới hạn giáo viên |
| **Tin ZNS** | Tính theo số tin thực tế (cộng phí vận hành) | Hoặc tặng một lượng tin mỗi tháng trong gói |

> Người dùng cá nhân và nhóm sinh viên: **miễn phí** (hoặc Pro 29k như file 01). Đây là kênh quảng bá, không phải nguồn thu chính.

### 5.7 Bán cho trung tâm (tháng 5–6)
1. Quay lại **những người đã phỏng vấn** ở tháng 3 → mời dùng thử trước.
2. **Cài đặt giúp miễn phí:** bạn nhập danh sách học sinh giúp họ (khoảng 30 phút) để họ thấy giá trị ngay.
3. Sau 2 tuần dùng thử, hỏi: *"Tháng này trung tâm đỡ được bao nhiêu thời gian? Bao nhiêu phụ huynh đóng học phí đúng hạn hơn?"*. Dùng số liệu này để chào khách mới.
4. Kênh tìm khách: nhóm Facebook gia sư và chủ trung tâm, đến trực tiếp các trung tâm gần trường, giới thiệu (trung tâm giới thiệu trung tâm khác được giảm 1 tháng).

### 5.8 Pháp lý & dữ liệu
- Dữ liệu có **trẻ vị thành niên** và **số điện thoại phụ huynh**, là dữ liệu cá nhân cần bảo vệ. Tìm hiểu và tuân thủ quy định về bảo vệ dữ liệu cá nhân hiện hành ở Việt Nam (Nghị định 13/2023/NĐ-CP và Luật Bảo vệ dữ liệu cá nhân).
- Cần: chính sách quyền riêng tư, điều khoản dịch vụ, **thỏa thuận xử lý dữ liệu** với trung tâm (trung tâm là bên thu thập, bạn là bên xử lý).
- Kỹ thuật: mã hóa kết nối (HTTPS), phân quyền chặt (trung tâm A không bao giờ thấy dữ liệu trung tâm B), backup mã hóa, có chức năng **xóa dữ liệu** khi trung tâm ngừng dùng.
- Khi có doanh thu đều: đăng ký hộ kinh doanh, xuất hóa đơn khi khách yêu cầu.

---

## 6. Kiến trúc để mở rộng

### 6.1 Nguyên tắc
1. **Workspace là trung tâm của mọi dữ liệu.** Mọi bảng nghiệp vụ đều có `workspace_id`. Mọi câu truy vấn đều lọc theo workspace (multi-tenant).
2. **Modular monolith:** **một** project Spring Boot, chia module rõ ràng. **Chưa** tách microservice.
3. **API trước, giao diện sau:** chat bot và web dashboard cùng gọi một lớp service.
4. **Người nhận ≠ người dùng:** phụ huynh/học sinh là **contact** (không cần đăng ký tài khoản), chỉ cần liên kết kênh chat để nhận tin.

### 6.2 Module
```
vn.botnhacviec
├── core/            workspace, member, phân quyền (RBAC), audit log
├── channel/         adapter Telegram, Zalo, (Messenger sau)   ← từ file 01
├── messaging/       gửi tin, mẫu tin, khung tương tác, ZNS, hàng đợi gửi
├── reminder/        nhắc cá nhân + scheduler                   ← từ file 01
├── parser/          đọc thời gian tiếng Việt                    ← từ file 01
├── team/            (giai đoạn 2) giao việc, tiến độ nhóm
├── center/          (giai đoạn 3) học sinh, phụ huynh, lớp, lịch, điểm danh
├── billing/         gói dịch vụ, thanh toán của BẠN (thu tiền trung tâm)
├── tuition/         (giai đoạn 3) học phí của TRUNG TÂM (thu tiền phụ huynh)
└── web/             REST API, xác thực JWT, CORS cho dashboard
```
> Tách rõ **billing** (bạn thu tiền trung tâm) và **tuition** (trung tâm thu tiền phụ huynh) để không nhầm luồng tiền.
> Tham khảo **Spring Modulith** để kiểm tra các module không gọi chéo lung tung (không bắt buộc).

### 6.3 Phân quyền
| Vai trò | PERSONAL | GROUP | CENTER |
|---|---|---|---|
| OWNER | Toàn quyền | Toàn quyền, xóa nhóm | Toàn quyền, gói dịch vụ, ngân hàng |
| ADMIN | — | Giao việc cho mọi người | Quản lý học sinh, lớp, học phí |
| TEACHER | — | — | Lớp của mình: điểm danh, giao bài |
| MEMBER | — | Xem, nhận việc, đánh dấu xong | — |

Kiểm tra quyền ở **lớp service** (không chỉ ở controller), ví dụ `@PreAuthorize("@perm.can(#workspaceId, 'TUITION_EDIT')")`.

### 6.4 Hạ tầng khi lớn lên
| Khi nào | Thêm gì |
|---|---|
| Tháng 2 (có web) | Frontend React, Caddy phục vụ thêm domain `app.` |
| > 5.000 tin/ngày | Hàng đợi gửi tin (bảng `outbox` trong PostgreSQL trước, Redis/RabbitMQ sau) |
| > 20 trung tâm | Theo dõi lỗi (Sentry), dashboard số liệu (Grafana), backup ra nơi khác |
| Khi thật sự cần | Tách module messaging thành service riêng → mở đường cho **hướng 4 (API)** |

---

## 7. Database bổ sung theo giai đoạn

> Thay cho phần database ở file 01. **V1** đã được cập nhật trong file 01 (có workspace). Dưới đây là các migration tiếp theo.

### V2: Nhóm (tháng 2)
```sql
-- Liên kết workspace với một nhóm chat (vd nhóm Telegram)
CREATE TABLE workspace_chat (
    id               BIGSERIAL PRIMARY KEY,
    workspace_id     BIGINT NOT NULL REFERENCES workspace(id),
    channel          VARCHAR(20)  NOT NULL,
    external_chat_id VARCHAR(100) NOT NULL,
    UNIQUE (channel, external_chat_id)
);

CREATE TABLE task (
    id            BIGSERIAL PRIMARY KEY,
    workspace_id  BIGINT NOT NULL REFERENCES workspace(id),
    title         VARCHAR(500) NOT NULL,
    assignee_id   BIGINT REFERENCES app_user(id),
    created_by    BIGINT NOT NULL REFERENCES app_user(id),
    deadline      TIMESTAMPTZ,
    status        VARCHAR(20) NOT NULL DEFAULT 'TODO',   -- TODO | DONE | CANCELLED
    done_at       TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_task_ws_status ON task (workspace_id, status);

-- Link xem tiến độ không cần đăng nhập
CREATE TABLE share_link (
    token        VARCHAR(64) PRIMARY KEY,
    workspace_id BIGINT NOT NULL REFERENCES workspace(id),
    expires_at   TIMESTAMPTZ NOT NULL
);
```

### V3: Trung tâm (tháng 4)
```sql
-- Người nhận tin không cần là người dùng (phụ huynh, học sinh)
CREATE TABLE contact (
    id            BIGSERIAL PRIMARY KEY,
    workspace_id  BIGINT NOT NULL REFERENCES workspace(id),
    full_name     VARCHAR(200) NOT NULL,
    phone         VARCHAR(20),
    kind          VARCHAR(20) NOT NULL,                 -- STUDENT | PARENT
    channel_account_id BIGINT REFERENCES channel_account(id),   -- sau khi liên kết Zalo/Telegram
    link_code     VARCHAR(20) UNIQUE,                   -- vd AN-4821
    zns_allowed   BOOLEAN NOT NULL DEFAULT false,       -- đã đồng ý nhận ZNS
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE student (
    id            BIGSERIAL PRIMARY KEY,
    workspace_id  BIGINT NOT NULL REFERENCES workspace(id),
    contact_id    BIGINT NOT NULL REFERENCES contact(id),     -- học sinh
    parent_id     BIGINT REFERENCES contact(id),              -- phụ huynh chính
    status        VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',      -- ACTIVE | PAUSED | LEFT
    note          TEXT
);

CREATE TABLE class_group (
    id            BIGSERIAL PRIMARY KEY,
    workspace_id  BIGINT NOT NULL REFERENCES workspace(id),
    name          VARCHAR(100) NOT NULL,
    teacher_id    BIGINT REFERENCES app_user(id),
    fee_type      VARCHAR(20) NOT NULL DEFAULT 'MONTHLY',     -- MONTHLY | PER_SESSION
    fee_amount    BIGINT NOT NULL DEFAULT 0,
    schedule_rule VARCHAR(200),                               -- vd 'FREQ=WEEKLY;BYDAY=MO,WE,FR'
    start_time    TIME,
    duration_min  INT,
    remind_before INTERVAL DEFAULT '2 hours'
);

CREATE TABLE class_member (
    class_id   BIGINT NOT NULL REFERENCES class_group(id),
    student_id BIGINT NOT NULL REFERENCES student(id),
    joined_at  DATE NOT NULL DEFAULT CURRENT_DATE,
    PRIMARY KEY (class_id, student_id)
);

CREATE TABLE class_session (
    id         BIGSERIAL PRIMARY KEY,
    class_id   BIGINT NOT NULL REFERENCES class_group(id),
    starts_at  TIMESTAMPTZ NOT NULL,
    status     VARCHAR(20) NOT NULL DEFAULT 'SCHEDULED',      -- SCHEDULED | CANCELLED | DONE
    note       TEXT,
    UNIQUE (class_id, starts_at)
);

CREATE TABLE attendance (
    session_id BIGINT NOT NULL REFERENCES class_session(id),
    student_id BIGINT NOT NULL REFERENCES student(id),
    status     VARCHAR(20) NOT NULL,                          -- PRESENT | ABSENT | EXCUSED
    marked_by  BIGINT REFERENCES app_user(id),
    marked_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (session_id, student_id)
);

-- Học phí: trung tâm thu tiền phụ huynh
CREATE TABLE tuition_invoice (
    id            BIGSERIAL PRIMARY KEY,
    workspace_id  BIGINT NOT NULL REFERENCES workspace(id),
    student_id    BIGINT NOT NULL REFERENCES student(id),
    period        VARCHAR(7) NOT NULL,                        -- '2027-03'
    amount        BIGINT NOT NULL,
    transfer_code VARCHAR(20) UNIQUE NOT NULL,                -- nội dung chuyển khoản
    status        VARCHAR(20) NOT NULL DEFAULT 'UNPAID',      -- UNPAID | PAID | WAIVED
    paid_at       TIMESTAMPTZ,
    reminder_count INT NOT NULL DEFAULT 0,
    UNIQUE (student_id, period)
);

-- Mẫu tin nhắn trung tâm tự sửa
CREATE TABLE message_template (
    id           BIGSERIAL PRIMARY KEY,
    workspace_id BIGINT NOT NULL REFERENCES workspace(id),
    code         VARCHAR(50) NOT NULL,                        -- CLASS_REMINDER | TUITION_DUE | ABSENT …
    body         TEXT NOT NULL,                               -- có biến {ten_hoc_sinh}, {gio_hoc}, {so_tien}
    UNIQUE (workspace_id, code)
);

-- Hàng đợi gửi tin (outbox): mọi tin gửi đi đều qua đây
CREATE TABLE outbox_message (
    id            BIGSERIAL PRIMARY KEY,
    workspace_id  BIGINT NOT NULL REFERENCES workspace(id),
    contact_id    BIGINT REFERENCES contact(id),
    account_id    BIGINT REFERENCES channel_account(id),
    body          TEXT NOT NULL,
    send_after    TIMESTAMPTZ NOT NULL DEFAULT now(),
    via           VARCHAR(20),                                -- TELEGRAM | ZALO_CS | ZALO_ZNS
    status        VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    attempts      INT NOT NULL DEFAULT 0,
    cost          BIGINT DEFAULT 0,                           -- chi phí ZNS để tính tiền
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_outbox_pending ON outbox_message (status, send_after);
```

---

## 8. Lịch làm việc 6 tháng

| Tuần | Việc chính | Kết quả |
|---|---|---|
| **T1–T2** | Lõi + Telegram + parser (file 01, tuần 1–2). Có workspace PERSONAL | Bạn tự dùng |
| **T3** | Deploy VPS, Docker, backup | Chạy 24/7 |
| **T4** | Sửa lỗi theo trải nghiệm thật, thêm test parser | Điều kiện giai đoạn 1 ✅ |
| **T5** | Workspace GROUP, `task`, giao việc G1–G3 trên Telegram | Nhóm BTL của bạn dùng |
| **T6** | `/tiendo`, `/cuatoi`, báo trễ, tổng kết tuần | Chế độ nhóm đủ |
| **T7** | Kết nối Zalo (Bot hoặc OA), `/lienket` | Nhận nhắc qua Zalo |
| **T8** | Trang web tiến độ (React), đi tìm người dùng | 50–100 người dùng |
| **T9–T10** | **Phỏng vấn 5–10 trung tâm/gia sư**, tổng hợp | Cổng quyết định tháng 3 |
| **T11** | Đăng nhập web (JWT, OTP), RBAC, module `center`: học sinh, phụ huynh, nhập Excel | |
| **T12** | Lớp, lịch lặp, sinh buổi học, liên kết phụ huynh qua mã | |
| **T13** | Nhắc lịch học, báo nghỉ/đổi lịch hàng loạt, outbox | Giá trị chính chạy được |
| **T14** | Điểm danh (bot + web), báo vắng cho phụ huynh | |
| **T15** | Học phí: tính phiếu, VietQR của trung tâm, đánh dấu đã đóng, nhắc nợ | |
| **T16** | Dashboard tổng quan, mẫu tin nhắn, chính sách quyền riêng tư | Bản trung tâm hoàn chỉnh |
| **T17–T20** | **3–5 trung tâm dùng thử**, cài đặt giúp, sửa theo góp ý | |
| **T21–T22** | ZNS cho tin quan trọng, gói dịch vụ, thanh toán của bạn | |
| **T23–T24** | Chuyển trung tâm dùng thử sang trả phí, tìm khách mới | 🎯 Khách trả tiền đầu tiên |

> Đây là lịch cho **một người làm part-time** (khoảng 15–20 giờ/tuần). Bị trễ 1–2 tuần là bình thường. Ưu tiên giữ đúng **thứ tự**, không cần giữ đúng ngày.

---

## 9. Chỉ số đo & cổng quyết định

| Giai đoạn | Chỉ số chính | Mục tiêu |
|---|---|---|
| 1. Cá nhân | Số ngày bạn dùng liên tục, tỷ lệ parser đúng | 14 ngày, ≥ 95% |
| 2. Nhóm | Người dùng hoạt động hằng tuần, tỷ lệ còn dùng sau 2 tuần | ≥ 50, ≥ 30% |
| 3a. Phỏng vấn | Số nơi đồng ý dùng thử | ≥ 3 |
| 3b. Dùng thử | Số trung tâm dùng ≥ 3 lần/tuần, tỷ lệ phụ huynh liên kết Zalo | ≥ 3, ≥ 60% |
| 3c. Thu phí | Số trung tâm trả tiền, doanh thu tháng (MRR) | ≥ 3, ≥ 1 triệu đồng |

**Nguyên tắc:** chưa đạt cổng thì **chưa sang giai đoạn sau**. Tìm hiểu vì sao trước, rồi sửa hoặc đổi hướng.

---

## 10. Rủi ro riêng của hướng mở rộng

| Rủi ro | Cách xử lý |
|---|---|
| Làm quá nhiều tính năng trước khi có khách | Phỏng vấn trước (tháng 3), chỉ làm C1–C15, không thêm |
| Phụ huynh không chịu liên kết Zalo | Luồng liên kết thật đơn giản (quét QR, nhắn 1 mã); trung tâm nhắn hộ; dự phòng ZNS theo SĐT |
| Chi phí ZNS ăn hết lợi nhuận | Ưu tiên tin tư vấn miễn phí khi còn trong khung; tính phí ZNS vào gói; theo dõi `outbox_message.cost` |
| Trung tâm A thấy dữ liệu trung tâm B | Lọc `workspace_id` bắt buộc ở repository; viết test riêng cho phân quyền |
| Lộ dữ liệu trẻ em / phụ huynh | HTTPS, phân quyền, mã hóa backup, ghi log truy cập, tuân thủ quy định bảo vệ dữ liệu |
| Đã có phần mềm quản lý trung tâm lớn | Đánh vào **ngách nhỏ** (gia sư, trung tâm < 300 học sinh): rẻ, dùng ngay trên Zalo, cài đặt trong 30 phút |
| Bạn quá tải (vừa học vừa làm) | Giữ lịch part-time, cắt tính năng không làm khách trả tiền, rủ thêm 1 bạn làm frontend |

---

## 11. Những thứ CHƯA làm (để sau)

| Chưa làm | Khi nào xem lại |
|---|---|
| Facebook Messenger | Khi ≥ 2 trung tâm yêu cầu |
| App Flutter (hướng 5) | Khi ≥ 10 trung tâm trả phí, giáo viên muốn app điểm danh riêng |
| API bán cho lập trình viên (hướng 4) | Khi module messaging đã ổn định ≥ 6 tháng |
| Tin nhắn thoại, Google Calendar | Khi người dùng cá nhân yêu cầu nhiều |
| Microservice, Kubernetes | Khi một server không còn chịu nổi (còn rất xa) |
| Ngách khác (spa, gym, nha khoa) | Khi trung tâm/gia sư không thành công, hoặc khi đã thành công và muốn mở rộng |
