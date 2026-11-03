package ips.clubmanagement.db.tdg.receipt;

import java.time.LocalDate;

import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;

public class ReceiptDtoBuilder {

    private Integer id;
    private Integer course_id;
    private Integer client_id;
    private LocalDate emission_date;
    private LocalDate value_date;
    private Double amount;
    private String status;

    public ReceiptDtoBuilder() {}

    public ReceiptDtoBuilder(ReceiptDto dto) {
        if (dto != null) {
            this.id = dto.id();
            this.course_id = dto.courseId();
            this.client_id = dto.clientId();
            this.emission_date = dto.emissionDate();
            this.value_date = dto.valueDate();
            this.amount = dto.amount();
            this.status = dto.status();
        }
    }

    public ReceiptDtoBuilder withId(Integer id) {
        this.id = id;
        return this;
    }

    public ReceiptDtoBuilder withCourseId(Integer course_id) {
        this.course_id = course_id;
        return this;
    }

    public ReceiptDtoBuilder withClientId(Integer client_id) {
        this.client_id = client_id;
        return this;
    }

    public ReceiptDtoBuilder withEmissionDate(LocalDate emission_date) {
        this.emission_date = emission_date;
        return this;
    }

    public ReceiptDtoBuilder withValueDate(LocalDate value_date) {
        this.value_date = value_date;
        return this;
    }

    public ReceiptDtoBuilder withAmount(Double amount) {
        this.amount = amount;
        return this;
    }

    public ReceiptDtoBuilder withStatus(String status) {
        this.status = status;
        return this;
    }

    public ReceiptDto build() {
        return new ReceiptDto(
                id,
                course_id,
                client_id,
                emission_date,
                value_date,
                amount,
                status
        );
    }
}