package com.micro.platform.system.config;

import org.junit.jupiter.api.Test;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CacheConfigContractTest {

    @Test
    void cachingIsEnabledAndAllConfiguredCachesAreRegistered() {
        assertTrue(CacheConfig.class.isAnnotationPresent(EnableCaching.class),
                "CacheConfig must enable Spring caching");
        CacheManager manager = new CacheConfig().caffeineCacheManager();
        Set<String> names = new HashSet<>(manager.getCacheNames());
        assertTrue(names.containsAll(Set.of(
                "onlineUsers", "processDefinitions", "formDefinitions", "dictData", "deptList")));
        for (String name : Set.of(
                "onlineUsers", "processDefinitions", "formDefinitions", "dictData", "deptList")) {
            assertNotNull(manager.getCache(name), "missing configured cache: " + name);
        }
    }
}
