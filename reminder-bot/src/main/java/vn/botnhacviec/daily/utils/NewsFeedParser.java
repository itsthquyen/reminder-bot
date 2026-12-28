package vn.botnhacviec.daily.utils;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import vn.botnhacviec.daily.constants.DailyLimits;
import vn.botnhacviec.daily.dto.NewsHeadline;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

public final class NewsFeedParser {

    public static List<NewsHeadline> parse(byte[] xml) throws Exception {
        var factory = DocumentBuilderFactory.newInstance();
        // Không cho DTD hay thực thể ngoài: dữ liệu đến từ máy chủ khác
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        var doc = factory.newDocumentBuilder().parse(new ByteArrayInputStream(xml));
        var items = doc.getElementsByTagName("item");
        var out = new ArrayList<NewsHeadline>();
        for (int i = 0; i < items.getLength() && out.size() < DailyLimits.MAX_FEED_ITEMS; i++) {
            var item = (Element) items.item(i);
            String title = child(item, "title"), link = child(item, "link");
            if (!title.isEmpty() && link.startsWith("https://"))
                out.add(new NewsHeadline(title.length() > DailyLimits.MAX_HEADLINE ? title.substring(0, DailyLimits.MAX_HEADLINE - 1) + "…" : title, link));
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
