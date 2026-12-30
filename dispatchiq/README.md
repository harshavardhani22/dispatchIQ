# DispatchIQ — AI Logistics Operations Platform

A runnable portfolio starter for shipment tracking, delivery exception management, and a logistics-policy assistant.

## What works
- Shipment dashboard with search, status filters, KPIs, exception queue, shipment detail modal, and event timeline.
- Java 21 + Spring Boot REST API backed by PostgreSQL.
- Create shipment, update status, add shipment events, and view seeded sample data.
- Python FastAPI assistant that retrieves relevant passages from included logistics SOPs and returns source citations. It works without a paid API; set `OPENAI_API_KEY` to enable optional LLM answer generation.
- Rule-based delay-risk estimate (clearly labelled as a baseline, not a trained ML model).
- Docker Compose for the full stack.

## Run it
Prerequisites: Docker Desktop with Docker Compose.

1. Unzip the project.
2. In the project root, run:
   ```bash
   docker compose up --build
   ```
3. Open:
   - Frontend: http://localhost:8080
   - Backend health: http://localhost:8081/actuator/health
   - Backend API docs: http://localhost:8081/swagger-ui/index.html
   - AI service docs: http://localhost:8000/docs

First startup can take several minutes while images and dependencies download.

## Run without Docker (optional)
- PostgreSQL: start a local PostgreSQL instance and set `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`.
- Backend: `cd backend && ./mvnw spring-boot:run` (Windows: `mvnw.cmd spring-boot:run`; if wrapper download is blocked, install Maven and run `mvn spring-boot:run`).
- AI service: `cd ai-service && python -m venv .venv`, activate it, `pip install -r requirements.txt`, then `uvicorn app:app --reload --port 8000`.
- Frontend: serve `frontend/` with any static server; it calls `http://localhost:8081`.

## API endpoints
- `GET /api/shipments`
- `GET /api/shipments/{id}`
- `POST /api/shipments`
- `PATCH /api/shipments/{id}/status`
- `POST /api/shipments/{id}/events`
- `GET /api/shipments/{id}/events`
- `GET /api/metrics`
- `GET /api/exceptions`
- AI service: `POST http://localhost:8000/ask`, `GET /health`, `POST /risk`

## Sample API payloads
Create shipment:
```json
{
  "trackingNumber": "DIQ-24018",
  "origin": "Hyderabad",
  "destination": "Bengaluru",
  "customerName": "Acme Retail",
  "carrier": "BlueDart",
  "expectedDelivery": "2026-10-28",
  "status": "IN_TRANSIT"
}
```
Update status:
```json
{ "status": "DELAYED", "note": "Weather disruption near destination hub" }
```

## Important notes
- This is a portfolio starter, not a production logistics system. It uses demo data and a baseline risk heuristic, not a trained delay-prediction model.
- Authentication, real carrier integrations, map/geocoding, and real-time streaming are intentionally not represented as completed features. Add them before describing them on a resume.
- The RAG assistant uses retrieval over local SOP text and cites retrieved documents. Without `OPENAI_API_KEY`, it returns evidence-based excerpts and a summary template; with a key, it can generate a more natural answer grounded in retrieved passages.
- Do not use real customer, shipment, or company data in a public demo.
