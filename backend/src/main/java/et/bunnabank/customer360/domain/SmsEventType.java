package et.bunnabank.customer360.domain;

/**
 * Lifecycle events for an SMS. Every state change is written as an event so
 * operations staff can reconstruct exactly what happened to a message.
 */
public enum SmsEventType {
    CREATED,
    SCHEDULED,
    QUEUED,
    DISPATCHED,
    SENT,
    DELIVERED,
    FAILED,
    RETRY_SCHEDULED,
    RETRY_EXHAUSTED,
    CANCELLED,
    BLOCKED,
    CALLBACK_RECEIVED,
    INBOUND_RECEIVED,
    INBOUND_REPLY,
    OPT_OUT,
    OPT_IN,
    NOTE
}
