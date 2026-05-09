# 不整合あり 詳細設計書（レビュー演習用）

この文書は **わざと不整合を仕込んだ** 詳細設計書です。
対象者は、この文書と `case_context/` の各文書を読み比べ、矛盾を見つけ出す演習を行います。

---

## 1. 処理概要

配送伝票 ID を指定して、配送ステータスを更新する。

## 2. 入力項目定義

| 項目 | 必須 | 型 | 桁数 |
|---|---|---|---|
| deliveryId | 必須 | String | 12 桁 |
| status | 必須 | String | 20 以内 |
| updatedAt | 必須 | String | ISO8601 |
| location.lat | 任意 | BigDecimal | decimal(10,6) |
| location.lng | 任意 | BigDecimal | decimal(10,6) |
| note | 任意 | String | **100 以内** |

## 3. 業務ルール

### 許可ステータス

```
ACCEPTED
PICKED_UP
IN_TRANSIT
OUT_FOR_DELIVERY
DELIVERED
FAILED
```

### ステータス遷移

| 現ステータス | 許可される遷移先 |
|---|---|
| ACCEPTED | PICKED_UP |
| PICKED_UP | IN_TRANSIT |
| IN_TRANSIT | OUT_FOR_DELIVERY |
| OUT_FOR_DELIVERY | DELIVERED, FAILED |
| FAILED | （遷移不可） |

### DELIVERED 時のルール

DELIVERED に更新する場合、location.lat / location.lng は **必須**。

## 4. DB 更新仕様

```sql
UPDATE deliveries
SET status = #{status},
    updated_at = #{updatedAt},
    location_lat = #{locationLat},
    location_lng = #{locationLng},
    note = #{note}
WHERE delivery_id = #{deliveryId};
```

## 5. エラー一覧

| HTTP | コード | 条件 |
|---|---|---|
| 400 | E-LG-001 | 必須不足、形式不正 |
| 400 | E-LG-002 | ステータス遷移不正 |
| 404 | E-LG-404 | deliveryId 未存在 |
| 409 | E-LG-409 | 排他制御エラー |
| 500 | E-LG-500 | システムエラー |

## 6. 例外処理

業務エラーは BusinessException、システムエラーは SystemException で扱う。

## 7. レスポンス（正常時）

```json
{
  "deliveryId": "100000000001",
  "status": "DELIVERED",
  "updatedAt": "2026-05-09T14:30:00+09:00"
}
```

---

## レビュー観点（対象者がやること）

この設計書には、`case_context/` の各文書と **矛盾している点が複数** あります。
以下の観点で読み比べ、矛盾点を「確認事項リスト」として整理してください。

1. 入力項目定義の **必須** 設定は、業務ルールと整合しているか
2. 入力項目定義の **桁数** は、DB 定義および基本設計と整合しているか
3. **許可ステータス一覧** は、基本設計の一覧と一致しているか（漏れている値はないか）
4. **ステータス遷移表** は、基本設計と一致しているか（漏れている遷移はないか）
5. **エラー一覧** に列挙されたコードについて、すべて発生条件と検出箇所が説明されているか（説明の無いコードはあるか）
6. DB 更新仕様の SQL に、排他制御（楽観ロック）の WHERE 条件が含まれているか

## 出力

対象者は、見つけた不整合を以下の形式で整理してください（勝手に直さない）。

| No | 場所 | 問題 | 矛盾している文書 | 対応 |
|---|---|---|---|---|
| 1 | 例：入力項目定義 location.lat が任意 | 業務ルールでは DELIVERED 時必須と書いているのに、入力定義は任意と書いている | `case_context/01_basic_design_delivery_status.md`、本文書 §3 | 要確認：必須/任意の正しい定義を業務側に確認する |
| 2 | （以下、対象者が記入） | | | |

## 面接での説明

「設計書レビューでは、入力定義と業務ルールの矛盾、ステータス一覧の漏れ、エラーコードの説明不足を指摘し、勝手に直さずに確認事項として整理しました。」
このように言えれば十分です。
