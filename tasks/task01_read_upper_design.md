# Task 01：上位設計を読む

## 目的

配送ステータス更新 API の上位設計、DB 定義、エラー方針、コーディング規約を読み、システムの全体像を掴む。
**この task は実装前の前提理解**。ここを飛ばすと、後続 task が機能しない。

## 使うファイル

- `case_context/00_project_overview.md`
- `case_context/01_basic_design_delivery_status.md`
- `case_context/02_db_design.md`
- `case_context/03_error_policy.md`
- `case_context/04_coding_rules.md`
- `case_context/05_workflow_explanation.md`

## 作業内容

1. `05_workflow_explanation.md` を最初に読み、全体フローを掴む。
2. `00_project_overview.md` で業務背景を理解する。
3. `01_basic_design_delivery_status.md` で API の入出力・ステータス遷移を読む。
4. `02_db_design.md` で deliveries テーブルのカラムと型を理解する。
5. `03_error_policy.md` で BusinessException と SystemException の違いを理解する。
6. `04_coding_rules.md` でレイヤー責務（Controller / Service / Repository）を理解する。

## 完了条件

以下を自分の言葉で説明できるようにする。

- このシステムが何のためにあるか（一言で）
- この API の目的（一言で）
- 各文書（00〜04）が何のためにあるか（それぞれ一言）
- BusinessException と SystemException の違い
- Controller / Service / Repository の責務分担

## 面接での説明例

> 「私は配送ステータス更新 API の案件で、まず基本設計、DB 定義、エラー方針、コーディング規約を一通り読みました。
>  業務としては、配送ドライバーの端末から配送伝票のステータスを更新する REST API です。
>  各ステータスの遷移には制約があり、DELIVERED に更新する場合は配達位置が必須、というのが業務ルールでした。
>  エラーは業務エラーとシステムエラーで分けて扱う方針です。」
