package com.projectpilot.vo;

import lombok.Data;

import java.util.List;

@Data
public class AiSuggestionVO {
    private String insights;
    private String risks;
    private String recommendations;
    private List<String> sourceCases;
}
