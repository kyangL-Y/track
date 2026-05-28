package com.projectpilot.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 客户沟通记录 VO
 */
@Data
public class ClientCommunicationVO {

    private Long id;

    private Long clientId;

    private LocalDateTime commTime;

    private String commMethod;

    private String summary;

    private String content;

    private Long followUpUserId;

    private String followUpUserName;

    private Long projectId;

    private String projectName;

    private LocalDateTime createdAt;
}
