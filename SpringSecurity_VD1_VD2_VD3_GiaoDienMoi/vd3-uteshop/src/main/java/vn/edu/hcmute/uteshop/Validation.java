package vn.edu.hcmute.uteshop;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

final class Validation {
    private Validation() {}

    static String key(String value) {
        return value.strip().toLowerCase(Locale.ROOT);
    }

    static void password(String value) {
        if (value == null || value.isBlank() || value.length() < 8
                || value.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ShopProblem("Mật khẩu cần ít nhất 8 ký tự, tối đa 72 byte.");
        }
    }

    static String keyword(String value) {
        return value.strip().substring(0, Math.min(value.strip().length(), 120));
    }

    static PageRequest page(int page, int size) {
        return PageRequest.of(Math.clamp(page, 0, 100_000), Math.clamp(size, 1, 50), Sort.by("id").descending());
    }
}
