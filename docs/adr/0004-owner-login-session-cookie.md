# 0004: Owner login with a session cookie

**Status:** Accepted (2026-12-17)

## Context
Only the owner logs in during phase 1 (A8). Barbers have no access, and customers have no accounts. The web app proxies `/api/*` to the backend on the same origin (ADR 0003), so a cookie stays first-party.

## Decision
- `POST /api/admin/session` with mobile number + password. On success the backend sets an **HttpOnly, Secure, SameSite=Lax** session cookie. `DELETE /api/admin/session` logs out.
- Spring Security protects `/api/admin/**` with a server-side session. CSRF protection stays on, using Spring's cookie-to-header token, which the web client sends on every write request.
- "Keep me logged in" (from the design) extends the session with remember-me; without it, the session ends when the browser closes.
- Passwords are stored as BCrypt hashes. **Until the database exists (backlog 0.1),** the single owner account comes from configuration (an environment variable holding the hash). It moves to a table with 0.1, and the API does not change.
- Failed logins are rate-limited. Errors return `ProblemDetail` without saying whether the phone number exists.

## Consequences
- No tokens are stored in the browser's JavaScript, which keeps the login safer from XSS.
- In-memory sessions limit the API to one instance, which is fine for phase 1. A shared session store is needed only when scaling out.
- `appointment-web/src/proxy.ts` can only make an optimistic redirect based on the cookie being present. The backend is the real gate.
