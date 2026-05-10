# 00 Systems to Implement and Requirements — Z.HW

この文書は、この練習プロジェクト内で実装・設計整理の対象となるシステム／機能と、その要求を固定して整理するためのものです。

目的は「作業手順」ではなく、**何を実装対象として扱うのか、どの要求に従うのか、何を実装してはいけないのか**を明確にすることです。

---

## 1. この練習プロジェクトで扱う実装対象

このプロジェクトで扱う実装対象は大きく 2 つある。

| No | 実装対象 | 位置づけ | 主な技術・説明軸 |
|---|---|---|---|
| 1 | 配送ステータス更新 API | 共通 Java / Spring Boot 練習ケース | REST API、Controller、DTO、Service、Repository、Entity、Exception、JUnit |
| 2 | 夜間残高集計バッチ | Z.HW 主軸ケース | Java、MyBatis / SQL、Spring Batch、大量データ、EXPLAIN、インデックス、冪等性 |

Z.HW としては、配送 API を共通ケースとして理解しつつ、面接・説明では **金融夜間残高集計バッチ** を主軸にする。

---

# 2. 実装対象 1：配送ステータス更新 API

## 2.1 システム概要

システム名：

```text
物流業向け配送管理システム（DMS）
```

対象機能：

```text
配送ステータス更新 API
```

目的：

```text
配送伝票 ID を指定し、配送ステータス、更新日時、配達位置、備考を更新する。
```

主な利用者：

```text
配送ドライバーのモバイル端末
配送センターの業務端末
```

## 2.2 API 要求

対象 API は以下のみ。

```text
PUT /api/v1/deliveries/{deliveryId}/status
```

Content-Type：

```text
application/json
```

認証：

```text
社内 API Gateway 層で扱う。アプリ層では認証実装しない。
```

## 2.3 API 入力要求

### Path Parameter

| 項目 | 要求 |
|---|---|
| deliveryId | 必須、12 桁固定、半角英数字、deliveries テーブル主キー |

形式不正：

```text
HTTP 400 / E-LG-001
```

DB 未存在：

```text
HTTP 404 / E-LG-404
```

### Request Body

```json
{
  "status": "DELIVERED",
  "updatedAt": "2026-05-09T14:30:00+09:00",
  "location": {
    "lat": 35.681236,
    "lng": 139.767125
  },
  "note": "本人受取"
}
```

| 項目 | 要求 | エラー |
|---|---|---|
| status | 必須、20 文字以内、許可ステータスのみ | 400 / E-LG-001 |
| updatedAt | 必須、ISO8601 形式、端末側タイムスタンプ | 400 / E-LG-001 |
| location | `status = DELIVERED` の場合必須 | 400 / E-LG-001 |
| location.lat | `DELIVERED` 時必須、-90 ～ 90 | 400 / E-LG-001 |
| location.lng | `DELIVERED` 時必須、-180 ～ 180 | 400 / E-LG-001 |
| note | 任意、200 文字以内 | 400 / E-LG-001 |

`FAILED` 時に `note` を必須にするかは未定義。

```text
要確認：FAILED の場合 note を必須にするかは設計書に記載がないため確認する。
```

## 2.4 配送ステータス要求

許可ステータスは以下のみ。

```text
ACCEPTED
PICKED_UP
IN_TRANSIT
OUT_FOR_DELIVERY
DELIVERED
FAILED
RESCHEDULED
```

追加禁止：

```text
CANCELLED
RETURNED
ON_HOLD
```

## 2.5 ステータス遷移要求

許可される遷移は以下のみ。

| 現ステータス | 更新後ステータス |
|---|---|
| ACCEPTED | PICKED_UP |
| PICKED_UP | IN_TRANSIT |
| IN_TRANSIT | OUT_FOR_DELIVERY |
| OUT_FOR_DELIVERY | DELIVERED |
| OUT_FOR_DELIVERY | FAILED |
| FAILED | RESCHEDULED |
| RESCHEDULED | OUT_FOR_DELIVERY |

`DELIVERED` は終端状態であり、他ステータスへ遷移できない。

不正遷移：

```text
HTTP 400 / E-LG-002
```

## 2.6 API 正常応答要求

HTTP：

```text
200 OK
```

Body：

```json
{
  "deliveryId": "100000000001",
  "status": "DELIVERED",
  "updatedAt": "2026-05-09T14:30:00+09:00"
}
```

## 2.7 API 異常応答要求

形式：

```json
{
  "errorCode": "E-LG-002",
  "message": "ステータス遷移が不正です。"
}
```

使用可能なエラーコード：

| HTTP | Code | 条件 | 例外分類 |
|---|---|---|---|
| 400 | E-LG-001 | 必須不足、形式不正、桁数超過、許可値外 | BusinessException |
| 400 | E-LG-002 | ステータス遷移不正 | BusinessException |
| 401 | E-LG-401 | 認証エラー。API Gateway 層 | アプリ実装対象外 |
| 404 | E-LG-404 | deliveryId 未存在 | BusinessException |
| 409 | E-LG-409 | 楽観ロック競合 | BusinessException |
| 500 | E-LG-500 | システムエラー | SystemException |

新しいエラーコードを追加しない。

## 2.8 API DB 要求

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

追加禁止カラム：

```text
version
driver_id
customer_id
address
created_at
```

## 2.9 API DB 操作要求

必要な DB 操作：

```text
selectById
updateStatus
```

### selectById

用途：

```text
配送伝票の存在確認
現在ステータス取得
現在 updated_at 取得
```

SQL 参考：

```sql
SELECT delivery_id, status, updated_at, location_lat, location_lng, note
FROM deliveries
WHERE delivery_id = #{deliveryId};
```

### updateStatus

更新対象：

```text
status
updated_at
location_lat
location_lng
note
```

楽観ロック条件：

```sql
WHERE delivery_id = #{deliveryId}
  AND updated_at = #{currentUpdatedAt}
```

更新件数 0 件：

```text
HTTP 409 / E-LG-409
```

`version` カラム追加は要確認扱い。

## 2.10 API Java 実装要求

想定クラス：

```text
DeliveryStatusController
UpdateStatusRequest
LocationDto
UpdateStatusResponse
ErrorResponse
DeliveryStatusService
DeliveryStatusServiceImpl
DeliveryRepository / DeliveryMapper
Delivery
DeliveryStatus
ErrorCode
BusinessException
SystemException
GlobalExceptionHandler
```

技術条件：

```text
Java 17
Spring Boot 3.x
Jakarta Bean Validation
SLF4J
package jp.example.dms
```

レイヤー責務：

| レイヤー | 要求 |
|---|---|
| Controller | リクエスト受付、Bean Validation、Service 呼び出し、レスポンス返却 |
| DTO | データ保持のみ |
| Service | 業務ルール、ステータス検証、遷移検証、DELIVERED location チェック、存在確認、排他結果判定 |
| Repository / Mapper | DB アクセスのみ |
| Entity | DB 1 行の表現 |
| Exception | BusinessException / SystemException / 例外ハンドリング |

禁止：

```text
Controller に業務ロジックを書く
DTO に業務メソッドを書く
Repository / Mapper に業務ロジックを書く
Service に SQL を直書きする
```

## 2.11 API テスト要求

方式：

```text
Controller: @WebMvcTest + MockMvc
Service: JUnit 5 + Mockito
Repository: H2 optional
```

必須観点：

```text
正常系
必須チェック
形式チェック
桁数チェック
許可値外 status
存在しない deliveryId
DELIVERED 時 location なし
不正ステータス遷移
DELIVERED からの遷移不可
note 200 文字 OK
note 201 文字 NG
楽観ロック競合
DB 更新確認
BusinessException 確認
ログ確認
```

テストメソッド名：

```text
methodName_条件_期待結果
```

禁止：

```text
@Test メソッド内の if 分岐
```

## 2.12 API 実装対象外

以下は実装しない。

```text
配送登録 API
配送照会 API
配送一覧 API
顧客 Web 画面
認証実装
外部システム連携
AWS / Kubernetes / CI/CD
性能試験・負荷試験
```

---

# 3. 実装対象 2：夜間残高集計バッチ（Z.HW 主軸）

## 3.1 システム概要

システム領域：

```text
金融業向けバックオフィス系システム
```

対象機能：

```text
NightlyBalanceBatch / 夜間残高集計バッチ
```

目的：

```text
前営業日の取引データを集計し、残高履歴テーブル BAL_HIST に反映する。
```

利用先：

```text
バックオフィス
残高照会
帳票出力
```

## 3.2 バッチ起動要求

| 項目 | 要求 |
|---|---|
| ジョブ管理 | JP1 ジョブネット |
| 起動 | 毎営業日 22:30 |
| 実行方式 | shell -> `java -jar nightly-balance-batch.jar` |
| フレームワーク | Spring Batch |
| 標準処理時間 | 45 分以内 |
| 最大処理時間 | 90 分以内。超過時アラート |
| 後続依存 | 23:30 開始の帳票バッチ |

## 3.3 バッチ入力テーブル要求：TXN_DAILY

テーブル：

```text
TXN_DAILY
```

カラム：

| カラム | 型 | 要求 |
|---|---|---|
| txn_id | varchar(20) | PK |
| account_id | varchar(15) | 口座 ID |
| txn_type | varchar(10) | `DEPOSIT` / `WITHDRAW` |
| amount | decimal(15,2) | 金額 |
| txn_date | date | 取引日 |
| created_at | timestamp | 登録時刻 |

許可取引種別：

```text
DEPOSIT
WITHDRAW
```

意味：

```text
DEPOSIT  = 残高に加算
WITHDRAW = 残高から減算
```

インデックス：

```text
idx_txn_daily_date_account (txn_date, account_id)
```

重要要求：

```text
txn_date = previous business day で絞る。
全履歴スキャンを前提にしない。
```

## 3.4 バッチ入力テーブル要求：ACCT_MST

テーブル：

```text
ACCT_MST
```

カラム：

| カラム | 型 | 要求 |
|---|---|---|
| account_id | varchar(15) | PK |
| customer_id | varchar(15) | 顧客 ID |
| open_date | date | 開設日 |
| close_date | date | 解約日 |

有効口座条件：

```sql
close_date IS NULL
```

解約済み口座は除外する。

JOIN キー：

```text
TXN_DAILY.account_id = ACCT_MST.account_id
```

## 3.5 バッチ出力テーブル要求：BAL_HIST

テーブル：

```text
BAL_HIST
```

カラム：

| カラム | 型 | 要求 |
|---|---|---|
| account_id | varchar(15) | 口座 ID |
| balance_date | date | 残高日付 |
| balance | decimal(15,2) | 残高 |
| processed_at | timestamp | 処理時刻 |

主キー：

```text
(account_id, balance_date)
```

## 3.6 バッチ処理フロー要求

確定フロー：

```text
1. 前営業日の取引データを取得
2. ACCT_MST と account_id で JOIN
3. close_date IS NULL の有効口座のみ対象にする
4. account_id ごとに集計
5. 残高を計算
6. BAL_HIST に upsert
7. 完了通知を送信
```

残高計算：

```text
balance = previous_balance + SUM(DEPOSIT amount) - SUM(WITHDRAW amount)
```

SQL 集計：

```sql
GROUP BY account_id
```

## 3.7 バッチ upsert / 冪等性要求

参照設計は upsert。

```text
(account_id, balance_date) が存在する場合：update
存在しない場合：insert
```

目的：

```text
rerun / idempotency
同一営業日を 2 回実行しても結果が同じになること
```

可能な SQL 形式：

```text
MERGE
INSERT ... ON DUPLICATE KEY UPDATE
```

ただし DB 製品が未定義のため、具体 SQL 方言は要確認。

`delete + insert` は確定仕様ではない。

```text
要確認：リラン方式を upsert にするか、delete + insert にするか確認する。
```

## 3.8 バッチリカバリ要求

| ケース | 要求 |
|---|---|
| 異常終了 | 冪等性が確保されていれば最初から rerun 可能 |
| BAL_HIST に対象日レコードが存在 | upsert で上書き |
| 入力テーブル / データ不足 | アラート、必要に応じて翌朝手動 rerun |

## 3.9 バッチ性能要求

想定データ量：

```text
TXN_DAILY: 約 200 万件
ACCT_MST: 約 50 万件
```

時間制約：

```text
標準 45 分以内
最大 90 分以内
23:30 の帳票バッチに影響しないこと
```

必須観点：

```text
EXPLAIN
インデックス利用
JOIN 戦略
DB 側集計
Spring Batch chunk processing / streaming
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
EXPLAIN で実行計画を確認する。
```

## 3.10 バッチ Java 実装方向

設計資料では具体的な Java クラス一覧は API ほど詳細には定義されていない。
ただし、Z.HW ケースとして実装・説明する場合の方向性は以下。

候補：

```text
NightlyBalanceBatchConfig
NightlyBalanceJobParameter
BalanceAggregationReader / Mapper
BalanceAggregationProcessor
BalanceHistoryWriter / Mapper
TxnDaily / AccountMaster / BalanceHistory entity
BalanceAggregationResult DTO
Batch exception / notification component
```

ただし、上記クラス名や詳細構成は設計資料で確定されていないため、実装する場合は `要確認` またはローカル学習用の補助実装として扱う。

確定しているのは、業務フロー・テーブル・SQL 観点・性能観点である。

## 3.11 バッチ実装対象外 / 要確認

確定していない事項：

```text
DB 製品
MERGE / upsert の具体方言
前営業日の計算で休日カレンダーを使うか
トランザクション境界：chunk 単位 commit か全体 rollback か
DB 障害時の retry 要否
通知方法の具体実装：メール、JP1 通知、監視連携など
```

これらは勝手に確定しない。

---

# 4. 共通技術要求

## 4.1 Java / Spring 要求

```text
Java 17
Spring Boot 3.x
Jakarta Bean Validation
SLF4J
package jp.example.dms
```

## 4.2 コーディング禁止事項

```text
System.out.println
e.printStackTrace()
例外の握りつぶし
不要な broad catch(Exception e)
マジックナンバー直書き
設計書にない機能追加
```

## 4.3 サイズ制限

```text
1 method <= 100 lines
1 class <= 500 lines
```

## 4.4 ログ要求

```text
INFO: start/end
WARN: business error
ERROR: system error
```

ログ出力禁止：

```text
個人情報
token
password
customer name
address
```

---

# 5. このプロジェクトで実装してはいけないもの

以下は、設計資料で明示されていないため実装対象外。

```text
配送登録 API
配送照会 API
配送一覧 API
顧客 Web 画面
認証実装
外部システム連携
AWS / Kubernetes / CI/CD
本格的な性能試験・負荷試験
設計にない DB カラム
設計にないステータス
設計にないエラーコード
```

---

# 6. グローバル要確認事項

追加設計資料がない限り、以下は確定仕様として扱わない。

| No | 要確認事項 |
|---|---|
| 1 | FAILED 時 note を必須にするか |
| 2 | 楽観ロックを updated_at 比較にするか version カラム追加にするか |
| 3 | DB 接続失敗時に retry するか |
| 4 | バッチ rerun 方式を upsert にするか delete + insert にするか |
| 5 | MERGE / upsert の具体 DB 方言 |
| 6 | 個人情報ログ確認を UT で行うか結合テストで行うか |
| 7 | バッチ transaction boundary を部分 commit にするか全体 rollback にするか |
| 8 | 前営業日計算に休日カレンダーを使うか |
| 9 | Maven / Gradle およびビルドツール標準 |

---

# 7. 実装対象の最終整理

この練習プロジェクトで実装・整理対象として扱うものは以下。

```text
1. 配送ステータス更新 API
   - Java / Spring Boot REST API
   - Controller / DTO / Service / Repository / Entity / Exception / JUnit
   - 設計書どおりの status・遷移・DB・エラー制御

2. 夜間残高集計バッチ
   - Z.HW 主軸の金融バッチケース
   - TXN_DAILY / ACCT_MST / BAL_HIST
   - 前営業日取引集計、解約口座除外、残高計算、upsert、冪等性
   - SQL、EXPLAIN、インデックス、大量データ処理を重視
```
