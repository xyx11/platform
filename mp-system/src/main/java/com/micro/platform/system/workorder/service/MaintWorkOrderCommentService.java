package com.micro.platform.system.workorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.system.workorder.entity.MaintWorkOrderComment;
import com.micro.platform.system.workorder.mapper.MaintWorkOrderCommentMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class MaintWorkOrderCommentService
        extends ServiceImpl<MaintWorkOrderCommentMapper, MaintWorkOrderComment> {

    private final WorkOrderAccess access;

    public MaintWorkOrderCommentService(WorkOrderAccess access) {
        this.access = access;
    }

    public List<MaintWorkOrderComment> listByWorkOrder(Long workOrderId) {
        return list(new LambdaQueryWrapper<MaintWorkOrderComment>()
                .eq(MaintWorkOrderComment::getWorkOrderId, workOrderId)
                .orderByAsc(MaintWorkOrderComment::getCreateTime));
    }

    public MaintWorkOrderComment add(Long workOrderId, String content) {
        if (!StringUtils.hasText(content)) {
            throw new BusinessException("评论内容不能为空");
        }
        String text = content.trim();
        if (text.length() > 1000) {
            throw new BusinessException("评论内容不能超过 1000 字");
        }
        MaintWorkOrderComment comment = new MaintWorkOrderComment();
        comment.setWorkOrderId(workOrderId);
        comment.setUserId(access.userId());
        comment.setUserName(access.currentUserName());
        comment.setContent(text);
        comment.setCreateTime(LocalDateTime.now());
        comment.setDeleted(0);
        save(comment);
        return comment;
    }
}
