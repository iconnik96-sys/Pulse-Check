# PulseCheck — Java Interview Revision Guide

Practical Java, Spring Boot, SQL, and Security interview questions grounded directly in the PulseCheck codebase.

---

## Authentication & Security
1. **Why does `SecurityConfig` use `SessionCreationPolicy.STATELESS`?**
   - Every API request is authenticated independently via the `Authorization: Bearer <token>` header parsed by `JwtAuthenticationFilter`. No server-side `HttpSession` is created.
2. **Why do we use `BCryptPasswordEncoder` in `AuthService`?**
   - BCrypt is a slow, adaptive hashing algorithm with built-in per-password salting, protecting against rainbow tables and brute-force attacks.
3. **How does `GlobalExceptionHandler` prevent leaking stack traces?**
   - `@RestControllerAdvice` catches both expected exceptions (`BadRequestException`, `ConflictException`, `ResourceNotFoundException`) and unexpected `Exception`s, returning a structured `ApiErrorResponse` JSON without stack traces.

## JPA, Ownership & Database Design
4. **How does `MonitorService` prevent users from accessing another user's monitors?**
   - `MonitorService.getOwnedMonitor` queries `MonitorRepository.findByIdAndUserIdAndDeletedAtIsNull(monitorId, owner.getId())`. If a monitor belongs to another user, it returns `404 ResourceNotFoundException` without revealing its existence.
5. **Why soft-delete monitors (`deleted_at`) instead of `DELETE FROM monitors`?**
   - `monitoring_results` and `incidents` reference `monitors(id)`. Soft-deleting preserves historical uptime and incident records for auditability.

## Monitoring Engine & SSRF
6. **How does `SsrfValidator` prevent Server-Side Request Forgery?**
   - It restricts schemes to `http`/`https`, blocks internal hostnames (`localhost`, `.local`, `.internal`), resolves DNS via `InetAddress.getAllByName`, and rejects loopback, private, link-local (`169.254.169.254`), CGNAT, and multicast IPs.
7. **Why does `WebsiteChecker` use `HttpClient.Redirect.NEVER`?**
   - Automatic redirects could allow a public URL to redirect (`302`) to an internal IP like `http://127.0.0.1` or `http://169.254.169.254`. Manual redirect handling lets us re-run `SsrfValidator` on every `Location` hop.
