package com.urbanglide.driver;

import com.urbanglide.driver.entity.Driver;
import com.urbanglide.driver.repository.DriverRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:drivertestdb;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "eureka.client.enabled=false"
})
@AutoConfigureMockMvc
class DriverControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DriverRepository driverRepository;

    @Test
    void crudLifecycleWorksEndToEnd() throws Exception {
        // CREATE
        mockMvc.perform(post("/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Priya Sharma\",\"latitude\":16.5123,\"longitude\":80.6412}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Priya Sharma"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        Driver created = driverRepository.findAll().stream()
                .filter(d -> "Priya Sharma".equals(d.getName()))
                .findFirst()
                .orElseThrow();

        // READ ALL & READ BY ID
        mockMvc.perform(get("/drivers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Priya Sharma")));

        mockMvc.perform(get("/drivers/{id}", created.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Priya Sharma"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        // UPDATE
        mockMvc.perform(put("/drivers/{id}", created.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Priya S.\",\"status\":\"busy\",\"latitude\":16.5200,\"longitude\":80.6500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Priya S."))
                .andExpect(jsonPath("$.status").value("BUSY"))
                .andExpect(jsonPath("$.latitude").value(16.5200))
                .andExpect(jsonPath("$.longitude").value(80.6500));

        // UPDATE STATUS (existing workflow endpoint)
        mockMvc.perform(put("/drivers/{id}/status", created.getId())
                        .param("status", "AVAILABLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        // DELETE
        mockMvc.perform(delete("/drivers/{id}", created.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/drivers/{id}", created.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void validationAndNotFoundResponses() throws Exception {
        mockMvc.perform(post("/drivers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/drivers/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/drivers/999999"))
                .andExpect(status().isNotFound());

        mockMvc.perform(put("/drivers/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Ghost Driver\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/drivers/999999"))
                .andExpect(status().isNotFound());
    }
}
