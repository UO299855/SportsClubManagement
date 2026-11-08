package ips.clubmanagement.db.tdg.inscription;

import ips.clubmanagement.db.tdg.inscription.InscriptionGateway.InscriptionDto;

import java.time.LocalDate;

public class InscriptionDtoBuilder {

    private Integer id;
    private Integer memberId;
    private Integer courseId;
    private LocalDate inscriptionDate;
    private LocalDate inscriptionMonth;
    private boolean active = true;

    public InscriptionDtoBuilder() {
    }

    public InscriptionDtoBuilder(InscriptionDto dto) {
        if (dto != null) {
            this.id = dto.id();
            this.memberId = dto.memberId();
            this.courseId = dto.courseId();
            this.inscriptionDate = dto.inscriptionDate();
            this.inscriptionMonth = dto.inscriptionMonth();
            this.active = dto.active();
        }
    }

    public InscriptionDtoBuilder withId(Integer id) {
        this.id = id;
        return this;
    }

    public InscriptionDtoBuilder withMemberId(Integer memberId) {
        this.memberId = memberId;
        return this;
    }

    public InscriptionDtoBuilder withCourseId(Integer courseId) {
        this.courseId = courseId;
        return this;
    }

    public InscriptionDtoBuilder withInscriptionDate(LocalDate inscriptionDate) {
        this.inscriptionDate = inscriptionDate;
        return this;
    }

    public InscriptionDtoBuilder withInscriptionMonth(LocalDate inscriptionMonth) {
        this.inscriptionMonth = inscriptionMonth;
        return this;
    }

    public InscriptionDtoBuilder withActive(boolean active) {
        this.active = active;
        return this;
    }

    public InscriptionDto build() {
        return new InscriptionDto(
                id,
                memberId,
                courseId,
                inscriptionDate,
                inscriptionMonth,
                active
        );
    }
}
