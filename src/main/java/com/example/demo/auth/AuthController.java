package com.example.demo.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * HTTP entry points for authentication and self-registration flows used by the static portal UI.
 */
@RestController
@RequestMapping("/ui/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Starts a login attempt and may return an MFA challenge when the account requires a second factor.
     */
    @PostMapping("/login")
    public SessionResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /**
     * Completes an MFA challenge that was previously issued by {@link #login(LoginRequest)}.
     */
    @PostMapping("/mfa/verify")
    public SessionResponse verify(@Valid @RequestBody MfaVerifyRequest request) {
        return authService.verifyMfa(request);
    }

    /**
     * Creates a basic tenant-scoped portal user for MVP/demo self-service onboarding.
     */
    @PostMapping("/register")
    public RegistrationResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }
}

record LoginRequest(
        @NotBlank String username,
        @NotBlank String password,
        @NotBlank String tenant
) {
}

record MfaVerifyRequest(
        @NotBlank String challengeId,
        @NotBlank String method,
        @NotBlank String code
) {
}

record RegisterRequest(
        @Email @NotBlank String email,
        @NotBlank @Size(min = 3, max = 255) String displayName,
        @NotBlank String tenant,
        @NotBlank @Size(min = 12, max = 255) String password
) {
}

record SessionResponse(
        String accessToken,
        String refreshToken,
        int expiresIn,
        List<String> roles,
        String limitation,
        boolean mfaRequired,
        String challengeId,
        int idleTimeoutSeconds
) {
}

record RegistrationResponse(
        String userId,
        String email,
        String displayName,
        String tenantId,
        String message
) {
}
