# Prompt 03：AI 生成コードを設計書に照らしてレビューする

---

あなたは日本の SIer 案件のシニア Java エンジニアです。
以下の Java コードを、詳細設計書、エラー方針、コーディング規約に照らしてレビューしてください。

## レビュー観点（優先順）

1. DTO の項目（必須・型・桁数）が設計書と一致しているか
2. Bean Validation で必須・形式・桁数チェックが書かれているか
3. 条件付き必須（DELIVERED 時 location 必須）が実装されているか
4. Service に業務ルール（ステータス遷移、許可値、location 必須）が集約されているか
5. Controller に業務ロジックが混入していないか
6. Repository / Mapper が DB アクセスのみを担当しているか
7. BusinessException が E-LG-001 / E-LG-002 / E-LG-404 / E-LG-409 に対応して投げられているか
8. 想定外例外が SystemException として共通ハンドラで E-LG-500 に変換されているか
9. ログが SLF4J で出力され、`System.out.println` / `e.printStackTrace()` が無いか
10. 個人情報・トークンがログに出ていないか
11. 設計書にない機能（メソッド・フィールド）が勝手に追加されていないか
12. 1 メソッド 100 行 / 1 クラス 500 行 を超えていないか
13. TODO コメント（特に「要確認」）の妥当性

## 出力フォーマット

| No | 観点 | 問題あり/なし | 該当ファイル：行番号 | 内容 | 修正方針 |
|---|---|---|---|---|---|

最後に、総合判定（「マージ可」「修正後再レビュー」）と、最も重要な指摘 3 つを簡潔にまとめてください。

## 詳細設計書

[ここに `docs/examples/full_detail_design_delivery_status.md` の内容を貼り付け]

## エラー方針

[ここに `case_context/03_error_policy.md` の内容を貼り付け]

## コーディング規約

[ここに `docs/examples/full_coding_standard_summary.md` の内容を貼り付け]

## レビュー対象 Java コード

[ここに task05 で生成した全クラスを貼り付け]
