package vn.botnhacviec.bankfeed.constants;

/** Tên trường trong tệp macro của MacroDroid. */
public final class MacroFields {

    public static final String TEMPLATE = "/bankfeed/macrodroid.json";
    /** Tên tệp gửi cho người dùng; MacroDroid chỉ nhận đuôi .macro. */
    public static final String FILE_NAME = "bot-tin-ngan-hang.macro";

    public static final String MACRO = "macro";
    public static final String MACRO_ID = "m_GUID";
    public static final String EDITED_AT = "lastEditedTimestamp";
    public static final String TRIGGERS = "m_triggerList";
    public static final String ACTIONS = "m_actionList";
    public static final String STEP_ID = "m_SIGUID";
    public static final String REQUEST = "requestConfig";
    public static final String ADDRESS = "urlToOpen";

    private MacroFields() {
    }
}
