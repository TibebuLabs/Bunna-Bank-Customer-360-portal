package et.bunnabank.customer360.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "branches")
public class Branch extends BaseEntity {

    @Column(name = "sol_id", nullable = false, unique = true)
    private Integer solId;

    @Column(nullable = false, length = 60)
    private String code;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "amharic_name", length = 150)
    private String amharicName;

    @Column(length = 40)
    private String phone;

    @Column(length = 120)
    private String manager;

    @Column(name = "manager_phone", length = 40)
    private String managerPhone;

    @Column(name = "alt_phone", length = 40)
    private String altPhone;

    @Column(length = 120)
    private String csm;

    @Column(name = "csm_phone", length = 40)
    private String csmPhone;

    @Column(length = 120)
    private String district;

    @Column(length = 60)
    private String region;

    @Column(length = 255)
    private String location;

    public Integer getSolId() {
        return solId;
    }

    public void setSolId(Integer solId) {
        this.solId = solId;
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

    public String getAmharicName() {
        return amharicName;
    }

    public void setAmharicName(String amharicName) {
        this.amharicName = amharicName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getManager() {
        return manager;
    }

    public void setManager(String manager) {
        this.manager = manager;
    }

    public String getManagerPhone() {
        return managerPhone;
    }

    public void setManagerPhone(String managerPhone) {
        this.managerPhone = managerPhone;
    }

    public String getAltPhone() {
        return altPhone;
    }

    public void setAltPhone(String altPhone) {
        this.altPhone = altPhone;
    }

    public String getCsm() {
        return csm;
    }

    public void setCsm(String csm) {
        this.csm = csm;
    }

    public String getCsmPhone() {
        return csmPhone;
    }

    public void setCsmPhone(String csmPhone) {
        this.csmPhone = csmPhone;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }
}
