# PulseCheck — Architecture

## 1. Purpose of This File
Documents the system architecture, technology stack, package layout, and key architectural constraints.

## 2. Technology Stack
- **Backend:** Java 21 LTS (or compatible JDK 17+ during local build if needed, targeting Java 21), Spring Boot 3.4.x, Maven Wrapper (`mvnw`), Spring Web, Spring Data JPA (Hibernate), Spring Security, PostgreSQL JDBC Driver, Flyway, Bean Validation, `java.net.http.HttpClient`, Spring Scheduler, Spring Boot Mail, JJWT (`io.jsonwebtoken`), JUnit 5, Mockito, Spring Boot Test.
- **Frontend:** React 18+, TypeScript, Vite, Tailwind CSS, React Router v6+, Fetch-based API client, Recharts, Lucide React.
- **Database:** PostgreSQL (local PostgreSQL 18 for dev; managed PostgreSQL for production), Flyway migrations.
- **Deployment:** Frontend on Vercel, Backend on Render (Docker or native build), Database on managed PostgreSQL.

## 3. Backend Package Structure
```
com.pulsecheck
├── config          # SecurityConfig, CorsConfig, AppProperties, MailConfig
├── controller      # REST controllers (thin, no business logic)
├── dto             # Request and Response records/classes with Bean Validation
├── entity          # JPA entities mapped to PostgreSQL tables
├── repository      # Spring Data JPA repositories
├── service         # Business logic & @Transactional boundaries
├── security        # JwtService, JwtAuthenticationFilter, CustomUserDetailsService
├── scheduler       # MonitoringScheduler (Spring @Scheduled)
├── monitoring      # WebsiteChecker, SsrfValidator, CheckOutcome
├── exception       # GlobalExceptionHandler (@RestControllerAdvice) & custom exceptions
└── PulseCheckApplication.java
```

## 4. Core Architectural Flows

### 4.1 Request Flow
`Frontend (React)` -> `REST API (/api/**)` -> `JwtAuthenticationFilter` -> `Controller` -> `Service` -> `Repository` -> `PostgreSQL`

### 4.2 Scheduled Monitoring Flow
1. `MonitoringScheduler` runs every 15 seconds (`@Scheduled(fixedDelay = 15000)`).
2. Queries monitors where `status != 'PAUSED'` and `next_check_at <= NOW()`.
3. Processes due monitors using a bounded `ExecutorService` (e.g., fixed thread pool of 5–10 threads) so slow sites don't block others, while limiting concurrency.
4. For each due monitor:
   - Atomically claims/locks or marks in-flight in memory (single-instance) + updates `next_check_at` after check.
   - `SsrfValidator` validates URL scheme, host, and resolved IP addresses.
   - `WebsiteChecker` executes HTTP GET with `HttpClient`, measures duration, follows safe redirects manually (max 5), classifies `UP` / `SLOW` / `DOWN`.
   - `MonitoringExecutionService` saves `MonitoringResult`, updates `Monitor` latest status/timestamps, opens/resolves `Incident`, and triggers `NotificationService` if state changed.

## 5. Single-Instance vs Multi-Instance Limitations
- Phase 5–11 targets a **single backend instance** (standard for Render starter/free tier and portfolio deployment).
- An in-memory `Set<Long>` of currently executing monitor IDs prevents overlapping checks for the same monitor within one JVM.
- **Limitation:** If scaled horizontally to multiple backend instances without a distributed lock (e.g., ShedLock or PostgreSQL `SELECT FOR UPDATE SKIP LOCKED`), multiple instances could check the same monitor simultaneously. This is documented in `DECISION_LOG.md` and `PROJECT_ARCHITECTURE.md`.
