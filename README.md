### Nomisma

This is a mock crypto wallet management and trading website.

![Nomisma screenshot](docs/screenshot.png)

### Stack

- Backend: Java, Spring Boot, Maven
- Frontend: React, Vite
- Data: PostgreSQL, Redis
- Market data: CoinGecko Demo API
- IaC: Terraform
- Infra: AWS
- LLM: gemini-3-flash in the remote deployment, though it could work LLM model-agnostic

### Main Features

- Live market board for tracked crypto assets
- Portfolio and wallet balances
- Buy and sell quote flow with 15-second expiry
- Trade execution against user balances
- Session-based authentication
- LLM chat with portfolio-aware backend context

### Local Run

#### 1. Prepare environment

update the .env file with your keys:

```powershell
Copy-Item docker/.env.example docker/.env
```

At minimum, set:

- `COIN_GECKO_API_KEY`
- `LLM_API_KEY`

#### 2. Start the full local stack with Docker

```powershell
cd docker
docker compose up --build
```

- PostgreSQL is on `localhost:5432`
- Redis is on `localhost:6379`
- Backend is on `http://localhost:8080`
- Frontend is on `http://localhost:4173`

#### 3. Open the app

- Frontend: `http://localhost:4173`
- Swagger UI: `http://localhost:8080/swagger-ui/index.html`

#### 4. Stop the stack

```powershell
cd docker
docker compose down
```

stop the stack and remove the local database and Redis volumes:

```powershell
cd docker
docker compose down -v
```

## Repo Layout

- `backend/demo`: Spring Boot API and business logic
- `frontend/nomisma`: React frontend
- `docker`: local container setup
- `infastructure/terraform`: AWS infrastructure definitions
- `docs`: extra project notes and documentation
