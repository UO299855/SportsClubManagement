package ips.clubmanagement.model.entity;

import java.time.LocalDate;

public class Member {

    private Integer id;
    private String name;
    private LocalDate birthDate;
    private boolean largeFamily;
    private String iban;
    private String nif;
    private boolean active = true;
    private boolean dataTermsAccepted;

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public boolean isDataTermsAccepted() {
        return dataTermsAccepted;
    }

    public void setDataTermsAccepted(boolean dataTermsAccepted) {
        this.dataTermsAccepted = dataTermsAccepted;
    }

    public Member() {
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

    public LocalDate getBirthDate() {
        return birthDate;
    }

    public void setBirthDate(LocalDate birthDate) {
        this.birthDate = birthDate;
    }

    public boolean isLargeFamily() {
        return largeFamily;
    }

    public void setLargeFamily(boolean largeFamily) {
        this.largeFamily = largeFamily;
    }

    public String getIban() {
        return iban;
    }

    public void setIban(String iban) {
        this.iban = iban;
    }

    public String getNif() {
        return nif;
    }

    public void setNif(String nif) {
        this.nif = nif;
    }
}
