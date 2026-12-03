package et.bunnabank.customer360.domain;

public enum AlertSeverity {
    INFO(1),
    LOW(2),
    MEDIUM(3),
    HIGH(4),
    CRITICAL(5);

    private final int score;

    AlertSeverity(int score) {
        this.score = score;
    }

    public int getScore() {
        return score;
    }

    public AlertSeverity max(AlertSeverity other) {
        return other != null && other.score > this.score ? other : this;
    }
}
