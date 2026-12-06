package com.example.teamdesk;

import com.example.teamdesk.ticket.dto.TicketResponse;
import com.example.teamdesk.ticket.TicketStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class TeamdeskApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17")
                    .withDatabaseName("teamdesk_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Test
    void contextLoads() {
    }

    @Test
    void shouldCreateTicketAndRetrieveItById() throws Exception {
        String requestBody = """
                {
                "title": "Cannot connect to VPN",
                "description": "VPN connection fails when working from home."
                }
                """;

        String createResponseBody = mockMvc.perform(
                        post("/api/tickets")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        TicketResponse createdTicket = jsonMapper.readValue(
                createResponseBody,
                TicketResponse.class
        );

        assertThat(createdTicket.id()).isNotNull().isPositive();
        assertThat(createdTicket.title())
                .isEqualTo("Cannot connect to VPN");
        assertThat(createdTicket.description())
                .isEqualTo("VPN connection fails when working from home.");
        assertThat(createdTicket.status()).isEqualTo(TicketStatus.OPEN);
        String getResponseBody = mockMvc.perform(
                        get("/api/tickets/{id}", createdTicket.id())
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        TicketResponse retrievedTicket = jsonMapper.readValue(
                getResponseBody,
                TicketResponse.class
        );

        assertThat(retrievedTicket).isEqualTo(createdTicket);
    }

    @Test
    void shouldUpdateTicketStatus() throws Exception {
        TicketResponse createdTicket = createTicket();

        assertThat(createdTicket.status())
                .isEqualTo(TicketStatus.OPEN);

        String responseBody = updateStatus(
                createdTicket.id(),
                """
                        {
                            "status": "IN_PROGRESS"
                        }
                        """
        )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        TicketResponse updatedTicket = jsonMapper.readValue(
                responseBody,
                TicketResponse.class
        );

        assertThat(updatedTicket.status())
                .isEqualTo(TicketStatus.IN_PROGRESS);

        assertThat(updatedTicket.id())
                .isEqualTo(createdTicket.id());

        assertThat(updatedTicket.title())
                .isEqualTo(createdTicket.title());

        assertThat(updatedTicket.description())
                .isEqualTo(createdTicket.description());

        TicketResponse retrievedTicket = getTicket(createdTicket.id());

        assertThat(retrievedTicket).isEqualTo(updatedTicket);
    }

    @Test
    void shouldReturnTicketWhenStatusIsUnchanged() throws Exception {
        TicketResponse createdTicket = createTicket();

        String responseBody = updateStatus(
                createdTicket.id(),
                """
                        {
                            "status": "OPEN"
                        }
                        """
        )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        TicketResponse updatedTicket = jsonMapper.readValue(
                responseBody,
                TicketResponse.class
        );

        assertThat(updatedTicket).isEqualTo(createdTicket);

        assertThat(getTicket(createdTicket.id()))
                .isEqualTo(createdTicket);
    }

    @Test
    void shouldRejectInvalidStatusTransition() throws Exception {
        TicketResponse createdTicket = createTicket();

        MvcResult result = updateStatus(
                createdTicket.id(),
                """
                        {
                            "status": "CLOSED"
                        }
                        """
        )
                .andExpect(status().isConflict())
                .andReturn();

        assertProblem(
                result,
                409,
                "Invalid ticket status transition",
                "Cannot change ticket status from OPEN to CLOSED"
        );

        assertThat(getTicket(createdTicket.id()))
                .isEqualTo(createdTicket);
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingMissingTicket()
            throws Exception {

        long missingId = Long.MAX_VALUE;

        MvcResult result = updateStatus(
                missingId,
                """
                        {
                            "status": "IN_PROGRESS"
                        }
                        """
        )
                .andExpect(status().isNotFound())
                .andReturn();

        assertProblem(
                result,
                404,
                "Ticket not found",
                "Ticket with id " + missingId + " was not found"
        );
    }

    @Test
    void shouldRejectNullStatus() throws Exception {
        TicketResponse createdTicket = createTicket();

        MvcResult result = updateStatus(
                createdTicket.id(),
                """
                        {
                            "status": null
                        }
                        """
        )
                .andExpect(status().isBadRequest())
                .andReturn();

        Map<?, ?> problem = assertProblem(
                result,
                400,
                "Validation failed",
                "One or more request fields are invalid."
        );

        assertThat(problem.get("errors"))
                .isEqualTo(List.of(
                        Map.of(
                                "field", "status",
                                "message", "Status must not be null"
                        )
                ));

        assertThat(getTicket(createdTicket.id()))
                .isEqualTo(createdTicket);
    }

    @Test
    void shouldRejectUnknownStatus() throws Exception {
        TicketResponse createdTicket = createTicket();

        MvcResult result = updateStatus(
                createdTicket.id(),
                """
                        {
                            "status": "UNKNOWN"
                        }
                        """
        )
                .andExpect(status().isBadRequest())
                .andReturn();

        assertProblem(
                result,
                400,
                "Invalid request body",
                "Request body is missing, malformed or contains invalid values."
        );

        assertThat(getTicket(createdTicket.id()))
                .isEqualTo(createdTicket);
    }

    @Test
    void shouldRejectMissingRequestBody() throws Exception {
        TicketResponse createdTicket = createTicket();

        MvcResult result = mockMvc.perform(
                        patch(
                                "/api/tickets/{id}/status",
                                createdTicket.id()
                        )
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isBadRequest())
                .andReturn();

        assertProblem(
                result,
                400,
                "Invalid request body",
                "Request body is missing, malformed or contains invalid values."
        );

        assertThat(getTicket(createdTicket.id()))
                .isEqualTo(createdTicket);
    }

    private TicketResponse createTicket() throws Exception {
        String requestBody = """
            {
                "title": "Cannot connect to VPN",
                "description": "VPN connection fails when working from home."
            }
            """;

        String responseBody = mockMvc.perform(
                        post("/api/tickets")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        TicketResponse ticket = jsonMapper.readValue(
                responseBody,
                TicketResponse.class
        );

        assertThat(ticket.id()).isNotNull().isPositive();
        assertThat(ticket.status()).isEqualTo(TicketStatus.OPEN);

        return ticket;
    }

    private TicketResponse getTicket(Long id) throws Exception {
        String responseBody = mockMvc.perform(
                        get("/api/tickets/{id}", id)
                )
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return jsonMapper.readValue(
                responseBody,
                TicketResponse.class
        );
    }

    private ResultActions updateStatus(
            Long id,
            String requestBody
    ) throws Exception {

        return mockMvc.perform(
                patch("/api/tickets/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        );
    }

    private Map<?, ?> assertProblem(
            MvcResult result,
            int expectedStatus,
            String expectedTitle,
            String expectedDetail
    ) throws Exception {

        assertThat(result.getResponse().getStatus())
                .isEqualTo(expectedStatus);

        assertThat(result.getResponse().getContentType())
                .startsWith("application/problem+json");

        Map<?, ?> problem = jsonMapper.readValue(
                result.getResponse().getContentAsString(),
                Map.class
        );

        assertThat(problem.get("status"))
                .isEqualTo(expectedStatus);

        assertThat(problem.get("title"))
                .isEqualTo(expectedTitle);

        assertThat(problem.get("detail"))
                .isEqualTo(expectedDetail);

        assertThat(problem.get("instance"))
                .isEqualTo(result.getRequest().getRequestURI());

        assertThat(problem.containsKey("trace")).isFalse();
        assertThat(problem.containsKey("exception")).isFalse();

        return problem;
    }
}