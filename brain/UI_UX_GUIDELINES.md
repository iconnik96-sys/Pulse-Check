# PulseCheck — UI/UX Guidelines

## 1. Purpose of This File
Defines the visual identity, layout architecture, color tokens, and interaction standards so the frontend feels like a genuine, human-designed developer SaaS product.

## 2. Visual Identity
- **Aesthetic:** Clean, minimal, data-focused developer tool (inspired by Linear / Better Stack / Pingdom, without cloning).
- **Navigation Shell:** Deep slate/navy sidebar (`#0F172A` / `slate-900`) on desktop, collapsible drawer on mobile.
- **Content Canvas:** Crisp neutral off-white (`#F8FAFC` / `slate-50`) with white (`#FFFFFF`) elevated surfaces and subtle `1px solid #E2E8F0` (`slate-200`) borders.
- **Typography:** Inter / system-ui for UI text; monospace (`JetBrains Mono` / `ui-monospace`) for URLs, HTTP status codes, response times, and timestamps.
- **Semantic Status Colors (used strictly for status meaning):**
  - `UP`: Emerald (`#10B981` / `emerald-600`, soft bg `emerald-50`)
  - `DOWN`: Rose/Red (`#EF4444` / `red-600`, soft bg `red-50`)
  - `SLOW`: Amber (`#F59E0B` / `amber-600`, soft bg `amber-50`)
  - `PAUSED` / `PENDING`: Slate (`#64748B` / `slate-500`, soft bg `slate-100`)

## 3. Anti-AI-Slop Rules
- No excessive gradients, glassmorphism, or decorative floating blobs.
- No identical 4-card stat rows repeated on every page.
- No fake charts or placeholder numbers.
- Show clear, helpful empty states with a single primary CTA (e.g., "Add your first monitor").
- Every destructive action (Delete monitor) requires explicit confirmation.
- All tables/lists adapt cleanly to mobile screens (stacked rows or responsive cards).
