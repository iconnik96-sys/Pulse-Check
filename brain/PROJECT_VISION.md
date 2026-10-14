# PulseCheck — Project Vision

## 1. Purpose of This File
Defines the high-level vision, target audience, product identity, and core non-negotiable principles of PulseCheck.

## 2. Product Identity
**PulseCheck** is a Website and API Uptime Monitoring Platform designed to feel like a real, trustworthy developer-focused SaaS product. Users register, add HTTP/HTTPS URLs, configure monitoring intervals (1 or 5 minutes), and let PulseCheck automatically check availability, measure response time, track uptime percentages, record incidents, and send email alerts on outages and recoveries.

## 3. Target Users
- Individual developers & API builders
- Students & portfolio reviewers
- Freelancers & agencies managing client sites
- Small development teams & website owners

## 4. Core Principles
1. **Interview-Ready Simplicity:** Written in clean, idiomatic Java 21 + Spring Boot 3.x and React + TypeScript. No over-engineering, no unnecessary abstractions, no clever one-liners. A Java fresher must be able to read, explain, debug, and modify every class.
2. **Zero Fake Data:** Every dashboard metric, uptime percentage, response-time chart, and incident record comes from real PostgreSQL rows produced by real HTTP checks. Empty states are shown when no data exists.
3. **Security First:** BCrypt passwords, JWT stateless auth, strict per-user ownership checks on every resource, and SSRF protection (blocking private/loopback/link-local/metadata IPs with DNS resolution and redirect revalidation).
4. **Learning & Documentation:** Every implemented feature is documented in `LEARNING_DOCUMENTATION.md` with real class names, method names, execution flows, and interview Q&A.
