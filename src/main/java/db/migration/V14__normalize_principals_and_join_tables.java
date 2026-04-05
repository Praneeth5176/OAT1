package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class V14__normalize_principals_and_join_tables extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection connection = context.getConnection();
        createPrincipalStructures(connection);
        backfillPrincipals(connection);
        addActorPrincipalLinks(connection);
        createJoinTables(connection);
        backfillRoleAndPolicyCollections(connection);
        addForeignKeys(connection);
    }

    private void createPrincipalStructures(Connection connection) throws Exception {
        execute(connection, """
                create table if not exists principals (
                    principal_id varchar(64) primary key,
                    external_ref varchar(255) not null unique,
                    display_name varchar(255) not null,
                    principal_type varchar(32) not null,
                    created_at timestamp with time zone not null
                )
                """);
        addColumnIfMissing(connection, "enrollment_requests", "requester_principal_id", "varchar(64)");
        addColumnIfMissing(connection, "pending_certificate_operations", "requested_by_principal_id", "varchar(64)");
        addColumnIfMissing(connection, "approval_actions", "approver_principal_id", "varchar(64)");
        addColumnIfMissing(connection, "approval_workflows", "rejected_by_principal_id", "varchar(64)");
        addColumnIfMissing(connection, "kms_crypto_operations", "requester_principal_id", "varchar(64)");
    }

    private void backfillPrincipals(Connection connection) throws Exception {
        Map<String, String> adminByEmail = new HashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("select user_id, email, display_name, created_at from admin_users")) {
            while (resultSet.next()) {
                String userId = resultSet.getString("user_id");
                String email = resultSet.getString("email");
                String displayName = resultSet.getString("display_name");
                Timestamp createdAt = resultSet.getTimestamp("created_at");
                upsertPrincipal(connection, userId, email, displayName, "ADMIN_USER", createdAt == null ? Instant.now() : createdAt.toInstant());
                adminByEmail.put(email.toLowerCase(Locale.ROOT), userId);
            }
        }

        backfillPrincipalColumn(connection, "enrollment_requests", "requester", "request_id", "requester_principal_id", adminByEmail);
        backfillPrincipalColumn(connection, "pending_certificate_operations", "requested_by", "operation_id", "requested_by_principal_id", adminByEmail);
        backfillPrincipalColumn(connection, "approval_actions", "approver", "action_id", "approver_principal_id", adminByEmail);
        backfillPrincipalColumn(connection, "approval_workflows", "rejected_by", "workflow_id", "rejected_by_principal_id", adminByEmail);
        backfillPrincipalColumn(connection, "kms_crypto_operations", "requester", "operation_id", "requester_principal_id", adminByEmail);
    }

    private void backfillPrincipalColumn(Connection connection,
                                         String tableName,
                                         String sourceColumn,
                                         String idColumn,
                                         String principalColumn,
                                         Map<String, String> adminByEmail) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("select " + idColumn + ", " + sourceColumn + " from " + tableName)) {
            int idColumnType = columnType(connection, tableName, idColumn);
            while (resultSet.next()) {
                Object rowId = resultSet.getObject(idColumn);
                String value = resultSet.getString(sourceColumn);
                if (value == null || value.isBlank()) {
                    continue;
                }
                String principalId = adminByEmail.getOrDefault(value.toLowerCase(Locale.ROOT), value);
                if (!principalId.equals(value) || existsAdminPrincipal(connection, principalId)) {
                    updatePrincipalRef(connection, tableName, idColumn, idColumnType, principalColumn, rowId, principalId);
                    continue;
                }
                String generatedId = generatedPrincipalId(value);
                upsertPrincipal(connection, generatedId, value, value, "EXTERNAL", Instant.now());
                updatePrincipalRef(connection, tableName, idColumn, idColumnType, principalColumn, rowId, generatedId);
            }
        }
    }

    private void addActorPrincipalLinks(Connection connection) throws Exception {
        execute(connection, "create index if not exists idx_enrollment_requests_requester_principal on enrollment_requests (requester_principal_id)");
        execute(connection, "create index if not exists idx_pending_certificate_operations_requested_by_principal on pending_certificate_operations (requested_by_principal_id)");
        execute(connection, "create index if not exists idx_approval_actions_approver_principal on approval_actions (approver_principal_id)");
        execute(connection, "create index if not exists idx_approval_workflows_rejected_by_principal on approval_workflows (rejected_by_principal_id)");
        execute(connection, "create index if not exists idx_kms_crypto_operations_requester_principal on kms_crypto_operations (requester_principal_id)");
    }

    private void createJoinTables(Connection connection) throws Exception {
        execute(connection, """
                create table if not exists admin_user_roles (
                    user_id varchar(64) not null,
                    role_name varchar(128) not null,
                    primary key (user_id, role_name)
                )
                """);
        execute(connection, """
                create table if not exists approval_workflow_roles (
                    workflow_id varchar(64) not null,
                    role_name varchar(128) not null,
                    primary key (workflow_id, role_name)
                )
                """);
        execute(connection, """
                create table if not exists kms_policy_allowed_algorithms (
                    policy_id varchar(64) not null,
                    algorithm varchar(128) not null,
                    primary key (policy_id, algorithm)
                )
                """);
        execute(connection, """
                create table if not exists kms_policy_allowed_curves (
                    policy_id varchar(64) not null,
                    curve_name varchar(128) not null,
                    primary key (policy_id, curve_name)
                )
                """);
        execute(connection, """
                create table if not exists kms_policy_allowed_roles (
                    policy_id varchar(64) not null,
                    role_name varchar(128) not null,
                    primary key (policy_id, role_name)
                )
                """);
        execute(connection, """
                create table if not exists kms_policy_approval_requirements (
                    policy_id varchar(64) not null,
                    operation_name varchar(128) not null,
                    primary key (policy_id, operation_name)
                )
                """);
    }

    private void backfillRoleAndPolicyCollections(Connection connection) throws Exception {
        backfillCollection(connection, "admin_users", "user_id", "roles_csv", "admin_user_roles", "user_id", "role_name");
        backfillCollection(connection, "approval_workflows", "workflow_id", "approver_roles_csv", "approval_workflow_roles", "workflow_id", "role_name");
        backfillCollection(connection, "kms_policies", "policy_id", "allowed_algorithms_csv", "kms_policy_allowed_algorithms", "policy_id", "algorithm");
        backfillCollection(connection, "kms_policies", "policy_id", "allowed_curves_csv", "kms_policy_allowed_curves", "policy_id", "curve_name");
        backfillCollection(connection, "kms_policies", "policy_id", "allowed_roles_csv", "kms_policy_allowed_roles", "policy_id", "role_name");
        backfillCollection(connection, "kms_policies", "policy_id", "approval_required_for_csv", "kms_policy_approval_requirements", "policy_id", "operation_name");
    }

    private void addForeignKeys(Connection connection) throws Exception {
        addForeignKeyIfMissing(connection, "fk_enrollment_requests_requester_principal", "enrollment_requests", "requester_principal_id", "principals", "principal_id");
        addForeignKeyIfMissing(connection, "fk_pending_certificate_operations_requested_by_principal", "pending_certificate_operations", "requested_by_principal_id", "principals", "principal_id");
        addForeignKeyIfMissing(connection, "fk_approval_actions_approver_principal", "approval_actions", "approver_principal_id", "principals", "principal_id");
        addForeignKeyIfMissing(connection, "fk_approval_workflows_rejected_by_principal", "approval_workflows", "rejected_by_principal_id", "principals", "principal_id");
        addForeignKeyIfMissing(connection, "fk_kms_crypto_operations_requester_principal", "kms_crypto_operations", "requester_principal_id", "principals", "principal_id");
        addForeignKeyIfMissing(connection, "fk_admin_user_roles_user", "admin_user_roles", "user_id", "admin_users", "user_id");
        addForeignKeyIfMissing(connection, "fk_approval_workflow_roles_workflow", "approval_workflow_roles", "workflow_id", "approval_workflows", "workflow_id");
        addForeignKeyIfMissing(connection, "fk_kms_policy_allowed_algorithms_policy", "kms_policy_allowed_algorithms", "policy_id", "kms_policies", "policy_id");
        addForeignKeyIfMissing(connection, "fk_kms_policy_allowed_curves_policy", "kms_policy_allowed_curves", "policy_id", "kms_policies", "policy_id");
        addForeignKeyIfMissing(connection, "fk_kms_policy_allowed_roles_policy", "kms_policy_allowed_roles", "policy_id", "kms_policies", "policy_id");
        addForeignKeyIfMissing(connection, "fk_kms_policy_approval_requirements_policy", "kms_policy_approval_requirements", "policy_id", "kms_policies", "policy_id");
    }

    private void backfillCollection(Connection connection,
                                    String sourceTable,
                                    String idColumn,
                                    String csvColumn,
                                    String targetTable,
                                    String targetIdColumn,
                                    String valueColumn) throws Exception {
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("select " + idColumn + ", " + csvColumn + " from " + sourceTable)) {
            while (resultSet.next()) {
                String id = resultSet.getString(idColumn);
                String csv = resultSet.getString(csvColumn);
                for (String value : splitCsv(csv)) {
                    try (PreparedStatement insert = connection.prepareStatement(
                            "insert into " + targetTable + " (" + targetIdColumn + ", " + valueColumn + ") values (?, ?) on conflict do nothing")) {
                        insert.setString(1, id);
                        insert.setString(2, value);
                        insert.executeUpdate();
                    }
                }
            }
        }
    }

    private List<String> splitCsv(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        List<String> parts = new ArrayList<>();
        for (String item : value.split(",")) {
            String trimmed = item.trim();
            if (!trimmed.isEmpty()) {
                parts.add(trimmed);
            }
        }
        return parts;
    }

    private void updatePrincipalRef(Connection connection,
                                    String table,
                                    String idColumn,
                                    int idColumnType,
                                    String principalColumn,
                                    Object rowId,
                                    String principalId) throws Exception {
        try (PreparedStatement update = connection.prepareStatement("update " + table + " set " + principalColumn + " = ? where " + idColumn + " = ?")) {
            update.setString(1, principalId);
            bindValue(update, 2, idColumnType, rowId);
            update.executeUpdate();
        }
    }

    private boolean existsAdminPrincipal(Connection connection, String principalId) throws Exception {
        try (PreparedStatement query = connection.prepareStatement("select 1 from principals where principal_id = ?")) {
            query.setString(1, principalId);
            try (ResultSet resultSet = query.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    private void upsertPrincipal(Connection connection, String principalId, String externalRef, String displayName, String type, Instant createdAt) throws Exception {
        if (existsAdminPrincipal(connection, principalId)) {
            return;
        }
        try (PreparedStatement insert = connection.prepareStatement(
                "insert into principals (principal_id, external_ref, display_name, principal_type, created_at) values (?, ?, ?, ?, ?)")) {
            insert.setString(1, principalId);
            insert.setString(2, externalRef);
            insert.setString(3, displayName);
            insert.setString(4, type);
            insert.setTimestamp(5, Timestamp.from(createdAt));
            insert.executeUpdate();
        }
    }

    private void addColumnIfMissing(Connection connection, String tableName, String columnName, String columnDefinition) throws Exception {
        if (columnExists(connection, tableName, columnName)) {
            return;
        }
        execute(connection, "alter table " + tableName + " add column " + columnName + " " + columnDefinition);
    }

    private boolean columnExists(Connection connection, String tableName, String columnName) throws Exception {
        try (ResultSet resultSet = connection.getMetaData().getColumns(null, null, tableName.toUpperCase(Locale.ROOT), columnName.toUpperCase(Locale.ROOT))) {
            return resultSet.next();
        }
    }

    private int columnType(Connection connection, String tableName, String columnName) throws Exception {
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet resultSet = metaData.getColumns(null, null, tableName.toUpperCase(Locale.ROOT), columnName.toUpperCase(Locale.ROOT))) {
            if (resultSet.next()) {
                return resultSet.getInt("DATA_TYPE");
            }
        }
        try (ResultSet resultSet = metaData.getColumns(null, null, tableName.toLowerCase(Locale.ROOT), columnName.toLowerCase(Locale.ROOT))) {
            if (resultSet.next()) {
                return resultSet.getInt("DATA_TYPE");
            }
        }
        return Types.VARCHAR;
    }

    private void bindValue(PreparedStatement statement, int index, int jdbcType, Object value) throws Exception {
        if (value == null) {
            statement.setNull(index, jdbcType);
            return;
        }
        switch (jdbcType) {
            case Types.BIGINT -> statement.setLong(index, ((Number) value).longValue());
            case Types.INTEGER, Types.SMALLINT, Types.TINYINT -> statement.setInt(index, ((Number) value).intValue());
            default -> statement.setObject(index, value);
        }
    }

    private boolean foreignKeyExists(Connection connection, String tableName, String foreignKeyName) throws Exception {
        try (ResultSet resultSet = connection.getMetaData().getImportedKeys(null, null, tableName.toUpperCase(Locale.ROOT))) {
            while (resultSet.next()) {
                if (foreignKeyName.equalsIgnoreCase(resultSet.getString("FK_NAME"))) {
                    return true;
                }
            }
            return false;
        }
    }

    private void addForeignKeyIfMissing(Connection connection, String fkName, String table, String column, String refTable, String refColumn) throws Exception {
        if (foreignKeyExists(connection, table, fkName)) {
            return;
        }
        execute(connection, "alter table " + table + " add constraint " + fkName + " foreign key (" + column + ") references " + refTable + " (" + refColumn + ")");
    }

    private void execute(Connection connection, String sql) throws Exception {
        try (Statement statement = connection.createStatement()) {
            statement.execute(sql);
        }
    }

    private String generatedPrincipalId(String value) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] bytes = digest.digest(value.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8));
        StringBuilder builder = new StringBuilder("pr_");
        for (int index = 0; index < 12; index++) {
            builder.append(String.format("%02x", bytes[index]));
        }
        return builder.toString();
    }
}
