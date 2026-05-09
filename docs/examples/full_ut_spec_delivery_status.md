# 完成版 UT 仕様書：配送ステータス更新 API

この文書は **完成版** の単体テスト仕様書。

## テストケース一覧（最低 12 件）

| No | テスト観点 | 入力 | 期待結果 | 備考 |
|---|---|---|---|---|
| TC-01 | 正常系：OUT_FOR_DELIVERY → DELIVERED | deliveryId=100000000002, status=DELIVERED, updatedAt=ISO8601, location あり, note 任意 | 200、DB の status=DELIVERED に更新 | 主要正常系 |
| TC-02 | 必須チェック：status 未指定 | deliveryId=100000000001, status 空 | 400, errorCode=E-LG-001 | Bean Validation |
| TC-03 | 必須チェック：updatedAt 未指定 | deliveryId=100000000001, updatedAt 空 | 400, errorCode=E-LG-001 | Bean Validation |
| TC-04 | 形式不正：status が許可値外 | status="UNKNOWN" | 400, errorCode=E-LG-001 | enum 変換失敗 |
| TC-05 | 形式不正：updatedAt が ISO8601 でない | updatedAt="2026/05/09 14:30:00" | 400, errorCode=E-LG-001 | パース失敗 |
| TC-06 | 桁数：deliveryId が 12 桁でない | deliveryId="11111" | 400, errorCode=E-LG-001 | `@Size` |
| TC-07 | 存在チェック：deliveryId が DB に無い | deliveryId="999999999999" | 404, errorCode=E-LG-404 | selectById で 0 件 |
| TC-08 | 条件付き必須：DELIVERED 時 location 未指定 | status=DELIVERED, location なし | 400, errorCode=E-LG-001 | Service の業務チェック |
| TC-09 | ステータス遷移不正：ACCEPTED → DELIVERED | 現 ACCEPTED, リクエスト DELIVERED | 400, errorCode=E-LG-002 | 遷移表外 |
| TC-10 | DELIVERED から戻せない | 現 DELIVERED, リクエスト OUT_FOR_DELIVERY | 400, errorCode=E-LG-002 | 後退禁止 |
| TC-11 | 境界値：note 200 文字（OK） | note 200 文字 | 200 | 上限 |
| TC-12 | 境界値：note 201 文字（NG） | note 201 文字 | 400, errorCode=E-LG-001 | `@Size(max=200)` |
| TC-13 | 排他制御：updateStatus が 0 件 | 楽観ロック失敗を Mock | 409, errorCode=E-LG-409 | Repository モック |
| TC-14 | DB 更新確認 | 正常リクエスト | DB の status / updated_at / location が更新されている | 統合テストで確認 |
| TC-15 | BusinessException 確認 | TC-09 を流す | BusinessException(E-LG-002) が Service から投げられる | Service の単体 |
| TC-16 | ログ出力確認：業務エラー時 | TC-09 を流す | WARN レベルでエラーコードと deliveryId が出力される | log capture |
| TC-17 | ログ出力確認：個人情報非出力 | 任意 | ログに顧客名・住所などが含まれない | grep |

## テスト方針

| 観点 | 方法 |
|---|---|
| Controller 層 | `@WebMvcTest` + `MockMvc` で HTTP 層をテスト |
| Service 層 | 純粋な JUnit + Mockito で Repository をモック |
| Repository 層 | （任意）H2 で実 SQL を確認 |
| 例外ハンドラ | `@WebMvcTest` で例外発生→レスポンス確認 |

## カバレッジ目標

- Service クラスの分岐網羅 100%
- Controller の正常系・代表的エラー系
- Repository は SQL の代表ケースのみ

## テストデータ

`02_db_design.md` の初期データを使用。テスト前に `@Sql` で投入、テスト後にクリーンアップ。
