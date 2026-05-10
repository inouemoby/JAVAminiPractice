# 09 テスト結果一覧（全テストケース × 観点）

最終更新日：2026-05-10
結果：49 / 49 通過

---

## 1. 配送ステータス更新 API テスト

### 1-1. Controller Test（@WebMvcTest + MockMvc）— 11 件

| No | テストメソッド | 観点 | 結果 |
|---|---|---|---|
| 1 | `updateStatus_正常リクエスト_200を返す` | 正常系 | ✅ |
| 2 | `updateStatus_deliveryIdが12桁でない_400とELG001を返す` | 必須・桁数 validation | ✅ |
| 3 | `updateStatus_deliveryIdが半角英数字以外_400とELG001を返す` | 形式 validation（@Pattern） | ✅ |
| 4 | `updateStatus_status未指定_400とELG001を返す` | 必須 validation | ✅ |
| 5 | `updateStatus_updatedAt未指定_400とELG001を返す` | 必須 validation | ✅ |
| 6 | `updateStatus_noteが201文字_400とELG001を返す` | 長さ validation（境界値 201） | ✅ |
| 7 | `updateStatus_status遷移不正_400とELG002を返す` | 無効遷移（E-LG-002） | ✅ |
| 8 | `updateStatus_deliveryId未存在_404とELG404を返す` | deliveryId not found | ✅ |
| 9 | `updateStatus_楽観ロック競合_409とELG409を返す` | 楽観ロック競合 | ✅ |
| 10 | `updateStatus_JSON形式不正_400とELG001を返す` | 形式 validation（JSON parse） | ✅ |
| 11 | `updateStatus_業務エラー_WARNログにerrorCodeとdeliveryIdが出力される` | ログチェック（WARN） | ✅ |

### 1-2. Service Test（JUnit 5 + Mockito）— 17 件

| No | テストメソッド | 観点 | 結果 |
|---|---|---|---|
| 1 | `updateStatus_OUT_FOR_DELIVERYからDELIVERED_正常レスポンスを返す` | 合法遷移：OUT_FOR_DELIVERY → DELIVERED | ✅ |
| 2 | `updateStatus_正常系_開始終了のINFOログが出力される` | ログチェック（INFO） | ✅ |
| 3 | `updateStatus_statusが許可値外_BusinessExceptionが発生する` | 無効ステータス値（UNKNOWN） | ✅ |
| 4 | `updateStatus_updatedAtがISO8601でない_BusinessExceptionが発生する` | 形式 validation（updatedAt） | ✅ |
| 5 | `updateStatus_DELIVEREDでlocationなし_BusinessExceptionが発生する` | DELIVERED without location | ✅ |
| 6 | `updateStatus_deliveryIdが存在しない_BusinessExceptionが発生する` | deliveryId not found | ✅ |
| 7 | `updateStatus_ACCEPTEDからDELIVERED_BusinessExceptionが発生する` | 禁止遷移（E-LG-002） | ✅ |
| 8 | `updateStatus_DELIVEREDからOUT_FOR_DELIVERY_BusinessExceptionが発生する` | DELIVERED 不可再遷移 | ✅ |
| 9 | `updateStatus_updateStatusが0件_BusinessExceptionが発生する` | 楽観ロック競合 | ✅ |
| 10 | `updateStatus_正常系_updateStatusに楽観ロック条件を渡す` | DB 更新チェック（引数検証） | ✅ |
| 11 | `updateStatus_DELIVEREDでlocationLatのみnull_BusinessExceptionが発生する` | location 部分 null | ✅ |
| 12 | `updateStatus_ACCEPTEDからPICKED_UP_正常レスポンスを返す` | 合法遷移：ACCEPTED → PICKED_UP | ✅ |
| 13 | `updateStatus_PICKED_UPからIN_TRANSIT_正常レスポンスを返す` | 合法遷移：PICKED_UP → IN_TRANSIT | ✅ |
| 14 | `updateStatus_IN_TRANSITからOUT_FOR_DELIVERY_正常レスポンスを返す` | 合法遷移：IN_TRANSIT → OUT_FOR_DELIVERY | ✅ |
| 15 | `updateStatus_OUT_FOR_DELIVERYからFAILED_正常レスポンスを返す` | 合法遷移：OUT_FOR_DELIVERY → FAILED | ✅ |
| 16 | `updateStatus_FAILEDからRESCHEDULED_正常レスポンスを返す` | 合法遷移：FAILED → RESCHEDULED | ✅ |
| 17 | `updateStatus_RESCHEDULEDからOUT_FOR_DELIVERY_正常レスポンスを返す` | 合法遷移：RESCHEDULED → OUT_FOR_DELIVERY | ✅ |

### 1-3. Repository Test（@MybatisTest + H2）— 5 件

| No | テストメソッド | 観点 | 結果 |
|---|---|---|---|
| 1 | `selectById_deliveryIdが存在する_Deliveryを返す` | 正常取得 | ✅ |
| 2 | `selectById_deliveryIdが存在しない_空を返す` | 未存在 | ✅ |
| 3 | `updateStatus_updatedAtが一致する_1件更新する` | DB 更新（楽観ロック成功） | ✅ |
| 4 | `updateStatus_updatedAtが一致しない_0件更新する` | 楽観ロック失敗（0 件） | ✅ |
| 5 | `updateStatus_DELIVEREDの場合_位置情報も更新する` | DB 更新（location 含む） | ✅ |

### 1-4. Integration Test（@SpringBootTest + H2）— 4 件

| No | テストメソッド | 観点 | 結果 |
|---|---|---|---|
| 1 | `updateStatus_OUT_FOR_DELIVERYからDELIVERED_DBを更新する` | E2E 正常系 + DB 更新確認 | ✅ |
| 2 | `updateStatus_note200文字_200を返す` | note 境界値（200 文字 OK） | ✅ |
| 3 | `updateStatus_DELIVEREDでlocationなし_400とELG001を返す` | DELIVERED without location | ✅ |
| 4 | `updateStatus_statusが許可値外_400とELG001を返す` | 無効ステータス値 | ✅ |

### 1-5. Entity Test — 1 件

| No | テストメソッド | 観点 | 結果 |
|---|---|---|---|
| 1 | `values_設計書の許可ステータスのみ定義されている` | enum 値確認（7 個） | ✅ |

---

## 2. 夜間残高集計バッチ テスト

### 2-1. BatchService Test（JUnit 5 + Mockito）— 6 件

| No | テストメソッド | 観点 | 結果 |
|---|---|---|---|
| 1 | `execute_正常系_取引を集計してupsertする` | 正常系（前日残高あり） | ✅ |
| 2 | `execute_前日残高なし_ゼロから計算する` | 前日残高なし（0 開始） | ✅ |
| 3 | `execute_取引データなし_0件で終了する` | データなし（0 件終了） | ✅ |
| 4 | `execute_複数口座_全件処理する` | 複数口座処理 | ✅ |
| 5 | `execute_targetDateがnull_SystemExceptionが発生する` | null チェック | ✅ |
| 6 | `execute_upsert失敗_SystemExceptionが発生する` | upsert 失敗 | ✅ |

### 2-2. Mapper Test（@MybatisTest + H2）— 4 件

| No | テストメソッド | 観点 | 結果 |
|---|---|---|---|
| 1 | `selectDailyTransactionAggregates_前営業日取引を口座別に集計する` | SQL 集計正常 | ✅ |
| 2 | `selectDailyTransactionAggregates_解約済み口座を除外する` | 解約口座除外 | ✅ |
| 3 | `upsertBalanceHistoryForH2_既存行を更新する` | upsert UPDATE | ✅ |
| 4 | `upsertBalanceHistoryForH2_未存在行を追加する` | upsert INSERT | ✅ |

---

## 3. AGENTS.md §1.13 必須観点カバレッジ

| # | 必須観点 | カバーするテスト | 状態 |
|---|---|---|---|
| 1 | normal case | ControllerTest #1, ServiceTest #1,#12〜#17, IntegrationTest #1 | ✅ |
| 2 | required validation | ControllerTest #4(status), #5(updatedAt) | ✅ |
| 3 | format validation | ControllerTest #3(半角英数字以外), #10(JSON不正), ServiceTest #4(ISO8601) | ✅ |
| 4 | length validation | ControllerTest #2(12桁), #6(note 201文字), IntegrationTest #2(note 200文字) | ✅ |
| 5 | invalid status value | ServiceTest #3, IntegrationTest #4 | ✅ |
| 6 | deliveryId not found | ServiceTest #6, ControllerTest #8 | ✅ |
| 7 | DELIVERED without location | ServiceTest #5, #11, IntegrationTest #3 | ✅ |
| 8 | invalid transition | ServiceTest #7(ACCEPTED→DELIVERED), ControllerTest #7 | ✅ |
| 9 | cannot transition from DELIVERED | ServiceTest #8 | ✅ |
| 10 | note 200 chars OK | IntegrationTest #2 | ✅ |
| 11 | note 201 chars NG | ControllerTest #6 | ✅ |
| 12 | optimistic lock conflict | ServiceTest #9, ControllerTest #9, RepositoryTest #4 | ✅ |
| 13 | DB update check | RepositoryTest #3, #5, IntegrationTest #1 | ✅ |
| 14 | BusinessException check | ServiceTest #3〜#9,#11（errorCode assert 付き） | ✅ |
| 15 | log check | ServiceTest #2(INFO), ControllerTest #11(WARN) | ✅ |

**15 / 15 観点すべてカバー。**

---

## 4. 合法遷移テストカバレッジ

設計書 §4 の 7 条合法遷移のテスト状況：

| 遷移 | テスト | 状態 |
|---|---|---|
| ACCEPTED → PICKED_UP | ServiceTest #12 | ✅ |
| PICKED_UP → IN_TRANSIT | ServiceTest #13 | ✅ |
| IN_TRANSIT → OUT_FOR_DELIVERY | ServiceTest #14 | ✅ |
| OUT_FOR_DELIVERY → DELIVERED | ServiceTest #1 | ✅ |
| OUT_FOR_DELIVERY → FAILED | ServiceTest #15 | ✅ |
| FAILED → RESCHEDULED | ServiceTest #16 | ✅ |
| RESCHEDULED → OUT_FOR_DELIVERY | ServiceTest #17 | ✅ |

**7 / 7 合法遷移すべてテスト済。**

### 禁止遷移テスト

| 遷移 | テスト | 状態 |
|---|---|---|
| ACCEPTED → DELIVERED（ステップ飛ばし） | ServiceTest #7 | ✅ |
| DELIVERED → OUT_FOR_DELIVERY（終了状態から戻し） | ServiceTest #8 | ✅ |
