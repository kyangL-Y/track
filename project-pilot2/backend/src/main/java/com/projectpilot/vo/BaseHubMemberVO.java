package com.projectpilot.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * BaseHub 成员展示对象。
 */
@Data
public class BaseHubMemberVO {

    private Long id;

    private Long baseId;

    private Long userId;

    private String username;

    private String nickname;

    private String email;

    private String avatar;

    private String role;

    private Integer isOwner;

    private Long invitedBy;

    private LocalDateTime createdAt;
}
