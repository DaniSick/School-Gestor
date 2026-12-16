# Security

## Controls in place

| Area | Control |
|---|---|
| Authentication | Session auth; login throttled (5 attempts per email+IP); session regenerated on login and invalidated on logout |
| Registration | Open. New users start without any company; role and status are not mass-assignable; password confirmation, min 8 chars |
| Authorization | Roles per company plus a super admin, enforced on the routes (see below) |
| Revocation | Removing an access or deactivating a user takes effect on the next request; a new password ends the other sessions and "remember me" cookies |
| Company isolation | The Java core looks up every record within the company in the URL; another company's record is a 404 |
| Data integrity | Double-entry validation; transactional posting with row locks; deletion guards against cascading loss of entries |
| Service-to-service | The Java core requires `X-Service-Token` (constant-time comparison, refuses to start without one) and is reachable only on the internal Docker network. It trusts Laravel to have authenticated and authorized the user; `X-User-Id` is for its audit log |
| XSS | React escaping; no `dangerouslySetInnerHTML` |
| CSRF | Laravel CSRF protection (Inertia sends `X-XSRF-TOKEN`) |
| Supply chain | Dependabot, Dependency Review, `composer audit`/`pnpm audit` in CI, secret scanning + push protection |
| Code scanning | CodeQL on every PR |

Report vulnerabilities privately — see [SECURITY.md](../SECURITY.md).

## Roles and permissions

| | Propietario | Contador | Consulta | Súper admin |
|---|---|---|---|---|
| See accounts, entries and reports (`company.view`) | ✓ | ✓ | ✓ | ✓ |
| Change accounts, entry types and entries (`company.books`) | ✓ | ✓ | | ✓ |
| Edit or delete the company, manage its accesses (`company.manage`) | ✓ | | | ✓ |
| Manage users (`users.manage`) | | | | ✓ |

* A role belongs to one user in one company (table `empresa_usuario`). Whoever creates a company becomes its owner, and
  a company always keeps at least one active owner.
* The super admin is `users.id_rol = 1` and acts as owner of every company. Make the first one with
  `php artisan users:super-admin email@example.com`.
* Permissions are gates applied in `routes/web.php`. A company without access answers **404**, so its existence is not
  revealed; a role that is not enough answers 403. `CompanyAccessTest` checks every route that has `{empresa}`.
* Listings and counters ask the Java core only for the user's companies (`ids`). An empty list means none, never all.
* The interface hides what a role cannot do, but only as a convenience.
* Changes to users and accesses are written to the application log (`user.*`, `access.*`).

## Known gaps

* Company names and RFCs are unique across the installation, so creating one that exists reveals that it does.
* Email verification and password reset by email are not implemented; a super admin can set a new password.
* Granting access tells whether an email has an account, and then shows the person's name. Grants need no consent, and
  only an owner can remove them.
* A session that stayed idle while its user was deactivated works again if the user is reactivated. To evict a stolen
  session, change the password.
* If the core saves a new company but its answer or the owner record is lost, the company has no owner until a super admin assigns one.
