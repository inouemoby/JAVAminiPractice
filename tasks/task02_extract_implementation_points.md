# Task 02：上位設計から実装ポイントを抽出する

## 目的

上位設計と DB 定義から、Java 実装に必要な情報を抜き出してメモ化する。
これは詳細設計を補う前段の作業。**「設計書からどの情報を拾えば実装できるか」を体で覚える**ため。

## 使うファイル

- `case_context/01_basic_design_delivery_status.md`
- `case_context/02_db_design.md`
- `case_context/03_error_policy.md`
- `case_context/04_coding_rules.md`

## 作業内容

以下の表を、自分のメモ（または手元のテキスト）に作成する。

### Controller に必要な情報

| 観点 | 中身 |
|---|---|
| URL | （01 から） |
| HTTP メソッド | （01 から） |
| 受け取るパスパラメータ | |
| 受け取るリクエストボディ | |
| 返すレスポンス（正常時） | |
| 返すエラーレスポンス | |

### DTO に必要な情報

| 観点 | 中身 |
|---|---|
| Request の項目 | |
| 各項目の必須／桁数／形式 | |
| Response の項目 | |
| ネストする DTO（location） | |

### Service に必要な情報

| 観点 | 中身 |
|---|---|
| 業務ルール 1：許可ステータス | |
| 業務ルール 2：ステータス遷移表 | |
| 業務ルール 3：DELIVERED 時 location 必須 | |
| 楽観ロックの考え方 | |

### Repository / Mapper に必要な情報

| 観点 | 中身 |
|---|---|
| テーブル名 | |
| カラム一覧 | |
| 主キー | |
| selectById で何を取るか | |
| updateStatus で何を更新するか | |

### Exception に必要な情報

| 観点 | 中身 |
|---|---|
| エラーコード一覧 | |
| HTTP ステータス | |
| 業務 / システムの分類 | |
| ログレベル | |

### JUnit に必要な情報

| 観点 | 中身 |
|---|---|
| 正常系で確認すること | |
| 異常系で確認すること | |
| 境界値で確認すること | |

## 完了条件

- 上記すべての表に、設計書から拾った内容が埋まっている
- 「これだけ揃えば Controller / Service / Repository / Exception / JUnit が書ける」という確信が持てる

## 面接での説明例

> 「上位設計と DB 定義を読んで、Controller、DTO、Service、Repository、Exception、JUnit に必要な情報をそれぞれ抜き出しました。
>  Service には業務ルール（ステータス遷移表、DELIVERED 時の location 必須）を集約し、Repository は selectById と updateStatus の 2 メソッドで構成しました。」
