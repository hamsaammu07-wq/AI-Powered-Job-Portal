package com.novahire.application;

import com.novahire.events.ApplicationStatusUpdatedEvent;
import com.novahire.events.ApplicationSubmittedEvent;
import com.novahire.events.KafkaTopics;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.datasource.url=jdbc:h2:mem:app_test;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@EmbeddedKafka(partitions = 1, topics = {
        KafkaTopics.APPLICATION_SUBMITTED,
        KafkaTopics.APPLICATION_STATUS_UPDATED
})
@AutoConfigureMockMvc
class ApplicationServiceKafkaTest {

    @TestConfiguration
    static class MockJobLookupConfig {
        @Bean
        @Primary
        RestClient.Builder testRestClientBuilder() {
            return RestClient.builder();
        }

        @Bean
        MockRestServiceServer mockServer(RestClient.Builder builder) {
            return MockRestServiceServer.bindTo(builder).build();
        }

        @Bean
        @Primary
        JobLookupClient testJobLookupClient(RestClient.Builder builder, MockRestServiceServer mockServer) {
            // MockRestServiceServer parameter guarantees bindTo(builder) runs BEFORE builder.build()
            return new JobLookupClient(builder);
        }
    }

    @Autowired private MockMvc mockMvc;
    @Autowired private MockRestServiceServer mockServer;
    @Autowired private EmbeddedKafkaBroker embeddedKafka;

    @Value("${app.jwt.secret}")
    private String base64Secret;

    @Test
    void callsJobServiceAndPublishesSubmittedAndStatusUpdatedKafkaEvents() throws Exception {
        String seekerToken = signToken("seeker@novahire.com", "JOB_SEEKER");
        String recruiterToken = signToken("recruiter@novahire.com", "RECRUITER");

        mockServer.expect(requestTo("http://JOB-SERVICE/api/jobs/101"))
                .andRespond(withSuccess("""
                    {
                      "id": 101,
                      "title": "Java Full Stack Developer",
                      "companyName": "CloudScale Systems",
                      "recruiterEmail": "recruiter@novahire.com",
                      "status": "ACTIVE"
                    }
                    """, MediaType.APPLICATION_JSON));

        Map<String, Object> props =
                KafkaTestUtils.consumerProps("app-test-group", "true", embeddedKafka);

        JsonDeserializer<ApplicationSubmittedEvent> subDeser =
                new JsonDeserializer<>(ApplicationSubmittedEvent.class);
        subDeser.addTrustedPackages("com.novahire.events");

        JsonDeserializer<ApplicationStatusUpdatedEvent> updDeser =
                new JsonDeserializer<>(ApplicationStatusUpdatedEvent.class);
        updDeser.addTrustedPackages("com.novahire.events");

        try (Consumer<String, ApplicationSubmittedEvent> subConsumer =
                     new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), subDeser).createConsumer();
             Consumer<String, ApplicationStatusUpdatedEvent> updConsumer =
                     new DefaultKafkaConsumerFactory<>(
                             KafkaTestUtils.consumerProps("app-status-group", "true", embeddedKafka),
                             new StringDeserializer(),
                             updDeser).createConsumer()) {

            embeddedKafka.consumeFromAnEmbeddedTopic(subConsumer, KafkaTopics.APPLICATION_SUBMITTED);
            embeddedKafka.consumeFromAnEmbeddedTopic(updConsumer, KafkaTopics.APPLICATION_STATUS_UPDATED);

            MvcResult applyRes = mockMvc.perform(post("/api/applications/apply")
                            .header("Authorization", "Bearer " + seekerToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {
                                  "jobId": 101,
                                  "resumeFileName": "Aarav_Resume.pdf",
                                  "coverLetter": "Excited to join CloudScale Systems."
                                }
                                """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.jobTitle").value("Java Full Stack Developer"))
                    .andReturn();

            mockServer.verify();

            ConsumerRecord<String, ApplicationSubmittedEvent> subRec =
                    KafkaTestUtils.getSingleRecord(subConsumer, KafkaTopics.APPLICATION_SUBMITTED, Duration.ofSeconds(10));
            assertThat(subRec.value().applicantEmail()).isEqualTo("seeker@novahire.com");
            assertThat(subRec.value().jobTitle()).isEqualTo("Java Full Stack Developer");

            String appId = applyRes.getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1");

            mockMvc.perform(patch("/api/applications/{id}/status", appId)
                            .header("Authorization", "Bearer " + recruiterToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                {"status": "SHORTLISTED"}
                                """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("SHORTLISTED"));

            ConsumerRecord<String, ApplicationStatusUpdatedEvent> updRec =
                    KafkaTestUtils.getSingleRecord(updConsumer, KafkaTopics.APPLICATION_STATUS_UPDATED, Duration.ofSeconds(10));
            assertThat(updRec.value().previousStatus()).isEqualTo("APPLIED");
            assertThat(updRec.value().newStatus()).isEqualTo("SHORTLISTED");
        }
    }

    private String signToken(String email, String role) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 600000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret)))
                .compact();
    }
}
