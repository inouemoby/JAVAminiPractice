# Task 07：Claude Code で JUnit を生成する

## 目的

UT 仕様書をもとに JUnit を Claude Code に生成させる。

## 使うファイル

- `docs/examples/full_ut_spec_delivery_status.md`（または task で補ったテンプレート）
- `case_context/04_coding_rules.md`
- `prompts/02_generate_junit_from_detail_design.md`
- task05 で生成された Java コード

## 作業内容

1. `prompts/02_generate_junit_from_detail_design.md` を開く。
2. UT 仕様書、規約、対象 Java クラスをプロンプトに貼る。
3. Claude Code に投入し、JUnit テストクラスを生成させる。
4. 生成された JUnit を以下の観点で確認する。

### 観点

| 観点 | 確認内容 |
|---|---|
| 正常系 | 正常リクエスト → 200 が来るか |
| 異常系（必須） | status / updatedAt 未指定で 400/E-LG-001 |
| 異常系（形式） | status 許可値外で 400/E-LG-001 |
| 異常系（桁数） | deliveryId が 12 桁外で 400/E-LG-001 |
| 異常系（条件付き必須） | DELIVERED 時 location 未指定で 400/E-LG-001 |
| 異常系（存在チェック） | 未存在 deliveryId で 404/E-LG-404 |
| 異常系（遷移） | ACCEPTED → DELIVERED で 400/E-LG-002 |
| 異常系（後退） | DELIVERED → 他 で 400/E-LG-002 |
| 境界値 | note 200 / 201 文字 |
| 排他制御 | updateStatus が 0 件 → 409/E-LG-409 |
| DB 更新 | 正常時に DB が更新されている |
| 例外発生 | BusinessException が Service から投げられる |
| ログ | 業務エラー時に WARN が出る |

### 構成

- Controller のテスト：`@WebMvcTest` + `MockMvc`
- Service のテスト：純粋 JUnit + Mockito
- メソッド名：`methodName_条件_期待結果`
- `@Test` の中に `if` を書かない

## 完了条件

- UT 仕様書のケースが、すべて JUnit メソッドに対応している
- 各テストの期待結果が具体的（HTTP・エラーコード・更新内容）
- 規約違反（命名・分岐 if 入り）が無い

## 面接での説明例

> 「UT 仕様書をもとに、Claude Code に JUnit を生成させました。
>  正常系、異常系（必須・形式・桁数・条件付き必須・存在チェック・ステータス遷移）、境界値、排他制御の観点を網羅し、生成後はテスト観点漏れと命名規約をレビューしました。」
