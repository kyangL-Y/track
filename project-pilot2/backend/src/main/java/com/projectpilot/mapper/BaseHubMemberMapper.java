package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.BaseHubBase;
import com.projectpilot.entity.BaseHubMember;
import com.projectpilot.vo.BaseHubInviteCandidateVO;
import com.projectpilot.vo.BaseHubMemberVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BaseHubMemberMapper extends BaseMapper<BaseHubMember> {

    @Select("SELECT * FROM bh_base_members WHERE base_id = #{baseId} AND user_id = #{userId} AND deleted = 0 LIMIT 1")
    BaseHubMember selectByBaseIdAndUserId(@Param("baseId") Long baseId, @Param("userId") Long userId);

    @Select("SELECT b.* FROM bh_bases b INNER JOIN bh_base_members bm ON bm.base_id = b.id WHERE bm.user_id = #{userId} AND bm.deleted = 0 AND b.deleted = 0 ORDER BY b.updated_at DESC")
    List<BaseHubBase> selectJoinedBases(@Param("userId") Long userId);

    @Select("SELECT bm.id, bm.base_id AS baseId, bm.user_id AS userId, u.username, u.nickname, u.email, u.avatar, bm.role, 0 AS isOwner, bm.invited_by AS invitedBy, bm.created_at AS createdAt FROM bh_base_members bm INNER JOIN users u ON u.id = bm.user_id WHERE bm.base_id = #{baseId} AND bm.deleted = 0 AND u.deleted = 0 ORDER BY bm.created_at ASC")
    List<BaseHubMemberVO> selectMemberVOsByBaseId(@Param("baseId") Long baseId);

    @Select({
            "<script>",
            "SELECT u.id, u.username, u.nickname, u.email, u.avatar",
            "FROM users u",
            "WHERE u.deleted = 0 AND u.status = 1 AND u.id != #{excludeUserId}",
            "AND u.id != (SELECT owner_id FROM bh_bases WHERE id = #{baseId})",
            "AND u.id NOT IN (",
            "  SELECT bm.user_id FROM bh_base_members bm",
            "  WHERE bm.base_id = #{baseId} AND bm.deleted = 0",
            ")",
            "<if test='keyword != null and keyword != \"\"'>",
            "AND (u.username LIKE CONCAT('%', #{keyword}, '%')",
            "OR u.nickname LIKE CONCAT('%', #{keyword}, '%')",
            "OR u.email LIKE CONCAT('%', #{keyword}, '%'))",
            "</if>",
            "ORDER BY u.username ASC LIMIT 20",
            "</script>"
    })
    List<BaseHubInviteCandidateVO> searchInviteCandidates(@Param("baseId") Long baseId,
                                                          @Param("keyword") String keyword,
                                                          @Param("excludeUserId") Long excludeUserId);
}
