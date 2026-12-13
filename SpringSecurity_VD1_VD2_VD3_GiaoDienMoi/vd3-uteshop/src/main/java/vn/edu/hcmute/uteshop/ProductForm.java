package vn.edu.hcmute.uteshop;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public class ProductForm {
    @NotBlank(message = "Nhập tên sản phẩm.")
    @Size(max = 120, message = "Tên tối đa 120 ký tự.")
    private String name;

    @Size(max = 1000, message = "Mô tả tối đa 1.000 ký tự.")
    private String description;

    @NotNull(message = "Nhập giá.")
    @PositiveOrZero(message = "Giá không được âm.")
    @Digits(integer = 12, fraction = 2, message = "Giá có tối đa 12 chữ số nguyên và 2 chữ số thập phân.")
    private BigDecimal price;

    private Long ownerId;
    private boolean removeImage;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public boolean isRemoveImage() { return removeImage; }
    public void setRemoveImage(boolean removeImage) { this.removeImage = removeImage; }
}
