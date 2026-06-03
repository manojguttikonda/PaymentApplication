package com.banking.payment.controller;

import com.banking.payment.dto.PaymentRequestDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentControllerIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @BeforeEach
    void resetData() throws Exception {
        // H2 is re-initialized by schema.sql + data.sql on startup,
        // and @SpringBootTest uses a single context, so seeded data is present.
        // Tests use unique requestIds to avoid cross-test contamination.
    }

    @Test
    void postPayments_withValidBody_shouldReturn200WithSuccess() throws Exception {
        PaymentRequestDto dto = new PaymentRequestDto(
                "int-test-ok-001", 1001L, 1002L, new BigDecimal("50.00"), "CAD");

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.paymentId").isNumber())
                .andExpect(jsonPath("$.requestId").value("int-test-ok-001"))
                .andExpect(jsonPath("$.errorMessage").doesNotExist());
    }

    @Test
    void postPayments_withMissingFields_shouldReturn400() throws Exception {
        String invalidJson = "{ \"sourceAccountId\": 1001 }";

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void getAccount_withValidId_shouldReturn200() throws Exception {
        mockMvc.perform(get("/api/accounts/1001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountId").value(1001))
                .andExpect(jsonPath("$.accountName").value("Alice Savings"))
                .andExpect(jsonPath("$.currencyCode").value("CAD"))
                .andExpect(jsonPath("$.availableBalance").isNumber());
    }

    @Test
    void getAccount_withInvalidId_shouldReturn404() throws Exception {
        mockMvc.perform(get("/api/accounts/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value(containsString("9999")));
    }
}
