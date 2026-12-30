package com.micro.platform.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.micro.platform.system.entity.SysNotificationOutbox;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface SysNotificationOutboxMapper extends BaseMapper<SysNotificationOutbox> {

    /**
     * 只取到期的待发送记录，避免一轮调度把未到重试时间的记录也拉出来。
     */
    @Select("SELECT * FROM sys_notification_outbox " +
            "WHERE status = 'PENDING' AND (next_retry_time IS NULL OR next_retry_time <= #{now}) " +
            "ORDER BY create_time ASC LIMIT #{limit}")
    List<SysNotificationOutbox> selectDispatchable(@Param("limit") int limit,
                                                   @Param("now") LocalDateTime now);

    /**
     * 条件更新认领，多个实例/线程同时调度时同一行只会被一个执行者拿到。
     */
    @Update("UPDATE sys_notification_outbox SET status = 'SENDING', update_time = #{now} " +
            "WHERE id = #{id} AND status = 'PENDING'")
    int claim(@Param("id") Long id, @Param("now") LocalDateTime now);

    /**
     * 进程异常退出会留下 SENDING 记录，超时后允许重新认领。
     */
    @Update("UPDATE sys_notification_outbox SET status = 'PENDING', update_time = #{now} " +
            "WHERE status = 'SENDING' AND update_time < #{before}")
    int reclaimStale(@Param("before") LocalDateTime before, @Param("now") LocalDateTime now);
}
