package ips.clubmanagement.model.entity;

import java.util.Objects;

public class Member {

    private Integer id;
    private String name;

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


}
