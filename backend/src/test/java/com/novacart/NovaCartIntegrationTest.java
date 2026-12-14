package com.novacart;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NovaCartIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAndGetToken(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(
            java.util.Map.of("email", email, "password", password)
        );
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isOk())
            .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("token").asText();
    }

    @Test
    void catalogAndCategoriesArePubliclyAccessible() throws Exception {
        mockMvc.perform(get("/api/categories"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(5));

        mockMvc.perform(get("/api/products").param("category", "electronics"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(4));
    }

    @Test
    void customerCheckoutUpdatesOrdersAndAnalyticsRbacIsEnforced() throws Exception {
        String customerToken = loginAndGetToken("ananya@novacart.dev", "Password123!");

        mockMvc.perform(get("/api/analytics/dashboard")
                .header("Authorization", "Bearer " + customerToken))
            .andExpect(status().isForbidden());

        MvcResult productsRes = mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode products = objectMapper.readTree(productsRes.getResponse().getContentAsString());
        long firstProductId = products.get(0).get("id").asLong();

        String checkoutPayload = """
            {
              "items": [{"productId": %d, "quantity": 1}],
              "region": "North",
              "shippingAddress": "14 Connaught Place",
              "shippingCity": "New Delhi",
              "paymentMethod": "UPI",
              "couponCode": "WELCOME10"
            }
            """.formatted(firstProductId);

        mockMvc.perform(post("/api/orders/checkout")
                .header("Authorization", "Bearer " + customerToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(checkoutPayload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.orderNumber").isNotEmpty())
            .andExpect(jsonPath("$.couponCode").value("WELCOME10"))
            .andExpect(jsonPath("$.paymentMethod").value("UPI"))
            .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));
    }

    @Test
    void adminAnalyticsDashboardAndExcelExportReturnCompleteInsights() throws Exception {
        String adminToken = loginAndGetToken("admin@novacart.dev", "Password123!");

        MvcResult dashboardRes = mockMvc.perform(get("/api/analytics/dashboard")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.summary.totalOrders").isNumber())
            .andExpect(jsonPath("$.monthlyTrends.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)))
            .andExpect(jsonPath("$.topProducts.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)))
            .andExpect(jsonPath("$.highValueCustomers.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(5)))
            .andExpect(jsonPath("$.repeatPurchaseBehavior.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
            .andExpect(jsonPath("$.regionalPerformance.length()").value(5))
            .andReturn();

        JsonNode root = objectMapper.readTree(dashboardRes.getResponse().getContentAsString());
        assertThat(root.get("summary").get("grossRevenue").asDouble()).isGreaterThan(3000.0);
        assertThat(root.get("summary").get("repeatPurchaseRatePct").asDouble()).isGreaterThan(40.0);

        MvcResult excelRes = mockMvc.perform(get("/api/analytics/export/excel")
                .header("Authorization", "Bearer " + adminToken))
            .andExpect(status().isOk())
            .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(".xlsx")))
            .andReturn();

        byte[] xlsxBytes = excelRes.getResponse().getContentAsByteArray();
        assertThat(xlsxBytes.length).isGreaterThan(3000);
        // ZIP/XLSX magic bytes PK\x03\x04
        assertThat(xlsxBytes[0]).isEqualTo((byte) 0x50);
        assertThat(xlsxBytes[1]).isEqualTo((byte) 0x4B);
    }
}
