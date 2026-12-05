package vn.edu.uet.learning;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import static vn.edu.uet.learning.LearningService.error;

@Service
class AccountManagementService {
    record CreateInput(String username, String password, String displayName, String role) {}
    record UpdateInput(String displayName, Boolean enabled) {}
    record AccountView(long id, String username, String displayName, String role, boolean enabled) {}

    private static final List<String> MANAGED_ROLES = List.of(Account.PARENT, Account.TEACHER);

    private final EntityManager entities;
    private final AccountRepository accounts;
    private final PasswordEncoder encoder;
    private final ProfileRepository profiles;
    private final CaregiverLinkRepository caregivers;
    private final SchoolClassRepository classes;
    private final boolean seedDemo;

    AccountManagementService(EntityManager entities, AccountRepository accounts, PasswordEncoder encoder,
                             ProfileRepository profiles, CaregiverLinkRepository caregivers, SchoolClassRepository classes,
                             @Value("${app.seed-demo:true}") boolean seedDemo) {
        this.entities = entities;
        this.accounts = accounts;
        this.encoder = encoder;
        this.profiles = profiles;
        this.caregivers = caregivers;
        this.classes = classes;
        this.seedDemo = seedDemo;
    }

    @Transactional(readOnly = true)
    public List<AccountView> list() {
        return entities.createQuery("select a from Account a where a.role in :roles order by a.id", Account.class)
            .setParameter("roles", MANAGED_ROLES).getResultList().stream().map(AccountManagementService::view).toList();
    }

    @Transactional(readOnly = true)
    public AccountView detail(long id) {
        return view(managedAccount(entities.find(Account.class, id)));
    }

    @Transactional
    public AccountView create(CreateInput input) {
        if (input.role() == null || !MANAGED_ROLES.contains(input.role())) {
            throw error(HttpStatus.BAD_REQUEST, "Chỉ tạo được tài khoản phụ huynh hoặc giáo viên.");
        }
        String username = AccountInputs.username(input.username()).toLowerCase(Locale.ROOT);
        String password = AccountInputs.newPassword(input.password());
        String name = displayName(input.displayName());
        if (accounts.existsByUsernameIgnoreCase(username)) throw duplicateUsername();
        try {
            return view(accounts.saveAndFlush(new Account(username, encoder.encode(password), name, input.role())));
        } catch (DataIntegrityViolationException duplicate) {
            throw duplicateUsername();
        }
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AccountView update(long id, UpdateInput input) {
        Account account = managedAccount(entities.find(Account.class, id, LockModeType.PESSIMISTIC_WRITE));
        if (input.displayName() == null && input.enabled() == null) {
            throw error(HttpStatus.BAD_REQUEST, "Cần cung cấp tên hiển thị hoặc trạng thái tài khoản.");
        }
        if (input.displayName() != null) account.displayName = displayName(input.displayName());
        if (Boolean.FALSE.equals(input.enabled()) && account.enabled && Account.TEACHER.equals(account.role)) {
            boolean assigned = !entities.createQuery("select c.id from SchoolClass c where c.teacherAccountId = :id", Long.class)
                .setParameter("id", id).setMaxResults(1).getResultList().isEmpty();
            if (assigned) throw error(HttpStatus.CONFLICT, "Hãy chuyển các lớp sang giáo viên khác trước khi vô hiệu hóa tài khoản.");
        }
        if (input.enabled() != null) account.enabled = input.enabled();
        return view(account);
    }

    @Transactional
    public AccountView renameSelf(String username, String name) {
        Account account = accounts.lockByUsername(username).filter(a -> a.enabled)
            .orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "Tài khoản không còn hoạt động."));
        account.displayName = displayName(name);
        return view(account);
    }

    @Transactional
    public void resetPassword(long id, String password) {
        Account account = managedAccount(entities.find(Account.class, id, LockModeType.PESSIMISTIC_WRITE));
        account.passwordHash = encoder.encode(AccountInputs.newPassword(password));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(long id) {
        Account account = managedAccount(entities.find(Account.class, id, LockModeType.PESSIMISTIC_WRITE));
        if (seedDemo && List.of("parent", "other-parent", "teacher").contains(account.username)) {
            throw error(HttpStatus.CONFLICT, "Tài khoản mẫu được tạo lại tự động và không thể xóa khi còn bật dữ liệu mẫu.");
        }
        if (profiles.existsByOwner(account.username) || caregivers.existsByAccountId(id)
                || !classes.findByTeacherAccountIdOrderById(id).isEmpty()) {
            throw error(HttpStatus.CONFLICT, "Hãy xử lý hồ sơ và lớp đang liên kết với tài khoản trước khi xóa.");
        }
        accounts.delete(account);
    }

    private static Account managedAccount(Account account) {
        if (account == null || !MANAGED_ROLES.contains(account.role)) {
            throw error(HttpStatus.NOT_FOUND, "Không tìm thấy tài khoản phụ huynh hoặc giáo viên.");
        }
        return account;
    }

    private static String displayName(String value) {
        String name = value == null ? "" : value.strip();
        if (name.isEmpty() || name.length() > 100) {
            throw error(HttpStatus.BAD_REQUEST, "Tên hiển thị cần từ 1 đến 100 ký tự.");
        }
        return name;
    }

    private static RuntimeException duplicateUsername() {
        return error(HttpStatus.CONFLICT, "Tên đăng nhập đã được sử dụng.");
    }

    private static AccountView view(Account account) {
        return new AccountView(account.id, account.username, account.displayName, account.role, account.enabled);
    }
}
