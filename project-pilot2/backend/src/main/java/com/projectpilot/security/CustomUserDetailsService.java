package com.projectpilot.security;

import com.projectpilot.entity.User;
import com.projectpilot.entity.Role;
import com.projectpilot.mapper.RoleMapper;
import com.projectpilot.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;

    // 简单内存缓存：username -> { userDetails, expireTime }
    private final Map<String, CachedEntry> cache = new ConcurrentHashMap<>();
    private static final long CACHE_TTL_MS = 60_000; // 1 分钟

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        CachedEntry entry = cache.get(username);
        if (entry != null && System.currentTimeMillis() < entry.expireAt) {
            return entry.userDetails;
        }

        User user = userMapper.findByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在: " + username);
        }

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_USER"));

        if (user.getIsSuperAdmin() != null && user.getIsSuperAdmin() == 1) {
            authorities.add(new SimpleGrantedAuthority("ROLE_SUPER_ADMIN"));
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }

        Role role = null;
        if (user.getRoleId() != null) {
            role = roleMapper.selectById(user.getRoleId());
        }

        if ((user.getIsSuperAdmin() == null || user.getIsSuperAdmin() != 1)
                && role != null
                && role.getPermissionType() != null
                && "all".equalsIgnoreCase(role.getPermissionType())) {
            authorities.add(new SimpleGrantedAuthority("ROLE_ADMIN"));
        }

        CustomUserDetails details = new CustomUserDetails(
                user.getUsername(),
                user.getPassword(),
                user.getId(),
                authorities
        );

        cache.put(username, new CachedEntry(details, System.currentTimeMillis() + CACHE_TTL_MS));
        return details;
    }

    /** 登出或权限变更时调用 */
    public void evictCache(String username) {
        cache.remove(username);
    }

    private record CachedEntry(UserDetails userDetails, long expireAt) {}
}
