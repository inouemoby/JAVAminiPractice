package jp.example.dms.batch;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DB-side daily transaction aggregation result for NightlyBalanceBatch.
 */
public class DailyTransactionAggregate {

    private String accountId;
    private LocalDate balanceDate;
    private BigDecimal netAmount;

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public LocalDate getBalanceDate() {
        return balanceDate;
    }

    public void setBalanceDate(LocalDate balanceDate) {
        this.balanceDate = balanceDate;
    }

    public BigDecimal getNetAmount() {
        return netAmount;
    }

    public void setNetAmount(BigDecimal netAmount) {
        this.netAmount = netAmount;
    }
}
