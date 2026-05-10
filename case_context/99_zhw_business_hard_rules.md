# 99 Z.HW 業務ルール・ハード制約

この文書は、Z.HW 用に本リポジトリの業務ルールを固定するためのハード制約です。
以後、設計補完・Java 生成・JUnit 生成・レビュー・面接回答を行う場合は、必ずこの文書を優先して参照します。

詳細なエージェント向け制約はリポジトリルートの `AGENTS.md` を参照してください。

---

## 1. 共通ケース：配送ステータス更新 API

### 対象 API

```text
PUT /api/v1/deliveries/{deliveryId}/status
```

対象外：登録 API、照会 API、一覧 API、顧客画面、認証実装、インフラ、CI/CD、外部連携、性能試験。

### 許可ステータス

```text
ACCEPTED
PICKED_UP
IN_TRANSIT
OUT_FOR_DELIVERY
DELIVERED
FAILED
RESCHEDULED
```

これ以外のステータスを追加しない。

### 許可ステータス遷移

```text
ACCEPTED         -> PICKED_UP
PICKED_UP        -> IN_TRANSIT
IN_TRANSIT       -> OUT_FOR_DELIVERY
OUT_FOR_DELIVERY -> DELIVERED
OUT_FOR_DELIVERY -> FAILED
FAILED           -> RESCHEDULED
RESCHEDULED      -> OUT_FOR_DELIVERY
```

`DELIVERED` は終端状態。以後の遷移は不可。
不正遷移は `HTTP 400 / E-LG-002`。

### 入力ルール

- `deliveryId`：必須、パスパラメータ、12 桁固定、半角英数字、DB 主キー
- `status`：必須、20 文字以内、許可ステータスのみ
- `updatedAt`：必須、ISO8601、端末側タイムスタンプ
- `location.lat/lng`：`status == DELIVERED` の場合のみ必須
  - lat: -90 ～ 90
  - lng: -180 ～ 180
- `note`：任意、200 文字以内

`FAILED` 時に `note` が必須かどうかは未定義。必ず `要確認` とする。

### DB ルール

対象テーブル：`deliveries`

```text
delivery_id
status
updated_at
location_lat
location_lng
note
```

主キー：`delivery_id`

`version`、`driver_id`、`customer_id`、`address`、`created_at` などを勝手に追加しない。

### 楽観ロック

DB に `version` カラムは無い。
現行設計根拠では `updated_at` を WHERE 条件に含める。

```sql
WHERE delivery_id = #{deliveryId}
  AND updated_at = #{currentUpdatedAt}
```

更新件数 0 件は `HTTP 409 / E-LG-409`。
`version` カラム追加は `要確認`。

### エラーコード

| HTTP | Code | 意味 |
|---|---|---|
| 400 | E-LG-001 | 必須不足、形式不正、桁数不正、許可値外 |
| 400 | E-LG-002 | ステータス遷移不正 |
| 401 | E-LG-401 | 認証エラー。API Gateway 層。アプリ実装対象外 |
| 404 | E-LG-404 | deliveryId 未存在 |
| 409 | E-LG-409 | 排他制御エラー |
| 500 | E-LG-500 | システムエラー |

新しいエラーコードを追加しない。

### レイヤー責務

- Controller：受付、Bean Validation、Service 呼び出し、レスポンス返却。業務ロジック禁止。
- DTO：データ入れ物。ビジネスメソッド禁止。
- Service：業務ルール、遷移チェック、存在チェック、排他結果判定、BusinessException。
- Repository / Mapper：DB アクセスのみ。業務ロジック禁止。
- Entity：DB 1 行の表現。DB アクセスメソッド禁止。

---

## 2. Z.HW 主軸ケース：金融夜間残高集計バッチ

### バッチ概要

```text
NightlyBalanceBatch / 夜間残高集計バッチ
```

目的：前営業日の取引データを集計し、残高履歴テーブル `BAL_HIST` に反映する。
利用先：バックオフィス、残高照会、帳票出力。

### 起動・時間制約

- ジョブ管理：JP1 ジョブネット
- 起動：毎営業日 22:30
- 実行：シェル経由 `java -jar nightly-balance-batch.jar`
- フレームワーク：Spring Batch
- 標準処理時間：45 分以内
- 最大処理時間：90 分以内。超過時アラート
- 後続：23:30 開始の帳票バッチ

### 入力テーブル：TXN_DAILY

```text
txn_id varchar(20) PK
account_id varchar(15)
txn_type varchar(10)
amount decimal(15,2)
txn_date date
created_at timestamp
```

`txn_type`：

```text
DEPOSIT  = 入金、残高に加算
WITHDRAW = 出金、残高から減算
```

インデックス：

```text
idx_txn_daily_date_account (txn_date, account_id)
```

必ず `txn_date = 前営業日` で絞る。履歴全件スキャン前提にしない。

### 入力テーブル：ACCT_MST

```text
account_id varchar(15) PK
customer_id varchar(15)
open_date date
close_date date
```

`close_date IS NULL` が有効口座。解約済み口座は除外。
JOIN キーは `account_id`。

### 出力テーブル：BAL_HIST

```text
account_id varchar(15)
balance_date date
balance decimal(15,2)
processed_at timestamp
```

主キー：

```text
(account_id, balance_date)
```

### 処理フロー

```text
1. 前営業日の取引取得
2. 口座マスタ JOIN
3. 解約済み口座除外
4. account_id 単位で集計
5. 残高計算
6. BAL_HIST へ upsert
7. 終了通知
```

残高計算：

```text
balance = previous_balance + SUM(DEPOSIT amount) - SUM(WITHDRAW amount)
```

### 冪等性・リラン

参照設計では upsert を採用。
同じ営業日を 2 回実行しても結果が同じになること。

DB 方言ごとの `MERGE` / `INSERT ... ON DUPLICATE KEY UPDATE` は DB 製品未確定のため、具体 SQL は必要に応じて `要確認`。

`delete + insert` 方式を採用する場合も `要確認`。

### 性能・SQL

想定件数：

```text
TXN_DAILY：約 200 万件
ACCT_MST：約 50 万件
```

必ず意識すること：

```text
EXPLAIN
インデックス
JOIN 戦略
DB 側集計
Spring Batch chunk / streaming
Java メモリへの全件展開禁止
```

重要インデックス：

```text
TXN_DAILY(txn_date, account_id)
ACCT_MST(account_id) PK
BAL_HIST(account_id, balance_date) PK
```

---

## 3. 常に要確認とする事項

以下は、追加資料が無い限り確定仕様として扱わない。

```text
FAILED 時 note 必須有無
楽観ロックを updated_at 比較にするか version カラムにするか
DB 障害時の retry 要否
バッチリラン方式を upsert にするか delete + insert にするか
MERGE / upsert の具体 DB 方言
個人情報ログ確認を UT で行うか結合テストで行うか
バッチのトランザクション境界：部分 commit か全体 rollback か
前営業日計算で祝日カレンダーを使うか
```
