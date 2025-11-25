# Implementation Plan

- [-] 1. Fix Compilation Errors





  - Fix all syntax errors and missing imports to enable successful compilation
  - _Requirements: 1.1, 1.2, 1.3, 1.4, 1.5_

- [x] 1.1 Fix WorkflowService imports









  - Add missing imports: `import java.util.List;` and `import com.kfokam48.signUpManager.entity.Document;`
  - Verify compilation succeeds
  - _Requirements: 1.2_

- [x] 1.2 Fix DocumentService typo







  - Correct line 186: change `if (hasS suspiciousMetadata(filePath))` to `if (hasSuspiciousMetadata(filePath))`
  - Verify compilation succeeds
  - _Requirements: 1.3_


- [x] 1.3 Verify complete compilation








  - Run `mvn clean compile` and ensure no errors
  - Run `mvn clean package` and verify JAR is created
  - _Requirements: 1.1, 1.5_


- [x] 2. Implement Rate Limiting Infrastructure



  - Create rate limiting filter, service, and configuration
  - _Requirements: 3.1, 3.2, 3.3, 3.4, 3.5, 3.6, 3.7, 3.8_


- [x] 2.1 Create RateLimitingFilter










  - Implement OncePerRequestFilter to intercept requests
  - Extract client key (IP + user ID if authenticated)
  - Check rate limit and return 429 if exceeded
  - Add Retry-After header to rate-limited responses
  - _Requirements: 3.1, 3.2, 3.3_




- [x] 2.2 Enhance RateLimitService with Redis






  - Add Redis-based rate limiting with configurable limits per endpoint
  - Implement automatic counter expiration
  - Add support for different limits per endpoint type
  - Implement admin exemptions

  - _Requirements: 3.4, 3.5, 3.6, 3.7_


-

- [x] 2.3 Configure rate limits for endpoints




  - Set authentication endpoints: 5 req/min
  - Set registration endpoint: 3 req/min
  - Set document upload: 10 req/hour


  - Set default: 100 req/min
  - _Requirements: 3.1, 3.8_

- [ ] 2.4 Register RateLimitingFilter in SecurityConfig


  - Add filter to security filter chain
  - Configure filter order
  - _Requirements: 3.1_

- [ ]* 2.5 Write property test for rate limit enforcement
  - **Property 6: Rate Limit Enforcement**
  - **Validates: Requirements 3.1, 3.2**

- [ ]* 2.6 Write property test for rate limit reset
  - **Property 9: Rate Limit Counter Reset**
  - **Validates: Requirements 3.6**

- [ ]* 2.7 Write property test for admin exemptions
  - **Property 8: Admin Rate Limit Exemption**
  - **Validates: Requirements 3.5**

- [ ]* 2.8 Write property test for upload rate limiting
  - **Property 10: Upload Rate Limiting**
  - **Validates: Requirements 3.8**

- [x] 3. Implement Antivirus Integration



  - Create antivirus service, ClamAV client, and scan logging
  - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5, 4.6, 4.7, 4.8_

- [ ] 3.1 Create AntivirusScanLog entity





  - Define entity with all required fields (inscriptionId, documentId, userId, filename, scanTimestamp, clean, status, virusSignature, antivirusVersion, scanDetails)
  - Create repository interface
  - _Requirements: 4.8_
-

- [x] 3.2 Create ClamAVClient






  - Implement INSTREAM protocol for ClamAV
  - Handle connection, data sending, and response parsing
  - Extract virus signature from response
  - _Requirements: 4.1, 4.2_


- [x] 3.3 Create AntivirusService






  - Implement scanFile method with ClamAV integration
  - Handle virus detection (delete file, log, notify)
  - Handle scan failures (reject file)
  - Log all scan results
  - _Requirements: 4.1, 4.2, 4.3, 4.4, 4.5, 4.8_


- [x] 3.4 Integrate antivirus scan into DocumentService





  - Add antivirus scan before cloud storage upload
  - Reject files if virus detected or scan fails
  - Proceed with normal processing for clean files
  - _Requirements: 4.1, 4.6_
-

- [x] 3.5 Add antivirus configuration properties






  - Add `app.antivirus.enabled`, `app.antivirus.clamav.host`, `app.antivirus.clamav.port` to application.properties
  - Document configuration in README
  - _Requirements: 4.7_

- [ ]* 3.6 Write property test for virus detection
  - **Property 12: Virus Detection and Rejection**
  - **Validates: Requirements 4.2**

- [ ]* 3.7 Write property test for clean file processing
  - **Property 16: Clean File Processing**
  - **Validates: Requirements 4.6**

- [ ]* 3.8 Write property test for scan failure handling
  - **Property 15: Scan Failure Handling**
  - **Validates: Requirements 4.5**

- [ ]* 3.9 Write property test for scan result storage
  - **Property 17: Scan Result Storage**
  - **Validates: Requirements 4.8**
- [x] 4. Optimize Database Queries




- [ ] 4. Optimize Database Queries

  - Eliminate N+1 queries, add caching, use DTO projections
  - _Requirements: 5.1, 5.2, 5.3, 5.4, 5.5, 5.6, 5.7, 5.8_

- [x] 4.1 Create AgentDashboardDTO








  - Define record with all dashboard fields
  - _Requirements: 5.3_
- [x] 4.2 Add optimized queries to AgentRepository



- [x] 4.2 Add optimized queries to AgentRepository



  - Add `findAvailableAgentsWithDetails` with @Query and JOIN FETCH
  - Add @EntityGraph to `findByUsername`
  - Add `getDashboardData` with DTO projection
  - _Requirements: 5.1, 5.2, 5.3_

- [-] 4.3 Refactor AgentService to use optimized queries





  - Update `findBestAgent` to use single query
  - Update `getAgentDashboard` to use DTO projection
  - Remove N+1 query patterns
  - _Requirements: 5.1, 5.2_


- [x] 4.4 Create CacheConfig


  - Configure Redis cache manager
  - Set TTLs per cache: agents (5min), agentDashboard (2min), stats (1min), documents (1h)
  - Configure serialization
  - _Requirements: 5.4_

- [x] 4.5 Add caching annotations to AgentService



  - Add @Cacheable to `findBestAgent` and `getAgentDashboard`
  - Add @CacheEvict to `assignOptimalAgent`
  - _Requirements: 5.4, 5.5_

- [x] 4.6 Add database indexes



  - Add index on Inscription(statut, dateAttribution)
  - Add index on Agent(statut, chargeActuelle)
  - Add index on Document(inscriptionId, status)
  - _Requirements: 5.6_

- [x] 4.7 Add slow query logging



  - Configure Hibernate to log slow queries (>1s)
  - Add custom query interceptor if needed
  - _Requirements: 5.8_

- [ ]* 4.8 Write property test for query optimization
  - **Property 18: Agent Query Optimization**
  - **Validates: Requirements 5.1, 5.2**

- [ ]* 4.9 Write property test for cache effectiveness
  - **Property 19: Cache Effectiveness**
  - **Validates: Requirements 5.4**

- [ ]* 4.10 Write property test for cache invalidation
  - **Property 20: Cache Invalidation**
  - **Validates: Requirements 5.5**

- [ ] 5. Add Comprehensive Unit Tests

  - Write unit tests for all critical services
  - _Requirements: 2.1, 2.3_

- [ ] 5.1 Add jqwik dependency for property-based testing

  - Add jqwik to pom.xml
  - Configure jqwik properties
  - _Requirements: 2.9_

- [ ] 5.2 Write unit tests for WorkflowService

  - Test processWorkflow for all state transitions
  - Test handleSoumise, handlePreValidation, handleControleManuel, handleValidee, handleRejetee
  - Mock dependencies (repositories, email service, notification service)
  - _Requirements: 2.1, 2.4_

- [ ]* 5.3 Write property test for workflow state transitions
  - **Property 2: Workflow State Transitions Validity**
  - **Validates: Requirements 2.4**


- [ ] 5.4 Write unit tests for AgentService
  - Test assignOptimalAgent
  - Test findBestAgent
  - Test calculateAgentScore
  - Test isAgentAvailable
  - Test checkBlockedFiles
  - Test calculateDailyPerformance
  - Mock dependencies
  - _Requirements: 2.1, 2.5_

- [ ]* 5.5 Write property test for agent scoring consistency
  - **Property 3: Agent Scoring Consistency**
  - **Validates: Requirements 2.5**

- [ ] 5.6 Write unit tests for DocumentService

  - Test validateAndStore
  - Test isValidFormat, isValidSize
  - Test performSpecializedAnalysis for each document type
  - Test performOCR
  - Test fraud detection methods
  - Mock dependencies (repository, cloud storage, antivirus)
  - _Requirements: 2.1, 2.6_

- [ ]* 5.7 Write property test for document validation
  - **Property 4: Document Validation Correctness**
  - **Validates: Requirements 2.6**

- [ ] 5.8 Write unit tests for InscriptionService

  - Test creerInscriptionManuelle
  - Test creerDepuisOAuth2
  - Test processInscription
  - Mock dependencies
  - _Requirements: 2.1, 2.7_

- [ ]* 5.9 Write property test for inscription processing
  - **Property 5: Inscription Processing Correctness**
  - **Validates: Requirements 2.7**

- [ ] 5.10 Write unit tests for ChatService

  - Test sendMessage
  - Test joinChat, leaveChat
  - Test blockUser, unblockUser, deleteMessage
  - Mock dependencies
  - _Requirements: 2.1_


- [ ] 5.11 Write unit tests for NotificationService
  - Test sendToUser, sendToAgent, sendToAdmin
  - Test notifyWorkflowChange
  - _Requirements: 2.1_

- [ ] 5.12 Write unit tests for AnalyticsService


  - Test getRealtimeStats
  - Test getHeatmapData
  - Test getCompletionRateByStep
  - Mock repository
  - _Requirements: 2.1_

- [ ] 6. Add Integration Tests

  - Write integration tests for full request-response cycles
  - _Requirements: 2.2_

- [ ] 6.1 Create InscriptionIntegrationTest
  - Test POST /api/inscriptions (create inscription)
  - Test GET /api/inscriptions (list inscriptions)
  - Test PUT /api/inscriptions/{id}/statut (update status)
  - Test workflow processing end-to-end
  - Use @SpringBootTest with test database
  - _Requirements: 2.2_

- [ ] 6.2 Create RateLimitingIntegrationTest

  - Test rate limiting on /api/auth/login
  - Test rate limiting on /api/documents/upload
  - Verify 429 responses and Retry-After headers
  - Test admin exemptions
  - _Requirements: 2.2, 3.1, 3.2, 3.3, 3.5_

- [ ] 6.3 Create AntivirusIntegrationTest
  - Test file upload with clean file
  - Test file upload with EICAR test file
  - Verify virus detection and rejection
  - Verify admin notifications
  - Use embedded ClamAV or mock
  - _Requirements: 2.2, 4.1, 4.2, 4.4_


- [ ] 6.4 Create AgentIntegrationTest
  - Test agent assignment workflow
  - Test agent dashboard endpoint
  - Test agent validation/rejection endpoints
  - Verify database state after operations

 - _Requirements: 2.2_

- [ ] 6.5 Create ChatIntegrationTest
  - Test WebSocket connection
  - Test sending public messages
  - Test sending private messages
  - Test admin moderation
  - _Requirements: 2.2_

- [ ] 7. Measure and Verify Test Coverage
  - Run tests and generate coverage reports
  - _Requirements: 2.3_

- [ ] 7.1 Configure JaCoCo for coverage reporting
  - Add JaCoCo plugin to pom.xml
  - Configure coverage thresholds (70% line, 60% branch)
  - _Requirements: 2.3_

- [ ] 7.2 Run all tests and generate coverage report
  - Execute `mvn clean test jacoco:report`
  - Review coverage report
  - _Requirements: 2.3_

- [ ]* 7.3 Write property test for test coverage threshold
  - **Property 1: Test Coverage Threshold**
  - **Validates: Requirements 2.3**

- [ ] 7.4 Identify and add tests for uncovered code
  - Review coverage report for gaps
  - Add tests to reach 70% coverage
  - Focus on critical services first
  - _Requirements: 2.3_

- [ ] 8. Final Verification and Documentation
  - Verify all improvements work together
  - _Requirements: All_

- [ ] 8.1 Run full test suite
  - Execute `mvn clean verify`
  - Ensure all tests pass
  - Verify coverage meets threshold
  - _Requirements: 2.3, 2.10_

- [ ] 8.2 Test application startup
  - Start application with `mvn spring-boot:run`
  - Verify no errors in logs
  - Test key endpoints manually
  - _Requirements: 1.1_

- [ ] 8.3 Update README with new features
  - Document rate limiting configuration
  - Document antivirus setup (ClamAV installation)
  - Document caching configuration
  - Document performance improvements
  - _Requirements: All_

- [ ] 8.4 Update application.properties.example
  - Add antivirus configuration properties
  - Add rate limiting configuration
  - Add cache configuration
  - _Requirements: 3.4, 4.7_

- [ ] 9. Checkpoint - Ensure all tests pass
  - Ensure all tests pass, ask the user if questions arise.
