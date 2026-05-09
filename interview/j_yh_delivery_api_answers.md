# J.YH 用 回答集（物流業 / 配送管理 / REST API）

主軸：物流業 / 配送管理 / Java / Spring Boot / REST API / Controller / DTO / Service / Repository / JUnit / アルゴリズム最適化

---

### Q：直近の案件で何をしましたか

A：物流業向けの配送管理システムで、配送ステータス更新 API の詳細設計補完、Java 実装、単体テスト作成を担当しました。配送ドライバーの端末から呼ばれる REST API で、ステータス遷移チェックと条件付き必須項目のバリデーションが主なロジックです。

---

### Q：API の構成を説明してください

A：`PUT /api/v1/deliveries/{deliveryId}/status` という REST API で、Controller がリクエストを受け、Bean Validation で必須・形式・桁数を弾きます。Service でステータス遷移チェックと、配達完了時の位置情報必須チェックを行い、Repository で DB を楽観ロックで更新します。

---

### Q：ステータス遷移はどう実装しましたか

A：ACCEPTED → PICKED_UP → IN_TRANSIT → OUT_FOR_DELIVERY → DELIVERED または FAILED → RESCHEDULED → OUT_FOR_DELIVERY、という遷移表を Service の中で `Map<String, Set<String>>` で持ち、許可されない遷移は BusinessException(E-LG-002) を投げる形にしました。

---

### Q：条件付き必須はどう実装しましたか

A：DELIVERED に更新する場合のみ、location.lat と location.lng が必須になります。Bean Validation だけでは表現しづらいので、Service の業務チェックで判定し、不足の場合は BusinessException(E-LG-001) を投げました。

---

### Q：DB 更新で工夫した点は

A：同時更新検出のために楽観ロックを使いました。DB に version カラムが無かったため、`updated_at` を WHERE 条件に含める形で実装しました。`version` カラム追加が望ましいかは要確認事項として残しました。

---

### Q：アルゴリズム最適化の経験はありますか

A：配送ルート計算の改善で、計算量を意識した経験があります。配送先が増えるとデータ量が指数的に増えるので、必要なデータだけを取り出す DB クエリ設計と、Service 内で展開せずストリーム処理する方針にしました。

---

### Q：JUnit はどう書きましたか

A：Controller のテストは `@WebMvcTest` で MockMvc を使い、Service のテストは Mockito で Repository をモックしました。テストケースは UT 仕様書の正常系、必須チェック、ステータス遷移、条件付き必須、存在チェック、境界値（note 200 / 201 文字）をカバーしました。

---

### Q：Claude Code をどう使いましたか

A：詳細設計書、DB 定義、エラー方針、コーディング規約を Claude Code に渡して、Controller、DTO、Service、Repository、Entity、Exception を生成させました。プロンプトには「設計書にない機能を追加しない」「不明点は TODO で残す」を必ず入れ、生成後は設計書とレビューしました。

---

### Q：レビューで何を見ましたか

A：DTO の項目漏れ、必須チェックの抜け、業務ロジックが Controller に混ざっていないか、Service にステータス遷移のロジックが集約されているか、BusinessException が正しく投げられているか、設計書にない機能が追加されていないか、を見ました。

---

### Q：苦労した点は

A：DELIVERED 時の位置情報必須を、Bean Validation のクラスレベル制約で書くか Service で書くかの判断です。最終的には、Bean Validation だけでは他のステータスとの依存関係を表現しづらかったため、Service で業務チェックする方針にしました。判断の根拠は詳細設計書のチェック仕様の順序に基づいています。

---

### Q：物流業ならではの考慮点は

A：配送ドライバーの端末からのリクエストは、電波が悪い場所からの再送が起きやすい点です。同じステータスへの 2 度目の更新が来ても破壊的にならないよう、楽観ロックと業務エラーの返却で吸収する方針にしました。
