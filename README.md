# SIer Java ミニケース学習リポジトリ

このリポジトリは、SIer Java 案件の面接対策として、実際の下流工程に近い流れを短時間で体験するための教材です。
目的は、設計書をゼロから作れるようになることではありません。
上位設計を読み、詳細設計の不足を補い、Claude Code で Java 実装を生成し、その結果をレビューして説明できるようになることです。

## この repo の目的

- PDF（「AI駆動型Java開発 SIer案件 事前学習資料」「SIer_Java_構成理解_面接補強版」）を読んだ後に使う実践教材です。
- PDF で学んだ「概念」を、実際の SIer 下流工程の「作業フロー」として体験させます。
- 知識暗記ではなく、設計書 → 実装 → レビュー → 面接説明 までを一通り体験します。

## 学習ゴール

この repo を終えた時点で、対象者は以下を自分の言葉で説明できる状態にします。

- SIer Java 開発は、設計書を読んでコードに落とす仕事である
- 詳細設計書は、基本設計・DB定義・エラー方針・共通規約をもとに補完する
- 仕様が不明な場合は、自己判断せず「要確認」にする
- 従来は人間が書いていた Controller / DTO / Service / Mapper / Entity / JUnit を、今回は Claude Code に生成させる
- 人間の役割は「設計理解・レビュー・修正指示」である
- 面接では「AIに丸投げ」ではなく、「設計書・規約・テスト観点に基づいてAI生成コードを制御した」と説明する

## 用語の最低限の説明（大白話）

| 用語 | 意味 |
|---|---|
| 詳細設計書 | コードを書くための具体的な設計書 |
| Entity | DB テーブルに対応する Java のデータクラス |
| DTO | API や画面から受け取る入力用クラス（出力用にも使う） |
| Service | 業務ロジックを書く場所 |
| Mapper / Repository | DB にアクセスする場所 |
| JUnit | Java の単体テスト |
| 要確認 | 仕様が足りないので上位者に確認する必要がある、という意味 |
| V字モデル | 上流（要件・基本設計）と下流（詳細設計・実装・テスト）が左右対称になる開発モデル |

## 2時間版の進め方（目安）

| 時間 | やること |
|---|---|
| 0:00〜0:15 | `case_context/05_workflow_explanation.md` で全体像を掴む |
| 0:15〜0:40 | `case_context/00〜04` を読む |
| 0:40〜1:00 | `tasks/task01〜task04` を実施（設計を読む・補う・不整合を見つける） |
| 1:00〜1:30 | `prompts/01` で Claude Code に Java を生成させ、`tasks/task06` でレビュー |
| 1:30〜1:50 | `tasks/task08` と `interview/` で面接回答を準備 |
| 1:50〜2:00 | 自分用に J.YH または Z.HW の回答を読み込む |

## J.YH と Z.HW の使い分け

このリポジトリは、**メインケース**として J.YH 寄りの「物流業向け配送管理システム：配送ステータス更新 API」を使います。
Z.HW は、追加で「金融業向け夜間残高集計バッチ」のケースを使い、API ではなく SQL・大量データ処理の経験として話せるようにします。

| 対象者 | 主軸 | 重点ファイル |
|---|---|---|
| J.YH | Java / Spring Boot / REST API。Controller / DTO / Service / Repository / JUnit | `interview/j_yh_delivery_api_answers.md` |
| Z.HW | Java / MyBatis / SQL / バッチ。Service / Mapper / SQL / 実行計画 / インデックス | `interview/z_hw_batch_sql_answers.md`、`tasks/task09_z_batch_sql_extension.md` |

## 最終的に面接で答えられるようになるべきこと

- 担当工程（V字のどこをやったか）
- 設計書の何を見たか
- Controller / Service / Repository の責務分担
- DTO と Entity の違い
- JUnit の観点
- Claude Code の使い方（設計書を渡す、規約を渡す、生成、レビュー、修正）
- AI 生成コードの品質をどう担保したか
- 設計書に不明点があった場合の対応（「要確認」として整理）

## 推奨学習順序

1. `case_context/05_workflow_explanation.md` を読む
2. `case_context/00`〜`04` を読む
3. `docs/examples/` を軽く見る（完成版の雰囲気を掴む）
4. `tasks/task01`〜`task04` を行う（設計を読む・補う・不整合を探す）
5. `prompts/01_generate_java_from_detail_design.md` を使って Claude Code に Java 構成を生成させる
6. `tasks/task06_review_generated_code.md` で生成コードをレビューする
7. `tasks/task08_prepare_interview_answer.md` と `interview/` を使って面接回答を準備する
8. J.YH は `interview/j_yh_delivery_api_answers.md` を重点的に読む
9. Z.HW は `interview/z_hw_batch_sql_answers.md` と `tasks/task09_z_batch_sql_extension.md` を重点的に読む

## ディレクトリ構成

```text
sier-java-mini-case/
├── README.md
├── case_context/   ← 業務背景・基本設計・DB定義・エラー方針・規約・作業フロー
├── docs/
│   ├── examples/   ← 完成版設計書（参考用）
│   └── templates/  ← TODO 付き設計書（自分で補う用）
├── tasks/          ← 学習タスク（task01〜task09）
├── prompts/        ← Claude Code に投げるプロンプト集
└── interview/      ← 面接回答集
```
