# REST API インタフェース定義書：配送ステータス更新 API（Z.HW 版）

この文書は、配送ステータス更新 API の **外部インタフェース仕様** を定義する。
`case_context/01_basic_design_delivery_status.md` §2, §5, §6, §7 を根拠とする。
内部処理の詳細は `work_notes/05_detail_design_delivery_status_filled.md` を参照。

---

## 1. エンドポイント

| 項目 | 値 |
|---|---|
| API 名 | 配送ステータス更新 API |
| HTTP メソッド | PUT |
| URL | `/api/v1/deliveries/{deliveryId}/status` |
| Content-Type | `application/json` |
| 認証 | 社内 API ゲートウェイ経由（Bearer トークン）。アプリ層は実装不要。（根拠：01 §2） |

### パスパラメータ

| パラメータ | 型 | 必須 | 桁数 | 制約 | 説明 |
|---|---|---|---|---|---|
| deliveryId | String | 必須 | 12 桁固定 | 半角英数字のみ | 配送伝票 ID（主キー） |

（根拠：01 §5「deliveryId: 必須、パスパラメータ、12桁固定、半角英数字」）

---

## 2. リクエスト

### リクエストボディ

| 項目 | JSON キー | 型 | 必須 | 桁数 | Bean Validation | 説明 |
|---|---|---|---|---|---|---|
| status | `status` | String | 必須 | 20 以内 | `@NotBlank` `@Size(max=20)` | 更新後ステータス。許可値のみ（§4 参照） |
| updatedAt | `updatedAt` | String | 必須 | - | `@NotBlank` | 端末側のタイムスタンプ。ISO8601 形式 |
| location | `location` | Object | 条件付き | - | `@Valid` | DELIVERED 時は必須 |
| location.lat | `lat` | Number | 条件付き | decimal(10,6) | 範囲: -90 〜 90 | 緯度。DELIVERED 時必須 |
| location.lng | `lng` | Number | 条件付き | decimal(10,6) | 範囲: -180 〜 180 | 経度。DELIVERED 時必須 |
| note | `note` | String | 任意 | 200 以内 | `@Size(max=200)` | 備考メモ |

（根拠：01 §5）

### リクエスト例（DELIVERED）

```json
PUT /api/v1/deliveries/100000000002/status
Content-Type: application/json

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

### リクエスト例（PICKED_UP）

```json
PUT /api/v1/deliveries/100000000001/status
Content-Type: application/json

{
  "status": "PICKED_UP",
  "updatedAt": "2026-05-09T14:30:00+09:00"
}
```

---

## 3. レスポンス

### 3.1 正常時（200 OK）

| 項目 | JSON キー | 型 | 説明 |
|---|---|---|---|
| deliveryId | `deliveryId` | String | 更新対象の伝票 ID |
| status | `status` | String | 更新後ステータス |
| updatedAt | `updatedAt` | String (ISO8601) | リクエストの updatedAt をそのまま返却（DB には LocalDateTime として保存） |

（根拠：01 §6「正常時：deliveryId, status, updatedAt」）

#### 正常レスポンス例

```json
HTTP/1.1 200 OK
Content-Type: application/json

{
  "deliveryId": "100000000002",
  "status": "DELIVERED",
  "updatedAt": "2026-05-09T14:30:00+09:00"
}
```

### 3.2 異常時

#### エラーレスポンス形式

```json
{
  "errorCode": "E-LG-002",
  "message": "ステータス遷移が不正です。"
}
```

（根拠：03 §4 レスポンス形式）

### 3.3 ステータスコード別レスポンス一覧

| HTTP | errorCode | message 例 | 発生条件 |
|---|---|---|---|
| 200 | - | - | 正常更新 |
| 400 | E-LG-001 | 「入力内容に誤りがあります。」 | 必須不足・形式不正・桁超過・status許可値外・DELIVERED時location未指定 |
| 400 | E-LG-002 | 「ステータス遷移が不正です。」 | 遷移表にない遷移・DELIVEREDからの遷移 |
| 401 | E-LG-401 | （APIゲートウェイ層で処理） | 認証エラー。アプリ層は実装対象外 |
| 404 | E-LG-404 | 「指定された配送伝票が存在しません。」 | deliveryId が DB に存在しない |
| 409 | E-LG-409 | 「他の更新と競合しました。再度お試しください。」 | 楽観ロック競合（同時更新検出） |
| 500 | E-LG-500 | 「システムエラーが発生しました。」 | DB障害・想定外例外 |

（根拠：01 §7、03 §2）

#### エラーレスポンス例（400 / E-LG-001）

```json
HTTP/1.1 400 Bad Request
Content-Type: application/json

{
  "errorCode": "E-LG-001",
  "message": "入力内容に誤りがあります。"
}
```

#### エラーレスポンス例（400 / E-LG-002）

```json
HTTP/1.1 400 Bad Request
Content-Type: application/json

{
  "errorCode": "E-LG-002",
  "message": "ステータス遷移が不正です。"
}
```

#### エラーレスポンス例（404 / E-LG-404）

```json
HTTP/1.1 404 Not Found
Content-Type: application/json

{
  "errorCode": "E-LG-404",
  "message": "指定された配送伝票が存在しません。"
}
```

#### エラーレスポンス例（409 / E-LG-409）

```json
HTTP/1.1 409 Conflict
Content-Type: application/json

{
  "errorCode": "E-LG-409",
  "message": "他の更新と競合しました。再度お試しください。"
}
```

#### エラーレスポンス例（500 / E-LG-500）

```json
HTTP/1.1 500 Internal Server Error
Content-Type: application/json

{
  "errorCode": "E-LG-500",
  "message": "システムエラーが発生しました。"
}
```

---

## 4. 許可ステータス値

（根拠：01 §3）

| ステータス値 | 意味 |
|---|---|
| ACCEPTED | 受付済み |
| PICKED_UP | 集荷済み |
| IN_TRANSIT | 輸送中 |
| OUT_FOR_DELIVERY | 配達中 |
| DELIVERED | 配達完了（終了状態） |
| FAILED | 配達失敗 |
| RESCHEDULED | 再配達予定 |

---

## 5. ステータス遷移表

（根拠：01 §4）

| 現ステータス | → 許可される遷移先 |
|---|---|
| ACCEPTED | PICKED_UP |
| PICKED_UP | IN_TRANSIT |
| IN_TRANSIT | OUT_FOR_DELIVERY |
| OUT_FOR_DELIVERY | DELIVERED, FAILED |
| DELIVERED | （なし・終了状態） |
| FAILED | RESCHEDULED |
| RESCHEDULED | OUT_FOR_DELIVERY |

### 禁止遷移の例

- ACCEPTED → DELIVERED（ステップ飛ばし）
- DELIVERED → 任意（終了状態から戻せない）
- ACCEPTED → FAILED（直接遷移なし）

---

## 6. チェック順序

（根拠：05 §3）

リクエストは以下の順序で検証される。最初に引っかかったチェックのエラーを返す。

| 順序 | チェック内容 | エラー | レイヤー |
|---|---|---|---|
| 1 | deliveryId 桁数・形式（@Size, @Pattern） | E-LG-001 | Controller (Bean Validation) |
| 2 | status 必須・桁数（@NotBlank, @Size） | E-LG-001 | Controller (Bean Validation) |
| 3 | updatedAt 必須（@NotBlank） | E-LG-001 | Controller (Bean Validation) |
| 4 | note 桁数（@Size(max=200)） | E-LG-001 | Controller (Bean Validation) |
| 5 | JSON パース可否 | E-LG-001 | Controller (Spring Framework) |
| 6 | status が許可値（DeliveryStatus.valueOf） | E-LG-001 | Service |
| 7 | updatedAt が ISO8601 形式（OffsetDateTime.parse） | E-LG-001 | Service |
| 8 | DELIVERED 時 location.lat/lng 必須 | E-LG-001 | Service |
| 9 | deliveryId が DB に存在（selectById） | E-LG-404 | Service |
| 10 | ステータス遷移が許可されている（ALLOWED_TRANSITIONS） | E-LG-002 | Service |
| 11 | 楽観ロック更新（updateStatus の戻り件数） | E-LG-409 | Service + Repository |

---

## 7. ログ出力仕様

（根拠：03 §5、04 §4）

| タイミング | レベル | 出力内容 | 出力クラス |
|---|---|---|---|
| 処理開始 | INFO | `delivery status update start. deliveryId={}, status={}` | DeliveryStatusServiceImpl |
| 処理終了（正常） | INFO | `delivery status update end. deliveryId={}` | DeliveryStatusServiceImpl |
| 業務エラー | WARN | `Business error: errorCode={}, deliveryId={}` | GlobalExceptionHandler |
| システムエラー | ERROR | `System error: errorCode={}, deliveryId={}` + stack trace | GlobalExceptionHandler |

### ログ出力禁止事項

- 顧客名・住所（個人情報）
- Bearer トークン・パスワード

---

## 8. Java クラスと対応表

| この文書の項目 | Java クラス | パッケージ |
|---|---|---|
| エンドポイント・リクエスト受付 | `DeliveryStatusController` | `jp.example.dms.controller` |
| リクエストボディ | `UpdateStatusRequest` | `jp.example.dms.dto.request` |
| location オブジェクト | `LocationDto` | `jp.example.dms.dto.request` |
| 正常レスポンス | `UpdateStatusResponse` | `jp.example.dms.dto.response` |
| エラーレスポンス | `ErrorResponse` | `jp.example.dms.dto.response` |
| 業務ロジック | `DeliveryStatusServiceImpl` | `jp.example.dms.service` |
| DB アクセス | `DeliveryRepository` | `jp.example.dms.repository` |
| DB 行 | `Delivery` | `jp.example.dms.entity` |
| ステータス enum | `DeliveryStatus` | `jp.example.dms.entity` |
| 業務例外 | `BusinessException` | `jp.example.dms.exception` |
| システム例外 | `SystemException` | `jp.example.dms.exception` |
| 例外ハンドラ | `GlobalExceptionHandler` | `jp.example.dms.exception` |
| エラーコード | `ErrorCode` | `jp.example.dms.exception` |

---

## 根拠一覧

| 項目 | 根拠文書 |
|---|---|
| エンドポイント・認証 | 01 §2 |
| リクエストパラメータ | 01 §5 |
| レスポンス形式 | 01 §6 |
| エラーコード・HTTP | 01 §7、03 §2 |
| エラーレスポンス形式 | 03 §4 |
| ログ出力 | 03 §5 |
| 許可ステータス | 01 §3 |
| ステータス遷移 | 01 §4 |
| チェック順序 | 05 §3 |
