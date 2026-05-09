# Prompt 02：UT 仕様書から JUnit を生成する

---

あなたは日本の SIer 案件に参加する Java / Spring Boot エンジニアです。
以下の UT 仕様書、コーディング規約、対象 Java クラスに基づいて、JUnit テストを生成してください。

## 必ず守るルール

- UT 仕様書にあるテストケースは漏れなくテストメソッド化してください。
- UT 仕様書にないテストケースを勝手に追加しないでください。追加したい場合は `// TODO: <内容>` で残してください。
- テストメソッド名は `methodName_条件_期待結果` の形にしてください（日本語可）。
- `@Test` の中で `if` 文で分岐させないでください。1 ケース = 1 メソッド。
- Controller のテストは `@WebMvcTest` + `MockMvc`、Service のテストは Mockito で Repository をモック。
- 期待値は具体的に書いてください（HTTP ステータス、エラーコード、DB の更新内容）。
- アサーションは AssertJ を推奨。
- 個人情報を含む文字列をテストデータに使わないでください。

## 技術条件

- Java 17
- Spring Boot 3.x（テスト用）
- JUnit 5（Jupiter）
- Mockito
- AssertJ

## UT 仕様書

[ここに `docs/examples/full_ut_spec_delivery_status.md` の内容を貼り付け]

## コーディング規約（テスト関連抜粋）

[ここに `docs/examples/full_coding_standard_summary.md` の JUnit 部分を貼り付け]

## 対象 Java クラス

[ここに task05 で生成した Controller / Service / Repository のソースを貼り付け]

## 出力

各テストクラスごとに、ファイルパス（例：`src/test/java/jp/example/dms/controller/DeliveryStatusControllerTest.java`）と完全なソースコードを明示してください。
クラス先頭に、UT 仕様書のどのケースをカバーしているかを 1 行コメントで記載してください。
