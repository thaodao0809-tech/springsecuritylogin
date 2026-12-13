package vn.edu.hcmute.uteshop;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/products")
class ProductController {
    private final ProductService products;
    private final UserService users;

    ProductController(ProductService products, UserService users) {
        this.products = products;
        this.users = users;
    }

    @GetMapping
    String list(@AuthenticationPrincipal ShopPrincipal viewer, @RequestParam(required = false) Long owner,
                @RequestParam(defaultValue = "") String keyword, @RequestParam(defaultValue = "0") int page,
                @RequestParam(defaultValue = "5") int size, Model model) {
        Long selectedOwner = viewer.isAdmin() ? owner : null;
        var result = products.search(viewer, selectedOwner, keyword, page, size);
        if (result.getNumber() > 0 && !result.hasContent()) {
            result = products.search(viewer, selectedOwner, keyword, Math.max(0, result.getTotalPages()-1), size);
        }
        model.addAttribute("results", result);
        model.addAttribute("keyword", Validation.keyword(keyword));
        model.addAttribute("owner", selectedOwner);
        if (viewer.isAdmin()) {
            model.addAttribute("owners", users.owners());
        }
        return "products";
    }

    @GetMapping("/{id}")
    String detail(@PathVariable Long id, @AuthenticationPrincipal ShopPrincipal viewer, Model model) {
        model.addAttribute("product", products.view(id, viewer));
        return "product-detail";
    }

    @GetMapping("/create")
    String create(@AuthenticationPrincipal ShopPrincipal viewer, Model model) {
        ProductForm form = new ProductForm();
        form.setOwnerId(viewer.getProfile().id());
        model.addAttribute("productForm", form);
        return form(viewer, null, model);
    }

    @PostMapping("/create")
    String create(@Valid @ModelAttribute ProductForm productForm, BindingResult errors,
                  @RequestParam(required = false) MultipartFile image, @AuthenticationPrincipal ShopPrincipal viewer,
                  Model model, RedirectAttributes redirect) {
        return save(null, productForm, errors, image, viewer, model, redirect);
    }

    @GetMapping("/edit/{id}")
    String edit(@PathVariable Long id, @AuthenticationPrincipal ShopPrincipal viewer, Model model) {
        var data = products.edit(id, viewer);
        model.addAttribute("productForm", data.form());
        return form(viewer, data.details(), model);
    }

    @PostMapping("/edit/{id}")
    String edit(@PathVariable Long id, @Valid @ModelAttribute ProductForm productForm, BindingResult errors,
                @RequestParam(required = false) MultipartFile image, @AuthenticationPrincipal ShopPrincipal viewer,
                Model model, RedirectAttributes redirect) {
        return save(id, productForm, errors, image, viewer, model, redirect);
    }

    @PostMapping("/delete/{id}")
    String delete(@PathVariable Long id, @AuthenticationPrincipal ShopPrincipal viewer, RedirectAttributes redirect) {
        try {
            products.delete(id, viewer);
            redirect.addFlashAttribute("notice", "Đã xóa sản phẩm.");
        } catch (OptimisticLockingFailureException | DataIntegrityViolationException e) {
            redirect.addFlashAttribute("problem", "Dữ liệu vừa thay đổi. Hãy thử lại.");
        }
        return "redirect:/products";
    }

    private String save(Long id, ProductForm input, BindingResult errors, MultipartFile image, ShopPrincipal viewer,
                        Model model, RedirectAttributes redirect) {
        ProductView current = id == null ? null : products.view(id, viewer);
        if (!errors.hasErrors()) {
            try {
                if (id == null) {
                    products.create(input, viewer, image);
                } else {
                    products.update(id, input, viewer, image);
                }
                redirect.addFlashAttribute("notice", id == null ? "Đã thêm sản phẩm." : "Đã cập nhật sản phẩm.");
                return "redirect:/products";
            } catch (ShopProblem e) {
                errors.reject("product", e.getMessage());
            } catch (OptimisticLockingFailureException | DataIntegrityViolationException e) {
                errors.reject("product", "Dữ liệu vừa thay đổi. Hãy thử lại.");
            }
        }
        return form(viewer, current, model);
    }

    private String form(ShopPrincipal viewer, ProductView current, Model model) {
        model.addAttribute("current", current);
        if (viewer.isAdmin()) {
            model.addAttribute("owners", users.owners());
        }
        return "product-form";
    }
}
