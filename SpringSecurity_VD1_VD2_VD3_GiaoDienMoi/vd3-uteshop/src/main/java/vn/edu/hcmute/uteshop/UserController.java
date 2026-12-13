package vn.edu.hcmute.uteshop;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/users")
class UserController {
    private final UserService users;

    UserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    String list(@RequestParam(defaultValue = "") String keyword, @RequestParam(defaultValue = "0") int page,
                @RequestParam(defaultValue = "5") int size, Model model) {
        var result = users.search(keyword, page, size);
        if (result.getNumber() > 0 && !result.hasContent()) {
            result = users.search(keyword, Math.max(0, result.getTotalPages()-1), size);
        }
        model.addAttribute("results", result);
        model.addAttribute("keyword", Validation.keyword(keyword));
        return "users";
    }

    @GetMapping("/{id}")
    String view(@PathVariable Long id, Model model) {
        model.addAttribute("row", users.view(id));
        return "user-detail";
    }

    @GetMapping("/create")
    String create(Model model) {
        model.addAttribute("userForm", new UserForm());
        return form(null, model);
    }

    @PostMapping("/create")
    String create(@Valid @ModelAttribute UserForm userForm, BindingResult errors, Model model,
                  @AuthenticationPrincipal ShopPrincipal actor, RedirectAttributes redirect) {
        return save(null, userForm, errors, actor, model, redirect);
    }

    @GetMapping("/edit/{id}")
    String edit(@PathVariable Long id, Model model) {
        var account = users.view(id).account();
        var form = new UserForm();
        form.setUsername(account.username());
        form.setEmail(account.email());
        form.setFullName(account.fullName());
        form.setRoleName(account.roleName());
        form.setEnabled(account.enabled());
        model.addAttribute("userForm", form);
        return form(id, model);
    }

    @PostMapping("/edit/{id}")
    String edit(@PathVariable Long id, @Valid @ModelAttribute UserForm userForm, BindingResult errors,
                @AuthenticationPrincipal ShopPrincipal actor, Model model, RedirectAttributes redirect) {
        return save(id, userForm, errors, actor, model, redirect);
    }

    @PostMapping("/delete/{id}")
    String delete(@PathVariable Long id, @AuthenticationPrincipal ShopPrincipal actor, RedirectAttributes redirect) {
        try {
            users.delete(id, actor);
            redirect.addFlashAttribute("notice", "Đã xóa người dùng.");
        } catch (ShopProblem e) {
            redirect.addFlashAttribute("problem", e.getMessage());
        } catch (DataIntegrityViolationException | OptimisticLockingFailureException e) {
            redirect.addFlashAttribute("problem", "Tài khoản vừa thay đổi hoặc còn dữ liệu liên kết.");
        }
        return "redirect:/users";
    }

    private String save(Long id, UserForm input, BindingResult errors, ShopPrincipal actor, Model model,
                        RedirectAttributes redirect) {
        if (!errors.hasErrors()) {
            try {
                if (id == null) {
                    users.create(input);
                } else {
                    users.update(id, input, actor);
                }
                redirect.addFlashAttribute("notice", id == null ? "Đã thêm người dùng." : "Đã cập nhật người dùng.");
                return "redirect:/users";
            } catch (ShopProblem e) {
                errors.reject("user", e.getMessage());
            } catch (DataIntegrityViolationException e) {
                errors.reject("user", "Email hoặc tên đăng nhập đã tồn tại.");
            } catch (OptimisticLockingFailureException e) {
                errors.reject("user", "Dữ liệu vừa thay đổi. Hãy thử lại.");
            }
        }
        return form(id, model);
    }

    private String form(Long id, Model model) {
        model.addAttribute("editingId", id);
        return "user-form";
    }
}
