# Security

## Controls in place

| Area | Control |
|---|---|
| Authentication | Session auth; login throttled (5 attempts per email+IP); session regenerated on login and invalidated on logout |
| Registration | Role is not mass-assignable (new users always get the default role); password confirmation, min 8 chars |
| Company isolation | The Java core looks up every record within the company in the URL; another company's record is a 404 |
| Data integrity | Double-entry validation; transactional posting with row locks; deletion guards against cascading loss of entries |
| Service-to-service | The Java core requires `X-Service-Token` (constant-time comparison, refuses to start without one) and is reachable only on the internal Docker network. It trusts Laravel to have authenticated the user; `X-User-Id` is for its audit log |
| XSS | React escaping; no `dangerouslySetInnerHTML` |
| CSRF | Laravel CSRF protection (Inertia sends `X-XSRF-TOKEN`) |
| Supply chain | Dependabot, Dependency Review, `composer audit`/`pnpm audit` in CI, secret scanning + push protection |
| Code scanning | CodeQL on every PR |

Report vulnerabilities privately — see [SECURITY.md](../SECURITY.md).

## Known gaps

* **No role-based authorization or company ownership yet (HIGH for real use).** Any authenticated user
  can read, edit and delete every company. Combined with **open self-registration**, anyone who can reach
  the app can sign up and access (or delete, which cascades) every ledger. This behaviour predates the
  refactor and was kept to preserve existing functionality. Before exposing the app publicly: disable
  open registration or add company membership + policies (the `roles` table and `users.id_rol` exist
  but are not enforced).
* Email verification and password reset are not implemented.
