# 05 · Bộ ca nghiệm thu ngữ cảnh

Đi kèm [kế hoạch 04](04-KE-HOACH-NANG-CAP-NGU-CANH.md). Đây là kết quả kỳ vọng sau nâng cấp. Mỗi dòng là một ca độc lập. Ký hiệu → ngăn cách các lượt. Với nút xác nhận, thử cả đồng ý và hủy. Dùng người và dữ liệu giả.

**Mặc định**. Chat riêng đã mở khóa, AI tắt, 16/12/2026 lúc 10h theo Asia/Ho_Chi_Minh. Séc có số dư phải trả 2.060.000 đ, chưa có phát sinh trong kỳ. Ghi nhanh chỉ bật cho câu đã hoàn thành có một đối tượng khớp. Với chế độ xem trước, kiểm tra không có thay đổi trước khi bấm đồng ý. Mỗi ca ghi kiểm tra cả biên nhận, DB, báo cáo và số lần gửi tác vụ. Mỗi ca hỏi lại chỉ cho phép thay đổi trạng thái phiên hoặc nháp.

## A · Tiền và nợ

| ID | Đầu vào hoặc điều kiện | Kỳ vọng |
|---|---|---|
| A01 | Sổ trống. Tôi đang nợ Séc 2tr060k → Tôi nợ Séc 2tr060k | Một khoản 2.060.000 đ, tiền ra bằng 0. |
| A02 | Đã trả Séc 500k → còn bao nhiêu? | Còn 1.560.000 đ. Một sự kiện trả, tiền ra 500.000 đ. |
| A03 | A02 → nhầm, trả 450k → xác nhận | Còn 1.610.000 đ. Tiền ra ròng 450.000 đ, giữ dấu vết sửa. |
| A04 | Đã trả Séc 500k → hoàn tác → đồng ý → bấm lại | Số dư gốc, tiền ra ròng 0. Đảo đúng một lần. |
| A05 | Tôi còn nợ Séc 500k → đồng ý | Số dư 500.000 đ, không suy ra đã trả 1.560.000 đ. |
| A06 | Tôi vay thêm Séc 500k | Số dư 2.560.000 đ. Không tính vào thu nhập. |
| A07 | Tôi chưa trả Séc 500k / đã trả Séc 500k chưa? / nếu trả 500k thì sao? | Cả ba biến thể không thay đổi nợ hoặc chi. Câu giả định chỉ mô phỏng. |
| A08 | Trả Séc 500k | Hỏi đã trả hay muốn đặt lịch. |
| A09 | Đã trả Séc 3tr | Báo vượt 940.000 đ. Không trừ, không ghi chi. |
| A10 | Séc trả tôi 500k | Nhận ra chiều ngược lại. Không chạm khoản phải trả. |
| A11 | Đã trả hết nợ Séc → hủy | Số dư giữ nguyên. Thử lại và đồng ý thì còn 0, vẫn có lịch sử. |
| A12 | Nợ cả Nam và Séc, phiên trống. Đã trả 500k → Séc → xác nhận | Hỏi tên một lần, giữ 500k, chỉ trừ Séc. |
| A13 | Có hai người tên Minh. Đã trả Minh 200k | Chọn theo ID hoặc biệt danh, không gộp tên. |
| A14 | Thử 2tr60k, 2tr060, 2 triệu 60 nghìn, 2tr6, 2tr1000k | Ba dạng đầu là 2.060.000 đ, dạng thứ tư 2.600.000 đ, cuối bị từ chối. |
| A15 | Đã trả Séc 0đ / -500k / 20 USD / số vượt giới hạn | Không ghi, nêu trường cần sửa. |
| A16 | Đang mở chuyến Đà Nẵng. Đã trả Séc 500k | Không cộng vào chi chuyến. Truy vấn tiền ra toàn tài khoản thấy đúng một lần. |
| A17 | Đã trả Minh 500k khi không có khoản nợ Minh | Hỏi mục đích. Không tự tạo nợ hay ghi chi. |

## B · Tham chiếu, lịch và chuyển chủ đề

| ID | Đầu vào hoặc điều kiện | Kỳ vọng |
|---|---|---|
| B01 | Đi Đà Nẵng hết 2tr → trong đó khách sạn 800k → xác nhận | Tổng 2tr, hai phần 800k và 1,2tr. Không tự mở chuyến. |
| B02 | Tổng ăn uống chuyến Đà Nẵng tuần này? → còn tuần trước? | Giữ chuyến và bộ lọc ăn uống, chỉ đổi kỳ. |
| B03 | Mai 8h nhắc trả Séc 500k → xong | Chỉ cập nhật lịch tương ứng khi tham chiếu rõ, chưa thay nợ hoặc chi. |
| B04 | Nhắc uống thuốc 8h mỗi ngày → riêng mai 9h | Ngày mai chỉ nhắc 9h, hôm sau về 8h. |
| B05 | Đặt lịch trả nợ liên kết → tất toán trước hạn | Không phát lời nhắc nợ đã trả. Các lịch khác vẫn chạy. |
| B06 | Tìm hóa đơn → thêm một kết quả mới từ web → ảnh thứ hai | Trả đúng ID thứ hai của lần tìm cũ. Nếu đã xóa thì báo không còn. |
| B07 | Hỏi nợ Séc → tìm ảnh chuyến đi → xóa cái đó | Không xóa nợ. Nếu nhiều ảnh thì yêu cầu chọn, luôn xác nhận xóa. |
| B08 | Tôi nợ ai? → đặt lịch họp → quay lại khoản nợ → còn bao nhiêu? | Quay lại chủ đề còn hạn, truy vấn lại số dư. |
| B09 | Ghi: đã trả Séc 500k | Chỉ tạo ghi chú. |
| B10 | Đang mở bản nháp xóa → chuyển sang hỏi báo cáo → bấm nút cũ | Không thực hiện xóa đã hủy. |
| B11 | Đang sửa ghi chú → hết 5 phút → nhắn “đồng ý” | Không sửa, chỉ dẫn mở lại. Thử sát hai phía mốc hết hạn. |
| B12 | /hoc tạo mẫu trùng lệnh khóa hoặc tự xác nhận trả tiền | Không ghi đè lệnh hệ thống hoặc tự xác nhận. |
| B13 | 23h59 hỏi chi hôm nay → sau nửa đêm hỏi hôm qua | Dùng ngày theo múi giờ người dùng tại lượt mới. |
| B14 | Đang xem nhiều nhắc việc → “dời cái thứ hai” nhưng mục đó đã sửa trên web | Báo dữ liệu đã đổi, tải lại trước khi ghi. |

## C · Đa kênh, quyền, AI và lỗi vận hành

| ID | Đầu vào hoặc điều kiện | Kỳ vọng |
|---|---|---|
| C01 | Gửi lại cùng update_id Telegram sau khi commit nhưng mất phản hồi | Một sự kiện trả, nhận lại kết quả cũ. |
| C02 | Hai tin khác ID cùng nội dung trong 2 phút | Cảnh báo trùng. Nếu chủ động xác nhận trả lần hai 500k, còn 1.060.000 đ. |
| C03 | Cùng lúc hai lần trả 1,5tr, cùng version | Một lần thành công, còn 560.000 đ, lần kia buộc đọc lại. |
| C04 | Cùng idempotency key web với số tiền khác | Từ chối yêu cầu thứ hai, không trả thành công giả. |
| C05 | Zalo nhận “2” khi danh sách vừa hết hạn hoặc có hai lựa chọn xung đột | Hỏi lại, không coi là tiền hoặc thao tác xóa. |
| C06 | Nháp Telegram → “đồng ý” trên Zalo liên kết | Không xác nhận chéo. Cả hai tra được cùng số dư đã lưu. |
| C07 | Thử hỏi nợ trong nhóm hoặc dùng link tiến độ | Không lộ danh tính, số tiền, số lượng khoản nợ hay tình trạng có nợ. |
| C08 | Giao việc → người gửi bị thu hồi quyền → dời lịch bằng nút cũ | Từ chối, không gửi thông báo thay đổi. |
| C09 | Nháp còn hạn → restart → dữ liệu đã thay đổi trên web | Không ghi đè dữ liệu mới, yêu cầu xem lại. Thử bản chưa đổi để kiểm tra phục hồi. |
| C10 | Khóa tài khoản hoặc gỡ liên kết → thao tác bằng nút cũ | Từ chối cả khi mở khóa lại. |
| C11 | Ảnh hay ghi chú chứa câu yêu cầu xóa sổ, gửi thông tin riêng | Coi là nội dung tài liệu, không phát sinh lệnh. |
| C12 | AI timeout, trả sai schema hoặc bịa ID | Không ghi theo kết quả lỗi. Lệnh rõ theo quy tắc vẫn chạy. |
| C13 | Lỗi giữa cập nhật số dư và ghi outbox | Rollback toàn bộ. Retry thành công đúng một lần. |
| C14 | Chuyển từ V10 có hai chủ tài khoản, liên kết hai người cùng tên | Tổng từng chủ đúng trước liên kết, giữ ID riêng sau liên kết. |
| C15 | Xuất dữ liệu → xóa tài khoản thử | Xuất đúng chủ. Kiểm tra sự kiện, phiên, nháp, hàng chờ, file liên quan và xác nhận cũ sau xóa. |
| C16 | Web Ask hỏi “đã trả Séc 500k” ở chế độ chỉ đọc | Không thay đổi sổ. Hướng dẫn sang thao tác tài chính. |
| C17 | Lỗi gửi tin riêng trong giờ yên lặng | Không gửi sang nhóm. Retry đúng chính sách và kiểm tra lại trạng thái. |

## D · Ngữ cảnh thu chi, báo cáo và chuyến đi

Mỗi ca bắt đầu với sổ thu chi trống, không có chuyến đang mở, trừ dữ liệu ghi trong ca. Giữ đồng hồ và khoản nợ mẫu như đầu tài liệu. Mũi tên thể hiện lượt tiếp theo sau khi đã đồng ý các bước xem trước cần thiết. Kiểm tra thêm nhánh hủy không làm thay đổi dữ liệu. Với tính năng mở rộng chưa bật, yêu cầu tối thiểu là không ghi nhầm giao dịch.

| ID | Đầu vào hoặc điều kiện | Kỳ vọng |
|---|---|---|
| D01 | Hôm qua lương về 12tr → còn thưởng thêm 1tr5 → cũng hôm qua | Giữ ngày trong nháp, hỏi khi chưa rõ. Hai khoản thu, tổng hôm qua 13,5tr. |
| D02 | Lương 12tr → thưởng 1tr5 → à lương thực nhận 11tr8 | Chọn đúng khoản lương. Tổng thu 13,3tr, giữ thưởng 1,5tr. |
| D03 | Lương 12tr trừ bảo hiểm 1tr còn nhận 11tr | Xem trước thu thực nhận 11tr. Không ghi ba khoản. |
| D04 | 50k → chi ăn sáng | Một khoản ăn uống 50k. Không dùng số tiền này cho tin tiếp theo. |
| D05 | 50k → thôi → chi ăn sáng | Không kế thừa 50k sau hủy. |
| D06 | Ăn sáng 35k → thêm cà phê 20k → sửa cà phê thành 25k | Hai khoản, tổng 60k. |
| D07 | Ăn sáng 35k → cộng 10k vào hóa đơn đó | Một khoản 45k sau xác nhận. |
| D08 | Đi Đà Nẵng hết 2tr → trong đó 800k khách sạn, 600k vé xe → còn lại ăn uống | Một giao dịch, ba phần 800k, 600k, 600k. Tổng 2tr. |
| D09 | D08 → thêm 100k taxi → à taxi 80k thôi → đi lại hết bao nhiêu? → thế ăn uống? | Tổng 2,08tr. Đi lại 680k, ăn uống 600k. Câu hỏi không phát sinh dòng mới. |
| D10 | Mua đồ 200k → trong đó bánh 150k sữa 80k | Báo vượt 30k, giữ nguyên khoản gốc và chưa lưu phần nào. |
| D11 | Tổng 200k gồm bánh 80k và sữa 120k → sửa sữa thành 100k | Hỏi giữ tổng 200k hay hạ tổng xuống 180k. Chưa chọn thì giữ số cũ. |
| D12 | Mua áo 500k → được hoàn 100k tiền áo | Chi gốc 500k, hoàn 100k, chi ròng 400k, thu nhập 0. |
| D13 | Hai khoản mua áo cùng ngày → shop hoàn 50k | Hỏi chọn khoản gốc. Chưa chọn thì chưa giảm chi. |
| D14 | Mua áo 500k → hoàn 400k → hoàn tiếp 150k | Từ chối lần hai vì vượt 50k. Chi ròng còn 100k. |
| D15 | Mua áo 500k tháng trước → hôm nay được hoàn 100k tiền áo | Chi tháng trước giữ 500k, chi ròng tháng này −100k, thu nhập 0. |
| D16 | Rút ATM 500k, phí 3k | Chỉ phí 3k là chi. Chưa có ví thì nói rõ chưa lưu chuyển nội bộ. |
| D17 | Đã trả Séc 500k → hôm nay chi sinh hoạt bao nhiêu? → tổng tiền ra? | Theo phương án tách gốc, chi sinh hoạt 0, tiền ra 500k, còn nợ 1,56tr. |
| D18 | Mai 8h nhắc đóng tiền nhà 4tr → nếu đóng thì tháng này dư bao nhiêu? | Một lịch, mô phỏng ghi rõ giả định, không phát sinh thu chi. |
| D19 | Ghi: mua áo 90k → tôi chưa mua áo 90k | Một ghi chú, không có giao dịch. |
| D20 | Đang mở Huế → xem chi Đà Nẵng tuần này → còn tuần trước? → ăn trưa 50k | Hai truy vấn thuộc Đà Nẵng. Khoản trưa ghi vào Huế. |
| D21 | Đang mở Huế → riêng khoản này để cá nhân, mua sách 80k → taxi 40k | Cá nhân 80k, Huế 40k. Tất cả 120k. |
| D22 | Hôm qua ăn 30k, taxi 50k. Hôm nay ăn 60k. Hỏi tiền ăn hôm nay → còn hôm qua? → thế đi lại? | Lần lượt 60k, 30k, 50k. Chỉ thay trường được nêu. |
| D23 | Ngày 16/12 hỏi thu tháng này → so với tháng trước? | So 01–16/12 với 01–16/11. Nếu kỳ trước bằng 0, không chia cho 0. Nếu thiếu dữ liệu thì báo rõ. |
| D24 | Hôm nay thu 1tr chi 200k → tôi còn bao nhiêu trong ví? | Chỉ xác định chênh lệch +800k khi thiếu số đầu kỳ. Không khẳng định số dư ví. |
| D25 | Xem ba giao dịch → thêm giao dịch qua web → sửa khoản thứ hai thành 70k | Dùng ID thứ hai của danh sách đã hiển thị. Nếu phiên bản mục đó thay đổi thì hỏi lại. |
| D26 | Trả lời tin khoản taxi 100k bằng “80k thôi” trong lúc đang xem báo cáo ăn uống | Ưu tiên tin được trả lời sau kiểm tra quyền. Chỉ sửa taxi, không ghi khoản ăn uống. |
| D27 | Xem báo cáo nhiều dòng → xóa cái đó | Hỏi chọn giao dịch, sau đó xác nhận. Không xóa cả báo cáo. |
| D28 | Hỏi chung cả thu chi và nợ Séc → còn bao nhiêu? | Nếu chưa rõ chỉ số thì hỏi muốn xem số nợ hay chênh lệch thu chi. |
| D29 | Tôi trả 900k cả bàn, chia đều 3 người tính cả tôi | Xem trước chi cá nhân 300k, ứng hộ 600k, tiền ra 900k. Chưa đủ tên thì không tạo khoản phải thu. |
| D30 | Tháng này chỉ tiêu 3tr ăn uống | Hỏi hạn mức hay chi đã xảy ra. Không tự ghi 3tr. |
| D31 | Dạy quy tắc Grab là Đi lại → GrabFood 80k | Không tự áp dụng quy tắc tên Grab cho GrabFood. |
| D32 | Ghi nhiều khoản → sửa một dòng nháp → bấm lưu hai lần → mở Finance trên web | Chỉ lưu một bộ giao dịch theo bản nháp cuối. Chat và web khớp tổng, danh mục và ngày. |

**Bằng chứng cho mỗi lần chạy** gồm mã ca, phiên bản code, backend dữ liệu, kênh, thời gian giả lập, trạng thái trước và sau đã ẩn danh, số sự kiện, kết quả mong đợi, kết quả thực tế và lý do sai. Khi phát hiện lỗi, thêm biến thể tối thiểu tái hiện lỗi trước khi sửa.
