package vn.botnhacviec.bankstatement.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Cột người dùng tự chỉ khi bot không nhận ra tiêu đề. */
@Entity
@Table(name = "statement_layout")
public class StatementLayout {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "date_col", nullable = false)
    private int dateCol;

    @Column(name = "content_col", nullable = false)
    private int contentCol;

    @Column(name = "out_col")
    private Integer outCol;

    @Column(name = "in_col")
    private Integer inCol;

    @Column(name = "amount_col")
    private Integer amountCol;

    protected StatementLayout() {
    }

    public StatementLayout(Long userId, int dateCol, int contentCol) {
        this.userId = userId;
        this.dateCol = dateCol;
        this.contentCol = contentCol;
    }

    public int getDateCol() { return dateCol; }

    public void setDateCol(int dateCol) { this.dateCol = dateCol; }

    public int getContentCol() { return contentCol; }

    public void setContentCol(int contentCol) { this.contentCol = contentCol; }

    public Integer getOutCol() { return outCol; }

    public void setOutCol(Integer outCol) { this.outCol = outCol; }

    public Integer getInCol() { return inCol; }

    public void setInCol(Integer inCol) { this.inCol = inCol; }

    public Integer getAmountCol() { return amountCol; }

    public void setAmountCol(Integer amountCol) { this.amountCol = amountCol; }
}
