package vn.edu.uet.learning;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "profile_settings")
public class ProfileSettings {
    @Id public String profileId;
    // SMALL, MEDIUM or LARGE; largeText is kept equal to "LARGE" for older app versions.
    @Column(nullable = false) public String textSize = "MEDIUM";
    public boolean largeText;
    public boolean ttsEnabled;
    // Disables game fireworks and 3D card flip animations for sensory comfort (F16).
    public boolean reduceMotion;
    // Optional goal; the app opens the library on it and shows it on the home screen.
    public String goalSkill;
    public String goalLevel;
    @Column(nullable = false, length = 10) public String readingSpeed = "NORMAL";
    @Column(length = 80) public String voice;
    @Column(nullable = false, length = 10) public String sessionLength = "FULL";
    @Column(nullable = false) public int adultUnlockMinutes = 10;
    @Column(nullable = false) public Instant updatedAt;
    // Optimistic lock: a save based on an older version is rejected with 409.
    @Version public int version;
    protected ProfileSettings() {}
    ProfileSettings(String profileId) { this.profileId = profileId; this.ttsEnabled = true; this.updatedAt = Instant.now(); }
}
