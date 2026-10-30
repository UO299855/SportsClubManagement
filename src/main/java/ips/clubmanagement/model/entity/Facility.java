package ips.clubmanagement.model.entity;

import lombok.Getter;
import lombok.Setter;

import java.util.Objects;

@Setter @Getter
public class Facility {

    private Integer id;
    private String name;
    private FacilityType type;
    private Team team;
    private String alias;

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Facility other = (Facility) o;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Facility{" +
                "id=" + id +
                ", name='" + name + "'" +
                ", type='" + type + "'" +
                "}";
    }
}
