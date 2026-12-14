# Política de seguridad

## Versiones soportadas
Solo la rama `main` recibe parches de seguridad.

## Reportar una vulnerabilidad
No abras un issue público. Usa **Security → Report a vulnerability** (GitHub Private Vulnerability Reporting) en este repositorio.
Se responderá en un plazo de 7 días.

## Controles automatizados
- CodeQL (`security-extended`) en cada PR y semanalmente
- Dependency Review bloquea PRs que introducen dependencias con vulnerabilidades altas
- `composer audit` / `npm audit` en CI
- Dependabot (alertas, actualizaciones de seguridad y de versiones)
- Secret scanning + push protection
- Ramas `main` y `demo` protegidas: PR obligatorio, CI verde, sin force-push ni borrado
