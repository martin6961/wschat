# wschat

A small study project for learning how to build a live chat with Jakarta Servlets, Jakarta WebSocket, and Tomcat.

<p align="center">
  <img src="docs/screenshots/chat-desktop.png" alt="wschat desktop interface" width="70%"> <img src="docs/screenshots/chat-mobile.png" alt="wschat narrow layout" width="25%">
</p>

## What it does

- Live messages in WebSocket rooms
- Persisted message history in H2

The UI stores the selected room and display name in `localStorage`.

## Architecture

```mermaid
flowchart LR
    UI["Browser UI<br/>HTML, CSS, JavaScript"]
    TOM["Tomcat 11"]
    HTTP["Health + Message servlets"]
    WS["ChatSocket<br/>/ws/chat/{room}"]
    SVC["ChatService"]
    REPO["JdbcMessageRepository"]
    DB[("H2")]
    CFG["AppConfig"]

    UI -->|"HTTP API"| TOM
    UI <-->|"WebSocket"| TOM
    TOM --> HTTP
    TOM --> WS
    HTTP --> SVC
    WS --> SVC
    SVC --> REPO
    REPO --> DB
    CFG -.-> TOM
```

The browser loads history over HTTP after the WebSocket connects. New messages go to `ChatSocket`, are saved by `ChatService`, and are broadcast to every session in the same room.

## Tech stack

```mermaid
flowchart TB
    subgraph Frontend
        HTML["HTML"]
        CSS["CSS"]
        JS["Vanilla JavaScript"]
    end

    subgraph Web
        SERVLET["Jakarta Servlet 6.1"]
        SOCKET["Jakarta WebSocket 2.2"]
        TOMCAT["Tomcat 11"]
    end

    subgraph Service
        CHAT["ChatService"]
        VALID["Validation"]
    end

    subgraph Persistence
        JDBC["JDBC"]
        HIKARI["HikariCP"]
        H2[("H2")]
    end

    subgraph Build
        JAVA["Java 25"]
        MAVEN["Maven"]
        JUNIT["JUnit 5"]
        DOCKER["Docker"]
    end

    HTML --> SERVLET
    CSS --> SERVLET
    JS <--> SOCKET
    SERVLET --> CHAT
    SOCKET --> CHAT
    CHAT --> VALID
    CHAT --> JDBC
    JDBC --> HIKARI
    HIKARI --> H2
    JAVA -.-> TOMCAT
    MAVEN -.-> TOMCAT
    JUNIT -.-> CHAT
    DOCKER -.-> TOMCAT
```

## Requirements

- JDK 25
- Maven wrapper included in the repository
- Docker and Docker Compose optional

## Run locally

Build and install the modules:

```powershell
.\mvnw.cmd clean install
```

Start Tomcat from the web module:

```powershell
cd wschat-web
..\mvnw.cmd tomcat:run
```

Open [http://localhost:8080/wschat/](http://localhost:8080/wschat/).

If port 8080 is busy, choose another port:

```powershell
..\mvnw.cmd tomcat:run -Dtomcat.port=8081
```

## Run with Docker

```powershell
docker compose up --build
```

Open [http://localhost:8080/wschat/](http://localhost:8080/wschat/).

The compose file stores the H2 database in the `wschat-data` volume.

## Configuration

Settings come from, in order of priority:

1. JVM system property
2. Environment variable
3. `wschat.properties`
4. Built-in default

| Property | Environment variable | Default |
| --- | --- | --- |
| `wschat.db.url` | `WSCHAT_DB_URL` | `jdbc:h2:file:./data/wschat;DB_CLOSE_ON_EXIT=FALSE` |
| `wschat.db.user` | `WSCHAT_DB_USER` | `sa` |
| `wschat.db.password` | `WSCHAT_DB_PASSWORD` | empty |
| `wschat.db.pool-size` | `WSCHAT_DB_POOL_SIZE` | `10` |
| `wschat.ws.max-pending-chars` | `WSCHAT_WS_MAX_PENDING_CHARS` | `1048576` |
| `wschat.chat.default-limit` | `WSCHAT_CHAT_DEFAULT_LIMIT` | `50` |
| `wschat.chat.max-limit` | `WSCHAT_CHAT_MAX_LIMIT` | `100` |

## HTTP API

All paths are relative to the `/wschat` context.

| Method | Path | Description |
| --- | --- | --- |
| `GET` | `/health` | Health check |
| `GET` | `/api/messages?room=general&limit=50` | Recent messages, oldest first |
| `POST` | `/api/messages` | Save a message |

Examples:

```bash
curl http://localhost:8080/wschat/health
curl "http://localhost:8080/wschat/api/messages?room=general&limit=5"
curl -X POST http://localhost:8080/wschat/api/messages \
  -H "Content-Type: application/json" \
  -d '{"room":"general","author":"Alice","text":"Hello"}'
```

`POST` returns `201 Created`. Validation failures return `400`, and unsupported content types return `415`.

## WebSocket protocol

Connect to:

```text
ws://localhost:8080/wschat/ws/chat/{room}
```

Send a message:

```json
{
  "author": "Alice",
  "text": "Hello"
}
```

The server broadcasts:

```json
{
  "id": 1,
  "room": "general",
  "author": "Alice",
  "text": "Hello",
  "sentAt": "2026-11-26T09:00:00Z"
}
```

Errors use the same socket:

```json
{
  "error": "text must not be blank"
}
```

Rooms must match `[a-z0-9-]+` and be at most 32 characters. Authors are limited to 32 characters, and messages to 2000 characters.

## Communication flow

```mermaid
sequenceDiagram
    participant A as Browser A
    participant B as Browser B
    participant C as ChatSocket
    participant H as MessageServlet
    participant S as ChatService
    participant D as H2

    A->>C: connect /ws/chat/general
    B->>C: connect /ws/chat/general
    A->>C: author=Alice, text=Hello
    C->>S: post(room, author, text)
    S->>D: INSERT message
    D-->>S: saved row
    S-->>C: ChatMessage
    C-->>A: broadcast JSON
    C-->>B: broadcast JSON
    B->>H: GET /api/messages?room=general&limit=50
    H->>S: recent(room, limit)
    S->>D: SELECT recent
    D-->>S: rows
    S-->>H: messages
    H-->>B: JSON array
```

## Project layout

```text
wschat/
|-- wschat-domain/       Message model, validation, repository port
|-- wschat-persistence/  JDBC repository, H2 schema, connection pool
|-- wschat-service/      Chat use cases and history limits
|-- wschat-web/          Servlets, WebSocket endpoint, UI, integration test
|-- http/                IntelliJ HTTP request examples
|-- docs/screenshots/    README screenshots
|-- Dockerfile
|-- compose.yaml
|-- pom.xml
|-- LICENSE
`-- README.md
```

## Git history

```mermaid
gitGraph
    commit id: "init"
    commit id: "domain"
    commit id: "persistence"
    commit id: "service"
    commit id: "json"
    commit id: "websocket"
    commit id: "config"
    commit id: "http-api"
    commit id: "ui"
    commit id: "docker"
    commit id: "integration-tests"
    commit id: "readme"
```

## Tests

Run all unit and integration tests:

```powershell
.\mvnw.cmd clean verify
```

The suite contains 81 unit tests and 6 integration tests. The integration test starts embedded Tomcat on a random port, deploys the WAR, and exercises HTTP and WebSocket flows against in-memory H2.

## Study scope

This project is intentionally small. It does not include authentication, user accounts, moderation, rate limiting, TLS termination, or production database tuning. H2 is used as a single-process file database, so the app is designed for one instance.

## License

MIT. See [LICENSE](LICENSE).
