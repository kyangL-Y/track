package com.projectpilot.security;

import com.projectpilot.entity.Role;
import com.projectpilot.entity.User;
import com.projectpilot.mapper.RoleMapper;
import com.projectpilot.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AdminAccessService {

    private static final long CACHE_TTL_MS = 60_000L;

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final Map<Long, CachedAccess> cache = new ConcurrentHashMap<>();

    public boolean hasGlobalAccess(Long userId) {
        if (userId == null) {
            return false;
        }

        CachedAccess cachedAccess = cache.get(userId);
        long now = System.currentTimeMillis();
        if (cachedAccess != null && now < cachedAccess.expireAt()) {
            return cachedAccess.hasGlobalAccess();
        }

        boolean hasGlobalAccess = computeHasGlobalAccess(userId);
        cache.put(userId, new CachedAccess(hasGlobalAccess, now + CACHE_TTL_MS));
        return hasGlobalAccess;
    }

    public void evictCache(Long userId) {
        if (userId != null) {
            cache.remove(userId);
        }
    }

    private boolean computeHasGlobalAccess(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            return false;
        }

        if (user.getIsSuperAdmin() != null && user.getIsSuperAdmin() == 1) {
            return true;
        }

        if (user.getRoleId() == null) {
            return false;
        }

        Role role = roleMapper.selectById(user.getRoleId());
        return role != null
                && role.getPermissionType() != null
                && "all".equalsIgnoreCase(role.getPermissionType());
    }

    private record CachedAccess(boolean hasGlobalAccess, long expireAt) {}
}
