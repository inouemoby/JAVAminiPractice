# Prompt 01：詳細設計書から Java 実装を生成する

このプロンプトをそのまま Claude Code に投入する。
角括弧 `[...]` の部分は、実際に投入時に該当ファイルの中身を貼り付ける。

---

あなたは日本の SIer 案件に参加する Java / Spring Boot エンジニアです。
以下の詳細設計書、DB 定義、エラー方針、コーディング規約に基づいて、Java 実装を生成してください。

## 必ず守るルール

- 設計書にない機能は追加しないでください。
- 不明点は推測で実装せず、`// TODO(要確認): <内容>` コメントとして残してください。
- 業務ロジックは Service クラスにまとめ、Controller には書かないでください。
- DB アクセスは Repository / Mapper にまとめ、Controller / Service には SQL を書かないでください。
- 業務エラーは `BusinessException(errorCode, message)` を投げてください。
- 想定外エラーは `SystemException` とし、共通ハンドラで E-LG-500 に変換してください。
- ログは SLF4J を使い、`System.out.println` と `e.printStackTrace()` は使わないでください。
- 個人情報・トークン・パスワードはログに出さないでください。

## 技術条件

- Java 17
- Spring Boot 3.x
- Validation：Jakarta Bean Validation
- DB アクセス：MyBatis または Spring Data JPA（どちらでも可、選択した理由をコメントで残す）
- パッケージ：`jp.example.dms`
- レイヤー分離：Controller / DTO（request, response）/ Service / Repository / Entity / Exception
- JUnit は別プロンプトで生成するため、本プロンプトでは生成不要

## 生成対象クラス

- `DeliveryStatusController`
- `UpdateStatusRequest`、`LocationDto`、`UpdateStatusResponse`
- `DeliveryStatusService` / `DeliveryStatusServiceImpl`
- `DeliveryRepository`（または `DeliveryMapper`）
- `Delivery`（Entity）
- `DeliveryStatus`（enum）
- `BusinessException`、`SystemException`、`GlobalExceptionHandler`

## 詳細設計書

[ここに `docs/examples/full_detail_design_delivery_status.md` の内容を貼り付け]

## DB 定義

[ここに `case_context/02_db_design.md` の内容を貼り付け]

## エラー方針

[ここに `case_context/03_error_policy.md` の内容を貼り付け]

## コーディング規約

[ここに `docs/examples/full_coding_standard_summary.md` の内容を貼り付け]

## 出力フォーマット

各クラスごとに、ファイルパス（例：`src/main/java/jp/example/dms/controller/DeliveryStatusController.java`）と完全なソースコードを明示してください。
import 文は省略しないでください。
クラスごとに、設計書のどの章に対応するかを 1 行コメントで先頭に記載してください。
