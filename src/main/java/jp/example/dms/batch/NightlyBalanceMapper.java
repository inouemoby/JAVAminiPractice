package jp.example.dms.batch;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Result;
import org.apache.ibatis.annotations.Results;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis mapper for NightlyBalanceBatch SQL.
 * Concrete upsert dialect is DB dependent; MERGE is used only for local H2 verification.
 */
@Mapper
public interface NightlyBalanceMapper {

    @Select("""
            SELECT t.account_id,
                   t.txn_date AS balance_date,
                   SUM(CASE
                           WHEN t.txn_type = 'DEPOSIT' THEN t.amount
                           WHEN t.txn_type = 'WITHDRAW' THEN -t.amount
                           ELSE 0
                       END) AS net_amount
            FROM TXN_DAILY t
            INNER JOIN ACCT_MST a
                    ON t.account_id = a.account_id
            WHERE t.txn_date = #{targetDate}
              AND a.close_date IS NULL
            GROUP BY t.account_id, t.txn_date
            """)
    @Results(id = "dailyTransactionAggregateResultMap", value = {
            @Result(column = "account_id", property = "accountId"),
            @Result(column = "balance_date", property = "balanceDate"),
            @Result(column = "net_amount", property = "netAmount")
    })
    List<DailyTransactionAggregate> selectDailyTransactionAggregates(@Param("targetDate") LocalDate targetDate);

    @Select("""
            SELECT account_id, balance_date, balance, processed_at
            FROM BAL_HIST
            WHERE account_id = #{accountId}
              AND balance_date = #{balanceDate}
            """)
    @Results(id = "balanceHistoryResultMap", value = {
            @Result(column = "account_id", property = "accountId"),
            @Result(column = "balance_date", property = "balanceDate"),
            @Result(column = "balance", property = "balance"),
            @Result(column = "processed_at", property = "processedAt")
    })
    Optional<BalanceHistory> selectBalanceHistory(
            @Param("accountId") String accountId,
            @Param("balanceDate") LocalDate balanceDate);

    @Insert("""
            MERGE INTO BAL_HIST (account_id, balance_date, balance, processed_at)
            KEY (account_id, balance_date)
            VALUES (#{accountId}, #{balanceDate}, #{balance}, #{processedAt})
            """)
    int upsertBalanceHistoryForH2(BalanceHistory balanceHistory);
}
