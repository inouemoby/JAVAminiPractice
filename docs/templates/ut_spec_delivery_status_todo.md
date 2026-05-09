# TODO 付き UT 仕様書：配送ステータス更新 API

この文書は、対象者に **TODO 部分を補ってもらう** ための単体テスト仕様書テンプレート。

## テストケース一覧

| No | テスト観点 | 入力 | 期待結果 | 備考 |
|---|---|---|---|---|
| TC-01 | 正常系：OUT_FOR_DELIVERY → DELIVERED | deliveryId=100000000002, status=DELIVERED, location あり | 【TODO：HTTP ステータスと DB 更新内容を書く】 | 主要正常系 |
| TC-02 | 必須チェック：status 未指定 | deliveryId=100000000001, status 空 | 【TODO：HTTP とエラーコードを書く】 | Bean Validation |
| TC-03 | 必須チェック：updatedAt 未指定 | 【TODO：入力を書く】 | 400, errorCode=E-LG-001 | Bean Validation |
| TC-04 | 形式不正：status が許可値外 | status="UNKNOWN" | 【TODO：HTTP とエラーコードを書く】 | enum 変換失敗 |
| TC-05 | 形式不正：updatedAt が ISO8601 でない | 【TODO：入力例を書く】 | 400, errorCode=E-LG-001 | パース失敗 |
| TC-06 | 桁数：deliveryId が 12 桁でない | deliveryId="11111" | 【TODO：HTTP とエラーコードを書く】 | `@Size` |
| TC-07 | 存在チェック：deliveryId が DB に無い | deliveryId="999999999999" | 【TODO：HTTP とエラーコードを書く】 | selectById 0 件 |
| TC-08 | 条件付き必須：DELIVERED 時 location 未指定 | status=DELIVERED, location なし | 400, errorCode=E-LG-001 | Service の業務チェック |
| TC-09 | ステータス遷移不正：ACCEPTED → DELIVERED | 現 ACCEPTED, リクエスト DELIVERED | 【TODO：HTTP とエラーコードを書く】 | 遷移表外 |
| TC-10 | DELIVERED から戻せない | 【TODO：入力を書く】 | 400, errorCode=E-LG-002 | 後退禁止 |
| TC-11 | 境界値：note 200 文字（OK） | note 200 文字 | 【TODO：HTTP を書く】 | 上限 |
| TC-12 | 境界値：note 201 文字（NG） | 【TODO：入力を書く】 | 400, errorCode=E-LG-001 | `@Size(max=200)` |
| TC-13 | 排他制御：updateStatus が 0 件 | 楽観ロック失敗を Mock | 【TODO：HTTP とエラーコードを書く】 | Repository モック |
| TC-14 | DB 更新確認 | 正常リクエスト | 【TODO：DB 上で確認する内容を書く】 | 統合テスト |

## 補うべき要確認事項

- 【TODO（要確認）：FAILED 時の note 必須有無のテストを追加すべきか】
- 【TODO（要確認）：楽観ロックの実装方式（updated_at 比較 / version カラム）が確定するまで TC-13 の入力データは保留】
- 【TODO（要確認）：個人情報非出力の検査（TC-17 相当）を UT で行うか、結合テストで行うか】

## テスト方針

| 観点 | 方法 |
|---|---|
| Controller 層 | 【TODO：使うアノテーションとモック方式を書く】 |
| Service 層 | 【TODO：使うフレームワークを書く】 |
| Repository 層 | 【TODO：使う方式を書く（H2 など）】 |

---

## 補い方の指針

- エラーコード・HTTP ステータスは `03_error_policy.md` から拾う。
- 入力例は `01_basic_design_delivery_status.md` の入力概要から作る。
- 判断がつかない事項は勝手に決めず、「要確認」と書く。
