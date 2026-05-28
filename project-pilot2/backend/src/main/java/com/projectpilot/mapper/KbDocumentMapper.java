package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.KbDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 知识库文档 Mapper 接口
 * 借鉴 MM-Wiki 的 DocumentModel
 */
@Mapper
public interface KbDocumentMapper extends BaseMapper<KbDocument> {
    
    /**
     * 根据空间ID和父文档ID查询文档
     * 对应 MM-Wiki 的 GetDocumentsBySpaceIdAndParentId
     */
    @Select("SELECT * FROM kb_documents " +
            "WHERE space_id = #{spaceId} AND parent_id = #{parentId} AND deleted = 0 " +
            "ORDER BY sort_order ASC")
    List<KbDocument> selectBySpaceAndParent(@Param("spaceId") Long spaceId, 
                                             @Param("parentId") Long parentId);
    
    /**
     * 获取最大排序号
     * 对应 MM-Wiki 的 GetDocumentMaxSequence
     */
    @Select("SELECT COALESCE(MAX(sort_order), 0) FROM kb_documents " +
            "WHERE space_id = #{spaceId} AND parent_id = #{parentId} AND deleted = 0")
    Integer selectMaxSortOrder(@Param("spaceId") Long spaceId, 
                               @Param("parentId") Long parentId);
    
    /**
     * 根据空间ID查询所有文档
     * 对应 MM-Wiki 的 GetAllSpaceDocuments
     */
    @Select("SELECT * FROM kb_documents " +
            "WHERE space_id = #{spaceId} AND deleted = 0 " +
            "ORDER BY sort_order ASC")
    List<KbDocument> selectAllBySpace(@Param("spaceId") Long spaceId);
    
    /**
     * 全文搜索文档
     * 对应 MM-Wiki 的文档搜索功能
     */
    @Select("SELECT * FROM kb_documents " +
            "WHERE MATCH(title, content) AGAINST(#{keyword} IN NATURAL LANGUAGE MODE) " +
            "AND deleted = 0 " +
            "ORDER BY view_count DESC " +
            "LIMIT #{limit}")
    List<KbDocument> fullTextSearch(@Param("keyword") String keyword, 
                                     @Param("limit") Integer limit);
    
    /**
     * 模糊搜索文档标题
     * 对应 MM-Wiki 的 GetDocumentsByLikeName
     */
    @Select("SELECT * FROM kb_documents " +
            "WHERE title LIKE CONCAT('%', #{keyword}, '%') AND deleted = 0 " +
            "ORDER BY view_count DESC " +
            "LIMIT #{limit}")
    List<KbDocument> searchByTitle(@Param("keyword") String keyword, 
                                    @Param("limit") Integer limit);
    
    /**
     * 增加浏览次数
     * 对应 MM-Wiki 的浏览统计功能
     */
    @Update("UPDATE kb_documents SET view_count = view_count + 1 " +
            "WHERE id = #{documentId}")
    int incrementViewCount(@Param("documentId") Long documentId);
    
    /**
     * 批量更新排序号
     * 对应 MM-Wiki 的 MoveSequenceBySpaceIdAndGtSequence
     */
    @Update("UPDATE kb_documents " +
            "SET sort_order = sort_order + #{offset}, updated_at = NOW() " +
            "WHERE space_id = #{spaceId} AND sort_order >= #{startOrder} AND deleted = 0")
    int batchUpdateSortOrder(@Param("spaceId") Long spaceId, 
                             @Param("startOrder") Integer startOrder, 
                             @Param("offset") Integer offset);
    
    /**
     * 统计空间文档数量
     * 对应 MM-Wiki 的 CountDocumentsBySpaceId
     */
    @Select("SELECT COUNT(*) FROM kb_documents " +
            "WHERE space_id = #{spaceId} AND deleted = 0")
    int countBySpace(@Param("spaceId") Long spaceId);
    
    /**
     * 根据文档ID列表查询
     * 对应 MM-Wiki 的 GetDocumentsByDocumentIds
     */
    @Select("<script>" +
            "SELECT * FROM kb_documents " +
            "WHERE id IN " +
            "<foreach collection='documentIds' item='id' open='(' separator=',' close=')'>" +
            "#{id}" +
            "</foreach>" +
            " AND deleted = 0" +
            "</script>")
    List<KbDocument> selectByIds(@Param("documentIds") List<Long> documentIds);

    /**
     * 根据项目ID列表查询关联文档（通过 kb_document_projects 关联表）
     */
    @Select("<script>" +
            "SELECT d.* FROM kb_documents d " +
            "INNER JOIN kb_document_projects dp ON d.id = dp.document_id " +
            "WHERE dp.project_id IN " +
            "<foreach collection='projectIds' item='pid' open='(' separator=',' close=')'>" +
            "#{pid}" +
            "</foreach>" +
            " AND d.deleted = 0 " +
            "ORDER BY d.updated_at DESC" +
            "</script>")
    List<KbDocument> selectByProjectIds(@Param("projectIds") List<Long> projectIds);
}
