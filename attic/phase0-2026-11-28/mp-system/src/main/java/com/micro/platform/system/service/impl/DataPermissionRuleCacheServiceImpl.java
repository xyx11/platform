package com.micro.platform.system.service.impl;

import com.micro.platform.common.cache.RedisCache;
import com.micro.platform.system.entity.SysDataPermissionRule;
import com.micro.platform.system.service.DataPermissionRuleCacheService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 数据权限规则缓存服务实现类
 */
@Service
public class DataPermissionRuleCacheServiceImpl implements DataPermissionRuleCacheService {

    @Autowired
    private RedisCache redisCache;

    private static final String RULES_CACHE_KEY_PREFIX = "data_permission:rules:";
    private static final long CACHE_TTL = 30; // 缓存30分钟

    @Override
    public List<SysDataPermissionRule> getRulesByRoleId(Long roleId) {
        String cacheKey = RULES_CACHE_KEY_PREFIX + "role:" + roleId;
        return redisCache.getCacheList(cacheKey, SysDataPermissionRule.class);
    }

    @Override
    public List<SysDataPermissionRule> getRulesByRoleIdAndTable(Long roleId, String tableName) {
        String cacheKey = RULES_CACHE_KEY_PREFIX + "role:" + roleId + ":table:" + tableName;
        return redisCache.getCacheList(cacheKey, SysDataPermissionRule.class);
    }

    @Override
    public void clearRulesByRoleId(Long roleId) {
        // 清除角色相关的所有缓存
        redisCache.deletePattern(RULES_CACHE_KEY_PREFIX + "role:" + roleId + ":*");
    }

    @Override
    public void clearAll() {
        redisCache.deletePattern(RULES_CACHE_KEY_PREFIX + "*");
    }

    @Override
    public void clearCache(Long roleId) {
        // 清除角色相关的所有缓存
        clearRulesByRoleId(roleId);
    }

    @Override
    public void cacheRulesByRoleId(Long roleId, List<SysDataPermissionRule> rules) {
        String cacheKey = RULES_CACHE_KEY_PREFIX + "role:" + roleId;
        redisCache.setCacheList(cacheKey, rules, CACHE_TTL, TimeUnit.MINUTES);
    }

    @Override
    public void cacheRulesByRoleIdAndTable(Long roleId, String tableName, List<SysDataPermissionRule> rules) {
        String cacheKey = RULES_CACHE_KEY_PREFIX + "role:" + roleId + ":table:" + tableName;
        redisCache.setCacheList(cacheKey, rules, CACHE_TTL, TimeUnit.MINUTES);
    }
}