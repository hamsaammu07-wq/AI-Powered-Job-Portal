package com.novahire.notification;

import com.novahire.events.*;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.serializer.JsonSerializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.datasource.url=jdbc:h2:mem:notif_test;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@EmbeddedKafka(partitions = 1, topics = {
        KafkaTopics.JOB_CREATED,
        KafkaTopics.APPLICATION_SUBMITTED,
        KafkaTopics.APPLICATION_STATUS_UPDATED,
        KafkaTopics.RESUME_UPLOADED
})
class NotificationConsumerTest {

    @Autowired private NotificationRepo notificationRepo;
    @Autowired private EmbeddedKafkaBroker embeddedKafka;

    @Test
    void consumesAllFourKafkaEventsAndPersistsNotifications() throws Exception {
        Map<String, Object> props = KafkaTestUtils.producerProps(embeddedKafka);
        props.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
        props.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, JsonSerializer.class);

        KafkaTemplate<String, Object> template =
                new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props));

        template.send(KafkaTopics.JOB_CREATED, new JobCreatedEvent(
                1L, "Java 21 Engineer", "CloudScale", "recruiter@novahire.com",
                "Remote", List.of("Java 21", "Kafka"), Instant.now()));

        template.send(KafkaTopics.APPLICATION_SUBMITTED, new ApplicationSubmittedEvent(
                10L, 1L, "Java 21 Engineer", "CloudScale",
                "seeker@novahire.com", "recruiter@novahire.com", 90, Instant.now()));

        template.send(KafkaTopics.APPLICATION_STATUS_UPDATED, new ApplicationStatusUpdatedEvent(
                10L, 1L, "Java 21 Engineer", "seeker@novahire.com",
                "APPLIED", "INTERVIEW", Instant.now()));

        template.send(KafkaTopics.RESUME_UPLOADED, new ResumeUploadedEvent(
                5L, "seeker@novahire.com", "Aarav_Resume.pdf",
                List.of("Java 21", "Spring Boot"), 92, Instant.now()));

        template.flush();

        // Poll briefly for async @KafkaListener consumers to commit all 4 notifications
        long deadline = System.currentTimeMillis() + 12000;
        List<NotificationEntity> saved = List.of();
        while (System.currentTimeMillis() < deadline) {
            saved = notificationRepo.findAll();
            if (saved.size() >= 4) break;
            Thread.sleep(250);
        }

        assertThat(saved)
                .extracting(NotificationEntity::getEventType)
                .containsExactlyInAnyOrder(
                        "JOB_CREATED",
                        "APPLICATION_SUBMITTED",
                        "APPLICATION_STATUS_UPDATED",
                        "RESUME_UPLOADED"
                );
    }
}
