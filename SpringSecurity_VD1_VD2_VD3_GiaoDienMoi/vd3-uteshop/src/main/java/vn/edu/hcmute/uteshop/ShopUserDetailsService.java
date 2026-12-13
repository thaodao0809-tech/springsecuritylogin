package vn.edu.hcmute.uteshop;

import java.util.Locale;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class ShopUserDetailsService implements UserDetailsService {
    private final AccountRepository accounts;
    private final AccountMapper mapper;

    ShopUserDetailsService(AccountRepository accounts, AccountMapper mapper) {
        this.accounts = accounts;
        this.mapper = mapper;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String identifier) {
        String key = identifier.strip().toLowerCase(Locale.ROOT);
        Account account = (key.contains("@") ? accounts.findByEmail(key) : accounts.findByUsername(key))
                .orElseThrow(() -> new UsernameNotFoundException("Thông tin đăng nhập không đúng."));
        return new ShopPrincipal(mapper.toView(account), account.getPassword(), account.getVersion());
    }
}
