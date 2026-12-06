package vn.edu.uet.learning;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.Length;

@Entity
@Table(name = "path_states")
class PathState {
    @Id String profileId;

    @Lob
    @Column(nullable = false, length = Length.LONG32)
    String stateJson;

    @Column(nullable = false, length = 80)
    String contentVersion;

    @Column(nullable = false)
    Instant updatedAt;

    @Version Integer version;

    protected PathState() {}

    PathState(String profileId) {
        this.profileId = profileId;
    }
}
