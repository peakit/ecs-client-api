# ECS Client API - Integration Guide

## Overview

The **ecs-client-api** is a separate Spring Boot microservice that the forms-orchestration-service calls at Step 6 of its workflow.

## Architecture

```
┌────────────────────────────────────┐
│ forms-orchestration-service (8094) │
│ ✓ Step 1: Validate                │
│ ✓ Step 2: Fetch Metadata (8090)    │
│ ✓ Step 3: Evaluate Rules (8089)    │
│ ✓ Step 4: Plan Fields (8091)       │
│ ✓ Step 5: Acquire Data (8092)      │
│ ► Step 6: Submit to ECS (8093)    │
└────────────────────────────────────┘
              │
              │ HTTP POST
              ▼
┌────────────────────────────────────┐
│    ecs-client-api (Port 8093)      │
│                                    │
│ POST /api/ecs/submit               │
│  ├─ Validate payload               │
│  ├─ Call ecs-request-builder       │
│  ├─ Generate requestId             │
│  ├─ Simulate PubAPI submission     │
│  └─ Return response                │
└────────────────────────────────────┘
              │
              │ HTTP POST (Internal)
              ▼
┌────────────────────────────────────┐
│ ecs-request-builder (Port 8888)    │
│ (Separate service - not deployed   │
│  by orchestration service)         │
└────────────────────────────────────┘
```

## Setup

### Step 1: Build ecs-client-api

```bash
cd ecs-client-api
mvn clean install
```

### Step 2: Run ecs-client-api

```bash
# Development - Run locally
mvn spring-boot:run

# Production - Use built JAR
java -jar target/ecs-client-api-1.0.0.jar
```

Service will start on: **http://localhost:8093**

### Step 3: Verify Health

```bash
curl http://localhost:8093/api/ecs/health

Response:
{
  "success": true,
  "message": "ECS Client API is healthy"
}
```

### Step 4: Update orchestration-service configuration

The orchestration service is already configured to call ecs-client-api. The `EcsClientApiClient` expects the service at:
- **URL**: http://localhost:8093/api/ecs

No changes needed if running locally on default ports.

---

## Integration Points

### 1. Where orchestration-service calls ecs-client-api

**File**: `forms-orchestration-service/src/main/java/com/forms/orchestration/client/EcsClientApiClient.java`

```java
@Component
public class EcsClientApiClient {
    
    @Value("${services.ecs-client-api.url}")
    private String ecsClientApiUrl;  // http://localhost:8093
    
    public Map<String, Object> submitFormsGeneration(EcsPayload ecsPayload) {
        String url = ecsClientApiUrl + "/api/ecs/submit";
        // Makes HTTP POST to ecs-client-api
        return restTemplate.postForEntity(url, request, Map.class).getBody();
    }
}
```

### 2. Configuration

**File**: `forms-orchestration-service/src/main/resources/application.yml`

```yaml
services:
  ecs-client-api:
    url: http://localhost:8093  # Local development
    # For deployment, use:
    # url: http://ecs-client-api:8093  # Docker/K8s service name
```

### 3. Call Flow

```
OrchestrationController
  ↓
FormOrchestrationRoute (Camel Route)
  ├─ Step 1-5: Process forms
  ├─ Build EcsPayload
  └─ Step 6: Send to EcsIntegrationRoute
      ↓
      EcsIntegrationRoute (Camel Route)
      ├─ Calls EcsClientApiClient.submitFormsGeneration()
      │
      └─ HTTP POST to ecs-client-api/api/ecs/submit
          ↓
          EcsController.submitFormsGeneration()
          ├─ Validates payload
          ├─ Calls EcsService.submitFormsGeneration()
          ├─ Returns EcsGenerationResponse with requestId
          └─ Returns to orchestration service
```

---

## Request/Response Examples

### Request to ecs-client-api

The orchestration service sends this payload at Step 6:

```json
POST http://localhost:8093/api/ecs/submit
Content-Type: application/json

{
  "orchestrationId": "orch-ny-2025-001",
  "jurisdiction": "NY",
  "bindStage": "Pre-Bind",
  "tenant": "LM",
  "forms": {
    "FormA": {
      "firstName": "John",
      "lastName": "Doe",
      "address": "123 Main St"
    }
  },
  "distribute": {
    "type": "RENDER_PDF",
    "emailRecipients": ["agent@company.com"]
  },
  "packageConfig": {
    "formOrder": ["FormA"]
  },
  "contextData": {
    "policyNumber": "POL-2025-001",
    "customerId": "CUST-001"
  }
}
```

### Response from ecs-client-api

```json
200 OK
Content-Type: application/json

{
  "success": true,
  "message": "Forms generation request submitted successfully",
  "data": {
    "requestId": "REQ-ORCH-NY-2025-A1B2C3D4",
    "status": "SUBMITTED",
    "payload": {
      "forms": {...},
      "metadata": {...}
    },
    "message": "Forms generation request submitted successfully",
    "timestamp": 1674586800000
  },
  "timestamp": 1674586800000
}
```

### Orchestration Service receives

The orchestration service extracts `requestId` and includes it in the final response:

```json
{
  "orchestrationId": "orch-ny-2025-001",
  "status": "COMPLETED",
  "applicableForms": ["FormA"],
  "ecsRequestId": "REQ-ORCH-NY-2025-A1B2C3D4",  // From ecs-client-api response
  "processingTimeMs": 2450
}
```

---

## Testing the Integration

### 1. Start all services

**Terminal 1**: ECS Client API
```bash
cd ecs-client-api
mvn spring-boot:run
# Starts on http://localhost:8093
```

**Terminal 2**: Orchestration Service
```bash
cd forms-orchestration-service
mvn spring-boot:run
# Starts on http://localhost:8094
```

### 2. Test the end-to-end flow

```bash
curl -X POST http://localhost:8094/api/orchestration/process \
  -H "Content-Type: application/json" \
  -d '{
    "jurisdiction": "NY",
    "bindStage": "Pre-Bind",
    "tenant": "LM",
    "contextData": {"firstName": "John", "lastName": "Doe"},
    "distributeConfig": {"type": "RENDER_PDF", "emailRecipients": []}
  }'
```

Expected response includes `ecsRequestId`:
```json
{
  "orchestrationId": "orch-12345",
  "status": "COMPLETED",
  "applicableForms": [...],
  "ecsRequestId": "REQ-ORCH-12345-ABC12345",
  "processingTimeMs": 2450
}
```

### 3. Verify ecs-client-api received the request

Check logs in `ecs-client-api/logs/ecs-client-api.log`:
```
INFO: Processing forms generation request: orch-12345
INFO: Calling ecs-request-builder to build final payload
INFO: Simulating PubAPI submission with requestId: REQ-ORCH-12345-ABC12345
INFO: Forms generation request processed successfully
```

---

## Environment Variables

Both services use `application.yml` for configuration.

### ecs-client-api configuration

```yaml
server:
  port: 8093
  servlet:
    context-path: /api/ecs

services:
  ecs-request-builder:
    url: http://localhost:8888        # Change for deployment
    connect-timeout: 10000
    read-timeout: 30000
```

### forms-orchestration-service configuration

```yaml
server:
  port: 8094

services:
  ecs-client-api:
    url: http://localhost:8093        # Change for deployment
```

### For Docker/Kubernetes

Update environment variables:

```yaml
# ecs-client-api
services:
  ecs-request-builder:
    url: http://ecs-request-builder:8888  # Use service name

# forms-orchestration-service
services:
  ecs-client-api:
    url: http://ecs-client-api:8093        # Use service name
```

---

## Docker Compose Setup

Create `docker-compose.yml` in workspace root:

```yaml
version: '3.8'

services:
  ecs-client-api:
    build:
      context: ./ecs-client-api
    ports:
      - "8093:8093"
    environment:
      - services.ecs-request-builder.url=http://ecs-request-builder:8888
    depends_on:
      - ecs-request-builder
    container_name: ecs-client-api

  forms-orchestration-service:
    build:
      context: ./forms-orchestration-service
    ports:
      - "8094:8094"
    environment:
      - services.ecs-client-api.url=http://ecs-client-api:8093
    depends_on:
      - ecs-client-api
      # Add other service dependencies here
    container_name: forms-orchestration-service

  ecs-request-builder:
    # TODO: Create ecs-request-builder service
    image: ecs-request-builder:1.0.0
    ports:
      - "8888:8888"
    container_name: ecs-request-builder
```

Run with:
```bash
docker-compose up -d
```

---

## Troubleshooting

### ecs-client-api not responding

**Problem**: `Connection refused` or timeout

**Solution**:
1. Verify ecs-client-api is running on port 8093
2. Check `application.yml` configuration
3. View logs: `tail -f ecs-client-api/logs/ecs-client-api.log`

### ecs-request-builder not found

**Problem**: `Failed to build final payload: Connection refused`

**Solution**:
1. ecs-request-builder is not running (currently mocked)
2. Update `ecs-client-api/application.yml`:
   ```yaml
   services:
     ecs-request-builder:
       url: http://your-server:8888
   ```

### Payload validation error

**Problem**: `OrchestrationId cannot be blank`

**Solution**:
1. Verify all required fields in EcsPayload
2. Required fields:
   - `orchestrationId` ✓
   - `jurisdiction` ✓
   - `bindStage` ✓
   - `tenant` ✓
   - `forms` ✓

### HTTP timeout

**Problem**: Request times out after 30 seconds

**Solution**:
1. Check ecs-request-builder response time
2. Adjust timeout in `application.yml`:
   ```yaml
   services:
     ecs-request-builder:
       read-timeout: 60000  # 60 seconds
   ```

---

## Performance Considerations

### Current Implementation
- **In-Memory Storage**: Request status stored in HashMap (not persistent)
- **Synchronous Processing**: Requests are processed synchronously
- **Mock PubAPI**: Submission is simulated (100ms delay)

### Production Improvements
1. **Add Database**: Store request history and status
2. **Add Async Processing**: Use message queues for async submission
3. **Add Caching**: Cache ecs-request-builder responses
4. **Add Monitoring**: Integrate with monitoring/metrics collection
5. **Add Circuit Breaker**: Resilience4j for fault tolerance

---

## API Contract

### Input Validation

ecs-client-api validates:
- `orchestrationId` not blank
- `jurisdiction` not blank
- `forms` not null
- Valid JSON structure

### Response Codes

| Code | Meaning |
|------|---------|
| 200 | Success |
| 400 | Bad Request (invalid JSON) |
| 500 | Internal Server Error |

### Supported Jurisdictions

Currently supports any jurisdiction (no restrictions). Examples:
- NY
- CA
- TX
- FL

---

## Next Steps

1. ✅ ecs-client-api service created and ready
2. ⏳ Create ecs-request-builder service (separate project)
3. ⏳ Update orchestration service to use actual ecs-request-builder
4. ⏳ Add database integration for production
5. ⏳ Add authentication/authorization

---

## Support

For issues or questions:
1. Check README.md in ecs-client-api
2. Review QUICK_REFERENCE.md for API details
3. Check logs: `ecs-client-api/logs/ecs-client-api.log`
4. Verify all services running on correct ports

---

**Version**: 1.0.0  
**Last Updated**: January 2026  
**Integration Status**: Ready to integrate with forms-orchestration-service
