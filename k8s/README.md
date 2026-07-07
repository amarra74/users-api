# Kubernetes locale

Manifest Kubernetes per eseguire `users-api`, MySQL, MongoDB e Keycloak su Kubernetes locale, ad esempio Kubernetes integrato in Docker Desktop.

## Prerequisiti

- Kubernetes abilitato in Docker Desktop
- `kubectl` configurato sul cluster locale
- immagine Docker locale dell'applicazione:

```powershell
docker build -t users-api:local .
```

## Avvio rapido locale

Dalla root del progetto:

```powershell
kubectl apply -f k8s/namespace.yml
kubectl apply -f k8s/configmap.yml
kubectl apply -f k8s/secrets.example.yml
kubectl apply -f k8s/mysql.yml
kubectl apply -f k8s/mongo.yml
kubectl apply -f k8s/keycloak.yml
kubectl apply -f k8s/users-api.yml
```

Controlla lo stato:

```powershell
kubectl -n users-api get pods
kubectl -n users-api get svc
```

Log dell'app:

```powershell
kubectl -n users-api logs -f deploy/users-api
```

## Accesso locale tramite port-forward

API:

```powershell
kubectl -n users-api port-forward svc/users-api 8080:8080
```

Keycloak:

```powershell
kubectl -n users-api port-forward svc/keycloak 8081:8080
```

Poi usa:

```text
users-api  -> http://localhost:8080
keycloak   -> http://localhost:8081
```

Token Keycloak da Postman:

```http
POST http://localhost:8081/realms/users-api/protocol/openid-connect/token
Content-Type: application/x-www-form-urlencoded

grant_type=password
client_id=users-api
username=admin
password=admin
```

## Secret locali

`secrets.example.yml` contiene valori demo locali. Per non usare il file example direttamente, puoi creare un file non versionato:

```powershell
Copy-Item k8s/secrets.example.yml k8s/secrets.yml
```

Poi modifica `k8s/secrets.yml` e applicalo:

```powershell
kubectl apply -f k8s/secrets.yml
```

Il file `k8s/secrets.yml` è ignorato da Git.

## Pulizia ambiente

Per rimuovere tutti i componenti Kubernetes locali:

```powershell
kubectl delete namespace users-api
```

Questo elimina anche i PVC locali del namespace.
