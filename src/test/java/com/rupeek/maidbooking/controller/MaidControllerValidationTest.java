package com.rupeek.maidbooking.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.rupeek.maidbooking.controller.request.MaidRequest;
import com.rupeek.maidbooking.domain.enums.Gender;
import com.rupeek.maidbooking.domain.model.AvailabilityWindow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

@SpringBootTest
@AutoConfigureMockMvc
class MaidControllerValidationTest {
    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void invalidProfileFieldsReturnConsistentValidationError() throws Exception {
        MaidRequest invalidRequest = validRequest("No price", BigDecimal.ZERO);

        mockMvc.perform(post("/maids")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidRequest)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("price")));
    }

    @Test
    void malformedAvailabilityReturnsConsistentErrorShape() throws Exception {
        String body = """
            {
              "name": "Bad Window",
              "locality": "Somewhere",
              "skills": ["cleaning"],
              "price": 500,
              "gender": "FEMALE",
              "rating": 4.5,
              "availability": [{"start": "2026-12-02T11:00:00", "end": "2026-12-02T10:00:00"}]
            }
            """;

        mockMvc.perform(post("/maids").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Request body is missing or malformed"));
    }

    @Test
    void maidIdIsGeneratedAndCallerSuppliedIdIsIgnored() throws Exception {
        ObjectNode request = objectMapper.valueToTree(validRequest("Kamla", new BigDecimal("500")));
        request.put("id", "caller-provided-id");
        String body = objectMapper.writeValueAsString(request);

        String firstId = mockMvc.perform(post("/maids").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").isString())
            .andReturn().getResponse().getContentAsString();
        String secondId = mockMvc.perform(post("/maids").contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();

        String generatedId = objectMapper.readTree(firstId).path("id").asText();
        String secondGeneratedId = objectMapper.readTree(secondId).path("id").asText();
        assertTrue(generatedId.startsWith("maid-"));
        assertNotEquals("caller-provided-id", generatedId);
        assertNotEquals(generatedId, secondGeneratedId);
    }

    @Test
    void invalidSearchParametersUseTheSameErrorShape() throws Exception {
        mockMvc.perform(get("/maids/search")
                .param("start", "2026-12-02T09:00:00")
                .param("end", "2026-12-02T10:00:00")
                .param("maxPrice", "not-a-price"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Request parameter is missing or invalid"));
    }

    @Test
    void localDateTimeSearchParametersAcceptSwaggerExampleFormat() throws Exception {
        mockMvc.perform(get("/maids/search")
                .param("start", "2026-12-02T09:00:00")
                .param("end", "2026-12-02T10:00:00"))
            .andExpect(status().isOk());
    }

    @Test
    void openApiDocumentsLocalDateTimeFormat() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(content().string(org.hamcrest.Matchers.containsString("local-date-time")))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("omit the timezone suffix")));
    }

    @Test
    void swaggerMaidExampleHasValidDynamicAvailabilityAndCanBePosted() throws Exception {
        String openApi = mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
        var example = objectMapper.readTree(openApi)
            .path("paths").path("/maids").path("post")
            .path("requestBody").path("content").path("application/json").path("example");
        var availability = example.path("availability").get(0);
        String start = availability.path("start").asText();
        String end = availability.path("end").asText();

        assertTrue(LocalDateTime.parse(end).isAfter(LocalDateTime.parse(start)));
        assertFalse(start.endsWith("Z"));
        assertFalse(end.endsWith("Z"));
        assertTrue(example.path("id").isMissingNode());

        mockMvc.perform(post("/maids")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(example)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id", org.hamcrest.Matchers.startsWith("maid-")));
    }

    @Test
    void bookingAcceptsCustomerNameAndReturnsGeneratedCustomerId() throws Exception {
        var maidRequest = objectMapper.valueToTree(validRequest("Kamla", new BigDecimal("500")));
        String maidResponse = mockMvc.perform(post("/maids")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(maidRequest)))
            .andExpect(status().isOk())
            .andReturn().getResponse().getContentAsString();
        String maidId = objectMapper.readTree(maidResponse).path("id").asText();
        LocalDateTime occurrence = LocalDateTime.now().plusDays(1).plusMinutes(1).withNano(0);
        String bookingRequest = objectMapper.writeValueAsString(java.util.Map.of(
            "customerName", "Anita Sharma",
            "maidName", "Kamla",
            "type", "SCHEDULED",
            "occurrences", List.of(occurrence)
        ));

        String bookingResponse = mockMvc.perform(post("/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(bookingRequest))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.customerName").value("Anita Sharma"))
            .andExpect(jsonPath("$.maidId").value(maidId))
            .andExpect(jsonPath("$.maidName").value("Kamla"))
            .andExpect(jsonPath("$.customerId", org.hamcrest.Matchers.not(org.hamcrest.Matchers.isEmptyOrNullString())))
            .andReturn().getResponse().getContentAsString();
        String bookingId = objectMapper.readTree(bookingResponse).path("id").asText();

        mockMvc.perform(get("/bookings/{id}", bookingId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(bookingId))
            .andExpect(jsonPath("$.maidId").value(maidId))
            .andExpect(jsonPath("$.maidName").value("Kamla"))
            .andExpect(jsonPath("$.payments").isEmpty());

        mockMvc.perform(post("/bookings/pay")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(java.util.Map.of(
                    "bookingId", bookingId,
                    "occurrence", occurrence,
                    "method", "CARD",
                    "idempotencyKey", "payment-" + bookingId
                ))))
            .andExpect(status().isOk());

        mockMvc.perform(get("/bookings/{id}", bookingId))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.payments.length()").value(1))
            .andExpect(jsonPath("$.payments[0].status").value("PAID"))
            .andExpect(jsonPath("$.payments[0].method").value("CARD"))
            .andExpect(jsonPath("$.payments[0].occurrence").value(occurrence.toString()));
    }

    @Test
    void gettingUnknownBookingReturnsNotFound() throws Exception {
        mockMvc.perform(get("/bookings/{id}", "missing-booking"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.error").value("Booking not found: missing-booking"));
    }

    @Test
    void openApiProvidesExamplesForSearchBookingPaymentAndCancellation() throws Exception {
        var openApi = objectMapper.readTree(mockMvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString());
        var searchParameters = openApi.path("paths").path("/maids/search").path("get").path("parameters");
        String searchStart = parameterExample(searchParameters, "start");
        String searchEnd = parameterExample(searchParameters, "end");
        assertTrue(LocalDateTime.parse(searchEnd).isAfter(LocalDateTime.parse(searchStart)));

        var paths = openApi.path("paths");
        var maidExample = requestExample(paths, "/maids", "post");
        var bookingExample = requestExample(paths, "/bookings", "post");
        assertTrue(maidExample.path("id").isMissingNode());
        assertEquals("Anita Sharma", bookingExample.path("customerName").asText());
        assertTrue(bookingExample.path("customerId").isMissingNode());
        assertTrue(bookingExample.path("maidName").isMissingNode());
        assertTrue(bookingExample.path("maidId").isMissingNode());
        assertEquals(1, bookingExample.path("occurrences").size());
        assertTrue(LocalDateTime.parse(bookingExample.path("occurrences").get(0).asText()).isAfter(LocalDateTime.now()));

        var paymentExample = requestExample(paths, "/bookings/pay", "post");
        assertEquals("booking1", paymentExample.path("bookingId").asText());
        assertEquals("payment1", paymentExample.path("idempotencyKey").asText());

        var cancellationExample = requestExample(paths, "/bookings/{id}/cancel", "post");
        assertTrue(LocalDateTime.parse(cancellationExample.path("occurrence").asText()).isAfter(LocalDateTime.now()));
    }

    private String parameterExample(com.fasterxml.jackson.databind.JsonNode parameters, String name) {
        for (var parameter : parameters) {
            if (parameter.path("name").asText().equals(name)) {
                return parameter.path("schema").path("example").asText();
            }
        }
        throw new AssertionError("Missing example for parameter: " + name);
    }

    private com.fasterxml.jackson.databind.JsonNode requestExample(com.fasterxml.jackson.databind.JsonNode paths,
                                                                    String path, String method) {
        return paths.path(path).path(method).path("requestBody").path("content")
            .path("application/json").path("example");
    }

    private MaidRequest validRequest(String name, BigDecimal price) {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        return new MaidRequest(name, "Somewhere", Set.of("cleaning"), price, 4.5,
            Gender.FEMALE, List.of(new AvailabilityWindow(start, start.plusHours(4))));
    }
}
