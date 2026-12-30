package com.micro.platform.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.micro.platform.system.entity.SysMessage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息 Mapper 接口
 */
@Mapper
public interface SysMessageMapper extends BaseMapper<SysMessage> {

    /**
     * 获取用户的未读消息数量
     */
    int countUnreadByUserId(@Param("userId") Long userId);

    /**
     * 获取用户的消息列表
     */
    List<SysMessage> selectMessageByUserId(@Param("userId") Long userId);

    /**
     * 逻辑删除超过保留期或已过期的消息。
     *
     * @return 本次删除的消息数
     */
    @Update("UPDATE sys_message SET deleted = 1, update_time = NOW() " +
            "WHERE deleted = 0 AND (create_time < #{cutoff} " +
            "OR (expire_time IS NOT NULL AND expire_time < NOW()))")
    int logicalDeleteExpired(@Param("cutoff") LocalDateTime cutoff);
}