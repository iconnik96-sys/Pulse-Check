# PulseCheck — Coding Rules

## 1. Purpose of This File
Establishes coding standards so the entire codebase stays readable, beginner-friendly, and interview-ready.

## 2. Java & Spring Boot Rules
- **Straightforward Java:** Prefer clear `if/else`, `for` loops, and explicit helper methods over nested streams or clever tricks.
- **No Unnecessary Abstractions:** Do not create `Service` + `ServiceImpl` pairs unless there are multiple implementations. Concrete `@Service` classes are simpler and standard in Spring Boot.
- **Constructor Injection:** Always use constructor injection (`private final` fields + constructor). No field `@Autowired`.
- **Thin Controllers:** Controllers only validate input (`@Valid`), extract the authenticated user, call one service method, and return `ResponseEntity`.
- **Transaction Boundaries:** Put `@Transactional` on service methods that modify state or need consistent reads.
- **Comments:** Comment the *why* for non-obvious decisions (e.g., SSRF DNS check, redirect handling, soft delete). Never write comments that restate the code.

## 3. TypeScript & React Rules
- Strict TypeScript types; avoid `any`.
- Keep components focused and reasonably small.
- Use a simple `fetch`-based API client (`src/api/client.ts`) with automatic JWT attachment and 401 handling.
- Do not introduce Redux or heavy state libraries; React Context for auth + local component state is sufficient.
