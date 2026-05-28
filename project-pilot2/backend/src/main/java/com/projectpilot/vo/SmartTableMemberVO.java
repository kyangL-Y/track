package com.projectpilot.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SmartTableMemberVO {
    private Long id;
    private Long tableId;
    private Long userId;
    private String username;
    private String nickname;
    private String email;
    private String permission;
    private Long invitedBy;
    private LocalDateTime createdAt;
}
