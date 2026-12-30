package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.security.util.SecurityUtil;
import com.micro.platform.system.entity.SysTodo;
import com.micro.platform.system.entity.SysTaskAttachment;
import com.micro.platform.system.mapper.SysTaskAttachmentMapper;
import com.micro.platform.system.mapper.SysTodoMapper;
import com.micro.platform.system.service.SysTaskAttachmentService;
import com.micro.platform.system.utils.UploadFileUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * 任务附件服务实现
 */
@Service
public class SysTaskAttachmentServiceImpl implements SysTaskAttachmentService {

    private static final Logger log = LoggerFactory.getLogger(SysTaskAttachmentServiceImpl.class);

    @Value("${file.upload.path:./uploads}")
    private String uploadPath;

    private final SysTaskAttachmentMapper attachmentMapper;
    private final SysTodoMapper todoMapper;

    public SysTaskAttachmentServiceImpl(SysTaskAttachmentMapper attachmentMapper, SysTodoMapper todoMapper) {
        this.attachmentMapper = attachmentMapper;
        this.todoMapper = todoMapper;
    }

    @Override
    public List<SysTaskAttachment> getAttachmentsByTodoId(Long todoId) {
        ensureTodoAccess(todoId);
        return attachmentMapper.selectAttachmentsByTodoId(todoId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysTaskAttachment uploadAttachment(Long todoId, MultipartFile file) {
        ensureTodoAccess(todoId);
        try {
            // 创建上传目录（按日期分类）
            String dateDir = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
            Path uploadRoot = attachmentRoot();
            Path datePath = uploadRoot.resolve(dateDir);
            if (!Files.exists(datePath)) {
                Files.createDirectories(datePath);
            }

            // 生成唯一文件名
            String originalFileName = UploadFileUtils.cleanFileName(file.getOriginalFilename(), "attachment");
            String extension = UploadFileUtils.safeExtension(originalFileName);
            String fileName = UUID.randomUUID().toString().replace("-", "") + extension;

            // 保存文件
            Path filePath = UploadFileUtils.resolveWithin(uploadRoot, dateDir + "/" + fileName);
            file.transferTo(filePath);

            // 保存数据库记录
            SysTaskAttachment attachment = new SysTaskAttachment();
            attachment.setTodoId(todoId);
            attachment.setAttachmentName(originalFileName);
            attachment.setAttachmentPath(dateDir + "/" + fileName);
            attachment.setAttachmentType(file.getContentType());
            attachment.setFileSize(file.getSize());
            attachment.setUploadUserId(SecurityUtil.getUserId());
            attachment.setUploadUserName(SecurityUtil.getUsername());
            attachment.setDownloadCount(0);
            attachment.setCreateTime(java.time.LocalDateTime.now());
            attachment.setDeleted(0);

            attachmentMapper.insert(attachment);
            log.info("上传附件：{}, 大小：{} bytes", originalFileName, file.getSize());
            return attachment;
        } catch (IOException e) {
            log.error("上传附件失败", e);
            throw new BusinessException("上传附件失败：" + e.getMessage());
        }
    }

    @Override
    public byte[] downloadAttachment(Long attachmentId) {
        SysTaskAttachment attachment = attachmentMapper.selectById(attachmentId);
        if (attachment == null) {
            throw new BusinessException(404, "附件不存在");
        }
        ensureTodoAccess(attachment.getTodoId());

        try {
            Path filePath = resolveAttachmentPath(attachment.getAttachmentPath());
            byte[] content = Files.readAllBytes(filePath);

            // 增加下载次数
            attachment.setDownloadCount(attachment.getDownloadCount() + 1);
            attachmentMapper.updateById(attachment);

            return content;
        } catch (IOException e) {
            log.error("下载附件失败", e);
            throw new BusinessException("下载附件失败：" + e.getMessage());
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAttachment(Long attachmentId) {
        SysTaskAttachment attachment = attachmentMapper.selectById(attachmentId);
        if (attachment == null) {
            throw new BusinessException(404, "附件不存在");
        }
        ensureTodoAccess(attachment.getTodoId());

        // 删除文件
        try {
            Path filePath = resolveAttachmentPath(attachment.getAttachmentPath());
            if (Files.exists(filePath)) {
                Files.delete(filePath);
            }
        } catch (IOException e) {
            log.warn("删除物理文件失败：{}", attachment.getAttachmentPath(), e);
        }

        // 删除数据库记录
        attachmentMapper.deleteById(attachmentId);
        log.info("删除附件：{}", attachmentId);
    }

    @Override
    public int getAttachmentCount(Long todoId) {
        ensureTodoAccess(todoId);
        return attachmentMapper.selectCountByTodoId(todoId);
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
            throw new BusinessException(403, "无权访问该待办附件");
        }
    }

    private Path resolveAttachmentPath(String relativePath) {
        try {
            return UploadFileUtils.resolveWithin(attachmentRoot(), relativePath);
        } catch (IllegalArgumentException e) {
            throw new BusinessException(400, "非法附件路径");
        }
    }

    private Path attachmentRoot() {
        return Paths.get(uploadPath, "attachments").toAbsolutePath().normalize();
    }
}
