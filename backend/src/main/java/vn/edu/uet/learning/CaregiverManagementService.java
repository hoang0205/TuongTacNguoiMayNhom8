package vn.edu.uet.learning;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import static vn.edu.uet.learning.LearningService.error;

@Service
class CaregiverManagementService {
    record CaregiverView(long accountId, String username, String displayName, boolean enabled) {}

    private final EntityManager entities;
    private final ProfileRepository profiles;
    private final CaregiverLinkRepository links;

    CaregiverManagementService(EntityManager entities, ProfileRepository profiles, CaregiverLinkRepository links) {
        this.entities = entities;
        this.profiles = profiles;
        this.links = links;
    }

    @Transactional(readOnly = true)
    public List<CaregiverView> list(String profileId) {
        if (profiles.findById(profileId).filter(profile -> !profile.archived).isEmpty()) {
            throw error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ.");
        }
        return entities.createQuery("""
            select a from Account a, CaregiverLink l
            where l.accountId = a.id and l.profileId = :profileId order by a.id
            """, Account.class).setParameter("profileId", profileId).getResultList().stream()
            .map(a -> new CaregiverView(a.id, a.username, a.displayName, a.enabled)).toList();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void link(String profileId, long accountId) {
        Account account = entities.find(Account.class, accountId, LockModeType.PESSIMISTIC_WRITE);
        if (account == null) throw error(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản.");
        if (!Account.PARENT.equals(account.role) || !account.enabled) {
            throw error(HttpStatus.BAD_REQUEST, "Chỉ có thể liên kết tài khoản phụ huynh đang hoạt động.");
        }
        lockProfile(profileId);
        if (links.existsByAccountIdAndProfileId(accountId, profileId)) return;
        if (links.countActiveByAccountId(accountId) >= ProfileService.MAX_PROFILES) {
            throw error(HttpStatus.CONFLICT, "Mỗi tài khoản có tối đa " + ProfileService.MAX_PROFILES + " hồ sơ.");
        }
        links.save(new CaregiverLink(accountId, profileId));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void unlink(String profileId, long accountId) {
        var profile = lockProfile(profileId);
        if (!links.existsByAccountIdAndProfileId(accountId, profileId)) return;
        Account account = entities.find(Account.class, accountId);
        if (account != null && account.username.equals(profile.owner)) {
            throw error(HttpStatus.CONFLICT, "Không thể gỡ liên kết của người tạo hồ sơ.");
        }
        long remaining = entities.createQuery("""
            select count(l) from CaregiverLink l where l.profileId = :profileId and l.accountId <> :accountId
            """, Long.class).setParameter("profileId", profileId).setParameter("accountId", accountId).getSingleResult();
        if (remaining == 0) throw error(HttpStatus.CONFLICT, "Hãy thêm người chăm sóc khác trước khi gỡ liên kết cuối cùng.");
        entities.createQuery("delete from CaregiverLink l where l.profileId = :profileId and l.accountId = :accountId")
            .setParameter("profileId", profileId).setParameter("accountId", accountId).executeUpdate();
    }

    private Profile lockProfile(String profileId) {
        return profiles.lockById(profileId).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy hồ sơ."));
    }
}
