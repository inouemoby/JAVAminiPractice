# Task 03：詳細設計書の TODO を補う

## 目的

TODO 付き詳細設計書（`docs/templates/detail_design_delivery_status_todo.md`）の TODO を補う。
**自分で仕様を作らないこと**が最重要。

## 使うファイル

- `docs/templates/detail_design_delivery_status_todo.md`（補う対象）
- `case_context/01_basic_design_delivery_status.md`（根拠）
- `case_context/02_db_design.md`（根拠）
- `case_context/03_error_policy.md`（根拠）
- `case_context/04_coding_rules.md`（根拠）
- `docs/examples/full_detail_design_delivery_status.md`（**詰まったときだけ** 参照）

## 作業内容

1. テンプレートの TODO を上から順に確認する。
2. 各 TODO について、`case_context/` のどの文書から情報が拾えるかを確認する。
3. 拾えるものは埋める。
4. **拾えないものは「要確認：…」と書く**。完成版を見て勝手に埋めない。
5. 全部埋まったら、自分の補った詳細設計を見直し、`case_context/` の各文書と矛盾していないか確認する。

## 重要ルール

- 根拠がある場合だけ埋める
- 根拠がない場合は「要確認」
- 自分で仕様を作らない
- どうしても完成版を見たくなったら、まず「自分はこの根拠を見つけられないからだ」と認識する

## 補うべき主な TODO（ヒント）

| TODO | 根拠の場所 |
|---|---|
| status 許可値 | `01_basic_design_delivery_status.md` §3 |
| ステータス遷移表 | `01_basic_design_delivery_status.md` §4 |
| location.lat / lng が必須となる条件 | `01_basic_design_delivery_status.md` §5 |
| エラーコードと HTTP の対応 | `03_error_policy.md` §2 |
| ログレベル | `03_error_policy.md` §5 / `04_coding_rules.md` §4 |
| 例外型の使い分け | `03_error_policy.md` §6 |
| Java クラスへの対応 | `04_coding_rules.md` §1 |

| 「要確認」になる可能性が高い TODO | 理由 |
|---|---|
| FAILED 時の note 必須有無 | どの文書にも記載なし |
| 楽観ロックの実装方式（updated_at 比較 / version カラム） | DB に version 無し、要件側の判断が必要 |

## 完了条件

- すべての TODO が埋まっている、もしくは「要確認」と明記されている
- 完成版を見ずに、`case_context/` だけを根拠に埋めた

## 面接での説明例

> 「詳細設計の不足部分を、基本設計と DB 定義、エラー方針から根拠を拾って補いました。
>  ただし、FAILED 時の note 必須有無や楽観ロックの実装方式は、設計書に根拠がなかったため、自己判断せず要確認事項として整理しました。」
