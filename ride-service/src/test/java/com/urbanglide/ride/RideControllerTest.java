package com.urbanglide.ride;

import com.urbanglide.ride.client.DriverClient;
import com.urbanglide.ride.client.PaymentClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ridetestdb;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class RideControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @TestBean
    private DriverClient driverClient;

    @TestBean
    private PaymentClient paymentClient;

    static DriverClient driverClient() {
        return new DriverClient() {
            @Override
            public List<Map<String, Object>> getAvailableDrivers() {
                return List.of(Map.of("id", 1L, "name", "Johnathan Doe", "status", "AVAILABLE"));
            }

            @Override
            public Map<String, Object> updateStatus(Long id, String status) {
                return Map.of("id", id, "status", status);
            }
        };
    }

    static PaymentClient paymentClient() {
        return payload -> Map.of("status", "SUCCESS");
    }

    @Test
    void driverAndCustomerFaultPenaltiesAndNextRideDiscountWork() throws Exception {
        // 1. Book Ride 1 (original fare 200.0)
        String ride1Json = mockMvc.perform(post("/rides/book")
                        .header("X-Auth-User", "alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fare\":200.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fare").value(200.0))
                .andExpect(jsonPath("$.discountApplied").value(0.0))
                .andReturn().getResponse().getContentAsString();

        String ride1Id = ride1Json.replaceAll(".*\"id\":(\\d+).*", "$1");

        // 2. Cancel Ride 1 due to DRIVER fault -> customer gets next-ride discount (20% of 200 = 40.0)
        mockMvc.perform(post("/rides/{id}/cancel", ride1Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"faultBy\":\"DRIVER\",\"reason\":\"DRIVER_CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ride.status").value("CANCELLED"))
                .andExpect(jsonPath("$.penaltyRecord.driverPenalty").value(50.0))
                .andExpect(jsonPath("$.penaltyRecord.customerDiscountGranted").value(40.0));

        // Customer credit should be visible & unused
        mockMvc.perform(get("/rides/credits")
                        .header("X-Auth-User", "alice"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].discountAmount").value(40.0))
                .andExpect(jsonPath("$[0].used").value(false));

        // 3. Book Ride 2 for alice (fare 250.0 -> 40.0 discount auto-applied -> final fare 210.0)
        String ride2Json = mockMvc.perform(post("/rides/book")
                        .header("X-Auth-User", "alice")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fare\":250.0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.originalFare").value(250.0))
                .andExpect(jsonPath("$.discountApplied").value(40.0))
                .andExpect(jsonPath("$.fare").value(210.0))
                .andReturn().getResponse().getContentAsString();

        String ride2Id = ride2Json.replaceAll(".*\"id\":(\\d+).*", "$1");

        // 4. Cancel Ride 2 due to CUSTOMER fault -> driver gets compensation benefit
        mockMvc.perform(post("/rides/{id}/cancel", ride2Id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"faultBy\":\"CUSTOMER\",\"reason\":\"CUSTOMER_NO_SHOW\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ride.status").value("CANCELLED"))
                .andExpect(jsonPath("$.penaltyRecord.customerPenalty").value(50.0))
                .andExpect(jsonPath("$.penaltyRecord.driverBonusGranted").value(37.5));

        mockMvc.perform(get("/rides/drivers/1/benefits"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bonusAmount").value(37.5));

        mockMvc.perform(get("/rides/penalties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }
}
