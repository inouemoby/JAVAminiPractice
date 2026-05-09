# 02 DB 設計

この文書は、配送ステータス更新 API が読み書きする DB テーブルの定義です。

## なぜ DB 設計を見るのか（初心者向け）

- DB 設計を見る理由は、Entity と Mapper / Repository を作るためです。
- **Entity** は DB の 1 行を Java のオブジェクトとして扱うためのものです。
- **Mapper / Repository** は DB から取得・更新するためのものです。
- 詳細設計だけ見ても「どのカラムを更新するか」が分からないので、DB 設計と一緒に読みます。

## deliveries テーブル

配送伝票テーブル。1 件の配送伝票が 1 行に対応する。

| カラム名 | 型 | NULL | 説明 |
|---|---|---|---|
| delivery_id | varchar(12) | NOT NULL | 配送伝票 ID。主キー |
| status | varchar(20) | NOT NULL | 配送ステータス |
| updated_at | timestamp | NOT NULL | 最終更新日時 |
| location_lat | decimal(10,6) | NULL | 配達緯度（DELIVERED 時に値あり） |
| location_lng | decimal(10,6) | NULL | 配達経度（DELIVERED 時に値あり） |
| note | varchar(200) | NULL | 備考 |

主キー：`delivery_id`

インデックス：
- 主キーのみ（本機能のスコープでは追加インデックス不要）

## DDL（参考）

```sql
CREATE TABLE deliveries (
    delivery_id   VARCHAR(12)    NOT NULL,
    status        VARCHAR(20)    NOT NULL,
    updated_at    TIMESTAMP      NOT NULL,
    location_lat  DECIMAL(10, 6) NULL,
    location_lng  DECIMAL(10, 6) NULL,
    note          VARCHAR(200)   NULL,
    PRIMARY KEY (delivery_id)
);
```

## 初期データ（テスト用）

| delivery_id | status | updated_at | location_lat | location_lng | note |
|---|---|---|---|---|---|
| 100000000001 | ACCEPTED | 2026-05-09 09:00:00 | NULL | NULL | NULL |
| 100000000002 | OUT_FOR_DELIVERY | 2026-05-09 10:00:00 | NULL | NULL | NULL |
| 100000000003 | DELIVERED | 2026-05-09 11:00:00 | 35.681236 | 139.767125 | 配達完了 |

## Java Entity との対応

```java
public class Delivery {
    private String deliveryId;       // delivery_id
    private String status;           // status
    private LocalDateTime updatedAt; // updated_at
    private BigDecimal locationLat;  // location_lat
    private BigDecimal locationLng;  // location_lng
    private String note;             // note
    // getter / setter
}
```

- DB のカラム名はスネークケース、Java のフィールド名はキャメルケース
- Mapper（MyBatis 想定）または JPA の `@Column` で対応付ける

## Mapper / Repository でやること

| 操作 | 内容 | 利用シーン |
|---|---|---|
| selectById | delivery_id で 1 件取得 | 更新前の存在確認・現ステータス取得 |
| updateStatus | status / updated_at / location_lat / location_lng / note を更新 | API のメイン更新処理 |

## 楽観ロックの考え方（要確認）

- 同時更新検出（409 E-LG-409）をどう実装するかは、詳細設計の TODO とする。
- 案 A：`updated_at` を WHERE 条件に含める
- 案 B：`version` カラムを追加する
- DB 設計に `version` カラムが無いため、現状は案 A しか選べない。
- 案 B を採用するなら DB 変更が必要になるため「要確認」。

## なぜこの DB 設計を読むことが面接で大事か

- 面接官は「Entity と Mapper の意味を分かっているか」を見ます。
- DB 設計を読み、Entity に落とし、Mapper でアクセスする、という流れを説明できれば十分です。
- 「DB 設計を渡されて、Entity と Mapper を作りました」と言える状態を目指します。
