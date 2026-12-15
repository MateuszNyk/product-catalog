# PIM Product Catalog

Aplikacja katalogu produktów dla sklepu internetowego z drzewem kategorii o dowolnej głębokości, dziedziczonymi atrybutami, obsługą dużych słowników, współbieżną edycją oraz masową aktualizacją produktów.

## Stos technologiczny

* **Backend:** Java 21, Spring Boot, Spring Data JPA / Hibernate, Liquibase, Springdoc OpenAPI, Lombok, Maven
* **Baza danych:** PostgreSQL 16 (`JSONB`, `GIN`, `pg_trgm`, `varchar_pattern_ops`)
* **Frontend:** React 19, TypeScript, Vite, React Bootstrap, `@tanstack/react-query`, `openapi-typescript`
* **Infrastruktura:** Docker oraz Docker Compose

## Uruchomienie jednym poleceniem

W katalogu głównym repozytorium uruchom:

```bash
docker compose up --build -d