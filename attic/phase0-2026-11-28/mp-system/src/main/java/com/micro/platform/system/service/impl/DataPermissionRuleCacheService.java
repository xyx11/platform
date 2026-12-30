package com.micro.platform.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.mapper.SysDataPermissionRuleMapper;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 数据权限规则缓存服务
 */
@Service
public class DataPermissionRuleCacheService {

    private final SysDataPermissionRuleMapper ruleMapper;

    // 本地缓存实现（可替换为Redis等分布式缓存）
    private final Map<String, List<SysDataPermissionRule>> cache = new ConcurrentHashMap<>();

    public DataPermissionRuleCacheService(SysDataPermissionRuleMapper ruleMapper) {
        this.ruleMapper = ruleMapper;
    }

    /**
     * 获取角色的权限规则（带缓存）
     */
    @Cacheable(value = "dataPermissionRules", key = "#roleId")
    public List<SysDataPermissionRule> getRulesByRoleId(Long roleId) {
        LambdaQueryWrapper<SysDataPermissionRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysDataPermissionRule::getRoleId, roleId)
                .eq(SysDataPermissionRule::getStatus, 1);
        return ruleMapper.selectList(wrapper);
    }

    /**
     * 获取角色在指定表上的权限规则（带缓存）
     */
    @Cacheable(value = "dataPermissionRulesByTable", key = "#roleId + '_' + #tableName")
    public List<SysDataPermissionRule> getRulesByRoleIdAndTable(Long roleId, String tableName) {
        LambdaQueryWrapper<SysDataPermissionRule> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SysDataPermissionRule::getRoleId, roleId)
                .eq(SysDataPermissionRule::getTableName, tableName)
                .eq(SysDataPermissionRule::getStatus, 1);
        return ruleMapper.selectList(wrapper);
    }

    /**
     * 清除缓存
     */
    public void clearCache(Long roleId) {
        cache.remove("role_" + roleId);
        // 注意：这里需要根据实际的缓存key格式来实现
    }
}