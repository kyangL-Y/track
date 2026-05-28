package com.projectpilot.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.projectpilot.entity.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface NotificationMapper extends BaseMapper<Notification> {
    @Select("SELECT COUNT(*) FROM notifications WHERE user_id=#{userId} AND is_read=0 AND deleted=0")
    int countUnread(@Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM notifications " +
            "WHERE user_id=#{userId} " +
            "AND type=#{type} " +
            "AND is_read=0 " +
            "AND deleted=0 " +
            "AND JSON_UNQUOTE(JSON_EXTRACT(data, '$.taskId')) = CAST(#{taskId} AS CHAR)")
    int countUnreadTaskReminder(@Param("userId") Long userId,
                                @Param("type") String type,
                                @Param("taskId") Long taskId);
}
