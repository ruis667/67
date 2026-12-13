package org.example.service;

import org.example.dao.AnnouncementDao;
import org.example.domain.Announcement;
import org.example.dto.PageResult;
import org.example.exception.ApiException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class AnnouncementService {

    @Autowired
    private AnnouncementDao announcementDao;

    private static final Set<String> STATUS = Set.of("PUBLISHED", "HIDDEN");

    public PageResult<Announcement> page(String keyword, boolean onlyPublished, int page, int size) {
        return announcementDao.page(keyword, onlyPublished, Math.max(1, page), Math.min(Math.max(1, size), 50));
    }

    public Announcement get(int id) {
        Announcement a = announcementDao.findById(id);
        if (a == null) {
            throw ApiException.notFound("公告不存在");
        }
        return a;
    }

    public Announcement create(Announcement a, int publisherId) {
        validate(a);
        a.setPublisherId(publisherId);
        if (a.getStatus() == null || a.getStatus().isBlank()) {
            a.setStatus("PUBLISHED");
        }
        announcementDao.insert(a);
        return get(a.getId());
    }

    public Announcement update(int id, Announcement patch) {
        Announcement a = get(id);
        if (patch.getTitle() != null) {
            a.setTitle(patch.getTitle());
        }
        if (patch.getContent() != null) {
            a.setContent(patch.getContent());
        }
        if (patch.getStatus() != null && !patch.getStatus().isBlank()) {
            a.setStatus(patch.getStatus());
        }
        validate(a);
        announcementDao.update(a);
        return get(id);
    }

    public void delete(int id) {
        get(id);
        announcementDao.delete(id);
    }

    private void validate(Announcement a) {
        if (a.getTitle() == null || a.getTitle().isBlank()) {
            throw ApiException.badRequest("公告标题不能为空");
        }
        if (a.getTitle().length() > 100) {
            throw ApiException.badRequest("公告标题不能超过 100 个字符");
        }
        if (a.getContent() == null || a.getContent().isBlank()) {
            throw ApiException.badRequest("公告内容不能为空");
        }
        if (a.getContent().length() > 500) {
            throw ApiException.badRequest("公告内容不能超过 500 个字符");
        }
        if (a.getStatus() != null && !a.getStatus().isBlank() && !STATUS.contains(a.getStatus())) {
            throw ApiException.badRequest("公告状态只能是 PUBLISHED 或 HIDDEN");
        }
    }
}
