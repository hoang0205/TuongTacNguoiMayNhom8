package vn.edu.uet.learning;

import jakarta.persistence.*;

@Entity
@Table(name = "learner_profiles")
public class Profile {
    @Id public String id;
    @Column(nullable = false) public String owner;
    public String name;
    public String description;
    public boolean simulated;
    protected Profile() {}
    Profile(String id, String owner, String name, String description) {
        this.id = id; this.owner = owner; this.name = name; this.description = description; this.simulated = true;
    }
}
