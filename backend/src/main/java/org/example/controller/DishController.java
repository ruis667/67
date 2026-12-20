package org.example.controller;

import jakarta.validation.Valid;
import org.example.domain.Dish;
import org.example.dto.PageResult;
import org.example.service.DishService;
import org.example.vo.DishVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 菜品：分页 + 搜索是公开给所有登录用户看的，增删改只有管理员能做。
 * 查询接口返回 {@link DishVO}（响应对象），不直接返回实体。
 */
@RestController
@RequestMapping("/dishes")
public class DishController {

    @Autowired
    private DishService dishService;

    /** 分页 + 关键字搜索 + 类别筛选 + 只看在售 */
    @GetMapping
    @PreAuthorize("hasAuthority('dish:read')")
    public PageResult<DishVO> page(@RequestParam(required = false) String keyword,
                                   @RequestParam(required = false) String category,
                                   @RequestParam(defaultValue = "false") boolean onSaleOnly,
                                   @RequestParam(defaultValue = "1") int page,
                                   @RequestParam(defaultValue = "10") int size) {
        return dishService.page(keyword, category, onSaleOnly, page, size).map(DishVO::from);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('dish:read')")
    public DishVO detail(@PathVariable int id) {
        return DishVO.from(dishService.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('dish:create')")
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody Dish dish) {
        Dish saved = dishService.create(dish);
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("message", "新增成功");
        body.put("data", DishVO.from(saved));
        return ResponseEntity.ok(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('dish:update')")
    public ResponseEntity<Map<String, Object>> update(@PathVariable int id, @Valid @RequestBody Dish dish) {
        Dish saved = dishService.update(id, dish);
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("message", "修改成功");
        body.put("data", DishVO.from(saved));
        return ResponseEntity.ok(body);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('dish:delete')")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable int id) {
        dishService.delete(id);
        Map<String, Object> body = new HashMap<>();
        body.put("success", true);
        body.put("message", "删除成功");
        return ResponseEntity.ok(body);
    }
}
