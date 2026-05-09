# 01 基本設計：配送ステータス更新 API

この文書は、配送ステータス更新 API の **基本設計** です。
詳細設計の前に「何をするか」「どこまでやるか」を決めるための文書です。

## 1. 機能概要

配送伝票 ID を指定して、配送ステータスを更新する REST API。
配送ドライバーがモバイル端末から、配送センター作業員が業務端末から呼び出す。

## 2. API 概要

| 項目 | 内容 |
|---|---|
| API 名 | 配送ステータス更新 API |
| メソッド | PUT |
| URL | /api/v1/deliveries/{deliveryId}/status |
| 認証 | 社内 API ゲートウェイ経由（Bearer トークン） |
| 通信 | HTTPS |
| 形式 | application/json |

## 3. ステータス一覧

| ステータス値 | 意味 |
|---|---|
| ACCEPTED | 受付済み |
| PICKED_UP | 集荷済み |
| IN_TRANSIT | 輸送中 |
| OUT_FOR_DELIVERY | 配達中 |
| DELIVERED | 配達完了 |
| FAILED | 配達失敗 |
| RESCHEDULED | 再配達予定 |

## 4. ステータス遷移

許可される遷移：

```
ACCEPTED         → PICKED_UP
PICKED_UP        → IN_TRANSIT
IN_TRANSIT       → OUT_FOR_DELIVERY
OUT_FOR_DELIVERY → DELIVERED
OUT_FOR_DELIVERY → FAILED
FAILED           → RESCHEDULED
RESCHEDULED      → OUT_FOR_DELIVERY
```

禁止：

- DELIVERED から他ステータスへ戻すことはできない
- ACCEPTED から DELIVERED に直接更新することはできない（途中ステップが必要）
- 存在しない deliveryId は更新できない

## 5. 入力概要

| 項目 | 必須 | 形式 | 備考 |
|---|---|---|---|
| deliveryId | 必須 | パスパラメータ、12桁固定 | 半角英数字 |
| status | 必須 | 20文字以内 | 上記ステータス値のみ |
| updatedAt | 必須 | ISO8601 形式 | 端末側のタイムスタンプ |
| location.lat | 条件付き必須 | decimal(10,6) | DELIVERED 時は必須 |
| location.lng | 条件付き必須 | decimal(10,6) | DELIVERED 時は必須 |
| note | 任意 | 200文字以内 | 備考メモ |

## 6. 出力概要

正常時：

| 項目 | 内容 |
|---|---|
| deliveryId | 更新対象の伝票 ID |
| status | 更新後ステータス |
| updatedAt | DB に記録した更新日時 |

異常時：

| 項目 | 内容 |
|---|---|
| errorCode | エラーコード（後述） |
| message | エラーメッセージ |

## 7. エラー概要

| HTTP | コード | 条件 |
|---|---|---|
| 400 | E-LG-001 | 必須パラメータ不足、形式不正 |
| 400 | E-LG-002 | ステータス遷移不正 |
| 401 | E-LG-401 | 認証エラー |
| 404 | E-LG-404 | deliveryId が DB に存在しない |
| 409 | E-LG-409 | 排他制御エラー（同時更新検出） |
| 500 | E-LG-500 | システムエラー |

詳細は `03_error_policy.md` を参照。

## 8. 非機能概要

| 項目 | 内容 |
|---|---|
| 性能 | 1リクエスト 500ms 以内（95%ile） |
| 可用性 | 24時間稼働、月次メンテ 30 分 |
| ログ | アクセスログ、業務ログ、エラーログを CloudWatch 相当に出力 |
| 監視 | エラー率 1%/分 を超えたらアラート |

## 9. 詳細設計で具体化すべき点

基本設計だけでは決まっていないため、詳細設計で具体化する：

- 各入力項目の Bean Validation アノテーション
- 業務ルールチェックの順序（必須 → 形式 → 業務）
- DB 更新時の楽観ロック（updated_at をバージョンとして使うのか、別カラムを設けるのか）
- 業務エラー（BusinessException）と システムエラー（SystemException）の出し分け
- ログ出力タイミング・出力項目
- DB 接続失敗時のリトライ要否（→ 規約と要確認事項）
- DELIVERED 以外のステータスでも note を必須にするケースがあるか（→ 要確認）

これらは `docs/templates/detail_design_delivery_status_todo.md` で対象者に補わせる。
