package com.projectpilot;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.projectpilot.mapper")
public class ProjectPilotApplication {

    public static void main(String[] args) {
        SpringApplication.run(ProjectPilotApplication.class, args);
    }
}
