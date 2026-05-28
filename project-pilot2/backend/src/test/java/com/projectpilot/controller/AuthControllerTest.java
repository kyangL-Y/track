package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.dto.UserProfileUpdateRequest;
import com.projectpilot.entity.Role;
import com.projectpilot.entity.User;
import com.projectpilot.mapper.RoleMapper;
import com.projectpilot.mapper.UserMapper;
import com.projectpilot.service.AuthService;
import com.projectpilot.service.CosService;
import com.projectpilot.vo.LoginResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    @Mock
    private UserMapper userMapper;

    @Mock
    private RoleMapper roleMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CosService cosService;

    @InjectMocks
    private AuthController controller;

    private User currentUser;
    private final List<Path> createdFiles = new ArrayList<>();

    @BeforeEach
    void setUp() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("alice", "pwd")
        );
        currentUser = new User();
        currentUser.setId(1L);
        currentUser.setUsername("alice");
        currentUser.setPassword("encoded-old-password");
        currentUser.setNickname("旧昵称");
        currentUser.setEmail("alice@example.com");
        currentUser.setRoleId(2L);
        currentUser.setIsSuperAdmin(0);
        currentUser.setStatus(1);
    }

    @AfterEach
    void tearDown() throws IOException {
        SecurityContextHolder.clearContext();
        for (Path path : createdFiles) {
            Files.deleteIfExists(path);
        }
    }

    @Test
    void getAvatar_shouldRejectPathTraversalOutsideAvatarDir() throws IOException {
        Path secretFile = Paths.get(System.getProperty("user.dir"), "uploads", "secret.txt");
        Files.createDirectories(secretFile.getParent());
        Files.writeString(secretFile, "secret", StandardCharsets.UTF_8);
        createdFiles.add(secretFile);

        ResponseEntity<Resource> response = controller.getAvatar("../secret.txt");

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void updateCurrentUser_shouldUseNameWhenNicknameBlank() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);

        UserProfileUpdateRequest payload = new UserProfileUpdateRequest();
        payload.setNickname("");
        payload.setName("新昵称");

        Result<?> result = controller.updateCurrentUser(payload);

        assertEquals(200, result.getCode());
        assertEquals("新昵称", currentUser.getNickname());
        verify(userMapper).updateById(currentUser);
    }

    @Test
    void updateCurrentUser_shouldRejectWeakPasswordAtBoundary() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);
        when(passwordEncoder.matches("OldPass!1", "encoded-old-password")).thenReturn(true);

        UserProfileUpdateRequest payload = new UserProfileUpdateRequest();
        payload.setCurrent_password("OldPass!1");
        payload.setPassword("Abcd1234");
        payload.setPassword_confirmation("Abcd1234");

        Result<?> result = controller.updateCurrentUser(payload);

        assertEquals(500, result.getCode());
        assertEquals("密码需包含大小写字母、数字和特殊字符", result.getMessage());
        verify(userMapper, never()).updateById(any(User.class));
    }

    @Test
    void updateCurrentUserMultipart_shouldFallbackToLocalAvatarWhenCosUploadFails() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);
        when(cosService.uploadFile(any())).thenThrow(new RuntimeException("cos down"));

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.png",
                "image/png",
                createPngBytes()
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(200, result.getCode());
        assertNotNull(currentUser.getAvatar());
        assertTrue(currentUser.getAvatar().startsWith("/api/auth/avatar/"));
        Path storedFile = Paths.get(System.getProperty("user.dir"), "uploads", "avatars", currentUser.getAvatar().replace("/api/auth/avatar/", ""));
        createdFiles.add(storedFile);
        assertTrue(Files.exists(storedFile));
        verify(userMapper).updateById(currentUser);
    }

    @Test
    void updateCurrentUserMultipart_shouldAllowValidExtensionWhenContentTypeIsGeneric() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);
        when(cosService.uploadFile(any())).thenReturn("cos-key");

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.png",
                "application/octet-stream",
                createPngBytes()
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(200, result.getCode());
        assertEquals("cos-key", currentUser.getAvatar());
        verify(userMapper).updateById(currentUser);
    }

    @Test
    void updateCurrentUserMultipart_shouldAllowImageContentTypeWithoutExtension() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);
        when(cosService.uploadFile(any())).thenReturn("image-type-key");

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar",
                "image/png",
                createPngBytes()
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(200, result.getCode());
        assertEquals("image-type-key", currentUser.getAvatar());
        verify(userMapper).updateById(currentUser);
    }

    @Test
    void updateCurrentUserMultipart_shouldRejectMismatchedImageContentTypeAndExtension() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.txt",
                "image/png",
                "avatar-content".getBytes(StandardCharsets.UTF_8)
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(500, result.getCode());
        assertEquals("头像文件格式不支持", result.getMessage());
        verify(userMapper, never()).updateById(any(User.class));
        verify(cosService, never()).uploadFile(any());
    }

    @Test
    void updateCurrentUserMultipart_shouldRejectUnsupportedAvatarFormat() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.txt",
                "text/plain",
                "avatar-content".getBytes(StandardCharsets.UTF_8)
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(500, result.getCode());
        assertEquals("头像文件格式不支持", result.getMessage());
        verify(userMapper, never()).updateById(any(User.class));
        verify(cosService, never()).uploadFile(any());
    }

    @Test
    void updateCurrentUserMultipart_shouldRejectTextContentPretendingToBePng() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.png",
                "image/png",
                "not-a-real-png".getBytes(StandardCharsets.UTF_8)
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(500, result.getCode());
        assertEquals("头像文件内容不合法", result.getMessage());
        verify(userMapper, never()).updateById(any(User.class));
        verify(cosService, never()).uploadFile(any());
    }

    @Test
    void updateCurrentUserMultipart_shouldAllowJpegMagicBytes() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);
        when(cosService.uploadFile(any())).thenReturn("jpeg-key");

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.jpg",
                "image/jpeg",
                createJpegBytes()
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(200, result.getCode());
        assertEquals("jpeg-key", currentUser.getAvatar());
        verify(userMapper).updateById(currentUser);
    }

    @Test
    void updateCurrentUserMultipart_shouldRejectInvalidSvgContent() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.svg",
                "image/svg+xml",
                "<html>bad</html>".getBytes(StandardCharsets.UTF_8)
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(500, result.getCode());
        assertEquals("头像文件内容不合法", result.getMessage());
        verify(userMapper, never()).updateById(any(User.class));
        verify(cosService, never()).uploadFile(any());
    }

    @Test
    void updateCurrentUserMultipart_shouldAllowAvatarAtExactTwoMegabytes() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);
        when(cosService.uploadFile(any())).thenReturn("boundary-key");

        byte[] imageBytes = new byte[2 * 1024 * 1024];
        System.arraycopy(createPngBytes(), 0, imageBytes, 0, createPngBytes().length);
        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.png",
                "image/png",
                imageBytes
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(200, result.getCode());
        assertEquals("boundary-key", currentUser.getAvatar());
        verify(userMapper).updateById(currentUser);
    }

    @Test
    void updateCurrentUserMultipart_shouldRejectAvatarLargerThanTwoMegabytes() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.png",
                "image/png",
                new byte[2 * 1024 * 1024 + 1]
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(500, result.getCode());
        assertEquals("头像大小不能超过2MB", result.getMessage());
        verify(userMapper, never()).updateById(any(User.class));
        verify(cosService, never()).uploadFile(any());
    }

    @Test
    void updateCurrentUserMultipart_shouldFallbackToLocalAvatarForUppercaseExtensionWhenCosFails() {
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);
        when(cosService.uploadFile(any())).thenThrow(new RuntimeException("cos down"));

        MockMultipartFile image = new MockMultipartFile(
                "image",
                "avatar.PNG",
                null,
                createPngBytes()
        );

        Result<?> result = controller.updateCurrentUserMultipart(
                null,
                null,
                null,
                null,
                null,
                null,
                image
        );

        assertEquals(200, result.getCode());
        assertNotNull(currentUser.getAvatar());
        assertTrue(currentUser.getAvatar().startsWith("/api/auth/avatar/"));
        Path storedFile = Paths.get(System.getProperty("user.dir"), "uploads", "avatars", currentUser.getAvatar().replace("/api/auth/avatar/", ""));
        createdFiles.add(storedFile);
        assertTrue(Files.exists(storedFile));
        assertTrue(storedFile.getFileName().toString().endsWith(".PNG"));
        verify(userMapper).updateById(currentUser);
    }

    @Test
    void getCurrentUser_shouldTreatAllPermissionRoleAsAdmin() {
        Role role = new Role();
        role.setPermissionType("all");
        when(userMapper.findByUsername("alice")).thenReturn(currentUser);
        when(roleMapper.selectById(2L)).thenReturn(role);

        Result<?> result = controller.getCurrentUser();

        assertEquals(200, result.getCode());
        Map<?, ?> data = (Map<?, ?>) result.getData();
        assertEquals(true, data.get("isAdmin"));
        assertEquals(false, data.get("isSuperAdmin"));
        assertEquals("alice", data.get("username"));
    }

    private byte[] createPngBytes() {
        return new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A,
                0x00, 0x00, 0x00, 0x0D
        };
    }

    private byte[] createJpegBytes() {
        return new byte[]{
                (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0,
                0x00, 0x10, 0x4A, 0x46,
                0x49, 0x46, 0x00, 0x01
        };
    }
}
