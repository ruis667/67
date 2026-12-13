package org.example.domain;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * 菜品。status：ON_SALE（在售）/ OFF_SALE（下架）。
 */
public class Dish {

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

    public boolean isOnSale() {
        return "ON_SALE".equals(status);
    }
}
