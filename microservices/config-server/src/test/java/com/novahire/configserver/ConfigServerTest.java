package com.novahire.configserver;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ConfigServerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void servesCentralizedConfigForMicroservices() throws Exception {
        mockMvc.perform(get("/job-service/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("job-service"));
    }
}
