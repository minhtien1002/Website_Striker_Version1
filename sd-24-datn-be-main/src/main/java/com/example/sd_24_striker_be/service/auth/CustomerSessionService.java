package com.example.sd_24_striker_be.service.auth;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class CustomerSessionService {
    private static final long SESSION_SECONDS = 24 * 60 * 60;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    private static final class Session {
        private final Integer accountId;
        private final Instant expiresAt;

        private Session(Integer accountId, Instant expiresAt) {
            this.accountId = accountId;
            this.expiresAt = expiresAt;
        }
    }

    public String issue(Integer accountId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new Session(accountId, Instant.now().plusSeconds(SESSION_SECONDS)));
        return token;
    }

    public Integer requireAccountId(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new SecurityException("Vui lòng đăng nhập lại để tiếp tục");
        }
        String token = authorization.substring(7).trim();
        Session session = sessions.get(token);
        if (session == null || !session.expiresAt.isAfter(Instant.now())) {
            sessions.remove(token);
            throw new SecurityException("Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại");
        }
        return session.accountId;
    }

    public void revoke(String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            sessions.remove(authorization.substring(7).trim());
        }
    }
}
