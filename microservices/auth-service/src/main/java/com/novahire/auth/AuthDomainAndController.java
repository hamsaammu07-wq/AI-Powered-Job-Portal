package com.novahire.auth;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.util.*;

@Entity
@Table(name = "users")
class AuthUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String role;

    private Instant createdAt = Instant.now();

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}

interface AuthUserRepository extends JpaRepository<AuthUser, Long> {
    Optional<AuthUser> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
}

@Configuration
class AuthSecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }
}

@RestController
@RequestMapping("/api/auth")
class AuthRestController {

    private static final Logger log = LoggerFactory.getLogger(AuthRestController.class);

    private final AuthUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestClient restClient;
    private final SecretKey signingKey;
    private final long expirationMs;

    AuthRestController(
            AuthUserRepository userRepository,
            PasswordEncoder passwordEncoder,
            RestClient.Builder restClientBuilder,
            @Value("${app.jwt.secret}") String base64Secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.restClient = restClientBuilder.build();
        this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
        this.expirationMs = expirationMs;
    }

    record RegisterReq(
            @NotBlank String fullName,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6) String password,
            @NotBlank String role,
            String companyName,
            String headline,
            String location,
            List<String> skills
    ) {}

    record LoginReq(@NotBlank @Email String email, @NotBlank String password) {}

    record AuthRes(String token, String tokenType, Long userId, String fullName, String email, String role) {}

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterReq req) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return ResponseEntity.badRequest().body(Map.of("message", "Email already registered"));
        }

        AuthUser user = new AuthUser();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(req.role().trim().toUpperCase());
        user = userRepository.save(user);

        // Notify User Service over Eureka LoadBalanced REST to initialize profile
        try {
            Map<String, Object> profilePayload = new HashMap<>();
            profilePayload.put("userId", user.getId());
            profilePayload.put("fullName", user.getFullName());
            profilePayload.put("email", user.getEmail());
            profilePayload.put("role", user.getRole());
            profilePayload.put("companyName", req.companyName());
            profilePayload.put("headline", req.headline());
            profilePayload.put("location", req.location());
            profilePayload.put("skills", req.skills());

            restClient.post()
                    .uri("http://USER-SERVICE/api/profiles/internal/init")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(profilePayload)
                    .retrieve()
                    .toBodilessEntity();
        } catch (Exception ex) {
            log.warn("User Service profile sync deferred for {}: {}", email, ex.getMessage());
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(toAuthResponse(user));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginReq req) {
        AuthUser user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElse(null);

        if (user == null || !passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid email or password"));
        }
        return ResponseEntity.ok(toAuthResponse(user));
    }

    private AuthRes toAuthResponse(AuthUser user) {
        long now = System.currentTimeMillis();
        String token = Jwts.builder()
                .subject(user.getEmail())
                .claim("role", user.getRole())
                .claim("userId", user.getId())
                .issuedAt(new Date(now))
                .expiration(new Date(now + expirationMs))
                .signWith(signingKey)
                .compact();
        return new AuthRes(token, "Bearer", user.getId(), user.getFullName(), user.getEmail(), user.getRole());
    }
}
