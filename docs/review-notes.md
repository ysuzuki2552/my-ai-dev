# コードレビュー: ToDo App（Frontend / Backend）

## 概要

全体として、**設計ドキュメントとルールに沿った素直な実装**です。DDD-lite の層分離・薄い Controller・React の責務分割は概ね良好です。ToDo 規模に対して過剰設計にはなっていません。

---

## 総評

| 観点 | 評価 | コメント |
|------|------|----------|
| 責務分離 | 良好 | Backend の4層、Frontend の api/hooks/components 分離は明確 |
| API設計 | おおむね良好 | RESTful・部分更新対応。エッジケースに弱い箇所あり |
| React肥大化 | 良好 | `App.jsx` は薄い。ロジックは `useTasks` に集約 |
| Service層責務 | 良好 | Application はオーケストレーション、Domain にルール |
| DTOの使い方 | 良好 | Request/Response/Command の境界は守られている |
| null安全性 | 要改善 | Domain の `Task.id` が nullable で NPE リスク |
| 保守性 | おおむね良好 | フロントの取得ロジック重複、テストの脆さ |
| 過剰設計 | 問題なし | 学習用 DDD-lite として妥当な複雑さ |

---

## 良い点

### Backend

- `TaskController` は HTTP 変換と委譲のみで、backend ルール「Controller を薄く」を満たしている
- `Task` 集約に `create` / `rename` / `complete` / `reopen` が集約され、Application は `applyUpdate` でオーケストレーションしている
- `TaskRepository`（Port）と `TaskRepositoryImpl`（Adapter）の分離ができている
- `Optional` + `orElseThrow` で Not Found を表現し、API には `null` を返していない
- `GlobalExceptionHandler` で 404/400 を統一している

### Frontend

- `api/tasks.js` に fetch を集約し、URL を `config.js` で定数化している
- `TaskForm` / `TaskItem` / `TaskList` の分割でコンポーネント肥大化を避けている
- `loading` / `error` の状態管理があり、react-ui スキル要件を満たしている
- Vite プロキシで CORS を開発時に回避している

---

## 改善指摘（優先度付き）

### P0（高）— 早めに直したい

#### 1. Domain `Task.id` の null 安全性

`TaskPresentationMapper.toResponse()` が `task.getId().value()` を呼ぶ。`Task.create()` 直後は `id == null` のため、`save` 前に `toResponse` を呼ぶと NPE になる。現状は `save` 後に返しているので動くが、**不変条件が型で表現されていない**。

**改善案**

- `save` 後は必ず ID があることを保証する（例: `toResponse` 前に `Objects.requireNonNull(task.getId())`）
- 未使用の `assignId` を整理する

**該当コード**

```java
// TaskPresentationMapper.java
public TaskResponse toResponse(Task task) {
    return new TaskResponse(
            task.getId().value(),  // id が null だと NPE
            task.getTitle(),
            task.isCompleted());
}
```

---

#### 2. PATCH で更新フィールドが空のときの挙動

`UpdateTaskRequest` が `{ }` や `{ "title": null, "completed": null }` の場合、`applyUpdate` は何もせず 200 を返す。意図しないクライアント呼び出しを許容する。

**改善案**

- `title` も `completed` も空なら `400 Bad Request`（「更新項目がありません」）

---

#### 3. 本番相当環境での CORS 未設定

開発は Vite プロキシ（`/api`）依存。フロントを別ホストで配信すると API が失敗する。

**改善案**

- `shared/config/WebConfig` で CORS を設定（`backend-design.md` にも記載あり）

---

### P1（中）— 次のイテレーションで対応推奨

#### 4. ApplicationService の ID 型が `Long` のまま

`updateTask(Long id, ...)` / `deleteTask(Long id)` で Primitive が Application 境界に漏れている。Domain では `TaskId` を使っている。

**改善案**

- Application 入口で `new TaskId(id)` に変換し、以降は `TaskId` で統一

---

#### 5. ドメイン例外が `IllegalArgumentException` 依存

Domain が JDK 汎用例外に依存し、Application が catch して `BusinessRuleException` に変換している。動くが層の契約が曖昧。

**改善案**

- `task.domain` に `InvalidTaskTitleException` 等を置く（lite でも1つで十分）

---

#### 6. `UpdateTaskRequest` に `@Valid` がない

POST は `@Valid` + `@NotBlank` があるが、PATCH は未検証。空文字 `title: ""` は Domain で落ちるが、API 契約として Controller 層で明示した方がよい。

**改善案**

- カスタムバリデーション（「少なくとも1フィールド」「title は blank 不可」）

---

#### 7. Frontend: 操作後の毎回フル再取得

`runMutation` → `loadTasks()` で毎回 `GET /tasks`。POST/PATCH のレスポンスボディを捨てている。

**改善案**

- 作成/更新はレスポンスで `tasks` を局所更新
- 削除のみ一覧再取得、または楽観的更新

---

#### 8. Frontend: `useTasks` の取得ロジック重複

`useEffect` 内の `init` と `loadTasks` がほぼ同一。保守時に片方だけ修正するリスクがある。

**改善案**

- 初回も `loadTasks()` を呼ぶ形に統合（ESLint 対応は設計で寄せる）

---

#### 9. Frontend: `loading` が1種類のみ

一覧取得・追加・更新・削除で同じ `loading` を使い、操作中は一覧ごと「読み込み中...」になる。一覧が消えたように見える。

**改善案**

- `isLoadingList` / `isSubmitting` に分離
- 操作中は一覧を表示したままボタンのみ無効化

---

#### 10. Frontend: 追加失敗時もフォームがクリアされる

`TaskForm` の `handleSubmit` で、API エラー時も `setTitle('')` が実行される。

**改善案**

- `onSubmit` が成功したときだけクリア（boolean 返却 or 例外再スロー）

**該当コード**

```jsx
// TaskForm.jsx
const handleSubmit = async (event) => {
  event.preventDefault()
  await onSubmit(title)
  setTitle('')  // 失敗時もクリアされる
}
```

---

#### 11. テストの脆さ・不足

- Controller テストのみ。Domain / Application の単体テストがない
- ID 取得が正規表現パース（`replaceAll`）で脆い

**改善案**

- `jsonPath("$.id")` で取得
- Domain の `TaskTest` を追加

---

### P2（低）— 余裕があれば

#### 12. `TaskPresentationMapper` が `@Component`

状態を持たない変換のみ。クラスである必然性は薄い。

**改善案**

- static メソッドの util にする、または `toResponseList` で Controller の stream を集約

---

#### 13. `CreateTaskCommand` と `CreateTaskRequest` の重複

DDD-lite としては妥当だが、現状はフィールドが同一。

**改善案**

- 現状維持でよい（境界の明示として）。将来フィールドがずれたら価値が出る

---

#### 14. Frontend に TypeScript / テストなし

API 契約（`id`, `title`, `completed`）が実行時まで保証されない。

**改善案**

- 段階的に TypeScript 化
- Vitest + MSW で API モックテスト

---

#### 15. `assignId` が未使用

`Task.assignId()` が定義されているが使用されていない。

**改善案**

- 削除するか、`save` フローで明示的に使う

---

#### 16. グローバル例外の網羅不足

`Exception` / `IllegalArgumentException` のフォールバックがない。想定外は 500 のまま。

**改善案**

- `@ExceptionHandler(Exception.class)` で `500` + ログ（本番では詳細メッセージ非露出）

---

## 観点別まとめ

### 責務分離

Backend は **Presentation → Application → Domain ← Infrastructure** が守られている。Frontend は **View（components）→ hooks → api** で妥当。軽微な漏れは「空タイトルバリデーションが hooks にある」程度（API 前の UX としては許容）。

### API設計

`GET/POST/PATCH/DELETE` は spring-api スキルと一致。部分更新（PATCH）も設計通り。**空 PATCH・CORS・本番デプロイ** が弱点。

### Reactコンポーネント肥大化

**問題なし**。`TaskList` は約40行で表示責務のみ。状態は `useTasks` に集約されており、frontend ルールを満たす。

### Service層（Application）の責務

オーケストレーション + トランザクション境界として適切。ビジネスルールは Domain にあり、backend ルールの「Service にロジックを集約」とは **DDD-lite では意図的に分離**されており、`backend-design.md` と整合。

### DTOの使い方

Request（HTTP）→ Command（Application）→ Domain、Domain → Response（HTTP）の流れは明確。Domain を API に露出していない点は良い。

### null安全性

Repository は `Optional` を使用。Domain の `Task.id` nullable と `toResponse` の組み合わせが最大のリスク。

### 保守性・過剰設計

**過剰設計ではない**。Mapper/Command/Port は ToDo より多いが、学習目的の DDD-lite として妥当。保守性のボトルネックは **フロントの重複ロジック** と **テスト不足**。

---

## 推奨アクション（優先順）

1. **P0**: PATCH 空ボディの 400 化、CORS 設定、`Task.id` の NPE ガード
2. **P1**: `loading` 分離、フォームクリア条件、取得ロジック統合、Domain 単体テスト
3. **P2**: TypeScript 化、例外フォールバック、未使用 `assignId` 整理

---

## 結論

現状のままでも学習・デモ用途としては十分動作する。本番化やチーム開発を見据えるなら **P0 → P1** の順で手を入れるのが効率的。

---

## 関連ドキュメント

- [backend-design.md](./backend-design.md)
- `.cursor/rules/backend.mdc`
- `.cursor/rules/frontend.mdc`
- `.cursor/skills/spring-api.md`
- `.cursor/skills/react-ui.md`
