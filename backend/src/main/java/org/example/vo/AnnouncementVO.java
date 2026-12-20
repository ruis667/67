package org.example.vo;

import org.example.domain.Announcement;

/** 公告响应对象 */
public record AnnouncementVO(Integer id,
                              String title,
                              String content,
                              Integer publisherId,
                              String publisherName,
                              String status,
                              String createdAt) {

    public static AnnouncementVO from(Announcement a) {
        return new AnnouncementVO(a.getId(), a.getTitle(), a.getContent(), a.getPublisherId(),
                a.getPublisherName(), a.getStatus(), a.getCreatedAt());
    }
}
