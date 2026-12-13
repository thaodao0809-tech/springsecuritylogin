package vn.edu.hcmute.uteshop;

import java.io.IOException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.web.filter.OncePerRequestFilter;

final class CurrentAccountFilter extends OncePerRequestFilter {
    private final AccountRepository accounts;
    private final SecurityContextLogoutHandler logout = new SecurityContextLogoutHandler();

    CurrentAccountFilter(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof ShopPrincipal user
                && !accounts.existsByIdAndVersionAndEnabledTrue(user.getProfile().id(), user.getVersion())) {
            logout.logout(request, response, authentication);
            response.sendRedirect(request.getContextPath() + "/login?session");
            return;
        }
        chain.doFilter(request, response);
    }
}
