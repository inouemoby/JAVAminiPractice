# Task 05：Claude Code で Java 実装を生成する

## 目的

詳細設計書をもとに Claude Code で Java 実装を生成する。
**この task の主目的は、生成される Java の構成（Controller / DTO / Service / Repository / Entity / Exception）を理解すること**。
実際にビルド・実行できる環境を構築するのは任意。

## 使うファイル

- `docs/examples/full_detail_design_delivery_status.md`（または task03 で補ったテンプレート）
- `case_context/02_db_design.md`
- `case_context/03_error_policy.md`
- `docs/examples/full_coding_standard_summary.md`
- `prompts/01_generate_java_from_detail_design.md`（投入する prompt）

## 作業内容

1. `prompts/01_generate_java_from_detail_design.md` を開く。
2. プロンプトの「設計書」「DB 定義」「エラー方針」「コーディング規約」セクションに、上記ファイルの内容を貼り付ける。
3. Claude Code に投入する。
4. 生成された Java コードを確認する。
5. 以下の観点で構成を理解する：
   - Controller がどこで Bean Validation を使っているか
   - Service にどの業務ルールが集約されているか
   - Repository / Mapper がどうなっているか
   - DTO（Request / Response）の項目が設計書と一致しているか
   - BusinessException / SystemException がどう使い分けられているか
   - 設計書にない機能が勝手に追加されていないか

## 生成対象（最低限）

- `DeliveryStatusController`
- `UpdateStatusRequest`（DTO）
- `LocationDto`（ネスト DTO）
- `UpdateStatusResponse`（DTO）
- `DeliveryStatusService` / `DeliveryStatusServiceImpl`
- `DeliveryRepository` / `DeliveryRepositoryImpl`（または `DeliveryMapper`）
- `Delivery`（Entity）
- `DeliveryStatus`（enum）
- `BusinessException`
- `SystemException`
- `GlobalExceptionHandler`

## 完了条件

- 上記クラスが生成されている
- 各クラスがどのレイヤーに属し、何を担当しているか説明できる
- 設計書と生成コードを突き合わせ、ズレを 1 件以上指摘できる（無ければ task06 でやる）

## 面接での説明例

> 「詳細設計書、DB 定義、エラー方針、コーディング規約を Claude Code に渡し、Controller、DTO、Service、Repository、Entity、Exception を生成させました。
>  プロンプトには『設計書にない機能を追加しない』『不明点は TODO で残す』を明記し、生成後は人間が設計書と突き合わせる前提で進めました。」
