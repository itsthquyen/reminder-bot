package vn.botnhacviec.expense.listener;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import vn.botnhacviec.expense.service.ExpenseReportService;
import vn.botnhacviec.user.dto.ContextForgotten;

/** Quên báo cáo đang hỏi trên web. */
@Component
public class ReportContextListener {

    private final ExpenseReportService service;

    public ReportContextListener(ExpenseReportService service) {
        this.service = service;
    }

    @EventListener
    public void forgotten(ContextForgotten context) {
        service.forgetWeb(context.userId());
    }
}
