# UT 仕様書：配送ステータス更新 API（Z.HW 版）

この文書は、`docs/templates/ut_spec_delivery_status_todo.md` の TODO を
`case_context/` の各文書（01〜04）および `work_notes/05` を根拠に補完したもの。
実際のテストコードは `src/test/java/jp/example/dms/` に配置されている。

---

## 1. テスト方針

| 層 | 方式 | フレームワーク |
|---|---|---|
| Controller 層 | `@WebMvcTest` + `MockMvc` | Spring Boot Test |
| Service 層 | JUnit 5 + Mockito | Mockito |
| Repository 層 | `@MybatisTest` + H2 | MyBatis Spring Boot Test |
| 統合テスト | `@SpringBootTest` + `@AutoConfigureMockMvc` + H2 | Spring Boot Test |

### テストデータ

`case_context/02_db_design.md` の初期データを使用。
`@Sql(scripts = {"/schema.sql", "/data.sql"})` で投入。

```text
100000000001  ACCEPTED         2026-05-09 09:00:00
100000000002  OUT_FOR_DELIVERY 2026-05-09 10:00:00
100000000003  DELIVERED         2026-05-09 11:00:00  lat=35.681236 lng=139.767125
```

---

## 2. テストケース一覧

### Controller テスト（@WebMvcTest + MockMvc）

Service を MockBean にし、HTTP レスポンスの正しさを検証する。

| No | テスト観点 | テストメソッド名 | 入力 | 期待結果 | 対応テストコード |
|---|---|---|---|---|---|
| C-01 | 正常リクエスト | `updateStatus_正常リクエスト_200を返す` | deliveryId=100000000002, status=DELIVERED, location あり | 200, deliveryId/status/updatedAt 返却 | ControllerTest |
| C-02 | deliveryId 12桁不足 | `updateStatus_deliveryIdが12桁でない_400とELG001を返す` | deliveryId="11111" | 400, E-LG-001 | ControllerTest |
| C-03 | deliveryId 半角英数字以外 | `updateStatus_deliveryIdが半角英数字以外_400とELG001を返す` | deliveryId="!!!!!!!!!!!!" | 400, E-LG-001 | ControllerTest |
| C-04 | status 未指定 | `updateStatus_status未指定_400とELG001を返す` | status なし | 400, E-LG-001 | ControllerTest |
| C-05 | updatedAt 未指定 | `updateStatus_updatedAt未指定_400とELG001を返す` | updatedAt なし | 400, E-LG-001 | ControllerTest |
| C-06 | note 201文字 | `updateStatus_noteが201文字_400とELG001を返す` | note="a"*201 | 400, E-LG-001 | ControllerTest |
| C-07 | JSON 形式不正 | `updateStatus_JSON形式不正_400とELG001を返す` | body="{ invalid" | 400, E-LG-001 | ControllerTest |
| C-08 | ステータス遷移不正 | `updateStatus_status遷移不正_400とELG002を返す` | Service が E-LG-002 を throw | 400, E-LG-002 | ControllerTest |
| C-09 | deliveryId 未存在 | `updateStatus_deliveryId未存在_404とELG404を返す` | Service が E-LG-404 を throw | 404, E-LG-404 | ControllerTest |
| C-10 | 楽観ロック競合 | `updateStatus_楽観ロック競合_409とELG409を返す` | Service が E-LG-409 を throw | 409, E-LG-409 | ControllerTest |
| C-11 | 業務エラー時 WARN ログ | `updateStatus_業務エラー_WARNログにerrorCodeとdeliveryIdが出力される` | Service が E-LG-002 を throw | WARN ログに E-LG-002 + deliveryId 含有 | ControllerTest |

### Service テスト（JUnit 5 + Mockito）

Repository を Mock にし、業務ロジックの正しさを検証する。

| No | テスト観点 | テストメソッド名 | 入力・前提 | 期待結果 | 対応テストコード |
|---|---|---|---|---|---|
| S-01 | 合法遷移: OUT_FOR_DELIVERY → DELIVERED | `updateStatus_OUT_FOR_DELIVERYからDELIVERED_正常レスポンスを返す` | 現 OUT_FOR_DELIVERY, req DELIVERED+location | UpdateStatusResponse 返却 | ServiceTest |
| S-02 | 合法遷移: ACCEPTED → PICKED_UP | `updateStatus_ACCEPTEDからPICKED_UP_正常レスポンスを返す` | 現 ACCEPTED, req PICKED_UP | status=PICKED_UP | ServiceTest |
| S-03 | 合法遷移: PICKED_UP → IN_TRANSIT | `updateStatus_PICKED_UPからIN_TRANSIT_正常レスポンスを返す` | 現 PICKED_UP, req IN_TRANSIT | status=IN_TRANSIT | ServiceTest |
| S-04 | 合法遷移: IN_TRANSIT → OUT_FOR_DELIVERY | `updateStatus_IN_TRANSITからOUT_FOR_DELIVERY_正常レスポンスを返す` | 現 IN_TRANSIT, req OUT_FOR_DELIVERY | status=OUT_FOR_DELIVERY | ServiceTest |
| S-05 | 合法遷移: OUT_FOR_DELIVERY → FAILED | `updateStatus_OUT_FOR_DELIVERYからFAILED_正常レスポンスを返す` | 現 OUT_FOR_DELIVERY, req FAILED | status=FAILED | ServiceTest |
| S-06 | 合法遷移: FAILED → RESCHEDULED | `updateStatus_FAILEDからRESCHEDULED_正常レスポンスを返す` | 現 FAILED, req RESCHEDULED | status=RESCHEDULED | ServiceTest |
| S-07 | 合法遷移: RESCHEDULED → OUT_FOR_DELIVERY | `updateStatus_RESCHEDULEDからOUT_FOR_DELIVERY_正常レスポンスを返す` | 現 RESCHEDULED, req OUT_FOR_DELIVERY | status=OUT_FOR_DELIVERY | ServiceTest |
| S-08 | 禁止遷移: ACCEPTED → DELIVERED | `updateStatus_ACCEPTEDからDELIVERED_BusinessExceptionが発生する` | 現 ACCEPTED, req DELIVERED | BusinessException(E-LG-002) | ServiceTest |
| S-09 | 禁止遷移: DELIVERED → OUT_FOR_DELIVERY | `updateStatus_DELIVEREDからOUT_FOR_DELIVERY_BusinessExceptionが発生する` | 現 DELIVERED, req OUT_FOR_DELIVERY | BusinessException(E-LG-002) | ServiceTest |
| S-10 | status 許可値外 | `updateStatus_statusが許可値外_BusinessExceptionが発生する` | status="UNKNOWN" | BusinessException(E-LG-001) | ServiceTest |
| S-11 | updatedAt 非 ISO8601 | `updateStatus_updatedAtがISO8601でない_BusinessExceptionが発生する` | updatedAt="2026/05/09 14:30:00" | BusinessException(E-LG-001) | ServiceTest |
| S-12 | DELIVERED + location null | `updateStatus_DELIVEREDでlocationなし_BusinessExceptionが発生する` | status=DELIVERED, location=null | BusinessException(E-LG-001) | ServiceTest |
| S-13 | DELIVERED + location.lat のみ null | `updateStatus_DELIVEREDでlocationLatのみnull_BusinessExceptionが発生する` | status=DELIVERED, lat=null, lng=139 | BusinessException(E-LG-001) | ServiceTest |
| S-14 | deliveryId 未存在 | `updateStatus_deliveryIdが存在しない_BusinessExceptionが発生する` | selectById → empty | BusinessException(E-LG-404) | ServiceTest |
| S-15 | 楽観ロック 0 件 | `updateStatus_updateStatusが0件_BusinessExceptionが発生する` | updateStatus → 0 | BusinessException(E-LG-409) | ServiceTest |
| S-16 | 楽観ロック条件渡し確認 | `updateStatus_正常系_updateStatusに楽観ロック条件を渡す` | 正常系 | ArgumentCaptor で currentUpdatedAt を検証 | ServiceTest |
| S-17 | INFO ログ（開始/終了） | `updateStatus_正常系_開始終了のINFOログが出力される` | 正常系 | "start" / "end" の INFO ログ確認 | ServiceTest |

### Repository テスト（@MybatisTest + H2）

H2 メモリ DB で実際の SQL を検証する。

| No | テスト観点 | テストメソッド名 | 入力 | 期待結果 | 対応テストコード |
|---|---|---|---|---|---|
| R-01 | selectById 存在 | `selectById_deliveryIdが存在する_Deliveryを返す` | deliveryId=100000000001 | status=ACCEPTED | RepositoryTest |
| R-02 | selectById 不存在 | `selectById_deliveryIdが存在しない_空を返す` | deliveryId=999999999999 | Optional.empty | RepositoryTest |
| R-03 | updateStatus 一致 | `updateStatus_updatedAtが一致する_1件更新する` | currentUpdatedAt=09:00:00 | 1 件更新、status=PICKED_UP | RepositoryTest |
| R-04 | updateStatus 不一致 | `updateStatus_updatedAtが一致しない_0件更新する` | currentUpdatedAt=08:00:00 | 0 件、status 変更なし | RepositoryTest |
| R-05 | DELIVERED 位置情報更新 | `updateStatus_DELIVEREDの場合_位置情報も更新する` | deliveryId=100000000002 | lat/lng 更新確認 | RepositoryTest |

### 統合テスト（@SpringBootTest + H2）

Controller → Service → Repository → DB の E2E を検証する。

| No | テスト観点 | テストメソッド名 | 入力 | 期待結果 | 対応テストコード |
|---|---|---|---|---|---|
| I-01 | E2E 正常系 | `updateStatus_OUT_FOR_DELIVERYからDELIVERED_DBを更新する` | deliveryId=100000000002, status=DELIVERED | 200 + DB の status/lat/lng 更新 | IntegrationTest |
| I-02 | note 境界値 200文字 | `updateStatus_note200文字_200を返す` | note 200 文字 | 200 + DB の note 200文字 | IntegrationTest |
| I-03 | DELIVERED location なし | `updateStatus_DELIVEREDでlocationなし_400とELG001を返す` | status=DELIVERED, location なし | 400, E-LG-001 | IntegrationTest |
| I-04 | status 許可値外 | `updateStatus_statusが許可値外_400とELG001を返す` | status="UNKNOWN" | 400, E-LG-001 | IntegrationTest |

### Entity テスト

| No | テスト観点 | テストメソッド名 | 入力 | 期待結果 | 対応テストコード |
|---|---|---|---|---|---|
| E-01 | 許可ステータス定義 | `values_設計書の許可ステータスのみ定義されている` | - | 7 個の enum 値のみ | DeliveryStatusTest |

---

## 3. バッチテストケース一覧

### Batch Service テスト（JUnit 5 + Mockito）

| No | テスト観点 | テストメソッド名 | 入力・前提 | 期待結果 | 対応テストコード |
|---|---|---|---|---|---|
| BS-01 | 正常系（前日残高あり） | `execute_正常系_取引を集計してupsertする` | agg=700, 前日残高=1000 | balance=1700, processedCount=1 | BatchServiceTest |
| BS-02 | 前日残高なし | `execute_前日残高なし_ゼロから計算する` | agg=500, 前日残高=empty | balance=500, processedCount=1 | BatchServiceTest |
| BS-03 | 取引なし | `execute_取引データなし_0件で終了する` | aggregates=empty | return 0 | BatchServiceTest |
| BS-04 | 複数口座 | `execute_複数口座_全件処理する` | agg1=700, agg2=500 | processedCount=2, 2件upsert | BatchServiceTest |
| BS-05 | targetDate null | `execute_targetDateがnull_SystemExceptionが発生する` | targetDate=null | SystemException | BatchServiceTest |
| BS-06 | upsert 失敗 | `execute_upsert失敗_SystemExceptionが発生する` | upsert → 0 | SystemException | BatchServiceTest |

### Batch Mapper テスト（@MybatisTest + H2）

| No | テスト観点 | テストメソッド名 | 入力 | 期待結果 | 対応テストコード |
|---|---|---|---|---|---|
| BM-01 | 前日取引集計 | `selectDailyTransactionAggregates_前営業日取引を口座別に集計する` | targetDate=2026-05-09 | A01=700, A02=500 | MapperTest |
| BM-02 | 解約口座除外 | `selectDailyTransactionAggregates_解約済み口座を除外する` | targetDate=2026-05-09 | A03 除外 | MapperTest |
| BM-03 | upsert 更新 | `upsertBalanceHistoryForH2_既存行を更新する` | A01 balance=800 | 既存行更新 | MapperTest |
| BM-04 | upsert 追加 | `upsertBalanceHistoryForH2_未存在行を追加する` | A02 balance=500 | 新規行挿入 | MapperTest |

---

## 4. テスト観点カバレッジ

AGENTS.md §1.13 の要求観点との対応：

| 観点 | テストケース | ステータス |
|---|---|---|
| 正常系 | C-01, S-01〜S-07, I-01, BS-01 | ✅ |
| 必須チェック | C-04, C-05 | ✅ |
| 形式チェック | C-03, S-10, S-11 | ✅ |
| 桁数チェック | C-02, C-06 | ✅ |
| status 許可値外 | S-10, I-04 | ✅ |
| deliveryId 未存在 | C-09, S-14 | ✅ |
| DELIVERED location なし | S-12, S-13, I-03 | ✅ |
| 遷移不正 | C-08, S-08, S-09 | ✅ |
| DELIVERED から遷移不可 | S-09 | ✅ |
| note 200文字 OK | I-02 | ✅ |
| note 201文字 NG | C-06 | ✅ |
| 楽観ロック競合 | C-10, S-15 | ✅ |
| DB 更新確認 | R-03, R-04, R-05, I-01 | ✅ |
| BusinessException 確認 | S-08〜S-15 | ✅ |
| ログチェック | C-11, S-17 | ✅ |

---

## 5. テストデータ詳細

### data.sql（H2 用テストデータ）

#### deliveries

| delivery_id | status | updated_at | location_lat | location_lng | note |
|---|---|---|---|---|---|
| 100000000001 | ACCEPTED | 2026-05-09 09:00:00 | NULL | NULL | NULL |
| 100000000002 | OUT_FOR_DELIVERY | 2026-05-09 10:00:00 | NULL | NULL | NULL |
| 100000000003 | DELIVERED | 2026-05-09 11:00:00 | 35.681236 | 139.767125 | 配達完了 |

#### TXN_DAILY

| txn_id | account_id | txn_type | amount | txn_date |
|---|---|---|---|---|
| TXN001 | A00000000000001 | DEPOSIT | 1000.00 | 2026-05-09 |
| TXN002 | A00000000000001 | WITHDRAW | 300.00 | 2026-05-09 |
| TXN003 | A00000000000002 | DEPOSIT | 500.00 | 2026-05-09 |
| TXN004 | A00000000000003 | DEPOSIT | 200.00 | 2026-05-09 |

→ A01: +1000-300 = +700, A02: +500, A03: +200

#### ACCT_MST

| account_id | customer_id | open_date | close_date |
|---|---|---|---|
| A00000000000001 | C00000000000001 | 2020-01-01 | NULL |
| A00000000000002 | C00000000000002 | 2020-06-01 | NULL |
| A00000000000003 | C00000000000003 | 2021-01-01 | 2026-04-30 |

→ A03 は close_date あり → 解約済み → 集計除外

#### BAL_HIST

| account_id | balance_date | balance | processed_at |
|---|---|---|---|
| A00000000000001 | 2026-05-08 | 1000.00 | 2026-05-09 22:35:00 |
| A00000000000001 | 2026-05-09 | 1000.00 | 2026-05-10 22:35:00 |

→ A01 の前日残高 = 1000、A02 の前日残高 = なし(0)

---

## 6. 要確認事項

| 項目 | 理由 |
|---|---|
| FAILED 時の note 必須テスト追加の要否 | 01〜04 のいずれにも FAILED note 必須の記載なし |
| 楽観ロックの実装方式確定後の TC 再確認 | updated_at 比較 or version カラム |
| 個人情報非出力の検査を UT で行うか結合テストで行うか | 04 §4 に規定あり。UT での完全検証は困難（全ログ対象のため） |

---

## 根拠一覧

| 項目 | 根拠文書 |
|---|---|
| テスト観点（15 項目） | AGENTS.md §1.13 |
| テスト方針（層別） | 04 §7 |
| エラーコード・HTTP | 01 §7、03 §2 |
| 入力値制約 | 01 §5 |
| 初期データ | 02 |
| テストメソッド命名規則 | 04 §7 `methodName_条件_期待結果` |
