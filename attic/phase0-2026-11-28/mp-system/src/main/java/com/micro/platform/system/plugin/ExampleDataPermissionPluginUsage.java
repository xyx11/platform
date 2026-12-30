package com.micro.platform.system.plugin;

import com.micro.platform.system.entity.SysDataPermissionRule;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * 数据权限插件使用示例
 * 展示如何在实际业务中使用数据权限插件功能
 */
@Service
public class ExampleDataPermissionPluginUsage {

    @Autowired
    private DataPermissionRulePlugin dataPermissionPlugin;

    @Autowired
    private DataPermissionTestUtil testUtil;

    /**
     * 示例：根据用户权限获取数据
     */
    public void fetchDataByUserPermission(Long userId, Long roleId, String tableName) {
        // 获取用户的权限规则
        List<SysDataPermissionRule> rules = dataPermissionPlugin.getRulesByRoleId(roleId);

        // 构建上下文变量
        Map<String, Object> context = testUtil.buildTestContext(userId, new Long[]{roleId}, 1L);

        // 测试规则表达式
        for (SysDataPermissionRule rule : rules) {
            boolean result = testUtil.testRule(rule, context);
            System.out.println("规则 " + rule.getId() + " 测试结果: " + result);
        }
    }

    /**
     * 示例：保存新的权限规则
     */
    public void saveNewPermissionRule(SysDataPermissionRule rule) {
        boolean success = dataPermissionPlugin.saveRule(rule);
        if (success) {
            System.out.println("权限规则保存成功");
        } else {
            System.out.println("权限规则保存失败");
        }
    }
}