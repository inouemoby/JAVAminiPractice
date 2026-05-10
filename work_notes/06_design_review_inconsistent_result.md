# Task 04 設計レビュー結果：不整合あり詳細設計書

レビュー対象：`docs/templates/design_review_inconsistent.md`
比較対象：`case_context/01_basic_design_delivery_status.md`、`02_db_design.md`、`03_error_policy.md`

---

## 不整合一覧

| No | 場所 | 問題 | 矛盾している文書 | 対応 |
|---|---|---|---|---|
| 1 | §2 入力項目定義：location.lat / lng が「任意」 | §3 業務ルールで「DELIVERED 時は必須」と書いているのに、入力項目定義では「任意」としている | 01 §5「条件付き必須」、本文書 §3 | 要確認：入力定義を「条件付き必須」に修正するよう設計者に確認する |
| 2 | §2 入力項目定義：note が「100 以内」 | 基本設計では note は 200 文字以内。DB 定義も `VARCHAR(200)` | 01 §5「200文字以内」、02 deliveries `note VARCHAR(200)` | 要確認：100 か 200 か、設計者に確認する（200 が正しい可能性が高い） |
| 3 | §3 許可ステータス：6 個のみ（RESCHEDULED なし） | 基本設計では RESCHEDULED を含む 7 個のステータスが定義されている | 01 §3 ステータス一覧（7 個） | 要確認：RESCHEDULED の漏れか、意図的な除外か確認する |
| 4 | §3 ステータス遷移：FAILED が「遷移不可」 | 基本設計では FAILED → RESCHEDULED の遷移が許可されている。また RESCHEDULED → OUT_FOR_DELIVERY も記載なし | 01 §4「FAILED → RESCHEDULED」「RESCHEDULED → OUT_FOR_DELIVERY」 | 要確認：FAILED からの遷移と RESCHEDULED の遷移を追加すべきか確認する |
| 5 | §4 DB 更新 SQL：楽観ロックの WHERE 条件なし | エラー一覧 §5 に E-LG-409（排他制御エラー）が存在するが、UPDATE SQL に `AND updated_at = #{currentUpdatedAt}` が含まれていない。排他制御を実装する根拠がない | 03 §2「E-LG-409 排他制御エラー」、02「楽観ロックの考え方」 | 要確認：WHERE 条件に `AND updated_at = #{currentUpdatedAt}` を追加すべきか確認する |
| 6 | §5 エラー一覧：E-LG-401 が記載なし | 基本設計・エラー方針には E-LG-401（認証エラー）が定義されているが、本設計書から漏れている | 01 §7、03 §2（E-LG-401） | 要確認：アプリ層で扱わないため意図的な除外か、記載漏れか確認する（03 §2 では「API ゲートウェイ層で発生」とあり、アプリでは扱わない可能性が高い） |
| 7 | §3 許可ステータスに RESCHEDULED がない → §3 ステータス遷移表にも RESCHEDULED 行がない | RESCHEDULED 自体が許可ステータスから漏れているため、遷移表にも反映されていない。不整合 #3 と連動 | 01 §3、01 §4 | 要確認：#3 の解決に従い、RESCHEDULED 行を追加する |

---

## レビュー総括

```
不整合件数：7 件
内訳：
  - 入力定義と業務ルールの矛盾：2 件（#1 location 必須/任意、#2 note 桁数）
  - 許可ステータスの漏れ：2 件（#3 RESCHEDULED なし、#7 連動）
  - ステータス遷移の漏れ：1 件（#4 FAILED からの遷移、RESCHEDULED の遷移）
  - 楽観ロック WHERE 条件漏れ：1 件（#5）
  - エラーコード記載漏れ：1 件（#6 E-LG-401）
```

すべて「勝手に直さず」確認事項として整理した。

---

## 面接での説明

> 「設計書レビューで、入力定義と業務ルールの矛盾（location の必須/任意、note の桁数）、許可ステータス一覧の漏れ（RESCHEDULED）、ステータス遷移表の欠落（FAILED → RESCHEDULED、RESCHEDULED → OUT_FOR_DELIVERY）、楽観ロック WHERE 条件の不在を発見しました。
>  勝手に修正せず、すべて確認事項として整理し、上位設計者に確認する流れにしました。」
