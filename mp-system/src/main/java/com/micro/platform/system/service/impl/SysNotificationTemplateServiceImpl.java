package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.service.impl.ServiceImplX;
import com.micro.platform.common.security.util.SecurityUtil;
import com.micro.platform.system.entity.SysNotificationTemplate;
import com.micro.platform.system.mapper.SysNotificationTemplateMapper;
import com.micro.platform.system.service.SysNotificationTemplateService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class SysNotificationTemplateServiceImpl
        extends ServiceImplX<SysNotificationTemplateMapper, SysNotificationTemplate>
        implements SysNotificationTemplateService {

    private static final Pattern CODE_PATTERN = Pattern.compile("[A-Z][A-Z0-9_]{1,63}");
    private static final Set<String> BUILTIN_CODES = Set.of(
            "WORKORDER_ASSIGN", "WORKORDER_SUBMIT", "WORKORDER_ACCEPT");
    private static final Set<String> CHANNELS = Set.of("INAPP", "EMAIL");

    @Override
    public Page<SysNotificationTemplate> selectTemplatePage(SysNotificationTemplate query,
                                                             Integer pageNum, Integer pageSize) {
        LambdaQueryWrapper<SysNotificationTemplate> wrapper = new LambdaQueryWrapper<>();
        if (query != null) {
            wrapper.like(StringUtils.hasText(query.getTemplateCode()),
                            SysNotificationTemplate::getTemplateCode, query.getTemplateCode())
                    .like(StringUtils.hasText(query.getTemplateName()),
                            SysNotificationTemplate::getTemplateName, query.getTemplateName())
                    .eq(query.getEnabled() != null, SysNotificationTemplate::getEnabled, query.getEnabled())
                    .like(StringUtils.hasText(query.getChannels()),
                            SysNotificationTemplate::getChannels, query.getChannels());
        }
        wrapper.orderByDesc(SysNotificationTemplate::getUpdateTime)
                .orderByDesc(SysNotificationTemplate::getTemplateId);
        return baseMapper.selectPage(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public SysNotificationTemplate findEnabled(String templateCode) {
        if (!StringUtils.hasText(templateCode)) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<SysNotificationTemplate>()
                .eq(SysNotificationTemplate::getTemplateCode, templateCode)
                .eq(SysNotificationTemplate::getEnabled, 1)
                .last("LIMIT 1"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysNotificationTemplate createTemplate(SysNotificationTemplate template) {
        validate(template, true);
        SysNotificationTemplate entity = new SysNotificationTemplate();
        copyEditable(template, entity);
        entity.setTemplateId(null);
        entity.setDeleted(0);
        entity.setCreateBy(SecurityUtil.getUserId());
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateBy(SecurityUtil.getUserId());
        entity.setUpdateTime(LocalDateTime.now());
        save(entity);
        return entity;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SysNotificationTemplate updateTemplate(SysNotificationTemplate template) {
        if (template == null || template.getTemplateId() == null) {
            throw new BusinessException(400, "模板 ID 不能为空");
        }
        SysNotificationTemplate existing = getById(template.getTemplateId());
        if (existing == null) {
            throw new BusinessException(404, "模板不存在");
        }
        if (!StringUtils.hasText(template.getTemplateCode())) {
            template.setTemplateCode(existing.getTemplateCode());
        } else {
            template.setTemplateCode(normalizeCode(template.getTemplateCode()));
        }
        if (!template.getTemplateCode().equals(existing.getTemplateCode())
                && BUILTIN_CODES.contains(existing.getTemplateCode())) {
            throw new BusinessException(400, "内置模板编码不允许修改");
        }
        validate(template, false);
        copyEditable(template, existing);
        existing.setUpdateBy(SecurityUtil.getUserId());
        existing.setUpdateTime(LocalDateTime.now());
        updateById(existing);
        return existing;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTemplate(Long templateId) {
        SysNotificationTemplate existing = getById(templateId);
        if (existing == null) {
            throw new BusinessException(404, "模板不存在");
        }
        if (BUILTIN_CODES.contains(existing.getTemplateCode())) {
            throw new BusinessException(400, "内置模板不允许删除，可停用后使用兜底文案");
        }
        removeById(templateId);
    }

    private void validate(SysNotificationTemplate template, boolean create) {
        if (template == null) {
            throw new BusinessException(400, "模板不能为空");
        }
        String code = normalizeCode(template.getTemplateCode());
        if (create || StringUtils.hasText(code)) {
            if (!StringUtils.hasText(code) || !CODE_PATTERN.matcher(code).matches()) {
                throw new BusinessException(400, "模板编码只能包含大写字母、数字和下划线，且以字母开头");
            }
        }
        if (!StringUtils.hasText(template.getTemplateName())) {
            throw new BusinessException(400, "模板名称不能为空");
        }
        if (!StringUtils.hasText(template.getTitleTemplate())
                || template.getTitleTemplate().length() > 255) {
            throw new BusinessException(400, "标题模板不能为空且不能超过 255 字符");
        }
        if (!StringUtils.hasText(template.getContentTemplate())) {
            throw new BusinessException(400, "内容模板不能为空");
        }
        String channels = normalizeChannels(template.getChannels());
        if (channels.isEmpty()) {
            throw new BusinessException(400, "至少选择一个发送渠道");
        }
        boolean duplicate = count(new LambdaQueryWrapper<SysNotificationTemplate>()
                .eq(SysNotificationTemplate::getTemplateCode, code)
                .ne(template.getTemplateId() != null, SysNotificationTemplate::getTemplateId,
                        template.getTemplateId())) > 0;
        if (duplicate) {
            throw new BusinessException(400, "模板编码已存在");
        }
    }

    private void copyEditable(SysNotificationTemplate source, SysNotificationTemplate target) {
        target.setTemplateCode(normalizeCode(source.getTemplateCode()));
        target.setTemplateName(source.getTemplateName().trim());
        target.setTitleTemplate(source.getTitleTemplate().trim());
        target.setContentTemplate(source.getContentTemplate());
        target.setChannels(normalizeChannels(source.getChannels()));
        target.setEnabled(source.getEnabled() == null ? 1 : (source.getEnabled() == 0 ? 0 : 1));
        target.setRemark(source.getRemark());
    }

    private String normalizeCode(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }

    private String normalizeChannels(String channels) {
        if (!StringUtils.hasText(channels)) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (String item : channels.split(",")) {
            String channel = item.trim().toUpperCase(Locale.ROOT);
            if (channel.isEmpty()) {
                continue;
            }
            if (!CHANNELS.contains(channel)) {
                throw new BusinessException(400, "不支持的渠道：" + channel);
            }
            if (result.indexOf(channel) < 0) {
                if (result.length() > 0) {
                    result.append(',');
                }
                result.append(channel);
            }
        }
        return result.toString();
    }
}
