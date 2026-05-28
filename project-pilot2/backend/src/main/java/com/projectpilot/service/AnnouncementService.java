package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Announcement;

import java.util.List;

public interface AnnouncementService {

    IPage<Announcement> listAdmin(Page<Announcement> page, String keyword);

    Announcement create(Announcement announcement);

    Announcement update(Long id, Announcement announcement);

    Announcement getById(Long id);

    void publish(Long id);

    void offline(Long id);

    void delete(Long id);

    List<Announcement> getActiveForUser(Long userId);

    Announcement getActiveDetailForUser(Long id, Long userId);

    void markRead(Long id, Long userId);
}
