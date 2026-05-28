package com.projectpilot.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.entity.Banner;

import java.util.List;

public interface BannerService {

    IPage<Banner> listAdmin(Page<Banner> page, String keyword);

    Banner create(Banner banner);

    Banner update(Long id, Banner banner);

    Banner getById(Long id);

    void publish(Long id);

    void offline(Long id);

    void delete(Long id);

    List<Banner> getActiveForUser(Long userId, String position);

    void dismiss(Long id, Long userId);
}
