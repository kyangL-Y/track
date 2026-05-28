package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.SmartTable;
import com.projectpilot.entity.SmartTableMember;
import com.projectpilot.vo.SmartTableInviteCandidateVO;
import com.projectpilot.vo.SmartTableMemberVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface SmartTableMemberMapper extends BaseMapper<SmartTableMember> {

    @Select("SELECT * FROM smart_table_members WHERE table_id = #{tableId} AND user_id = #{userId} AND deleted = 0 LIMIT 1")
    SmartTableMember selectByTableIdAndUserId(@Param("tableId") Long tableId, @Param("userId") Long userId);

    @Select("SELECT st.* FROM smart_tables st INNER JOIN smart_table_members stm ON stm.table_id = st.id WHERE stm.user_id = #{userId} AND stm.deleted = 0 AND st.deleted = 0 ORDER BY st.created_at DESC")
    List<SmartTable> selectInvitedTables(@Param("userId") Long userId);

    @Select("SELECT stm.id, stm.table_id AS tableId, stm.user_id AS userId, u.username, u.nickname, u.email, stm.permission, stm.invited_by AS invitedBy, stm.created_at AS createdAt FROM smart_table_members stm INNER JOIN users u ON u.id = stm.user_id WHERE stm.table_id = #{tableId} AND stm.deleted = 0 AND u.deleted = 0 ORDER BY stm.created_at ASC")
    List<SmartTableMemberVO> selectMemberVOsByTableId(@Param("tableId") Long tableId);

    @Select({
            "<script>",
            "SELECT u.id, u.username, u.nickname, u.email",
            "FROM users u",
            "WHERE u.deleted = 0 AND u.status = 1 AND u.id != #{excludeUserId}",
            "AND u.id NOT IN (",
            "  SELECT stm.user_id FROM smart_table_members stm",
            "  WHERE stm.table_id = #{tableId} AND stm.deleted = 0",
            ")",
            "<if test='keyword != null and keyword != \"\"'>",
            "AND (u.username LIKE CONCAT('%', #{keyword}, '%')",
            "OR u.nickname LIKE CONCAT('%', #{keyword}, '%')",
            "OR u.email LIKE CONCAT('%', #{keyword}, '%'))",
            "</if>",
            "ORDER BY u.username ASC LIMIT 20",
            "</script>"
    })
    List<SmartTableInviteCandidateVO> searchInviteCandidates(@Param("tableId") Long tableId,
                                                             @Param("keyword") String keyword,
                                                             @Param("excludeUserId") Long excludeUserId);
}
