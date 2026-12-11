package com.novahire.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:user_test;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
class UserServiceTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void initializesCandidateProfileFromAuthServiceCall() throws Exception {
        String initJson = """
            {
              "userId": 1,
              "fullName": "Aarav Sharma",
              "email": "aarav@novahire.com",
              "role": "JOB_SEEKER",
              "headline": "Java 21 Developer",
              "location": "Bengaluru",
              "skills": ["Java 21", "PostgreSQL"]
            }
            """;

        mockMvc.perform(post("/api/profiles/internal/init")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(initJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("aarav@novahire.com"));
    }
}
