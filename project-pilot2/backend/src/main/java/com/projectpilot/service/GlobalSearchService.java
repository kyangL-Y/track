package com.projectpilot.service;

import java.util.Map;

public interface GlobalSearchService {
    Map<String, Object> search(String keyword, int limit, Long userId);
}
