package jp.example.dms.batch;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import jp.example.dms.exception.SystemException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * NightlyBalanceBatch business processing.
 * Undefined design points are marked with inline TODO(要確認) comments.
 */
@Service
public class NightlyBalanceBatchService {

    private static final Logger LOGGER = LoggerFactory.getLogger(NightlyBalanceBatchService.class);

    private final NightlyBalanceMapper nightlyBalanceMapper;

    public NightlyBalanceBatchService(NightlyBalanceMapper nightlyBalanceMapper) {
        this.nightlyBalanceMapper = nightlyBalanceMapper;
    }

    @Transactional // TODO(要確認): トランザクション境界（全件コミットorチャンク単位）
    public int execute(LocalDate targetDate) {
        if (targetDate == null) {
            throw new SystemException("targetDate must not be null", null);
        }
        LOGGER.info("nightly balance batch start. targetDate={}", targetDate);

        List<DailyTransactionAggregate> aggregates = nightlyBalanceMapper
                .selectDailyTransactionAggregates(targetDate);
        if (aggregates.isEmpty()) {
            LOGGER.warn("no transaction data found for targetDate={}", targetDate);
            return 0;
        }

        int processedCount = 0;
        for (DailyTransactionAggregate aggregate : aggregates) {
            BalanceHistory history = buildBalanceHistory(aggregate, targetDate);
            // TODO(要確認): 本番DBのupsert方言（MERGE / ON DUPLICATE KEY UPDATE）
            int upserted = nightlyBalanceMapper.upsertBalanceHistoryForH2(history);
            if (upserted != 1) {
                LOGGER.error("upsert failed. accountId={}", aggregate.getAccountId());
                throw new SystemException(
                        "upsert failed for accountId=" + aggregate.getAccountId(), null);
            }
            processedCount++;
        }

        // TODO(要確認): 完了通知の送信方法（設計書ステップ7）
        LOGGER.info("nightly balance batch end. targetDate={}, processedCount={}",
                targetDate, processedCount);
        return processedCount;
    }

    private BalanceHistory buildBalanceHistory(DailyTransactionAggregate aggregate,
                                               LocalDate targetDate) {
        BigDecimal previousBalance = fetchPreviousBalance(aggregate.getAccountId(), targetDate);
        BigDecimal newBalance = previousBalance.add(aggregate.getNetAmount());

        BalanceHistory history = new BalanceHistory();
        history.setAccountId(aggregate.getAccountId());
        history.setBalanceDate(targetDate);
        history.setBalance(newBalance);
        history.setProcessedAt(LocalDateTime.now());
        return history;
    }

    private BigDecimal fetchPreviousBalance(String accountId, LocalDate targetDate) {
        return nightlyBalanceMapper
                // TODO(要確認): 前営業日計算に祝日カレンダーを使用するか
                .selectBalanceHistory(accountId, targetDate.minusDays(1))
                .map(BalanceHistory::getBalance)
                .orElse(BigDecimal.ZERO);
    }
}
