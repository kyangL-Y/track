package com.projectpilot.vo;

import lombok.Data;

/**
 * BaseHub 可邀请成员候选人。
 */
@Data
public class BaseHubInviteCandidateVO {

    private Long id;

    private String username;

    private String nickname;

    private String email;

    private String avatar;
}
