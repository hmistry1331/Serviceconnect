# ServiceConnect

ServiceConnect is a full-stack local-services marketplace that connects customers with verified workers such as plumbers, electricians, HVAC technicians, carpenters, painters, cleaners, and roofers.

Customers can create location-aware job requests, receive quotes from nearby workers, select a worker, track job progress, upload before-and-after images, and submit ratings and reviews after completion.

## Features

- Email/password authentication with BCrypt password hashing
- Google OAuth authorization-code login
- JWT-based stateless authentication
- Role-based access for customers, workers, and administrators
- Customer and worker dashboards
- Worker verification and rejection workflow
- City-based location handling for supported Gujarat cities
- Worker job feed with category and 10 km location matching
- Natural-language worker discovery using hybrid semantic and keyword search with grounded AI answers
- Quote submission, selection, and automatic decline of other pending quotes
- Job status workflow from `OPEN` to `COMPLETED` or `CANCELLED`
- AI-assisted service-category classification through Groq
- Profile, before-work, and after-work image uploads through Cloudinary
- Customer ratings and reviews with worker rating summaries
- Service-category administration
- User suspension, deletion, and platform statistics for administrators
- Optional asynchronous quote webhook notifications

## Technology Stack

### Backend

- Java 25
- Spring Boot 4.0
- Spring MVC
- Spring Security
- Spring Data JPA and Hibernate
- Flyway database migrations
- Jakarta Bean Validation
- JWT
- PostgreSQL JDBC driver
- Spring AI with the Groq-compatible API
- Spring AI PGVector and Gemini hosted embeddings
- Cloudinary Java SDK

### Frontend

- React 19
- Vite 8
- React Router
- Axios
- Zustand
- Tailwind CSS

## Project Structure

```text
ServiceConnect/
├── Backend/
│   ├── src/main/java/
│   │   └── com/labourproject/project/
│   │       ├── config/
│   │       ├── controllers/
│   │       ├── dto/
│   │       ├── entity/
│   │       ├── exceptions/
│   │       ├── repositories/
│   │       ├── rag/
│   │       ├── security/
│   │       └── service/
│   ├── src/main/resources/prompts/
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── features/
│   │   ├── pages/
│   │   └── services/
│   └── package.json
└── README.md
```

## Core Workflow

```text
Customer creates a job
        ↓
Job starts as OPEN
        ↓
Verified workers discover matching nearby jobs
        ↓
Workers submit quotes
        ↓
Customer selects one quote
        ↓
Job becomes ASSIGNED
        ↓
Worker moves it to IN_PROGRESS
        ↓
Worker completes the job
        ↓
Customer submits a rating and review
```

## AI Worker Search (RAG)

The worker discovery feature uses retrieval-augmented generation (RAG) to find verified, available workers using a customer's natural-language request and return an answer grounded in worker profiles, reviews, and completed-job history.

### Indexing flow

1. `RAGIngestionService` loads a worker, their reviews, and their completed jobs.
2. `WorkerChunkBuilder` creates separate text documents for the worker profile, each review with a non-empty comment, and each completed job with a non-empty description. Worker ID, name, category, city, experience, verification, and availability are stored as metadata.
3. Before re-indexing, existing documents for that worker are removed from `vector_store`.
4. Only workers whose status is `VERIFIED` and who are marked available are indexed.
5. Spring AI generates 384-dimensional embeddings with Google's hosted `gemini-embedding-001` model and stores them in PostgreSQL/pgvector.

Indexing is triggered after an administrator verifies a worker and after a customer submits a review. Admin endpoints also provide full indexing, per-worker indexing, index statistics, and search metrics.

### Search and answer flow

```text
Customer enters a natural-language request
        ↓
Frontend calls GET /api/search/ask
        ↓
HybridSearchService runs two retrieval paths:
  1. pgvector semantic similarity search
  2. PostgreSQL full-text keyword search
        ↓
Verified/available and optional category/city filters are applied
        ↓
Reciprocal Rank Fusion combines the ranked results by worker
        ↓
RAGQueryService builds context from matching profiles,
reviews, and completed jobs
        ↓
Groq generates a concise answer using only that context
        ↓
Response includes the answer and matching worker evidence
```

The semantic path retrieves up to five documents with a minimum similarity threshold of `0.30`; PostgreSQL full-text search also returns up to five results. Reciprocal Rank Fusion (`k=60`) merges the two ranked lists. The prompt instructs the model to use only retrieved context, cite worker names and evidence, avoid inventing details, and state when there is insufficient information.

If retrieval finds no workers, the API returns a `no_match` response. If Groq is unavailable or returns an empty response, the API returns the retrieved workers with a fallback message instead of losing the search results.

### Search endpoints

| Endpoint | Purpose |
|---|---|
| `GET /api/search/ask?query=...` | Hybrid retrieval followed by a grounded Groq-generated answer; customer-authenticated |
| `GET /api/search/workers?query=...` | Returns hybrid search results without generating an answer |
| `POST /api/rag/admin/index-all` | Re-index all workers |
| `POST /api/rag/admin/index-worker/{workerId}` | Re-index one worker |
| `GET /api/rag/admin/stats` | Report indexed chunk counts |
| `GET /api/rag/admin/metrics` | Run retrieval metrics, including Precision@5, abstention rate, and latency |

Search queries must contain between 3 and 500 characters. The frontend currently uses the `/api/search/ask` endpoint.

## Security and Data Integrity

- Google OAuth uses a CSRF `state` parameter that is generated by the frontend and validated in the callback.
- A new Google account has the `PENDING_PROFILE` role until phone and role details are completed.
- Profile completion requires a short-lived pending-profile JWT and uses the token subject as the account email.
- RAG administration endpoints require the `ADMIN` role.
- Only verified workers can submit quotes or retrieve pending jobs.
- Pending-job responses do not expose customer latitude or longitude.
- Quote submission and quote selection use transactional locking.
- A database unique constraint prevents duplicate quotes for the same job and worker.
- Quote and job entities use optimistic version fields for concurrent updates.

## Database Migrations

Production schema updates use Flyway and Hibernate is configured with `ddl-auto=validate`. Migration scripts are stored in:

```text
Backend/src/main/resources/db/migration/
```

The initial production-hardening migration adds quote/job version columns and a unique `(job_request_id, worker_id)` quote constraint.

Do not start application deployments against a production database until migrations have been validated in staging.

## Build and Validation

Backend:

```powershell
cd Backend
.\mvnw.cmd -DskipTests compile
.\mvnw.cmd "-Dtest=JobRequestServiceImplTest,QuoteServiceImplTest,WorkerDashboardServiceImplTest,SemanticSearchControllerTest,HybridSearchServiceTest" test
```

Frontend:

```powershell
cd frontend
npm run lint
npm run build
npm audit --omit=dev --audit-level=high
```

The RAG smoke test writes to pgvector and should be run only against an isolated test database. It must not be pointed at production data.

### Current Validation Status

- Backend targeted unit tests: 8 passed.
- Backend compile: passed.
- Frontend build: passed.
- Frontend lint: 0 errors; remaining warnings are unused variables or hook dependencies.
- Frontend npm audit: remaining findings are present and require package-by-package compatibility and reachability review.

## Local Development

### Backend

From the `Backend` directory:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

### Frontend

From the `frontend` directory:

```bash
npm install
npm run dev
```

The frontend defaults to the Vite development server. Configure the backend URL and Google client settings through the frontend environment variables.

## Configuration

The backend reads secrets and deployment settings from environment variables, including:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `JWT_SECRET`
- `JWT_EXPIRATION_MS`
- `FRONTEND_URL`
- `GOOGLE_OAUTH_CLIENT_ID`
- `GOOGLE_OAUTH_CLIENT_SECRET`
- `GOOGLE_OAUTH_REDIRECT_URI`
- `GROQ_API_KEY`
- `GOOGLE_API_KEY`
- `CLOUDINARY_CLOUD_NAME`
- `CLOUDINARY_API_KEY`
- `CLOUDINARY_API_SECRET`
- `AUTOMATION_QUOTE_WEBHOOK_ENABLED`
- `AUTOMATION_QUOTE_WEBHOOK_URL`
- `AUTOMATION_QUOTE_WEBHOOK_SECRET`

The RAG vector store requires a PostgreSQL database with pgvector available and `GOOGLE_API_KEY` for Gemini embeddings. The Spring AI configuration initializes the vector-store schema, uses 384-dimensional embeddings, cosine distance, and an HNSW index. Re-index all workers after switching embedding models; vectors generated by different models must not be mixed, even when their dimensions match. Review Google's data-use terms and configure an appropriate API tier before sending production worker or customer text to the embedding service.

The backend Docker image uses Java 25, runs as a dedicated non-root user, and includes a container healthcheck against the active-categories endpoint. Deploy it only after database migrations and required environment variables are available.

Never commit credentials or environment files to source control.

## Planned Enhancements

- Real-time in-app messaging
- Integrated payment gateway
- Advanced booking and scheduling calendar
- Dispute resolution center
