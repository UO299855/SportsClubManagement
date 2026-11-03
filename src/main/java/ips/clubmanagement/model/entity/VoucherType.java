package ips.clubmanagement.model.entity;

import java.math.BigDecimal;

public class VoucherType {

    private Integer id;
    private String name;
    private FacilityType facilityType;
    private BigDecimal price;
    private Integer includedUses;

    public VoucherType() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public FacilityType getFacilityType() {
        return facilityType;
    }

    public void setFacilityType(FacilityType facilityType) {
        this.facilityType = facilityType;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getIncludedUses() {
        return includedUses;
    }

    public void setIncludedUses(Integer includedUses) {
        this.includedUses = includedUses;
    }
}
