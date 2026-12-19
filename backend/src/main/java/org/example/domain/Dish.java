package org.example.domain;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 菜品。status：ON_SALE（在售）/ OFF_SALE（下架）。
 * stock：剩余份数，-1 表示不限量，0 表示已售罄。
 */
public class Dish {

    /** 不限量 */
    public static final int UNLIMITED_STOCK = -1;

    private Integer id;
    @NotBlank(message = "菜品名称不能为空")
    @Size(max = 100, message = "菜品名称不能超过 100 个字符")
    private String name;
    @NotBlank(message = "菜品类别不能为空")
    private String category;
    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于 0")
    @DecimalMax(value = "9999", message = "价格上限 9999")
    private BigDecimal price;
    private String description;
    private String status;
    @Min(value = -1, message = "库存不能小于 -1（-1 表示不限量）")
    @Max(value = 99999, message = "库存上限 99999")
    private Integer stock;

    public Dish() {
    }

    public Dish(String name, String category, BigDecimal price, String description, String status) {
        this.name = name;
        this.category = category;
        this.price = price;
        this.description = description;
        this.status = status;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    /** 是否不限量（stock = -1） */
    public boolean isUnlimitedStock() {
        return stock != null && stock == UNLIMITED_STOCK;
    }

    /** 是否售罄：有库存限制且剩余 0 份 */
    public boolean isSoldOut() {
        return stock != null && stock == 0;
    }

    /** 能否下单：在售且没售罄 */
    public boolean isOnSale() {
        return "ON_SALE".equals(status) && !isSoldOut();
    }
}
