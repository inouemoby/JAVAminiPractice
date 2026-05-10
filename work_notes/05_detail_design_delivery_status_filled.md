# 詳細設計書：配送ステータス更新 API（Z.HW 補完版）

この文書は、`docs/templates/detail_design_delivery_status_todo.md` の TODO を
`case_context/` の各文書（01〜04）を根拠に補完したもの。
根拠がない項目は「要確認」としている。

---

## 1. 処理概要

1. リクエストを受け取り、必須・形式・桁数を Bean Validation でチェック
2. 業務ルールチェック（ステータス遷移、DELIVERED 時 location 必須）を Service で実施
3. `DeliveryRepository.selectById(deliveryId)` で DB から現在の配送情報を取得する。
   取得結果が 0 件なら `BusinessException(E-LG-404)` を投げる。（根拠：01 §5「存在しない deliveryId は更新できない」、03 §2）
4. 現ステータスと要求ステータスの組み合わせが、許可された遷移表に一致するかを Service で検証する。
   不正な遷移の場合は `BusinessException(E-LG-002)` を投げる。（根拠：01 §4、03 §2）
5. DB を更新（楽観ロックで 0 件なら排他エラー）
6. 正常レスポンスを返却

## 2. 入力項目定義

| 項目 | 必須 | 型 | 桁数 | Bean Validation |
|---|---|---|---|---|
| deliveryId | 必須 | String | 12 桁 | `@NotBlank` `@Size(min=12,max=12)` `@Pattern(regexp="^[0-9A-Za-z]+$")` （根拠：01 §5「半角英数字」） |
| status | 必須 | String | 20 以内 | `@NotBlank` `@Size(max=20)` （根拠：01 §5「必須、20文字以内」） |
| updatedAt | 必須 | String | - | `@NotBlank`、ISO8601 のパース可否を Service で確認 （根拠：01 §5「ISO8601 形式」） |
| location | 条件付き必須 | Object | - | `@Valid` |
| location.lat | 条件付き必須 | BigDecimal | decimal(10,6) | DELIVERED の場合に Service で必須チェック（lat == null → E-LG-001）。範囲：-90 〜 90 （根拠：01 §5、`@DecimalMin("-90")` `@DecimalMax("90")`） |
| location.lng | 条件付き必須 | BigDecimal | decimal(10,6) | DELIVERED の場合に Service で必須チェック（lng == null → E-LG-001）。範囲：-180 〜 180 （根拠：01 §5、`@DecimalMin("-180")` `@DecimalMax("180")`） |
| note | 任意 | String | 200 以内 | `@Size(max=200)` （根拠：01 §5「200文字以内」） |

## 3. チェック仕様

| 順序 | 観点 | エラー |
|---|---|---|
| 1 | 必須・形式・桁数 | E-LG-001 （根拠：03 §2） |
| 2 | status が許可ステータス（ACCEPTED, PICKED_UP, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, FAILED, RESCHEDULED）のいずれかであること。`DeliveryStatus.valueOf()` で検証し、IllegalArgumentException の場合は E-LG-001。（根拠：01 §3） | E-LG-001 |
| 3 | 要求ステータスが DELIVERED の場合、location.lat および location.lng が null でないこと。（根拠：01 §5「DELIVERED 時は必須」） | E-LG-001 |
| 4 | deliveryId が DB に存在 | **404 / E-LG-404** （根拠：03 §2「deliveryId が DB に存在しない」） |
| 5 | ステータス遷移チェック | **400 / E-LG-002** （根拠：03 §2「ステータス遷移不正」） |
| 6 | DB 更新（楽観ロック） | **409 / E-LG-409** （根拠：03 §2「排他制御エラー（同時更新検出）」） |

## 4. 業務ルール

### 許可ステータス

（根拠：01 §3）

```text
ACCEPTED        — 受付済み
PICKED_UP       — 集荷済み
IN_TRANSIT      — 輸送中
OUT_FOR_DELIVERY — 配達中
DELIVERED       — 配達完了
FAILED          — 配達失敗
RESCHEDULED     — 再配達予定
```

### ステータス遷移表

（根拠：01 §4）

| 現ステータス | 許可される遷移先 |
|---|---|
| ACCEPTED | PICKED_UP |
| PICKED_UP | IN_TRANSIT |
| IN_TRANSIT | OUT_FOR_DELIVERY |
| OUT_FOR_DELIVERY | DELIVERED, FAILED （根拠：01 §4） |
| DELIVERED | なし（終了状態。どのステータスへも遷移不可）（根拠：01 §4「DELIVERED から他ステータスへ戻すことはできない」） |
| FAILED | RESCHEDULED （根拠：01 §4） |
| RESCHEDULED | OUT_FOR_DELIVERY （根拠：01 §4） |

### DELIVERED 時の location 必須

- 配達完了時に配達位置を記録するため、DELIVERED に更新する場合は location.lat / lng が必須。
- 緯度有効範囲：-90 〜 90（根拠：02 の `decimal(10,6)` および地球上の緯度範囲）
- 経度有効範囲：-180 〜 180（根拠：同上）
- DELIVERED 以外のステータスでは location は不要（null を許容）。

### FAILED 時の note の扱い

- **要確認：FAILED の場合 note を必須にするかは設計書に記載がないため確認する。**
- 現状は optional として実装（根拠：01 §5「note は任意」に FAILED 例外記述なし）。

## 5. DB 更新仕様

### 取得（楽観ロックの前提）

```sql
SELECT delivery_id, status, updated_at, location_lat, location_lng, note
FROM deliveries
WHERE delivery_id = #{deliveryId};
```

### 更新

```sql
UPDATE deliveries
SET status = #{status},
    updated_at = #{updatedAt},
    location_lat = #{locationLat},
    location_lng = #{locationLng},
    note = #{note}
WHERE delivery_id = #{deliveryId}
  AND updated_at = #{currentUpdatedAt};
```

（根拠：02「version カラムなし」→ updated_at を比較条件に使用。03 §2「排他制御 E-LG-409」）

**要確認：楽観ロックを updated_at 比較で実装するか、version カラムを追加するか確認する。**
（根拠：02 に version カラムなし。案 A のみ DB 変更不要で実装可能）

更新件数が 0 なら **E-LG-409**（排他制御エラー）。（根拠：03 §2）

## 6. 例外処理

（根拠：03 §2, §6）

| 検出箇所 | 例外型 | エラーコード |
|---|---|---|
| Bean Validation 失敗 | 共通ハンドラで `MethodArgumentNotValidException` / `ConstraintViolationException` を捕捉し `ErrorResponse` に変換 | E-LG-001 |
| status 許可値外 | `BusinessException` | E-LG-001 |
| updatedAt 形式不正 | `BusinessException` | E-LG-001 |
| DELIVERED で location 未指定 | `BusinessException` | E-LG-001 |
| deliveryId 未存在 | `BusinessException` | E-LG-404 |
| ステータス遷移不正 | `BusinessException` | E-LG-002 |
| 更新 0 件（楽観ロック） | `BusinessException` | E-LG-409 |
| 想定外例外 | `SystemException` | E-LG-500 |

## 7. ログ出力

（根拠：03 §5、04 §4）

| タイミング | レベル | 内容 |
|---|---|---|
| 処理開始 | INFO | API 名、deliveryId、status |
| 処理終了（正常） | INFO | API 名、deliveryId |
| 業務エラー | WARN | エラーコード、deliveryId、入力サマリ（個人情報除く） |
| システムエラー | ERROR | エラーコード、deliveryId、スタックトレース |

## 8. レスポンス定義

### 正常時（200 OK）

```json
{
  "deliveryId": "100000000002",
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

（根拠：01 §6、03 §4）

## 9. Java 実装への対応表

（根拠：04 §1）

| 詳細設計の項目 | Java の場所 |
|---|---|
| 入力項目定義 | `UpdateStatusRequest`（DTO）、`LocationDto`（ネストDTO）、`DeliveryStatusController`（path parameter） |
| チェック仕様 1（必須・形式・桁数） | `UpdateStatusRequest` / `LocationDto` の Bean Validation + `DeliveryStatusController` の `@Validated` |
| チェック仕様 2（status 許可値） | `DeliveryStatusServiceImpl` で `DeliveryStatus.valueOf()` による検証 |
| チェック仕様 3（DELIVERED location 必須） | `DeliveryStatusServiceImpl` で `validateDeliveredLocation()` |
| 存在チェック | `DeliveryStatusServiceImpl` で `selectById` の結果チェック |
| 遷移チェック | `DeliveryStatusServiceImpl` で `ALLOWED_TRANSITIONS` Map による検証 |
| DB 更新仕様 | `DeliveryRepository`（MyBatis `@Update`） |
| 例外処理 | `GlobalExceptionHandler`（共通ハンドラ） |
| レスポンス | `UpdateStatusResponse`（DTO record） |
| ログ出力 | `DeliveryStatusServiceImpl`（INFO 開始/終了）、`GlobalExceptionHandler`（WARN/ERROR） |

---

## 10. REST API エンドポイント定義

| 項目 | 値 |
|---|---|
| HTTP メソッド | PUT |
| URL | `/api/v1/deliveries/{deliveryId}/status` |
| Content-Type | `application/json` |
| 認証 | API ゲートウェイ経由 Bearer トークン（アプリ層実装対象外） |

詳細なリクエスト/レスポンス定義は `work_notes/10_rest_api_spec_delivery_status.md` を参照。

---

## 根拠一覧

| 項目 | 根拠文書 |
|---|---|
| API URL・メソッド | 01 §2 |
| 許可ステータス | 01 §3 |
| ステータス遷移 | 01 §4 |
| 入力項目定義 | 01 §5 |
| DB カラム・型 | 02 |
| エラーコード・HTTP | 03 §2 |
| 例外の使い分け | 03 §6 |
| ログレベル | 03 §5 |
| レイヤー責務 | 04 §1 |

## 要確認事項

| 項目 | 理由 |
|---|---|
| FAILED 時の note 必須有無 | 01〜04 のいずれにも記載なし |
| 楽観ロックの実装方式 | DB に version カラムなし。updated_at 比較で実装するか確認が必要 |
