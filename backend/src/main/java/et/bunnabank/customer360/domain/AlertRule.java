package et.bunnabank.customer360.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;

/**
 * Configurable rule that decides which channel events become alerts, how
 * severe they are, and who is notified.
 */
@Entity
@Table(name = "alert_rules", uniqueConstraints = @UniqueConstraint(name = "uk_alert_rules_code", columnNames = "code"))
public class AlertRule extends BaseEntity {

    @Column(nullable = false, length = 60)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private ChannelType channel;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", length = 30)
    private ChannelEventType eventType;

    @Column(name = "min_amount", precision = 18, scale = 2)
    private BigDecimal minAmount;

    @Column(name = "max_amount", precision = 18, scale = 2)
    private BigDecimal maxAmount;

    @Column(name = "error_code_pattern", length = 120)
    private String errorCodePattern;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AlertSeverity severity = AlertSeverity.MEDIUM;

    @Column(name = "notify_customer", nullable = false)
    private boolean notifyCustomer = true;

    @Column(name = "notify_operations", nullable = false)
    private boolean notifyOperations = true;

    @Column(name = "operations_phone", length = 30)
    private String operationsPhone;

    @Column(name = "customer_template_code", length = 60)
    private String customerTemplateCode;

    @Column(name = "operations_template_code", length = 60)
    private String operationsTemplateCode;

    @Column(nullable = false)
    private int priority = 100;

    @Column(name = "cooldown_minutes", nullable = false)
    private int cooldownMinutes = 15;

    @Column(nullable = false)
    private boolean active = true;

    @Column(length = 500)
    private String description;

    @Column(name = "created_at", nullable = false)
    private java.time.LocalDateTime createdAt;

    @Column(name = "updated_at")
    private java.time.LocalDateTime updatedAt;

    @jakarta.persistence.PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = java.time.LocalDateTime.now();
        updatedAt = createdAt;
    }

    @jakarta.persistence.PreUpdate
    void onUpdate() {
        updatedAt = java.time.LocalDateTime.now();
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public ChannelType getChannel() {
        return channel;
    }

    public void setChannel(ChannelType channel) {
        this.channel = channel;
    }

    public ChannelEventType getEventType() {
        return eventType;
    }

    public void setEventType(ChannelEventType eventType) {
        this.eventType = eventType;
    }

    public BigDecimal getMinAmount() {
        return minAmount;
    }

    public void setMinAmount(BigDecimal minAmount) {
        this.minAmount = minAmount;
    }

    public BigDecimal getMaxAmount() {
        return maxAmount;
    }

    public void setMaxAmount(BigDecimal maxAmount) {
        this.maxAmount = maxAmount;
    }

    public String getErrorCodePattern() {
        return errorCodePattern;
    }

    public void setErrorCodePattern(String errorCodePattern) {
        this.errorCodePattern = errorCodePattern;
    }

    public AlertSeverity getSeverity() {
        return severity;
    }

    public void setSeverity(AlertSeverity severity) {
        this.severity = severity;
    }

    public boolean isNotifyCustomer() {
        return notifyCustomer;
    }

    public void setNotifyCustomer(boolean notifyCustomer) {
        this.notifyCustomer = notifyCustomer;
    }

    public boolean isNotifyOperations() {
        return notifyOperations;
    }

    public void setNotifyOperations(boolean notifyOperations) {
        this.notifyOperations = notifyOperations;
    }

    public String getOperationsPhone() {
        return operationsPhone;
    }

    public void setOperationsPhone(String operationsPhone) {
        this.operationsPhone = operationsPhone;
    }

    public String getCustomerTemplateCode() {
        return customerTemplateCode;
    }

    public void setCustomerTemplateCode(String customerTemplateCode) {
        this.customerTemplateCode = customerTemplateCode;
    }

    public String getOperationsTemplateCode() {
        return operationsTemplateCode;
    }

    public void setOperationsTemplateCode(String operationsTemplateCode) {
        this.operationsTemplateCode = operationsTemplateCode;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public int getCooldownMinutes() {
        return cooldownMinutes;
    }

    public void setCooldownMinutes(int cooldownMinutes) {
        this.cooldownMinutes = cooldownMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public java.time.LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(java.time.LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public java.time.LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(java.time.LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
