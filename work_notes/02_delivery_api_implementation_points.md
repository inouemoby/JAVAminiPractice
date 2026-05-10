# 02 Delivery API Implementation Points

このメモは、配送ステータス更新 API を Java 実装に落とすために必要な情報を、レイヤー別に整理するものです。
根拠：`case_context/01_basic_design_delivery_status.md`、`02_db_design.md`、`03_error_policy.md`、`04_coding_rules.md`、`AGENTS.md`。

対象 API：

```text
PUT /api/v1/deliveries/{deliveryId}/status
```

---

## 1. Controller に必要な情報

### 1.1 基本情報

| 観点 | 内容 |
|---|---|
| Controller 名 | `DeliveryStatusController` |
| package | `jp.example.dms.controller` |
| HTTP メソッド | `PUT` |
| URL | `/api/v1/deliveries/{deliveryId}/status` |
| Content-Type | `application/json` |
| 認証 | API Gateway 層。アプリ層では実装しない |

### 1.2 受け取る値

| 種別 | 項目 | Java 側 |
|---|---|---|
| PathVariable | `deliveryId` | `String deliveryId` |
| RequestBody | `status` | `UpdateStatusRequest.status` |
| RequestBody | `updatedAt` | `UpdateStatusRequest.updatedAt` |
| RequestBody | `location.lat` | `UpdateStatusRequest.location.lat` |
| RequestBody | `location.lng` | `UpdateStatusRequest.location.lng` |
| RequestBody | `note` | `UpdateStatusRequest.note` |

### 1.3 Controller の責務

Controller が行うこと：

```text
request reception
Bean Validation
Service call
response return
INFO start/end log
```

Controller が行わないこと：

```text
status transition validation
DELIVERED location business check
DB access
SQL
BusinessException decision based on DB result
```

### 1.4 正常レスポンス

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

Java DTO：

```text
UpdateStatusResponse
```

---

## 2. DTO に必要な情報

## 2.1 Request DTO

Class：

```text
UpdateStatusRequest
```

package：

```text
jp.example.dms.dto.request
```

| 項目 | 型 | Validation | 備考 |
|---|---|---|---|
| status | `String` | `@NotBlank`, `@Size(max = 20)` | 許可値チェックは Service でも実施 |
| updatedAt | `String` | `@NotBlank` | ISO8601 パース可否は Service で確認 |
| location | `LocationDto` | `@Valid` | `DELIVERED` 時必須は Service |
| note | `String` | `@Size(max = 200)` | 任意 |

`deliveryId` は PathVariable なので Request DTO には入れない。

## 2.2 Location DTO

Class：

```text
LocationDto
```

package：

```text
jp.example.dms.dto.request
```

| 項目 | 型 | Validation | 備考 |
|---|---|---|---|
| lat | `BigDecimal` | `@DecimalMin("-90")`, `@DecimalMax("90")` | `DELIVERED` 時必須 |
| lng | `BigDecimal` | `@DecimalMin("-180")`, `@DecimalMax("180")` | `DELIVERED` 時必須 |

`@NotNull` は常時必須になってしまうため、`DELIVERED` 条件付き必須は Service で判定する。

## 2.3 Response DTO

Class：

```text
UpdateStatusResponse
```

package：

```text
jp.example.dms.dto.response
```

| 項目 | 型 | 内容 |
|---|---|---|
| deliveryId | `String` | 更新対象の伝票 ID |
| status | `String` | 更新後ステータス |
| updatedAt | `String` | DB に記録した更新日時。ISO8601 文字列 |

## 2.4 Error Response DTO

Class 候補：

```text
ErrorResponse
```

package：

```text
jp.example.dms.dto.response
```

| 項目 | 型 | 内容 |
|---|---|---|
| errorCode | `String` | `E-LG-xxx` |
| message | `String` | エラーメッセージ |

設計書に異常時レスポンス形式があるため、`ErrorResponse` は追加可。
ただし、新しいエラーコードは追加しない。

---

## 3. Service に必要な情報

### 3.1 Service クラス

Interface：

```text
DeliveryStatusService
```

Implementation：

```text
DeliveryStatusServiceImpl
```

package：

```text
jp.example.dms.service
```

### 3.2 Service の主処理

想定メソッド：

```java
UpdateStatusResponse updateStatus(String deliveryId, UpdateStatusRequest request)
```

Service の処理順序：

```text
1. status が許可値か確認
2. updatedAt が ISO8601 としてパース可能か確認
3. status == DELIVERED の場合、location.lat / location.lng 必須チェック
4. deliveryId で DB 取得：repository.selectById(deliveryId)
5. 未存在なら BusinessException(E-LG-404)
6. 現ステータス -> 要求ステータスの遷移チェック
7. 不正なら BusinessException(E-LG-002)
8. repository.updateStatus(...) を実行
9. 更新件数 0 件なら BusinessException(E-LG-409)
10. UpdateStatusResponse を返す
```

### 3.3 許可ステータス

```text
ACCEPTED
PICKED_UP
IN_TRANSIT
OUT_FOR_DELIVERY
DELIVERED
FAILED
RESCHEDULED
```

実装候補：

```text
DeliveryStatus enum
```

### 3.4 遷移表

| 現ステータス | 許可される遷移先 |
|---|---|
| ACCEPTED | PICKED_UP |
| PICKED_UP | IN_TRANSIT |
| IN_TRANSIT | OUT_FOR_DELIVERY |
| OUT_FOR_DELIVERY | DELIVERED, FAILED |
| DELIVERED | 遷移不可 |
| FAILED | RESCHEDULED |
| RESCHEDULED | OUT_FOR_DELIVERY |

実装候補：

```text
DeliveryStatus enum に canTransitTo(DeliveryStatus next)
```

または Service 内の `Map<DeliveryStatus, Set<DeliveryStatus>>`。

DTO に業務メソッドを書かないこと。

### 3.5 DELIVERED location 必須

条件：

```text
request.status == DELIVERED
```

必須：

```text
request.location != null
request.location.lat != null
request.location.lng != null
```

不足時：

```text
BusinessException(E-LG-001)
```

### 3.6 FAILED note ルール

未定義。

```text
要確認：FAILED の場合 note を必須にするかは設計書に記載がないため確認する。
```

実装では `FAILED note required` を確定ルールとして入れない。

### 3.7 updatedAt パース

`updatedAt` は DTO 上は String。
Service で ISO8601 パース可否を確認する。

候補：

```java
OffsetDateTime.parse(request.getUpdatedAt())
```

DB Entity は `LocalDateTime` とされているが、タイムゾーン付き ISO8601 の扱いは要注意。
完成版では `updatedAt` を DB に記録する更新日時として返す。

要確認ではなく、実装時は Java 側で整合する型変換を明示する。

### 3.8 トランザクション

Service の更新処理に `@Transactional` を付与する。

---

## 4. Repository / Mapper に必要な情報

### 4.1 クラス候補

設計では Repository / Mapper どちらも許容。
DB アクセス方式は設計資料で MyBatis または JPA のどちらかを許容している。

ローカル実装では、まず Repository interface を作成し、後続で MyBatis/JPA/H2 などを選択する。

```text
DeliveryRepository
```

package：

```text
jp.example.dms.repository
```

### 4.2 DB テーブル

```text
deliveries
```

### 4.3 カラム

```text
delivery_id
status
updated_at
location_lat
location_lng
note
```

### 4.4 selectById

用途：

```text
更新前の存在確認
現在ステータス取得
現在 updated_at 取得（楽観ロック用）
```

想定：

```java
Optional<Delivery> selectById(String deliveryId)
```

SQL：

```sql
SELECT delivery_id, status, updated_at, location_lat, location_lng, note
FROM deliveries
WHERE delivery_id = #{deliveryId};
```

### 4.5 updateStatus

更新対象：

```text
status
updated_at
location_lat
location_lng
note
```

楽観ロック条件：

```text
delivery_id
currentUpdatedAt
```

SQL：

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

戻り値：

```java
int updateStatus(...)
```

0 件の場合：

```text
Service が BusinessException(E-LG-409) に変換
```

Repository は BusinessException を判断しない。

---

## 5. Entity に必要な情報

Class：

```text
Delivery
```

package：

```text
jp.example.dms.entity
```

| Java field | DB column | 型候補 |
|---|---|---|
| deliveryId | delivery_id | `String` |
| status | status | `String` または `DeliveryStatus` |
| updatedAt | updated_at | `LocalDateTime` |
| locationLat | location_lat | `BigDecimal` |
| locationLng | location_lng | `BigDecimal` |
| note | note | `String` |

Entity は DB 1 行の表現のみ。
DB アクセスメソッドや業務メソッドを持たない。

---

## 6. Exception に必要な情報

### 6.1 ErrorCode

設計書に enum は明記されていないが、エラーコード固定化のため `ErrorCode` enum は実装補助として許容。
新しいコードは追加しない。

候補：

```text
E_LG_001 -> "E-LG-001"
E_LG_002 -> "E-LG-002"
E_LG_404 -> "E-LG-404"
E_LG_409 -> "E-LG-409"
E_LG_500 -> "E-LG-500"
```

`E-LG-401` は API Gateway 層で扱うため、アプリ層では基本的に投げない。
エラー一覧として持つかは要確認だが、実装対象外。

### 6.2 BusinessException

対象：

```text
E-LG-001
E-LG-002
E-LG-404
E-LG-409
```

用途：

```text
入力値不正
許可値外
DELIVERED location 不足
ステータス遷移不正
deliveryId 未存在
楽観ロック競合
```

### 6.3 SystemException

対象：

```text
E-LG-500
```

用途：

```text
DB 障害
想定外 RuntimeException
```

### 6.4 GlobalExceptionHandler

役割：

```text
Bean Validation 失敗 -> 400 / E-LG-001
BusinessException -> 対応 HTTP / errorCode
SystemException -> 500 / E-LG-500
想定外例外 -> 500 / E-LG-500
```

ログ：

```text
BusinessException: WARN
SystemException / unexpected: ERROR
```

禁止：

```text
System.out.println
e.printStackTrace()
個人情報・token・password の出力
```

---

## 7. JUnit に必要な情報

### 7.1 Controller Test

方式：

```text
@WebMvcTest + MockMvc
```

確認：

```text
正常 200
Bean Validation 400 / E-LG-001
例外ハンドラのレスポンス形式
```

### 7.2 Service Test

方式：

```text
JUnit 5 + Mockito
```

Repository を mock する。

確認：

```text
正常系
status 許可値外
updatedAt 形式不正
DELIVERED location なし
未存在 deliveryId
不正遷移
DELIVERED から戻せない
updateStatus 0 件 -> E-LG-409
BusinessException の errorCode
```

### 7.3 Repository Test

方式：

```text
H2 optional
```

確認：

```text
selectById
updateStatus
楽観ロック条件
DB 更新内容
```

### 7.4 必須テスト観点

```text
normal case
required validation
format validation
length validation
invalid status value
deliveryId not found
DELIVERED without location
invalid transition
cannot transition from DELIVERED
note 200 chars OK
note 201 chars NG
optimistic lock conflict
DB update check
BusinessException check
log check
```

テスト命名：

```text
methodName_条件_期待結果
```

禁止：

```text
@Test メソッド内の if 分岐
```

---

## 8. 実装対象クラス一覧

現時点での候補：

```text
src/main/java/jp/example/dms/controller/DeliveryStatusController.java
src/main/java/jp/example/dms/dto/request/UpdateStatusRequest.java
src/main/java/jp/example/dms/dto/request/LocationDto.java
src/main/java/jp/example/dms/dto/response/UpdateStatusResponse.java
src/main/java/jp/example/dms/dto/response/ErrorResponse.java
src/main/java/jp/example/dms/service/DeliveryStatusService.java
src/main/java/jp/example/dms/service/DeliveryStatusServiceImpl.java
src/main/java/jp/example/dms/repository/DeliveryRepository.java
src/main/java/jp/example/dms/entity/Delivery.java
src/main/java/jp/example/dms/entity/DeliveryStatus.java
src/main/java/jp/example/dms/exception/ErrorCode.java
src/main/java/jp/example/dms/exception/BusinessException.java
src/main/java/jp/example/dms/exception/SystemException.java
src/main/java/jp/example/dms/exception/GlobalExceptionHandler.java
```

注意：

- `ErrorResponse` と `ErrorCode` は設計書のエラー応答・固定エラーコードを実装するための補助クラス。
- DB カラムや業務状態を追加するものではない。
- Repository 実装方式（MyBatis / JPA / in-memory stub / H2）は、次工程で確認して決める。

---

## 9. 実装前の要確認

| No | 項目 | 状態 |
|---|---|---|
| 1 | Repository 実装を MyBatis にするか JPA にするか | 要確認。設計資料ではどちらも許容。Z.HW 面接主軸では MyBatis / SQL を強調 |
| 2 | updatedAt の Java 型を `OffsetDateTime` に寄せるか、DB Entity の `LocalDateTime` とするか | 要確認ではないが、実装時に変換方針を明示する |
| 3 | `E-LG-401` を ErrorCode enum に含めるか | 認証はアプリ対象外。含める場合もアプリから投げない |
| 4 | FAILED 時 note 必須有無 | 要確認 |
| 5 | 楽観ロックを updated_at 比較にするか version 追加にするか | 現行は updated_at 比較。version 追加は要確認 |
