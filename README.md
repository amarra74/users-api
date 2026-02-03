# users-api (Spring Boot + Maven + Java 17)

API REST per CRUD di User, ricerca con filtri opzionali (nome/cognome) e import CSV.
DB MySQL via Docker.

## Requisiti
- Java 17
- Maven (oppure usa Eclipse con supporto Maven)
- Docker + Docker Compose (per eseguire DB + app in container)

## Avvio con Docker (consigliato)
Da root progetto:

```bash
docker compose up --build
```

- API: http://localhost:8080
- DB MySQL: localhost:3306 (db `test`, user `app`, password `app`)

Lo schema e la tabella vengono creati automaticamente da: `docker/mysql/init.sql`.

## Avvio in locale (senza Docker per l'app)
1) Avvia solo MySQL con Docker:

```bash
docker compose up db
```

2) Avvia l'app da Eclipse oppure da terminale:

```bash
mvn spring-boot:run
```

### Configurazione DB
L'app legge queste env var (con default):
- `DB_URL` (default: jdbc:mysql://localhost:3306/test?... )
- `DB_USER` (default: app)
- `DB_PASSWORD` (default: app)

## Import in Eclipse 2024-06 (4.32.0)
1. **File > Import...**
2. **Maven > Existing Maven Projects**
3. Seleziona la cartella del progetto (quella con `pom.xml`)
4. Finish
5. Imposta JDK 17 se richiesto (**Preferences > Java > Installed JREs**)
6. Run: esegui `UsersApiApplication` come **Spring Boot App**

## Endpoint

### Create
`POST /api/users`
```json
{
  "codiceFiscale": "RSSMRA80A01H501U",
  "nome": "Mario",
  "cognome": "Rossi",
  "mail": "mario.rossi@example.com",
  "indirizzo": "Via Roma 1"
}
```

### Read
`GET /api/users/{id}`

### Search (filtri opzionali + paging)
`GET /api/users?nome=mar&cognome=ross&page=0&size=20&sort=cognome,asc`

### Update
`PUT /api/users/{id}`
```json
{
  "mail": "nuova@mail.it",
  "indirizzo": "Via Milano 10"
}
```

### Delete
`DELETE /api/users/{id}` (204)

### Import CSV
`POST /api/users/import-csv` (multipart/form-data, part name `file`)

Header consigliato:
```csv
cfuser,nome,cognome,mail,indirizzo
RSSMRA80A01H501U,Mario,Rossi,mario.rossi@example.com,Via Roma 1
```

Accetta anche `codiceFiscale` al posto di `cfuser`.

L'import esegue un **upsert** basato su `cfuser` (unique).

## Git (suggerimento)
```bash
git init
git add .
git commit -m "chore: bootstrap users-api"
```
