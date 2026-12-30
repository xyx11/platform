package com.micro.platform.system;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;
import com.micro.platform.common.redis.config.RedisAutoConfiguration;
import com.micro.platform.system.entity.SysConfig;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RedisSerializationSecurityTest {

    @Test
    void rejectsArbitraryPolymorphicTypes() {
        ObjectMapper mapper = new RedisAutoConfiguration().redisObjectMapper();
        assertThrows(InvalidTypeIdException.class,
                () -> mapper.readValue("{\"@class\":\"java.io.File\",\"path\":\"/tmp/x\"}", Object.class));
        assertThrows(InvalidTypeIdException.class,
                () -> mapper.readValue("{\"@class\":\"org.springframework.context.support.ClassPathXmlApplicationContext\"}",
                        Object.class));
    }

    @Test
    void stillRoundTripsCacheValues() throws Exception {
        ObjectMapper mapper = new RedisAutoConfiguration().redisObjectMapper();

        Map<String, Object> source = new LinkedHashMap<>();
        source.put("userId", 7L);
        source.put("name", "demo");
        Object mapBack = mapper.readValue(mapper.writeValueAsString(source), Object.class);
        assertInstanceOf(Map.class, mapBack);
        assertEquals(7L, ((Map<?, ?>) mapBack).get("userId"));

        List<String> sourceList = new ArrayList<>(List.of("a", "b"));
        Object listBack = mapper.readValue(mapper.writeValueAsString(sourceList), Object.class);
        assertInstanceOf(List.class, listBack);
        assertEquals(List.of("a", "b"), listBack);

        SysConfig config = new SysConfig();
        config.setConfigKey("cache.smoke");
        config.setConfigValue("ok");
        Object configBack = mapper.readValue(mapper.writeValueAsString(config), Object.class);
        assertInstanceOf(SysConfig.class, configBack);
        assertEquals("cache.smoke", ((SysConfig) configBack).getConfigKey());
    }
}
