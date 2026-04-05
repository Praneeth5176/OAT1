package com.example.demo.admin;

import com.example.demo.audit.AuditLogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.io.Serializable;
import java.util.Comparator;
import java.util.List;

@RestController
@RequestMapping("/ui/admin")
public class AdminController {

    private final AdminService adminService;
    private final AuditLogService auditLogService;

    public AdminController(AdminService adminService, AuditLogService auditLogService) {
        this.adminService = adminService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/users")
    public List<UserResponse> users(@RequestParam(required = false) String query) {
        return adminService.findUsers(query);
    }

    @PostMapping("/users")
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return adminService.createUser(request);
    }

    @PutMapping("/users/{id}")
    public UserResponse updateUser(@PathVariable String id, @Valid @RequestBody UpdateUserRequest request) {
        return adminService.updateUser(id, request);
    }

    @PutMapping("/users/{id}/roles")
    public UserResponse assignRoles(@PathVariable String id, @Valid @RequestBody AssignRolesRequest request) {
        return adminService.assignRoles(id, request);
    }

    @PutMapping("/users/{id}/disable")
    public UserResponse disableUser(@PathVariable String id, @Valid @RequestBody DisableUserRequest request) {
        return adminService.disableUser(id, request);
    }

    @GetMapping("/roles")
    public List<RoleResponse> roles() {
        return adminService.roles();
    }

    @GetMapping("/audit")
    public List<AuditEventResponse> audit(
            @RequestParam(required = false) String userId,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String date
    ) {
        return adminService.auditTrail(userId, action, actor, date);
    }

    @GetMapping("/audit-chain")
    public List<AuditLogService.AuditRecordView> auditChain(@RequestParam(required = false) String resourceId) {
        return auditLogService.readForResource(resourceId).stream()
                .sorted(Comparator.comparing(AuditLogService.AuditRecordView::timestamp).reversed())
                .toList();
    }

    @GetMapping("/tenants")
    public List<TenantResponse> tenants() {
        return adminService.tenants();
    }

    @PostMapping("/tenants")
    public TenantResponse createTenant(@Valid @RequestBody CreateTenantRequest request) {
        return adminService.createTenant(request);
    }

    @GetMapping("/summary")
    public AdminSummaryResponse summary() {
        return adminService.summary();
    }
}

record CreateUserRequest(
        @Email @NotBlank String email,
        @NotBlank String displayName,
        @NotEmpty List<String> roles,
        boolean mfaRequired,
        String tenantId,
        String password
) {
}

record UpdateUserRequest(
        @Email @NotBlank String email,
        @NotBlank String displayName,
        @NotBlank String status,
        boolean mfaRequired,
        String tenantId,
        String password
) {
}

record AssignRolesRequest(@NotEmpty List<String> roles) {
}

record DisableUserRequest(@NotBlank String reason) {
}

record UserResponse(
        String id,
        String email,
        String displayName,
        List<String> roles,
        String status,
        Instant createdAt,
        boolean mfaRequired,
        String tenantId,
        String tenantName,
        int failedLoginAttempts,
        boolean locked
) {
}

record AuditEventResponse(
        String userId,
        String action,
        Instant timestamp,
        String actor
) implements Serializable {
}

record CreateTenantRequest(@NotBlank String name) {
}

record TenantResponse(
        String id,
        String name,
        String status,
        Instant createdAt
) {
}

record RoleResponse(
        String role,
        String description,
        boolean privileged
) {
}

record AdminSummaryResponse(
        long totalUsers,
        long activeUsers,
        long totalTenants,
        long auditEvents,
        long auditChainEvents,
        long privilegedUsers,
        long mfaRequiredUsers,
        long disabledUsers
) {
}
