package org.example.controller;

import jakarta.validation.Valid;
import org.example.domain.Announcement;
import org.example.dto.PageResult;
import org.example.security.CurrentUser;
import org.example.service.AnnouncementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 公告：所有登录用户可看（只能看已发布），管理员可发布/修改/删除/隐藏。
 */
@RestController
@RequestMapping("/announcements")
public class AnnouncementController {

    @Autowired
    private AnnouncementService announcementService;

    @Autowired
    private CurrentUser currentUser;

    @GetMapping
    @PreAuthorize("hasAuthority('announcement:read')")
    public PageResult<Announcement> page(@RequestParam(required = false) String keyword,
                                         @RequestParam(defaultValue = "1") int page,
                                         @RequestParam(defaultValue = "5") int size) {
        // 有管理权限的人能看到隐藏公告，普通用户只看已发布
        boolean onlyPublished = !currentUser.has("announcement:manage");
        return announcementService.page(keyword, onlyPublished, page, size);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('announcement:read')")
    public Announcement detail(@PathVariable int id) {
        Announcement a = announcementService.get(id);
        if (!"PUBLISHED".equals(a.getStatus()) && !currentUser.has("announcement:manage")) {
            throw new org.example.exception.ApiException(404, "公告不存在");
        }
        return a;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('announcement:manage')")
    public Announcement create(@Valid @RequestBody Announcement a) {
        return announcementService.create(a, currentUser.id());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('announcement:manage')")
    public Announcement update(@PathVariable int id, @RequestBody Announcement a) {
        return announcementService.update(id, a);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('announcement:manage')")
    public Map<String, Object> delete(@PathVariable int id) {
        announcementService.delete(id);
        return Map.of("success", true, "message", "已删除");
    }
}
