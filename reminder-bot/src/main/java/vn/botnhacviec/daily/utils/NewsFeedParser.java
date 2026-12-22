package vn.botnhacviec.daily.utils;

import org.w3c.dom.Element;
import vn.botnhacviec.daily.service.DailyInfoService;

import java.io.ByteArrayInputStream;
import java.util.*;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;

public final class NewsFeedParser {

    public static List<DailyInfoService.Headline> parse(byte[] xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        // Không cho DTD hay thực thể ngoài: dữ liệu đến từ máy chủ khác
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        var doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
        var items = doc.getElementsByTagName("item");
        var out = new ArrayList<DailyInfoService.Headline>();
        for (int i = 0; i < items.getLength() && out.size() < 10; i++) {
            var item = (Element) items.item(i);
            String title = child(item, "title"), link = child(item, "link");
            if (!title.isEmpty() && link.startsWith("https://"))
                out.add(new DailyInfoService.Headline(title.length() > 160 ? title.substring(0, 159) + "…" : title, link));
        }
        return List.copyOf(out);
    }

    public static String child(Element item, String tag) {
        var nodes = item.getElementsByTagName(tag);
        return nodes.getLength() == 0 ? "" : nodes.item(0).getTextContent().replaceAll("\\s+", " ").strip();
    }

    private NewsFeedParser() {
    }
}
