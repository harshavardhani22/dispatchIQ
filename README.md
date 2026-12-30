DispatchIQ — AI-Powered Logistics Operations Platform
DispatchIQ is a portfolio project exploring how a logistics operations team could investigate shipment exceptions, look up delivery policies, and retrieve operational context from a single dashboard.
Project status: prototype / portfolio demo. The measured AI-service results below cover the lexical, in-memory retrieval path. The Spring Boot backend, Docker Compose stack, pgvector semantic retrieval, and live LLM generation were not run during that evaluation. Do not interpret the reported benchmark as production capacity.

Features
- Logistics dashboard with shipment status, exception queue, shipment details, and event history.
- Java Spring Boot REST API and PostgreSQL persistence.
- Python FastAPI AI service for policy question answering.
- Retrieval over logistics standard operating procedures (SOPs), with source excerpts/citations and an insufficient-evidence refusal path.
- Optional OpenAI embeddings and LLM answer generation when configured.
- Lexical retrieval fallback for use without an API key.
- Read-only operational tools for shipment lookup, exception lists, and metrics.
- Rule-based delay-risk baseline. This is a heuristic, not a trained machine-learning model.
- Automated AI-service tests and Locust load-test scripts.
Architecture
```mermaid
flowchart LR
    UI[Operations Dashboard] --> API[Spring Boot REST API]
    API --> DB[(PostgreSQL)]
    UI --> AI[FastAPI AI Service]
    AI --> SOP[Logistics SOP Documents]
    AI -->|Optional embeddings| VDB[(pgvector)]
    AI -->|Optional grounded generation| LLM[OpenAI API]
    AI -->|Read-only lookups| API
```
Tech stack
- Frontend: HTML, CSS, JavaScript
- Backend: Java 21, Spring Boot, REST APIs
- Database: PostgreSQL
- AI service: Python, FastAPI
- Retrieval: lexical fallback; optional OpenAI embeddings with pgvector
- LLM: optional OpenAI API integration
- Testing / deployment: pytest, Locust, Docker Compose
Run locally
Prerequisites
- Docker Desktop with Docker Compose
- An OpenAI API key only if you want to enable embedding-based retrieval and LLM generation
Start the application
1. Extract the repository and open a terminal in the project root.
2. Copy .env.example to .env if you want to configure optional API credentials.
3. Add your API key to .env if using OpenAI features. Never commit .env or API keys.
4. Start the stack:
docker compose up --build
Local URLs
- Dashboard: http://localhost:8080
- Backend health: http://localhost:8081/actuator/health
- Backend API documentation: http://localhost:8081/swagger-ui/index.html
- AI service documentation: http://localhost:8000/docs
- AI service health / mode: http://localhost:8000/health
The first startup may take time while images and dependencies are downloaded. Optional semantic retrieval requires a configured API key, network access, and a working pgvector database. Without credentials, the AI service uses lexical retrieval; it does not generate OpenAI answers.
AI-service evaluation
The following results were reported from the local AI-service evaluation. They are not end-to-end measurements of the complete application.
Measurement	Reported result	Scope / limitation
Automated AI-service tests	53 passed	Uses stubbed backend/LLM services; tests cover validation, hostile input, read-only tool allow-listing, and failure fallbacks
Document corpus	3 SOPs / 9 passages	Small prototype corpus
Retrieval evaluation set	55 questions	Labels were AI-assisted and require independent human review
MRR@5	0.81	Lexical retrieval; preliminary until labels are reviewed
Hit@1	74.5%	Lexical retrieval; preliminary until labels are reviewed
Random-ranking baseline	MRR@5 0.30; Hit@1 13.8%	Baseline reported by the same evaluation
Locust retrieval load test	~98K requests, 0 errors	In-memory lexical retriever only; excludes database and LLM
Reported throughput / latency	~1.4K requests/sec; p95 ≤ 10 ms	2-vCPU VM; local benchmark, not production-scale capacity
Defects documented	6	Includes slow-LLM event-loop blocking and a reported /health stall


Because the relevance labels still need independent review, do not present the retrieval metrics as a human-validated benchmark yet. The Spring backend, Docker deployment, pgvector path, and live LLM generation were not exercised in this evaluation.
Re-run AI-service checks
From the ai-service directory, in a Python environment with the requirements installed:
python -m pip install -r requirements.txt
pytest -q
python evaluation/evaluate_rag.py
Run the available Locust script using the command documented in its source or the evaluation notes. Record the environment and workload with any reported performance results. Do not compare results from different hardware or test configurations as if they were directly equivalent.
API overview
Backend (Spring Boot)
- GET /api/shipments
- GET /api/shipments/{id}
- POST /api/shipments
- PATCH /api/shipments/{id}/status
- POST /api/shipments/{id}/events
- GET /api/shipments/{id}/events
- GET /api/metrics
- GET /api/exceptions
AI service (FastAPI)
- POST /ask — retrieves SOP evidence and can optionally include operational context and LLM generation.
- GET /health — reports the active retrieval/generation mode.
- POST /risk — returns the rule-based delay-risk baseline.
Example request:
{
  "question": "What should we do if a shipment is delayed?",
  "top_k": 4,
  "include_live_data": true
}
Known limitations
- The SOP corpus is small and the retrieval evaluation labels need independent review.
- Reported load-test results apply only to the in-memory retrieval path.
- Full-stack Docker startup, Spring Boot integration, pgvector retrieval, and live LLM generation require separate verification.
- Delay risk is rule-based; no trained ML model or prediction-accuracy claim is included.
- The project uses demo data and does not include live carrier integrations or live GPS.
- The AI assistant's operational tools are read-only; this is not an unrestricted autonomous agent.
- Authentication, production security controls, rate limiting, monitoring, and real-world data privacy safeguards need further work.
Future work
- Independently review the retrieval labels and expand the benchmark.
- Evaluate semantic retrieval and LLM answers separately, including citation correctness and unsupported-answer rate.
- Add integration tests for the Spring Boot API and database.
- Verify Docker Compose startup and service health checks.
- Add CI, structured logging, observability, and security controls.
