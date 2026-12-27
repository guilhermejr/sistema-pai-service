# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## What this is

The medicines of Camila's father, for the frontend's "Pai" tab: each medicine's posology, the stock it has, when it runs out and **by when to buy it**, purchases, and the prescriptions (*receitas*) of controlled medicines. Completely independent from `remedios-service`.

| | |
|---|---|
| Port | `9016` |
| Context path | `/pai-service` |
| Role required | `ROLE_PAI` |

Part of a personal microservices system; sibling repos live at `../sistema-*`. The API gateway fronts it at `https://sistema-backend.guilhermejr.net/pai-service`.

## API

- `GET /painel` — everything the tab shows, computed here: `hoje` (Bahia), `resumo` and `medicamentos` (most urgent first, suspended last), each with today's stock, `acabaEm`, `comprarAte`, `situacao`, receita alerts, `compras` and `receitas` (newest first). The frontend only formats.
- `POST /medicamentos` (initial stock and count date required), `PUT|DELETE /medicamentos/{id}`.
- `PUT /medicamentos/{id}/estoque` — a stock count ("on `data` there were `quantidade` units").
- `POST /medicamentos/{id}/compras`, `DELETE /medicamentos/{id}/compras/{compraId}`.
- `POST /medicamentos/{id}/receitas`, `PUT|DELETE /medicamentos/{id}/receitas/{receitaId}`.

Writes return no body: the tab re-fetches `painel`. Dates can't be in the future (Bahia time, `RelogioConfig`).

## The data model

- **Not per user.** No `usuario` column: everyone with `ROLE_PAI` (Camila and Guilherme, `V009` in autenticacao-service) sees and edits the same medicines, like mae-service.
- Posology is `dose` units, `vezes` times, every `intervalo_dias` days; daily use = dose × vezes ÷ intervalo. Units (`comprimido`, `gota`, `ml`…) are free text, stored lower-case; `unidades_por_embalagem` converts boxes.
- Stock is never stored per day. `estoque_quantidade`/`estoque_data` is a starting point; `estoque_em` is when it was recorded; `estoque_automatico` marks a point written by the service.
- `receitas`: one per purchase (the pharmacy keeps it). `compras.receita_id` is unique; a used receita can't be deleted (delete the purchase first). **Receitas have no validity** (Guilherme's decision): they stay available until used. `V002` dropped the `validade` column.

## Stock (`Estoque`)

From the starting point, consumption is subtracted day by day and counted purchases added, never below zero in between (a purchase after running out starts from zero). A purchase counts when dated after the point, or on the same day but recorded after it; one dated before was already in the cupboard when counted — except for an automatic point, which only knew the purchases recorded until then. `diasRestantes` = floor(stock × intervalo ÷ (dose × vezes)) — computed without the rounded daily use (1/7 isn't exact); `comprarAte` = `acabaEm` − `folga_dias`. Status: `ACABOU` (less than one dose), `COMPRAR` (deadline today or past), `EM_BREVE` (within 7 days), `OK`, `SUSPENSO` (inactive: no consumption).

**Changing dose/vezes/intervalo or suspending/resuming** first records today's stock as an automatic point, so past consumption isn't recomputed with the new rule. Deleting a purchase that an automatic point had absorbed also subtracts it from the point. `EstoqueTest` holds the cases.

## Prescriptions (`Receitas`)

Status `DISPONIVEL` (unused) or `USADA`. The next one is the oldest available. A controlled medicine's purchase requires an available receita issued on or before the purchase date. Alert `SEM_RECEITA` only when `comprarAte` is within 30 days (time to book an appointment); earlier the card just says there is none. `ReceitasTest` holds the cases.

## Database

PostgreSQL with Flyway (`V001__Inicial.sql`, `V002__receita_sem_validade.sql`). `spring-boot-flyway` must stay in `pom.xml`. Hikari pool 3, from the shared `application.yml`. Deleting a medicine bulk-deletes its purchases and receitas first (`apagarDoMedicamento`): loaded, they'd make Hibernate fail with `TransientPropertyValueException`.

## Security and configuration

JWT validation comes from `net.guilhermejr.sistema:seguranca-jwt` (auto-configuration; `@PreAuthorize` depends on it).

- **Vault** — `secret/application` (shared) and `secret/pai-service` (`eurekaHostname`, `paiDBHost`, `paiDBBase`, `paiDBUser`, `paiDBPass`)
- **Config Server** — `pai-service/pai-service.yml`: port, context path, datasource

`VAULT_TOKEN` is required and has no default.

## Building and running

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
./mvnw clean package
VAULT_TOKEN=<token> java -jar target/pai-service-*.jar --spring.profiles.active=dev
```

Before `pai-service.yml` is pushed to the config repo, add `--spring.config.additional-location=file:../repositorio-cofiguracao-sistema-prd/pai-service/pai-service.yml`.

`./mvnw test` runs the unit tests (no Spring context).

## Deploying

`git push origin main` **is** the deploy, through the VPS `post-receive` hook, like the sibling services. The `Dockerfile` only copies a prebuilt jar and has a `HEALTHCHECK` on `/actuator/health`.
