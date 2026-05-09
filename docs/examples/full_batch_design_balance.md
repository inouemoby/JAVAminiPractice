# 完成版 バッチ設計書：金融業向け夜間残高集計バッチ（Z.HW 用）

この文書は Z.HW 用の追加ケース。
API ではなく、バッチ・SQL・大量データ処理として説明できるようにする。

## 1. バッチ概要

| 項目 | 内容 |
|---|---|
| バッチ名 | 夜間残高集計バッチ（NightlyBalanceBatch） |
| 目的 | 前営業日の取引データを集計し、口座残高履歴テーブル（BAL_HIST）に反映する |
| 利用者 | バックオフィス（残高照会・帳票出力で使用） |

## 2. 起動方式

| 項目 | 内容 |
|---|---|
| ジョブ管理 | JP1 ジョブネット |
| 起動タイミング | 毎営業日 22:30 |
| 標準処理時間 | 45 分以内 |
| 最大処理時間 | 90 分以内（超えるとアラート） |
| 起動方式 | シェル経由で `java -jar nightly-balance-batch.jar`（Spring Batch） |

## 3. 入力テーブル

### TXN_DAILY（日次取引テーブル）

| カラム | 型 | 説明 |
|---|---|---|
| txn_id | varchar(20) | 取引 ID（PK） |
| account_id | varchar(15) | 口座 ID |
| txn_type | varchar(10) | DEPOSIT / WITHDRAW |
| amount | decimal(15,2) | 金額 |
| txn_date | date | 取引日 |
| created_at | timestamp | 登録時刻 |

インデックス：`idx_txn_daily_date_account (txn_date, account_id)`

### ACCT_MST（口座マスタ）

| カラム | 型 | 説明 |
|---|---|---|
| account_id | varchar(15) | 口座 ID（PK） |
| customer_id | varchar(15) | 顧客 ID |
| open_date | date | 開設日 |
| close_date | date | 解約日（null = 有効） |

## 4. 出力テーブル

### BAL_HIST（残高履歴）

| カラム | 型 | 説明 |
|---|---|---|
| account_id | varchar(15) | 口座 ID（複合 PK） |
| balance_date | date | 残高日付（複合 PK） |
| balance | decimal(15,2) | 残高 |
| processed_at | timestamp | 処理時刻 |

インデックス：PK (`account_id, balance_date`)

## 5. 処理フロー

1. 前日取引データ取得（TXN_DAILY を `txn_date = 前営業日` で絞る）
2. 口座マスタ JOIN（解約済み口座は除外）
3. 残高再計算（前日残高 + 当日 DEPOSIT 合計 - 当日 WITHDRAW 合計）
4. BAL_HIST に upsert（既存行があれば更新、無ければ追加）
5. 終了通知メール送信（処理件数、所要時間、エラー有無）

## 6. リカバリ手順

| ケース | 対応 |
|---|---|
| 途中異常終了 | リランすれば最初からやり直す（処理は冪等） |
| BAL_HIST に既に当日分がある | upsert で上書きする |
| 入力テーブル不足 | アラート、当日分を翌朝に手動再実行 |

## 7. 性能要件

| 観点 | 要件 |
|---|---|
| 処理件数 | TXN_DAILY 約 200 万件、ACCT_MST 約 50 万件 |
| 標準処理時間 | 45 分 |
| 最大処理時間 | 90 分 |
| 後続バッチ | 23:30 開始の帳票バッチ。本バッチが遅延すると後続が動かない |

## 8. SQL / インデックス観点

- `TXN_DAILY` を `txn_date` で範囲絞り → `idx_txn_daily_date_account` を効かせる
- 口座マスタ JOIN は `account_id` PK で hash join / nested loop が選ばれる想定
- BAL_HIST の upsert は MERGE（または INSERT … ON DUPLICATE KEY UPDATE）でまとめる
- 集計は `GROUP BY account_id` で 1 パス。サブクエリのネストは避ける
- バッチ実行前に `EXPLAIN` で実行計画を確認

## 9. 冪等性

- 同じ営業日について 2 回流しても結果が同じになるよう設計（upsert を使う）
- リラン時に古い当日分を delete してから再投入、というやり方も可（要確認）

## 10. Z.HW が面接で話すべきポイント

- 「夜間バッチで前営業日の取引を集計し、残高履歴テーブルを更新する処理を担当しました」
- 「処理時間 45 分以内の制約があり、SQL の実行計画とインデックス設計を意識しました」
- 「リラン時に冪等になるよう、upsert で実装しました」
- 「後続帳票バッチに影響するため、遅延時のアラート連携も設計に含めました」
- 「C++ で大量データ処理をしていた経験から、メモリに全件展開せずストリーム処理を意識しました」
- 「SQL は EXPLAIN で実行計画を確認し、インデックスが効くようにクエリを書きました」
