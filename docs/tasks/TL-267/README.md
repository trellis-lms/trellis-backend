# TL-267 — Deploy qua GitHub Actions: build image trên GitHub, deploy có duyệt bằng key chỉ chạy một lệnh

Jira: [TL-267](https://tama-nguyen.atlassian.net/browse/TL-267). Status: implemented on
`ci/TL-267-github-deploy` (backend, web, ai), in review; GitHub settings and the server not set up
(2027-01-02).

| Document | Purpose and status | Affected modules or contracts | Relevant commits |
| --- | --- | --- | --- |
| This file | Impact index; design, setup and runbook are in [delivery](../../architecture/delivery.md#deploy-from-github) | `.github/workflows` (`ci.yml`, `deploy.yml`), `build-logic/deploy` (`build-workers.sh`, `tool/`), GHCR images | not committed yet |
