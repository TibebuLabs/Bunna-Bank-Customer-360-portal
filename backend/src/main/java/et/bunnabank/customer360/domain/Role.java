package et.bunnabank.customer360.domain;

import java.util.Set;

/**
 * Bank roles. Each role carries the permissions it grants.
 * Access is still checked on the server; the frontend only hides what it can.
 */
public enum Role {
    SUPER_ADMIN("Super Administrator", Set.of(Permission.values())),

    BRANCH_MANAGER("Branch Manager", Set.of(
            Permission.CUSTOMER_VIEW,
            Permission.CUSTOMER_VIEW_SENSITIVE,
            Permission.UNLOCK_REQUEST,
            Permission.UNLOCK_APPROVE,
            Permission.UNLOCK_VIEW,
            Permission.CBS_USER_VIEW,
            Permission.CBS_USER_UNLOCK,
            Permission.CBS_USER_MANAGE,
            Permission.ERP_PASSWORD_RESET,
            Permission.SMS_SEND,
            Permission.SMS_APPROVE_BULK,
            Permission.SMS_VIEW,
            Permission.ALERT_VIEW,
            Permission.ALERT_MANAGE,
            Permission.REPORT_VIEW,
            Permission.REPORT_EXPORT
    )),

    OFFICER("Customer Service Officer", Set.of(
            Permission.CUSTOMER_VIEW,
            Permission.CUSTOMER_VIEW_SENSITIVE,
            Permission.UNLOCK_REQUEST,
            Permission.UNLOCK_VIEW,
            Permission.CBS_USER_VIEW,
            Permission.CBS_USER_UNLOCK,
            Permission.SMS_SEND,
            Permission.SMS_VIEW,
            Permission.ALERT_VIEW,
            Permission.REPORT_VIEW
    )),

    TELLER("Teller", Set.of(
            Permission.CUSTOMER_VIEW,
            Permission.UNLOCK_REQUEST,
            Permission.UNLOCK_VIEW,
            Permission.CBS_USER_VIEW,
            Permission.CBS_USER_UNLOCK,
            Permission.SMS_VIEW,
            Permission.ALERT_VIEW,
            Permission.REPORT_VIEW
    )),

    COMPLIANCE("Compliance & Audit", Set.of(
            Permission.CUSTOMER_VIEW,
            Permission.CUSTOMER_VIEW_SENSITIVE,
            Permission.UNLOCK_APPROVE,
            Permission.UNLOCK_VIEW,
            Permission.CBS_USER_VIEW,
            Permission.SMS_VIEW,
            Permission.SMS_APPROVE_BULK,
            Permission.ALERT_VIEW,
            Permission.ALERT_MANAGE,
            Permission.REPORT_VIEW,
            Permission.REPORT_EXPORT,
            Permission.AUDIT_VIEW
    )),

    IT_ADMIN("IT Administrator", Set.of(Permission.values()));

    private final String label;
    private final Set<Permission> permissions;

    Role(String label, Set<Permission> permissions) {
        this.label = label;
        this.permissions = permissions;
    }

    public String getLabel() {
        return label;
    }

    public Set<Permission> getPermissions() {
        return permissions;
    }
}
