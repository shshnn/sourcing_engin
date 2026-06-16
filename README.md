# sourcing-engine

Minimal sourcing engine scaffold.

## Run PostgreSQL

```bash
docker compose up -d
```

## Run backend

```bash
cd backend
./gradlew bootRun
```

On Windows PowerShell:

```powershell
cd backend
.\gradlew.bat bootRun
```

## Run frontend

```bash
cd frontend
npm install
npm run dev
```

## Run crawler service

```bash
cd crawler
npm install
npx playwright install chromium
npm run start
```

The crawler runs separately from the Spring Boot backend.

```bash
curl -X POST http://localhost:4000/extract \
  -H "Content-Type: application/json" \
  -d "{\"url\":\"https://www.coupang.com/...\"}"
```
