package kz.kyzuzatu.config;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import kz.kyzuzatu.domain.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Date;
import java.util.HexFormat;

/** Выдача и проверка JWT-токенов (HMAC-SHA256, срок 7 дней) */
@Service
public class JwtService {
    private static final Logger log = LoggerFactory.getLogger(JwtService.class);
    private static final long TTL_MS = 7L * 24 * 60 * 60 * 1000;
    private final SecretKey key;

    public JwtService(@Value("${app.jwt-secret:}") String secret) {
        this.key = Keys.hmacShaKeyFor(sha256(secret == null || secret.isBlank() ? storedSecret() : secret));
    }

    public String create(User user) {
        Date now = new Date();
        return Jwts.builder()
                .subject(String.valueOf(user.getId()))
                .claim("role", user.getRole())
                .issuedAt(now)
                .expiration(new Date(now.getTime() + TTL_MS))
                .signWith(key)
                .compact();
    }

    /** id пользователя из токена или null, если токен неверный / просрочен */
    public Long userId(String token) {
        try {
            String sub = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload().getSubject();
            return Long.valueOf(sub);
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    /** Секрет не задан в настройках — создаём случайный и храним в файле .jwt-secret, чтобы вход не слетал после перезапуска */
    private static String storedSecret() {
        Path file = Path.of(".jwt-secret");
        try {
            if (Files.exists(file)) return Files.readString(file).trim();
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            String s = HexFormat.of().formatHex(bytes);
            Files.writeString(file, s);
            log.info("Создан секрет для JWT: {}", file.toAbsolutePath());
            return s;
        } catch (IOException e) {
            log.warn("Не удалось сохранить .jwt-secret — после перезапуска всем нужно будет войти заново");
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            return HexFormat.of().formatHex(bytes);
        }
    }

    private static byte[] sha256(String s) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
