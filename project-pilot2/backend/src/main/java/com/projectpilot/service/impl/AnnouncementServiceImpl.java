package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Announcement;
import com.projectpilot.entity.AnnouncementRead;
import com.projectpilot.entity.User;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.AnnouncementMapper;
import com.projectpilot.mapper.AnnouncementReadMapper;
import com.projectpilot.mapper.UserMapper;
import com.projectpilot.service.AnnouncementService;
import com.projectpilot.service.SmartNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AnnouncementServiceImpl implements AnnouncementService {

    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PUBLISHED = 1;
    private static final int STATUS_OFFLINE = 2;

    private final AnnouncementMapper announcementMapper;
    private final AnnouncementReadMapper announcementReadMapper;
    private final UserMapper userMapper;
    private final SmartNotificationService notificationService;

    @Override
    public IPage<Announcement> listAdmin(Page<Announcement> page, String keyword) {
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(Announcement::getTitle, keyword)
                    .or()
                    .like(Announcement::getContent, keyword));
        }
        wrapper.orderByDesc(Announcement::getPriority)
                .orderByDesc(Announcement::getCreatedAt)
                .orderByDesc(Announcement::getId);
        return announcementMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional
    public Announcement create(Announcement announcement) {
        if (!StringUtils.hasText(announcement.getTitle())) {
            throw new BusinessException("公告标题不能为空");
        }
        if (announcement.getStatus() == null) {
            announcement.setStatus(STATUS_DRAFT);
        }
        if (announcement.getPriority() == null) {
            announcement.setPriority(0);
        }
        if (!StringUtils.hasText(announcement.getAudienceType())) {
            announcement.setAudienceType("ALL");
        }
        announcementMapper.insert(announcement);
        return announcement;
    }

    @Override
    @Transactional
    public Announcement update(Long id, Announcement announcement) {
        Announcement existing = requireExisting(id);
        existing.setTitle(announcement.getTitle());
        existing.setContent(announcement.getContent());
        existing.setAudienceType(announcement.getAudienceType());
        existing.setAudienceConfig(announcement.getAudienceConfig());
        existing.setStartAt(announcement.getStartAt());
        existing.setEndAt(announcement.getEndAt());
        existing.setPriority(announcement.getPriority());
        if (announcement.getStatus() != null) {
            existing.setStatus(announcement.getStatus());
        }
        announcementMapper.updateById(existing);
        return announcementMapper.selectById(id);
    }

    @Override
    public Announcement getById(Long id) {
        return requireExisting(id);
    }

    @Override
    @Transactional
    public void publish(Long id) {
        Announcement announcement = requireExisting(id);
        announcement.setStatus(STATUS_PUBLISHED);
        announcementMapper.updateById(announcement);

        List<Long> userIds = resolveAudienceUserIds(announcement);
        if (!userIds.isEmpty()) {
            Map<String, Object> data = new HashMap<>();
            data.put("sourceId", announcement.getId());
            data.put("sourceType", "ANNOUNCEMENT");
            notificationService.batchSendNotifications(
                    userIds,
                    "ANNOUNCEMENT",
                    announcement.getTitle(),
                    announcement.getContent(),
                    data
            );
        }
    }

    @Override
    @Transactional
    public void offline(Long id) {
        Announcement announcement = requireExisting(id);
        announcement.setStatus(STATUS_OFFLINE);
        announcementMapper.updateById(announcement);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        requireExisting(id);
        announcementMapper.deleteById(id);
    }

    @Override
    public List<Announcement> getActiveForUser(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        List<Announcement> announcements = announcementMapper.selectList(
                new LambdaQueryWrapper<Announcement>()
                        .eq(Announcement::getStatus, STATUS_PUBLISHED)
                        .and(w -> w.isNull(Announcement::getStartAt).or().le(Announcement::getStartAt, now))
                        .and(w -> w.isNull(Announcement::getEndAt).or().ge(Announcement::getEndAt, now))
                        .orderByDesc(Announcement::getPriority)
                        .orderByDesc(Announcement::getId)
        );

        List<Announcement> visible = new ArrayList<>();
        for (Announcement announcement : announcements) {
            if (isVisibleToUser(announcement, userId)) {
                visible.add(announcement);
            }
        }
        return visible;
    }

    @Override
    public Announcement getActiveDetailForUser(Long id, Long userId) {
        Announcement announcement = requireExisting(id);
        if (!Integer.valueOf(STATUS_PUBLISHED).equals(announcement.getStatus())) {
            throw new BusinessException("公告未发布");
        }
        LocalDateTime now = LocalDateTime.now();
        if (announcement.getStartAt() != null && announcement.getStartAt().isAfter(now)) {
            throw new BusinessException("公告尚未开始");
        }
        if (announcement.getEndAt() != null && announcement.getEndAt().isBefore(now)) {
            throw new BusinessException("公告已过期");
        }
        if (!isVisibleToUser(announcement, userId)) {
            throw new BusinessException("无权限查看该公告");
        }
        return announcement;
    }

    @Override
    @Transactional
    public void markRead(Long id, Long userId) {
        Announcement announcement = getActiveDetailForUser(id, userId);
        Long count = announcementReadMapper.selectCount(
                new LambdaQueryWrapper<AnnouncementRead>()
                        .eq(AnnouncementRead::getAnnouncementId, announcement.getId())
                        .eq(AnnouncementRead::getUserId, userId)
        );
        if (count != null && count > 0) {
            return;
        }

        AnnouncementRead read = new AnnouncementRead();
        read.setAnnouncementId(id);
        read.setUserId(userId);
        read.setReadAt(LocalDateTime.now());
        announcementReadMapper.insert(read);
    }

    private Announcement requireExisting(Long id) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null) {
            throw new BusinessException("公告不存在");
        }
        return announcement;
    }

    private List<Long> resolveAudienceUserIds(Announcement announcement) {
        if (!StringUtils.hasText(announcement.getAudienceType()) || "ALL".equalsIgnoreCase(announcement.getAudienceType())) {
            List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>()
                    .eq(User::getDeleted, 0)
                    .eq(User::getStatus, 1));
            List<Long> allUserIds = new ArrayList<>();
            for (User user : users) {
                allUserIds.add(user.getId());
            }
            return allUserIds;
        }

        if ("USER_IDS".equalsIgnoreCase(announcement.getAudienceType())) {
            Map<String, Object> audienceConfig = announcement.getAudienceConfig();
            if (audienceConfig == null || audienceConfig.get("userIds") == null) {
                return new ArrayList<>();
            }
            Object userIdsValue = audienceConfig.get("userIds");
            if (!(userIdsValue instanceof List<?> rawList)) {
                return new ArrayList<>();
            }
            List<Long> userIds = new ArrayList<>();
            for (Object item : rawList) {
                if (item instanceof Number number) {
                    userIds.add(number.longValue());
                }
            }
            return userIds;
        }

        return new ArrayList<>();
    }

    private boolean isVisibleToUser(Announcement announcement, Long userId) {
        if (!StringUtils.hasText(announcement.getAudienceType()) || "ALL".equalsIgnoreCase(announcement.getAudienceType())) {
            return true;
        }

        if ("USER_IDS".equalsIgnoreCase(announcement.getAudienceType())) {
            Map<String, Object> config = announcement.getAudienceConfig();
            if (config == null) {
                return false;
            }
            Object userIdsValue = config.get("userIds");
            if (!(userIdsValue instanceof List<?> list)) {
                return false;
            }
            for (Object item : list) {
                if (item instanceof Number number && userId.equals(number.longValue())) {
                    return true;
                }
            }
            return false;
        }

        return false;
    }
}
