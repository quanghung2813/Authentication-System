package com.example.authentication_system;

import com.example.authentication_system.duration.JwtProperties;
import com.example.authentication_system.entity.User;
import com.example.authentication_system.enums.Roles;
import com.example.authentication_system.service.JwtService;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceAndDecoderTest {

    private static final String VALID_SECRET = "0123456789abcdef0123456789abcdef";

    private JwtEncoder jwtEncoder;
    private JwtDecoder jwtDecoder;
    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties(
                VALID_SECRET,
                "auth-service",
                "ecommerce-api",
                Duration.ofMinutes(15),
                Duration.ofDays(7),
                Duration.ofSeconds(20)
        );

        SecretKey secretKey = new SecretKeySpec(
                properties.secret().getBytes(StandardCharsets.UTF_8),
                "HmacSHA256"
        );

        this.jwtEncoder = new NimbusJwtEncoder(new ImmutableSecret<>(secretKey));

        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> withIssuer = JwtValidators.createDefaultWithIssuer(properties.issuer());
        OAuth2TokenValidator<Jwt> withAudience = new JwtClaimValidator<List<String>>(
                JwtClaimNames.AUD,
                aud -> aud != null && aud.contains(properties.audience())
        );
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(withIssuer, withAudience));

        this.jwtDecoder = decoder;
        this.jwtService = new JwtService(this.jwtEncoder, properties);
    }

    // Payload không chứa dữ liệu nhạy cảm
    @Test
    void shouldGenerateAndVerifyValidTokenWithoutSensitiveData() {
        User user = User.builder()
                .id(42L)
                .email("user@example.com")
                .password("{bcrypt}$2a$12$hashedsecret")
                .fullName("Nguyen Van A")
                .roles(Set.of(Roles.USER))
                .build();

        String token = jwtService.generateToken(user);
        Jwt decoded = jwtDecoder.decode(token);

        assertThat(decoded.getSubject()).isEqualTo("42");
        assertThat(decoded.getClaimAsString(JwtClaimNames.ISS)).isEqualTo("auth-service");
        assertThat(decoded.getAudience()).containsExactly("ecommerce-api");
        assertThat(decoded.getClaimAsStringList("roles")).containsExactly("USER");
        assertThat(decoded.getId()).isNotBlank();
        assertThat(decoded.getExpiresAt())
                .isEqualTo(decoded.getIssuedAt().plus(Duration.ofMinutes(15)));

        assertThat(decoded.getClaims())
                .doesNotContainKeys("password", "passwordHash", "email", "fullName");
    }

    // Token hết hạn bị từ chối
    @Test
    void shouldRejectExpiredToken() {
        Instant past = Instant.now().minus(Duration.ofMinutes(20));
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer("auth-service")
                .subject("42")
                .audience(List.of("ecommerce-api"))
                .issuedAt(past)
                .expiresAt(past.plus(Duration.ofMinutes(15)))
                .claim("roles", List.of("USER"))
                .build();

        String expiredToken = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)
        ).getTokenValue();

        assertThatThrownBy(() -> jwtDecoder.decode(expiredToken))
                .isInstanceOf(JwtValidationException.class);
    }

    // Token sai iss bị từ chối
    @Test
    void shouldRejectWrongIssuer() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer("other-service")
                .subject("42")
                .audience(List.of("ecommerce-api"))
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(15)))
                .claim("roles", List.of("USER"))
                .build();

        String wrongIssToken = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)
        ).getTokenValue();

        assertThatThrownBy(() -> jwtDecoder.decode(wrongIssToken))
                .isInstanceOf(JwtValidationException.class);
    }

    // Token sai aud bị từ chối
    @Test
    void shouldRejectWrongAudience() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .id(UUID.randomUUID().toString())
                .issuer("auth-service")
                .subject("42")
                .audience(List.of("wrong-api"))
                .issuedAt(now)
                .expiresAt(now.plus(Duration.ofMinutes(15)))
                .claim("roles", List.of("USER"))
                .build();

        String wrongAudToken = jwtEncoder.encode(
                JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)
        ).getTokenValue();

        assertThatThrownBy(() -> jwtDecoder.decode(wrongAudToken))
                .isInstanceOf(JwtValidationException.class);
    }
}