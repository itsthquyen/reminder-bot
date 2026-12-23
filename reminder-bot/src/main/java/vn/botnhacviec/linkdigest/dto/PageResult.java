package vn.botnhacviec.linkdigest.dto;

import vn.botnhacviec.linkdigest.constants.LinkProblem;

/** Đọc được thì có page, không thì có problem. */
public record PageResult(PageContent page, LinkProblem problem) {

    public static PageResult of(PageContent page) {
        return new PageResult(page, null);
    }

    public static PageResult failed(LinkProblem problem) {
        return new PageResult(null, problem);
    }

    public boolean ok() {
        return page != null;
    }
}
