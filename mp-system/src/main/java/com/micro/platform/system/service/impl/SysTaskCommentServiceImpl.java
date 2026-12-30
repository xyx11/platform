package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.security.util.SecurityUtil;
import com.micro.platform.system.entity.SysTodo;
import com.micro.platform.system.entity.SysTaskComment;
import com.micro.platform.system.mapper.SysTaskCommentMapper;
import com.micro.platform.system.mapper.SysTodoMapper;
import com.micro.platform.system.service.SysTaskCommentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * 任务评论服务实现
 */
@Service
public class SysTaskCommentServiceImpl implements SysTaskCommentService {

    private static final Logger log = LoggerFactory.getLogger(SysTaskCommentServiceImpl.class);

    private final SysTaskCommentMapper commentMapper;
    private final SysTodoMapper todoMapper;

    public SysTaskCommentServiceImpl(SysTaskCommentMapper commentMapper, SysTodoMapper todoMapper) {
        this.commentMapper = commentMapper;
        this.todoMapper = todoMapper;
    }

    @Override
    public List<SysTaskComment> getCommentsByTodoId(Long todoId) {
        ensureTodoAccess(todoId);
        return commentMapper.selectCommentsByTodoId(todoId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysTaskComment addComment(SysTaskComment comment) {
        ensureTodoAccess(comment.getTodoId());
        comment.setCommentId(null);
        comment.setUserId(SecurityUtil.getUserId());
        comment.setCreateBy(SecurityUtil.getUserId());
        comment.setUserName(SecurityUtil.getUsername());
        comment.setLikeCount(0);
        comment.setCreateTime(LocalDateTime.now());
        comment.setDeleted(0);
        commentMapper.insert(comment);
        log.info("添加评论：{}, 任务 ID: {}", comment.getCommentId(), comment.getTodoId());
        return comment;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateComment(SysTaskComment comment) {
        SysTaskComment existing = commentMapper.selectById(comment.getCommentId());
        if (existing == null) {
            throw new BusinessException(404, "评论不存在");
        }
        ensureTodoAccess(existing.getTodoId());
        existing.setCommentContent(comment.getCommentContent());
        existing.setUpdateTime(LocalDateTime.now());
        commentMapper.updateById(existing);
        log.info("更新评论：{}", existing.getCommentId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComment(Long commentId) {
        SysTaskComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException(404, "评论不存在");
        }
        ensureTodoAccess(comment.getTodoId());
        // 逻辑删除
        comment.setDeleted(1);
        commentMapper.updateById(comment);
        log.info("删除评论：{}", commentId);
    }

    @Override
    public int getCommentCount(Long todoId) {
        ensureTodoAccess(todoId);
        return commentMapper.selectCountByTodoId(todoId);
    }

    private void ensureTodoAccess(Long todoId) {
        if (todoId == null) {
            throw new BusinessException(400, "待办 ID 不能为空");
        }
        SysTodo todo = todoMapper.selectById(todoId);
        if (todo == null) {
            throw new BusinessException(404, "待办不存在");
        }
        boolean owner = Objects.equals(todo.getUserId(), SecurityUtil.getUserId());
        if (!owner
                && !SecurityUtil.hasPermission("system:todo:query")
                && !SecurityUtil.hasPermission("system:todo:edit")) {
            throw new BusinessException(403, "无权访问该待办评论");
        }
    }
}
