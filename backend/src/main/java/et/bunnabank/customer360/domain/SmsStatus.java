package et.bunnabank.customer360.domain;

public enum SmsStatus {
    QUEUED,
    SCHEDULED,
    SENT,
    DELIVERED,
    FAILED,
    RETRYING,
    CANCELLED,
    BLOCKED
}
