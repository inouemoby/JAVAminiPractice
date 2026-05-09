# 完成版 詳細設計書：配送ステータス更新 API

この文書は **完成版** の詳細設計書（参考用）。
対象者は内容を読み、TODO 付きテンプレートと比較して理解する。

## 1. 処理概要

1. リクエストを受け取り、必須・形式・桁数を Bean Validation でチェック
2. 業務ルール（ステータス遷移、DELIVERED 時の location 必須）を Service でチェック
3. `selectById` で現在の配送情報を取得（未存在なら E-LG-404）
4. ステータス遷移チェック（不正なら E-LG-002）
5. `updateStatus` で DB 更新（楽観ロックで 0 件なら E-LG-409）
6. 正常レスポンスを返却

## 2. 入力項目定義

| 項目 | 必須 | 型 | 桁数 | Bean Validation |
|---|---|---|---|---|
| deliveryId | 必須 | String | 12 桁 | `@NotBlank` `@Size(min=12,max=12)` `@Pattern("^[0-9A-Z]+$")` |
| status | 必須 | String | 20 以内 | `@NotBlank` `@Size(max=20)` |
| updatedAt | 必須 | String | - | `@NotBlank`、ISO8601 パース可否を Service で確認 |
| location | 条件付き必須 | Object | - | `@Valid` |
| location.lat | 条件付き必須 | BigDecimal | decimal(10,6) | `@DecimalMin/@DecimalMax`、Service で必須チェック |
| location.lng | 条件付き必須 | BigDecimal | decimal(10,6) | `@DecimalMin/@DecimalMax`、Service で必須チェック |
| note | 任意 | String | 200 以内 | `@Size(max=200)` |

## 3. チェック仕様

| 順序 | 観点 | エラー |
|---|---|---|
| 1 | 必須・形式・桁数（Bean Validation） | E-LG-001 |
| 2 | `status` が許可ステータス（enum 化） | E-LG-001 |
| 3 | DELIVERED 時 `location.lat / lng` 必須 | E-LG-001 |
| 4 | deliveryId が DB に存在 | E-LG-404 |
| 5 | ステータス遷移チェック | E-LG-002 |
| 6 | DB 更新（楽観ロック） | E-LG-409 |

## 4. 業務ルール

### 許可ステータス

`ACCEPTED, PICKED_UP, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, FAILED, RESCHEDULED`

### ステータス遷移表

`01_basic_design_delivery_status.md` 参照。
Service で `Map<String, Set<String>>` または enum + `canTransitTo(...)` で実装。

### DELIVERED 時の location 必須

- 現ステータスにかかわらず、リクエストの `status == DELIVERED` の場合は `location.lat`、`location.lng` を必須にする。
- 緯度範囲：-90 〜 90、経度範囲：-180 〜 180

## 5. DB 更新仕様

### 取得（楽観ロックの前提）

```sql
SELECT delivery_id, status, updated_at, location_lat, location_lng, note
FROM deliveries
WHERE delivery_id = #{deliveryId};
```

### 更新（楽観ロック：updated_at 一致条件）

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

更新件数が 0 なら排他制御エラー（E-LG-409）。

## 6. 例外処理

| 検出箇所 | 例外型 | エラーコード |
|---|---|---|
| Bean Validation 失敗 | MethodArgumentNotValidException → 共通ハンドラで BusinessException 化 | E-LG-001 |
| 業務ルール違反 | BusinessException | E-LG-001 / E-LG-002 |
| deliveryId 未存在 | BusinessException | E-LG-404 |
| 更新 0 件 | BusinessException | E-LG-409 |
| 想定外例外 | SystemException | E-LG-500 |

## 7. ログ出力

| タイミング | レベル | 内容 |
|---|---|---|
| 処理開始 | INFO | API 名、deliveryId、status |
| 処理終了（正常） | INFO | API 名、deliveryId、処理時間 |
| 業務エラー | WARN | エラーコード、deliveryId、入力サマリ（個人情報除く） |
| システムエラー | ERROR | エラーコード、deliveryId、スタックトレース |

## 8. Java 実装への対応表（必須）

| 詳細設計の項目 | Java の場所 |
|---|---|
| 入力項目定義 | `UpdateStatusRequest`（Request DTO） + Bean Validation アノテーション |
| チェック仕様 1〜3 | DTO のアノテーション + `DeliveryStatusService` の業務チェック |
| チェック仕様 4（存在チェック） | `DeliveryStatusService` から `DeliveryRepository.selectById` |
| チェック仕様 5（遷移） | `DeliveryStatusService.validateTransition(...)` |
| チェック仕様 6（楽観ロック） | `DeliveryRepository.updateStatus(...)` の戻り件数判定 |
| 業務ルール（許可ステータス、遷移表、location 必須） | `DeliveryStatusService` |
| DB 更新仕様 | `DeliveryRepository` / `DeliveryMapper` |
| 例外処理 | `BusinessException`、`SystemException`、`GlobalExceptionHandler` |
| レスポンス | `UpdateStatusResponse`（Response DTO） |
| ログ出力 | `DeliveryStatusController`、`DeliveryStatusService` |

## 9. クラス一覧（生成対象）

```
DeliveryStatusController        : Controller
UpdateStatusRequest             : Request DTO
LocationDto                     : ネストした位置情報 DTO
UpdateStatusResponse            : Response DTO
DeliveryStatusService           : Service
DeliveryStatusServiceImpl       : Service 実装
DeliveryRepository              : Repository インタフェース
DeliveryRepositoryImpl          : Repository 実装（または Mapper）
Delivery                        : Entity
DeliveryStatus                  : enum（許可ステータス）
BusinessException               : 業務例外
SystemException                 : システム例外
GlobalExceptionHandler          : 共通例外ハンドラ
```
