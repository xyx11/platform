package com.micro.platform.system.workorder.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.system.entity.SysFile;
import com.micro.platform.system.service.SysFileService;
import com.micro.platform.system.workorder.entity.MaintWorkOrderAttachment;
import com.micro.platform.system.workorder.mapper.MaintWorkOrderAttachmentMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.List;

@Service
public class MaintWorkOrderAttachmentService
        extends ServiceImpl<MaintWorkOrderAttachmentMapper, MaintWorkOrderAttachment> {

    private static final long MAX_SIZE = 10 * 1024 * 1024L;

    private final WorkOrderAccess access;
    private final SysFileService sysFileService;

    @Value("${file.upload.path:./uploads}")
    private String uploadPath;

    public MaintWorkOrderAttachmentService(WorkOrderAccess access, SysFileService sysFileService) {
        this.access = access;
        this.sysFileService = sysFileService;
    }

    public List<MaintWorkOrderAttachment> listByWorkOrder(Long workOrderId) {
        return list(new LambdaQueryWrapper<MaintWorkOrderAttachment>()
                .eq(MaintWorkOrderAttachment::getWorkOrderId, workOrderId)
                .orderByAsc(MaintWorkOrderAttachment::getCreateTime));
    }

    public MaintWorkOrderAttachment upload(Long workOrderId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("上传文件不能为空");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException("附件不能超过 10MB");
        }
        String contentType = file.getContentType();
        if (StringUtils.hasText(contentType)
                && !contentType.startsWith("image/")
                && !"application/pdf".equalsIgnoreCase(contentType)) {
            throw new BusinessException("仅支持图片或 PDF 附件");
        }

        SysFile sysFile;
        try {
            sysFile = sysFileService.uploadFile(file);
        } catch (Exception e) {
            throw new BusinessException("附件保存失败：" + e.getMessage());
        }

        MaintWorkOrderAttachment attachment = new MaintWorkOrderAttachment();
        attachment.setWorkOrderId(workOrderId);
        attachment.setFileId(sysFile.getFileId());
        attachment.setOriginalName(sysFile.getOriginalName());
        attachment.setFileName(sysFile.getFileName());
        attachment.setFileSize(sysFile.getFileSize());
        attachment.setFileType(sysFile.getFileType());
        attachment.setUploadUserId(access.userId());
        attachment.setUploadUserName(access.currentUserName());
        attachment.setCreateTime(sysFile.getCreateTime());
        attachment.setDeleted(0);
        save(attachment);
        return attachment;
    }

    public File resolveFile(MaintWorkOrderAttachment attachment) {
        SysFile sysFile = sysFileService.getById(attachment.getFileId());
        if (sysFile == null || !StringUtils.hasText(sysFile.getFileName())) {
            throw new BusinessException(404, "附件文件不存在");
        }
        File root = new File(uploadPath).getAbsoluteFile();
        File file = new File(root, sysFile.getFileName()).getAbsoluteFile();
        if (!file.toPath().normalize().startsWith(root.toPath().normalize()) || !file.isFile()) {
            throw new BusinessException(404, "附件文件不存在");
        }
        return file;
    }

    public void deleteAttachment(MaintWorkOrderAttachment attachment) {
        if (attachment.getFileId() != null) {
            sysFileService.removeFile(attachment.getFileId());
        }
        removeById(attachment.getAttachmentId());
    }
}
