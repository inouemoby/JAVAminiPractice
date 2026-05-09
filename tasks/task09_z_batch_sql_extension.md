# Task 09：Z.HW 用 バッチ／SQL 拡張ケース（Z.HW 専用）

## 目的

API ケースで体験した「設計を読む → 詳細設計を補う → 実装 → レビュー」の流れを、
**金融業向けバッチ・SQL・大量データ処理** に置き換えて説明できるようにする。

J.YH はこの task は不要。Z.HW のみが対象。

## 使うファイル

- `docs/examples/full_batch_design_balance.md`
- `docs/templates/batch_design_balance_todo.md`
- `interview/z_hw_batch_sql_answers.md`

## 作業内容

1. `full_batch_design_balance.md` を読み、夜間残高集計バッチの全体像を理解する。
2. `batch_design_balance_todo.md` の TODO を補う。
   - 入力テーブル、出力テーブル、リラン時の注意、冪等性、性能確認、SQL 実行計画、インデックス
3. SQL 実行計画とインデックスについて、自分の言葉で説明できるようにする。
4. C++ 出身として「大量データ処理を Java に応用した」というストーリーを準備する。
5. `interview/z_hw_batch_sql_answers.md` を読み、回答を声に出す。

### 押さえるべきキーワード

- 大量データ
- SQL 実行計画（EXPLAIN）
- インデックス（複合インデックス、JOIN キー）
- JOIN 戦略（hash / nested loop）
- リラン
- 冪等性（upsert）
- 後続バッチ影響
- メモリに全件展開しないストリーム処理

## 完了条件

- バッチ設計書の TODO がすべて補完されている、または「要確認」と明記されている
- 上記キーワードについて自分の言葉で説明できる
- 「API ケースとは違い、自分はバッチ・SQL の経験として話せる」状態になっている

## 面接での説明例

> 「私は金融業のバックオフィスで、夜間に残高を集計するバッチを担当しました。
>  処理時間 45 分以内の制約があり、TXN_DAILY を txn_date で絞るインデックスを効かせ、口座マスタとの JOIN は account_id 主キーで nested loop が選ばれることを EXPLAIN で確認しました。
>  リラン時に冪等になるよう upsert で実装し、後続の帳票バッチへの影響も考慮しました。
>  C++ で大量データ処理をしていた経験から、メモリに全件展開しないストリーム処理を意識しました。」
