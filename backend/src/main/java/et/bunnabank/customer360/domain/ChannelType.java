package et.bunnabank.customer360.domain;

/**
 * Delivery / transaction channels that can raise operational events.
 */
public enum ChannelType {
    ATM,
    POS,
    MOBILE,
    ONLINE,
    USSD,
    BRANCH,
    AGENT,
    CARD,
    API,
    SWIFT,
    SYSTEM
}
