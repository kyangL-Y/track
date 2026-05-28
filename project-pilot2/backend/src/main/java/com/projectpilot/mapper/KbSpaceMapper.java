package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.KbSpace;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 知识库空间 Mapper 接口
 * 借鉴 MM-Wiki 的 SpaceModel
 */
@Mapper
public interface KbSpaceMapper extends BaseMapper<KbSpace> {
    
    /**
     * 根据访问级别查询空间
     * 对应 MM-Wiki 的 GetSpacesByVisitLevel
     */
    @Select("SELECT * FROM kb_spaces " +
            "WHERE access_level = #{accessLevel} AND deleted = 0 " +
            "ORDER BY id DESC")
    List<KbSpace> selectByAccessLevel(@Param("accessLevel") String accessLevel);
    
    /**
     * 根据标签查询空间
     * 对应 MM-Wiki 的 GetSpacesByTags
     */
    @Select("SELECT * FROM kb_spaces " +
            "WHERE JSON_CONTAINS(tags, JSON_ARRAY(#{tag})) AND deleted = 0 " +
            "ORDER BY id DESC")
    List<KbSpace> selectByTag(@Param("tag") String tag);
    
    /**
     * 查询空间及其文档数量
     * 对应 MM-Wiki 的空间统计功能
     */
    @Select("SELECT s.*, COUNT(d.id) as document_count " +
            "FROM kb_spaces s " +
            "LEFT JOIN kb_documents d ON s.id = d.space_id AND d.deleted = 0 " +
            "WHERE s.deleted = 0 " +
            "GROUP BY s.id " +
            "ORDER BY s.id DESC")
    List<KbSpace> selectWithDocumentCount();
    
    /**
     * 检查空间名称是否存在
     * 对应 MM-Wiki 的 HasSpaceName
     */
    @Select("SELECT COUNT(*) FROM kb_spaces " +
            "WHERE name = #{name} AND deleted = 0")
    int countByName(@Param("name") String name);
    
    /**
     * 检查空间名称是否重复（排除自己）
     * 对应 MM-Wiki 的 HasSameName
     */
    @Select("SELECT COUNT(*) FROM kb_spaces " +
            "WHERE name = #{name} AND id != #{spaceId} AND deleted = 0")
    int countByNameExcludeSelf(@Param("name") String name, @Param("spaceId") Long spaceId);
}
