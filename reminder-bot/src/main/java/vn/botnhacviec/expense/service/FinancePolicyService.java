package vn.botnhacviec.expense.service;

public interface FinancePolicyService {

    boolean writable(long uid);

    void check(long uid);

    void measure(String outcome,long started);
}
