# 完成版 REST API 設計書：配送ステータス更新 API

この文書は **完成版** の REST API 設計書（参考用）。
対象者は内容を読み、TODO 付きテンプレートと比較して「どこまで埋めるべきか」を理解する。

## 1. API 名

配送ステータス更新 API（Update Delivery Status API）

## 2. 概要

配送伝票 ID を指定し、配送ステータス、更新日時、配達位置、備考を更新する REST API。
配送ドライバーのモバイル端末・配送センターの業務端末から呼ばれる。

## 3. エンドポイント

| 項目 | 値 |
|---|---|
| メソッド | PUT |
| URL | /api/v1/deliveries/{deliveryId}/status |
| Content-Type | application/json |

## 4. 認証

- 社内 API ゲートウェイ経由
- Bearer トークン（JWT）
- 認証エラーは API ゲートウェイ層で 401 (E-LG-401) を返す。アプリ層は実装不要。

## 5. リクエストパラメータ

### パスパラメータ

| 項目 | 必須 | 型 | 桁数 | 説明 |
|---|---|---|---|---|
| deliveryId | 必須 | String | 12 桁固定 | 配送伝票 ID |

### リクエストボディ

| 項目 | 必須 | 型 | 桁数 | 説明 |
|---|---|---|---|---|
| status | 必須 | String | 20 文字以内 | 更新後ステータス（許可値のみ） |
| updatedAt | 必須 | String (ISO8601) | - | 端末側の更新日時 |
| location | 条件付き必須 | Object | - | DELIVERED 時必須 |
| location.lat | 条件付き必須 | Number(decimal(10,6)) | - | 緯度 |
| location.lng | 条件付き必須 | Number(decimal(10,6)) | - | 経度 |
| note | 任意 | String | 200 文字以内 | 備考 |

### リクエスト例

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

## 6. レスポンス

### 正常時（200 OK）

| 項目 | 型 | 説明 |
|---|---|---|
| deliveryId | String | 更新対象の伝票 ID |
| status | String | 更新後ステータス |
| updatedAt | String (ISO8601) | DB に記録した更新日時 |

### 正常レスポンス例

```json
{
  "deliveryId": "100000000001",
  "status": "DELIVERED",
  "updatedAt": "2026-05-09T14:30:00+09:00"
}
```

### 異常時

```json
{
  "errorCode": "E-LG-002",
  "message": "ステータス遷移が不正です。"
}
```

## 7. エラーコード

| HTTP | コード | 条件 | 例 |
|---|---|---|---|
| 400 | E-LG-001 | 必須不足、形式不正、桁超過、許可値外 | `status` が空 |
| 400 | E-LG-002 | ステータス遷移不正 | ACCEPTED → DELIVERED |
| 401 | E-LG-401 | 認証エラー | API GW 層 |
| 404 | E-LG-404 | deliveryId 未存在 | DB に該当行なし |
| 409 | E-LG-409 | 排他制御エラー | 同時更新検出 |
| 500 | E-LG-500 | システムエラー | DB 障害など |

## 8. ステータス遷移

| 現ステータス | 許可される遷移先 |
|---|---|
| ACCEPTED | PICKED_UP |
| PICKED_UP | IN_TRANSIT |
| IN_TRANSIT | OUT_FOR_DELIVERY |
| OUT_FOR_DELIVERY | DELIVERED, FAILED |
| DELIVERED | （遷移不可） |
| FAILED | RESCHEDULED |
| RESCHEDULED | OUT_FOR_DELIVERY |

## 9. 備考

- DELIVERED への遷移時のみ `location.lat / lng` 必須。
- 同一 deliveryId への並列リクエストは、楽観ロックで 409 を返す（実装方式は要確認）。
- 個人情報・トークンはログに出力しない。

## 10. この文書から作られる Java クラス

| 文書の項目 | Java クラス |
|---|---|
| エンドポイント、リクエスト受付 | `DeliveryStatusController` |
| リクエストボディ | `UpdateStatusRequest`（DTO） |
| 正常レスポンス | `UpdateStatusResponse`（DTO） |
| 業務ロジック（ステータス遷移チェック等） | `DeliveryStatusService` |
| DB アクセス | `DeliveryRepository` または `DeliveryMapper` |
| DB 行 | `Delivery`（Entity） |
| 業務エラー | `BusinessException` |
| システムエラー | `SystemException` |
| 例外ハンドラ | `GlobalExceptionHandler`（共通） |
