# TODO 付き 詳細設計書：配送ステータス更新 API

この文書は、対象者に **TODO 部分を補ってもらう** ための詳細設計書テンプレート。
全空欄ではなく半分以上は埋めてある。上位設計・DB 定義・エラー方針を読めば埋められる TODO と、根拠が無いため「要確認」と書くべき TODO の両方を含む。

---

## 1. 処理概要

1. リクエストを受け取り、必須・形式・桁数を Bean Validation でチェック
2. 業務ルールチェック（ステータス遷移、DELIVERED 時 location 必須）を Service で実施
3. 【TODO：DB から現在の配送情報を取得する処理を書く。使う Repository メソッドも書く】
4. 【TODO：ステータス遷移チェックの内容を書く。不正時のエラーコードも書く】
5. DB を更新（楽観ロックで 0 件なら排他エラー）
6. 正常レスポンスを返却

## 2. 入力項目定義

| 項目 | 必須 | 型 | 桁数 | Bean Validation |
|---|---|---|---|---|
| deliveryId | 必須 | String | 12 桁 | `@NotBlank` `@Size(min=12,max=12)` 【TODO：英数字のみに絞るアノテーションを書く】 |
| status | 必須 | String | 20 以内 | 【TODO：必須・桁数のアノテーションを書く】 |
| updatedAt | 必須 | String | - | `@NotBlank`、ISO8601 のパース可否を Service で確認 |
| location | 条件付き必須 | Object | - | `@Valid` |
| location.lat | 条件付き必須 | BigDecimal | decimal(10,6) | 【TODO：DELIVERED の場合に必須となる条件を書く】 |
| location.lng | 条件付き必須 | BigDecimal | decimal(10,6) | 【TODO：DELIVERED の場合に必須となる条件を書く】 |
| note | 任意 | String | 200 以内 | `@Size(max=200)` |

## 3. チェック仕様

| 順序 | 観点 | エラー |
|---|---|---|
| 1 | 必須・形式・桁数 | E-LG-001 |
| 2 | 【TODO：status の許可値を書く（一覧で）】 | E-LG-001 |
| 3 | 【TODO：DELIVERED の場合に location.lat / lng が必須になることを書く】 | E-LG-001 |
| 4 | deliveryId が DB に存在 | 【TODO：このエラーは 400 / 404 / 409 のどれか判断する】 |
| 5 | ステータス遷移チェック | 【TODO：このエラーは 400 / 404 / 409 のどれか判断する】 |
| 6 | DB 更新（楽観ロック） | 【TODO：このエラーは 400 / 404 / 409 のどれか判断する】 |

## 4. 業務ルール

### 許可ステータス

【TODO：許可ステータス一覧を書く（基本設計参照）】

### ステータス遷移表

| 現ステータス | 許可される遷移先 |
|---|---|
| ACCEPTED | PICKED_UP |
| PICKED_UP | IN_TRANSIT |
| IN_TRANSIT | OUT_FOR_DELIVERY |
| OUT_FOR_DELIVERY | 【TODO：基本設計を参照して書く】 |
| DELIVERED | 【TODO：DELIVERED から遷移可能か。可能ならどこへか】 |
| FAILED | 【TODO：基本設計を参照して書く】 |
| RESCHEDULED | 【TODO：基本設計を参照して書く】 |

### DELIVERED 時の location 必須

- 【TODO：DELIVERED にする場合、location が必須となる理由と緯度経度の有効範囲を書く】

### FAILED 時の note の扱い

- 【TODO：FAILED の場合 note が必須かどうか判断する。根拠がなければ「要確認」と書く】

## 5. DB 更新仕様

### 取得（楽観ロックの前提）

```sql
SELECT delivery_id, status, updated_at, location_lat, location_lng, note
FROM deliveries
WHERE delivery_id = #{deliveryId};
```

### 更新

```sql
UPDATE deliveries
SET status = #{status},
    updated_at = #{updatedAt},
    location_lat = #{locationLat},
    location_lng = #{locationLng},
    note = #{note}
WHERE delivery_id = #{deliveryId}
  【TODO：楽観ロックの WHERE 条件を書く。version カラムは無いので、何を比較するか考える】;
```

更新件数が 0 なら 【TODO：排他制御エラー（エラーコード）を書く】。

## 6. 例外処理

| 検出箇所 | 例外型 | エラーコード |
|---|---|---|
| Bean Validation 失敗 | 共通ハンドラで 【TODO：何の例外型に変換するか書く】 | E-LG-001 |
| 業務ルール違反 | BusinessException | 【TODO：適切なコードを書く】 |
| deliveryId 未存在 | BusinessException | 【TODO：適切なコードを書く】 |
| 更新 0 件 | BusinessException | 【TODO：適切なコードを書く】 |
| 想定外例外 | 【TODO：例外型を書く】 | 【TODO：エラーコードを書く】 |

## 7. ログ出力

| タイミング | レベル | 内容 |
|---|---|---|
| 処理開始 | 【TODO：ログレベルを書く】 | API 名、deliveryId、status |
| 処理終了（正常） | INFO | API 名、deliveryId、処理時間 |
| 業務エラー | 【TODO：ログレベルを書く】 | エラーコード、deliveryId、入力サマリ（個人情報除く） |
| システムエラー | 【TODO：ログレベルを書く】 | エラーコード、deliveryId、スタックトレース |

## 8. Java 実装への対応表

| 詳細設計の項目 | Java の場所 |
|---|---|
| 入力項目定義 | 【TODO：どのクラスに対応するか書く】 |
| チェック仕様 1〜3 | 【TODO：どのクラスに書くか書く】 |
| 存在チェック | 【TODO：どのクラスに書くか書く】 |
| 遷移チェック | 【TODO：どのクラスに書くか書く】 |
| DB 更新仕様 | 【TODO：どのクラスに書くか書く】 |
| 例外処理 | 【TODO：どのクラスに書くか書く】 |
| レスポンス | 【TODO：どのクラスに対応するか書く】 |
| ログ出力 | 【TODO：どのクラスに書くか書く】 |

---

## 補い方の指針

- 上位設計・DB 定義・エラー方針・規約に **書いてあること** は埋める。
- どこにも書いていないこと（例：FAILED 時の note 必須有無、`version` カラム追加の可否）は **「要確認」** と明記する。
- 自分で勝手に決めない。
