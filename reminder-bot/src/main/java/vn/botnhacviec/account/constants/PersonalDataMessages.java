package vn.botnhacviec.account.constants;

/** Câu trả lời của PersonalDataService. Chỗ %s được điền bằng formatted(). */
public final class PersonalDataMessages {

    // erase
    public static final String UPDATE_APP_USER_SET_DISPLAY = 
            "update app_user set display_name='Thành viên đã xóa',email=null,timezone='UTC',digest_time=null,quiet_from=null,quiet_to=null,last_digest_on=null,pin_hash=null,pin_failures=0,pin_retry_at=0,suspended=false,created_at=current_timestamp where id=?";

    private PersonalDataMessages() {
    }
}
