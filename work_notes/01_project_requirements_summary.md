# 01 Project Requirements Summary — Z.HW

このメモは、実装前にプロジェクト要求を整理するための作業ノートです。
Z.HW は、共通の配送ステータス更新 API を理解したうえで、面接・説明では金融夜間残高集計バッチを主軸にする。

---

## 1. 現在の実行環境

| 項目 | 内容 |
|---|---|
| Java | 17.0.18 |
| javac | 17.0.18 |
| Maven | 3.9.15 |
| Spring Boot | 3.3.5（Spring Boot 3.x 条件を満たす） |
| package | `jp.example.dms` |
| build tool | Maven をローカル検証用に採用。設計資料に Maven / Gradle の指定はないため、案件標準は要確認。 |

実行確認：

```bash
mvn test
```

結果：

```text
BUILD SUCCESS
Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
```

---

## 2. 全体方針・ハードルール

参照：

```text
AGENTS.md
case_context/99_zhw_business_hard_rules.md
```

基本方針：

1. 設計書にない仕様を追加しない。
2. 根拠がない事項は `要確認` とする。
3. ステータス、DB カラム、エラーコード、API、テストケースを勝手に追加しない。
4. AI 生成コードは、設計書・DB 定義・エラー方針・コーディング規約・テスト観点で人間がレビューする。
5. Z.HW は、面接回答では金融夜間残高集計バッチ / SQL / 大量データ処理を主軸にする。

---

## 3. 共通ケース：配送ステータス更新 API

### 3.1 API スコープ

対象 API：

```text
PUT /api/v1/deliveries/{deliveryId}/status
```

対象外：

```text
配送登録 API
配送照会 API
配送一覧 API
顧客 Web 画面
認証実装
AWS / Kubernetes / CI/CD
外部システム連携
性能・負荷試験実装
```

### 3.2 許可ステータス

```text
ACCEPTED
PICKED_UP
IN_TRANSIT
OUT_FOR_DELIVERY
DELIVERED
FAILED
RESCHEDULED
```

禁止：`CANCELLED`、`RETURNED`、`ON_HOLD` などの追加。

### 3.3 ステータス遷移

| 現ステータス | 許可される遷移先 |
|---|---|
| ACCEPTED | PICKED_UP |
| PICKED_UP | IN_TRANSIT |
| IN_TRANSIT | OUT_FOR_DELIVERY |
| OUT_FOR_DELIVERY | DELIVERED, FAILED |
| DELIVERED | 遷移不可 |
| FAILED | RESCHEDULED |
| RESCHEDULED | OUT_FOR_DELIVERY |

不正遷移：

```text
HTTP 400 / E-LG-002
```

### 3.4 入力ルール

| 項目 | ルール | エラー |
|---|---|---|
| deliveryId | 必須、パスパラメータ、12 桁固定、半角英数字、主キー | 形式不正：400 / E-LG-001、未存在：404 / E-LG-404 |
| status | 必須、20 文字以内、許可ステータスのみ | 400 / E-LG-001 |
| updatedAt | 必須、ISO8601、端末側タイムスタンプ | 400 / E-LG-001 |
| location.lat | `status = DELIVERED` の場合必須、-90〜90 | 400 / E-LG-001 |
| location.lng | `status = DELIVERED` の場合必須、-180〜180 | 400 / E-LG-001 |
| note | 任意、200 文字以内 | 400 / E-LG-001 |

`FAILED` 時に `note` が必須かどうかは未定義。

```text
要確認：FAILED の場合 note を必須にするかは設計書に記載がないため確認する。
```

### 3.5 DB ルール

対象テーブル：

```text
deliveries
```

カラム：

```text
delivery_id
status
updated_at
location_lat
location_lng
note
```

主キー：

```text
delivery_id
```

Repository / Mapper の基本操作：

```text
selectById
updateStatus
```

禁止：`version`、`driver_id`、`customer_id`、`address`、`created_at` などの追加。

### 3.6 楽観ロック

DB に `version` カラムはない。
現行設計根拠では `updated_at` 比較を使う。

```sql
WHERE delivery_id = #{deliveryId}
  AND updated_at = #{currentUpdatedAt}
```

更新件数 0 件：

```text
HTTP 409 / E-LG-409
```

`version` カラム追加は要確認。

### 3.7 エラーコード

| HTTP | Code | 意味 | 例外分類 |
|---|---|---|---|
| 400 | E-LG-001 | 必須不足、形式不正、桁数不正、許可値外 | BusinessException |
| 400 | E-LG-002 | ステータス遷移不正 | BusinessException |
| 401 | E-LG-401 | 認証エラー。API Gateway 層 | アプリ実装対象外 |
| 404 | E-LG-404 | deliveryId 未存在 | BusinessException |
| 409 | E-LG-409 | 排他制御エラー | BusinessException |
| 500 | E-LG-500 | システムエラー | SystemException |

新しいエラーコードは追加しない。

### 3.8 レイヤー責務

| レイヤー | 役割 | 禁止 |
|---|---|---|
| Controller | リクエスト受付、Bean Validation、Service 呼び出し、レスポンス返却 | 業務ロジック、DB アクセス |
| DTO | Request / Response の入れ物 | ビジネスメソッド |
| Service | 業務ルール、ステータス検証、存在確認、排他結果判定、トランザクション | SQL 直書き、HTTP 層の責務 |
| Repository / Mapper | DB アクセス | 業務ロジック |
| Entity | DB 1 行の表現 | DB アクセスメソッド |
| Exception | BusinessException / SystemException | - |

---

## 4. Z.HW 主軸ケース：金融夜間残高集計バッチ

### 4.1 バッチ概要

| 項目 | 内容 |
|---|---|
| バッチ名 | NightlyBalanceBatch / 夜間残高集計バッチ |
| 目的 | 前営業日の取引データを集計し、残高履歴テーブル `BAL_HIST` に反映する |
| 利用者 | バックオフィス、残高照会、帳票出力 |

### 4.2 起動・時間制約

| 項目 | 内容 |
|---|---|
| ジョブ管理 | JP1 ジョブネット |
| 起動 | 毎営業日 22:30 |
| 実行 | shell -> `java -jar nightly-balance-batch.jar` |
| フレームワーク | Spring Batch |
| 標準処理時間 | 45 分以内 |
| 最大処理時間 | 90 分以内。超過時アラート |
| 後続依存 | 23:30 開始の帳票バッチ |

### 4.3 入力テーブル：TXN_DAILY

| カラム | 型 | 説明 |
|---|---|---|
| txn_id | varchar(20) | PK |
| account_id | varchar(15) | 口座 ID |
| txn_type | varchar(10) | `DEPOSIT` / `WITHDRAW` |
| amount | decimal(15,2) | 金額 |
| txn_date | date | 取引日 |
| created_at | timestamp | 作成時刻 |

取引種別：

```text
DEPOSIT  = 残高に加算
WITHDRAW = 残高から減算
```

インデックス：

```text
idx_txn_daily_date_account (txn_date, account_id)
```

必ず：

```text
txn_date = previous business day
```

で絞る。全履歴スキャン前提にしない。

### 4.4 入力テーブル：ACCT_MST

| カラム | 型 | 説明 |
|---|---|---|
| account_id | varchar(15) | PK |
| customer_id | varchar(15) | 顧客 ID |
| open_date | date | 開設日 |
| close_date | date | 解約日 |

有効口座：

```sql
close_date IS NULL
```

解約済み口座は除外。

JOIN キー：

```text
TXN_DAILY.account_id = ACCT_MST.account_id
```

### 4.5 出力テーブル：BAL_HIST

| カラム | 型 | 説明 |
|---|---|---|
| account_id | varchar(15) | 口座 ID |
| balance_date | date | 残高日付 |
| balance | decimal(15,2) | 残高 |
| processed_at | timestamp | 処理時刻 |

主キー：

```text
(account_id, balance_date)
```

### 4.6 処理フロー

```text
1. 前営業日の取引データを取得
2. 口座マスタを account_id で JOIN
3. close_date IS NULL の有効口座に絞る
4. account_id ごとに集計
5. 残高を計算
6. BAL_HIST に upsert
7. 完了通知を送信
```

残高概念：

```text
balance = previous_balance + SUM(DEPOSIT amount) - SUM(WITHDRAW amount)
```

SQL では：

```sql
GROUP BY account_id
```

を使う。

### 4.7 Upsert / 冪等性

参照設計は upsert。

```text
(account_id, balance_date) が存在する場合：update
存在しない場合：insert
```

目的：

```text
rerun / idempotency
同じ営業日を 2 回実行しても同じ結果にする
```

具体 SQL は DB 製品依存：

```text
MERGE
INSERT ... ON DUPLICATE KEY UPDATE
```

DB 製品未定義のため具体方言は要確認。

`delete + insert` 方式は確定ルールではない。

```text
要確認：リラン方式を upsert にするか、delete + insert にするか確認する。
```

### 4.8 リカバリ

| ケース | 対応 |
|---|---|
| 異常終了 | 冪等性が確保されていれば最初から rerun 可能 |
| BAL_HIST に対象日レコードあり | upsert で上書き |
| 入力データ不足 | アラート、必要に応じて翌朝手動 rerun |

### 4.9 性能・大量データ

想定件数：

```text
TXN_DAILY: 約 200 万件
ACCT_MST: 約 50 万件
```

必須観点：

```text
EXPLAIN
インデックス利用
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

JOIN 戦略として説明するもの：

```text
hash join
nested loop
```

必ず：

```text
EXPLAIN で実行計画を確認する
```

と説明する。

---

## 5. 常に要確認とする事項

追加設計資料がない限り、以下は確定仕様として扱わない。

| No | 要確認事項 | 理由 |
|---|---|---|
| 1 | FAILED 時 note を必須にするか | 設計書に記載なし |
| 2 | 楽観ロックを updated_at 比較にするか version カラム追加にするか | DB に version カラムなし |
| 3 | DB 接続失敗時に retry するか | エラー方針に retry 条件なし |
| 4 | バッチ rerun 方式を upsert にするか delete + insert にするか | 参照設計は upsert、代替は未確定 |
| 5 | MERGE / upsert の具体 DB 方言 | DB 製品未定義 |
| 6 | 個人情報ログ確認を UT で行うか結合テストで行うか | テスト工程の割当未定義 |
| 7 | バッチ transaction boundary を部分 commit にするか全体 rollback にするか | 設計書に明記なし |
| 8 | 前営業日計算に休日カレンダーを使うか | 設計書に明記なし |
| 9 | Maven / Gradle およびバージョン指定 | プロジェクト資料に指定なし。ローカルでは Maven を採用 |

---

## 6. 実装前チェックリスト

Java コードや JUnit を生成・実装する前に、以下を確認する。

```text
[ ] 対象 API / バッチのスコープ外機能を追加していない
[ ] ステータス値を追加していない
[ ] ステータス遷移を追加・変更していない
[ ] DB カラムを追加していない
[ ] エラーコードを追加していない
[ ] Controller に業務ロジックを書いていない
[ ] Repository / Mapper に業務ロジックを書いていない
[ ] 不明点を要確認にしている
[ ] Z.HW 面接回答では金融バッチ・SQL・大量データを主軸にしている
```

---

## 7. 次の作業順序

推奨順序：

```text
1. この要求整理メモを確認
2. 共通 API の詳細設計 TODO を補う
3. 不整合設計書をレビューする
4. Java 実装に必要な基礎クラスを作成する
5. 配送ステータス更新 API を設計書どおり実装する
6. JUnit を作成する
7. Z.HW 用の夜間残高集計バッチ設計を整理する
8. 面接回答に変換する
```
