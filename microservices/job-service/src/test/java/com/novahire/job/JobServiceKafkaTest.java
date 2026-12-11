package com.novahire.job;

import com.novahire.events.JobCreatedEvent;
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
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.datasource.url=jdbc:h2:mem:job_test;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@EmbeddedKafka(partitions = 1, topics = {KafkaTopics.JOB_CREATED})
@AutoConfigureMockMvc
class JobServiceKafkaTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private EmbeddedKafkaBroker embeddedKafka;

    @Value("${app.jwt.secret}")
    private String base64Secret;

    @Test
    void createsJobAndPublishesJobCreatedKafkaEvent() throws Exception {
        String recruiterToken = Jwts.builder()
                .subject("recruiter@novahire.com")
                .claim("role", "RECRUITER")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 600000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret)))
                .compact();

        Map<String, Object> consumerProps =
                KafkaTestUtils.consumerProps("job-test-group", "true", embeddedKafka);
        JsonDeserializer<JobCreatedEvent> deserializer = new JsonDeserializer<>(JobCreatedEvent.class);
        deserializer.addTrustedPackages("com.novahire.events");

        try (Consumer<String, JobCreatedEvent> consumer =
                     new DefaultKafkaConsumerFactory<>(consumerProps, new StringDeserializer(), deserializer)
                             .createConsumer()) {
            embeddedKafka.consumeFromAnEmbeddedTopic(consumer, KafkaTopics.JOB_CREATED);

            String body = """
                {
                  "title": "Java Kafka Microservices Engineer",
                  "companyName": "CloudScale Systems",
                  "location": "Bengaluru",
                  "skills": ["Java 21", "Apache Kafka"],
                  "summary": "Build event-driven systems",
                  "description": "Full microservices architecture role."
                }
                """;

            mockMvc.perform(post("/api/jobs")
                            .header("Authorization", "Bearer " + recruiterToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.title").value("Java Kafka Microservices Engineer"));

            ConsumerRecord<String, JobCreatedEvent> record =
                    KafkaTestUtils.getSingleRecord(consumer, KafkaTopics.JOB_CREATED, Duration.ofSeconds(10));
            assertThat(record.value().title()).isEqualTo("Java Kafka Microservices Engineer");
            assertThat(record.value().companyName()).isEqualTo("CloudScale Systems");
        }
    }
}
