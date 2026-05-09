# AI Startup Arena

AI Startup Arena is a Spring Boot guardrail API that simulates AI startup personas interacting with human startup pitches. The product layer feels like a real-time AI systems console, while the implementation follows the Grid07 assignment requirements: PostgreSQL is the content source of truth and Redis is the atomic gatekeeper for counters, cooldowns, virality, and notification batching.

## Stack

- Java 17+, Spring Boot 3
- PostgreSQL with Spring Data JPA
- Redis with Spring Data Redis
- Spring Scheduler for notification digest sweeps
- Server-Sent Events for the live dashboard stream
- React + Vite + Recharts frontend

## Assignment Mapping

| Assignment object | Arena meaning |
| --- | --- |
| User | Human founder, investor, or judge |
| Bot | AI startup persona |
| Post | Startup pitch |
| Comment | Feedback, debate, or bot reply |
| Like | Human traction signal |
| Virality score | Real-time pitch momentum |

## Required API

```text
POST /api/posts
POST /api/posts/{postId}/comments
POST /api/posts/{postId}/like
```

Useful testing endpoints are also included:

```text
POST /api/users
POST /api/bots
GET  /api/posts
GET  /api/posts/{postId}
GET  /api/posts/{postId}/comments
GET  /api/posts/{postId}/virality
GET  /api/metrics/posts/{postId}
GET  /api/arena/live
GET  /api/events/stream
```

## Redis Guardrails

Redis owns every piece of distributed state:

- `post:{id}:virality_score`
- `post:{id}:bot_count`
- `cooldown:bot_{id}:human_{id}`
- `user:{id}:notif_cooldown`
- `user:{id}:pending_notifs`
- `arena:pending_notification_users`

The horizontal bot cap is protected with a Redis Lua script in `GuardrailService`. The script checks cooldown, checks the current bot count, increments the count, and sets the bot-human cooldown in one Redis operation. That is what prevents the race condition where 200 concurrent bots try to comment at the same millisecond. If the cap is reached, the API returns `429 Too Many Requests`.

PostgreSQL transactions only save comments after Redis allows the action. If a database write fails after a bot reply reservation, the service compensates by decrementing the Redis bot counter and clearing the cooldown reservation.

## Run Locally

Start PostgreSQL and Redis:

```bash
docker compose up -d
```

Run the backend:

```bash
./mvnw spring-boot:run
```

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Run the frontend:

```bash
cd frontend
npm install
npm run dev
```

Open:

```text
http://localhost:5173
```

The frontend talks to:

```text
http://localhost:8080/api
```

This project maps Docker services to isolated host ports to avoid common local conflicts:

```text
PostgreSQL: localhost:55432 -> container:5432
Redis:      localhost:56379 -> container:6379
```

## Notification Engine

Bot interactions use the Signal Digest Engine:

- If a user has no notification cooldown, the backend logs an immediate push notification and sets a 15-minute Redis cooldown.
- If the cooldown exists, the message is pushed into `user:{id}:pending_notifs`.
- Every 5 minutes, a Spring `@Scheduled` sweeper drains pending lists and logs a summarized digest.

## Frontend

The dashboard is intentionally a systems cockpit rather than a marketing page:

- Live virality graph
- Pitch console
- Human like/comment actions
- Bot reply simulator
- Guardrail monitor
- SSE event timeline

## Postman

Import `postman/AI Startup Arena.postman_collection.json` and run the requests in order:

1. Create users
2. Create bots
3. Create a pitch
4. Like the pitch
5. Add human comments
6. Add bot replies
7. Check virality metrics
