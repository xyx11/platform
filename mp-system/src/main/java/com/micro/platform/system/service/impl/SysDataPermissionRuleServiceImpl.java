package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.common.core.util.SecurityUtil;
import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.mapper.SysDataPermissionRuleMapper;
import com.micro.platform.system.service.SysMenuService;
import com.micro.platform.system.service.SysRoleService;
import com.micro.platform.system.service.SysDataPermissionRuleService;
import net.sf.jsqlparser.JSQLParserException;
import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 数据权限规则服务实现类
 */
@Service
public class SysDataPermissionRuleServiceImpl extends ServiceImpl<SysDataPermissionRuleMapper, SysDataPermissionRule> implements SysDataPermissionRuleService {

    private static final Pattern TABLE_NAME = Pattern.compile("^[a-z_][a-z0-9_]*$");
    private static final int MAX_EXPRESSION_LENGTH = 2000;
    private static final int MAX_PAGE_SIZE = 100;

    private final SysRoleService roleService;
    private final SysMenuService menuService;

    public SysDataPermissionRuleServiceImpl(SysRoleService roleService, SysMenuService menuService) {
        this.roleService = roleService;
        this.menuService = menuService;
    }

    @Override
    public List<SysDataPermissionRule> getRulesByRoleAndMenu(Long roleId, Long menuId) {
        return this.baseMapper.selectByRoleAndMenu(roleId, menuId);
    }

    @Override
    public List<SysDataPermissionRule> getRulesByRoleId(Long roleId) {
        return this.baseMapper.selectByRoleId(roleId);
    }

    @Override
    public Page<SysDataPermissionRule> selectRulePage(Long roleId, Long menuId, String tableName,
                                                       Integer permissionType, Integer status,
                                                       Integer pageNum, Integer pageSize) {
        int pageNo = pageNum == null || pageNum < 1 ? 1 : pageNum;
        int size = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, MAX_PAGE_SIZE);
        LambdaQueryWrapper<SysDataPermissionRule> query = new LambdaQueryWrapper<>();
        if (roleId != null) {
            query.eq(SysDataPermissionRule::getRoleId, roleId);
        }
        if (menuId != null) {
            query.eq(SysDataPermissionRule::getMenuId, menuId);
        }
        if (StringUtils.hasText(tableName)) {
            query.eq(SysDataPermissionRule::getTableName, tableName.trim().toLowerCase(Locale.ROOT));
        }
        if (permissionType != null) {
            query.eq(SysDataPermissionRule::getPermissionType, permissionType);
        }
        if (status != null) {
            query.eq(SysDataPermissionRule::getStatus, status);
        }
        query.orderByDesc(SysDataPermissionRule::getId);
        return this.page(new Page<>(pageNo, size), query);
    }

    @Override
    @Transactional
    public Long createRule(SysDataPermissionRule rule) {
        validateRule(rule);
        SysDataPermissionRule saved = normalized(rule);
        saved.setId(null);
        saved.setCreateBy(SecurityUtil.getUserId());
        saved.setDeleted(0);
        if (!this.save(saved)) {
            throw new BusinessException(500, "数据权限规则保存失败");
        }
        return saved.getId();
    }

    @Override
    @Transactional
    public void updateRule(SysDataPermissionRule rule) {
        if (rule == null || rule.getId() == null || rule.getId() <= 0) {
            throw new BusinessException(400, "规则 ID 不能为空");
        }
        SysDataPermissionRule existing = this.getById(rule.getId());
        if (existing == null) {
            throw new BusinessException(404, "数据权限规则不存在");
        }
        validateRule(rule);
        SysDataPermissionRule changed = normalized(rule);
        changed.setId(existing.getId());
        changed.setCreateBy(existing.getCreateBy());
        changed.setCreateTime(existing.getCreateTime());
        changed.setDeleted(0);
        changed.setUpdateBy(SecurityUtil.getUserId());
        if (!this.updateById(changed)) {
            throw new BusinessException(500, "数据权限规则更新失败");
        }
    }

    @Override
    @Transactional
    public void deleteRule(Long ruleId) {
        if (ruleId == null || this.getById(ruleId) == null) {
            throw new BusinessException(404, "数据权限规则不存在");
        }
        if (!this.removeById(ruleId)) {
            throw new BusinessException(500, "数据权限规则删除失败");
        }
    }

    /**
     * 只接受已实际落地的行级权限。列级/字段级字段保留在表结构中，但执行链路
     * 尚未实现，不能通过管理接口把“看起来已配置”的规则写入生产数据。
     */
    private void validateRule(SysDataPermissionRule rule) {
        if (rule == null) {
            throw new BusinessException(400, "规则内容不能为空");
        }
        if (rule.getRoleId() == null || rule.getRoleId() <= 0 || roleService.getById(rule.getRoleId()) == null) {
            throw new BusinessException(400, "角色不存在");
        }
        if (rule.getMenuId() == null || rule.getMenuId() <= 0 || menuService.getById(rule.getMenuId()) == null) {
            throw new BusinessException(400, "菜单不存在");
        }
        if (!StringUtils.hasText(rule.getTableName())
                || !TABLE_NAME.matcher(rule.getTableName().trim().toLowerCase(Locale.ROOT)).matches()) {
            throw new BusinessException(400, "表名格式不合法");
        }
        if (rule.getTableName().trim().length() > 100) {
            throw new BusinessException(400, "表名长度不能超过 100 个字符");
        }
        Integer permissionType = rule.getPermissionType() == null ? 1 : rule.getPermissionType();
        if (permissionType != 1) {
            throw new BusinessException(400, "当前仅支持行级权限规则（permissionType=1）");
        }
        if (!StringUtils.hasText(rule.getRuleExpression())) {
            throw new BusinessException(400, "行级规则表达式不能为空");
        }
        String expression = rule.getRuleExpression().trim();
        if (expression.length() > MAX_EXPRESSION_LENGTH) {
            throw new BusinessException(400, "规则表达式长度不能超过 2000 个字符");
        }
        if (expression.contains(";") || expression.contains("--") || expression.contains("/*")) {
            throw new BusinessException(400, "规则表达式不能包含 SQL 注释或分隔符");
        }
        try {
            // 使用严格解析，必须在保存时拒绝只解析出前缀的残缺表达式。
            CCJSqlParserUtil.parseCondExpression(expression, false);
        } catch (JSQLParserException e) {
            throw new BusinessException(400, "规则表达式不是合法的 SQL 条件");
        }
        Integer status = rule.getStatus() == null ? 1 : rule.getStatus();
        if (status != 0 && status != 1) {
            throw new BusinessException(400, "状态只能是 0 或 1");
        }
        if (rule.getRemark() != null && rule.getRemark().length() > 500) {
            throw new BusinessException(400, "备注长度不能超过 500 个字符");
        }
    }

    private SysDataPermissionRule normalized(SysDataPermissionRule rule) {
        SysDataPermissionRule saved = new SysDataPermissionRule();
        saved.setRoleId(rule.getRoleId());
        saved.setMenuId(rule.getMenuId());
        saved.setTableName(rule.getTableName().trim().toLowerCase(Locale.ROOT));
        saved.setPermissionType(1);
        saved.setRuleExpression(rule.getRuleExpression().trim());
        // 列级/字段级过滤尚未执行：不接受这些字段，避免产生永不生效的假配置。
        saved.setAllowedColumns(null);
        saved.setDeniedColumns(null);
        saved.setDataFilter(null);
        saved.setStatus(rule.getStatus() == null ? 1 : rule.getStatus());
        saved.setRemark(rule.getRemark());
        return saved;
    }
}
