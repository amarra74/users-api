# users-api

API REST Spring Boot 3.2.5 / Java 17 per gestione utenti, import CSV, IAM con Keycloak e audit/storico import su MongoDB.

Il progetto è pensato per imparare una modalità **production-like locale** usando Docker Desktop, Eclipse, Postman e GitHub.

## Stack

- Spring Boot 3.2.5
- Java 17
- MySQL 8.4 per i dati applicativi degli utenti
- MongoDB 7 per audit log e storico import CSV
- Keycloak 26 per IAM / JWT / ruoli
- Docker Compose per ambiente locale containerizzato
- Flyway per migrazioni schema MySQL
- Spring Boot Actuator per health/info

## Modalità di esecuzione

### Tutto in Docker

```powershell
docker compose down
docker compose up --build
```

Servizi principali:

```text
users-api  -> http://localhost:8080
keycloak   -> http://localhost:8081
mysql      -> localhost:3307
mongo      -> localhost:27017
```

### Debug da Eclipse

Avvia solo i servizi esterni:

```powershell
docker compose up -d db keycloak mongo
```

Poi avvia `UsersApiApplication` da Eclipse con profilo `local`. Se non imposti nulla, il profilo default è `local`.

## Configurazione tramite .env

Il file `.env` non va versionato. Per partire:

```powershell
Copy-Item .env.example .env
```

Modifica `.env` solo se vuoi cambiare porte, password locali, CORS, timezone o URI MongoDB.

## IAM / Keycloak

Admin console:

```text
http://localhost:8081
admin / admin
```

Realm applicativo:

```text
users-api
```

Utenti locali di test:

```text
reader / reader       -> USER_READ
writer / writer       -> USER_READ, USER_WRITE
importer / importer   -> USER_READ, USER_IMPORT
admin / admin         -> ADMIN + tutti i permessi
```

Token da Postman:

```http
POST http://localhost:8081/realms/users-api/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

grant_type=password
client_id=users-api
username=admin
password=admin
```

Usa `access_token` come Bearer Token nelle API.

## Endpoint principali

```text
GET    /api/users
GET    /api/users/{id}
POST   /api/users
PUT    /api/users/{id}
DELETE /api/users/{id}
POST   /api/users/import-csv
```

Endpoint admin per MongoDB:

```text
GET /api/audit-events
GET /api/audit-events/{id}
GET /api/imports
GET /api/imports/{id}
```

Actuator:

```text
GET /actuator/health
GET /actuator/info
```

## Correlation ID

Ogni richiesta riceve un header:

```text
X-Correlation-Id
```

Se il client lo passa, viene riutilizzato. Se manca, viene generato dall'app. Lo stesso valore viene inserito nei log, negli errori `ProblemDetail` e negli audit event MongoDB.

## Flyway

Lo schema MySQL è gestito da:

```text
src/main/resources/db/migration/V1__create_user_table.sql
```

Hibernate è configurato con `ddl-auto: validate`, quindi valida lo schema ma non lo crea/modifica automaticamente.

## Backup e restore locali

Backup MySQL:

```powershell
./scripts/backup-mysql.ps1
```

Restore MySQL:

```powershell
./scripts/restore-mysql.ps1 -InputFile backups/mysql/mysql-test-YYYYMMDD-HHMMSS.sql
```

Backup MongoDB:

```powershell
./scripts/backup-mongo.ps1
```

Restore MongoDB:

```powershell
./scripts/restore-mongo.ps1 -InputFile backups/mongo/mongo-users_api_audit-YYYYMMDD-HHMMSS.archive.gz
```

## CI GitHub Actions

Workflow:

```text
.github/workflows/ci.yml
```

Esegue:

```text
mvn test
mvn package
```

## Test rapidi con Postman

```text
GET /api/users senza token          -> 401
GET /api/users con reader           -> 200
POST /api/users con reader          -> 403
POST /api/users con writer          -> 200/201
POST /api/users/import-csv importer -> 200
GET /api/audit-events con admin     -> 200
GET /api/imports con admin          -> 200
```

## Kubernetes locale

È disponibile una prima configurazione Kubernetes locale nella cartella:

```text
k8s/
```

Componenti creati:

```text
namespace.yml          -> namespace users-api
configmap.yml          -> configurazioni non segrete
secrets.example.yml    -> secret demo locali
mysql.yml              -> MySQL + PVC + Service
mongo.yml              -> MongoDB + PVC + Service
keycloak.yml           -> Keycloak + realm users-api importato da ConfigMap
users-api.yml          -> Deployment + Service della Spring Boot API
```

Profilo Spring dedicato:

```text
src/main/resources/application-k8s.yml
```

Flusso rapido con Docker Desktop Kubernetes:

```powershell
docker build -t users-api:local .

kubectl apply -f k8s/namespace.yml
kubectl apply -f k8s/configmap.yml
kubectl apply -f k8s/secrets.example.yml
kubectl apply -f k8s/mysql.yml
kubectl apply -f k8s/mongo.yml
kubectl apply -f k8s/keycloak.yml
kubectl apply -f k8s/users-api.yml

kubectl -n users-api get pods
```

Port-forward per testare da Postman:

```powershell
kubectl -n users-api port-forward svc/users-api 8080:8080
kubectl -n users-api port-forward svc/keycloak 8081:8080
```

Endpoint locali dopo il port-forward:

```text
users-api  -> http://localhost:8080
keycloak   -> http://localhost:8081
```

Per dettagli e troubleshooting vedi:

```text
k8s/README.md
```

