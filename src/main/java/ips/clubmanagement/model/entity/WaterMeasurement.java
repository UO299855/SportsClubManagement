package ips.clubmanagement.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

public class WaterMeasurement {

    private Integer id;
    private Facility facility;
    private Employee employee;
    private LocalDateTime measuredAt;

    private BigDecimal ph;
    private BigDecimal freeChlorine;
    private BigDecimal alkalinity;
    private BigDecimal cyanuricAcid;
    private BigDecimal calciumHardness;

    public WaterMeasurement() {
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Facility getFacility() {
        return facility;
    }

    public void setFacility(Facility facility) {
        this.facility = facility;
    }

    public LocalDateTime getMeasuredAt() {
        return measuredAt;
    }

    public void setMeasuredAt(LocalDateTime measuredAt) {
        this.measuredAt = measuredAt;
    }

    public BigDecimal getPh() {
        return ph;
    }

    public void setPh(BigDecimal ph) {
        this.ph = ph;
    }

    public BigDecimal getFreeChlorine() {
        return freeChlorine;
    }

    public void setFreeChlorine(BigDecimal freeChlorine) {
        this.freeChlorine = freeChlorine;
    }

    public BigDecimal getAlkalinity() {
        return alkalinity;
    }

    public void setAlkalinity(BigDecimal alkalinity) {
        this.alkalinity = alkalinity;
    }

    public BigDecimal getCyanuricAcid() {
        return cyanuricAcid;
    }

    public void setCyanuricAcid(BigDecimal cyanuricAcid) {
        this.cyanuricAcid = cyanuricAcid;
    }

    public BigDecimal getCalciumHardness() {
        return calciumHardness;
    }

    public void setCalciumHardness(BigDecimal calciumHardness) {
        this.calciumHardness = calciumHardness;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        WaterMeasurement other = (WaterMeasurement) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "WaterMeasurement{" +
                "id=" + id +
                ", measuredAt=" + measuredAt +
                ", ph=" + ph +
                ", freeChlorine=" + freeChlorine +
                ", alkalinity=" + alkalinity +
                ", cyanuricAcid=" + cyanuricAcid +
                ", calciumHardness=" + calciumHardness +
                "}";
    }
}
