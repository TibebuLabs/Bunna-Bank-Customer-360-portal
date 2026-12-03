package et.bunnabank.customer360.domain;

/**
 * Standardised failure / error categories reported by bank channels.
 */
public enum ChannelEventType {
    TXN_FAILED,
    TXN_DECLINED,
    TXN_TIMEOUT,
    TXN_REVERSED,
    SYSTEM_ERROR,
    AUTH_FAILURE,
    LIMIT_EXCEEDED,
    INSUFFICIENT_FUNDS,
    NETWORK_ERROR,
    FRAUD_SUSPECTED,
    DUPLICATE_TXN,
    PROVIDER_ERROR,
    OTHER
}
