# ECS Client API Service

## Overview

The **ECS Client API** is a standalone Spring Boot microservice that acts as a bridge between the Forms Orchestration Service and the ECS (Electronic Capture System) layer. It receives aggregated form data and coordinates with the ECS Request Builder to process forms for generation.

### Key Responsibilities

1. **Receive** form generation requests from the orchestration service
2. **Validate** incoming ECS payloads
3. **Coordinate** with ecs-request-builder for final payload construction
4. **Submit** forms to PubAPI (mocked in development, actual in production)
5. **Track** request status and provide status queries

---

## Service Ports

| Service | Port | Purpose |
|---------|------|---------|
| ecs-client-api | **8093** | Main service (this) |
| forms-orchestration-service | 8094 | Upstream orchestration service |
| ecs-request-builder | 8888 | Downstream builder service (mocked initially) |

---

## Architecture

```
┌──────────────────────────────────────┐
│ Forms Orchestration Service (8094)   │
│ Calls: POST /api/ecs/submit          │
└────────────────┬─────────────────────┘
                 │
                 ▼ (REST HTTP)
┌──────────────────────────────────────┐
│ ECS Client API Service (8093) - THIS │
│                                      │
│ ┌────────────────────────────────┐  │
│ │ EcsController                  │  │
│ │ - POST /api/ecs/submit         │  │
│ │ - GET /api/ecs/status/{id}     │  │
│ │ - GET /api/ecs/health          │  │
│ └────────────────┬───────────────┘  │
│                  ▼                   │
│ ┌────────────────────────────────┐  │
│ │ EcsService                     │  │
│ │ - submitFormsGeneration()      │  │
│ │ - getGenerationStatus()        │  │
│ └────────────────┬───────────────┘  │
│                  ▼                   │
│ ┌────────────────────────────────┐  │
│ │ EcsRequestBuilderClient        │  │
│ │ - buildFinalPayload()          │  │
│ │ - getRequestStatus()           │  │
│ └────────────────┬───────────────┘  │
└────────────────┼──────────────────────┘
                 │
                 ▼ (REST HTTP)
    ┌────────────────────────────┐
    │ ecs-request-builder (8888) │
    │ SEPARATE SERVICE           │
    │                            │
    │ Builds final payload       │
    │ Calls PubAPI               │
    └────────────────────────────┘
```

---

## Quick Start

### 1. Build
```bash
cd ecs-client-api
mvn clean install
```

### 2. Run
```bash
mvn spring-boot:run
# Service will start on http://localhost:8093
```

### 3. Test
```bash
# Health check
curl http://localhost:8093/api/ecs/health

# Submit forms for generation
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
    "contextData": {"key": "value"}
  }'

# Get status
curl http://localhost:8093/api/ecs/status/REQ-ORCH123-ABCD1234
```

---

## API Endpoints

### 1. Submit Forms for Generation
```
POST /api/ecs/submit
Content-Type: application/json

Request Body:
{
  "orchestrationId": "string",    // Required: unique ID from orchestration
  "jurisdiction": "string",        // Required: e.g., "NY"
  "bindStage": "string",          // Required: e.g., "Pre-Bind"
  "tenant": "string",             // Required: e.g., "LM"
  "forms": {                       // Required: form data structure
    "FormName": { "field": "value" }
  },
  "distribute": {                  // Optional: distribution config
    "type": "RENDER_PDF"
  },
  "packageConfig": ["FormName"],  // Optional: packaging config
  "contextData": {}               // Optional: additional context
}

Response (200 OK):
{
  "success": true,
  "message": "Forms generation request submitted successfully",
  "data": {
    "requestId": "REQ-ORCH1234-A1B2C3D4",
    "status": "SUBMITTED",
    "payload": { ... },
    "message": "Forms generation request submitted successfully",
    "timestamp": 1674586800000
  },
  "timestamp": 1674586800000
}
```

### 2. Get Generation Status
```
GET /api/ecs/status/{requestId}

Request Parameters:
- requestId: string (path parameter) - Request ID from submission

Response (200 OK):
{
  "success": true,
  "message": "Status retrieved successfully",
  "data": {
    "requestId": "REQ-ORCH1234-A1B2C3D4",
    "status": "SUBMITTED",
    "message": "Status retrieved",
    "timestamp": 1674586800000
  },
  "timestamp": 1674586800000
}
```

### 3. Health Check
```
GET /api/ecs/health

Response (200 OK):
{
  "success": true,
  "message": "ECS Client API is healthy",
  "timestamp": 1674586800000
}
```

---

## Component Architecture

### Controllers
- **EcsController** (`controller/EcsController.java`)
  - REST endpoints for form submission and status queries
  - Request validation
  - Response formatting

### Services
- **EcsService** (interface)
  - Business logic contract
  
- **EcsServiceImpl** (implementation)
  - Form submission processing
  - Validation logic
  - ecs-request-builder coordination
  - Request tracking

### Clients
- **EcsRequestBuilderClient** (`client/EcsRequestBuilderClient.java`)
  - HTTP communication with ecs-request-builder
  - Payload finalization
  - Status retrieval

### Data Transfer Objects
- **EcsPayload** - Incoming payload structure
- **EcsGenerationResponse** - Response structure
- **ApiResponse** - Wrapper for all API responses

### Exceptions
- **EcsClientApiException** - General service errors
- **EcsRequestBuilderException** - ecs-request-builder integration errors

### Configuration
- **HttpConfiguration** - RestTemplate setup
  - Connect timeout: 10 seconds
  - Read timeout: 30 seconds

---

## Configuration (application.yml)

```yaml
server:
  port: 8093
  servlet:
    context-path: /api/ecs

spring:
  application:
    name: ecs-client-api

services:
  ecs-request-builder:
    url: http://localhost:8888        # Change for deployment
    connect-timeout: 10000
    read-timeout: 30000

logging:
  level:
    com.forms.ecs: DEBUG
  file:
    name: logs/ecs-client-api.log
```

### For Deployment
Update `application.yml` to point to actual services:
```yaml
services:
  ecs-request-builder:
    url: http://ecs-request-builder:8888  # Use service names in Docker/K8s
```

---

## Workflow Example

### Scenario: Forms Generation Request Flow

```
1. ORCHESTRATION SERVICE (8094)
   └─ POST http://localhost:8093/api/ecs/submit
      └─ Payload: EcsPayload {
           orchestrationId: "orch-abc123",
           jurisdiction: "NY",
           forms: {...},
           distribute: {...}
         }

2. ECS CLIENT API (8093) - RECEIVES REQUEST
   └─ EcsController.submitFormsGeneration()
      └─ EcsServiceImpl.submitFormsGeneration()
         ├─ Step 1: Validate payload
         ├─ Step 2: Call EcsRequestBuilderClient.buildFinalPayload()
         │
         3. ECS CLIENT API → ECS REQUEST BUILDER (8888) [INTERNAL CALL]
         │  └─ POST http://localhost:8888/api/request-builder/build
         │     └─ Payload: EcsPayload
         │        └─ Response: { buildPayload, metadata, ... }
         │
         ├─ Step 3: Generate unique requestId: "REQ-ORCH1-ABC123XY"
         ├─ Step 4: Simulate PubAPI submission
         ├─ Step 5: Store request status
         └─ Step 6: Return response to orchestration
            └─ Response: {
                 requestId: "REQ-ORCH1-ABC123XY",
                 status: "SUBMITTED",
                 payload: {...}
               }

4. ORCHESTRATION SERVICE (8094) - RECEIVES RESPONSE
   └─ Stores requestId for tracking
   └─ Can call status endpoint later:
      └─ GET http://localhost:8093/api/ecs/status/REQ-ORCH1-ABC123XY
```

---

## Data Flow

### 1. Request Data Structure (from Orchestration)
```json
{
  "orchestrationId": "orch-abc123",
  "jurisdiction": "NY",
  "bindStage": "Pre-Bind",
  "tenant": "LM",
  "forms": {
    "FormA": {
      "field1": "John",
      "field2": "Doe"
    }
  },
  "distribute": {
    "type": "RENDER_PDF",
    "emailRecipients": ["user@example.com"]
  },
  "packageConfig": {
    "formOrder": ["FormA"]
  },
  "contextData": {
    "policyNumber": "POL123",
    "customerId": "CUST456"
  }
}
```

### 2. Processing Steps
- **Validate**: Check all required fields present
- **Build**: Call ecs-request-builder to finalize structure
- **Generate**: Create unique requestId
- **Submit**: Simulate/perform PubAPI submission
- **Track**: Store request status in memory (replace with DB in production)

### 3. Response Structure
```json
{
  "success": true,
  "message": "Forms generation request submitted successfully",
  "data": {
    "requestId": "REQ-ORCH1-ABC123XY",
    "status": "SUBMITTED",
    "payload": {
      // Finalized payload from ecs-request-builder
    },
    "message": "Forms generation request submitted successfully",
    "timestamp": 1674586800000
  },
  "timestamp": 1674586800000
}
```

---

## Error Handling

### Common Error Scenarios

**1. Invalid Payload**
```
Status: 500 Internal Server Error
Response: {
  "success": false,
  "message": "Error submitting forms for generation: OrchestrationId cannot be blank",
  "timestamp": 1674586800000
}
```

**2. ecs-request-builder Unreachable**
```
Status: 500 Internal Server Error
Response: {
  "success": false,
  "message": "Error submitting forms for generation: Failed to build final payload: Connection refused",
  "timestamp": 1674586800000
}
```

**3. Invalid Request ID**
```
Status: 500 Internal Server Error
Response: {
  "success": false,
  "message": "Error getting status: RequestId cannot be blank",
  "timestamp": 1674586800000
}
```

---

## Integration with Orchestration Service

### From Orchestration Service

The orchestration service calls this service when it reaches Step 6:

```java
// In forms-orchestration-service/EcsClientApiClient.java
public Map<String, Object> submitFormsGeneration(EcsPayload ecsPayload) {
    String url = "http://localhost:8093/api/ecs/submit";
    HttpEntity<EcsPayload> request = new HttpEntity<>(ecsPayload, headers);
    ResponseEntity<Map> response = restTemplate.postForEntity(url, request, Map.class);
    return response.getBody();
}
```

### Expected Call Sequence
1. Orchestration completes steps 1-5
2. Orchestration builds EcsPayload
3. Orchestration calls: `POST http://localhost:8093/api/ecs/submit`
4. This service processes and returns requestId
5. Orchestration returns orchestrationId + requestId to client

---

## Logging

Log files are written to `logs/ecs-client-api.log`

### Log Levels
- `ERROR` - Critical failures (service down, data corruption)
- `WARN` - Recoverable issues (timeout, retry)
- `INFO` - Important events (request submitted, status checked)
- `DEBUG` - Detailed flow (validation steps, internal calls)

---

## Deployment

### Docker Setup

**Dockerfile**
```dockerfile
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY target/ecs-client-api-1.0.0.jar app.jar

EXPOSE 8093

ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Build & Run**
```bash
mvn clean install
docker build -t ecs-client-api:1.0.0 .
docker run -p 8093:8093 \
  -e services.ecs-request-builder.url=http://host.docker.internal:8888 \
  ecs-client-api:1.0.0
```

### Docker Compose
```yaml
version: '3.8'
services:
  ecs-client-api:
    build: ./ecs-client-api
    ports:
      - "8093:8093"
    environment:
      - services.ecs-request-builder.url=http://ecs-request-builder:8888
    depends_on:
      - ecs-request-builder
    
  ecs-request-builder:
    build: ./ecs-request-builder  # Not yet created
    ports:
      - "8888:8888"
```

---

## Testing

### Unit Tests (Ready for Implementation)
```bash
mvn test
```

### Integration Tests (Ready for Implementation)
```bash
mvn verify
```

### Manual Testing
```bash
# Start service
mvn spring-boot:run

# In another terminal, run tests
./scripts/test-api.sh
```

---

## Future Enhancements

1. **Database Integration**
   - Replace in-memory request tracking with persistent database
   - Track request history and analytics

2. **Async Processing**
   - Use message queues for form submissions
   - Implement webhooks for status notifications

3. **Caching**
   - Cache request builder responses
   - Implement request deduplication

4. **Monitoring**
   - Add metrics collection
   - Integrate with monitoring tools

5. **Error Recovery**
   - Implement retry logic
   - Add circuit breaker pattern

6. **Security**
   - Add authentication/authorization
   - Implement rate limiting
   - Add request signing

---

## Tech Stack

- **Java**: 21
- **Spring Boot**: 3.5.0
- **Spring Web**: REST APIs
- **Spring Boot Actuator**: Health checks
- **Lombok**: Boilerplate reduction
- **Apache Commons**: Utility functions
- **Maven**: Build tool

---

## Notes

- **ecs-request-builder URL**: Currently points to `http://localhost:8888`. Update `application.yml` for deployment.
- **Request Tracking**: Currently uses in-memory Map. For production, implement persistent storage.
- **PubAPI Submission**: Currently mocked with sleep simulation. Replace with actual PubAPI client.
- **Authentication**: Not yet implemented. Add OAuth2/JWT in production.

---

**Version**: 1.0.0  
**Last Updated**: January 2026  
**Status**: Ready for integration with forms-orchestration-service
