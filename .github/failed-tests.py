"""In tên và lý do của từng ca kiểm thử hỏng thành chú thích trên trang kết quả, để xem được mà không phải mở nhật ký."""
import glob
import sys
import xml.etree.ElementTree as ElementTree

LONGEST = 600


def escape(text):
    return text.replace("%", "%25").replace("\r", "").replace("\n", "%0A")


found = 0
for report in sorted(glob.glob(sys.argv[1] + "/TEST-*.xml")):
    for case in ElementTree.parse(report).getroot().iter("testcase"):
        for problem in case.findall("failure") + case.findall("error"):
            found += 1
            name = case.get("classname", "").split(".")[-1] + "." + case.get("name", "")
            reason = (problem.get("message") or problem.text or "").strip()[:LONGEST]
            print(f"::error title={escape(name).replace(':', '%3A').replace(',', '%2C')}::{escape(reason)}")
print(f"{found} ca hỏng" if found else "Không có báo cáo ca hỏng: có thể hỏng từ lúc biên dịch")
