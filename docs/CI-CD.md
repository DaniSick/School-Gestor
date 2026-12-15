# CI/CD and Git workflow

## Branching (Git-flow style)

```mermaid
gitGraph
    commit id: "main"
    branch demo
    branch feature/x
    commit id: "work"
    checkout demo
    merge feature/x id: "PR → demo"
    checkout main
    merge demo id: "release PR"
```

* `main` — released, always deployable.
* `demo` — integration branch; every feature lands here first. **Never deleted.**
* `feature/*`, `fix/*`, `chore/*` — short-lived; deleted after merge.
* Releases: a PR from `demo` into `main` with a merge commit.

Both `main` and `demo` are protected by a repository ruleset: pull request required, required status
checks, no force-push, no deletion.

## Pipelines (`.github/workflows`)

| Workflow | Trigger | Jobs |
|---|---|---|
| `ci.yml` | PR and push to `demo`/`main` | Pint · tests on **PostgreSQL** and **MySQL** (migrate + seed Laravel's own data + PHPUnit, **80% line coverage** minimum) · frontend typecheck + build · Java core `mvnw verify` (both databases, contract, architecture rules, 80% coverage) · `composer audit` + `pnpm audit` |
| `codeql.yml` | PR, push, weekly | CodeQL `security-extended` for JS/TS, Java and Actions |
| `dependency-review.yml` | PR | Blocks new dependencies with high-severity advisories |
| `docker.yml` | PR and push to `demo`/`main` | Builds app + ledger-core images · Trivy scan · Compose smoke test and Playwright end-to-end tests on PostgreSQL and MySQL · pushes to GHCR on push |

Dependabot opens weekly update PRs against `demo` (Composer, npm/pnpm, Maven, GitHub Actions, Docker).
Third-party Actions are pinned to commit SHAs (CodeQL enforces it).
