# 04 簡易コーディング規約

この文書は、本案件で守るべき最低限のコーディング規約です。
Claude Code に Java を生成させるときも、この規約を一緒に渡します。

## 1. レイヤー責務

| レイヤー | 役割 | やってはいけないこと |
|---|---|---|
| Controller | リクエスト受付・レスポンス返却・例外ハンドラ呼び出し | 業務ロジックを書かない、DB アクセスをしない |
| DTO（Request / Response） | 入力値・出力値の入れ物 | ビジネスメソッドを書かない |
| Service | 業務ロジック・業務エラー判定・トランザクション境界 | HTTP の知識を持たない、SQL を直接書かない |
| Repository / Mapper | DB アクセス（select / insert / update / delete） | 業務ロジックを書かない |
| Entity | DB の行を表現するデータクラス | DB アクセスメソッドを持たない |
| Exception | 業務例外・システム例外の型 | （特になし） |

## 2. パッケージ構成（推奨）

```
jp.example.dms
├── controller
├── dto
│   ├── request
│   └── response
├── service
├── repository    （または mapper）
├── entity
└── exception
```

## 3. 例外処理

- 業務エラーは `BusinessException(errorCode, message)` を Service から投げる。
- 想定外エラーは `SystemException` とし、共通ハンドラで E-LG-500 に変換する。
- `try-catch` で例外を握りつぶさない。最低でもログに出して再 throw する。
- `catch (Exception e)` のような広すぎる catch は避ける。

## 4. ログ出力

- ロガーは SLF4J を使う（`private static final Logger LOGGER = LoggerFactory.getLogger(...)`）。
- INFO：処理開始・終了
- WARN：業務エラー
- ERROR：システムエラー
- 個人情報・トークン・パスワードはログに出さない。
- `e.printStackTrace()` 禁止。`LOGGER.error("...", e)` を使う。

## 5. null チェック

- メソッドの引数で null が入り得る場合は、最初に `if (xxx == null) { ... }` で弾く。
- ただし、`@NotNull` などの Bean Validation で弾けるなら、そちらを優先。
- 戻り値で `null` を返すより、空のコレクション・`Optional` を使う方を推奨。

## 6. 禁止事項

- `System.out.println` 禁止（必ずロガーを使う）
- `e.printStackTrace()` 禁止
- マジックナンバー直書き禁止（定数化する）
- 1 メソッド 100 行を超えない（超えそうなら分割）
- 1 クラス 500 行を超えない

## 7. JUnit 観点

- 1 メソッドにつき、最低でも以下を作る：
  - 正常系 1 ケース
  - 異常系（必須チェック・形式チェック・業務違反）1 ケース以上
  - 境界値ケース（あれば）
- テストメソッド名は `methodName_条件_期待結果` の形を推奨（例：`updateStatus_ステータス遷移不正_BusinessExceptionが発生する`）。
- `@Test` メソッドの中に `if` 文を書かない（テストが分岐するのは避ける）。
- 期待値は具体的に書く（assert 漏れに注意）。

## 8. 命名

- Controller クラス名：`XxxController`
- Service クラス名：`XxxService`（実装は `XxxServiceImpl` を許容）
- Repository クラス名：`XxxRepository` または `XxxMapper`
- DTO クラス名：`XxxRequest` / `XxxResponse`
- Entity クラス名：DB テーブル名と対応（`Delivery` など）
- 定数：`UPPER_SNAKE_CASE`

## 9. コメント

- 自明なことは書かない。
- 「なぜそうしているか」が分からないコードにはコメントを書く。
- TODO コメントは `// TODO: <内容>` で残す。要確認事項は `// TODO(要確認): <内容>` とする。

## 10. Claude Code に渡すときのルール

- 「設計書にない機能を勝手に追加しないでください」を必ずプロンプトに入れる。
- 「不明点は TODO コメントで残してください」を必ず入れる。
- 規約が守られているかは、生成後に人間が確認する。
