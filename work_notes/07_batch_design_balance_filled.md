# バッチ設計書：夜間残高集計バッチ（Z.HW 補完版）

この文書は、`docs/templates/batch_design_balance_todo.md` の TODO を
`docs/examples/full_batch_design_balance.md` および `AGENTS.md` §2 を根拠に補完したもの。
根拠がない項目は「要確認」としている。

---

## 1. バッチ概要

| 項目 | 内容 |
|---|---|
| バッチ名 | 夜間残高集計バッチ（NightlyBalanceBatch） |
| 目的 | 前営業日の取引データを口座別に集計し、口座残高履歴テーブル（BAL_HIST）に反映する。バックオフィスの残高照会・帳票出力で使用する。（根拠：完成版 §1） |
| 利用者 | バックオフィス（残高照会・帳票出力） |

## 2. 起動方式

| 項目 | 内容 |
|---|---|
| ジョブ管理 | JP1 ジョブネット（根拠：AGENTS.md §2.2「JP1 jobnet」） |
| 起動タイミング | 毎営業日 22:30（根拠：AGENTS.md §2.2「every business day 22:30」） |
| 標準処理時間 | 45 分以内（根拠：AGENTS.md §2.2「standard: within 45 minutes」） |
| 最大処理時間 | 90 分以内。超過した場合は運用監視にアラートを送信する。（根拠：AGENTS.md §2.2「exceeding maximum triggers alert」） |
| 起動方式 | シェル経由で `java -jar nightly-balance-batch.jar`（Spring Batch）（根拠：AGENTS.md §2.2） |

**要確認：前営業日の計算に祝日カレンダーを使用するか。単純な `targetDate.minusDays(1)` でよいか。**

## 3. 入力テーブル

### TXN_DAILY（日次取引テーブル）

| カラム | 型 | 説明 |
|---|---|---|
| txn_id | varchar(20) | 取引 ID（PK） |
| account_id | varchar(15) | 口座 ID |
| txn_type | varchar(10) | DEPOSIT（入金）または WITHDRAW（出金）のいずれか。DEPOSIT は残高に加算、WITHDRAW は残高から減算する。（根拠：AGENTS.md §2.3） |
| amount | decimal(15,2) | 金額 |
| txn_date | date | 取引日 |
| created_at | timestamp | 登録時刻 |

インデックス：`idx_txn_daily_date_account (txn_date, account_id)`
（根拠：AGENTS.md §2.3「Use it by filtering: txn_date = previous business day」。
`txn_date` で絞り込んだ後 `account_id` で GROUP BY するため、複合インデックスが有効。）

### ACCT_MST（口座マスタ）

| カラム | 型 | 説明 |
|---|---|---|
| account_id | varchar(15) | 口座 ID（PK） |
| customer_id | varchar(15) | 顧客 ID |
| open_date | date | 開設日 |
| close_date | date | 解約日（null = 有効） |

解約済み口座の扱い：`close_date IS NULL` のみを有効な口座として扱う。
`close_date` に日付が入っている口座は解約済みであり、残高計算の対象外とする。
（根拠：AGENTS.md §2.4「close_date IS NULL means active, closed accounts are excluded」）

## 4. 出力テーブル

### BAL_HIST（残高履歴）

| カラム | 型 | 説明 |
|---|---|---|
| account_id | varchar(15) | 口座 ID（複合 PK 構成要素 1） |
| balance_date | date | 残高日付（複合 PK 構成要素 2） |
| balance | decimal(15,2) | 残高 |
| processed_at | timestamp | 処理時刻 |

主キー：`(account_id, balance_date)` の複合主キー。
一意性が保証される組み合わせは「1 つの口座について、1 つの日付につき 1 行」。
（根拠：AGENTS.md §2.5「Primary key: (account_id, balance_date)」）

## 5. 処理フロー

1. TXN_DAILY から前営業日の取引を取得する。条件：`txn_date = #{targetDate}`。
   ここで `targetDate` は前営業日。（根拠：AGENTS.md §2.6「Fetch transactions for previous business day」）
2. 口座マスタと JOIN。JOIN キー：`TXN_DAILY.account_id = ACCT_MST.account_id`。
   解約済み除外条件：`ACCT_MST.close_date IS NULL`。（根拠：AGENTS.md §2.4, §2.6）
3. 残高計算：`SUM(CASE WHEN txn_type = 'DEPOSIT' THEN amount WHEN txn_type = 'WITHDRAW' THEN -amount ELSE 0 END)` で口座別に純増額を算出。
   新残高 = 前日残高 + 純増額。前日残高は `BAL_HIST` から `balance_date = targetDate - 1 day` で取得。存在しない場合は 0。（根拠：AGENTS.md §2.6）
4. BAL_HIST に反映：upsert を採用する。`(account_id, balance_date)` が既存なら UPDATE、存在しないなら INSERT。これにより冪等性が保証される。（根拠：AGENTS.md §2.7「upsert as the reference design」）
   **要確認：リラン方式を upsert にするか、delete + insert にするか確認する。**
   **要確認：本番 DB の具体的な upsert 方言（MERGE / INSERT … ON DUPLICATE KEY UPDATE）を確認する。**
5. 終了通知：処理件数、所要時間、エラー有無を通知する。（根拠：AGENTS.md §2.6「7. Send completion notification」）
   **要確認：完了通知の送信方法（メール / JP1 アラート / ログ出力）を確認する。**

## 6. リラン時の注意

- 途中で異常終了した場合、リランすると upsert により既存行は上書きされ、未処理行は新規挿入される。全体として同じ結果になる。（根拠：AGENTS.md §2.8「rerun from the beginning is possible if idempotency is ensured」）
- 冪等性は upsert で確保する。同じ営業日について 2 回実行しても、`SUM` による集計結果は同じであり、upsert で上書きされるため結果は同一になる。（根拠：AGENTS.md §2.7「same business date executed twice must lead to the same result」）
- **要確認：リランで上書きされて困るケースがないか。例えば、手動で BAL_HIST を修正した後にリランした場合、手動修正が上書きされる。運用手順として問題ないか確認する。**

## 7. 性能確認

- 想定件数：TXN_DAILY 約 200 万件、ACCT_MST 約 50 万件（根拠：AGENTS.md §2.9）
- 標準 45 分 / 最大 90 分に対する余裕度：後続帳票バッチが 23:30 開始のため、本バッチは 23:30 までに完了する必要がある。22:30 開始として最大 60 分の猶予があり、標準 45 分に対して 15 分のバッファがある。（根拠：AGENTS.md §2.2「report batch starts at 23:30」）
- 後続バッチへの影響：本バッチが遅延すると、23:30 開始の帳票バッチが正しい残高データを取得できず、帳票の出力結果に影響する。最大処理時間 90 分を超過した場合は即座にアラートを送信し、運用者が手動対応できるようにする。（根拠：AGENTS.md §2.2, §2.10「downstream report batch impact」）

## 8. SQL 実行計画

- TXN_DAILY を `txn_date = #{targetDate}` で絞る際、インデックス `idx_txn_daily_date_account (txn_date, account_id)` を使用する。これにより約 200 万件から前営業日分のみに絞り込める。（根拠：AGENTS.md §2.3, §2.9）
- JOIN 戦略：ACCT_MST の `account_id` は主キーであるため、nested loop が選ばれる可能性が高い。TXN_DAILY（絞り込み後）の各行に対して ACCT_MST を PK で検索する。データ量が多い場合は hash join も検討する。実際の戦略は `EXPLAIN` で確認する。（根拠：AGENTS.md §2.9「hash join, nested loop」）
- 実行計画確認コマンド：`EXPLAIN SELECT ...` または `EXPLAIN PLAN FOR SELECT ...`（DB 製品により構文が異なる）
  **要確認：本番 DB 製品を確認し、EXPLAIN 構文を確定する。**

## 9. インデックス

本バッチで効かせたいインデックス：

| インデックス | 対象テーブル | カラム | 用途 |
|---|---|---|---|
| `idx_txn_daily_date_account` | TXN_DAILY | (txn_date, account_id) | 前営業日絞り込み + GROUP BY |
| PK | ACCT_MST | account_id | JOIN キー |
| PK | BAL_HIST | (account_id, balance_date) | 前日残高取得 + upsert |

既存インデックスで足りるか：上記 3 つは基本設計で定義済み。追加のインデックスは不要と判断する。
ただし、パフォーマンステストの結果によっては追加を検討する。

---

## 10. クラス・インタフェース設計

### NightlyBalanceBatchService（Service）

| 項目 | 内容 |
|---|---|
| パッケージ | `jp.example.dms.batch` |
| 責務 | バッチ全体のオーケストレーション。集計→前日残高取得→残高計算→upsert |
| トランザクション | `@Transactional`（境界は要確認：全件コミット or チャンク単位） |

| メソッド | 戻り値 | 引数 | 説明 |
|---|---|---|---|
| `execute(targetDate)` | `int`（処理件数） | `LocalDate targetDate` | バッチメイン処理。targetDate の取引を集計し BAL_HIST に反映 |

#### 内部処理フロー（execute メソッド）

```
1. targetDate の null チェック → null の場合は SystemException
2. nightlyBalanceMapper.selectDailyTransactionAggregates(targetDate) で集計取得
3. aggregates が空なら WARN ログ出力 → return 0
4. 各 aggregate についてループ:
   a. fetchPreviousBalance(accountId, targetDate-1) で前日残高取得
   b. newBalance = previousBalance + netAmount
   c. buildBalanceHistory(aggregate, targetDate, newBalance)
   d. nightlyBalanceMapper.upsertBalanceHistoryForH2(history)
   e. upsert 結果が 1 でなければ SystemException
5. 処理件数を返却
```

### NightlyBalanceMapper（Mapper / Repository）

| 項目 | 内容 |
|---|---|
| パッケージ | `jp.example.dms.batch` |
| 責務 | DB アクセスのみ。業務ロジックを持たない |

| メソッド | 戻り値 | 引数 | 説明 |
|---|---|---|---|
| `selectDailyTransactionAggregates(targetDate)` | `List<DailyTransactionAggregate>` | `LocalDate targetDate` | TXN_DAILY + ACCT_MST JOIN で口座別純増額を集計 |
| `selectBalanceHistory(accountId, balanceDate)` | `Optional<BalanceHistory>` | `String accountId, LocalDate balanceDate` | BAL_HIST から前日残高を取得 |
| `upsertBalanceHistoryForH2(history)` | `int` | `BalanceHistory history` | BAL_HIST に upsert（H2 用 MERGE） |

#### selectDailyTransactionAggregates SQL

```sql
SELECT
    t.account_id,
    t.txn_date AS balance_date,
    SUM(CASE WHEN t.txn_type = 'DEPOSIT' THEN t.amount
             WHEN t.txn_type = 'WITHDRAW' THEN -t.amount
             ELSE 0 END) AS net_amount
FROM txn_daily t
INNER JOIN acct_mst a ON t.account_id = a.account_id
WHERE t.txn_date = #{targetDate}
  AND a.close_date IS NULL
GROUP BY t.account_id, t.txn_date
```

#### selectBalanceHistory SQL

```sql
SELECT account_id, balance_date, balance, processed_at
FROM bal_hist
WHERE account_id = #{accountId}
  AND balance_date = #{balanceDate}
```

#### upsertBalanceHistoryForH2 SQL（H2 用）

```sql
MERGE INTO bal_hist (account_id, balance_date, balance, processed_at)
KEY (account_id, balance_date)
VALUES (#{accountId}, #{balanceDate}, #{balance}, #{processedAt})
```

**要確認：本番 DB の upsert 方言（MERGE / INSERT … ON DUPLICATE KEY UPDATE）を確認する。**

### DailyTransactionAggregate（Entity / DTO）

| フィールド | 型 | 説明 |
|---|---|---|
| accountId | `String` | 口座 ID |
| balanceDate | `LocalDate` | 対象日付 |
| netAmount | `BigDecimal` | 純増額（DEPOSIT - WITHDRAW） |

### BalanceHistory（Entity）

| フィールド | 型 | 説明 |
|---|---|---|
| accountId | `String` | 口座 ID（PK 構成要素 1） |
| balanceDate | `LocalDate` | 残高日付（PK 構成要素 2） |
| balance | `BigDecimal` | 残高 |
| processedAt | `LocalDateTime` | 処理時刻 |

---

## 11. 例外処理

| 検出箇所 | 例外型 | エラーコード | 処理 |
|---|---|---|---|
| targetDate が null | `SystemException` | E-LG-500 | ERROR ログ出力後、異常終了 |
| upsert 結果が 0 件 | `SystemException` | E-LG-500 | ERROR ログに accountId 出力後、異常終了 |
| DB 接続失敗 | `SystemException` | E-LG-500 | Spring の DataAccessException ラップ |
| 取引データなし | （例外なし） | - | WARN ログ出力、return 0 で正常終了 |

**要確認：DB 接続失敗時にリトライするか。**

---

## 12. ログ出力

| タイミング | レベル | 内容 |
|---|---|---|
| バッチ開始 | INFO | `nightly balance batch start. targetDate={}` |
| 取引データなし | WARN | `no transaction data found for targetDate={}` |
| upsert 失敗 | ERROR | `upsert failed. accountId={}` |
| バッチ終了 | INFO | `nightly balance batch end. targetDate={}, processedCount={}` |

### ログ出力禁止事項
- 個人情報（顧客名・住所）
- パスワード・トークン

---

## 根拠一覧

| 項目 | 根拠 |
|---|---|
| バッチ名・目的 | 完成版 §1、AGENTS.md §2.1 |
| 起動方式 | AGENTS.md §2.2 |
| 入力テーブル定義 | AGENTS.md §2.3, §2.4 |
| 出力テーブル定義 | AGENTS.md §2.5 |
| 処理フロー | AGENTS.md §2.6 |
| upsert / 冪等性 | AGENTS.md §2.7, §2.8 |
| 性能要件 | AGENTS.md §2.9 |
| インデックス・実行計画 | AGENTS.md §2.9 |

## 要確認事項

| 項目 | 理由 |
|---|---|
| 前営業日計算に祝日カレンダーを使用するか | AGENTS.md §3 に記載あり。設計書に具体的方法なし |
| リラン方式（upsert or delete + insert） | AGENTS.md §2.7 で両方言及。確定なし |
| 本番 DB の upsert 方言 | AGENTS.md §2.7「Possible SQL forms depend on DB product」 |
| 完了通知の送信方法 | AGENTS.md §2.6「7. Send completion notification」だが具体的方法なし |
| 本番 DB 製品と EXPLAIN 構文 | 設計書に記載なし |
| バッチのトランザクション境界 | AGENTS.md §3「batch transaction boundary: partial commit or full rollback」 |
| 手動修正済み BAL_HIST へのリラン上書き | 運用手順としての確認が必要 |
| DB 接続失敗時のリトライ要否 | AGENTS.md §3「DB connection failure: whether retry is required」 |
