package com.example.demo.admin;

import com.example.demo.audit.AuditLogService;
import com.example.demo.shared.IdFactory;
import com.example.demo.shared.PrincipalService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Handles administrative user, tenant, and audit operations for the portal.
 *
 * <p>This service also owns the current MVP authentication checks because the demo models portal
 * users directly in the admin domain.
 */
@Service
public class AdminService {

    private static final Set<String> ALLOWED_ROLES = Set.of("PKI_ADMIN", "KMS_ADMIN", "SECURITY_OFFICER", "AUDITOR");
    private static final Set<String> PRIVILEGED_ROLES = Set.of("PKI_ADMIN", "KMS_ADMIN", "SECURITY_OFFICER");
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int IDLE_TIMEOUT_SECONDS = 900;

    private final IdFactory idFactory;
    private final AuditLogService auditLogService;
    private final TenantRepository tenantRepository;
    private final AdminUserRepository adminUserRepository;
    private final AdminAuditEventRepository adminAuditEventRepository;
    private final PrincipalService principalService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public AdminService(IdFactory idFactory,
                        AuditLogService auditLogService,
                        TenantRepository tenantRepository,
                        AdminUserRepository adminUserRepository,
                        AdminAuditEventRepository adminAuditEventRepository,
                        PrincipalService principalService) {
        this.idFactory = idFactory;
        this.auditLogService = auditLogService;
        this.tenantRepository = tenantRepository;
        this.adminUserRepository = adminUserRepository;
        this.adminAuditEventRepository = adminAuditEventRepository;
        this.principalService = principalService;
        bootstrapIfEmpty();
    }

    /**
     * Lists portal users with a lightweight email/display-name filter for the admin screen.
     */
    public List<UserResponse> findUsers(String query) {
        return adminUserRepository.findAll().stream()
                .filter(user -> query == null || query.isBlank() || user.getEmail().contains(query) || user.getDisplayName().contains(query))
                .sorted(Comparator.comparing(AdminUserEntity::getCreatedAt).reversed())
                .map(this::toResponse)
                .toList();
    }

    /**
     * Creates an administrative or operational portal user with tenant normalization and password checks.
     */
    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String tenantId = normalizeTenantId(request.tenantId());
        validateRoles(request.roles(), request.mfaRequired());
        String rawPassword = request.password() == null || request.password().isBlank() ? generateTemporaryPassword() : request.password();
        validatePasswordPolicy(rawPassword);

        String id = idFactory.next("u");
        AdminUserEntity user = new AdminUserEntity(
                id,
                request.email(),
                request.displayName(),
                Set.copyOf(request.roles()),
                request.mfaRequired(),
                "ACTIVE",
                tenantId,
                Instant.now(),
                passwordEncoder.encode(rawPassword),
                0,
                null
        );
        adminUserRepository.save(user);
        principalService.upsertAdminUserPrincipal(user);
        appendAudit(id, "CREATE_USER", "SYSTEM");
        auditLogService.append("SYSTEM", "CREATE_USER", "USER", id, request.email() + ",tenant=" + tenantId);
        auditLogService.append("SYSTEM", "PASSWORD_HASH_UPDATED", "USER", id, "bcrypt=true");
        return toResponse(user);
    }

    /**
     * Creates a basic self-registered user intended for the public registration page.
     */
    @Transactional
    public RegistrationResult registerUser(String email, String displayName, String tenantInput, String password) {
        if (adminUserRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new IllegalArgumentException("An account with this email already exists");
        }

        String tenantId = normalizeTenantId(tenantInput);
        validatePasswordPolicy(password);

        String id = idFactory.next("u");
        AdminUserEntity user = new AdminUserEntity(
                id,
                email,
                displayName,
                Set.of("AUDITOR"),
                false,
                "ACTIVE",
                tenantId,
                Instant.now(),
                passwordEncoder.encode(password),
                0,
                null
        );
        adminUserRepository.save(user);
        principalService.upsertAdminUserPrincipal(user);
        appendAudit(id, "SELF_REGISTER", "AUTH");
        auditLogService.append("AUTH", "SELF_REGISTER", "USER", id, email + ",tenant=" + tenantId);
        auditLogService.append("AUTH", "PASSWORD_HASH_UPDATED", "USER", id, "bcrypt=true");
        return new RegistrationResult(user.getId(), user.getEmail(), user.getDisplayName(), user.getTenantId());
    }

    /**
     * Updates a user while preserving the database-level tenant foreign key by storing normalized tenant IDs.
     */
    @Transactional
    public UserResponse updateUser(String id, UpdateUserRequest request) {
        AdminUserEntity user = requireUser(id);
        String tenantId = normalizeTenantId(request.tenantId());
        validateRoles(rolesOf(user), request.mfaRequired());
        user.setEmail(request.email());
        user.setDisplayName(request.displayName());
        user.setStatus(normalizeStatus(request.status()));
        user.setMfaRequired(request.mfaRequired());
        user.setTenantId(tenantId);
        if (request.password() != null && !request.password().isBlank()) {
            validatePasswordPolicy(request.password());
            user.setPasswordHash(passwordEncoder.encode(request.password()));
            auditLogService.append("SYSTEM", "PASSWORD_HASH_UPDATED", "USER", id, "bcrypt=true");
        }
        adminUserRepository.save(user);
        principalService.upsertAdminUserPrincipal(user);
        appendAudit(id, "UPDATE_USER", "SYSTEM");
        auditLogService.append("SYSTEM", "UPDATE_USER", "USER", id, request.email() + ",tenant=" + tenantId + ",status=" + request.status());
        return toResponse(user);
    }

    @Transactional
    public UserResponse assignRoles(String id, AssignRolesRequest request) {
        AdminUserEntity user = requireUser(id);
        validateRoles(request.roles(), user.isMfaRequired());
        user.setRoles(Set.copyOf(request.roles()));
        adminUserRepository.save(user);
        principalService.upsertAdminUserPrincipal(user);
        appendAudit(id, "ASSIGN_ROLES", "SYSTEM");
        auditLogService.append("SYSTEM", "ASSIGN_ROLES", "USER", id, String.join(",", request.roles()));
        return toResponse(user);
    }

    @Transactional
    public UserResponse disableUser(String id, DisableUserRequest request) {
        AdminUserEntity user = requireUser(id);
        user.setStatus("DISABLED");
        adminUserRepository.save(user);
        appendAudit(id, "DISABLE_USER", "SYSTEM");
        auditLogService.append("SYSTEM", "DISABLE_USER", "USER", id, request.reason());
        return toResponse(user);
    }

    public List<RoleResponse> roles() {
        List<RoleResponse> responses = new ArrayList<>();
        responses.add(new RoleResponse("PKI_ADMIN", "Manage certificate authorities and certificate profiles", true));
        responses.add(new RoleResponse("KMS_ADMIN", "Manage keys, policies, and crypto operations", true));
        responses.add(new RoleResponse("SECURITY_OFFICER", "Approve sensitive actions and enforce policy", true));
        responses.add(new RoleResponse("AUDITOR", "Read-only access to immutable audit records", false));
        return responses;
    }

    public List<AuditEventResponse> auditTrail(String userId, String action, String actor, String date) {
        return adminAuditEventRepository.findAll().stream()
                .filter(event -> userId == null || userId.isBlank() || event.getUserId().equals(userId))
                .filter(event -> action == null || action.isBlank() || event.getAction().equalsIgnoreCase(action))
                .filter(event -> actor == null || actor.isBlank() || event.getActor().equalsIgnoreCase(actor))
                .filter(event -> date == null || date.isBlank() || event.getTimestamp().atZone(ZoneId.systemDefault()).toLocalDate().equals(LocalDate.parse(date)))
                .sorted(Comparator.comparing(AdminAuditEventEntity::getTimestamp).reversed())
                .map(event -> new AuditEventResponse(event.getUserId(), event.getAction(), event.getTimestamp(), event.getActor()))
                .toList();
    }

    /**
     * Authenticates portal credentials and returns the identity data needed by the auth service.
     */
    @Transactional(noRollbackFor = IllegalArgumentException.class)
    public AuthenticationResult authenticate(String username, String password, String tenantId) {
        AdminUserEntity user = adminUserRepository.findByEmailIgnoreCase(username).orElse(null);

        if (user == null) {
            appendAudit(username, "LOGIN_FAILURE", "AUTH");
            auditLogService.append("AUTH", "LOGIN_FAILURE", "USER", username, "reason=unknown_user");
            throw new IllegalArgumentException("Invalid username or password");
        }

        if (tenantId != null && !tenantId.isBlank() && user.getTenantId() != null && !tenantMatches(user.getTenantId(), tenantId)) {
            recordFailure(user, "tenant_mismatch");
            throw new IllegalArgumentException("Invalid username or password");
        }

        if ("DISABLED".equals(user.getStatus())) {
            auditLogService.append("AUTH", "LOGIN_FAILURE", "USER", user.getId(), "reason=disabled");
            throw new IllegalArgumentException("User is disabled");
        }
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())) {
            auditLogService.append("AUTH", "LOGIN_FAILURE", "USER", user.getId(), "reason=locked_until=" + user.getLockedUntil());
            throw new IllegalArgumentException("Account is locked");
        }

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            recordFailure(user, "bad_password");
            throw new IllegalArgumentException("Invalid username or password");
        }

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        adminUserRepository.save(user);
        appendAudit(user.getId(), "LOGIN_SUCCESS", "AUTH");
        auditLogService.append("AUTH", "LOGIN_SUCCESS", "USER", user.getId(), "tenant=" + user.getTenantId());
        return new AuthenticationResult(
                user.getId(),
                user.getEmail(),
                rolesOf(user),
                user.isMfaRequired(),
                user.getTenantId(),
                IDLE_TIMEOUT_SECONDS
        );
    }

    public long userCount() {
        return adminUserRepository.count();
    }

    public List<TenantResponse> tenants() {
        return tenantRepository.findAll().stream()
                .sorted(Comparator.comparing(TenantEntity::getCreatedAt).reversed())
                .map(this::toTenantResponse)
                .toList();
    }

    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        String id = idFactory.next("t");
        TenantEntity tenant = new TenantEntity(id, request.name(), "ACTIVE", Instant.now());
        tenantRepository.save(tenant);
        appendAudit(id, "CREATE_TENANT", "SYSTEM");
        auditLogService.append("SYSTEM", "CREATE_TENANT", "TENANT", id, request.name());
        return toTenantResponse(tenant);
    }

    /**
     * Returns aggregate numbers used by the dashboard and admin overview cards.
     */
    public AdminSummaryResponse summary() {
        List<AdminUserEntity> users = adminUserRepository.findAll();
        long activeUsers = users.stream().filter(user -> "ACTIVE".equals(user.getStatus())).count();
        long privilegedUsers = users.stream().filter(user -> rolesOf(user).stream().anyMatch(PRIVILEGED_ROLES::contains)).count();
        long mfaRequiredUsers = users.stream().filter(AdminUserEntity::isMfaRequired).count();
        long disabledUsers = users.stream().filter(user -> "DISABLED".equals(user.getStatus())).count();
        return new AdminSummaryResponse(
                users.size(),
                activeUsers,
                tenantRepository.count(),
                adminAuditEventRepository.count(),
                auditLogService.readAll().size(),
                privilegedUsers,
                mfaRequiredUsers,
                disabledUsers
        );
    }

    public List<Map<String, Object>> adminActivityRows() {
        return adminAuditEventRepository.findAll().stream()
                .sorted(Comparator.comparing(AdminAuditEventEntity::getTimestamp))
                .map(event -> Map.<String, Object>of(
                        "timestamp", event.getTimestamp(),
                        "userId", event.getUserId(),
                        "action", event.getAction(),
                        "actor", event.getActor(),
                        "tenant", resolveTenantForUser(event.getUserId())
                ))
                .toList();
    }

    private void recordFailure(AdminUserEntity user, String reason) {
        user.setFailedLoginAttempts(user.getFailedLoginAttempts() + 1);
        if (user.getFailedLoginAttempts() >= MAX_FAILED_ATTEMPTS) {
            user.setLockedUntil(Instant.now().plus(15, ChronoUnit.MINUTES));
            auditLogService.append("AUTH", "ACCOUNT_LOCKED", "USER", user.getId(), "failedAttempts=" + user.getFailedLoginAttempts());
        }
        adminUserRepository.save(user);
        appendAudit(user.getId(), "LOGIN_FAILURE", "AUTH");
        auditLogService.append("AUTH", "LOGIN_FAILURE", "USER", user.getId(), "reason=" + reason + ",attempt=" + user.getFailedLoginAttempts());
    }

    private void validateRoles(List<String> roles, boolean mfaRequired) {
        if (roles == null || roles.isEmpty()) {
            throw new IllegalArgumentException("At least one role is required");
        }
        for (String role : roles) {
            if (!ALLOWED_ROLES.contains(role)) {
                throw new IllegalArgumentException("Unsupported role: " + role);
            }
        }
        long privilegedCount = roles.stream().filter(PRIVILEGED_ROLES::contains).count();
        if (privilegedCount > 2) {
            throw new IllegalArgumentException("Least privilege enforcement blocks assigning more than two privileged roles");
        }
        if (roles.contains("AUDITOR") && privilegedCount > 0) {
            throw new IllegalArgumentException("Least privilege enforcement blocks mixing AUDITOR with privileged roles");
        }
        if (privilegedCount > 0 && !mfaRequired) {
            throw new IllegalArgumentException("MFA is mandatory for privileged roles");
        }
    }

    private void validatePasswordPolicy(String password) {
        boolean length = password.length() >= 12;
        boolean upper = password.chars().anyMatch(Character::isUpperCase);
        boolean lower = password.chars().anyMatch(Character::isLowerCase);
        boolean digit = password.chars().anyMatch(Character::isDigit);
        boolean special = password.chars().anyMatch(ch -> !Character.isLetterOrDigit(ch));
        if (!(length && upper && lower && digit && special)) {
            throw new IllegalArgumentException("Password policy requires >=12 chars with upper, lower, digit, and special characters");
        }
    }

    private String generateTemporaryPassword() {
        return "TempUser#" + Instant.now().getEpochSecond() % 100000 + "Aa!";
    }

    private String normalizeStatus(String status) {
        if (!List.of("ACTIVE", "DISABLED").contains(status)) {
            throw new IllegalArgumentException("Status must be ACTIVE or DISABLED");
        }
        return status;
    }

    private UserResponse toResponse(AdminUserEntity user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                rolesOf(user),
                user.getStatus(),
                user.getCreatedAt(),
                user.isMfaRequired(),
                user.getTenantId(),
                resolveTenantName(user.getTenantId()),
                user.getFailedLoginAttempts(),
                user.getLockedUntil() != null && user.getLockedUntil().isAfter(Instant.now())
        );
    }

    private TenantResponse toTenantResponse(TenantEntity tenant) {
        return new TenantResponse(tenant.getId(), tenant.getName(), tenant.getStatus(), tenant.getCreatedAt());
    }

    private AdminUserEntity requireUser(String id) {
        return adminUserRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Unknown user: " + id));
    }

    private void validateTenant(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            return;
        }
        boolean known = tenantRepository.findById(tenantId).isPresent()
                || tenantRepository.findAll().stream().anyMatch(tenant -> tenant.getName().equalsIgnoreCase(tenantId));
        if (!known) {
            throw new IllegalArgumentException("Unknown tenant: " + tenantId);
        }
    }

    private String normalizeTenantId(String tenantInput) {
        if (tenantInput == null || tenantInput.isBlank()) {
            return null;
        }
        return tenantRepository.findById(tenantInput)
                .map(TenantEntity::getId)
                .orElseGet(() -> tenantRepository.findAll().stream()
                        .filter(tenant -> tenant.getName().equalsIgnoreCase(tenantInput))
                        .map(TenantEntity::getId)
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Unknown tenant: " + tenantInput)));
    }

    private void appendAudit(String userId, String action, String actor) {
        adminAuditEventRepository.save(new AdminAuditEventEntity(userId, resolveAdminUserId(userId), action, Instant.now(), actor));
    }

    private String resolveAdminUserId(String userId) {
        if (userId == null || userId.isBlank()) {
            return null;
        }
        if (adminUserRepository.findById(userId).isPresent()) {
            return userId;
        }
        return adminUserRepository.findByEmailIgnoreCase(userId)
                .map(AdminUserEntity::getId)
                .orElse(null);
    }

    private List<String> rolesOf(AdminUserEntity user) {
        return user.getRoles().stream().toList();
    }

    private String resolveTenantForUser(String userId) {
        return adminUserRepository.findById(userId)
                .map(AdminUserEntity::getTenantId)
                .map(this::resolveTenantName)
                .orElse("SYSTEM");
    }

    private String resolveTenantName(String tenantId) {
        if (tenantId == null || tenantId.isBlank()) {
            return null;
        }
        return tenantRepository.findById(tenantId)
                .map(TenantEntity::getName)
                .orElse(tenantId);
    }

    @Transactional
    private void bootstrapIfEmpty() {
        TenantEntity seedTenant = tenantRepository.findById("t_oem_a")
                .orElseGet(() -> {
                    TenantEntity tenant = new TenantEntity("t_oem_a", "OEM-A", "ACTIVE", Instant.now());
                    tenantRepository.save(tenant);
                    appendAudit(tenant.getId(), "BOOTSTRAP_TENANT", "SYSTEM");
                    auditLogService.append("SYSTEM", "BOOTSTRAP_TENANT", "TENANT", tenant.getId(), tenant.getName());
                    return tenant;
                });

        ensureSeedAdmin("u_seed_admin", "pki.admin@example.com", "PKI Admin", "AdminPortal#2026", seedTenant.getId());
        ensureSeedAdmin("u_seed_admin_alt", "admin@example.com", "Admin Admin", "Admin@123", seedTenant.getId());
    }

    private void ensureSeedAdmin(String userId, String email, String displayName, String rawPassword, String tenantId) {
        if (adminUserRepository.findByEmailIgnoreCase(email).isPresent()) {
            return;
        }
        AdminUserEntity seed = new AdminUserEntity(
                userId,
                email,
                displayName,
                Set.of("PKI_ADMIN"),
                true,
                "ACTIVE",
                tenantId,
                Instant.now(),
                passwordEncoder.encode(rawPassword),
                0,
                null
        );
        adminUserRepository.save(seed);
        principalService.upsertAdminUserPrincipal(seed);
        appendAudit(seed.getId(), "BOOTSTRAP_ADMIN", "SYSTEM");
        auditLogService.append("SYSTEM", "BOOTSTRAP_ADMIN", "USER", seed.getId(), "Seed administrative user created");
    }

    private boolean tenantMatches(String storedTenantId, String providedTenant) {
        if (storedTenantId.equalsIgnoreCase(providedTenant)) {
            return true;
        }
        return tenantRepository.findById(storedTenantId)
                .map(TenantEntity::getName)
                .map(name -> name.equalsIgnoreCase(providedTenant))
                .orElse(false);
    }

    public record AuthenticationResult(
            String userId,
            String email,
            List<String> roles,
            boolean mfaRequired,
            String tenantId,
            int idleTimeoutSeconds
    ) {
    }

    public record RegistrationResult(
            String userId,
            String email,
            String displayName,
            String tenantId
    ) {
    }
}
