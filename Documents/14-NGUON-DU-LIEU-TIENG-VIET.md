# 14 · Nguồn dữ liệu tiếng Việt để train bot

Ngày tra: 22/12/2026. Đi kèm [kế hoạch 13](13-KE-HOACH-TRAIN-TOAN-BO.md) và [bộ câu 15](15-BO-CAU-VA-HOI-THOAI.md).

**Cách đọc cột "Dùng"**

- 🟢 Dùng được, kể cả khi sau này bán bot. Phải ghi nguồn nếu giấy phép yêu cầu.
- 🟡 Chỉ để đọc cách nói hoặc đo nội bộ, không đưa vào sản phẩm bán.
- 🔴 Chưa dùng: giấy phép chưa rõ hoặc phải xin.

Dấu ✔ là mình đã mở trang gốc hoặc thẻ dữ liệu để xem giấy phép. Các dòng còn lại lấy theo danh mục hoặc kết quả tìm kiếm, cần mở trang gốc trước khi tải. Mình mới đọc chữ, **chưa tải bộ âm thanh hay model nào**.

## A. Câu lệnh và hội thoại dạng chữ

| Nguồn | Có gì | Giấy phép | Dùng | Dùng cho phần nào |
|---|---|---|---|---|
| [MASSIVE vi-VN](https://huggingface.co/datasets/AmazonScience/massive) ✔ | Câu lệnh trợ lý ảo, 60 loại ý định. Tập đo tiếng Việt có 2.974 câu, số viết bằng chữ như khi nói | CC BY 4.0 | 🟢 | Lịch, báo thức, danh sách, thời tiết, tin, câu ngoài phạm vi |
| [Duckling, phần tiếng Việt](https://github.com/facebook/duckling/tree/main/Duckling/Time/VI) ✔ | Câu chỉ ngày giờ, số, tiền **kèm đáp án** | BSD | 🟢 | Đọc ngày giờ |
| [SEADialogues](https://huggingface.co/datasets/SEACrowd/SEADialogues) ✔ | Hội thoại nhiều lượt, có tiếng Việt, do máy sinh | CC BY-SA 4.0 | 🟢 (chia sẻ lại phải cùng giấy phép) | Chuyện phiếm, đổi chủ đề |
| [ViWOZ](https://arxiv.org/abs/2203.07742) | 5.000 hội thoại theo nhiệm vụ | Trang bài báo ghi CC BY-NC-SA, nguồn khác ghi CC BY | 🔴 | Cách hỏi lại khi thiếu thông tin |
| [Hội thoại theo nhiệm vụ, 2023](https://link.springer.com/article/10.1007/s10579-022-09618-z) | 1.910 hội thoại, hơn 18.000 lượt | Chưa rõ | 🔴 | Câu nối, thay đổi yêu cầu |
| [PhoATIS](https://github.com/VinAIResearch/JointIDSF) | 5.871 câu đặt vé máy bay | Chưa rõ cho phần dữ liệu | 🔴 | Chỉ học cách chia nhãn |
| [PhoATIS_Disfluency](https://github.com/VinAIResearch/PhoATIS_Disfluency) ✔ | Câu có ngập ngừng và nói lại | Chỉ nghiên cứu, giáo dục | 🟡 | "à không", "ý mình là" |
| [Kaggle Multi-turn Dialog Vietnamese](https://www.kaggle.com/datasets/iambestfeeder/multi-turn-dialog) | Hội thoại chung | Không rõ | 🔴 | |

Bổ sung ngày 23/12/2026: đã tải và dùng MASSIVE (tập train), Tatoeba, WildChat, SMS tiếng Việt và VietMed phần chữ. Chi tiết ở [kế hoạch 18, mục 3](18-KE-HOACH-TRAIN-30-TINH-NANG.md#3-nguồn-trên-mạng).

## B. Cách viết, tiếng địa phương, tiếng lóng

| Nguồn | Có gì | Giấy phép | Dùng | Dùng cho phần nào |
|---|---|---|---|---|
| [ViDia2Std](https://huggingface.co/datasets/Biu3010/ViDia2Std) ✔ | Hơn 13.000 cặp câu phương ngữ và câu chuẩn, đủ 63 tỉnh thành | CC BY-NC 4.0 | 🟡 | mô, răng, rứa, chừ, hổng, nghen |
| [ViLexNorm](https://github.com/ngxtnhi/ViLexNorm) ✔ | 10.467 cặp câu mạng xã hội và câu chuẩn | CC BY-NC-SA 4.0 | 🟡 | Viết tắt, teencode |
| [teencode_vietnamese](https://github.com/quangkhanhvihat/teencode_vietnamese) ✔ | Khoảng 400 từ | Không ghi giấy phép | 🔴 không chép | Chỉ xem để biết từ nào còn thiếu |
| [Hoàng Hà Mobile: củ, xị, lít, chai, tỏi](https://hoanghamobile.com/tin-tuc/1-cu-la-bao-nhieu-tien/) | Nghĩa tiếng lóng tiền | Bài viết | 🟡 đọc ý | Tiếng lóng tiền |
| [Chiêm bao mơ thấy: củ, chai, lít, xị](https://chiembaomothay.com/2022/03/1-cu-1-chai-1-lit-1-xi-1-qua-co-nghia-la-gi.html) | Như trên, có chỗ khác nghĩa | Bài viết | 🟡 đọc ý | Đối chiếu |

**Kết luận về tiếng lóng tiền:** các nguồn thống nhất củ và chai là 1 triệu, tỏi là 1 tỷ. Lít và lốp thường là 100 nghìn. **Xị** có nguồn ghi 10 nghìn, có nguồn ghi 100 nghìn. **Cành** có nguồn ghi 1 nghìn, có nguồn ghi 100 nghìn. Hai từ cuối phải hỏi lại, trừ khi người dùng đã dạy.

## C. Ngày giờ, con số, âm lịch

| Nguồn | Có gì | Giấy phép | Dùng |
|---|---|---|---|
| [Vietnamese-Inverse-Text-Normalization](https://deepwiki.com/vietcheems/Vietnamese-Inverse-Text-Normalization) | Quy tắc đổi chữ thành số: tiền, ngày, giờ, đo lường | Cần mở repo xem | 🔴 |
| [Viblo: đọc số tiền chuẩn kế toán](https://viblo.asia/p/viet-ham-doc-so-tien-thanh-chu-tieng-viet-chuan-ke-toan-javascript-excel-vba-google-sheets-gdJzvAXkJz5) | Quy tắc mốt, tư, lăm, linh, không trăm | Bài viết | 🟡 đọc ý |
| [Wikipedia: Vietnamese numerals](https://en.wikipedia.org/wiki/Vietnamese_numerals) | Cách đọc số, khác biệt vùng miền | CC BY-SA | 🟢 |
| [Unicode CLDR, đọc số tiếng Việt](https://unicode.org/cldr/charts/48/verify/numbers/vi.html) | Mẫu đọc số | Unicode | 🟢 |
| [VietnameseLunar-android](https://github.com/baolanlequang/VietnameseLunar-android) | Đổi âm lịch và dương lịch | MIT theo kết quả tìm kiếm | 🟢 sau khi mở repo xác nhận |
| [Viblo: vì sao âm lịch Việt Nam phải dùng UTC+7](https://viblo.asia/p/tinh-lich-am-viet-nam-ngay-soc-thang-nhuan-va-vi-sao-phai-dung-utc7-y0VGwrxEVPA) | Tháng nhuận, lệch một ngày với lịch Trung Quốc | Bài viết | 🟡 đọc ý |

## D. Đoạn ghi âm tiếng Việt

| Nguồn | Kiểu nói | Độ dài | Giấy phép | Dùng |
|---|---|---|---|---|
| [Common Voice vi](https://mozilladatacollective.com/datasets/cmxnvdcsi00ah06mn5vpeoj07) | Đọc câu, 420 giọng | Khoảng 23 giờ, 8 giờ đã duyệt | CC0 | 🟢 |
| [FLEURS vi_vn](https://huggingface.co/datasets/google/fleurs) ✔ | Đọc câu | 857 câu đo | CC BY 4.0 | 🟢 |
| [vi-asr-noise-bench](https://huggingface.co/datasets/1qh/vi-asr-noise-bench) | FLEURS trộn tiếng ồn 4 mức | Như trên | CC BY 4.0 | 🟢 |
| [VietMed](https://huggingface.co/datasets/leduckhai/VietMed) ✔ | **Hội thoại thật** trong y tế, có nhãn giọng vùng miền | 16 giờ có chữ | MIT | 🟢 |
| [FPT Open Speech](https://data.mendeley.com/datasets/k9sxg2twv4/4) | Đọc câu | Khoảng 30 giờ | CC BY 4.0 | 🟢 |
| [YODAS vi](https://huggingface.co/datasets/espnet/yodas) | YouTube, có phụ đề người đăng | Khoảng 780 giờ | CC BY 4.0 | 🟢 |
| [Speech-MASSIVE vi-VN](https://huggingface.co/datasets/FBK-MT/Speech-MASSIVE) ✔ | **Ra lệnh cho trợ lý ảo**, sát với bot nhất | | CC BY-NC-SA 4.0 | 🟡 |
| [ViMD](https://huggingface.co/datasets/nguyendv02/ViMD_Dataset) ✔ | Tin truyền hình, giọng 63 tỉnh | 102 giờ | CC BY-NC-ND 4.0 | 🟡 |
| [VIVOS](https://huggingface.co/datasets/AILAB-VNUHCM/vivos) | Đọc câu trong phòng yên tĩnh | 15 giờ | CC BY-NC-SA 4.0 | 🟡 |
| [VietSuperSpeech](https://huggingface.co/datasets/thanhnew2001/VietSuperSpeech) | Nói chuyện tự nhiên trên YouTube | 103–267 giờ | Không ghi | 🔴 |
| [VN-SLU](https://www.isca-archive.org/interspeech_2024/tran24b_interspeech.html) | 17.321 câu lệnh nhà thông minh, 240 người | | Chưa rõ | 🔴 xin tác giả |
| [μ-Bench vi](https://huggingface.co/datasets/sierra-research/mu-bench) | Gọi điện, đọc tên, email, mã số | 975 câu | CC BY-NC 4.0, phải xin | 🔴 |
| [Bud500](https://huggingface.co/datasets/linhtran92/viet_bud500) ✔ | Podcast, nhiều vùng | 500 giờ | Ghi hai giấy phép khác nhau | 🟡 |
| [GigaSpeech 2 vi](https://huggingface.co/datasets/speechcolab/gigaspeech2) ✔ | YouTube | 6.000 giờ | Danh mục ghi phi thương mại, thẻ ghi Apache | 🟡 |
| [MLC-SLM vi](https://www.nexdata.ai/competition/mlc-slm) | Hai người nói chuyện qua điện thoại | 100 giờ | Theo thỏa thuận cuộc thi | 🔴 |
| [Nexdata](https://www.nexdata.ai/datasets/speechrecog/1408), [SpeechDataAI](https://huggingface.co/datasets/SpeechDataAI/vietnamese-conversational-speech) | Hội thoại điện thoại | Hàng trăm giờ | Trả phí | 🔴 |

Danh mục đầy đủ hơn: [awesome-vietnamese-asr](https://github.com/tuandung222/awesome-vietnamese-asr) và [awesome-vietnamese-speech-datasets](https://github.com/lienlt10/awesome-vietnamese-speech-datasets).

**Khoảng trống:** không có bộ mở nào gồm người Việt nói chuyện chi tiêu, nợ, nhắc việc. Phần này phải tự ghi âm theo kịch bản ở [file 15](15-BO-CAU-VA-HOI-THOAI.md).

## E. Bộ nhận giọng nói

Tỷ lệ lỗi từ (WER) càng thấp càng tốt. Các dòng đo trên bộ khác nhau, cách tính khác nhau, nên **không so trực tiếp từng con số**.

| Bộ nhận | Cỡ | Số công bố | Giấy phép | Nhận xét |
|---|---|---|---|---|
| Whisper tiny, bot dùng trước 23/12/2026 | 39M | [100,9% Common Voice 17, 91,9% FLEURS](https://arxiv.org/abs/2509.02523) | Mở | Gần như không hiểu tiếng Việt |
| [PhoWhisper tiny](https://github.com/VinAIResearch/PhoWhisper) ✔ | 39M | 19,05% Common Voice, 10,41% VIVOS | BSD-3 | Cùng cỡ, dễ thay vào mã hiện có. Phải đồng ý điều khoản để tải |
| [PhoWhisper base](https://huggingface.co/vinai/PhoWhisper-base) ✔ | 74M | 16,19% và 8,46% | BSD-3 | Như trên |
| [viet-asr](https://huggingface.co/dangvansam/viet-asr) ✔ | 86M, tệp 78 MB | 16–28% khi tính cả dấu câu và viết hoa. Tác giả tự đo | Apache-2.0 | **Bot đang dùng.** Tự đo trên 100 đoạn FLEURS: sai 16,9% số từ, Whisper tiny sai 76,7%. Kho này còn ít người dùng nên bot chỉ lấy tệp mô hình đúng mã kiểm, chạy bằng thư viện sherpa-onnx |
| [Zipformer-30M](https://huggingface.co/hynt/Zipformer-30M-RNNT-6000h) ✔ | 30M | Tác giả tự đo | CC BY-NC-ND 4.0 | Không dùng nếu bán |
| [ChunkFormer](https://huggingface.co/khanhld/chunkformer-large-vie) ✔, [Gipformer](https://github.com/ggroup-ai-lab/gipformer) ✔ | 65–110M | Tác giả tự đo | CC BY-NC 4.0 | Không dùng nếu bán |

## F. Hóa đơn và ảnh

| Nguồn | Có gì | Giấy phép | Dùng |
|---|---|---|---|
| [MC-OCR 2021](https://people.cs.umu.se/sonvx/files/MCOCR_Preprint.pdf) | 2.436 ảnh hóa đơn Việt Nam chụp bằng điện thoại | Chưa rõ, trang cuộc thi chưa mở được | 🔴 xin ban tổ chức |
| [Viet-Receipt-VQA](https://huggingface.co/datasets/5CD-AI/Viet-Receipt-VQA) | Câu hỏi trên 2.034 ảnh của bộ trên | Phải đăng nhập | 🔴 |
| Tự chụp | 60 hóa đơn, biên lai của bạn | Của bạn | 🟢 sau khi che tên, số thẻ, số điện thoại |

## G. Sản phẩm tương tự để học cách nói

| Nguồn | Học được gì |
|---|---|
| [expense-tracker-bot](https://github.com/QuanAnh280605/expense-tracker-bot) | Tách nhiều khoản trong một tin, hiểu lít, củ rưỡi, chục |
| [bot-chi-tieu](https://github.com/NguyenXuanCanh/bot-chi-tieu) | Ghi theo ví, thẻ và khoản trả sau |
| [telegram_bot](https://github.com/DinhManh203/telegram_bot) | Mẫu "Chi … / Thu …" |
| [Rolly: ghi chi tiêu bằng giọng nói](https://rollyapp.ai/vi/ghi-chi-tieu-bang-giong-noi) | Cách nói tiền khi dùng giọng nói (trang quảng cáo) |
| [Lệnh Google Assistant tiếng Việt, GCS](https://gcs.vn/ok-google-la-gi/), [Gu Công Nghệ](https://gucongnghe.com/ra-lenh-tro-ly-ao-google-assistant/), [Download.vn](https://download.vn/cac-cau-lenh-co-ban-khi-su-dung-tro-ly-ao-google-assistant-18282) | Người Việt quen nói "đặt báo thức", "hẹn giờ", "hoãn" |

Chỉ đọc ý tưởng. Không chép mã hay nguyên câu.

## H. Phương pháp và pháp lý

| Nguồn | Dùng để |
|---|---|
| [Rasa: phát triển dựa trên hội thoại](https://legacy-docs-oss.rasa.com/docs/rasa/conversation-driven-development/) | Vòng xem lại, gắn nhãn, sửa, test |
| [From Disfluency Detection to Intent Detection](https://arxiv.org/abs/2209.08359) | Xử lý câu nói ngập ngừng tiếng Việt |
| [Luật Bảo vệ dữ liệu cá nhân 91/2025/QH15](https://mps.gov.vn/chinh-sach-phap-luat/co-so-du-lieu-van-ban/luat-bao-ve-du-lieu-ca-nhan-1753688803) | Có hiệu lực từ 01/01/2026 |
| [Dữ liệu sinh trắc học theo luật mới, DPVN](https://baovedlcn.vn/du-lieu-sinh-trac-hoc-duoc-bao-ve-nhu-the-nao-theo-luat-bao-ve-du-lieu-ca-nhan/) | Nguồn này xếp giọng nói vào dữ liệu sinh trắc học |

Mình không phải luật sư. Nếu thu giọng nói của người khác hoặc bán bot, hãy hỏi người có chuyên môn.
