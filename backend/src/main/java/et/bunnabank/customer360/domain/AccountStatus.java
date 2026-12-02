package et.bunnabank.customer360.domain;

public enum AccountStatus {
    ACTIVE("A"),
    FROZEN("F"),
    DORMANT("D"),
    CLOSED("C");

    private final String code;

    AccountStatus(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    public static AccountStatus fromCode(String code) {
        if (code == null) return ACTIVE;
        return switch (code.toUpperCase()) {
            case "A" -> ACTIVE;
            case "F" -> FROZEN;
            case "D" -> DORMANT;
            case "C" -> CLOSED;
            default -> ACTIVE;
        };
    }
}
