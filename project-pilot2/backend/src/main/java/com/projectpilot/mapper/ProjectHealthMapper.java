package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.ProjectHealthMetrics;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface ProjectHealthMapper extends BaseMapper<ProjectHealthMetrics> {
}