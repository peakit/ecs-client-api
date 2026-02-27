# ECS Client API - Directory Structure

## Project Layout

```
ecs-client-api/
│
├── pom.xml                                      ← Maven POM (Dependencies, build config)
│
├── README.md                                    ← Complete documentation
├── QUICK_REFERENCE.md                          ← Quick lookup guide
├── INTEGRATION_GUIDE.md                         ← Integration with orchestration-service
│
├── src/
│   │
│   ├── main/
│   │   ├── java/com/forms/ecs/
│   │   │   │
│   │   │   ├── EcsClientApiApplication.java        ← Spring Boot main class
│   │   │   │   ├── Package: com.forms.ecs
│   │   │   │   ├── Annotation: @SpringBootApplication
│   │   │   │   └── Purpose: Entry point for application startup
│   │   │   │
│   │   │   ├── controller/                         ← REST Controllers (1)
│   │   │   │   └── EcsController.java
│   │   │   │       ├── POST /api/ecs/submit                → submitFormsGeneration()
│   │   │   │       ├── GET /api/ecs/status/{requestId}   → getGenerationStatus()
│   │   │   │       └── GET /api/ecs/health               → health()
│   │   │   │
│   │   │   ├── service/                          ← Business Logic (2)
│   │   │   │   ├── EcsService.java
│   │   │   │   │   ├── Interface with contract
│   │   │   │   │   ├── submitFormsGeneration()
│   │   │   │   │   └── getGenerationStatus()
│   │   │   │   │
│   │   │   │   └── EcsServiceImpl.java
│   │   │   │       ├── Main service implementation
│   │   │   │       ├── Validation logic
│   │   │   │       ├── Coordination with ecs-request-builder
│   │   │   │       ├── Request tracking (in-memory)
│   │   │   │       └── In-memory request status map
│   │   │   │
│   │   │   ├── client/                           ← HTTP Clients (1)
│   │   │   │   └── EcsRequestBuilderClient.java
│   │   │   │       ├── HTTP calls to ecs-request-builder (Port 8888)
│   │   │   │       ├── buildFinalPayload()
│   │   │   │       └── getRequestStatus()
│   │   │   │
│   │   │   ├── dto/                              ← Data Transfer Objects (3)
│   │   │   │   ├── EcsPayload.java
│   │   │   │   │   ├── Incoming payload from orchestration
│   │   │   │   │   ├── Fields: orchestrationId, jurisdiction, forms, etc.
│   │   │   │   │   └── Annotations: @Data, @Builder (Lombok)
│   │   │   │   │
│   │   │   │   ├── EcsGenerationResponse.java
│   │   │   │   │   ├── Response to orchestration service
│   │   │   │   │   ├── Fields: requestId, status, payload, message
│   │   │   │   │   └── Annotations: @Data, @Builder (Lombok)
│   │   │   │   │
│   │   │   │   └── ApiResponse.java
│   │   │   │       ├── Wrapper for all API responses
│   │   │   │       ├── Fields: success, message, data, timestamp
│   │   │   │       └── Generic response container
│   │   │   │
│   │   │   ├── exception/                        ← Custom Exceptions (2)
│   │   │   │   ├── EcsClientApiException.java
│   │   │   │   │   ├── General service errors
│   │   │   │   │   ├── Extends RuntimeException
│   │   │   │   │   └── Thrown by: EcsService, EcsController
│   │   │   │   │
│   │   │   │   └── EcsRequestBuilderException.java
│   │   │   │       ├── ecs-request-builder integration errors
│   │   │   │       ├── Extends RuntimeException
│   │   │   │       └── Thrown by: EcsRequestBuilderClient
│   │   │   │
│   │   │   └── config/                           ← Configuration Classes (1)
│   │   │       └── HttpConfiguration.java
│   │   │           ├── RestTemplate bean configuration
│   │   │           ├── Connection timeout: 10 seconds
│   │   │           ├── Read timeout: 30 seconds
│   │   │           └── BufferingClientHttpRequestFactory
│   │   │
│   │   └── resources/
│   │       └── application.yml
│   │           ├── Server port: 8093
│   │           ├── Service URLs and timeouts
│   │           ├── Logging configuration
│   │           ├── Actuator endpoints
│   │           └── Context path: /api/ecs
│   │
│   └── test/
│       └── java/com/forms/ecs/
│           └── [Test classes - ready for implementation]
│
└── target/
    ├── ecs-client-api-1.0.0.jar                 ← Built JAR (after mvn install)
    ├── classes/                                 ← Compiled classes
    └── maven-archiver/                          ← Maven metadata
```

---

## Statistics

### Java Components
| Type | Count | Files |
|------|-------|-------|
| Controllers | 1 | EcsController.java |
| Services | 1 | EcsServiceImpl.java |
| HTTP Clients | 1 | EcsRequestBuilderClient.java |
| DTOs | 3 | EcsPayload, EcsGenerationResponse, ApiResponse |
| Exceptions | 2 | EcsClientApiException, EcsRequestBuilderException |
| Configuration | 1 | HttpConfiguration.java |
| **Total Java Classes** | **9** | - |

### Documentation Files
| File | Purpose | Audience |
|------|---------|----------|
| README.md | Complete documentation | Developers, Architects |
| QUICK_REFERENCE.md | API quick lookup | Developers |
| INTEGRATION_GUIDE.md | Integration instructions | Integration teams |

### Configuration Files
| File | Purpose |
|------|---------|
| pom.xml | Maven POM with dependencies |
| application.yml | Spring Boot configuration |

---

## Class Dependencies

```
EcsClientApiApplication
├── Spring Boot Application
└── Starts EcsController, EcsService, EcsRequestBuilderClient

EcsController
├── Depends on: EcsService
├── @PostMapping /api/ecs/submit
├── @GetMapping /api/ecs/status/{requestId}
└── @GetMapping /api/ecs/health

EcsService (Interface)
├── defineContract for: submitFormsGeneration(), getGenerationStatus()

EcsServiceImpl
├── Implements: EcsService
├── Depends on: EcsRequestBuilderClient
├── Uses: EcsPayload, EcsGenerationResponse
├── Throws: EcsClientApiException
├── Maintains: In-memory request status map
└── Methods:
    ├── submitFormsGeneration(EcsPayload) → EcsGenerationResponse
    ├── getGenerationStatus(String) → EcsGenerationResponse
    ├── validateEcsPayload(EcsPayload)
    ├── generateRequestId(String)
    └── simulatePubApiSubmission(String, Map)

EcsRequestBuilderClient
├── Depends on: RestTemplate
├── Calls: ecs-request-builder service (8888)
├── Throws: EcsRequestBuilderException
└── Methods:
    ├── buildFinalPayload(EcsPayload) → Map
    └── getRequestStatus(String) → Map

HttpConfiguration
├── Provides: RestTemplate bean
├── Timeout: 10s connect, 30s read
└── Used by: EcsRequestBuilderClient

ApiResponse
├── Wrapper DTO for all API responses
└── Fields: success, message, data, timestamp

EcsPayload
├── Incoming DTO from orchestration service
└── Fields: orchestrationId, jurisdiction, forms, etc.

EcsGenerationResponse
├── Response DTO to orchestration service
└── Fields: requestId, status, payload, message
```

---

## Call Flow

### Request Flow: POST /api/ecs/submit

```
HTTP Request (from orchestration-service:8094)
    ↓
EcsController.submitFormsGeneration(@RequestBody EcsPayload)
    ↓
EcsServiceImpl.submitFormsGeneration(EcsPayload)
    ├─ validateEcsPayload()
    ├─ EcsRequestBuilderClient.buildFinalPayload()
    │   └─ HTTP POST to ecs-request-builder:8888
    ├─ generateRequestId()
    ├─ simulatePubApiSubmission()
    ├─ Store in requestStatusMap
    └─ Return EcsGenerationResponse
        ↓
EcsController returns ApiResponse
    ↓
HTTP Response (to orchestration-service:8094)
```

### Request Flow: GET /api/ecs/status/{requestId}

```
HTTP Request (from orchestration-service:8094)
    ↓
EcsController.getGenerationStatus(@PathVariable String requestId)
    ↓
EcsServiceImpl.getGenerationStatus(String requestId)
    ├─ Check requestStatusMap for cached response
    ├─ If found: return cached
    ├─ If not: EcsRequestBuilderClient.getRequestStatus()
    │   └─ HTTP GET to ecs-request-builder:8888/status/{requestId}
    └─ Return EcsGenerationResponse
        ↓
EcsController returns ApiResponse
    ↓
HTTP Response (to orchestration-service:8094)
```

---

## Port Mappings

| Service | Port | Role |
|---------|------|------|
| ecs-client-api (this) | 8093 | Primary service |
| forms-orchestration-service | 8094 | Upstream caller |
| ecs-request-builder | 8888 | Downstream processor (mocked) |

---

## Configuration Hierarchy

```
application.yml
├── server.port = 8093
├── server.servlet.context-path = /api/ecs
├── spring.application.name = ecs-client-api
├── services.ecs-request-builder.url = http://localhost:8888
├── services.ecs-request-builder.connect-timeout = 10000
├── services.ecs-request-builder.read-timeout = 30000
└── logging
    ├── level.root = INFO
    ├── level.com.forms.ecs = DEBUG
    └── file.name = logs/ecs-client-api.log
```

---

## Endpoints Summary

### 1. Submit Forms for Generation
```
POST /api/ecs/submit
├── Request: EcsPayload (JSON)
├── Response: ApiResponse<EcsGenerationResponse>
└── Status: 200 OK | 500 Internal Server Error
```

### 2. Get Generation Status
```
GET /api/ecs/status/{requestId}
├── Parameter: requestId (path)
├── Response: ApiResponse<EcsGenerationResponse>
└── Status: 200 OK | 500 Internal Server Error
```

### 3. Health Check
```
GET /api/ecs/health
├── Response: ApiResponse (success message)
└── Status: 200 OK
```

---

## Technology Stack

| Component | Version | Purpose |
|-----------|---------|---------|
| Java | 21 | Programming language |
| Spring Boot | 3.5.0 | Framework |
| Spring Web | 3.5.0 | REST support |
| Spring Boot Actuator | 3.5.0 | Health checks |
| Lombok | Latest | Boilerplate reduction |
| Maven | 3.6+ | Build tool |
| Jackson | 2.15+ | JSON processing |

---

## Development Guidelines

### Adding New Endpoints

1. Add method to `EcsService` interface
2. Implement in `EcsServiceImpl`
3. Add `@RequestMapping` in `EcsController`
4. Update `README.md` with endpoint details

### Adding New DTOs

1. Create class in `dto/` package
2. Add Lombok annotations: `@Data`, `@Builder`, `@NoArgsConstructor`, `@AllArgsConstructor`
3. Update service methods to use new DTO
4. Add examples to documentation

### Adding New Exceptions

1. Create class extending `RuntimeException` in `exception/` package
2. Add to service method's throws declaration
3. Update error handling in controller
4. Document in README

### Adding Configuration

1. Add property to `application.yml`
2. Inject using `@Value("${property.name}")`
3. Add validation if needed
4. Update `QUICK_REFERENCE.md` with configuration options

---

## File Size Reference

| Component | Approx Size | Lines |
|-----------|------------|-------|
| EcsController.java | 2.5 KB | 70 |
| EcsServiceImpl.java | 4.0 KB | 110 |
| EcsRequestBuilderClient.java | 3.5 KB | 95 |
| All DTOs combined | 2.0 KB | 60 |
| Exceptions combined | 1.0 KB | 30 |
| HttpConfiguration.java | 1.5 KB | 40 |
| README.md | 15 KB | 450 |
| QUICK_REFERENCE.md | 8 KB | 220 |
| INTEGRATION_GUIDE.md | 12 KB | 380 |
| application.yml | 0.5 KB | 25 |
| pom.xml | 3.0 KB | 90 |

---

## Project Growth Roadmap

### Phase 1: Current (MVP)
- ✅ Basic REST endpoints
- ✅ Payload validation
- ✅ ecs-request-builder integration
- ✅ In-memory request tracking
- ✅ Mock PubAPI submission

### Phase 2: Enhanced
- ⏳ Database integration (request history)
- ⏳ Async processing (message queues)
- ⏳ Request caching
- ⏳ Metrics collection

### Phase 3: Production-Ready
- ⏳ Authentication/Authorization
- ⏳ Rate limiting
- ⏳ Circuit breaker pattern
- ⏳ Monitoring/alerting
- ⏳ Request signing/encryption

---

## Next Service to Create: ecs-request-builder

The ecs-client-api currently calls ecs-request-builder service (mocked), which should be:

- **Service Name**: ecs-request-builder
- **Port**: 8888
- **Purpose**: Build final payload and submit to PubAPI
- **Integration**: Called internally by ecs-client-api

---

**Version**: 1.0.0  
**Status**: Ready for integration and deployment
