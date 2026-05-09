# Task 06：AI 生成コードをレビューする

## 目的

Claude Code が生成したコードを、設計書・規約・テスト観点に照らしてレビューする。
**面接で「どうやって AI 生成コードを制御したか」を語る材料を作る作業**。

## 使うファイル

- `prompts/03_review_code_against_design.md`
- `docs/examples/full_detail_design_delivery_status.md`
- `case_context/04_coding_rules.md`
- task05 で生成された Java コード

## 作業内容

`prompts/03_review_code_against_design.md` を Claude Code に投入し、自分でも以下を確認する。

### レビュー観点（チェックリスト）

| No | 観点 | 確認方法 |
|---|---|---|
| 1 | DTO の項目が設計書と一致しているか | `UpdateStatusRequest` / `UpdateStatusResponse` のフィールドを設計書 §2、§6 と突合 |
| 2 | 必須チェックが Bean Validation で書かれているか | `@NotBlank` `@NotNull` `@Size` `@Pattern` の有無 |
| 3 | 条件付き必須（DELIVERED 時 location 必須）が実装されているか | Service の業務チェック、または DTO のクラスレベル制約 |
| 4 | Service に業務ルール（ステータス遷移、許可値）があるか | Service クラス内のメソッド |
| 5 | Controller に業務ロジックが混ざっていないか | Controller のメソッドがリクエスト受付・Service 呼び出し・レスポンス返却に絞られているか |
| 6 | Repository / Mapper が DB アクセスだけを担当しているか | 業務分岐（if / switch）が無いか |
| 7 | BusinessException が適切に使われているか | E-LG-001 / E-LG-002 / E-LG-404 / E-LG-409 が Service から投げられているか |
| 8 | SystemException / 共通ハンドラで E-LG-500 を返しているか | `GlobalExceptionHandler` の実装 |
| 9 | ログ出力が規約通りか | `LoggerFactory.getLogger` 使用、`System.out.println` / `e.printStackTrace()` 不使用 |
| 10 | 設計書にない機能を勝手に追加していないか | 追加メソッド・追加フィールドの有無 |
| 11 | 規約サイズ（メソッド 100 行・クラス 500 行）違反が無いか | 行数確認 |
| 12 | TODO コメントが残っているか（要確認事項） | `// TODO` / `// TODO(要確認)` の確認 |

### 結果の整理

レビュー結果を以下の形式で整理する：

| No | 観点 | 問題あり/なし | 内容 | 修正方針 |
|---|---|---|---|---|

問題ありのものは task ごとに `prompts/04_fix_code_by_review_result.md` で修正させる。

## 完了条件

- 12 観点すべてをチェックした
- 問題があれば、修正方針が書かれている
- 「AI 任せにせず、人間が品質を担保した」と言える状態になっている

## 面接での説明例

> 「AI 生成コードは、設計書との整合性、レイヤー責務の分離、業務ルールの集約、例外の使い分け、ログ出力規約、設計書にない機能の混入、の観点で人間がレビューしました。
>  問題があれば修正プロンプトで Claude Code に直させ、最終確認は必ず人間が行いました。」
