package vn.botnhacviec.linkdigest.service.impl;

import org.springframework.stereotype.Service;
import vn.botnhacviec.linkdigest.constants.LinkConstants;
import vn.botnhacviec.linkdigest.dto.PageContent;
import vn.botnhacviec.linkdigest.service.PageMemory;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class PageMemoryImpl implements PageMemory {

    private final Map<Long, PageContent> pages = new LinkedHashMap<>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, PageContent> eldest) {
            return size() > LinkConstants.REMEMBERED_PAGES;
        }
    };

    @Override
    public synchronized void remember(long accountId, PageContent page) {
        pages.remove(accountId);
        pages.put(accountId, page);
    }

    @Override
    public synchronized Optional<PageContent> recall(long accountId, String url) {
        return Optional.ofNullable(pages.get(accountId)).filter(p -> p.url().equals(url));
    }
}
