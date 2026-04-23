# Core API & Guardrails — Grid07 Backend Assignment

## Tech Stack
- Java 17, Spring Boot 3.5.13
- PostgreSQL 15 (via Docker)
- Redis 7 (via Docker)
- Spring Data JPA, Spring Data Redis (Lettuce)
- Lombok, Bean Validation

## How to Run

### Prerequisites
- Docker Desktop installed and running
- Java 17+
- Maven

### Steps
1. Clone the repository
2. Start infrastructure:
```bash
   docker compose up -d
```
3. Run the application:
```bash
   ./mvnw spring-boot:run
```
4. App starts on `http://localhost:8080`

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/posts | Create a new post |
| POST | /api/posts/{postId}/comments | Add a comment to a post |
| POST | /api/posts/{postId}/like | Like a post |

## Architecture Overview

### Redis as Gatekeeper, PostgreSQL as Source of Truth
All guardrail checks happen in Redis **before** any database write is attempted.
If Redis rejects the request, the database is never touched.
This ensures data integrity and high performance under concurrent load.

### Phase 2: Redis Virality Engine
Each interaction increments a Redis key (`post:{id}:virality_score`) atomically:
- Bot reply → +1 point
- Human like → +20 points  
- Human comment → +50 points

### Phase 2: Atomic Locks — How Thread Safety is Guaranteed

#### Horizontal Cap (Max 100 bot replies per post)
The naive approach of GET → check → INCR is **not thread-safe**.
Under 200 concurrent requests, multiple threads can read the same value
simultaneously and all pass the check, resulting in more than 100 bot replies.

**Solution: Redis Lua Script**

```lua
local current = redis.call('GET', KEYS[1])
if current == false then current = 0 else current = tonumber(current) end
if current >= tonumber(ARGV[1]) then return -1 end
return redis.call('INCR', KEYS[1])
```

Redis executes Lua scripts atomically — no other command can run between
lines of the script. This makes the check-and-increment a single indivisible
operation. Under 200 concurrent requests, Redis processes them one at a time
at the scripting level, guaranteeing the counter stops at exactly 100.

#### Vertical Cap (Max depth 20)
Checked directly from the request payload before any Redis or DB operation.
If `depthLevel > 20`, the request is rejected immediately with 429.

#### Cooldown Cap (Bot cannot interact with same user twice in 10 minutes)
A Redis key `cooldown:bot_{id}:human_{id}` is set with TTL of 600 seconds
on first interaction. Subsequent requests check `EXISTS` on this key.
Redis TTL handles expiry automatically — no cleanup job needed.

### Phase 3: Notification Engine
- First bot interaction with a user → immediate notification logged, 
  15-minute cooldown key set in Redis
- Subsequent interactions during cooldown → message pushed to Redis List
  `user:{id}:pending_notifs`
- `@Scheduled` CRON sweeper runs every 5 minutes, pops all pending 
  notifications per user, logs a summarized batch message, clears the list

### Statelessness
No Java `HashMap`, `static` variables, or in-memory state is used anywhere.
All counters, cooldowns, and notification queues live exclusively in Redis.
The application can be horizontally scaled — multiple instances will share
the same Redis state correctly.

## Postman Collection
Import `grid07-api.postman_collection.json` to test all endpoints.