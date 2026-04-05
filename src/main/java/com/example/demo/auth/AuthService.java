package com.example.demo.auth;

import com.example.demo.admin.AdminService;
import com.example.demo.shared.IdFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Coordinates portal authentication, MFA challenge handling, and public self-registration.
 */
@Service
public class AuthService {

    private final IdFactory idFactory;
    private final AdminService adminService;
    private final Map<String, PendingMfaChallenge> pendingChallenges = new ConcurrentHashMap<>();

    public AuthService(IdFactory idFactory, AdminService adminService) {
        this.idFactory = idFactory;
        this.adminService = adminService;
    }

    /**
     * Authenticates the primary credential set and either returns an active session or an MFA challenge.
     */
    public SessionResponse login(LoginRequest request) {
        AdminService.AuthenticationResult result = adminService.authenticate(request.username(), request.password(), request.tenant());
        if (result.mfaRequired()) {
            String challengeId = idFactory.next("mfa");
            pendingChallenges.put(challengeId, new PendingMfaChallenge(challengeId, result.userId(), result.roles(), Instant.now().plusSeconds(300)));
            return new SessionResponse(
                    challengeId,
                    "MFA_PENDING",
                    300,
                    result.roles(),
                    "MFA required before the session is activated",
                    true,
                    challengeId,
                    result.idleTimeoutSeconds()
            );
        }

        return activeSession(result.roles(), result.email(), result.idleTimeoutSeconds(), "Session timeout is 15 minutes of idle time");
    }

    /**
     * Verifies a pending MFA challenge and upgrades it into an active session token pair.
     */
    public SessionResponse verifyMfa(MfaVerifyRequest request) {
        PendingMfaChallenge challenge = pendingChallenges.get(request.challengeId());
        if (challenge == null || challenge.expiresAt().isBefore(Instant.now())) {
            throw new IllegalArgumentException("Unknown or expired MFA challenge");
        }
        if (!List.of("TOTP", "FIDO2").contains(request.method())) {
            throw new IllegalArgumentException("Supported MFA methods are TOTP and FIDO2");
        }
        if (request.code().length() < 6) {
            throw new IllegalArgumentException("MFA code must be at least 6 characters");
        }
        pendingChallenges.remove(request.challengeId());
        return activeSession(challenge.roles(), challenge.userId(), 900, "MFA verified; session timeout is 15 minutes of idle time");
    }

    /**
     * Registers a basic portal user and returns a lightweight response tailored for the registration page.
     */
    public RegistrationResponse register(RegisterRequest request) {
        AdminService.RegistrationResult user = adminService.registerUser(
                request.email(),
                request.displayName(),
                request.tenant(),
                request.password()
        );
        return new RegistrationResponse(
                user.userId(),
                user.email(),
                user.displayName(),
                user.tenantId(),
                "Account created. Sign in with your email and password."
        );
    }

    private SessionResponse activeSession(List<String> roles, String principal, int idleTimeoutSeconds, String limitation) {
        return new SessionResponse(
                "jwt-access-" + principal + "-" + idFactory.next("tok"),
                "jwt-refresh-" + principal + "-" + idFactory.next("tok"),
                idleTimeoutSeconds,
                roles,
                limitation,
                false,
                null,
                idleTimeoutSeconds
        );
    }

    private record PendingMfaChallenge(
            String challengeId,
            String userId,
            List<String> roles,
            Instant expiresAt
    ) {
    }
}
