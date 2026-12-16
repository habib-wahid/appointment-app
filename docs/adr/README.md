# Architecture decision records

One file per decision: `NNNN-short-title.md` with the sections Status, Context, Decision and Consequences. To change a decision, write a new ADR that supersedes the old one; do not rewrite history.

| # | Decision | Status |
|---|---|---|
| 0001 | Modular monolith with Spring Modulith | Accepted |
| 0002 | PostgreSQL with an exclusion constraint for BR1 | Proposed |
| 0003 | Frontend with Next.js and TypeScript | Accepted |
| 0004 | Owner login with a session cookie | Accepted |

## Still to decide

- ADR 0002 (PostgreSQL): awaiting the user's verdict
- Persistence style (Spring Data JPA vs JDBC) and migrations tool (Flyway proposed)
- SMS gateway: deferred; a dummy logging sender is used for now
- Hosting (needs Node for the web app and a JVM for the API)
