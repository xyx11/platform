package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.service.impl.ServiceImplX;
import com.micro.platform.common.core.entity.LoginUser;
import com.micro.platform.common.security.util.SecurityUtil;
import com.micro.platform.system.entity.SysMessage;
import com.micro.platform.system.entity.SysMessageReceiver;
import com.micro.platform.system.entity.SysUser;
import com.micro.platform.system.mapper.SysMessageMapper;
import com.micro.platform.system.mapper.SysMessageReceiverMapper;
import com.micro.platform.system.mapper.SysUserMapper;
import com.micro.platform.system.service.SysMessageService;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

/**
 * 消息服务实现
 */
@Service
public class SysMessageServiceImpl extends ServiceImplX<SysMessageMapper, SysMessage> implements SysMessageService {

    private final SysMessageReceiverMapper messageReceiverMapper;
    private final SysUserMapper userMapper;

    @Value("${notification.message.retention-days:90}")
    private int defaultRetentionDays;

    public SysMessageServiceImpl(SysMessageMapper sysMessageMapper,
                                 SysMessageReceiverMapper messageReceiverMapper,
                                 SysUserMapper userMapper) {
        this.messageReceiverMapper = messageReceiverMapper;
        this.userMapper = userMapper;
    }

    @Override
    public Page<SysMessage> selectMessagePage(SysMessage message, Integer pageNum, Integer pageSize) {
        Page<SysMessage> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysMessage> wrapper = new LambdaQueryWrapper<>();

        wrapper.eq(message.getMessageType() != null, SysMessage::getMessageType, message.getMessageType())
                .eq(message.getLevel() != null, SysMessage::getLevel, message.getLevel())
                .eq(message.getSenderId() != null, SysMessage::getSenderId, message.getSenderId())
                .eq(message.getSendStatus() != null, SysMessage::getSendStatus, message.getSendStatus())
                .like(message.getTitle() != null && !message.getTitle().isEmpty(), SysMessage::getTitle, message.getTitle())
                .orderByDesc(SysMessage::getCreateTime);

        return baseMapper.selectPage(page, wrapper);
    }

    @Override
    public Page<SysMessage> selectUserMessages(Long userId, Integer isRead, Integer pageNum, Integer pageSize) {
        Page<SysMessage> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysMessage> wrapper = new LambdaQueryWrapper<>();

        // 查询发给当前用户的消息（包括群发消息）
        wrapper.and(w -> w.eq(SysMessage::getReceiverId, userId)
                .or().isNull(SysMessage::getReceiverId)
                .or().eq(SysMessage::getReceiverId, 0L));

        wrapper.eq(isRead != null, SysMessage::getIsRead, isRead);
        // 过期消息不再出现在“我的消息”和未读数里；物理清理由定时任务完成。
        wrapper.and(w -> w.isNull(SysMessage::getExpireTime)
                .or().gt(SysMessage::getExpireTime, LocalDateTime.now()));
        wrapper.orderByDesc(SysMessage::getCreateTime);

        return baseMapper.selectPage(page, wrapper);
    }

    @Override
    public int countUnreadMessages(Long userId) {
        return baseMapper.countUnreadByUserId(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void sendMessage(SysMessage message) {
        if (message == null) {
            throw new BusinessException(400, "消息不能为空");
        }
        if (message.getReceiverId() == null || message.getReceiverId() == 0L) {
            List<Long> allUserIds = userMapper.selectList(new LambdaQueryWrapper<SysUser>()
                            .select(SysUser::getUserId)
                            .eq(SysUser::getStatus, 1))
                    .stream()
                    .map(SysUser::getUserId)
                    .toList();
            for (Long receiverId : allUserIds) {
                deliverToReceiver(message, receiverId);
            }
            return;
        }
        deliverToReceiver(message, message.getReceiverId());
    }

    private void deliverToReceiver(SysMessage template, Long receiverId) {
        SysMessage message = new SysMessage();
        BeanUtils.copyProperties(template, message);
        message.setId(null);
        message.setReceiverId(receiverId);
        message.setIsRead(0);
        message.setReadTime(null);
        LoginUser loginUser = SecurityUtil.getLoginUser();
        if (loginUser != null) {
            message.setSenderId(loginUser.getUserId());
            message.setSenderName(loginUser.getUsername());
        }

        LocalDateTime now = LocalDateTime.now();
        message.setSendStatus(1); // 已发送
        message.setSendTime(now);
        message.setIsRead(0); // 未读
        if (message.getCreateTime() == null) {
            message.setCreateTime(now);
        }
        message.setUpdateTime(now);
        applyDefaultExpireTime(message);

        // 保存消息
        this.save(message);

        // 如果是群发消息，需要创建接收者记录
        if (message.getReceiverId() == null || message.getReceiverId() == 0) {
            // 群发消息，创建接收者记录
            // 这里简化处理，实际项目中应该根据部门、角色等批量创建
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchSendMessage(SysMessage message, List<Long> receiverIds) {
        if (message == null) {
            throw new BusinessException(400, "消息不能为空");
        }
        if (receiverIds == null || receiverIds.isEmpty()) {
            throw new BusinessException(400, "接收人不能为空");
        }
        Set<Long> uniqueReceiverIds = new LinkedHashSet<>();
        for (Long receiverId : receiverIds) {
            if (receiverId == null || receiverId <= 0) {
                throw new BusinessException(400, "接收人 ID 不合法");
            }
            uniqueReceiverIds.add(receiverId);
        }
        for (Long receiverId : uniqueReceiverIds) {
            deliverToReceiver(message, receiverId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markAsRead(Long messageId, Long userId) {
        // 更新消息的已读状态
        SysMessage message = this.getById(messageId);
        if (message == null) {
            throw new BusinessException(404, "消息不存在");
        }
        if (message.getReceiverId() != null && message.getReceiverId() != 0
                && !message.getReceiverId().equals(userId)) {
            throw new BusinessException(403, "无权操作该消息");
        }
        if (message.getIsRead() == 0) {
            message.setIsRead(1);
            message.setReadTime(LocalDateTime.now());
            this.updateById(message);
        }

        // 更新接收者的已读状态
        LambdaQueryWrapper<SysMessageReceiver> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysMessageReceiver::getMessageId, messageId)
                .eq(SysMessageReceiver::getReceiverId, userId);
        SysMessageReceiver receiver = messageReceiverMapper.selectOne(wrapper);
        if (receiver != null && receiver.getIsRead() == 0) {
            receiver.setIsRead(1);
            receiver.setReadTime(LocalDateTime.now());
            messageReceiverMapper.updateById(receiver);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchMarkAsRead(List<Long> messageIds, Long userId) {
        if (messageIds == null || messageIds.isEmpty()) {
            return;
        }

        // 更新消息的已读状态
        for (Long messageId : messageIds) {
            markAsRead(messageId, userId);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteMessage(Long messageId, Long userId) {
        // 逻辑删除消息
        this.removeById(messageId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawMessage(Long messageId) {
        SysMessage message = this.getById(messageId);
        if (message != null) {
            message.setSendStatus(2); // 已撤回
            this.updateById(message);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int cleanupMessages(Integer retentionDays) {
        int days = retentionDays == null ? defaultRetentionDays : retentionDays;
        if (days < 1 || days > 3650) {
            throw new BusinessException(400, "保留天数必须在 1-3650 之间");
        }
        LocalDateTime cutoff = LocalDateTime.now().minusDays(days);
        return baseMapper.logicalDeleteExpired(cutoff);
    }

    private void applyDefaultExpireTime(SysMessage message) {
        if (message.getExpireTime() == null && defaultRetentionDays > 0) {
            message.setExpireTime(LocalDateTime.now().plusDays(defaultRetentionDays));
        }
    }

    @Override
    public Map<String, Object> getMessageStats() {
        Map<String, Object> stats = new HashMap<>();

        LoginUser loginUser = SecurityUtil.getLoginUser();
        if (loginUser == null) {
            return stats;
        }

        // 总消息数
        long totalCount = baseMapper.selectCount(null);
        stats.put("totalCount", totalCount);

        // 未读消息数
        int unreadCount = countUnreadMessages(loginUser.getUserId());
        stats.put("unreadCount", unreadCount);

        // 已读消息数
        stats.put("readCount", totalCount - unreadCount);

        // 按类型统计
        Map<Integer, Long> typeStats = new HashMap<>();
        for (int i = 1; i <= 4; i++) {
            int type = i;
            long count = baseMapper.selectCount(new LambdaQueryWrapper<SysMessage>().eq(SysMessage::getMessageType, type));
            typeStats.put(type, count);
        }
        stats.put("typeStats", typeStats);

        return stats;
    }
}
