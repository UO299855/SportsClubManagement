package ips.clubmanagement.model.entity;

import java.time.LocalDate;

public class Member {

    private Integer id;
    private String name;
    private LocalDate birthDate;
    private boolean largeFamily;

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
}
