package et.bunnabank.customer360.domain;

/**
 * Fine-grained permissions used by Spring Security method guards.
 * Naming convention: resource:action.
 */
public enum Permission {
    CUSTOMER_VIEW("customer:view"),
    CUSTOMER_VIEW_SENSITIVE("customer:view_sensitive"),
    UNLOCK_REQUEST("account:unlock:request"),
    UNLOCK_APPROVE("account:unlock:approve"),
    UNLOCK_VIEW("account:unlock:view"),
    CBS_USER_VIEW("cbs:user:view"),
    CBS_USER_MANAGE("cbs:user:manage"),
    ERP_PASSWORD_RESET("erp:password:reset"),
    SMS_SEND("sms:send"),
    SMS_APPROVE_BULK("sms:approve_bulk"),
    SMS_TEMPLATE_MANAGE("sms:template:manage"),
    SMS_VIEW("sms:view"),
    ALERT_VIEW("alert:view"),
    ALERT_MANAGE("alert:manage"),
    ALERT_RULE_MANAGE("alert:rule:manage"),
    REPORT_VIEW("report:view"),
    REPORT_EXPORT("report:export"),
    USER_MANAGE("user:manage"),
    ROLE_ASSIGN("role:assign"),
    AUDIT_VIEW("audit:view"),
    BRANCH_MANAGE("branch:manage"),
    SYSTEM_CONFIGURE("system:configure");

    private final String code;

    Permission(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
