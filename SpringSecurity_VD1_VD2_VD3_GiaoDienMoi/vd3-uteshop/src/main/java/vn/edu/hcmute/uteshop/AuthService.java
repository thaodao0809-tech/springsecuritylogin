package vn.edu.hcmute.uteshop;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AuthService {
    record Flow(Long accountId, String nonce) {
        static Flow forAccount(Long id) { return new Flow(id, UUID.randomUUID().toString()); }
    }
    record Mail(String email, OtpPurpose purpose, String code, long minutes) {}
    record Challenge(Flow flow, Mail mail) {}

    private final AccountRepository accounts;
    private final RoleRepository roles;
    private final OtpRepository tokens;
    private final AccountMapper mapper;
    private final PasswordEncoder encoder;
    private final Duration ttl;
    private final Duration resendDelay;
    private final int maxAttempts;
    private final SecureRandom random = new SecureRandom();

    AuthService(AccountRepository accounts, RoleRepository roles, OtpRepository tokens,
                AccountMapper mapper, PasswordEncoder encoder,
                @Value("${app.otp.ttl}") Duration ttl, @Value("${app.otp.resend-delay}") Duration resendDelay,
                @Value("${app.otp.attempts}") int maxAttempts) {
        this.accounts = accounts;
        this.roles = roles;
        this.tokens = tokens;
        this.mapper = mapper;
        this.encoder = encoder;
        this.ttl = ttl;
        this.resendDelay = resendDelay;
        this.maxAttempts = maxAttempts;
    }

    @Transactional
    public Challenge register(Identity source, String password) {
        Validation.password(password);
        var identity = new Identity(Validation.key(source.username()), Validation.key(source.email()),
                source.fullName().strip(), null);
        Long previousId = accounts.findIdByEmail(identity.email()).orElse(null);
        Account account;
        if (previousId != null) {
            account = accounts.lockById(previousId).orElseThrow();
            if (!account.isPendingRegistration()) {
                throw new ShopProblem("Email đã được sử dụng.");
            }
            ensureCanResend(account.getId(), OtpPurpose.REGISTER);
            if (!account.getUsername().equals(identity.username()) && accounts.existsByUsername(identity.username())) {
                throw new ShopProblem("Tên đăng nhập đã được sử dụng.");
            }
            mapper.apply(identity, account);
        } else {
            if (accounts.existsByUsername(identity.username())) {
                throw new ShopProblem("Tên đăng nhập đã được sử dụng.");
            }
            account = mapper.toEntity(identity);
            account.setRole(roles.findByName("ROLE_USER").orElseThrow());
        }
        account.setPassword(encoder.encode(password));
        account.setPendingRegistration(true);
        account = accounts.saveAndFlush(account);
        return issue(account, Flow.forAccount(account.getId()), OtpPurpose.REGISTER);
    }

    @Transactional
    public Challenge startReset(String email) {
        Account account = accounts.findIdByEmail(Validation.key(email))
                .flatMap(accounts::lockById)
                .filter(Account::isEnabled).orElse(null);
        Flow flow = Flow.forAccount(account == null ? null : account.getId());
        if (account == null || !canResend(account.getId(), OtpPurpose.RESET)) {
            return new Challenge(flow, null);
        }
        return issue(account, flow, OtpPurpose.RESET);
    }

    @Transactional
    public Challenge resend(Flow flow, OtpPurpose purpose) {
        if (flow == null || flow.accountId() == null) {
            return new Challenge(flow, null);
        }
        Account account = accounts.lockById(flow.accountId()).orElse(null);
        if (account == null || !eligible(account, purpose)) {
            return new Challenge(flow, null);
        }
        if (purpose == OtpPurpose.RESET && !canResend(account.getId(), purpose)) {
            return new Challenge(flow, null);
        }
        ensureCanResend(account.getId(), purpose);
        return issue(account, flow, purpose);
    }

    @Transactional
    public boolean verify(Flow flow, OtpPurpose purpose, String code) {
        if (flow == null || flow.accountId() == null || code == null || !code.matches("[0-9]{6}")) {
            return false;
        }
        Account account = accounts.lockById(flow.accountId()).orElse(null);
        if (account == null || !eligible(account, purpose)) {
            return false;
        }
        Instant now = Instant.now();
        OtpToken token = token(account.getId(), purpose).orElse(null);
        if (token == null || !token.canVerify(flow.nonce(), now, maxAttempts)) {
            return false;
        }
        if (!encoder.matches(code, token.hash())) {
            token.failedAttempt();
            return false;
        }
        if (purpose == OtpPurpose.REGISTER) {
            account.setEnabled(true);
            account.setPendingRegistration(false);
            tokens.delete(token);
        } else {
            token.verify(now);
        }
        return true;
    }

    @Transactional
    public boolean finishReset(Flow flow, String password) {
        Validation.password(password);
        if (flow == null || flow.accountId() == null) {
            return false;
        }
        Account account = accounts.lockById(flow.accountId()).orElse(null);
        if (account == null || !account.isEnabled()) {
            return false;
        }
        OtpToken token = token(account.getId(), OtpPurpose.RESET).orElse(null);
        if (token == null || !token.allowsReset(flow.nonce(), Instant.now(), ttl)) {
            return false;
        }
        account.setPassword(encoder.encode(password));
        tokens.delete(token);
        return true;
    }

    private boolean eligible(Account account, OtpPurpose purpose) {
        return purpose == OtpPurpose.REGISTER ? account.isPendingRegistration() : account.isEnabled();
    }

    private Optional<OtpToken> token(Long accountId, OtpPurpose purpose) {
        return tokens.findByAccountIdAndPurpose(accountId, purpose);
    }

    private boolean canResend(Long accountId, OtpPurpose purpose) {
        return token(accountId, purpose).map(token -> token.canSend(Instant.now(), resendDelay)).orElse(true);
    }

    private void ensureCanResend(Long accountId, OtpPurpose purpose) {
        if (!canResend(accountId, purpose)) {
            throw new ShopProblem("Vui lòng đợi " + resendDelay.toSeconds() + " giây giữa hai lần gửi mã.");
        }
    }

    private Challenge issue(Account account, Flow flow, OtpPurpose purpose) {
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        Instant now = Instant.now();
        OtpToken token = token(account.getId(), purpose).orElseGet(() -> new OtpToken(account, purpose));
        token.issue(flow.nonce(), encoder.encode(code), now, now.plus(ttl));
        tokens.save(token);
        return new Challenge(flow, new Mail(account.getEmail(), purpose, code, ttl.toMinutes()));
    }
}
