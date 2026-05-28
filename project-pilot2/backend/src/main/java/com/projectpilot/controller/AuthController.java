package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.dto.LoginRequest;
import com.projectpilot.dto.RegisterRequest;
import com.projectpilot.entity.Role;
import com.projectpilot.entity.User;
import com.projectpilot.mapper.RoleMapper;
import com.projectpilot.mapper.UserMapper;
import com.projectpilot.service.AuthService;
import com.projectpilot.service.CosService;
import com.projectpilot.vo.LoginResponse;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "认证", description = "用户登录、注册、密码重置")
@Slf4j
public class AuthController {

    private final AuthService authService;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;
    private final CosService cosService;
    private static final Path AVATAR_DIR = Paths.get(System.getProperty("user.dir"), "uploads", "avatars");
    private static final Pattern STRONG_PASSWORD_PATTERN =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{8,}$");
    private static final Pattern SVG_CONTENT_PATTERN =
            Pattern.compile("^\\s*(?:<\\?xml[^>]*>\\s*)?(?:<!doctype[^>]*>\\s*)?(?:<!--.*?-->\\s*)*<svg\\b", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    @PostMapping("/login")
    public Result<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return Result.success(authService.login(request));
    }

    @PostMapping("/register")
    public Result<Void> register(@Valid @RequestBody RegisterRequest request) {
        authService.register(request);
        return Result.success();
    }

    @GetMapping("/me")
    public Result<?> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userMapper.findByUsername(username);
        if (user == null) {
            return Result.error("用户不存在");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());
        result.put("email", user.getEmail());
        result.put("avatar", resolveAvatar(user.getAvatar()));
        result.put("roleId", user.getRoleId());
        result.put("status", user.getStatus());
        result.put("isSuperAdmin", user.getIsSuperAdmin() != null && user.getIsSuperAdmin() == 1);
        boolean isAdmin = user.getIsSuperAdmin() != null && user.getIsSuperAdmin() == 1;
        if (!isAdmin && user.getRoleId() != null) {
            Role role = roleMapper.selectById(user.getRoleId());
            if (role != null && role.getPermissionType() != null && "all".equalsIgnoreCase(role.getPermissionType())) {
                isAdmin = true;
            }
        }
        result.put("isAdmin", isAdmin);
        return Result.success(result);
    }

    @GetMapping("/avatar/{fileName:.+}")
    public ResponseEntity<Resource> getAvatar(@PathVariable String fileName) throws IOException {
        Path avatarDir = AVATAR_DIR.toAbsolutePath().normalize();
        Path filePath = avatarDir.resolve(fileName).normalize();
        if (!filePath.startsWith(avatarDir) || !Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new UrlResource(filePath.toUri());
        MediaType mediaType = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic())
                .contentType(mediaType)
                .body(resource);
    }

    @PutMapping(value = "/me", consumes = MediaType.APPLICATION_JSON_VALUE)
    public Result<?> updateCurrentUser(@Valid @RequestBody com.projectpilot.dto.UserProfileUpdateRequest payload) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userMapper.findByUsername(username);
        if (user == null) {
            return Result.error("用户不存在");
        }

        String nickname = StringUtils.hasText(payload.getNickname()) ? payload.getNickname() : payload.getName();
        return updateCurrentUserInternal(user, nickname, payload.getEmail(),
                payload.getCurrent_password(), payload.getPassword(), payload.getPassword_confirmation(), null);
    }

    @PutMapping(value = "/me", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<?> updateCurrentUserMultipart(
            @RequestParam(value = "nickname", required = false) String nickname,
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "email", required = false) String email,
            @RequestParam(value = "current_password", required = false) String currentPassword,
            @RequestParam(value = "password", required = false) String newPassword,
            @RequestParam(value = "password_confirmation", required = false) String confirmPassword,
            @RequestParam(value = "image", required = false) MultipartFile image) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth.getName();
        User user = userMapper.findByUsername(username);
        if (user == null) {
            return Result.error("用户不存在");
        }

        String finalNickname = StringUtils.hasText(nickname) ? nickname : name;
        return updateCurrentUserInternal(
                user,
                finalNickname,
                email,
                currentPassword,
                newPassword,
                confirmPassword,
                image
        );
    }

    private Result<?> updateCurrentUserInternal(
            User user,
            String nickname,
            String email,
            String currentPassword,
            String newPassword,
            String confirmPassword,
            MultipartFile image) {
        if (StringUtils.hasText(nickname)) {
            user.setNickname(nickname.trim());
        }

        if (StringUtils.hasText(email)) {
            String normalizedEmail = email.trim();
            User existing = userMapper.findByEmail(normalizedEmail);
            if (existing != null && !existing.getId().equals(user.getId())) {
                return Result.error("邮箱已被使用");
            }
            user.setEmail(normalizedEmail);
        }

        if (StringUtils.hasText(newPassword)) {
            if (!StringUtils.hasText(currentPassword)) {
                return Result.error("请输入当前密码");
            }
            if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
                return Result.error("当前密码不正确");
            }
            if (!newPassword.equals(confirmPassword)) {
                return Result.error("两次输入的密码不一致");
            }
            if (newPassword.equals(currentPassword)) {
                return Result.error("新密码不能与当前密码一致");
            }
            if (newPassword.length() < 8) {
                return Result.error("密码长度至少为8位");
            }
            if (!STRONG_PASSWORD_PATTERN.matcher(newPassword).matches()) {
                return Result.error("密码需包含大小写字母、数字和特殊字符");
            }
            user.setPassword(passwordEncoder.encode(newPassword));
        }

        if (image != null && !image.isEmpty()) {
            if (image.getSize() > 2 * 1024 * 1024) {
                return Result.error("头像大小不能超过2MB");
            }
            if (!isSupportedAvatar(image)) {
                return Result.error("头像文件格式不支持");
            }
            if (!hasSupportedAvatarContent(image)) {
                return Result.error("头像文件内容不合法");
            }
            try {
                String avatarKey = cosService.uploadFile(image);
                user.setAvatar(avatarKey);
            } catch (Exception ex) {
                log.warn("COS 上传头像失败，降级到本地存储: {}", ex.getMessage());
                user.setAvatar(storeAvatarLocally(image));
            }
        }

        userMapper.updateById(user);
        return Result.success();
    }

    private String resolveAvatar(String avatar) {
        if (!StringUtils.hasText(avatar)) {
            return avatar;
        }
        if (avatar.startsWith("http://") || avatar.startsWith("https://")) {
            return avatar;
        }
        if (avatar.startsWith("/api/auth/avatar/")) {
            return avatar;
        }
        try {
            return cosService.getDownloadUrl(avatar);
        } catch (Exception ex) {
            return avatar;
        }
    }

    private boolean isSupportedAvatar(MultipartFile image) {
        String contentType = image.getContentType();
        String normalizedContentType = StringUtils.hasText(contentType)
                ? contentType.toLowerCase(Locale.ROOT)
                : "";
        String originalFilename = image.getOriginalFilename();
        boolean hasFileExtension = StringUtils.hasText(originalFilename) && originalFilename.contains(".");
        boolean hasImageExtension = StringUtils.hasText(originalFilename)
                && originalFilename.toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g|gif|webp|bmp|svg)$");
        boolean hasImageContentType = normalizedContentType.startsWith("image/");
        boolean hasGenericContentType = MediaType.APPLICATION_OCTET_STREAM_VALUE.equals(normalizedContentType);

        if (StringUtils.hasText(normalizedContentType) && !hasImageContentType && !hasGenericContentType) {
            return false;
        }
        if (hasFileExtension && !hasImageExtension) {
            return false;
        }
        return hasImageExtension || hasImageContentType;
    }

    private boolean hasSupportedAvatarContent(MultipartFile image) {
        try (InputStream inputStream = image.getInputStream()) {
            byte[] header = inputStream.readNBytes(12);
            return isPng(header)
                    || isJpeg(header)
                    || isGif(header)
                    || isWebp(header)
                    || isBmp(header)
                    || isSvg(image);
        } catch (IOException ex) {
            log.warn("头像内容校验失败: {}", ex.getMessage());
            return false;
        }
    }

    private boolean isPng(byte[] header) {
        return header.length >= 8
                && header[0] == (byte) 0x89
                && header[1] == 0x50
                && header[2] == 0x4E
                && header[3] == 0x47
                && header[4] == 0x0D
                && header[5] == 0x0A
                && header[6] == 0x1A
                && header[7] == 0x0A;
    }

    private boolean isJpeg(byte[] header) {
        return header.length >= 3
                && header[0] == (byte) 0xFF
                && header[1] == (byte) 0xD8
                && header[2] == (byte) 0xFF;
    }

    private boolean isGif(byte[] header) {
        return header.length >= 6
                && header[0] == 'G'
                && header[1] == 'I'
                && header[2] == 'F'
                && header[3] == '8'
                && (header[4] == '7' || header[4] == '9')
                && header[5] == 'a';
    }

    private boolean isWebp(byte[] header) {
        return header.length >= 12
                && header[0] == 'R'
                && header[1] == 'I'
                && header[2] == 'F'
                && header[3] == 'F'
                && header[8] == 'W'
                && header[9] == 'E'
                && header[10] == 'B'
                && header[11] == 'P';
    }

    private boolean isBmp(byte[] header) {
        return header.length >= 2
                && header[0] == 'B'
                && header[1] == 'M';
    }

    private boolean isSvg(MultipartFile image) throws IOException {
        try (InputStream inputStream = image.getInputStream()) {
            String content = new String(inputStream.readNBytes(1024), java.nio.charset.StandardCharsets.UTF_8);
            return SVG_CONTENT_PATTERN.matcher(content).find();
        }
    }

    private String storeAvatarLocally(MultipartFile image) {
        String originalFilename = image.getOriginalFilename();
        String extension = "";
        if (StringUtils.hasText(originalFilename) && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String fileName = UUID.randomUUID() + extension;
        try {
            Files.createDirectories(AVATAR_DIR);
            Path target = AVATAR_DIR.resolve(fileName).normalize();
            Files.copy(image.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return "/api/auth/avatar/" + fileName;
        } catch (IOException ex) {
            throw new RuntimeException("头像保存失败", ex);
        }
    }
}
