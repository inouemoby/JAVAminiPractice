# 03 エラー方針

この文書は、配送ステータス更新 API（および本案件の他機能）に共通するエラー方針です。

## 1. エラー分類の基本

| 分類 | 意味 | Java での型 |
|---|---|---|
| 業務エラー | 入力不正・業務ルール違反など、利用者の操作で発生し得るエラー | `BusinessException` |
| システムエラー | DB 接続失敗・想定外例外など、利用者の操作と無関係に発生するエラー | `SystemException` |

ポイント：
- **業務エラーは想定の範囲内**。エラーコードを返してログ出力するが、アラートは出さない。
- **システムエラーは想定外**。エラーコード E-LG-500 を返し、運用監視へアラートを出す。

## 2. HTTP ステータスとエラーコード一覧

| HTTP | コード | 条件 | 例外型 |
|---|---|---|---|
| 400 | E-LG-001 | 必須パラメータ不足、形式不正、桁数超過 | BusinessException |
| 400 | E-LG-002 | ステータス遷移不正（許可されない遷移） | BusinessException |
| 401 | E-LG-401 | 認証エラー（API ゲートウェイ層で発生） | （アプリでは扱わない） |
| 404 | E-LG-404 | deliveryId が DB に存在しない | BusinessException |
| 409 | E-LG-409 | 排他制御エラー（同時更新検出） | BusinessException |
| 500 | E-LG-500 | システムエラー（DB 障害、想定外例外） | SystemException |

## 3. エラー条件の詳細

### E-LG-001 必須パラメータ不足・形式不正

- `status`、`updatedAt` が未指定
- `deliveryId` が 12 桁でない
- `status` が許可ステータス以外
- `updatedAt` が ISO8601 形式でない
- `note` が 200 文字超過
- DELIVERED で `location.lat / lng` が未指定

### E-LG-002 ステータス遷移不正

- `01_basic_design_delivery_status.md` の遷移表に該当しない遷移
- 例：`ACCEPTED → DELIVERED`、`DELIVERED → ACCEPTED`

### E-LG-404 deliveryId 未存在

- `selectById` で 0 件

### E-LG-409 排他制御エラー

- 楽観ロック（`updated_at` 一致条件）の更新で 0 件（要確認：実装方式）

### E-LG-500 システムエラー

- DB 接続失敗
- 想定外の RuntimeException

## 4. レスポンス形式（エラー時）

```json
{
  "errorCode": "E-LG-002",
  "message": "ステータス遷移が不正です。"
}
```

## 5. ログ出力方針

| エラー種別 | ログレベル | 出力内容 |
|---|---|---|
| 業務エラー | WARN | エラーコード、deliveryId、入力サマリ |
| システムエラー | ERROR | エラーコード、deliveryId、スタックトレース |

- 個人情報（顧客名・住所）はログに出さない。
- パスワード・トークンは絶対に出さない。

## 6. BusinessException と SystemException の違い

| 観点 | BusinessException | SystemException |
|---|---|---|
| 発生原因 | 想定内（入力不正・業務違反） | 想定外（DB 障害など） |
| ログレベル | WARN | ERROR |
| 監視アラート | 出さない | 出す |
| ユーザー通知 | エラーコード（具体的） | E-LG-500（汎用） |
| Service / Controller どちらで投げるか | Service（業務判定後） | 主に Service / Repository、最終的に共通ハンドラで捕捉 |

## 7. 面接での言い方

- 「業務エラーと システムエラーを分けて扱いました」
- 「業務エラーは BusinessException として Service から投げ、Controller で共通ハンドラに渡しました」
- 「想定外のエラーは SystemException としてログレベル ERROR でアラートに連携しました」
- 「個人情報はログに出さない規約に従いました」

これくらい言えれば十分です。
