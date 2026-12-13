package vn.edu.hcmute.uteshop;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
class UserService {
    public record UserRow(AccountView account, long productCount) {}
    public record OwnerOption(Long id, String name, String username) {}

    private final AccountRepository accounts;
    private final RoleRepository roles;
    private final ProductRepository products;
    private final OtpRepository tokens;
    private final AccountMapper mapper;
    private final PasswordEncoder encoder;

    UserService(AccountRepository accounts, RoleRepository roles, ProductRepository products,
                OtpRepository tokens, AccountMapper mapper, PasswordEncoder encoder) {
        this.accounts = accounts;
        this.roles = roles;
        this.products = products;
        this.tokens = tokens;
        this.mapper = mapper;
        this.encoder = encoder;
    }

    public Page<UserRow> search(String keyword, int page, int size) {
        String key = Validation.keyword(keyword);
        Page<Account> result = accounts.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCaseOrFullNameContainingIgnoreCase(
                key, key, key, Validation.page(page, size));
        Map<Long, Long> counts = new HashMap<>();
        if (result.hasContent()) {
            var ids = result.getContent().stream().map(Account::getId).toList();
            products.totalsByOwner(ids).forEach(row -> counts.put(row.getOwnerId(), row.getAmount()));
        }
        return result.map(account -> new UserRow(mapper.toView(account), counts.getOrDefault(account.getId(), 0L)));
    }

    public UserRow view(Long id) {
        Account account = accounts.findWithRoleById(id).orElseThrow(UserService::missing);
        return new UserRow(mapper.toView(account), products.countByOwnerId(id));
    }

    public List<OwnerOption> owners() {
        return accounts.findAllByOrderByFullNameAscIdAsc().stream()
                .map(a -> new OwnerOption(a.getId(), a.getFullName(), a.getUsername())).toList();
    }

    @Transactional
    public void create(UserForm form) {
        Validation.password(form.getPassword());
        Account account = mapper.toEntity(form.identity(null));
        account.setEnabled(form.isEnabled());
        account.setRole(role(form.getRoleName()));
        account.setPassword(encoder.encode(form.getPassword()));
        accounts.saveAndFlush(account);
    }

    @Transactional
    public void update(Long id, UserForm form, ShopPrincipal actor) {
        accounts.lockAdminRole().orElseThrow();
        Account account = accounts.lockById(id).orElseThrow(UserService::missing);
        boolean staysAdmin = form.isEnabled() && "ROLE_ADMIN".equals(form.getRoleName());
        if (!staysAdmin) {
            verifyAdminRemoval(account, actor);
        }
        mapper.apply(form.identity(account.getImages()), account);
        account.setRole(role(form.getRoleName()));
        account.setEnabled(form.isEnabled());
        account.setPendingRegistration(false);
        if (form.getPassword() != null && !form.getPassword().isEmpty()) {
            Validation.password(form.getPassword());
            account.setPassword(encoder.encode(form.getPassword()));
        }
        tokens.deleteByAccountId(id);
        accounts.flush();
    }

    @Transactional
    public void delete(Long id, ShopPrincipal actor) {
        accounts.lockAdminRole().orElseThrow();
        Account account = accounts.lockById(id).orElseThrow(UserService::missing);
        verifyAdminRemoval(account, actor);
        if (products.existsByOwnerId(id)) {
            throw new ShopProblem("Tài khoản còn sản phẩm. Hãy chuyển quyền sở hữu hoặc xóa các sản phẩm trước.");
        }
        tokens.deleteByAccountId(id);
        tokens.flush();
        accounts.delete(account);
        accounts.flush();
    }

    private void verifyAdminRemoval(Account target, ShopPrincipal actor) {
        if (target.getId().equals(actor.getProfile().id())) {
            throw new ShopProblem("Bạn không thể tự khóa, hạ quyền hoặc xóa tài khoản đang sử dụng.");
        }
        if (target.isEnabled() && "ROLE_ADMIN".equals(target.getRole().getName())
                && accounts.countByRoleNameAndEnabledTrue("ROLE_ADMIN") <= 1) {
            throw new ShopProblem("Hệ thống cần ít nhất một quản trị viên đang hoạt động.");
        }
    }

    private Role role(String name) {
        return roles.findByName(name).orElseThrow(() -> new ShopProblem("Vai trò không hợp lệ."));
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy người dùng.");
    }
}
