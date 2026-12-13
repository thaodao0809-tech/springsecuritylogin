package vn.edu.hcmute.uteshop;

import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
class ProductService {
    private static final Logger LOG = LoggerFactory.getLogger(ProductService.class);
    record Edit(ProductForm form, ProductView details) {}

    private final ProductRepository products;
    private final AccountRepository accounts;
    private final ProductMapper mapper;
    private final ImageStore images;

    ProductService(ProductRepository products, AccountRepository accounts, ProductMapper mapper, ImageStore images) {
        this.products = products;
        this.accounts = accounts;
        this.mapper = mapper;
        this.images = images;
    }

    public Page<ProductView> search(ShopPrincipal viewer, Long owner, String keyword, int page, int size) {
        var request = Validation.page(page, size);
        String pattern = Validation.keyword(keyword);
        if (viewer.isAdmin() && owner == null) {
            return products.findByNameContainingIgnoreCase(pattern, request).map(mapper::toView);
        }
        Long selected = viewer.isAdmin() ? owner : viewer.getProfile().id();
        return products.findByOwnerIdAndNameContainingIgnoreCase(selected, pattern, request).map(mapper::toView);
    }

    public ProductView view(Long id, ShopPrincipal viewer) {
        return mapper.toView(authorize(id, viewer));
    }

    public Edit edit(Long id, ShopPrincipal viewer) {
        Product product = authorize(id, viewer);
        return new Edit(mapper.toForm(product), mapper.toView(product));
    }

    @Transactional
    public void create(ProductForm form, ShopPrincipal viewer, MultipartFile file) {
        form.setName(form.getName().strip());
        Product product = mapper.toEntity(form);
        product.setOwner(owner(form.getOwnerId(), viewer));
        changeImage(product, file, false);
        products.saveAndFlush(product);
    }

    @Transactional
    public void update(Long id, ProductForm form, ShopPrincipal viewer, MultipartFile file) {
        Product product = authorize(id, viewer);
        form.setName(form.getName().strip());
        if (viewer.isAdmin()) {
            product.setOwner(owner(form.getOwnerId(), viewer));
        }
        mapper.apply(form, product);
        changeImage(product, file, form.isRemoveImage());
        products.flush();
    }

    @Transactional
    public void delete(Long id, ShopPrincipal viewer) {
        Product product = authorize(id, viewer);
        products.delete(product);
        products.flush();
        cleanAfterTransaction(product.getImageKey(), null);
    }

    private Product authorize(Long id, ShopPrincipal viewer) {
        return products.findWithOwnerById(id)
                .filter(p -> viewer.isAdmin() || p.getOwner().getId().equals(viewer.getProfile().id()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm."));
    }

    private Account owner(Long requested, ShopPrincipal viewer) {
        Long id = viewer.isAdmin() && requested != null ? requested : viewer.getProfile().id();
        return accounts.findById(id).orElseThrow(() -> new ShopProblem("Không tìm thấy chủ sở hữu."));
    }

    private void changeImage(Product product, MultipartFile file, boolean remove) {
        if ((file == null || file.isEmpty()) && !remove) {
            return;
        }
        String oldKey = product.getImageKey();
        ImageStore.StoredImage fresh = null;
        if (file != null && !file.isEmpty()) {
            if (remove) {
                throw new ShopProblem("Chọn ảnh thay thế hoặc đánh dấu xóa ảnh hiện tại.");
            }
            byte[] content = ImageStore.read(file);
            String extension = ImageStore.extension(content);
            try {
                fresh = images.upload(content, extension);
            } catch (IOException | IllegalArgumentException e) {
                LOG.warn("Không lưu được ảnh qua dịch vụ đã cấu hình", e);
                throw new ShopProblem("Không lưu được ảnh. Hãy kiểm tra cấu hình lưu ảnh.");
            }
        }
        cleanAfterTransaction(oldKey, fresh == null ? null : fresh.key());
        product.attach(fresh);
    }

    private void cleanAfterTransaction(String oldKey, String newKey) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) {
                    cleanup(oldKey);
                } else if (status == STATUS_ROLLED_BACK) {
                    cleanup(newKey);
                }
            }
        });
    }

    private void cleanup(String key) {
        if (key != null) {
            try {
                images.remove(key);
            } catch (IOException | RuntimeException e) {
                LOG.warn("Không dọn được ảnh cũ: {}", key, e);
            }
        }
    }
}
