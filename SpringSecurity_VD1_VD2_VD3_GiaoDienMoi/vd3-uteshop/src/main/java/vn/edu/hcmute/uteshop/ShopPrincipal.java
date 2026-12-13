package vn.edu.hcmute.uteshop;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

public final class ShopPrincipal extends User {
    private final AccountView profile;
    private final long version;

    ShopPrincipal(AccountView profile, String password, long version) {
        super(profile.username(), password, profile.enabled(), true, true, true,
                List.of(new SimpleGrantedAuthority(profile.roleName())));
        this.profile = profile;
        this.version = version;
    }

    public AccountView getProfile() { return profile; }
    public boolean isAdmin() { return "ROLE_ADMIN".equals(profile.roleName()); }
    public long getVersion() { return version; }
}
