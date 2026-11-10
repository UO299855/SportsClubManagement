package ips.clubmanagement.model.entity;

import java.time.LocalDate;
import java.util.Objects;

public class Inscription {

    private Integer id;
    private Integer memberId;
    private Integer courseId;
    private LocalDate inscriptionDate;
    private LocalDate inscriptionMonth;
    private boolean active;

    public Inscription() {
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public Integer getMemberId() {
        return memberId;
    }

    public void setMemberId(Integer memberId) {
        this.memberId = memberId;
    }

    public Integer getCourseId() {
        return courseId;
    }

    public void setCourseId(Integer courseId) {
        this.courseId = courseId;
    }

    public LocalDate getInscriptionDate() {
        return inscriptionDate;
    }

    public void setInscriptionDate(LocalDate inscriptionDate) {
        this.inscriptionDate = inscriptionDate;
    }

    public LocalDate getInscriptionMonth() {
        return inscriptionMonth;
    }

    public void setInscriptionMonth(LocalDate inscriptionMonth) {
        this.inscriptionMonth = inscriptionMonth;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        Inscription that = (Inscription) o;
        return Objects.equals(memberId, that.memberId)
                && Objects.equals(courseId, that.courseId)
                && Objects.equals(inscriptionMonth, that.inscriptionMonth);
    }

    @Override
    public int hashCode() {
        return Objects.hash(memberId, courseId, inscriptionMonth);
    }

    @Override
    public String toString() {
        return "Inscription{" +
                "id=" + id +
                ", memberId=" + memberId +
                ", courseId=" + courseId +
                ", inscriptionDate=" + inscriptionDate +
                ", inscriptionMonth=" + inscriptionMonth +
                ", active=" + active +
                '}';
    }
}
