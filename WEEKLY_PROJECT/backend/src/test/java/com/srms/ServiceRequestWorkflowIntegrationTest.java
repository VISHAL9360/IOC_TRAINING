package com.srms;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.srms.dto.AuthDto;
import com.srms.dto.ServiceRequestDto;
import com.srms.entity.Category;
import com.srms.entity.SlaPolicy;
import com.srms.entity.Subcategory;
import com.srms.entity.User;
import com.srms.enums.AccountStatus;
import com.srms.enums.Priority;
import com.srms.enums.RequestStatus;
import com.srms.enums.Role;
import com.srms.repository.*;
import com.srms.scheduler.SlaMonitorScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ServiceRequestWorkflowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SlaPolicyRepository slaPolicyRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private SubcategoryRepository subcategoryRepository;
    @Autowired private ServiceRequestRepository requestRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private RefreshTokenRepository refreshTokenRepository;
    @Autowired private PasswordResetTokenRepository passwordResetTokenRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private SlaMonitorScheduler slaMonitorScheduler;

    private User admin;
    private User agent;
    private User customer1;
    private User customer2;
    private Category category;
    private Subcategory subcategory;

    @BeforeEach
    void setupFixtures() {
        notificationRepository.deleteAll();
        auditLogRepository.deleteAll();
        requestRepository.deleteAll();
        subcategoryRepository.deleteAll();
        categoryRepository.deleteAll();
        slaPolicyRepository.deleteAll();
        passwordResetTokenRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();

        admin = createUser("Admin User", "admin@test.local", Role.ADMIN);
        agent = createUser("Agent One", "agent@test.local", Role.SUPPORT_AGENT);
        customer1 = createUser("Customer One", "cust1@test.local", Role.CUSTOMER);
        customer2 = createUser("Customer Two", "cust2@test.local", Role.CUSTOMER);

        SlaPolicy highPolicy = new SlaPolicy();
        highPolicy.setPriority(Priority.HIGH);
        highPolicy.setResponseTimeMinutes(30);
        highPolicy.setResolutionTimeMinutes(240);
        highPolicy.setActive(true);
        highPolicy = slaPolicyRepository.save(highPolicy);

        category = new Category();
        category.setName("IT & Network");
        category.setDescription("Network and workstation support");
        category.setActive(true);
        category.setDefaultSlaPolicy(highPolicy);
        category = categoryRepository.save(category);

        subcategory = new Subcategory();
        subcategory.setCategory(category);
        subcategory.setName("VPN Access");
        subcategory.setActive(true);
        subcategory = subcategoryRepository.save(subcategory);
    }

    @Test
    void fullEndToEndRequestLifecycleAndRbacEnforcement() throws Exception {
        String cust1Token = loginAndGetToken("cust1@test.local");
        String cust2Token = loginAndGetToken("cust2@test.local");
        String agentToken = loginAndGetToken("agent@test.local");
        String adminToken = loginAndGetToken("admin@test.local");

        // 1. Customer1 creates request
        ServiceRequestDto.CreateRequest createReq = new ServiceRequestDto.CreateRequest();
        createReq.setTitle("VPN tunnel keeps dropping");
        createReq.setDescription("Client disconnects every 15 minutes on home fiber.");
        createReq.setCategoryId(category.getId());
        createReq.setSubcategoryId(subcategory.getId());
        createReq.setPriority(Priority.HIGH);
        createReq.setLocation("Austin Remote");

        MvcResult createRes = mockMvc.perform(post("/api/requests")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestNumber", startsWith("SR-")))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.slaDeadline", notNullValue()))
                .andReturn();

        Long requestId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Customer2 cannot access Customer1's request
        mockMvc.perform(get("/api/requests/" + requestId)
                        .header("Authorization", "Bearer " + cust2Token))
                .andExpect(status().isForbidden());

        // 3. Customer1 cannot access Admin endpoints
        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/dashboard/admin")
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isForbidden());

        // 4. Admin assigns request to agent
        ServiceRequestDto.AssignAgentRequest assignReq = new ServiceRequestDto.AssignAgentRequest();
        assignReq.setAgentId(agent.getId());
        assignReq.setRemarks("Assigning to network specialist");

        mockMvc.perform(patch("/api/requests/" + requestId + "/assign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assignReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedAgentId").value(agent.getId()));

        // 5. Invalid status transition rejected (ASSIGNED -> CLOSED)
        ServiceRequestDto.StatusUpdateRequest invalidTransition = new ServiceRequestDto.StatusUpdateRequest();
        invalidTransition.setStatus(RequestStatus.CLOSED);
        mockMvc.perform(patch("/api/requests/" + requestId + "/status")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidTransition)))
                .andExpect(status().isBadRequest());

        // 6. Agent transitions ASSIGNED -> IN_PROGRESS
        ServiceRequestDto.StatusUpdateRequest inProgress = new ServiceRequestDto.StatusUpdateRequest();
        inProgress.setStatus(RequestStatus.IN_PROGRESS);
        inProgress.setRemarks("Checking gateway logs");
        mockMvc.perform(patch("/api/requests/" + requestId + "/status")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(inProgress)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.firstResponseAt", notNullValue()));

        // 7. Agent posts public comment + internal note; Customer cannot post internal note
        ServiceRequestDto.CreateCommentRequest publicComment = new ServiceRequestDto.CreateCommentRequest();
        publicComment.setComment("Investigating concentrator timeout");
        publicComment.setInternalNote(false);
        mockMvc.perform(post("/api/requests/" + requestId + "/comments")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(publicComment)))
                .andExpect(status().isCreated());

        ServiceRequestDto.CreateCommentRequest internalNote = new ServiceRequestDto.CreateCommentRequest();
        internalNote.setComment("Internal debug: MTU mismatch on node 2");
        internalNote.setInternalNote(true);
        mockMvc.perform(post("/api/requests/" + requestId + "/comments")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(internalNote)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/requests/" + requestId + "/comments")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(internalNote)))
                .andExpect(status().isForbidden());

        // Verify Customer sees 1 comment, Agent sees 2 comments
        mockMvc.perform(get("/api/requests/" + requestId)
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comments", hasSize(1)))
                .andExpect(jsonPath("$.comments[0].internalNote").value(false));

        mockMvc.perform(get("/api/requests/" + requestId)
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.comments", hasSize(2)));

        // 8. File attachment upload (valid .txt allowed, .exe rejected)
        MockMultipartFile validFile = new MockMultipartFile(
                "file", "vpn-log.txt", "text/plain", "IKEv2 session log".getBytes());
        mockMvc.perform(multipart("/api/requests/" + requestId + "/attachments")
                        .file(validFile)
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("vpn-log.txt"));

        MockMultipartFile badFile = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "MZ".getBytes());
        mockMvc.perform(multipart("/api/requests/" + requestId + "/attachments")
                        .file(badFile)
                        .header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isBadRequest());

        // 9. Agent resolves request
        ServiceRequestDto.ResolveRequest resolveReq = new ServiceRequestDto.ResolveRequest();
        resolveReq.setResolutionNotes("Updated VPN gateway keepalive interval.");
        mockMvc.perform(post("/api/requests/" + requestId + "/resolve")
                        .header("Authorization", "Bearer " + agentToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(resolveReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.eligibleForReopen").value(true));

        // 10. Customer submits feedback
        ServiceRequestDto.CreateFeedbackRequest fbReq = new ServiceRequestDto.CreateFeedbackRequest();
        fbReq.setRating(5);
        fbReq.setComments("Fast and thorough fix!");
        mockMvc.perform(post("/api/requests/" + requestId + "/feedback")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(fbReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));

        // 11. Customer reopens request
        ServiceRequestDto.ReopenRequest reopenReq = new ServiceRequestDto.ReopenRequest();
        reopenReq.setReason("Issue recurred after sleep mode");
        mockMvc.perform(post("/api/requests/" + requestId + "/reopen")
                        .header("Authorization", "Bearer " + cust1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reopenReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.reopenCount").value(1));

        // 12. Dashboards, Reports, Notifications, CSV Export
        mockMvc.perform(get("/api/dashboard/admin").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRequests").value(1));

        mockMvc.perform(get("/api/dashboard/agent").header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.assignedRequests").value(1));

        mockMvc.perform(get("/api/dashboard/customer").header("Authorization", "Bearer " + cust1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSubmitted").value(1));

        mockMvc.perform(get("/api/reports/requests").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRequests").value(1))
                .andExpect(jsonPath("$.avgCustomerRating").value(5.0));

        mockMvc.perform(get("/api/requests/export").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("VPN tunnel keeps dropping")));

        // Verify notifications persisted for agent & customer
        MvcResult notifRes = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + agentToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount", greaterThanOrEqualTo(1)))
                .andReturn();
        assertTrue(objectMapper.readTree(notifRes.getResponse().getContentAsString())
                .get("notifications").get("totalElements").asInt() >= 1);

        // Verify SLA scheduler executes cleanly
        assertDoesNotThrow(() -> slaMonitorScheduler.monitorSlaDeadlines());
    }

    private User createUser(String name, String email, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setPassword(passwordEncoder.encode("Password@123"));
        u.setRole(role);
        u.setAccountStatus(AccountStatus.ACTIVE);
        return userRepository.save(u);
    }

    private String loginAndGetToken(String email) throws Exception {
        AuthDto.LoginRequest login = new AuthDto.LoginRequest();
        login.setEmail(email);
        login.setPassword("Password@123");
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(login)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("accessToken").asText();
    }
}
