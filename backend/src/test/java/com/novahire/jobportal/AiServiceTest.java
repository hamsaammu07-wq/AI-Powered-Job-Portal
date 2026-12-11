package com.novahire.jobportal;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.novahire.jobportal.ai.AiProperties;
import com.novahire.jobportal.ai.ConfigurableHttpAiProviderClient;
import com.novahire.jobportal.ai.ResumeSectionParser;
import com.novahire.jobportal.dto.AiSkillGapRequest;
import com.novahire.jobportal.dto.JobRequest;
import com.novahire.jobportal.dto.RegisterRequest;
import com.novahire.jobportal.entity.Role;
import com.novahire.jobportal.exception.AiServiceUnavailableException;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.client.RestClient;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiServiceTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private ResumeSectionParser sectionParser;

    @Test
    void returns503AndDoesNotInventResultsWhenApiKeyMissingAndDemoModeDisabled() throws Exception {
        String seekerToken = registerUserAndGetToken(
                "No Key Seeker",
                "nokey.seeker@novahire.com",
                Role.JOB_SEEKER,
                null,
                List.of("Java", "Spring Boot")
        );

        MockMultipartFile pdfFile = createMultiLinePdf(List.of(
                "Aarav Sharma",
                "SKILLS",
                "Java, Spring Boot, React, SQL",
                "EDUCATION",
                "B.Tech Computer Science 2024"
        ));

        mockMvc.perform(multipart("/api/ai/resume/analyze")
                        .file(pdfFile)
                        .param("targetRole", "Java Developer")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("AI_API_KEY")));

        mockMvc.perform(get("/api/ai/recommendations")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isServiceUnavailable());

        AiSkillGapRequest gapReq = new AiSkillGapRequest(
                null,
                "Java Developer",
                List.of("Java", "Spring Boot", "Kafka"),
                List.of("Java", "Spring Boot")
        );

        mockMvc.perform(post("/api/ai/skill-gap")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(gapReq)))
                .andExpect(status().isServiceUnavailable());
    }

    @Test
    void detectsScannedImagePdfRequiringOcrWithoutInventingContent() throws Exception {
        String seekerToken = registerUserAndGetToken(
                "Scanned PDF Seeker",
                "scanned.seeker@novahire.com",
                Role.JOB_SEEKER,
                null,
                List.of("Java")
        );

        MockMultipartFile scannedPdf = createScannedImageOnlyPdf();

        mockMvc.perform(multipart("/api/ai/resume/analyze")
                        .file(scannedPdf)
                        .param("demo", "true")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ocrRequired").value(true))
                .andExpect(jsonPath("$.analysisMode").value("OCR_REQUIRED"))
                .andExpect(jsonPath("$.ocrMessage").value(org.hamcrest.Matchers.containsString("OCR")))
                .andExpect(jsonPath("$.identifiedSkills").isEmpty());
    }

    @Test
    void extractsAllSectionsAndRecommendsJobsWithDemoMode() throws Exception {
        String recruiterToken = registerUserAndGetToken(
                "AI Test Recruiter",
                "ai.recruiter@novahire.com",
                Role.RECRUITER,
                "TCS",
                null
        );

        JobRequest jobReq = new JobRequest(
                "Java Developer (Spring Boot & SQL)",
                "TCS",
                "Java Developer",
                "Bengaluru, India",
                "Hybrid",
                "Full-time",
                "1-3 Years",
                800000,
                1400000,
                "₹8L – ₹14L / yr",
                List.of("Java", "Spring Boot", "SQL", "HTML", "CSS", "JavaScript"),
                "Build enterprise Java microservices.",
                "Build Java + Spring Boot + SQL + web interfaces."
        );

        MvcResult jobRes = mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long jobId = objectMapper.readTree(jobRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate job prevention check
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(jobReq)))
                .andExpect(status().isBadRequest());

        String seekerToken = registerUserAndGetToken(
                "AI Test Candidate",
                "ai.candidate@novahire.com",
                Role.JOB_SEEKER,
                null,
                List.of("Java", "SQL", "HTML", "CSS", "JavaScript")
        );

        MockMultipartFile pdfFile = createMultiLinePdf(List.of(
                "Aarav Sharma | github.com/aarav-dev",
                "SKILLS",
                "Java, SQL, HTML, CSS, JavaScript, React",
                "EDUCATION",
                "B.Tech in Computer Science, NIT Bengaluru (2024)",
                "EXPERIENCE",
                "Software Developer Intern at Wipro (2024 - Present) improved API speed by 30%",
                "PROJECTS",
                "AI-Powered Job Portal built with Java, Spring Boot, React, and PostgreSQL",
                "CERTIFICATIONS",
                "Oracle Certified Java Programmer"
        ));

        mockMvc.perform(multipart("/api/ai/resume/analyze")
                        .file(pdfFile)
                        .param("targetRole", "Java Developer")
                        .param("demo", "true")
                        .header("Authorization", "Bearer " + seekerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.demoMode").value(true))
                .andExpect(jsonPath("$.ocrRequired").value(false))
                .andExpect(jsonPath("$.identifiedSkills", org.hamcrest.Matchers.hasItems("Java", "SQL", "HTML", "CSS", "JavaScript")))
                .andExpect(jsonPath("$.education[0]").value(org.hamcrest.Matchers.containsString("B.Tech")))
                .andExpect(jsonPath("$.experience[0]").value(org.hamcrest.Matchers.containsString("Wipro")))
                .andExpect(jsonPath("$.projects[0]").value(org.hamcrest.Matchers.containsString("AI-Powered Job Portal")))
                .andExpect(jsonPath("$.certifications[0]").value(org.hamcrest.Matchers.containsString("Oracle Certified")))
                .andExpect(jsonPath("$.strengths").isNotEmpty())
                .andExpect(jsonPath("$.missingSkills", org.hamcrest.Matchers.hasItem("REST APIs")))
                .andExpect(jsonPath("$.recommendedJobs[0].title").value("Java Developer (Spring Boot & SQL)"))
                .andExpect(jsonPath("$.matchDisclaimer").value(org.hamcrest.Matchers.containsString("not a guaranteed hiring probability")));

        // Verify advanced search filters
        mockMvc.perform(get("/api/jobs/search")
                        .param("category", "Java Developer")
                        .param("company", "TCS")
                        .param("workMode", "Hybrid")
                        .param("minSalary", "700000")
                        .param("sort", "salary_desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].companyName").value("TCS"));

        AiSkillGapRequest gapReq = new AiSkillGapRequest(jobId, null, null, null);
        mockMvc.perform(post("/api/ai/skill-gap")
                        .param("demo", "true")
                        .header("Authorization", "Bearer " + seekerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(gapReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.missingSkills", org.hamcrest.Matchers.hasItem("Spring Boot")));
    }

    @Test
    void configurableHttpAiClientValidatesAgainstResumeTextAndHandlesFailures() throws Exception {
        AiProperties props = new AiProperties();
        props.setProvider("gemini");
        props.setApiKey("test-env-key");
        props.setModel("gemini-2.0-flash");
        props.setBaseUrl("https://mock-ai.local");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        ConfigurableHttpAiProviderClient client =
                new ConfigurableHttpAiProviderClient(props, objectMapper, builder, sectionParser);

        // Include hallucinated skill/degree alongside real resume items to verify grounding filter strips inventions
        String geminiJsonPayload = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      {
                        "text": "{\\"overallScore\\": 88, \\"identifiedSkills\\": [\\"Java\\", \\"Quantum Blockchain\\"], \\"education\\": [\\"B.Tech CS\\", \\"PhD Atlantis University\\"], \\"experience\\": [\\"2 yrs Java Developer\\"], \\"projects\\": [], \\"certifications\\": [], \\"strengths\\": [\\"Strong Java\\"], \\"missingSkills\\": [\\"Docker\\"], \\"improvementSuggestions\\": [\\"Add Docker\\"]}"
                      }
                    ]
                  }
                }
              ]
            }
            """;

        server.expect(requestTo("https://mock-ai.local/v1beta/models/gemini-2.0-flash:generateContent?key=test-env-key"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess(geminiJsonPayload, MediaType.APPLICATION_JSON));

        var result = client.analyzeResume(
                "Java developer with B.Tech CS and 2 yrs Java Developer experience",
                "Java Developer"
        );
        assertThat(result.identifiedSkills()).containsExactly("Java");
        assertThat(result.identifiedSkills()).doesNotContain("Quantum Blockchain");
        assertThat(result.education()).containsExactly("B.Tech CS");
        assertThat(result.education()).doesNotContain("PhD Atlantis University");
        server.verify();

        // Simulate HTTP 500 error -> throws AiServiceUnavailableException
        server.reset();
        server.expect(requestTo("https://mock-ai.local/v1beta/models/gemini-2.0-flash:generateContent?key=test-env-key"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        assertThatThrownBy(() -> client.analyzeResume("Java resume", "Java Developer"))
                .isInstanceOf(AiServiceUnavailableException.class)
                .hasMessageContaining("AI API request failed");
    }

    private MockMultipartFile createMultiLinePdf(List<String> lines) throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                cs.newLineAtOffset(50, 740);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLineAtOffset(0, -18);
                }
                cs.endText();
            }
            doc.save(out);
            return new MockMultipartFile("file", "sample_resume.pdf", "application/pdf", out.toByteArray());
        }
    }

    private MockMultipartFile createScannedImageOnlyPdf() throws Exception {
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            BufferedImage img = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);
            PDImageXObject pdImage = LosslessFactory.createFromImage(doc, img);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.drawImage(pdImage, 50, 600);
            }
            doc.save(out);
            return new MockMultipartFile("file", "scanned_resume.pdf", "application/pdf", out.toByteArray());
        }
    }

    private String registerUserAndGetToken(
            String name,
            String email,
            Role role,
            String companyName,
            List<String> skills
    ) throws Exception {
        RegisterRequest req = new RegisterRequest(
                name,
                email,
                "TestPass123!",
                role,
                companyName,
                "Java Developer",
                "Bengaluru, India",
                skills
        );
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode node = objectMapper.readTree(res.getResponse().getContentAsString());
        return node.get("token").asText();
    }
}
