package jp.example.dms.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import jp.example.dms.exception.SystemException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NightlyBalanceBatchServiceTest {

    private static final LocalDate TARGET_DATE = LocalDate.of(2026, 5, 9);
    private static final LocalDate PREVIOUS_DATE = LocalDate.of(2026, 5, 8);

    @Mock
    private NightlyBalanceMapper nightlyBalanceMapper;

    @InjectMocks
    private NightlyBalanceBatchService service;

    @Captor
    private ArgumentCaptor<BalanceHistory> historyCaptor;

    @Test
    void execute_正常系_取引を集計してupsertする() {
        DailyTransactionAggregate aggregate = aggregate("A00000000000001", new BigDecimal("700.00"));
        when(nightlyBalanceMapper.selectDailyTransactionAggregates(TARGET_DATE))
                .thenReturn(List.of(aggregate));
        when(nightlyBalanceMapper.selectBalanceHistory("A00000000000001", PREVIOUS_DATE))
                .thenReturn(Optional.of(previousBalance(new BigDecimal("1000.00"))));
        when(nightlyBalanceMapper.upsertBalanceHistoryForH2(historyCaptor.capture()))
                .thenReturn(1);

        int result = service.execute(TARGET_DATE);

        assertThat(result).isEqualTo(1);
        BalanceHistory history = historyCaptor.getValue();
        assertThat(history.getAccountId()).isEqualTo("A00000000000001");
        assertThat(history.getBalanceDate()).isEqualTo(TARGET_DATE);
        assertThat(history.getBalance()).isEqualByComparingTo(new BigDecimal("1700.00"));
    }

    @Test
    void execute_前日残高なし_ゼロから計算する() {
        DailyTransactionAggregate aggregate = aggregate("A00000000000002", new BigDecimal("500.00"));
        when(nightlyBalanceMapper.selectDailyTransactionAggregates(TARGET_DATE))
                .thenReturn(List.of(aggregate));
        when(nightlyBalanceMapper.selectBalanceHistory("A00000000000002", PREVIOUS_DATE))
                .thenReturn(Optional.empty());
        when(nightlyBalanceMapper.upsertBalanceHistoryForH2(historyCaptor.capture()))
                .thenReturn(1);

        int result = service.execute(TARGET_DATE);

        assertThat(result).isEqualTo(1);
        assertThat(historyCaptor.getValue().getBalance())
                .isEqualByComparingTo(new BigDecimal("500.00"));
    }

    @Test
    void execute_取引データなし_0件で終了する() {
        when(nightlyBalanceMapper.selectDailyTransactionAggregates(TARGET_DATE))
                .thenReturn(Collections.emptyList());

        int result = service.execute(TARGET_DATE);

        assertThat(result).isZero();
    }

    @Test
    void execute_複数口座_全件処理する() {
        DailyTransactionAggregate agg1 = aggregate("A00000000000001", new BigDecimal("700.00"));
        DailyTransactionAggregate agg2 = aggregate("A00000000000002", new BigDecimal("500.00"));
        when(nightlyBalanceMapper.selectDailyTransactionAggregates(TARGET_DATE))
                .thenReturn(List.of(agg1, agg2));
        when(nightlyBalanceMapper.selectBalanceHistory("A00000000000001", PREVIOUS_DATE))
                .thenReturn(Optional.empty());
        when(nightlyBalanceMapper.selectBalanceHistory("A00000000000002", PREVIOUS_DATE))
                .thenReturn(Optional.empty());
        when(nightlyBalanceMapper.upsertBalanceHistoryForH2(historyCaptor.capture()))
                .thenReturn(1);

        int result = service.execute(TARGET_DATE);

        assertThat(result).isEqualTo(2);
        List<BalanceHistory> histories = historyCaptor.getAllValues();
        assertThat(histories).hasSize(2);
        assertThat(histories.get(0).getAccountId()).isEqualTo("A00000000000001");
        assertThat(histories.get(1).getAccountId()).isEqualTo("A00000000000002");
    }

    @Test
    void execute_targetDateがnull_SystemExceptionが発生する() {
        assertThatThrownBy(() -> service.execute(null))
                .isInstanceOf(SystemException.class);
    }

    @Test
    void execute_upsert失敗_SystemExceptionが発生する() {
        DailyTransactionAggregate aggregate = aggregate("A00000000000001", new BigDecimal("700.00"));
        when(nightlyBalanceMapper.selectDailyTransactionAggregates(TARGET_DATE))
                .thenReturn(List.of(aggregate));
        when(nightlyBalanceMapper.selectBalanceHistory("A00000000000001", PREVIOUS_DATE))
                .thenReturn(Optional.empty());
        when(nightlyBalanceMapper.upsertBalanceHistoryForH2(historyCaptor.capture()))
                .thenReturn(0);

        assertThatThrownBy(() -> service.execute(TARGET_DATE))
                .isInstanceOf(SystemException.class);
    }

    private DailyTransactionAggregate aggregate(String accountId, BigDecimal netAmount) {
        DailyTransactionAggregate agg = new DailyTransactionAggregate();
        agg.setAccountId(accountId);
        agg.setBalanceDate(TARGET_DATE);
        agg.setNetAmount(netAmount);
        return agg;
    }

    private BalanceHistory previousBalance(BigDecimal balance) {
        BalanceHistory history = new BalanceHistory();
        history.setAccountId("A00000000000001");
        history.setBalanceDate(PREVIOUS_DATE);
        history.setBalance(balance);
        return history;
    }
}
