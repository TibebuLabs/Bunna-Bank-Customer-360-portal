package et.bunnabank.customer360.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

@Entity
@Table(name = "sms_templates")
public class SmsTemplate extends BaseEntity {

    @Column(nullable = false, unique = true, length = 60)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(name = "body_en", nullable = false, columnDefinition = "TEXT")
    private String bodyEn;

    @Column(name = "body_am", columnDefinition = "TEXT")
    private String bodyAm;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SmsCategory category = SmsCategory.ALERT;

    @Column(nullable = false)
    private boolean active = true;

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

    public String getBodyEn() {
        return bodyEn;
    }

    public void setBodyEn(String bodyEn) {
        this.bodyEn = bodyEn;
    }

    public String getBodyAm() {
        return bodyAm;
    }

    public void setBodyAm(String bodyAm) {
        this.bodyAm = bodyAm;
    }

    public SmsCategory getCategory() {
        return category;
    }

    public void setCategory(SmsCategory category) {
        this.category = category;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
