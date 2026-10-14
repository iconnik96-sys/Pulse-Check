# PulseCheck — Security Rules

## 1. Purpose of This File
Documents mandatory security controls, SSRF defenses, and known limitations.

## 2. Authentication & Authorization
- Passwords hashed with `BCryptPasswordEncoder`.
- JWT signed with HMAC-SHA256 (`JWT_SECRET` >= 32 bytes from environment variable; safe dev-only default in `application-dev.yml` or `.env`, never in frontend).
- Every monitor, history, uptime, and incident query verifies `monitor.getUser().getId().equals(currentUser.getId())`. Return `404` or `403` cleanly without leaking whether another user's ID exists (prefer `404 ResourceNotFoundException` on `findByIdAndUserIdAndDeletedAtIsNull`).

## 3. SSRF (Server-Side Request Forgery) Protection
Monitor URLs are user-supplied and fetched by the backend. `SsrfValidator` must enforce:
1. **Allowed Schemes:** Only `http` and `https`.
2. **Valid Host:** Non-empty host, valid port (if specified).
3. **Blocked Hostnames:** `localhost`, `*.localhost`, `*.local`, `*.internal`, `metadata.google.internal`.
4. **DNS Resolution Check:** Resolve all `InetAddress` records via `InetAddress.getAllByName(host)` and reject if ANY resolved IP is:
   - Loopback (`127.0.0.0/8`, `::1`)
   - Private / Site-local (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, `fc00::/7`)
   - Link-local (`169.254.0.0/16`, `fe80::/10`) — includes AWS/GCP/Azure metadata `169.254.169.254`
   - Any-local / wildcard (`0.0.0.0`, `::`)
   - Multicast (`224.0.0.0/4`, `ff00::/8`)
   - Carrier-grade NAT (`100.64.0.0/10`)
5. **Revalidation & Redirects:**
   - Validate at monitor creation/update AND right before every scheduled HTTP check.
   - Disable automatic redirects in `HttpClient` (`Redirect.NEVER`). Follow `301/302/303/307/308` manually up to 5 hops, running `SsrfValidator` on each `Location` target before requesting it.
6. **Known Limitation (Documented):** Standard `java.net.http.HttpClient` performs its own DNS lookup when opening a TCP socket, leaving a narrow TOCTOU window for DNS rebinding between `InetAddress.getAllByName` and `HttpClient.send`. Revalidating right before each request and on every redirect mitigates most attacks; pinning the resolved IP via a custom `SocketFactory` is noted as a future hardening step.

## 4. Logging & Errors
- Never log passwords, JWT tokens, or SMTP credentials.
- `@RestControllerAdvice` catches unexpected exceptions and returns generic 500 messages without stack traces.
