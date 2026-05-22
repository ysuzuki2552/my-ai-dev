# ToDo アプリ バックエンド設計（DDD-lite）

## 概要

Spring Boot 3 + Java 17 を用いた ToDo アプリのバックエンド構成。
DDD-lite（軽量ドメイン駆動設計）に基づき、機能単位のパッケージ分割と4層アーキテクチャを採用する。

| 項目 | 内容 |
|------|------|
| ベースパッケージ | `com.example.backend` |
| フレームワーク | Spring Boot 3.5.x |
| 言語 | Java 17 |
| DB | H2（開発・テスト） |
| API プレフィックス | `/tasks` |

---

## 設計方針（DDD-lite）

### 採用するもの

| 項目 | 説明 |
|------|------|
| 機能単位のパッケージ | `task` = 1 Bounded Context |
| 4層構成 | Domain / Application / Infrastructure / Presentation |
| Aggregate Root | `Task` 集約 |
| Repository Port | ドメイン側インターフェース + インフラ Adapter |
| Application Service | ユースケースのオーケストレーション |
| 横断関心の共有 | `shared` パッケージ（例外・設定） |

### 意図的に省略するもの

| 項目 | 理由 |
|------|------|
| マルチモジュール Gradle 分割 | ToDo 規模では過剰 |
| Event Sourcing / ドメインイベント基盤 | 複雑性に見合わない |
| 複雑な Value Object 階層 | `TaskId` 程度に留める |
| CQRS 完全分離 | 読み書きの分離は不要 |
| 複数 Bounded Context | 現時点は `task` のみ |

### 依存の向き

内側（Domain）へだけ依存する。外側の層は内側を参照してよいが、逆は禁止。

```
Presentation → Application → Domain ← Infrastructure（Port 実装）
```

```mermaid
flowchart TB
  subgraph presentation [presentation]
    Controller
    RequestDTO
  end
  subgraph application [application]
    AppService
    Command
  end
  subgraph domain [domain]
    Task
    TaskRepositoryPort
  end
  subgraph infrastructure [infrastructure]
    JpaEntity
    RepositoryImpl
  end

  Controller --> AppService
  AppService --> Task
  AppService --> TaskRepositoryPort
  RepositoryImpl -.implements.-> TaskRepositoryPort
  RepositoryImpl --> JpaEntity
```

---

## パッケージ構成

```
backend/src/main/java/com/example/backend/
├── BackendApplication.java
│
├── task/                              # Bounded Context: タスク管理
│   ├── domain/                        # 純粋 Java（Spring/JPA 非依存）
│   │   ├── model/
│   │   │   ├── Task.java              # Aggregate Root
│   │   │   └── TaskId.java            # Value Object
│   │   └── repository/
│   │       └── TaskRepository.java    # Port（インターフェース）
│   │
│   ├── application/                   # ユースケース層
│   │   ├── TaskApplicationService.java
│   │   ├── command/
│   │   │   ├── CreateTaskCommand.java
│   │   │   └── UpdateTaskCommand.java
│   │   └── query/
│   │       └── TaskDto.java           # アプリ内返却用（任意）
│   │
│   ├── infrastructure/                # Port の実装
│   │   └── persistence/
│   │       ├── TaskJpaEntity.java
│   │       ├── TaskSpringDataRepository.java
│   │       ├── TaskRepositoryImpl.java
│   │       └── TaskPersistenceMapper.java
│   │
│   └── presentation/                  # HTTP 境界
│       ├── TaskController.java
│       ├── dto/
│       │   ├── TaskResponse.java
│       │   ├── CreateTaskRequest.java
│       │   └── UpdateTaskRequest.java
│       └── TaskPresentationMapper.java
│
└── shared/                            # 横断関心
    ├── exception/
    │   ├── NotFoundException.java
    │   ├── BusinessRuleException.java
    │   └── GlobalExceptionHandler.java
    └── config/
        └── WebConfig.java             # CORS 等（必要時）
```

### テスト用パッケージ（対称構成）

```
backend/src/test/java/com/example/backend/
├── task/
│   ├── domain/model/TaskTest.java
│   ├── application/TaskApplicationServiceTest.java
│   └── presentation/TaskControllerTest.java   # @WebMvcTest
└── BackendApplicationTests.java               # 起動スモーク
```

---

## 各層の責務

### 1. Domain（`task.domain`）

| クラス | 責務 |
|--------|------|
| `Task` | 集約ルート。タイトル妥当性、`complete()` / `reopen()` など不変条件を担保 |
| `TaskId` | 識別子 Value Object。`null` 禁止・等価性を型で表現 |
| `TaskRepository` | Port。`save`, `findById`, `findAll`, `delete` などドメイン語彙のみ |

**集約の境界**

- 1 集約 = `Task` のみ（子エンティティ・別集約なし）
- 外部からの変更は `Task` のメソッド経由のみ

**ドメインモデル（概念）**

```java
public class Task {
    private TaskId id;
    private String title;
    private boolean completed;

    public static Task create(String title) { ... }
    public void rename(String title) { ... }
    public void complete() { ... }
    public void reopen() { ... }
}
```

**制約**

- Spring / JPA アノテーションを付けない
- 他層への依存を持たない

---

### 2. Application（`task.application`）

| クラス | 責務 |
|--------|------|
| `TaskApplicationService` | ユースケースのオーケストレーション。`@Transactional` 境界 |
| `CreateTaskCommand` | タスク作成の入力意図 |
| `UpdateTaskCommand` | タスク更新の入力意図（部分更新対応） |

**backend ルールとの対応**

| 従来 | DDD-lite |
|------|----------|
| Service にビジネスロジックを集約 | ルールは Domain、Application は流れのみ |
| null 返却 | `Optional` または例外で表現 |

---

### 3. Infrastructure（`task.infrastructure`）

| クラス | 責務 |
|--------|------|
| `TaskJpaEntity` | DB マッピング専用（`@Entity`） |
| `TaskSpringDataRepository` | `JpaRepository<TaskJpaEntity, Long>` |
| `TaskRepositoryImpl` | `TaskRepository` Port の Adapter |
| `TaskPersistenceMapper` | Entity ↔ Domain 変換 |

**Repository ルール**

- Spring Data JPA はインフラ内部のみで参照
- Domain は `TaskRepository`（Port）のみを知る

---

### 4. Presentation（`task.presentation`）

| クラス | 責務 |
|--------|------|
| `TaskController` | HTTP 変換のみ。薄く保つ |
| `CreateTaskRequest` / `UpdateTaskRequest` | リクエスト DTO |
| `TaskResponse` | レスポンス DTO |
| `TaskPresentationMapper` | DTO ↔ Command / Response 変換 |

**制約**

- ドメインモデルを API レスポンスに直接露出しない
- ビジネスロジックを持たない

---

## REST API 設計

| Method | Path | Application メソッド | Domain 操作 |
|--------|------|----------------------|-------------|
| `GET` | `/tasks` | `listTasks()` | `findAll` |
| `POST` | `/tasks` | `createTask(cmd)` | `Task.create` → `save` |
| `PATCH` | `/tasks/{id}` | `updateTask(id, cmd)` | `rename` / `complete` / `reopen` |
| `DELETE` | `/tasks/{id}` | `deleteTask(id)` | `delete` |

### リクエスト / レスポンス

**POST `/tasks`**

```json
// Request
{ "title": "買い物" }

// Response 201
{ "id": 1, "title": "買い物", "completed": false }
```

**PATCH `/tasks/{id}`**（部分更新）

```json
// Request（いずれか、または両方）
{ "title": "買い物リスト" }
{ "completed": true }

// Response 200
{ "id": 1, "title": "買い物リスト", "completed": true }
```

- 未指定フィールドは変更しない

**GET `/tasks`**

```json
// Response 200
[
  { "id": 1, "title": "買い物", "completed": false }
]
```

**DELETE `/tasks/{id}`**

- Response: `204 No Content`

---

## 例外・横断関心（`shared`）

| 例外 | HTTP ステータス | 用途 |
|------|-----------------|------|
| `NotFoundException` | 404 | 存在しない `id` |
| `BusinessRuleException` | 400 | 空タイトル等のドメインルール違反 |
| `MethodArgumentNotValidException` | 400 | Bean Validation（リクエスト DTO） |

`GlobalExceptionHandler`（`@ControllerAdvice`）で統一的にハンドリングする。

---

## Gradle 依存

### 現状（`build.gradle`）

```gradle
implementation 'org.springframework.boot:spring-boot-starter-web'
implementation 'org.springframework.boot:spring-boot-starter-data-jpa'
runtimeOnly 'com.h2database:h2'
compileOnly 'org.projectlombok:lombok'
```

### 追加推奨

```gradle
implementation 'org.springframework.boot:spring-boot-starter-validation'
```

- リクエスト DTO の `@NotBlank` 等に使用

---

## クラス一覧（実装チェックリスト）

| パッケージ | ファイル |
|------------|----------|
| `task.domain.model` | `Task`, `TaskId` |
| `task.domain.repository` | `TaskRepository` |
| `task.application` | `TaskApplicationService` |
| `task.application.command` | `CreateTaskCommand`, `UpdateTaskCommand` |
| `task.infrastructure.persistence` | `TaskJpaEntity`, `TaskSpringDataRepository`, `TaskRepositoryImpl`, `TaskPersistenceMapper` |
| `task.presentation` | `TaskController`, `TaskPresentationMapper` |
| `task.presentation.dto` | `TaskResponse`, `CreateTaskRequest`, `UpdateTaskRequest` |
| `shared.exception` | `NotFoundException`, `BusinessRuleException`, `GlobalExceptionHandler` |

---

## 命名・規約

| ルール | 内容 |
|--------|------|
| Controller | 薄く保つ。DTO → Command 変換後、ApplicationService へ委譲 |
| null | Domain / Application では `Optional` または例外。API は常に JSON ボディ |
| Repository 名 | Port = `TaskRepository`、Adapter = `TaskRepositoryImpl`、Spring Data = `TaskSpringDataRepository` |
| 将来の拡張 | 認証等が必要になったら `user/` を sibling BC として追加。`shared` は最小限に保つ |

---

## 実装順序

1. `domain` — `Task`, `TaskId`, `TaskRepository`
2. `infrastructure` — JPA Entity + Adapter
3. `application` — `TaskApplicationService`
4. `presentation` + `shared.exception`
5. 結合テスト（H2 in-memory）

---

## 関連ドキュメント

- `.cursor/rules/backend.mdc` — バックエンド実装ルール
- `.cursor/skills/spring-api.md` — API エンドポイント定義
- `.cursor/agents/backend-dev.md` — 実装担当エージェント
