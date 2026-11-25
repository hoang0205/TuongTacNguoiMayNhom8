package vn.edu.uet.learning;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "learner_profiles")
public class Profile {
    @Id public String id;
    // Account that created the profile; access is decided by caregiver_profiles, not by this column.
    @Column(nullable = false) public String owner;
    public String name;
    public String description;
    public boolean simulated;
    // Colour key for the avatar (LILAC, MINT, PEACH); null keeps the list-position colour.
    public String avatar;
    // Age band only (6-7, 8-9, 10-11); no birth date is stored.
    public String ageGroup;
    public Instant createdAt;
    // Soft-delete flag (F27): archived profiles are hidden from lists and rejected with 404.
    public boolean archived;
    protected Profile() {}
    Profile(String id, String owner, String name, String description) {
        this.id = id; this.owner = owner; this.name = name; this.description = description; this.simulated = true;
    }
}
