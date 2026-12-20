package com.example.sd_24_striker_be.service.auth;

import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class StaffSessionService {
    private static final long SESSION_SECONDS = 12 * 60 * 60;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, StaffSession> sessions = new ConcurrentHashMap<>();

    /** Immutable authenticated staff identity stored for the lifetime of a session. */
    public static final class StaffSession {
        private final Integer accountId;
        private final Integer roleLevel;
        private final Integer employeeId;
        private final Instant expiresAt;

        public StaffSession(Integer accountId, Integer roleLevel, Integer employeeId, Instant expiresAt) {
            this.accountId = accountId;
            this.roleLevel = roleLevel;
            this.employeeId = employeeId;
            this.expiresAt = expiresAt;
        }

        public Integer accountId() { return accountId; }
        public Integer roleLevel() { return roleLevel; }
        public Integer employeeId() { return employeeId; }
        public Instant expiresAt() { return expiresAt; }
    }

    public String issue(Integer accountId, Integer roleLevel, Integer employeeId) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        sessions.put(token, new StaffSession(accountId, roleLevel, employeeId, Instant.now().plusSeconds(SESSION_SECONDS)));
        return token;
    }

    public StaffSession find(String authorization) {
        if (authorization == null || !authorization.startsWith("Bearer ")) return null;
        String token = authorization.substring(7).trim();
        StaffSession session = sessions.get(token);
        if (session == null || !session.expiresAt().isAfter(Instant.now())) {
            sessions.remove(token);
            return null;
        }
        return session;
    }

    public void revoke(String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            sessions.remove(authorization.substring(7).trim());
        }
    }
}
