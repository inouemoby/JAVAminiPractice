# 完成版 コーディング規約サマリ（Claude Code 投入用）

この文書は、Claude Code に Java を生成させるときに **そのままプロンプトに貼り付けられる** 形のコーディング規約サマリです。

---

## レイヤー責務

- Controller：HTTP 層。リクエスト受付、Bean Validation、Service 呼び出し、レスポンス返却。業務ロジック禁止。
- DTO：Request / Response の入れ物。ビジネスメソッド禁止。
- Service：業務ロジック、業務エラー判定、トランザクション境界。HTTP の知識を持たない。
- Repository / Mapper：DB アクセスのみ。業務ロジック禁止。
- Entity：DB の 1 行を表現。DB アクセスメソッドを持たない。

## パッケージ構成

```
jp.example.dms
├── controller
├── dto.request
├── dto.response
├── service
├── repository
├── entity
└── exception
```

## 例外

- 業務エラーは `BusinessException(errorCode, message)` を Service から投げる。
- システムエラーは `SystemException` とし、共通ハンドラで E-LG-500 に変換する。
- `try-catch` で握りつぶし禁止。
- `catch (Exception e)` のような広い catch 禁止。

## ログ

- SLF4J を使う（`LoggerFactory.getLogger`）。
- INFO：処理開始・終了
- WARN：業務エラー
- ERROR：システムエラー
- 個人情報・トークン・パスワードはログ出力禁止。
- `e.printStackTrace()`、`System.out.println` は禁止。

## null

- 引数 null チェックは Bean Validation を優先。
- 戻り値で `null` を返すより、空コレクション・`Optional` を使う。

## 命名

- Controller：`XxxController`
- Service：`XxxService`（実装は `XxxServiceImpl` 可）
- Repository：`XxxRepository` または `XxxMapper`
- DTO：`XxxRequest` / `XxxResponse`
- Entity：DB テーブル名と対応
- 定数：`UPPER_SNAKE_CASE`

## サイズ

- 1 メソッド 100 行以内
- 1 クラス 500 行以内
- マジックナンバー禁止（定数化）

## JUnit

- 1 メソッドにつき正常系・異常系・境界値（あれば）。
- メソッド名：`methodName_条件_期待結果`
- `@Test` の中に `if` を書かない。
- Service は Mockito で Repository をモック。

## TODO コメント

- 設計書にない事項は勝手に実装せず、`// TODO: <内容>` または `// TODO(要確認): <内容>` を残す。

---

このサマリを Claude Code のプロンプトに貼り付けて使用する。
