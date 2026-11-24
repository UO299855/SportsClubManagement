package ips.clubmanagement.db.tdg.receipt;

import java.time.LocalDate;

import ips.clubmanagement.db.tdg.receipt.ReceiptGateway.ReceiptDto;

public class ReceiptDtoBuilder {

    private Integer id;
    private Integer member_id;
    private LocalDate emission_date;
    private LocalDate value_date;
    private Double amount;
    private String status;
    private Integer claimCount;

    public ReceiptDtoBuilder() {}

    public ReceiptDtoBuilder(ReceiptDto dto) {
        if (dto != null) {
            this.id = dto.id();
            this.member_id = dto.memberId();
            this.emission_date = dto.emissionDate();
            this.value_date = dto.valueDate();
            this.amount = dto.amount();
            this.status = dto.status();
            this.claimCount = dto.claimCount();
        }
    }

    public ReceiptDtoBuilder withId(Integer id) {
        this.id = id;
        return this;
    }

    public ReceiptDtoBuilder withClientId(Integer client_id) {
        this.member_id = client_id;
        return this;
    }

    public ReceiptDtoBuilder withMemberId(Integer member_id) {
        this.member_id = member_id;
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

    public ReceiptDtoBuilder withClaimCount(Integer claimCount) {
        this.claimCount = claimCount;
        return this;
    }

    public ReceiptDto build() {
        return new ReceiptDto(
                id,
                member_id,
                emission_date,
                value_date,
                amount,
                status,
                claimCount
        );
    }
}
