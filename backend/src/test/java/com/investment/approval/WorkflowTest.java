package com.investment.approval;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.*;
import org.springframework.transaction.event.TransactionalEventListener;
import java.util.concurrent.*;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WorkflowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ApplicationRepository applications;
    @Autowired DecisionRepository decisions;
    @Autowired CostCenterRepository centers;
    @Autowired EventCapture capture;
    long category, center, wrongCenter;

    @TestConfiguration
    static class Config {
        @Bean EventCapture capture() { return new EventCapture(); }
    }
    static class EventCapture {
        final List<FinalizedEvent> events = new CopyOnWriteArrayList<>();
        @TransactionalEventListener
        public void onFinalized(FinalizedEvent event) { events.add(event); }
    }

    @BeforeEach void reset() {
        decisions.deleteAllInBatch();
        applications.deleteAllInBatch();
        capture.events.clear();
        // Retrieve reference IDs dynamically; tests work for fresh H2 and PostgreSQL.
        category = findCategoryId("Software");
        center = findCenterId("Software");
        wrongCenter = findCenterId("Facilities");
    }

    @Autowired ReferenceController reference;

    private long findCategoryId(String name) {
        return reference.categories().stream()
            .filter(c -> reference.centers(c.id()).stream().anyMatch(x -> x.name().equals(name)))
            .findFirst().orElseThrow().id();
    }
    private long findCenterId(String name) {
        return reference.categories().stream().flatMap(c -> reference.centers(c.id()).stream())
            .filter(c -> c.name().equals(name)).findFirst().orElseThrow().id();
    }

    private String payload(String amount, long centerId) {
        return """
            {"title":"Laptop","description":"IT equipment","amount":%s,"currency":"EUR",
             "categoryId":%d,"costCenterId":%d}
            """.formatted(amount, category, centerId);
    }
    private long create(String amount) throws Exception {
        var result = mvc.perform(post("/api/applications").with(user("requester1").roles("REQUESTER")).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(payload(amount, center)))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"))
            .andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }
    private ResultActions decision(long id, String who, String choice) throws Exception {
        return mvc.perform(post("/api/applications/{id}/decisions", id)
            .with(user(who).roles("APPROVER")).with(csrf()).contentType(MediaType.APPLICATION_JSON)
            .content("{\"decision\":\"" + choice + "\",\"comment\":\"reviewed\"}"));
    }

    @Test void approvalsProgressAndFinalizeExactlyOnce() throws Exception {
        long id = create("1000.01");
        decision(id, "approver1", "APPROVE").andExpect(status().isOk())
            .andExpect(jsonPath("$.requiredApprovers").value(2))
            .andExpect(jsonPath("$.status").value("PENDING"));
        assertTrue(capture.events.isEmpty());
        decision(id, "approver1", "APPROVE").andExpect(status().isConflict());
        decision(id, "approver2", "APPROVE").andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPROVED"))
            .andExpect(jsonPath("$.decisions.length()").value(2));
        decision(id, "approver3", "REJECT").andExpect(status().isConflict());
        assertEquals(1, capture.events.size());
        assertEquals(Status.APPROVED, capture.events.getFirst().status());
    }

    @Test void rejectionIsTerminalEvenAfterApproval() throws Exception {
        long id = create("3000");
        decision(id, "approver1", "APPROVE").andExpect(status().isOk());
        decision(id, "approver2", "REJECT").andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REJECTED"))
            .andExpect(jsonPath("$.approvalCount").value(1));
        decision(id, "approver3", "APPROVE").andExpect(status().isConflict());
        assertEquals(1, capture.events.size());
        assertEquals(Status.REJECTED, capture.events.getFirst().status());
    }

    @Test void validatesAmountAndCategory() throws Exception {
        for (String invalid : List.of("0", "-1", "12.345")) {
            mvc.perform(post("/api/applications").with(user("requester1").roles("REQUESTER")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(payload(invalid, center)))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/applications").with(user("requester1").roles("REQUESTER")).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(payload("100", wrongCenter)))
            .andExpect(status().isBadRequest());
        assertEquals(0, applications.count());
    }

    @Test void enforcesAuthenticationRolesOwnershipAndCsrf() throws Exception {
        long id = create("1000");
        mvc.perform(get("/api/applications")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/applications/{id}", id).with(user("requester2").roles("REQUESTER")))
            .andExpect(status().isNotFound());
        mvc.perform(post("/api/applications/{id}/decisions", id).with(user("requester1").roles("REQUESTER")).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"APPROVE\"}"))
            .andExpect(status().isForbidden());
        decision(id, "requester1", "APPROVE").andExpect(status().isForbidden());
        mvc.perform(post("/api/applications").with(user("approver1").roles("APPROVER")).with(csrf())
            .contentType(MediaType.APPLICATION_JSON).content(payload("100", center)))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/applications").with(user("requester1").roles("REQUESTER"))
            .contentType(MediaType.APPLICATION_JSON).content(payload("100", center)))
            .andExpect(status().isForbidden());
    }

    @Test void listFiltersAndPagesWithoutLeakingOtherRequests() throws Exception {
        long id = create("1000");
        create("2000");
        decision(id, "approver1", "APPROVE").andExpect(status().isOk());
        mvc.perform(get("/api/applications?status=PENDING&size=1").with(user("approver1").roles("APPROVER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
            .andExpect(jsonPath("$.content[0].status").value("PENDING"));
        mvc.perform(get("/api/applications?size=1&page=1").with(user("requester1").roles("REQUESTER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
            .andExpect(jsonPath("$.content.length()").value(1));
        mvc.perform(get("/api/applications").with(user("requester2").roles("REQUESTER")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test void simultaneousFinalApprovalsDoNotDuplicateEvents() throws Exception {
        long id = create("1000");
        var gate = new CountDownLatch(1);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var a = pool.submit(() -> { gate.await(); return decision(id, "approver1", "APPROVE")
                .andReturn().getResponse().getStatus(); });
            var b = pool.submit(() -> { gate.await(); return decision(id, "approver2", "APPROVE")
                .andReturn().getResponse().getStatus(); });
            gate.countDown();
            assertEquals(List.of(200, 409), java.util.stream.Stream.of(a.get(20, TimeUnit.SECONDS),
                b.get(20, TimeUnit.SECONDS)).sorted().toList());
        }
        assertEquals(1, decisions.count());
        assertEquals(1, capture.events.size());
    }

    @Test void browserSessionLoginRefreshesCsrfAndAllowsMutation() throws Exception {
        var before = mvc.perform(get("/api/csrf")).andExpect(status().isOk()).andReturn();
        var session = (MockHttpSession) before.getRequest().getSession(false);
        var token = json.readTree(before.getResponse().getContentAsString()).get("token").asText();
        var loggedIn = mvc.perform(post("/api/login").session(session)
            .header("X-CSRF-TOKEN", token).contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .param("username", "requester1").param("password", "local-demo-password"))
            .andExpect(status().isNoContent()).andReturn();
        session = (MockHttpSession) loggedIn.getRequest().getSession(false);
        var after = mvc.perform(get("/api/csrf").session(session)).andExpect(status().isOk()).andReturn();
        token = json.readTree(after.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/me").session(session)).andExpect(status().isOk())
            .andExpect(jsonPath("$.username").value("requester1"));
        mvc.perform(post("/api/applications").session(session).header("X-CSRF-TOKEN", token)
            .contentType(MediaType.APPLICATION_JSON).content(payload("100", center)))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/logout").session(session).header("X-CSRF-TOKEN", token))
            .andExpect(status().isNoContent());
    }
}
