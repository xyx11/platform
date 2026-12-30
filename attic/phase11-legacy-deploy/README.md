# Legacy multi-service / deploy scripts (archived in Phase 11)

These scripts predate the v1 modular-monolith delivery and reference removed
modules (`mp-auth`, `mp-gateway`, `mp-generator`, `mp-job`), Nacos, XXL-Job and
Kubernetes. They are kept only for historical reference.

Use instead:

- Local development: `README.md` (module `mp-system`) and `mvn spring-boot:run`.
- Server install: `scripts/install.sh` + release package (see `docs/INSTALL.md`).
- Upgrade / backup / restore: `scripts/upgrade.sh`, `backup.sh`, `restore.sh`.
- Container evaluation: `scripts/smoke-container.sh` / `docker-compose.yml`.

Do not run these scripts against a v0.7+ installation.
