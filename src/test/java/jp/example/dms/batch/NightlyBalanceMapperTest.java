package jp.example.dms.batch;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.jdbc.Sql;

@MybatisTest
@Sql(scripts = {"/schema.sql", "/data.sql"})
class NightlyBalanceMapperTest {

    @Autowired
    private NightlyBalanceMapper nightlyBalanceMapper;

    @Test
    void selectDailyTransactionAggregates_前営業日取引を口座別に集計する() {
        List<DailyTransactionAggregate> actual = nightlyBalanceMapper
                .selectDailyTransactionAggregates(LocalDate.of(2026, 5, 9));

        assertThat(actual).hasSize(2);
        assertThat(actual)
                .filteredOn(aggregate -> "A00000000000001".equals(aggregate.getAccountId()))
                .singleElement()
                .satisfies(aggregate -> {
                    assertThat(aggregate.getBalanceDate()).isEqualTo(LocalDate.of(2026, 5, 9));
                    assertThat(aggregate.getNetAmount()).isEqualByComparingTo(new BigDecimal("700.00"));
                });
        assertThat(actual)
                .filteredOn(aggregate -> "A00000000000002".equals(aggregate.getAccountId()))
                .singleElement()
                .satisfies(aggregate -> assertThat(aggregate.getNetAmount()).isEqualByComparingTo(new BigDecimal("500.00")));
    }

    @Test
    void selectDailyTransactionAggregates_解約済み口座を除外する() {
        List<DailyTransactionAggregate> actual = nightlyBalanceMapper
                .selectDailyTransactionAggregates(LocalDate.of(2026, 5, 9));

        assertThat(actual).extracting(DailyTransactionAggregate::getAccountId)
                .doesNotContain("A00000000000003");
    }

    @Test
    void upsertBalanceHistoryForH2_既存行を更新する() {
        BalanceHistory balanceHistory = balanceHistory("A00000000000001", new BigDecimal("800.00"));

        int actual = nightlyBalanceMapper.upsertBalanceHistoryForH2(balanceHistory);

        assertThat(actual).isEqualTo(1);
        Optional<BalanceHistory> updated = nightlyBalanceMapper.selectBalanceHistory(
                "A00000000000001", LocalDate.of(2026, 5, 9));
        assertThat(updated).isPresent();
        assertThat(updated.get().getBalance()).isEqualByComparingTo(new BigDecimal("800.00"));
    }

    @Test
    void upsertBalanceHistoryForH2_未存在行を追加する() {
        BalanceHistory balanceHistory = balanceHistory("A00000000000002", new BigDecimal("500.00"));

        int actual = nightlyBalanceMapper.upsertBalanceHistoryForH2(balanceHistory);

        assertThat(actual).isEqualTo(1);
        Optional<BalanceHistory> inserted = nightlyBalanceMapper.selectBalanceHistory(
                "A00000000000002", LocalDate.of(2026, 5, 9));
        assertThat(inserted).isPresent();
        assertThat(inserted.get().getBalance()).isEqualByComparingTo(new BigDecimal("500.00"));
    }

    private BalanceHistory balanceHistory(String accountId, BigDecimal balance) {
        BalanceHistory balanceHistory = new BalanceHistory();
        balanceHistory.setAccountId(accountId);
        balanceHistory.setBalanceDate(LocalDate.of(2026, 5, 9));
        balanceHistory.setBalance(balance);
        balanceHistory.setProcessedAt(LocalDateTime.of(2026, 5, 10, 22, 30, 0));
        return balanceHistory;
    }
}
