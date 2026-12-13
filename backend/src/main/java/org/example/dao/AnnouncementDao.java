package org.example.dao;

import org.example.domain.Announcement;
import org.example.dto.PageResult;

public interface AnnouncementDao {

    Announcement findById(int id);

    PageResult<Announcement> page(String keyword, boolean onlyPublished, int page, int size);

    int insert(Announcement a);

    int update(Announcement a);

    int delete(int id);
}
