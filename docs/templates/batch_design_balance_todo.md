# TODO 付き バッチ設計書：夜間残高集計バッチ（Z.HW 用）

この文書は Z.HW 用のバッチ設計書テンプレート。

## 1. バッチ概要

| 項目 | 内容 |
|---|---|
| バッチ名 | 夜間残高集計バッチ |
| 目的 | 【TODO：このバッチが何のために動くのかを 1〜2 行で書く】 |
| 利用者 | バックオフィス |

## 2. 起動方式

| 項目 | 内容 |
|---|---|
| ジョブ管理 | 【TODO：完成版を参考に書く】 |
| 起動タイミング | 【TODO：曜日と時刻を書く】 |
| 標準処理時間 | 【TODO：時間制約を書く】 |
| 最大処理時間 | 【TODO：超過時の挙動含めて書く】 |

## 3. 入力テーブル

### TXN_DAILY

| カラム | 型 | 説明 |
|---|---|---|
| txn_id | varchar(20) | 取引 ID |
| account_id | varchar(15) | 口座 ID |
| txn_type | varchar(10) | 【TODO：DEPOSIT / WITHDRAW のどちらかが入ること、用途を書く】 |
| amount | decimal(15,2) | 金額 |
| txn_date | date | 取引日 |

【TODO：このテーブルにどんなインデックスが必要か考えて書く。根拠も書く】

### ACCT_MST

| カラム | 型 | 説明 |
|---|---|---|
| account_id | varchar(15) | 口座 ID |
| customer_id | varchar(15) | 顧客 ID |
| open_date | date | 開設日 |
| close_date | date | 解約日（null = 有効） |

【TODO：解約済み口座の扱いを書く】

## 4. 出力テーブル

### BAL_HIST

| カラム | 型 | 説明 |
|---|---|---|
| account_id | varchar(15) | 口座 ID |
| balance_date | date | 残高日付 |
| balance | decimal(15,2) | 残高 |
| processed_at | timestamp | 処理時刻 |

【TODO：主キーを書く。一意性が保証される組み合わせは何か】

## 5. 処理フロー

1. 【TODO：前営業日の取引を取得する条件を書く】
2. 口座マスタと JOIN 【TODO：JOIN キーと、解約済み口座の除外条件を書く】
3. 残高計算 【TODO：DEPOSIT / WITHDRAW をどう扱うか書く】
4. BAL_HIST に反映 【TODO：upsert / delete + insert / どちらを採用するか書く。冪等性の根拠も書く】
5. 終了通知 【TODO：何を通知するか書く】

## 6. リラン時の注意

- 【TODO：途中で異常終了した場合、リランすると何が起きるかを書く】
- 【TODO：冪等性をどう確保するかを書く】
- 【TODO：リランで上書きされて困るケースが無いかを書く。判断つかなければ「要確認」】

## 7. 性能確認

- 【TODO：想定件数（TXN_DAILY、ACCT_MST）を書く】
- 【TODO：標準時間 / 最大時間に対する余裕度を書く】
- 【TODO：後続バッチへの影響を書く】

## 8. SQL 実行計画

- 【TODO：TXN_DAILY を `txn_date` で絞るときに使うインデックスを書く】
- 【TODO：JOIN 戦略（hash / nested loop）を書く】
- 【TODO：実行計画を確認するコマンド（EXPLAIN）を書く】

## 9. インデックス

- 【TODO：本バッチで効かせたいインデックスを列挙する】
- 【TODO：既存インデックスで足りない場合の追加要否を書く（追加要なら「要確認」）】

---

## 補い方の指針

- 完成版（`docs/examples/full_batch_design_balance.md`）を参考に、自分で根拠を明示しながら埋める。
- 「処理時間 45 分」のような数値は、根拠（後続バッチ開始時刻、JP1 設定）にもとづいて書く。
- 判断のつかない箇所は「要確認」と書く。
