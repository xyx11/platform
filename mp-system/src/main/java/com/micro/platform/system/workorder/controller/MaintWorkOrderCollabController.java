package com.micro.platform.system.workorder.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.result.Result;
import com.micro.platform.system.entity.SysUser;
import com.micro.platform.system.mapper.SysUserMapper;
import com.micro.platform.system.workorder.entity.MaintWorkOrder;
import com.micro.platform.system.workorder.entity.MaintWorkOrderAttachment;
import com.micro.platform.system.workorder.entity.MaintWorkOrderComment;
import com.micro.platform.system.workorder.entity.MaintWorkOrderEvent;
import com.micro.platform.system.workorder.service.MaintWorkOrderAttachmentService;
import com.micro.platform.system.workorder.service.MaintWorkOrderCommentService;
import com.micro.platform.system.workorder.service.MaintWorkOrderEventService;
import com.micro.platform.system.workorder.service.MaintWorkOrderService;
import com.micro.platform.system.workorder.service.WorkOrderAccess;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 工单详情、评论、附件。
 */
@Tag(name = "维修工单协作", description = "工单详情、评论、附件")
@RestController
@RequestMapping("/system/workorder")
public class MaintWorkOrderCollabController {

    private final MaintWorkOrderService workOrderService;
    private final MaintWorkOrderEventService eventService;
    private final MaintWorkOrderCommentService commentService;
    private final MaintWorkOrderAttachmentService attachmentService;
    private final WorkOrderAccess access;
    private final SysUserMapper userMapper;

    public MaintWorkOrderCollabController(MaintWorkOrderService workOrderService,
                                          MaintWorkOrderEventService eventService,
                                          MaintWorkOrderCommentService commentService,
                                          MaintWorkOrderAttachmentService attachmentService,
                                          WorkOrderAccess access,
                                          SysUserMapper userMapper) {
        this.workOrderService = workOrderService;
        this.eventService = eventService;
        this.commentService = commentService;
        this.attachmentService = attachmentService;
        this.access = access;
        this.userMapper = userMapper;
    }

    @Operation(summary = "工单详情")
    @SaCheckPermission("workorder:query")
    @GetMapping("/{id}/detail")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        MaintWorkOrder order = requireVisible(id);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("order", order);
        data.put("reporterName", userName(order.getReporterId()));
        data.put("assigneeName", userName(order.getAssigneeId()));
        data.put("events", eventsWithFallback(order));
        data.put("comments", commentService.listByWorkOrder(id));
        data.put("attachments", attachmentService.listByWorkOrder(id));
        data.put("canComment", access.hasPermission("workorder:comment"));
        data.put("canAttach", access.hasPermission("workorder:attach"));
        data.put("canAssign", access.hasPermission("workorder:assign"));
        data.put("canAccept", access.hasPermission("workorder:accept"));
        data.put("canStart", access.hasPermission("workorder:start"));
        data.put("canSubmit", access.hasPermission("workorder:submit"));
        data.put("canCancel", access.hasPermission("workorder:cancel"));
        return Result.success(data);
    }

    @Operation(summary = "添加工单评论")
    @SaCheckPermission("workorder:comment")
    @PostMapping("/{id}/comments")
    public Result<MaintWorkOrderComment> addComment(@PathVariable Long id,
                                                    @RequestBody Map<String, String> body) {
        requireVisible(id);
        return Result.success(commentService.add(id, body.get("content")));
    }

    @Operation(summary = "删除工单评论")
    @SaCheckPermission("workorder:comment")
    @DeleteMapping("/{id}/comments/{commentId}")
    public Result<Void> deleteComment(@PathVariable Long id, @PathVariable Long commentId) {
        requireVisible(id);
        MaintWorkOrderComment comment = commentService.getById(commentId);
        if (comment == null || !id.equals(comment.getWorkOrderId())) {
            throw new BusinessException(404, "评论不存在");
        }
        if (!access.isAdmin() && access.userId() != null && !access.userId().equals(comment.getUserId())) {
            throw new BusinessException(403, "只能删除自己的评论");
        }
        commentService.removeById(commentId);
        return Result.success();
    }

    @Operation(summary = "上传工单附件")
    @SaCheckPermission("workorder:attach")
    @PostMapping("/{id}/attachments")
    public Result<MaintWorkOrderAttachment> uploadAttachment(@PathVariable Long id,
                                                             @RequestParam("file") MultipartFile file) {
        requireVisible(id);
        return Result.success(attachmentService.upload(id, file));
    }

    @Operation(summary = "删除工单附件")
    @SaCheckPermission("workorder:attach")
    @DeleteMapping("/{id}/attachments/{attachmentId}")
    public Result<Void> deleteAttachment(@PathVariable Long id, @PathVariable Long attachmentId) {
        requireVisible(id);
        MaintWorkOrderAttachment attachment = attachmentService.getById(attachmentId);
        if (attachment == null || !id.equals(attachment.getWorkOrderId())) {
            throw new BusinessException(404, "附件不存在");
        }
        if (!access.isManager() && access.userId() != null
                && !access.userId().equals(attachment.getUploadUserId())) {
            throw new BusinessException(403, "只能删除自己的附件");
        }
        attachmentService.deleteAttachment(attachment);
        return Result.success();
    }

    @Operation(summary = "下载工单附件")
    @SaCheckPermission("workorder:query")
    @GetMapping("/{id}/attachments/{attachmentId}/download")
    public ResponseEntity<Resource> downloadAttachment(@PathVariable Long id,
                                                       @PathVariable Long attachmentId) {
        requireVisible(id);
        MaintWorkOrderAttachment attachment = attachmentService.getById(attachmentId);
        if (attachment == null || !id.equals(attachment.getWorkOrderId())) {
            throw new BusinessException(404, "附件不存在");
        }
        File file = attachmentService.resolveFile(attachment);
        Resource resource = new FileSystemResource(file);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(attachment.getOriginalName(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    private MaintWorkOrder requireVisible(Long id) {
        return workOrderService.getVisibleWorkOrder(id);
    }

    private String userName(Long userId) {
        if (userId == null) {
            return null;
        }
        SysUser user = userMapper.selectById(userId);
        return user == null ? null : (user.getNickname() != null ? user.getNickname() : user.getUsername());
    }

    private List<Map<String, Object>> eventsWithFallback(MaintWorkOrder order) {
        List<MaintWorkOrderEvent> events = eventService.listByWorkOrder(order.getWorkOrderId());
        List<Map<String, Object>> result = new ArrayList<>();
        if (events.isEmpty()) {
            Map<String, Object> created = new LinkedHashMap<>();
            created.put("eventType", "CREATE");
            created.put("fromStatus", null);
            created.put("toStatus", MaintWorkOrder.STATUS_PENDING_ASSIGN);
            created.put("operatorName", userName(order.getReporterId()));
            created.put("content", "报修");
            created.put("createTime", order.getReportTime() != null ? order.getReportTime() : order.getCreateTime());
            result.add(created);
            return result;
        }
        for (MaintWorkOrderEvent event : events) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("eventId", event.getEventId());
            item.put("eventType", event.getEventType());
            item.put("fromStatus", event.getFromStatus());
            item.put("toStatus", event.getToStatus());
            item.put("operatorName", event.getOperatorName());
            item.put("content", event.getContent());
            item.put("createTime", event.getCreateTime());
            result.add(item);
        }
        return result;
    }
}
