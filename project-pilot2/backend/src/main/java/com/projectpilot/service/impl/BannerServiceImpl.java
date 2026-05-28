package com.projectpilot.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Banner;
import com.projectpilot.entity.BannerDismissal;
import com.projectpilot.exception.BusinessException;
import com.projectpilot.mapper.BannerDismissalMapper;
import com.projectpilot.mapper.BannerMapper;
import com.projectpilot.service.BannerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BannerServiceImpl implements BannerService {

    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PUBLISHED = 1;
    private static final int STATUS_OFFLINE = 2;

    private final BannerMapper bannerMapper;
    private final BannerDismissalMapper bannerDismissalMapper;

    @Override
    public IPage<Banner> listAdmin(Page<Banner> page, String keyword) {
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w
                    .like(Banner::getTitle, keyword)
                    .or()
                    .like(Banner::getMessage, keyword));
        }
        wrapper.orderByDesc(Banner::getPriority)
                .orderByDesc(Banner::getCreatedAt)
                .orderByDesc(Banner::getId);
        return bannerMapper.selectPage(page, wrapper);
    }

    @Override
    @Transactional
    public Banner create(Banner banner) {
        if (!StringUtils.hasText(banner.getTitle()) && !StringUtils.hasText(banner.getMessage())) {
            throw new BusinessException("横幅标题或内容不能为空");
        }
        if (banner.getStatus() == null) {
            banner.setStatus(STATUS_DRAFT);
        }
        if (banner.getPriority() == null) {
            banner.setPriority(0);
        }
        if (!StringUtils.hasText(banner.getPosition())) {
            banner.setPosition("TOP");
        }
        if (!StringUtils.hasText(banner.getLevel())) {
            banner.setLevel("INFO");
        }
        if (banner.getClosable() == null) {
            banner.setClosable(Boolean.TRUE);
        }
        if (!StringUtils.hasText(banner.getAudienceType())) {
            banner.setAudienceType("ALL");
        }
        bannerMapper.insert(banner);
        return banner;
    }

    @Override
    @Transactional
    public Banner update(Long id, Banner banner) {
        Banner existing = requireExisting(id);
        existing.setTitle(banner.getTitle());
        existing.setMessage(banner.getMessage());
        existing.setLevel(banner.getLevel());
        existing.setPosition(banner.getPosition());
        existing.setAudienceType(banner.getAudienceType());
        existing.setAudienceConfig(banner.getAudienceConfig());
        existing.setStartAt(banner.getStartAt());
        existing.setEndAt(banner.getEndAt());
        existing.setPriority(banner.getPriority());
        existing.setClosable(banner.getClosable());
        if (banner.getStatus() != null) {
            existing.setStatus(banner.getStatus());
        }
        bannerMapper.updateById(existing);
        return bannerMapper.selectById(id);
    }

    @Override
    public Banner getById(Long id) {
        return requireExisting(id);
    }

    @Override
    @Transactional
    public void publish(Long id) {
        Banner banner = requireExisting(id);
        banner.setStatus(STATUS_PUBLISHED);
        bannerMapper.updateById(banner);
    }

    @Override
    @Transactional
    public void offline(Long id) {
        Banner banner = requireExisting(id);
        banner.setStatus(STATUS_OFFLINE);
        bannerMapper.updateById(banner);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        requireExisting(id);
        bannerMapper.deleteById(id);
    }

    @Override
    public List<Banner> getActiveForUser(Long userId, String position) {
        LocalDateTime now = LocalDateTime.now();
        LambdaQueryWrapper<Banner> wrapper = new LambdaQueryWrapper<Banner>()
                .eq(Banner::getStatus, STATUS_PUBLISHED)
                .and(w -> w.isNull(Banner::getStartAt).or().le(Banner::getStartAt, now))
                .and(w -> w.isNull(Banner::getEndAt).or().ge(Banner::getEndAt, now));

        if (StringUtils.hasText(position)) {
            wrapper.eq(Banner::getPosition, position);
        }

        wrapper.orderByDesc(Banner::getPriority)
                .orderByDesc(Banner::getId);

        List<Banner> candidates = bannerMapper.selectList(wrapper);
        if (candidates.isEmpty()) {
            return candidates;
        }

        List<Banner> visible = new ArrayList<>();
        for (Banner banner : candidates) {
            if (!isVisibleToUser(banner, userId)) {
                continue;
            }
            if (Boolean.TRUE.equals(banner.getClosable()) && userId != null) {
                Long dismissedCount = bannerDismissalMapper.selectCount(
                        new LambdaQueryWrapper<BannerDismissal>()
                                .eq(BannerDismissal::getBannerId, banner.getId())
                                .eq(BannerDismissal::getUserId, userId)
                );
                if (dismissedCount != null && dismissedCount > 0) {
                    continue;
                }
            }
            visible.add(banner);
        }
        return visible;
    }

    @Override
    @Transactional
    public void dismiss(Long id, Long userId) {
        if (userId == null) {
            throw new BusinessException("请先登录后再关闭横幅");
        }

        Banner banner = requireExisting(id);
        if (!Integer.valueOf(STATUS_PUBLISHED).equals(banner.getStatus())) {
            throw new BusinessException("横幅未发布");
        }
        if (!Boolean.TRUE.equals(banner.getClosable())) {
            throw new BusinessException("该横幅不可关闭");
        }
        if (!isVisibleToUser(banner, userId)) {
            throw new BusinessException("无权限关闭该横幅");
        }

        Long count = bannerDismissalMapper.selectCount(
                new LambdaQueryWrapper<BannerDismissal>()
                        .eq(BannerDismissal::getBannerId, id)
                        .eq(BannerDismissal::getUserId, userId)
        );
        if (count != null && count > 0) {
            return;
        }

        BannerDismissal dismissal = new BannerDismissal();
        dismissal.setBannerId(id);
        dismissal.setUserId(userId);
        dismissal.setDismissedAt(LocalDateTime.now());
        bannerDismissalMapper.insert(dismissal);
    }

    private Banner requireExisting(Long id) {
        Banner banner = bannerMapper.selectById(id);
        if (banner == null) {
            throw new BusinessException("横幅不存在");
        }
        return banner;
    }

    private boolean isVisibleToUser(Banner banner, Long userId) {
        if (!StringUtils.hasText(banner.getAudienceType()) || "ALL".equalsIgnoreCase(banner.getAudienceType())) {
            return true;
        }

        if ("USER_IDS".equalsIgnoreCase(banner.getAudienceType())) {
            if (userId == null) {
                return false;
            }

            Map<String, Object> config = banner.getAudienceConfig();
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
                if (item instanceof String str) {
                    try {
                        if (userId.equals(Long.parseLong(str))) {
                            return true;
                        }
                    } catch (NumberFormatException ignored) {
                        // Ignore malformed userId entry and continue checking others.
                    }
                }
            }
            return false;
        }

        return false;
    }
}
