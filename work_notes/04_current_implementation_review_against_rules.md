# 04 実装レビュー結果：コーディング規約準拠チェック

対象：配送ステータス更新 API + 夜間残高集計バッチ（全実装完了後）
確認基準：`AGENTS.md`、`case_context/99_zhw_business_hard_rules.md`、`case_context/01_basic_design_delivery_status.md`、`02_db_design.md`、`03_error_policy.md`、`04_coding_rules.md`。
最終更新：2026-05-10

---

## 1. 総合判定

```text
判定：規約準拠。全指摘事項は対応済みまたは許容範囲。
```

設計外の API、ステータス、DB カラム、エラーコード、業務フローは追加していない。
残存する軽微事項は§3に記載。

---

## 2. 準拠している点

| No | 観点 | 判定 | 内容 |
|---|---|---|---|
| 1 | 対象 API | OK | `PUT /api/v1/deliveries/{deliveryId}/status` のみ実装 |
| 2 | package | OK | `jp.example.dms` 配下 |
| 3 | Java / Spring | OK | Java 17 / Spring Boot 3.x |
| 4 | ステータス値 | OK | 7 種のみ：ACCEPTED, PICKED_UP, IN_TRANSIT, OUT_FOR_DELIVERY, DELIVERED, FAILED, RESCHEDULED |
| 5 | ステータス遷移 | OK | 設計書の遷移のみ実装。DELIVERED は終端 |
| 6 | DB カラム | OK | `Delivery` は `deliveries` の 6 カラムのみ |
| 7 | Repository 操作 | OK | `selectById`, `updateStatus` のみ |
| 8 | 楽観ロック | OK | `currentUpdatedAt` を update param に保持。version カラムは追加していない |
| 9 | エラーコード | OK | 設計書にある `E-LG-001/002/401/404/409/500` のみ |
| 10 | 例外分類 | OK | 業務エラーは `BusinessException`、システムエラーは `SystemException` |
| 11 | Controller 責務 | OK | 受付、Validation、Service 呼び出し、Response 返却のみ |
| 12 | DTO 責務 | OK | データ保持と Bean Validation のみ。業務メソッドなし |
| 13 | Repository 責務 | OK | interface と param のみ。業務ロジックなし |
| 14 | ログ | OK | SLF4J 使用。`System.out.println` なし |
| 15 | 禁止構文 | OK | `printStackTrace`、広すぎる `catch(Exception)`、例外握りつぶしなし |
| 16 | サイズ制限 | OK | main class はすべて 500 行未満。主要メソッドも 100 行未満 |
| 17 | JUnit | OK | JUnit 5 / Mockito / MockMvc 使用。`@Test` 内 if 分岐なし |

---

## 3. 指摘・注意点（現状）

| No | 重要度 | 場所 | 内容 | 状態 |
|---|---|---|---|---|
| 1 | ~~中~~ | `DeliveryStatus.java` | ~~`canTransitTo` に遷移判定ロジックがある~~ | ✅ 解決済：遷移表を `DeliveryStatusServiceImpl` の `ALLOWED_TRANSITIONS` Map に移動済。enum は純粋な値定義のみ。 |
| 2 | 低 | `ErrorCode.java` | `E-LG-401` を enum に含めている。アプリ層では認証エラーを実装しない。 | 許容：アプリから投げていない。設計書上有効なコードであるため定義自体は問題なし。 |
| 3 | ~~中~~ | `GlobalExceptionHandler.java` | ~~malformed JSON の `HttpMessageNotReadableException` 未処理~~ | ✅ 解決済：`handleHttpMessageNotReadable` で `E-LG-001` として処理済。 |
| 4 | 低 | `DeliveryStatusServiceImpl.java` | `parseStatus(currentDelivery.getStatus())` で DB 上の不正 status も `E-LG-001` になる。 | 許容：DB に許可 status が入る前提。設計未定義のため `要確認` としている。 |
| 5 | 低 | `DeliveryStatusController.java` | `deliveryId` pattern は `^[0-9A-Za-z]+$`。設計例は `^[0-9A-Z]+$`。 | 許容：基本設計 §5「半角英数字」に小文字含む解釈で矛盾なし。 |
| 6 | ~~中~~ | ~~未実装~~ | ~~Repository の SQL 実装がない~~ | ✅ 解決済：MyBatis `@Select`/`@Update` で `selectById`/`updateStatus` 実装済。 |
| 7 | ~~中~~ | ~~未実装~~ | ~~Repository Test がない~~ | ✅ 解決済：`DeliveryRepositoryTest`（5件）+ `NightlyBalanceMapperTest`（4件）実装済。 |
| 8 | ~~低~~ | ~~テスト~~ | ~~ログ出力確認テストがない~~ | ✅ 解決済：ServiceTest（INFO）、ControllerTest（WARN）で logback ListAppender による検証済。 |

---

## 4. 規約違反ではないが意識する点

### 4.1 Maven 使用

設計資料では Maven / Gradle の指定はない。
ローカル検証用として Maven 3.9.15 を採用。

```text
要確認：案件標準のビルドツールおよびバージョン指定。
```

### 4.2 Spring Boot Version

`pom.xml` では Spring Boot `3.3.5` を使用。
設計要求は Spring Boot 3.x のため、範囲内。

### 4.3 Transaction

Service に `@Transactional` を付与。
API Service: DB 更新のトランザクション境界として機能。
Batch Service: `@Transactional` 付与済、ただし境界（全件コミット or チャンク単位）は `要確認`。

---

## 5. 結論

```text
全実装完了後のレビュー結果：プロジェクトの規約・業務ルールに準拠している。
重大な設計逸脱は見つかっていない。
8 件の指摘のうち 5 件は解決済、3 件は許容範囲。
```

残存する要確認事項（全プロジェクト共通）：

```text
1. FAILED 時の note 必須有無（01〜04 のいずれにも記載なし）
2. deliveryId pattern の大文字/小文字（現状半角英数字＝小文字許容）
3. 楽観ロックの実装方式（updated_at 比較 or version カラム）
4. バッチトランザクション境界（全件コミット or チャンク単位）
5. 本番 DB の upsert 方言
6. 前営業日計算に祝日カレンダーを使用するか
7. 完了通知の送信方法
8. DB 接続失敗時のリトライ要否
```
