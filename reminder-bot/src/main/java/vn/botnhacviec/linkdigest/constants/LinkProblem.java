package vn.botnhacviec.linkdigest.constants;

/** Vì sao không đọc được một trang. */
public enum LinkProblem {
    PRIVATE_ADDRESS(LinkMessages.PRIVATE_ADDRESS),
    NOT_WEB(LinkMessages.NOT_WEB),
    NEEDS_LOGIN(LinkMessages.NEEDS_LOGIN),
    NOT_TEXT(LinkMessages.NOT_TEXT),
    TOO_MANY_REDIRECTS(LinkMessages.TOO_MANY_REDIRECTS),
    UNREACHABLE(LinkMessages.UNREACHABLE),
    EMPTY(LinkMessages.EMPTY);

    private final String text;

    LinkProblem(String text) {
        this.text = text;
    }

    public String text() {
        return text;
    }
}
