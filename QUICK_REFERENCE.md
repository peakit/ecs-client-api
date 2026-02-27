# ECS Client API - Quick Reference

## Service Details
- **Service Name**: ECS Client API
- **Port**: 8093
- **Context Path**: /api/ecs
- **Java Version**: 21
- **Framework**: Spring Boot 3.5.0

## Quick Start
```bash
# Build
cd ecs-client-api
mvn clean install

# Run
mvn spring-boot:run

# Service starts on http://localhost:8093
```

## API Endpoints

| Method | Endpoint | Purpose |
|--------|----------|---------|
| POST | `/api/ecs/submit` | Submit forms for generation |
| GET | `/api/ecs/status/{requestId}` | Get generation status |
| GET | `/api/ecs/health` | Health check |

## Test Examples

### Submit Forms
```bash
curl -X POST http://localhost:8093/api/ecs/submit \
  -H "Content-Type: application/json" \
  -d '{
    "orchestrationId": "orch-12345",
    "jurisdiction": "NY",
    "bindStage": "Pre-Bind",
    "tenant": "LM",
    "forms": {"FormA": {"field1": "value1"}},
    "distribute": {"type": "RENDER_PDF"},
    "packageConfig": ["FormA"],
    "contextData": {}
  }'
```

### Check Status
```bash
curl http://localhost:8093/api/ecs/status/REQ-ORCH1-ABC123XY
```

### Health Check
```bash
curl http://localhost:8093/api/ecs/health
```

## Configuration

Edit `application.yml`:
```yaml
services:
  ecs-request-builder:
    url: http://localhost:8888  # Change for deployment
    connect-timeout: 10000
    read-timeout: 30000

logging:
  level:
    com.forms.ecs: DEBUG
```

## Components

| Component | Purpose |
|-----------|---------|
| **EcsController** | REST endpoints |
| **EcsService** | Business logic |
| **EcsRequestBuilderClient** | HTTP calls to ecs-request-builder |
| **EcsPayload** | Request DTO |
| **EcsGenerationResponse** | Response DTO |

## Key Classes

```
com.forms.ecs
├── EcsClientApiApplication        (Main class)
├── controller/
│   └── EcsController
├── service/
│   ├── EcsService (interface)
│   └── EcsServiceImpl
├── client/
│   └── EcsRequestBuilderClient
├── dto/
│   ├── EcsPayload
│   ├── EcsGenerationResponse
│   └── ApiResponse
├── exception/
│   ├── EcsClientApiException
│   └── EcsRequestBuilderException
└── config/
    └── HttpConfiguration
```

## Dependencies

| Service | Port | Purpose |
|---------|------|---------|
| ecs-request-builder | 8888 | Payload builder (internal call) |
| forms-orchestration-service | 8094 | Upstream orchestration service |

## Timeouts

| Parameter | Value |
|-----------|-------|
| Connect Timeout | 10 seconds |
| Read Timeout | 30 seconds |

## Response Format

All responses wrapped in ApiResponse:
```json
{
  "success": true/false,
  "message": "description",
  "data": { ... },
  "timestamp": 1674586800000
}
```

## Error Handling

- **400 Bad Request**: Invalid JSON or missing fields
- **500 Internal Server Error**: Processing error or ecs-request-builder unavailable

## Logging

- **Log File**: `logs/ecs-client-api.log`
- **Level**: INFO (production), DEBUG (development)

## Integration

Called by forms-orchestration-service at Step 6 of the orchestration workflow:
```
Orchestration Service
    ↓
ecs-client-api (this service)
    ↓
ecs-request-builder (separate service)
    ↓
PubAPI (mocked/actual)
```

## File Structure

```
ecs-client-api/
├── pom.xml
├── README.md
├── src/main/java/com/forms/ecs/
│   ├── EcsClientApiApplication.java
│   ├── controller/
│   ├── service/
│   ├── client/
│   ├── dto/
│   ├── exception/
│   └── config/
└── src/main/resources/
    └── application.yml
```

## Build Output

```bash
mvn clean install
# Creates: target/ecs-client-api-1.0.0.jar
```

## Docker

```bash
# Build Docker image
docker build -t ecs-client-api:1.0.0 .

# Run container
docker run -p 8093:8093 \
  -e services.ecs-request-builder.url=http://host.docker.internal:8888 \
  ecs-client-api:1.0.0
```

## Notes

- **Request Tracking**: In-memory storage (replace with DB for production)
- **PubAPI Submission**: Currently mocked (update with actual implementation)
- **ecs-request-builder**: Update URL in `application.yml` for your environment
- **Authentication**: Not implemented (add for production)

---

**Version**: 1.0.0  
**Status**: Ready for integration
