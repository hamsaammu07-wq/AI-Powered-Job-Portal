package com.novahire.ai;

import com.novahire.events.KafkaTopics;
import com.novahire.events.ResumeUploadedEvent;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.support.serializer.JsonDeserializer;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.time.Duration;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "eureka.client.enabled=false",
        "spring.cloud.config.enabled=false",
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "spring.datasource.url=jdbc:h2:mem:ai_test;MODE=PostgreSQL",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@EmbeddedKafka(partitions = 1, topics = {KafkaTopics.RESUME_UPLOADED})
@AutoConfigureMockMvc
class AiServiceKafkaTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private EmbeddedKafkaBroker embeddedKafka;

    @Value("${app.jwt.secret}")
    private String base64Secret;

    @Test
    void extractsPdfAndPublishesResumeUploadedKafkaEvent() throws Exception {
        String seekerToken = Jwts.builder()
                .subject("seeker@novahire.com")
                .claim("role", "JOB_SEEKER")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 600000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret)))
                .compact();

        byte[] pdfBytes;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 720);
                cs.showText("Aarav Sharma - Java 21, Spring Boot, Apache Kafka, PostgreSQL, Docker");
                cs.endText();
            }
            doc.save(out);
            pdfBytes = out.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile("file", "Aarav_Resume.pdf", "application/pdf", pdfBytes);

        Map<String, Object> props =
                KafkaTestUtils.consumerProps("ai-test-group", "true", embeddedKafka);
        JsonDeserializer<ResumeUploadedEvent> deser = new JsonDeserializer<>(ResumeUploadedEvent.class);
        deser.addTrustedPackages("com.novahire.events");

        try (Consumer<String, ResumeUploadedEvent> consumer =
                     new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), deser).createConsumer()) {
            embeddedKafka.consumeFromAnEmbeddedTopic(consumer, KafkaTopics.RESUME_UPLOADED);

            mockMvc.perform(multipart("/api/ai/resume/analyze")
                            .file(file)
                            .param("demo", "true")
                            .header("Authorization", "Bearer " + seekerToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.demoMode").value(true))
                    .andExpect(jsonPath("$.identifiedSkills", org.hamcrest.Matchers.hasItem("Java 21")));

            ConsumerRecord<String, ResumeUploadedEvent> rec =
                    KafkaTestUtils.getSingleRecord(consumer, KafkaTopics.RESUME_UPLOADED, Duration.ofSeconds(10));
            assertThat(rec.value().fileName()).isEqualTo("Aarav_Resume.pdf");
            assertThat(rec.value().candidateEmail()).isEqualTo("seeker@novahire.com");
        }
    }
}
