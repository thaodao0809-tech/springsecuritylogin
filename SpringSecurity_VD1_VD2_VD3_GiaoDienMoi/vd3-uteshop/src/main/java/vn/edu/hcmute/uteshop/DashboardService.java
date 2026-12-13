package vn.edu.hcmute.uteshop;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class DashboardService {
    public record Summary(Long userCount, long productCount, long ownedProductCount) {}

    private final AccountRepository accounts;
    private final ProductRepository products;

    DashboardService(AccountRepository accounts, ProductRepository products) {
        this.accounts = accounts;
        this.products = products;
    }

    public Summary summary(ShopPrincipal account) {
        long owned = products.countByOwnerId(account.getProfile().id());
        return account.isAdmin()
                ? new Summary(accounts.count(), products.count(), owned)
                : new Summary(null, owned, owned);
    }
}
