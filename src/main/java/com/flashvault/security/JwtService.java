package com.flashvault.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Service
public class JwtService {

    private final byte[] secretBytes;
    private final ObjectMapper objectMapper;

    public JwtService(
            @Value("${app.jwt.secret:ArenaVaultSuperSecretSigningKey2026FlashVault!}") String secret,
            ObjectMapper objectMapper) {
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.objectMapper = objectMapper;
    }

    public String generateToken(String email, String role) {
        String header = base64Url("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
        long exp = Instant.now().plusSeconds(86400).getEpochSecond();
        String payloadJson = objectMapper.writeValueAsString(Map.of("sub", email, "role", role, "exp", exp));
        String payload = base64Url(payloadJson.getBytes(StandardCharsets.UTF_8));
        String signature = sign(header + "." + payload);
        return header + "." + payload + "." + signature;
    }

    public JwtClaims parseAndVerify(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) return null;

        String expectedSig = sign(parts[0] + "." + parts[1]);
        if (!MessageDigest.isEqual(expectedSig.getBytes(StandardCharsets.UTF_8), parts[2].getBytes(StandardCharsets.UTF_8))) {
            return null;
        }

        byte[] decoded = Base64.getUrlDecoder().decode(parts[1]);
        JsonNode node = objectMapper.readTree(decoded);
        long exp = node.get("exp").asLong();
        if (Instant.now().getEpochSecond() > exp) return null;

        return new JwtClaims(node.get("sub").asText(), node.get("role").asText());
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            return base64Url(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("JWT signing error", e);
        }
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public record JwtClaims(String email, String role) {}
}