# Design Document

## Overview

Ce document décrit l'architecture et la conception détaillée pour l'implémentation des améliorations de priorité haute du backend SignUpManager. Les améliorations couvrent la correction d'erreurs, l'ajout de tests, la sécurité (rate limiting, antivirus), et l'optimisation des performances.

## Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────┐
│                    Controllers                          │
│  + Rate Limiting Interceptor                           │
│  + Request Validation                                   │
└─────────────────────────────────────────────────────────┘
                         ↓
┌─────────────────────────────────────────────────────────┐
│                     Services                            │
│  + Business Logic                                       │
│  + Antivirus Integration                               │
│  + Cache Management                                     │
└─────────────────────────────────────────────────────────┘
                         ↓
┌─────────────────────────────────────────────────────────┐
│                   Repositories                          │
│  + Optimized Queries (@EntityGraph)                    │
│  + DTO Projections                                      │
│  + Batch Fetching                                       │
└─────────────────────────────────────────────────────────┘
                         ↓
┌─────────────────────────────────────────────────────────┐
│              External Services                          │
│  + Redis (Rate Limiting + Cache)                       │
│  + ClamAV (Antivirus)                                  │
│  + Database (H2/PostgreSQL)                            │
└─────────────────────────────────────────────────────────┘
```

## Components and Interfaces

### 1. Compilation Fixes

#### WorkflowService
```java
// Add missing imports
import java.util.List;
import com.kfokam48.signUpManager.entity.Document;
```

#### DocumentService
```java
// Fix typo on line 186
// Before: if (hasS suspiciousMetadata(filePath))
// After: if (hasSuspiciousMetadata(filePath))
```

### 2. Rate Limiting Component

#### RateLimitingFilter
```java
@Component
public class RateLimitingFilter extends OncePerRequestFilter {
    private final RateLimitService rateLimitService;
    
    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String key = getClientKey(request);
        String endpoint = request.getRequestURI();
        
        if (!rateLimitService.allowRequest(key, endpoint)) {
            response.setStatus(429);
            response.setHeader("Retry-After", "60");
            response.getWriter().write("{\"error\":\"Too many requests\"}");
            return;
        }
        
        filterChain.doFilter(request, response);
    }
    
    private String getClientKey(HttpServletRequest request) {
        // Use IP + User ID if authenticated
        String ip = getClientIP(request);
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? ip + ":" + auth.getName() : ip;
    }
}
```

#### RateLimitService (Enhanced)
```java
@Service
public class RateLimitService {
    private final RedisTemplate<String, String> redisTemplate;
    
    private static final Map<String, RateLimitConfig> ENDPOINT_LIMITS = Map.of(
        "/api/auth/login", new RateLimitConfig(5, 60),      // 5 req/min
        "/api/auth/register", new RateLimitConfig(3, 60),   // 3 req/min
        "/api/documents/upload", new RateLimitConfig(10, 3600), // 10 req/hour
        "default", new RateLimitConfig(100, 60)             // 100 req/min
    );
    
    public boolean allowRequest(String key, String endpoint) {
        RateLimitConfig config = getConfigForEndpoint(endpoint);
        String redisKey = "rate_limit:" + endpoint + ":" + key;
        
        Long current = redisTemplate.opsForValue().increment(redisKey);
        
        if (current == 1) {
            redisTemplate.expire(redisKey, config.windowSeconds(), TimeUnit.SECONDS);
        }
        
        return current <= config.maxRequests();
    }
    
    private record RateLimitConfig(int maxRequests, int windowSeconds) {}
}
```

### 3. Antivirus Integration

#### AntivirusService
```java
@Service
@Slf4j
public class AntivirusService {
    
    @Value("${app.antivirus.enabled:true}")
    private boolean antivirusEnabled;
    
    @Value("${app.antivirus.clamav.host:localhost}")
    private String clamavHost;
    
    @Value("${app.antivirus.clamav.port:3310}")
    private int clamavPort;
    
    private final AuditService auditService;
    private final NotificationService notificationService;
    
    public ScanResult scanFile(Path filePath, Long inscriptionId, String userId) {
        if (!antivirusEnabled) {
            log.warn("Antivirus scanning is disabled");
            return new ScanResult(true, "DISABLED", null);
        }
        
        try {
            ClamAVClient clamAV = new ClamAVClient(clamavHost, clamavPort);
            byte[] fileBytes = Files.readAllBytes(filePath);
            
            ScanResult result = clamAV.scan(fileBytes);
            
            if (!result.isClean()) {
                handleVirusDetection(filePath, inscriptionId, userId, result);
            }
            
            logScanResult(filePath, inscriptionId, result);
            return result;
            
        } catch (IOException e) {
            log.error("Antivirus scan failed for file: {}", filePath, e);
            // Fail-safe: reject file if scan fails
            return new ScanResult(false, "SCAN_FAILED", "Unable to scan file");
        }
    }
    
    private void handleVirusDetection(
        Path filePath, 
        Long inscriptionId, 
        String userId, 
        ScanResult result
    ) {
        log.error("VIRUS DETECTED: file={}, inscription={}, user={}, signature={}", 
            filePath, inscriptionId, userId, result.virusSignature());
        
        // Delete infected file immediately
        try {
            Files.deleteIfExists(filePath);
        } catch (IOException e) {
            log.error("Failed to delete infected file: {}", filePath, e);
        }
        
        // Audit log
        auditService.logSecurityIncident(
            "VIRUS_DETECTED",
            userId,
            Map.of(
                "inscriptionId", inscriptionId,
                "filename", filePath.getFileName().toString(),
                "signature", result.virusSignature()
            )
        );
        
        // Notify admins
        notificationService.sendToAdmin(
            String.format("ALERTE SÉCURITÉ: Virus détecté - User: %s, File: %s, Signature: %s",
                userId, filePath.getFileName(), result.virusSignature())
        );
    }
    
    private void logScanResult(Path filePath, Long inscriptionId, ScanResult result) {
        log.info("Antivirus scan completed: file={}, inscription={}, clean={}, signature={}", 
            filePath.getFileName(), inscriptionId, result.isClean(), result.virusSignature());
    }
    
    public record ScanResult(boolean isClean, String status, String virusSignature) {}
}
```

#### ClamAV Client
```java
@Component
public class ClamAVClient {
    private final String host;
    private final int port;
    
    public ClamAVClient(String host, int port) {
        this.host = host;
        this.port = port;
    }
    
    public AntivirusService.ScanResult scan(byte[] data) throws IOException {
        try (Socket socket = new Socket(host, port);
             OutputStream out = socket.getOutputStream();
             InputStream in = socket.getInputStream()) {
            
            // Send INSTREAM command
            out.write("zINSTREAM\0".getBytes());
            out.flush();
            
            // Send file data in chunks
            int chunkSize = 2048;
            for (int i = 0; i < data.length; i += chunkSize) {
                int length = Math.min(chunkSize, data.length - i);
                
                // Send chunk size (4 bytes, network byte order)
                out.write(new byte[]{
                    (byte)(length >> 24),
                    (byte)(length >> 16),
                    (byte)(length >> 8),
                    (byte)length
                });
                
                // Send chunk data
                out.write(data, i, length);
            }
            
            // Send zero-length chunk to signal end
            out.write(new byte[]{0, 0, 0, 0});
            out.flush();
            
            // Read response
            byte[] response = new byte[1024];
            int bytesRead = in.read(response);
            String result = new String(response, 0, bytesRead).trim();
            
            if (result.contains("OK")) {
                return new AntivirusService.ScanResult(true, "CLEAN", null);
            } else if (result.contains("FOUND")) {
                String signature = extractSignature(result);
                return new AntivirusService.ScanResult(false, "INFECTED", signature);
            } else {
                return new AntivirusService.ScanResult(false, "ERROR", result);
            }
        }
    }
    
    private String extractSignature(String response) {
        // Extract virus signature from response like "stream: Eicar-Test-Signature FOUND"
        String[] parts = response.split(":");
        if (parts.length > 1) {
            return parts[1].replace("FOUND", "").trim();
        }
        return "UNKNOWN";
    }
}
```

### 4. Database Query Optimization

#### AgentRepository (Optimized)
```java
@Repository
public interface AgentRepository extends JpaRepository<Agent, Long> {
    
    @Query("""
        SELECT DISTINCT a FROM Agent a
        LEFT JOIN FETCH a.skills s
        LEFT JOIN FETCH a.performances p
        WHERE a.statut = 'ACTIF'
        AND a.chargeActuelle < a.chargeMaximale
        AND (p.date IS NULL OR p.date >= :since)
        """)
    List<Agent> findAvailableAgentsWithDetails(@Param("since") LocalDate since);
    
    @EntityGraph(attributePaths = {"skills", "performances"})
    Agent findByUsername(String username);
    
    // DTO Projection for dashboard
    @Query("""
        SELECT new com.kfokam48.signUpManager.dto.AgentDashboardDTO(
            a.id, a.username, a.nom, a.prenom,
            a.chargeActuelle, a.chargeMaximale,
            COUNT(i.id),
            AVG(p.productivite),
            AVG(f.rating)
        )
        FROM Agent a
        LEFT JOIN Inscription i ON i.agentAssigne = a.username AND i.statut = 'CONTROLE_MANUEL'
        LEFT JOIN AgentPerformance p ON p.agentId = a.id AND p.date >= :since
        LEFT JOIN AgentFeedback f ON f.agentId = a.id
        WHERE a.username = :username
        GROUP BY a.id, a.username, a.nom, a.prenom, a.chargeActuelle, a.chargeMaximale
        """)
    AgentDashboardDTO getDashboardData(
        @Param("username") String username,
        @Param("since") LocalDate since
    );
}
```

#### AgentService (Optimized)
```java
@Service
@RequiredArgsConstructor
@Slf4j
@Cacheable
public class AgentService {
    
    private final AgentRepository agentRepository;
    private final CacheManager cacheManager;
    
    @Cacheable(value = "agents", key = "#inscriptionId")
    public Agent findBestAgent(Inscription inscription) {
        LocalDate since = LocalDate.now().minusDays(30);
        
        // Single query with all data
        List<Agent> availableAgents = agentRepository
            .findAvailableAgentsWithDetails(since);
        
        if (availableAgents.isEmpty()) {
            return null;
        }
        
        // Scoring in memory (no additional queries)
        return availableAgents.stream()
            .max(Comparator.comparingDouble(agent -> 
                calculateAgentScore(agent, inscription)))
            .orElse(null);
    }
    
    @Cacheable(value = "agentDashboard", key = "#username")
    public Map<String, Object> getAgentDashboard(String username) {
        LocalDate since = LocalDate.now().minusDays(30);
        
        // Single query with DTO projection
        AgentDashboardDTO dashboard = agentRepository
            .getDashboardData(username, since);
        
        return Map.of(
            "agent", dashboard.agent(),
            "dossiersEnCours", dashboard.dossiersEnCours(),
            "productiviteMoyenne", dashboard.productiviteMoyenne(),
            "satisfaction", dashboard.satisfaction()
        );
    }
    
    @CacheEvict(value = {"agents", "agentDashboard"}, allEntries = true)
    public void assignOptimalAgent(Long inscriptionId) {
        // ... existing logic
        // Cache is automatically invalidated after assignment
    }
}
```

#### Cache Configuration
```java
@Configuration
@EnableCaching
public class CacheConfig {
    
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
            .entryTtl(Duration.ofMinutes(10))
            .serializeKeysWith(
                RedisSerializationContext.SerializationPair
                    .fromSerializer(new StringRedisSerializer()))
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair
                    .fromSerializer(new GenericJackson2JsonRedisSerializer()));
        
        Map<String, RedisCacheConfiguration> cacheConfigurations = Map.of(
            "agents", config.entryTtl(Duration.ofMinutes(5)),
            "agentDashboard", config.entryTtl(Duration.ofMinutes(2)),
            "stats", config.entryTtl(Duration.ofMinutes(1)),
            "documents", config.entryTtl(Duration.ofHours(1))
        );
        
        return RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(config)
            .withInitialCacheConfigurations(cacheConfigurations)
            .build();
    }
}
```

## Data Models

### DTO for Optimized Queries

```java
public record AgentDashboardDTO(
    Long agentId,
    String username,
    String nom,
    String prenom,
    Integer chargeActuelle,
    Integer chargeMaximale,
    Long dossiersEnCours,
    Double productiviteMoyenne,
    Double satisfaction
) {}
```

### Antivirus Scan Log Entity

```java
@Entity
@Data
public class AntivirusScanLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private Long inscriptionId;
    private Long documentId;
    private String userId;
    private String filename;
    
    @Column(nullable = false)
    private LocalDateTime scanTimestamp;
    
    @Column(nullable = false)
    private Boolean clean;
    
    private String status; // CLEAN, INFECTED, SCAN_FAILED, DISABLED
    private String virusSignature;
    private String antivirusVersion;
    
    @Column(columnDefinition = "TEXT")
    private String scanDetails;
}
```

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system-essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*

### Property 1: Test Coverage Threshold
*For any* service class in the codebase, the unit test coverage should be at least 70% of lines and branches
**Validates: Requirements 2.3**

### Property 2: Workflow State Transitions Validity
*For any* inscription and any attempted state transition, the system should only allow transitions that are valid according to the workflow rules (SOUMISE→PRE_VALIDATION→CONTROLE_MANUEL→VALIDEE/REJETEE)
**Validates: Requirements 2.4**

### Property 3: Agent Scoring Consistency
*For any* two agents with identical attributes (charge, skills, performance, satisfaction), the scoring algorithm should produce the same score
**Validates: Requirements 2.5**

### Property 4: Document Validation Correctness
*For any* uploaded document, the validation process should correctly identify format violations, size violations, and fraud indicators
**Validates: Requirements 2.6**

### Property 5: Inscription Processing Correctness
*For any* valid inscription data, the creation and processing workflow should complete all required steps (email sending, workflow initiation, pre-validation)
**Validates: Requirements 2.7**

### Property 6: Rate Limit Enforcement
*For any* endpoint with rate limiting enabled and any client making requests, when the client exceeds the configured limit, all subsequent requests within the time window should be rejected with HTTP 429
**Validates: Requirements 3.1, 3.2**

### Property 7: Rate Limit Response Headers
*For any* rate-limited request, the response should include a Retry-After header indicating when the client can retry
**Validates: Requirements 3.3**

### Property 8: Admin Rate Limit Exemption
*For any* admin user making requests, the system should apply higher rate limits or exemptions compared to regular users
**Validates: Requirements 3.5**

### Property 9: Rate Limit Counter Reset
*For any* rate-limited client, after the configured time window expires, the request counter should reset and new requests should be allowed
**Validates: Requirements 3.6**

### Property 10: Upload Rate Limiting
*For any* user uploading documents, the system should limit uploads to 10 per hour per user
**Validates: Requirements 3.8**

### Property 11: Antivirus Scan Before Storage
*For any* file upload, the antivirus scan should complete before the file is stored permanently
**Validates: Requirements 4.1**

### Property 12: Virus Detection and Rejection
*For any* file containing a virus signature (including EICAR test), the system should detect it, reject the upload, and return an error message
**Validates: Requirements 4.2**

### Property 13: Virus Detection Logging
*For any* detected virus, the system should log the incident with user ID, filename, and virus signature
**Validates: Requirements 4.3**

### Property 14: Virus Detection Notification
*For any* detected virus, the system should send an immediate notification to administrators
**Validates: Requirements 4.4**

### Property 15: Scan Failure Handling
*For any* antivirus scan that fails, the system should reject the file as a security precaution
**Validates: Requirements 4.5**

### Property 16: Clean File Processing
*For any* clean file that passes antivirus scan, the document processing workflow should proceed normally without errors
**Validates: Requirements 4.6**

### Property 17: Scan Result Storage
*For any* completed antivirus scan, the stored results should include scan timestamp and antivirus engine version
**Validates: Requirements 4.8**

### Property 18: Agent Query Optimization
*For any* agent lookup operation, the number of database queries executed should not exceed 2 (avoiding N+1 query problem)
**Validates: Requirements 5.1, 5.2**

### Property 19: Cache Effectiveness
*For any* frequently accessed data, the system should cache results in Redis with appropriate TTL, and subsequent requests should be served from cache
**Validates: Requirements 5.4**

### Property 20: Cache Invalidation
*For any* cached data, when the underlying data is modified, the cache should be invalidated or updated automatically
**Validates: Requirements 5.5**

### Property 21: Pagination Optimization
*For any* paginated query, the system should load only the requested page of data, not the entire dataset
**Validates: Requirements 5.7**

### Property 22: Slow Query Logging
*For any* database query that exceeds 1 second execution time, the system should log the query for performance analysis
**Validates: Requirements 5.8**

## Error Handling

### Compilation Errors
- All syntax errors must be fixed before deployment
- Missing imports must be added
- Type mismatches must be resolved
- Deprecated API usage should be updated

### Rate Limiting Errors
- Return HTTP 429 with Retry-After header
- Log rate limit violations for monitoring
- Provide clear error messages to clients
- Handle Redis connection failures gracefully (fail-open or fail-closed based on config)

### Antivirus Errors
- Reject files if scan fails (fail-safe approach)
- Log all scan failures for investigation
- Notify admins of repeated scan failures
- Provide user-friendly error messages without exposing technical details

### Database Errors
- Handle connection timeouts with retry logic
- Log slow queries for optimization
- Provide fallback for cache failures
- Use circuit breaker pattern for external services

## Testing Strategy

### Unit Testing Framework
- **JUnit 5**: Main testing framework
- **Mockito**: Mocking framework for dependencies
- **AssertJ**: Fluent assertions
- **jqwik**: Property-based testing

### Property-Based Testing with jqwik

```java
@Property
void agentScoringIsConsistent(@ForAll("agents") Agent agent1, @ForAll("agents") Agent agent2) {
    // If agents have same attributes, scores should be equal
    if (agentsAreEqual(agent1, agent2)) {
        double score1 = agentService.calculateAgentScore(agent1, inscription);
        double score2 = agentService.calculateAgentScore(agent2, inscription);
        assertThat(score1).isEqualTo(score2);
    }
}

@Property
void rateLimitEnforcesMaxRequests(
    @ForAll @IntRange(min = 1, max = 100) int maxRequests,
    @ForAll @IntRange(min = 1, max = 200) int actualRequests
) {
    // Configure rate limit
    rateLimitService.setLimit("test-endpoint", maxRequests, 60);
    
    // Make requests
    int allowed = 0;
    for (int i = 0; i < actualRequests; i++) {
        if (rateLimitService.allowRequest("test-key", "test-endpoint")) {
            allowed++;
        }
    }
    
    // Verify: allowed requests should not exceed max
    assertThat(allowed).isLessThanOrEqualTo(maxRequests);
}

@Property
void workflowTransitionsAreValid(@ForAll("inscriptions") Inscription inscription) {
    StatutInscription currentStatus = inscription.getStatut();
    
    // Try all possible transitions
    for (StatutInscription newStatus : StatutInscription.values()) {
        boolean shouldSucceed = isValidTransition(currentStatus, newStatus);
        
        try {
            workflowService.processWorkflow(inscription.getId(), newStatus);
            assertThat(shouldSucceed).isTrue();
        } catch (IllegalStateException e) {
            assertThat(shouldSucceed).isFalse();
        }
    }
}
```

### Integration Testing

```java
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InscriptionIntegrationTest {
    
    @Autowired
    private MockMvc mockMvc;
    
    @Autowired
    private InscriptionRepository inscriptionRepository;
    
    @Test
    void shouldCreateInscriptionAndProcessWorkflow() throws Exception {
        // Create inscription via API
        mockMvc.perform(post("/api/inscriptions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "nom": "Dupont",
                        "prenom": "Jean",
                        "email": "jean.dupont@example.com",
                        "telephone": "+33612345678"
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.statut").value("SOUMISE"));
        
        // Verify workflow processing
        Inscription inscription = inscriptionRepository.findByEmail("jean.dupont@example.com");
        assertThat(inscription).isNotNull();
        assertThat(inscription.getStatut()).isEqualTo(StatutInscription.SOUMISE);
    }
    
    @Test
    void shouldEnforceRateLimitOnAuthEndpoint() throws Exception {
        // Make 6 requests (limit is 5)
        for (int i = 0; i < 6; i++) {
            ResultActions result = mockMvc.perform(post("/api/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                        {
                            "email": "test@example.com",
                            "password": "password"
                        }
                        """));
            
            if (i < 5) {
                result.andExpect(status().isUnauthorized()); // Wrong credentials
            } else {
                result.andExpect(status().isTooManyRequests()); // Rate limited
            }
        }
    }
}
```

### Test Coverage Goals

- **Overall**: ≥70% line coverage, ≥60% branch coverage
- **Critical Services**: ≥80% coverage
  - WorkflowService
  - AgentService
  - DocumentService
  - InscriptionService
- **Controllers**: ≥70% coverage
- **Repositories**: Integration tests only
- **Entities**: No coverage required (POJOs)

### Performance Testing

```java
@Test
void shouldOptimizeAgentLookupQueries() {
    // Enable query logging
    QueryCountHolder.clear();
    
    // Execute agent lookup
    Agent agent = agentService.findBestAgent(inscription);
    
    // Verify query count
    int queryCount = QueryCountHolder.getGrandTotal().getTotal();
    assertThat(queryCount).isLessThanOrEqualTo(2);
}
```

## Security Considerations

### Rate Limiting Security
- Use Redis for distributed rate limiting
- Implement per-IP and per-user limits
- Add admin exemptions
- Log rate limit violations
- Monitor for DDoS patterns

### Antivirus Security
- Scan all uploaded files before storage
- Delete infected files immediately
- Quarantine suspicious files
- Log all security incidents
- Notify admins of threats
- Keep antivirus signatures updated

### Cache Security
- Don't cache sensitive data (passwords, tokens)
- Use encrypted Redis connections
- Set appropriate TTLs
- Implement cache invalidation on data changes
- Monitor cache hit rates

## Performance Optimization

### Query Optimization Techniques
1. **@EntityGraph**: Fetch associations in single query
2. **DTO Projections**: Load only required fields
3. **Batch Fetching**: Configure hibernate.default_batch_fetch_size
4. **Query Hints**: Use @QueryHints for read-only queries
5. **Indexes**: Add indexes on frequently queried columns

### Caching Strategy
1. **Cache frequently accessed data**: Agent dashboards, stats
2. **Short TTLs for dynamic data**: 1-2 minutes
3. **Longer TTLs for static data**: 1 hour
4. **Cache invalidation**: On data modifications
5. **Cache warming**: Pre-load common queries on startup

### Monitoring
- Log slow queries (>1 second)
- Monitor cache hit rates
- Track rate limit violations
- Measure antivirus scan times
- Alert on performance degradation
