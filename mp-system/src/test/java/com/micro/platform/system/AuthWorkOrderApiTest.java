package com.micro.platform.system;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.dao.SaTokenDao;
import cn.dev33.satoken.dao.SaTokenDaoRedisJackson;
import com.alibaba.excel.EasyExcel;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.micro.platform.common.core.entity.LoginUser;
import com.micro.platform.system.mapper.SysMenuMapper;
import com.micro.platform.system.service.WorkflowFormService;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.flowable.engine.RepositoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.repository.Deployment;
import org.flowable.engine.repository.ProcessDefinition;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full HTTP path on MySQL 8 + Redis: captcha -> login -> RBAC -> work order -> refresh.
 *
 * <p>Requires Docker; skipped automatically when Docker is unavailable.</p>
 */
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
@AutoConfigureMockMvc
class AuthWorkOrderApiTest {

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("micro_platform")
            .withUsername("root")
            .withPassword("test");

    @Container
    static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:latest"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void props(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.dynamic.datasource.master.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.dynamic.datasource.master.username", MYSQL::getUsername);
        registry.add("spring.datasource.dynamic.datasource.master.password", MYSQL::getPassword);
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
        registry.add("flowable.async-executor-activate", () -> false);
        registry.add("file.upload.path", () -> System.getProperty("java.io.tmpdir") + "/micro-platform-test-uploads");
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CacheManager cacheManager;

    @Autowired
    private SysMenuMapper sysMenuMapper;

    @Autowired
    private WorkflowFormService workflowFormService;

    @Autowired
    private SqlSessionFactory sqlSessionFactory;

    @Autowired
    private SaTokenDao saTokenDao;

    @Test
    void anonymousRequestReturns401() throws Exception {
        mockMvc.perform(get("/system/user/list"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void launchProcessByIdEndpointStartsWorkflow() throws Exception {
        String bpmn = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             targetNamespace="http://flowable.org/test">
                  <process id="autoLaunchSmoke" name="autoLaunchSmoke" isExecutable="true">
                    <startEvent id="start"/>
                    <sequenceFlow id="flow1" sourceRef="start" targetRef="end"/>
                    <endEvent id="end"/>
                  </process>
                </definitions>
                """;
        Deployment deployment = repositoryService.createDeployment()
                .addString("auto-launch-smoke.bpmn20.xml", bpmn)
                .deploy();
        try {
            ProcessDefinition definition = repositoryService.createProcessDefinitionQuery()
                    .deploymentId(deployment.getId()).singleResult();
            assertTrue(definition != null);
            String token = login().path("accessToken").asText();
            MvcResult started = mockMvc.perform(post("/system/workflow/instance/start")
                            .param("processDefinitionId", definition.getId())
                            .param("businessKey", "auto-launch-1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"launch\"}")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode body = objectMapper.readTree(started.getResponse().getContentAsByteArray());
            assertEquals(200, body.path("code").asInt());
            assertFalse(body.path("data").path("processInstanceId").asText().isBlank());
            assertEquals("auto-launch-1", body.path("data").path("businessKey").asText());
        } finally {
            repositoryService.deleteDeployment(deployment.getId(), true);
        }
    }

    @Test
    void formDefinitionListAndExportUseArrayContract() throws Exception {
        jdbcTemplate.update("DELETE FROM form_definition WHERE id = 990002");
        jdbcTemplate.update("INSERT INTO form_definition " +
                "(id, form_name, form_code, form_type, content, form_schema, status, del_flag, create_time) " +
                "VALUES (990002, 'Export Smoke', 'export_smoke', 1, '{}', '{}', 1, 0, NOW())");
        String token = login().path("accessToken").asText();
        try {
            MvcResult list = mockMvc.perform(get("/system/form-definition/list")
                            .param("formCode", "export_smoke")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode body = objectMapper.readTree(list.getResponse().getContentAsByteArray());
            assertEquals(200, body.path("code").asInt());
            assertTrue(body.path("data").isArray());
            assertTrue(body.path("data").size() >= 1);
            assertEquals("Export Smoke", body.path("data").get(0).path("formName").asText());

            MvcResult exported = mockMvc.perform(get("/system/form-definition/export")
                            .param("formCode", "export_smoke")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn();
            byte[] bytes = exported.getResponse().getContentAsByteArray();
            assertTrue(bytes.length > 2 && bytes[0] == 0x50 && bytes[1] == 0x4B);
        } finally {
            jdbcTemplate.update("DELETE FROM form_definition WHERE id = 990002");
        }
    }

    @Test
    void formDefinitionCreateAssignsIdAndSchemaIsRenderable() throws Exception {
        jdbcTemplate.update("DELETE FROM form_definition WHERE form_code = 'create_smoke'");
        var schema = objectMapper.createObjectNode();
        schema.put("type", "object");
        var field = schema.putArray("fields").addObject();
        field.put("name", "title").put("label", "标题").put("type", "input").put("required", true);
        var body = objectMapper.createObjectNode()
                .put("formName", "Create Smoke")
                .put("formCode", "create_smoke")
                .put("formType", 1)
                .put("status", 1)
                .put("formSchema", objectMapper.writeValueAsString(schema));
        String token = login().path("accessToken").asText();
        try {
            MvcResult created = mockMvc.perform(post("/system/form-definition")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body.toString()))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(200, objectMapper.readTree(created.getResponse().getContentAsByteArray())
                    .path("code").asInt());
            Long id = jdbcTemplate.queryForObject(
                    "SELECT id FROM form_definition WHERE form_code = 'create_smoke'", Long.class);
            assertTrue(id != null && id > 0);

            MvcResult fields = mockMvc.perform(get("/system/form-render/create_smoke/fields")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode fieldsBody = objectMapper.readTree(fields.getResponse().getContentAsByteArray());
            assertEquals(200, fieldsBody.path("code").asInt());
            assertEquals("title", fieldsBody.path("data").path("fields").get(0).path("name").asText());
        } finally {
            jdbcTemplate.update("DELETE FROM form_definition WHERE form_code = 'create_smoke'");
        }
    }

    @Test
    void deptCacheIsEnabledScopedByFilterAndEvictedOnWrite() throws Exception {
        String token = login().path("accessToken").asText();
        long suffix = System.nanoTime() % 1000000;
        String nameA = "缓存隔离甲" + suffix;
        String nameA2 = "缓存隔离甲改" + suffix;
        String nameB = "缓存隔离乙" + suffix;
        Long idA = null;
        Long idB = null;
        try {
            assertEquals(200, addDept(token, nameA));
            assertEquals(200, addDept(token, nameB));
            idA = jdbcTemplate.queryForObject(
                    "SELECT dept_id FROM sys_dept WHERE dept_name = ? AND deleted = 0", Long.class, nameA);
            idB = jdbcTemplate.queryForObject(
                    "SELECT dept_id FROM sys_dept WHERE dept_name = ? AND deleted = 0", Long.class, nameB);

            JsonNode listA = deptList(token, nameA);
            assertEquals(1, listA.size());
            assertEquals(nameA, listA.get(0).path("deptName").asText());
            JsonNode listB = deptList(token, nameB);
            assertEquals(1, listB.size());
            assertEquals(nameB, listB.get(0).path("deptName").asText());

            Cache deptCache = cacheManager.getCache("deptList");
            assertNotNull(deptCache, "deptList cachemanager must be configured");
            assertNotNull(deptCache.get("list:" + nameA + ":all"), "dept list result should be cached");
            assertNotNull(deptCache.get("list:" + nameB + ":all"), "different filter must use a separate cache key");

            var update = objectMapper.createObjectNode()
                    .put("deptId", idA).put("parentId", 0).put("deptName", nameA2)
                    .put("sort", 1).put("status", 1);
            mockMvc.perform(put("/system/dept")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(update.toString()))
                    .andExpect(status().isOk());
            assertEquals(0, deptList(token, nameA).size());
            assertEquals(1, deptList(token, nameA2).size());

            mockMvc.perform(delete("/system/dept/" + idA)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
            assertEquals(0, deptList(token, nameA2).size());
        } finally {
            if (idA != null) jdbcTemplate.update("DELETE FROM sys_dept WHERE dept_id = ?", idA);
            if (idB != null) jdbcTemplate.update("DELETE FROM sys_dept WHERE dept_id = ?", idB);
            Cache deptCache = cacheManager.getCache("deptList");
            if (deptCache != null) deptCache.clear();
        }
    }

    @Test
    void processDefinitionCacheRefreshesOnSuspendAndActivate() throws Exception {
        String processId = "cacheSuspendSmoke" + System.nanoTime() % 100000;
        String bpmn = """
                <?xml version="1.0" encoding="UTF-8"?>
                <definitions xmlns="http://www.omg.org/spec/BPMN/20100524/MODEL"
                             targetNamespace="http://flowable.org/test">
                  <process id="%s" name="%s" isExecutable="true">
                    <startEvent id="start"/>
                    <sequenceFlow id="flow1" sourceRef="start" targetRef="end"/>
                    <endEvent id="end"/>
                  </process>
                </definitions>
                """.formatted(processId, processId);
        Deployment deployment = repositoryService.createDeployment()
                .addString("cache-suspend-smoke.bpmn20.xml", bpmn)
                .deploy();
        try {
            ProcessDefinition definition = repositoryService.createProcessDefinitionQuery()
                    .deploymentId(deployment.getId()).singleResult();
            assertNotNull(definition);
            Cache cache = cacheManager.getCache("processDefinitions");
            assertNotNull(cache);
            cache.clear();

            String token = login().path("accessToken").asText();
            assertFalse(cachedDefinition(token, definition.getId()).path("suspended").asBoolean());
            mockMvc.perform(post("/system/workflow/definition/suspend/" + definition.getId())
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
            assertTrue(cachedDefinition(token, definition.getId()).path("suspended").asBoolean());
            mockMvc.perform(post("/system/workflow/definition/activate/" + definition.getId())
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk());
            assertFalse(cachedDefinition(token, definition.getId()).path("suspended").asBoolean());
        } finally {
            repositoryService.deleteDeployment(deployment.getId(), true);
            Cache cache = cacheManager.getCache("processDefinitions");
            if (cache != null) cache.clear();
        }
    }

    @Test
    void auditLogEndpointsWorkAfterV17AndMissingParamIs400() throws Exception {
        String token = login().path("accessToken").asText();
        MvcResult list = mockMvc.perform(get("/system/audit-log/list")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, objectMapper.readTree(list.getResponse().getContentAsByteArray())
                .path("code").asInt());
        MvcResult stats = mockMvc.perform(get("/system/audit-log/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, objectMapper.readTree(stats.getResponse().getContentAsByteArray())
                .path("code").asInt());

        MvcResult missing = mockMvc.perform(get("/system/todo/comment/list")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode missingBody = objectMapper.readTree(missing.getResponse().getContentAsByteArray());
        assertEquals(400, missingBody.path("code").asInt());
        assertTrue(missingBody.path("message").asText().contains("todoId"));
    }

    @Test
    void malformedWorkflowDateParamsReturnBusiness400InsteadOf500() throws Exception {
        String token = login().path("accessToken").asText();
        for (String path : new String[]{
                "/system/workflow/stats/trend",
                "/system/workflow/stats/completion",
                "/system/workflow/task/todo",
                "/system/workflow/task/done"}) {
            String param = path.startsWith("/system/workflow/stats/") ? "startDate" : "startTime";
            MvcResult result = mockMvc.perform(get(path)
                            .param(param, "not-a-date")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
            assertEquals(400, body.path("code").asInt(), path);
            assertTrue(body.path("message").asText().contains("yyyy-MM-dd"), path);
        }

        MvcResult validRange = mockMvc.perform(get("/system/workflow/stats/trend")
                        .param("startDate", "2026-12-25")
                        .param("endDate", "2026-12-26")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode range = objectMapper.readTree(validRange.getResponse().getContentAsByteArray());
        assertEquals(200, range.path("code").asInt());
        assertEquals(2, range.path("data").size());
    }

    @Test
    void workflowFormBindingQueriesAvoidAmbiguityAndUseDefinitionSchema() throws Exception {
        String token = login().path("accessToken").asText();
        long suffix = System.nanoTime() % 1000000;
        String processKey = "wfBindSmoke" + suffix;
        String taskKey = "wfTaskSmoke" + suffix;
        String formCode = "wf_bind_form_" + suffix;
        String schema = "{\"type\":\"object\",\"fields\":[{\"name\":\"title\"}]}";
        long formId = 900000000000000000L + suffix;
        try {
            jdbcTemplate.update("INSERT INTO form_definition "
                            + "(id, form_name, form_code, form_type, form_schema, status) VALUES (?, ?, ?, ?, ?, ?)",
                    formId, "WF Binding Form", formCode, 1, schema, 1);
            jdbcTemplate.update("INSERT INTO workflow_form_binding "
                            + "(process_definition_key, process_definition_name, task_definition_key, task_name, "
                            + "form_key, form_name, form_type, status, form_schema, del_flag) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, 0)",
                    processKey, "WF Binding Process", null, "启动任务", formCode, "WF Binding Form", 1, "BINDING_FALLBACK");
            jdbcTemplate.update("INSERT INTO workflow_form_binding "
                            + "(process_definition_key, process_definition_name, task_definition_key, task_name, "
                            + "form_key, form_name, form_type, status, form_schema, del_flag) "
                            + "VALUES (?, ?, ?, ?, ?, ?, ?, 1, ?, 0)",
                    processKey, "WF Binding Process", taskKey, "办理任务", formCode, "WF Binding Form", 2, "BINDING_FALLBACK");

            MvcResult start = mockMvc.perform(get("/system/workflow-form/start/" + processKey)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk()).andReturn();
            JsonNode startBody = objectMapper.readTree(start.getResponse().getContentAsByteArray());
            assertEquals(200, startBody.path("code").asInt());
            assertEquals(schema, startBody.path("data").path("formContent").asText());

            MvcResult task = mockMvc.perform(get("/system/workflow-form/task/" + taskKey)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk()).andReturn();
            JsonNode taskBody = objectMapper.readTree(task.getResponse().getContentAsByteArray());
            assertEquals(200, taskBody.path("code").asInt());
            assertEquals(schema, taskBody.path("data").path("formContent").asText());

            MvcResult process = mockMvc.perform(get("/system/workflow-form/process/" + processKey)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk()).andReturn();
            JsonNode processBody = objectMapper.readTree(process.getResponse().getContentAsByteArray());
            assertEquals(200, processBody.path("code").asInt());
            assertEquals(2, processBody.path("data").size());
            for (JsonNode binding : processBody.path("data")) {
                assertEquals(schema, binding.path("formSchema").asText());
            }

            MvcResult workflowStart = mockMvc.perform(get("/system/workflow/form/start/" + processKey)
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk()).andReturn();
            JsonNode workflowStartBody = objectMapper.readTree(workflowStart.getResponse().getContentAsByteArray());
            assertEquals(200, workflowStartBody.path("code").asInt());
            assertEquals(schema, workflowStartBody.path("data").path("formContent").asText());

            var direct = workflowFormService.getFormBindings(processKey, taskKey);
            assertEquals(1, direct.size());
            assertEquals(schema, direct.get(0).getFormSchema());
        } finally {
            jdbcTemplate.update("DELETE FROM workflow_form_binding WHERE process_definition_key = ?", processKey);
            jdbcTemplate.update("DELETE FROM form_definition WHERE id = ?", formId);
        }
    }

    @Test
    void menuMapperStatementsAreBound() {
        assertNotNull(sysMenuMapper.selectMenuTree());
        assertNotNull(sysMenuMapper.selectMenusByUserId(999999999L));
        assertNotNull(sysMenuMapper.selectMenusByRoleId(999999999L));
    }

    @Test
    void everyMapperMethodHasABoundStatement() throws Exception {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(Mapper.class));
        for (var bean : scanner.findCandidateComponents("com.micro.platform.system.mapper")) {
            Class<?> mapper = Class.forName(bean.getBeanClassName());
            for (var method : mapper.getDeclaredMethods()) {
                if (method.isDefault() || method.isSynthetic() || method.isBridge()
                        || Modifier.isStatic(method.getModifiers())) {
                    continue;
                }
                String statement = mapper.getName() + "." + method.getName();
                assertTrue(sqlSessionFactory.getConfiguration().hasStatement(statement),
                        () -> "Mapper method has no SQL statement: " + statement);
            }
        }
    }

    @Test
    void saTokenRedisMapperRejectsArbitraryTypesButRoundTripsObjectValues() throws Exception {
        assertTrue(saTokenDao instanceof SaTokenDaoRedisJackson);
        ObjectMapper mapper = ((SaTokenDaoRedisJackson) saTokenDao).objectMapper;
        assertThrows(InvalidTypeIdException.class,
                () -> mapper.readValue("{\"@class\":\"java.io.File\",\"path\":\"/tmp/x\"}", Object.class));

        String key = "test:satoken:security:" + System.nanoTime();
        var value = new java.util.LinkedHashMap<String, Object>();
        value.put("userId", 1L);
        value.put("authSource", "local");
        try {
            saTokenDao.setObject(key, value, 60);
            Object loaded = saTokenDao.getObject(key);
            assertTrue(loaded instanceof java.util.Map<?, ?>);
            assertEquals("local", ((java.util.Map<?, ?>) loaded).get("authSource"));
        } finally {
            saTokenDao.deleteObject(key);
        }
    }

    @Test
    void missingWorkflowInstanceAndAttachmentReturn404Not500() throws Exception {
        String token = login().path("accessToken").asText();
        MvcResult variables = mockMvc.perform(get("/system/workflow/variables/no-such-process-instance")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode variablesBody = objectMapper.readTree(variables.getResponse().getContentAsByteArray());
        assertEquals(404, variablesBody.path("code").asInt());
        assertTrue(variablesBody.path("message").asText().contains("流程实例不存在"));

        MvcResult attachment = mockMvc.perform(get("/system/todo/attachment/download/999999999")
                        .header("Authorization", "Bearer " + token))
                .andReturn();
        assertEquals(404, attachment.getResponse().getStatus());
        assertTrue(attachment.getResponse().getContentAsString().contains("附件不存在"));
    }

    @Test
    void auditedMissingResourcesReturnBusiness404() throws Exception {
        String token = login().path("accessToken").asText();
        String[][] cases = {
                {"/system/workorder/999999999/detail", "工单不存在"},
                {"/system/workorder/999999999/attachments/999999999/download", "工单不存在"},
                {"/system/workflow/task/999999999", "任务不存在"},
                {"/system/workflow/instance/999999999", "流程实例不存在"},
                {"/system/form-render/no-such-form", "表单不存在"},
                {"/system/form-render/no-such-form/schema", "表单不存在"},
                {"/system/form-render/no-such-form/fields", "表单不存在"},
                {"/monitor/online/no-such-token", "在线会话不存在"},
                {"/system/user/detail/999999999", "用户不存在"},
                {"/system/user/roles/999999999", "用户不存在"},
                {"/system/workflow/definition/bpmn/no-such-definition", "流程定义不存在"}
        };
        for (String[] item : cases) {
            MvcResult result = mockMvc.perform(get(item[0])
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
            assertEquals(404, body.path("code").asInt(), item[0]);
            assertTrue(body.path("message").asText().contains(item[1]), item[0]);
        }

        MvcResult stats = mockMvc.perform(get("/system/user/stats")
                        .param("userId", "999999999")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode statsBody = objectMapper.readTree(stats.getResponse().getContentAsByteArray());
        assertEquals(404, statsBody.path("code").asInt());
        assertTrue(statsBody.path("message").asText().contains("用户不存在"));
    }

    private JsonNode cachedDefinition(String token, String definitionId) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/workflow/definition/list")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        for (JsonNode record : objectMapper.readTree(result.getResponse().getContentAsByteArray())
                .path("data").path("records")) {
            if (definitionId.equals(record.path("id").asText())) return record;
        }
        throw new AssertionError("Definition not found: " + definitionId);
    }

    private int addDept(String token, String deptName) throws Exception {
        var body = objectMapper.createObjectNode()
                .put("parentId", 0).put("deptName", deptName).put("sort", 1).put("status", 1);
        MvcResult result = mockMvc.perform(post("/system/dept")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body.toString()))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray()).path("code").asInt();
    }

    private JsonNode deptList(String token, String deptName) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/dept/list")
                        .param("deptName", deptName)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray()).path("data");
    }

    @Test
    void profileContactChangeRequiresVerificationCode() throws Exception {
        String token = login().path("accessToken").asText();

        MvcResult phone = mockMvc.perform(put("/system/user/profile/phone")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phone\":\"13900009999\"}"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("验证码不能为空", objectMapper.readTree(
                phone.getResponse().getContentAsByteArray()).path("message").asText());

        MvcResult email = mockMvc.perform(put("/system/user/profile/email")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"no-code@example.com\"}"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals("验证码不能为空", objectMapper.readTree(
                email.getResponse().getContentAsByteArray()).path("message").asText());
    }

    @Test
    void profileUpdateOnlyWritesEditableFields() throws Exception {
        ensureApiTechUser();
        Map<String, Object> before = jdbcTemplate.queryForMap(
                "SELECT username, password, phone, email, dept_id, status, deleted, nickname, gender "
                        + "FROM sys_user WHERE user_id = 9001");
        try {
            String token = login("api-tech").path("accessToken").asText();
            ObjectNode payload = objectMapper.createObjectNode()
                    .put("nickname", "Profile Hardened")
                    .put("gender", 0)
                    .put("phone", "13900008888")
                    .put("email", "massassign@example.com")
                    .put("deptId", 1)
                    .put("username", "attacker")
                    .put("password", "hacked")
                    .put("status", 0)
                    .put("deleted", 1);
            mockMvc.perform(put("/system/user/profile")
                            .header("Authorization", "Bearer " + token)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            Map<String, Object> after = jdbcTemplate.queryForMap(
                    "SELECT username, password, phone, email, dept_id, status, deleted, nickname, gender "
                            + "FROM sys_user WHERE user_id = 9001");
            assertEquals("Profile Hardened", after.get("nickname"));
            assertEquals(0, ((Number) after.get("gender")).intValue());
            assertEquals(before.get("username"), after.get("username"));
            assertEquals(before.get("password"), after.get("password"));
            assertEquals(before.get("phone"), after.get("phone"));
            assertEquals(before.get("email"), after.get("email"));
            assertEquals(before.get("dept_id"), after.get("dept_id"));
            assertEquals(before.get("status"), after.get("status"));
            assertEquals(before.get("deleted"), after.get("deleted"));
        } finally {
            jdbcTemplate.update("UPDATE sys_user SET nickname=?, gender=?, username=?, password=?, "
                            + "phone=?, email=?, dept_id=?, status=?, deleted=? WHERE user_id=9001",
                    before.get("nickname"), before.get("gender"), before.get("username"),
                    before.get("password"), before.get("phone"), before.get("email"),
                    before.get("dept_id"), before.get("status"), before.get("deleted"));
        }
    }

    @Test
    void actuatorHealthAndVersionArePublic() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
        MvcResult info = mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(info.getResponse().getContentAsByteArray());
        assertEquals("0.15.0", body.path("build").path("version").asText());
    }

    @Test
    void onlineSessionListExposesLoginMetadata() throws Exception {
        JsonNode login = login("admin");
        String token = login.path("accessToken").asText();
        MvcResult result = mockMvc.perform(get("/monitor/online/list")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode rows = objectMapper.readTree(result.getResponse().getContentAsByteArray()).path("data");
        boolean found = false;
        for (JsonNode row : rows) {
            assertFalse(row.path("loginTime").asText().isBlank(),
                    "online row must have loginTime: " + row);
            assertFalse(row.path("userName").asText().isBlank(),
                    "online row must have userName: " + row);
            if (token.equals(row.path("token").asText())) {
                found = true;
                assertEquals("admin", row.path("userName").asText());
                assertTrue(!row.path("loginTime").asText().isBlank());
                assertTrue(!row.path("browser").asText().isBlank());
            }
        }
        assertTrue(found, "current token should appear in online list: " + rows);
    }

    @Test
    void loginWithoutCaptchaFails() throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        int code = objectMapper.readTree(result.getResponse().getContentAsString()).path("code").asInt();
        assertTrue(code != 200);
    }

    @Test
    void captchaLoginRbacWorkOrderAndRefresh() throws Exception {
        JsonNode login = login();
        String accessToken = login.path("accessToken").asText();
        String refreshToken = login.path("refreshToken").asText();
        assertTrue(!accessToken.isBlank());
        assertTrue(!refreshToken.isBlank());
        LoginUser loginUser = (LoginUser) StpUtil.getSessionByLoginId(1L).get("loginUser");
        assertTrue(loginUser.getRoleIds().contains(1L), "login session must carry active role ids");
        assertTrue(loginUser.getRoleCodes().contains("admin"), "login session must carry role codes");

        mockMvc.perform(get("/system/user/list").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());

        String createBody = objectMapper.createObjectNode()
                .put("title", "API 工单")
                .put("equipmentName", "API 设备")
                .put("priority", 3)
                .toString();
        MvcResult create = mockMvc.perform(post("/system/workorder")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode created = objectMapper.readTree(create.getResponse().getContentAsString()).path("data");
        long workOrderId = created.path("workOrderId").asLong();
        assertTrue(workOrderId > 0);
        assertTrue(!created.path("processInstanceId").asText().isBlank(), "new work order must start a Flowable process");

        mockMvc.perform(put("/system/workorder/" + workOrderId + "/assign")
                        .param("assigneeId", "1")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
        mockMvc.perform(put("/system/workorder/" + workOrderId + "/start")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
        mockMvc.perform(put("/system/workorder/" + workOrderId + "/submit")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
        mockMvc.perform(put("/system/workorder/" + workOrderId + "/accept")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
        assertTrue(runtimeService.createProcessInstanceQuery()
                .processInstanceId(created.path("processInstanceId").asText())
                .singleResult() == null, "completed work order must end the process");

        MvcResult stats = mockMvc.perform(get("/system/workorder/stats")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode statsData = objectMapper.readTree(stats.getResponse().getContentAsString()).path("data");
        assertTrue(Integer.parseInt(statsData.path("completed").asText()) >= 1);

        MvcResult refreshed = mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode refreshData = objectMapper.readTree(refreshed.getResponse().getContentAsString()).path("data");
        String newRefresh = refreshData.path("refreshToken").asText();
        assertNotEquals(refreshToken, newRefresh);
        assertTrue(!refreshData.path("accessToken").asText().isBlank());

        MvcResult oldRefresh = mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(401, objectMapper.readTree(oldRefresh.getResponse().getContentAsString()).path("code").asInt());
    }

    @Test
    void disablingOrDeletingUserRevokesExistingAccessAndRefreshTokens() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        ensureApiTechUser();
        JsonNode techLogin = login("api-tech");
        String techAccess = techLogin.path("accessToken").asText();
        String techRefresh = techLogin.path("refreshToken").asText();
        mockMvc.perform(get("/system/workorder/list")
                        .header("Authorization", "Bearer " + techAccess))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        try {
            mockMvc.perform(put("/system/user/status")
                            .header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.createObjectNode()
                                    .put("userId", 9001).put("status", 0).toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            mockMvc.perform(get("/system/workorder/list")
                            .header("Authorization", "Bearer " + techAccess))
                    .andExpect(status().isUnauthorized());

            MvcResult disabledRefresh = mockMvc.perform(post("/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"" + techRefresh + "\"}"))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode disabledBody = objectMapper.readTree(disabledRefresh.getResponse().getContentAsByteArray());
            assertEquals(401, disabledBody.path("code").asInt());
            assertTrue(disabledBody.path("message").asText().contains("已失效"));
        } finally {
            jdbcTemplate.update("UPDATE sys_user SET status = 1, deleted = 0 WHERE user_id = 9001");
        }

        JsonNode again = login("api-tech");
        String secondAccess = again.path("accessToken").asText();
        String secondRefresh = again.path("refreshToken").asText();

        // Re-enabling the account must not revive a refresh token revoked while it was disabled.
        MvcResult reenabledRefresh = mockMvc.perform(post("/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + techRefresh + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(401, objectMapper.readTree(reenabledRefresh.getResponse().getContentAsByteArray()).path("code").asInt());

        try {
            mockMvc.perform(delete("/system/user/9001")
                            .header("Authorization", "Bearer " + admin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            mockMvc.perform(get("/system/workorder/list")
                            .header("Authorization", "Bearer " + secondAccess))
                    .andExpect(status().isUnauthorized());

            MvcResult deletedRefresh = mockMvc.perform(post("/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"" + secondRefresh + "\"}"))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode deletedBody = objectMapper.readTree(deletedRefresh.getResponse().getContentAsByteArray());
            assertEquals(401, deletedBody.path("code").asInt());
            assertTrue(deletedBody.path("message").asText().contains("已失效"));
        } finally {
            jdbcTemplate.update("UPDATE sys_user SET status = 1, deleted = 0 WHERE user_id = 9001");
        }
    }

    @Test
    void passwordResetAndChangeRevokeExistingAccessAndRefreshTokens() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        ensureApiTechUser();
        String originalHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE user_id = 9001", String.class);
        try {
            JsonNode firstLogin = login("api-tech");
            String firstAccess = firstLogin.path("accessToken").asText();
            String firstRefresh = firstLogin.path("refreshToken").asText();

            ObjectNode resetBody = objectMapper.createObjectNode();
            resetBody.put("userId", 9001);
            resetBody.put("password", "ResetPass123!");
            mockMvc.perform(put("/system/user/password")
                            .header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(resetBody.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            mockMvc.perform(get("/system/workorder/list")
                            .header("Authorization", "Bearer " + firstAccess))
                    .andExpect(status().isUnauthorized());
            MvcResult resetRefresh = mockMvc.perform(post("/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"" + firstRefresh + "\"}"))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode resetRefreshBody = objectMapper.readTree(resetRefresh.getResponse().getContentAsByteArray());
            assertEquals(401, resetRefreshBody.path("code").asInt());
            assertTrue(resetRefreshBody.path("message").asText().contains("已失效"));

            JsonNode afterReset = loginWithPassword("api-tech", "ResetPass123!");
            String resetAccess = afterReset.path("accessToken").asText();
            String resetRefreshToken = afterReset.path("refreshToken").asText();
            ObjectNode changeBody = objectMapper.createObjectNode();
            changeBody.put("oldPassword", "ResetPass123!");
            changeBody.put("newPassword", "ChangedPass123!");
            mockMvc.perform(put("/system/user/profile/password")
                            .header("Authorization", "Bearer " + resetAccess)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(changeBody.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            mockMvc.perform(get("/system/workorder/list")
                            .header("Authorization", "Bearer " + resetAccess))
                    .andExpect(status().isUnauthorized());
            MvcResult changedRefresh = mockMvc.perform(post("/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"" + resetRefreshToken + "\"}"))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(401, objectMapper.readTree(changedRefresh.getResponse().getContentAsByteArray()).path("code").asInt());

            JsonNode afterChange = loginWithPassword("api-tech", "ChangedPass123!");
            String batchAccess = afterChange.path("accessToken").asText();
            String batchRefresh = afterChange.path("refreshToken").asText();
            ObjectNode batchBody = objectMapper.createObjectNode();
            batchBody.putArray("userIds").add(9001);
            batchBody.put("password", "BatchPass123!");
            mockMvc.perform(put("/system/user/password/batch")
                            .header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(batchBody.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));

            mockMvc.perform(get("/system/workorder/list")
                            .header("Authorization", "Bearer " + batchAccess))
                    .andExpect(status().isUnauthorized());
            MvcResult batchRefreshResult = mockMvc.perform(post("/auth/refresh")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"refreshToken\":\"" + batchRefresh + "\"}"))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(401, objectMapper.readTree(batchRefreshResult.getResponse().getContentAsByteArray()).path("code").asInt());
        } finally {
            jdbcTemplate.update("UPDATE sys_user SET password = ?, status = 1, deleted = 0 WHERE user_id = 9001", originalHash);
        }
    }

    @Test
    void technicianCanStartOwnOrderButCannotAccept() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, status, create_time, deleted) " +
                        "VALUES (9001, 'api-tech', ?, 'API 维修人', 1, NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password)", passwordHash);
        jdbcTemplate.update("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (9001, 11)");
        String tech = login("api-tech").path("accessToken").asText();

        MvcResult create = mockMvc.perform(post("/system/workorder")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"越权测试\",\"equipmentName\":\"设备\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long id = objectMapper.readTree(create.getResponse().getContentAsString())
                .path("data").path("workOrderId").asLong();

        mockMvc.perform(put("/system/workorder/" + id + "/assign")
                        .param("assigneeId", "9001")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        MvcResult techList = mockMvc.perform(get("/system/workorder/list")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode records = objectMapper.readTree(techList.getResponse().getContentAsString())
                .path("data").path("records");
        assertTrue(records.size() > 0);
        for (JsonNode record : records) {
            assertEquals(9001, record.path("assigneeId").asLong());
        }
        MvcResult messages = mockMvc.perform(get("/system/message/my-messages")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(objectMapper.readTree(messages.getResponse().getContentAsString())
                .path("data").path("records").size() > 0, "assign must persist a message for technician");
        MvcResult unread = mockMvc.perform(get("/system/message/unread-count")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertTrue(objectMapper.readTree(unread.getResponse().getContentAsString()).path("data").asInt() > 0);
        long messageId = objectMapper.readTree(messages.getResponse().getContentAsString())
                .path("data").path("records").get(0).path("id").asLong();
        mockMvc.perform(post("/system/message/mark-read/" + messageId)
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk());
        mockMvc.perform(delete("/system/message/my/" + messageId)
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk());
        mockMvc.perform(get("/system/message/my-messages")
                        .param("isRead", "0")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk());

        mockMvc.perform(put("/system/workorder/" + id + "/start")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk());
        mockMvc.perform(put("/system/workorder/" + id + "/submit")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk());
        mockMvc.perform(put("/system/workorder/" + id + "/accept")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/system/workorder/" + id + "/accept")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
    }

    @Test
    void workOrderListEnforcesRoleRowsAndRestoresThemWhenTheRuleIsRemoved() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        ensureApiTechUser();
        String tech = login("api-tech").path("accessToken").asText();

        MvcResult create = mockMvc.perform(post("/system/workorder")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"数据权限过滤回归\",\"equipmentName\":\"设备\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long id = objectMapper.readTree(create.getResponse().getContentAsString())
                .path("data").path("workOrderId").asLong();
        mockMvc.perform(put("/system/workorder/" + id + "/assign")
                        .param("assigneeId", "9001")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());

        assertTrue(workOrderListContains(admin, id));
        assertTrue(workOrderListContains(tech, id));

        long ruleId = 990000000038001L;
        jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
        try {
            jdbcTemplate.update("INSERT INTO sys_data_permission_rule " +
                            "(id, role_id, menu_id, table_name, permission_type, rule_expression, status, deleted) " +
                            "VALUES (?, 11, 3000, 'maint_work_order', 1, 'work_order_id = -1', 1, 0)",
                    ruleId);

            assertFalse(workOrderListContains(tech, id), "enabled row rule must hide other work orders");
            assertTrue(workOrderListContains(admin, id), "an admin with no matching rule stays unrestricted");
            assertEquals(404, resultCode(mockMvc.perform(get("/system/workorder/" + id)
                    .header("Authorization", "Bearer " + tech)).andExpect(status().isOk()).andReturn()));
            JsonNode hiddenStats = objectMapper.readTree(mockMvc.perform(get("/system/workorder/stats")
                    .header("Authorization", "Bearer " + tech))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray()).path("data");
            assertEquals(0, hiddenStats.path("total").asLong(), "enabled row rule must also hide stats rows");
        } finally {
            jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
        }
        assertTrue(workOrderListContains(tech, id), "removing the rule must restore the technician's rows");
    }

    @Test
    void userListEnforcesDataPermissionRulesAndRestoresThemWhenTheRuleIsRemoved() throws Exception {
        ensureApiTechUser();
        String admin = login("admin").path("accessToken").asText();
        long before = userList(admin).path("data").path("total").asLong();
        assertTrue(before > 1, "test setup needs at least one user besides admin");

        long ruleId = 990000000063001L;
        jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
        // V20 seeds the menu and permission, but never grants them automatically.
        // Grant the query permission to the existing technician role only for this test.
        jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = 6301");
        try {
            mockMvc.perform(get("/system/user/list")
                            .header("Authorization", "Bearer " + login("api-tech").path("accessToken").asText()))
                    .andExpect(status().isForbidden());

            jdbcTemplate.update("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (11, 6301)");
            try {
                jdbcTemplate.update("INSERT INTO sys_data_permission_rule " +
                                "(id, role_id, menu_id, table_name, permission_type, rule_expression, status, deleted) " +
                                "VALUES (?, 11, 6301, 'sys_user', 1, 'user_id = 1', 1, 0)",
                        ruleId);

                String tech = login("api-tech").path("accessToken").asText();
                JsonNode filtered = userList(tech);
                assertEquals(200, filtered.path("code").asInt());
                assertEquals(1, filtered.path("data").path("total").asLong(),
                        "enabled row rule must limit the user list to the matching row");
                assertEquals(1, filtered.path("data").path("records").get(0).path("userId").asLong());

                MvcResult visible = mockMvc.perform(get("/system/user/1")
                                .header("Authorization", "Bearer " + tech))
                        .andExpect(status().isOk())
                        .andReturn();
                JsonNode visibleBody = objectMapper.readTree(visible.getResponse().getContentAsByteArray());
                assertEquals(200, visibleBody.path("code").asInt());
                assertEquals(1, visibleBody.path("data").path("userId").asLong());

                MvcResult hidden = mockMvc.perform(get("/system/user/9001")
                                .header("Authorization", "Bearer " + tech))
                        .andExpect(status().isOk())
                        .andReturn();
                assertEquals(404, resultCode(hidden),
                        "a user id outside the row scope must not be readable directly");
                MvcResult hiddenDetail = mockMvc.perform(get("/system/user/detail/9001")
                                .header("Authorization", "Bearer " + tech))
                        .andExpect(status().isOk())
                        .andReturn();
                assertEquals(404, resultCode(hiddenDetail));
                MvcResult hiddenRoles = mockMvc.perform(get("/system/user/roles/9001")
                                .header("Authorization", "Bearer " + tech))
                        .andExpect(status().isOk())
                        .andReturn();
                assertEquals(404, resultCode(hiddenRoles));
                MvcResult hiddenStats = mockMvc.perform(get("/system/user/stats")
                                .param("userId", "9001")
                                .header("Authorization", "Bearer " + tech))
                        .andExpect(status().isOk())
                        .andReturn();
                assertEquals(404, resultCode(hiddenStats));

                MvcResult allStats = mockMvc.perform(get("/system/user/stats")
                                .header("Authorization", "Bearer " + tech))
                        .andExpect(status().isOk())
                        .andReturn();
                JsonNode allStatsBody = objectMapper.readTree(allStats.getResponse().getContentAsByteArray());
                assertEquals(200, allStatsBody.path("code").asInt());
                assertEquals(1, allStatsBody.path("data").path("totalUserCount").asLong(),
                        "aggregate user counts must use the same row scope");

                MvcResult selfDetail = mockMvc.perform(get("/system/user/detail")
                                .header("Authorization", "Bearer " + tech))
                        .andExpect(status().isOk())
                        .andReturn();
                assertEquals(200, resultCode(selfDetail),
                        "the current-user profile detail must remain reachable");

                MvcResult exported = mockMvc.perform(get("/system/user/export")
                                .header("Authorization", "Bearer " + tech))
                        .andExpect(status().isOk())
                        .andReturn();
                List<Map<Integer, String>> exportedRows = EasyExcel.read(
                        new ByteArrayInputStream(exported.getResponse().getContentAsByteArray()))
                        .sheet()
                        .doReadSync();
                assertEquals(1, exportedRows.size(), "export must contain only rows in the user data scope");

                JsonNode adminList = userList(admin);
                assertEquals(200, adminList.path("code").asInt());
                assertEquals(before, adminList.path("data").path("total").asLong(),
                        "an admin without a matching menu rule stays unrestricted");
            } finally {
                jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
            }

            JsonNode restored = userList(login("api-tech").path("accessToken").asText());
            assertEquals(200, restored.path("code").asInt());
            assertEquals(before, restored.path("data").path("total").asLong(),
                    "removing the rule must restore the technician's user rows");
        } finally {
            jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = 6301");
        }
    }

    @Test
    void userExportHonorsDeptFilterAndUsesSafeColumnWhitelist() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE user_id = 1", String.class);
        jdbcTemplate.update("DELETE FROM sys_user WHERE user_id IN (9151, 9152)");
        try {
            jdbcTemplate.update("INSERT INTO sys_user " +
                    "(user_id, username, password, nickname, dept_id, status, create_time, deleted) " +
                    "VALUES (9151, 'export-user-a', ?, '导出甲', 9151, 1, NOW(), 0)", passwordHash);
            jdbcTemplate.update("INSERT INTO sys_user " +
                    "(user_id, username, password, nickname, dept_id, status, create_time, deleted) " +
                    "VALUES (9152, 'export-user-b', ?, '导出乙', 9152, 1, NOW(), 0)", passwordHash);

            MvcResult list = mockMvc.perform(get("/system/user/list")
                            .param("deptId", "9151")
                            .header("Authorization", "Bearer " + admin))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode listBody = objectMapper.readTree(list.getResponse().getContentAsByteArray());
            assertEquals(1, listBody.path("data").path("total").asLong());
            assertEquals("export-user-a",
                    listBody.path("data").path("records").get(0).path("username").asText());

            MvcResult exported = mockMvc.perform(get("/system/user/export")
                            .param("deptId", "9151")
                            .header("Authorization", "Bearer " + admin))
                    .andExpect(status().isOk())
                    .andReturn();
            byte[] excel = exported.getResponse().getContentAsByteArray();
            List<Map<Integer, String>> sheet = EasyExcel.read(new ByteArrayInputStream(excel))
                    .headRowNumber(0).sheet().doReadSync();
            assertEquals(2, sheet.size(), "header + only the user in the selected department");
            assertTrue(sheet.get(0).containsValue("username"));
            assertTrue(sheet.get(0).containsValue("deptId"));
            assertFalse(sheet.get(0).containsValue("password"));
            assertFalse(sheet.get(0).containsValue("loginIp"));
            assertFalse(sheet.get(0).containsValue("passwordUpdateTime"));
            assertFalse(sheet.get(0).containsValue("roleIds"));
            assertTrue(sheet.get(1).containsValue("export-user-a"));
            assertFalse(sheet.get(1).containsValue(passwordHash),
                    "the BCrypt hash must never be written to the exported sheet");
        } finally {
            jdbcTemplate.update("DELETE FROM sys_user WHERE user_id IN (9151, 9152)");
        }
    }

    @Test
    void roleUserListHonorsUserDataScope() throws Exception {
        ensureApiTechUser();
        String admin = login("admin").path("accessToken").asText();
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("DELETE FROM sys_user WHERE user_id = 9002");
        jdbcTemplate.update("INSERT INTO sys_user " +
                        "(user_id, username, password, nickname, status, create_time, deleted) " +
                        "VALUES (9002, 'api-tech-other', ?, 'API 其他维修人', 1, NOW(), 0)",
                passwordHash);
        jdbcTemplate.update("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (9002, 11)");
        jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = 6302");
        long ruleId = 990000000063002L;
        jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
        try {
            // The technician may call the role-user query only inside this test.
            jdbcTemplate.update("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (11, 6302)");
            String tech = login("api-tech").path("accessToken").asText();
            assertTrue(roleUserListContains(tech, 11, 9001L));
            assertTrue(roleUserListContains(tech, 11, 9002L));
            int fullRoleUserCount = roleStats(admin, 11).path("data").path("userCount").asInt();
            assertTrue(fullRoleUserCount >= 2);
            assertEquals(fullRoleUserCount, roleStats(tech, 11).path("data").path("userCount").asInt());

            jdbcTemplate.update("INSERT INTO sys_data_permission_rule " +
                            "(id, role_id, menu_id, table_name, permission_type, rule_expression, status, deleted) " +
                            "VALUES (?, 11, 6301, 'sys_user', 1, 'user_id = 9001', 1, 0)",
                    ruleId);

            JsonNode filtered = roleUserList(tech, 11);
            assertEquals(200, filtered.path("code").asInt());
            assertEquals(1, filtered.path("data").size(),
                    "role-user list must apply the same sys_user data scope as the user list");
            assertEquals(9001L, filtered.path("data").get(0).path("userId").asLong());
            assertEquals(1, roleStats(tech, 11).path("data").path("userCount").asInt(),
                    "role user counts must use the same sys_user data scope");
            JsonNode rolePage = objectMapper.readTree(mockMvc.perform(get("/system/role/list")
                            .param("pageNum", "1")
                            .param("pageSize", "50")
                            .header("Authorization", "Bearer " + tech))
                    .andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsByteArray());
            boolean sawRolePageCount = false;
            for (JsonNode role : rolePage.path("data").path("records")) {
                if (role.path("roleId").asLong() == 11L) {
                    sawRolePageCount = true;
                    assertEquals(1, role.path("userCount").asInt(),
                            "role page userCount must use the same sys_user data scope");
                }
            }
            assertTrue(sawRolePageCount);

            // Admins without a matching data-permission rule remain unrestricted.
            assertTrue(roleUserListContains(admin, 11, 9001L));
            assertTrue(roleUserListContains(admin, 11, 9002L));
            assertEquals(fullRoleUserCount, roleStats(admin, 11).path("data").path("userCount").asInt());

            jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
            assertTrue(roleUserListContains(tech, 11, 9002L),
                    "removing the rule must restore the technician's role-user rows");
        } finally {
            jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
            jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = 6302");
            jdbcTemplate.update("DELETE FROM sys_user WHERE user_id = 9002");
        }
    }

    @Test
    void departmentUserCountsRespectUserDataScope() throws Exception {
        ensureApiTechUser();
        String admin = login("admin").path("accessToken").asText();
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        long rootDept = 9601L;
        long childDept = 9602L;
        long allowedMember = 9004L;
        long hiddenMember = 9005L;
        long ruleId = 990000000063004L;
        jdbcTemplate.update("DELETE FROM sys_dept WHERE dept_id IN (?, ?)", rootDept, childDept);
        jdbcTemplate.update("DELETE FROM sys_user WHERE user_id IN (?, ?)", allowedMember, hiddenMember);
        jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = 6304");
        jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
        try {
            jdbcTemplate.update("INSERT INTO sys_dept " +
                    "(dept_id, parent_id, dept_name, sort, status, deleted) " +
                    "VALUES (?, 0, 'api-scope-root', 1, 1, 0)", rootDept);
            jdbcTemplate.update("INSERT INTO sys_dept " +
                    "(dept_id, parent_id, dept_name, sort, status, deleted) " +
                    "VALUES (?, ?, 'api-scope-child', 1, 1, 0)", childDept, rootDept);
            jdbcTemplate.update("INSERT INTO sys_user " +
                    "(user_id, username, password, nickname, dept_id, status, create_time, deleted) " +
                    "VALUES (?, 'api-dept-member-a', ?, 'API 部门成员甲', ?, 1, NOW(), 0)",
                    allowedMember, passwordHash, rootDept);
            jdbcTemplate.update("INSERT INTO sys_user " +
                    "(user_id, username, password, nickname, dept_id, status, create_time, deleted) " +
                    "VALUES (?, 'api-dept-member-b', ?, 'API 部门成员乙', ?, 1, NOW(), 0)",
                    hiddenMember, passwordHash, childDept);
            jdbcTemplate.update("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (11, 6304)");
            String tech = login("api-tech").path("accessToken").asText();
            int allUsers = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE deleted = 0", Integer.class);

            assertEquals(1, departmentUserCount(tech, "/system/dept/user/count", rootDept));
            assertEquals(1, departmentUserCount(tech, "/system/dept/user/count", childDept));
            assertEquals(2, departmentUserCount(tech, "/system/dept/user/count/with-children", rootDept));
            JsonNode fullStats = departmentStats(tech, rootDept);
            assertEquals(1, fullStats.path("data").path("userCount").asInt());
            assertEquals(2, fullStats.path("data").path("userCountWithChildren").asInt());
            assertEquals(allUsers, departmentStats(tech, null).path("data").path("totalUserCount").asInt());

            jdbcTemplate.update("INSERT INTO sys_data_permission_rule " +
                            "(id, role_id, menu_id, table_name, permission_type, rule_expression, status, deleted) " +
                            "VALUES (?, 11, 6301, 'sys_user', 1, 'user_id = 9004', 1, 0)",
                    ruleId);

            assertEquals(1, departmentUserCount(tech, "/system/dept/user/count", rootDept));
            assertEquals(0, departmentUserCount(tech, "/system/dept/user/count", childDept),
                    "a child department count must exclude users outside the sys_user data scope");
            assertEquals(1, departmentUserCount(tech, "/system/dept/user/count/with-children", rootDept),
                    "the descendant count must exclude users outside the sys_user data scope");
            JsonNode scopedStats = departmentStats(tech, rootDept);
            assertEquals(1, scopedStats.path("data").path("userCount").asInt());
            assertEquals(1, scopedStats.path("data").path("userCountWithChildren").asInt());
            assertEquals(1, departmentStats(tech, null).path("data").path("totalUserCount").asInt(),
                    "the all-department summary must apply the same sys_user data scope");
            assertEquals(1, departmentStats(admin, rootDept).path("data").path("userCount").asInt(),
                    "an admin without a row rule remains unrestricted");
            assertEquals(2, departmentStats(admin, rootDept).path("data").path("userCountWithChildren").asInt());

            jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
            assertEquals(2, departmentUserCount(tech, "/system/dept/user/count/with-children", rootDept),
                    "removing the rule restores the department descendant count");
        } finally {
            jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
            jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = 6304");
            jdbcTemplate.update("DELETE FROM sys_user WHERE user_id IN (?, ?)", allowedMember, hiddenMember);
            jdbcTemplate.update("DELETE FROM sys_dept WHERE dept_id IN (?, ?)", rootDept, childDept);
        }
    }

    @Test
    void dashboardUserStatisticsRespectUserDataScope() throws Exception {
        ensureApiTechUser();
        String admin = login("admin").path("accessToken").asText();
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        long deptId = 9603L;
        long allowedMember = 9006L;
        long hiddenMember = 9007L;
        long ruleId = 990000000063005L;
        long indexMenuId = 63141L;
        long postMenuId = 6306L;
        jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
        jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = ?", indexMenuId);
        jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = ?", postMenuId);
        jdbcTemplate.update("DELETE FROM sys_dept WHERE dept_id = ?", deptId);
        jdbcTemplate.update("DELETE FROM sys_user WHERE user_id IN (?, ?)", allowedMember, hiddenMember);
        try {
            jdbcTemplate.update("INSERT INTO sys_dept " +
                    "(dept_id, parent_id, dept_name, sort, status, deleted) " +
                    "VALUES (?, 0, 'api-index-scope-dept', 1, 1, 0)", deptId);
            jdbcTemplate.update("INSERT INTO sys_user " +
                    "(user_id, dept_id, username, password, nickname, gender, status, create_time, deleted) " +
                    "VALUES (?, ?, 'api-index-member-a', ?, 'API 首页统计甲', 1, 1, NOW(), 0)",
                    allowedMember, deptId, passwordHash);
            jdbcTemplate.update("INSERT INTO sys_user " +
                    "(user_id, dept_id, username, password, nickname, gender, status, create_time, deleted) " +
                    "VALUES (?, ?, 'api-index-member-b', ?, 'API 首页统计乙', 0, 0, NOW(), 0)",
                    hiddenMember, deptId, passwordHash);
            jdbcTemplate.update("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (11, ?)", indexMenuId);
            jdbcTemplate.update("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (11, ?)", postMenuId);
            String tech = login("api-tech").path("accessToken").asText();
            int allUsers = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE deleted = 0", Integer.class);
            int usersWithDept = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM sys_user WHERE deleted = 0 AND dept_id IS NOT NULL", Integer.class);

            JsonNode fullStats = indexStatistics(tech);
            assertEquals(allUsers, fullStats.path("userCount").asInt(),
                    "an unrestricted user's dashboard count should still include all users");
            JsonNode fullDistribution = indexUserDistribution(tech);
            assertEquals(allUsers, distributionValue(fullDistribution.path("genderData")),
                    "the unrestricted gender split should sum to the user count");
            assertEquals(usersWithDept, postStats(tech).path("totalUserWithPost").asInt());

            jdbcTemplate.update("INSERT INTO sys_data_permission_rule " +
                            "(id, role_id, menu_id, table_name, permission_type, rule_expression, status, deleted) " +
                            "VALUES (?, 11, 6301, 'sys_user', 1, 'user_id = 9006', 1, 0)",
                    ruleId);

            JsonNode scopedStats = indexStatistics(tech);
            assertEquals(1, scopedStats.path("userCount").asInt(),
                    "the dashboard user count must honor sys_user row rules");
            assertEquals(1, scopedStats.path("activeUserCount").asInt());
            JsonNode scopedDistribution = indexUserDistribution(tech);
            assertEquals(1, distributionValue(scopedDistribution.path("genderData")));
            assertEquals(1, distributionValue(scopedDistribution.path("statusData")));
            assertEquals(1, distributionValue(scopedDistribution.path("deptData")));
            assertEquals(deptId, scopedDistribution.path("deptData").get(0).path("deptId").asLong());
            assertEquals(1, postStats(tech).path("totalUserWithPost").asInt(),
                    "post statistics that count sys_user rows must honor the same data scope");

            MvcResult deptResult = mockMvc.perform(get("/system/index/deptDistribution")
                            .header("Authorization", "Bearer " + tech))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode scopedDeptData = objectMapper.readTree(
                    deptResult.getResponse().getContentAsByteArray()).path("data");
            assertEquals(1, scopedDeptData.size(),
                    "direct department distribution must apply the same sys_user data scope");
            assertEquals(deptId, scopedDeptData.get(0).path("deptId").asLong());
            assertEquals(1, scopedDeptData.get(0).path("value").asInt());

            JsonNode adminStats = indexStatistics(admin);
            assertEquals(allUsers, adminStats.path("userCount").asInt(),
                    "an admin with no matching data rule remains unrestricted");
            JsonNode adminDistribution = indexUserDistribution(admin);
            assertEquals(allUsers, distributionValue(adminDistribution.path("genderData")));

            jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
            assertEquals(allUsers, indexStatistics(tech).path("userCount").asInt(),
                    "removing the rule must restore the dashboard user statistics");
            assertEquals(allUsers, distributionValue(indexUserDistribution(tech).path("genderData")));
            assertEquals(usersWithDept, postStats(tech).path("totalUserWithPost").asInt());
        } finally {
            jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
            jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = ?", indexMenuId);
            jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = ?", postMenuId);
            jdbcTemplate.update("DELETE FROM sys_user WHERE user_id IN (?, ?)", allowedMember, hiddenMember);
            jdbcTemplate.update("DELETE FROM sys_dept WHERE dept_id = ?", deptId);
        }
    }

    private JsonNode indexStatistics(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/index/statistics")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(200, body.path("code").asInt());
        return body.path("data");
    }

    private JsonNode indexUserDistribution(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/index/userDistribution")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(200, body.path("code").asInt());
        return body.path("data");
    }

    private JsonNode postStats(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/post/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(200, body.path("code").asInt());
        return body.path("data");
    }

    private long distributionValue(JsonNode items) {
        long sum = 0;
        for (JsonNode item : items) {
            sum += item.path("value").asLong();
        }
        return sum;
    }

    private int departmentUserCount(String token, String path, long deptId) throws Exception {
        MvcResult result = mockMvc.perform(get(path)
                        .param("deptId", String.valueOf(deptId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray())
                .path("data").asInt();
    }

    private JsonNode departmentStats(String token, Long deptId) throws Exception {
        var request = get("/system/dept/stats").header("Authorization", "Bearer " + token);
        if (deptId != null) {
            request.param("deptId", String.valueOf(deptId));
        }
        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private JsonNode roleUserList(String token, long roleId) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/role/users/" + roleId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private JsonNode roleStats(String token, long roleId) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/role/stats")
                        .param("roleId", String.valueOf(roleId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private boolean roleUserListContains(String token, long roleId, long userId) throws Exception {
        for (JsonNode user : roleUserList(token, roleId).path("data")) {
            if (user.path("userId").asLong() == userId) {
                return true;
            }
        }
        return false;
    }


    @Test
    void workOrderDetailAndStatsRespectTheSameVisibilityAsTheList() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        ensureApiTechUser();
        String tech = login("api-tech").path("accessToken").asText();

        MvcResult created = mockMvc.perform(post("/system/workorder")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"详情统计越权回归\",\"equipmentName\":\"设备\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode createdBody = objectMapper.readTree(created.getResponse().getContentAsByteArray());
        assertEquals(200, createdBody.path("code").asInt());
        long id = createdBody.path("data").path("workOrderId").asLong();

        MvcResult adminDetail = mockMvc.perform(get("/system/workorder/" + id)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, resultCode(adminDetail));
        assertEquals("详情统计越权回归", objectMapper.readTree(adminDetail.getResponse().getContentAsByteArray())
                .path("data").path("title").asText());

        MvcResult hiddenDetail = mockMvc.perform(get("/system/workorder/" + id)
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(hiddenDetail));
        assertEquals("无权查看该工单", objectMapper.readTree(hiddenDetail.getResponse().getContentAsByteArray())
                .path("message").asText());
        assertEquals(404, resultCode(mockMvc.perform(get("/system/workorder/999999999")
                .header("Authorization", "Bearer " + admin)).andExpect(status().isOk()).andReturn()));

        mockMvc.perform(put("/system/workorder/" + id + "/assign")
                        .param("assigneeId", "9001")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        assertEquals(200, resultCode(mockMvc.perform(get("/system/workorder/" + id)
                .header("Authorization", "Bearer " + tech)).andExpect(status().isOk()).andReturn()));

        JsonNode adminStats = workOrderStats(admin);
        JsonNode techStats = workOrderStats(tech);
        assertTrue(adminStats.path("total").asLong() > techStats.path("total").asLong(),
                "technician stats must exclude work orders they cannot view");
        for (String[] entry : new String[][]{
                {"total", null}, {"pendingAssign", "0"}, {"inProgress", "2"},
                {"pendingAccept", "3"}, {"completed", "4"}}) {
            assertEquals(workOrderListTotal(admin, entry[1]), adminStats.path(entry[0]).asLong(),
                    "admin stats mismatch for " + entry[0]);
            assertEquals(workOrderListTotal(tech, entry[1]), techStats.path(entry[0]).asLong(),
                    "technician stats mismatch for " + entry[0]);
        }
    }

    @Test
    void dataPermissionRuleManagementValidatesAndRequiresPermissions() throws Exception {
        String admin = login("admin").path("accessToken").asText();
        ensureApiTechUser();
        String tech = login("api-tech").path("accessToken").asText();

        ObjectNode rule = objectMapper.createObjectNode()
                .put("roleId", 11)
                .put("menuId", 3000)
                .put("tableName", "maint_work_order")
                .put("permissionType", 1)
                .put("ruleExpression", "assignee_id = 9001")
                .put("status", 1)
                .put("remark", "API CRUD regression");
        long ruleId = -1;
        try {
            MvcResult created = mockMvc.perform(post("/system/data-permission/rules")
                            .header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(rule.toString()))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode createdBody = objectMapper.readTree(created.getResponse().getContentAsByteArray());
            assertEquals(200, createdBody.path("code").asInt());
            ruleId = createdBody.path("data").asLong();
            assertTrue(ruleId > 0);
            final long createdRuleId = ruleId;

            MvcResult page = mockMvc.perform(get("/system/data-permission/rules/page")
                            .param("roleId", "11")
                            .param("menuId", "3000")
                            .param("tableName", "maint_work_order")
                            .header("Authorization", "Bearer " + admin))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode pageBody = objectMapper.readTree(page.getResponse().getContentAsByteArray());
            assertEquals(200, pageBody.path("code").asInt());
            assertTrue(pageBody.path("data").path("records").findValues("id").stream()
                    .anyMatch(id -> id.asLong() == createdRuleId), "created rule must appear in the management list");

            mockMvc.perform(get("/system/data-permission/rules/page")
                            .header("Authorization", "Bearer " + tech))
                    .andExpect(status().isForbidden());

            ObjectNode invalidExpression = rule.deepCopy();
            invalidExpression.put("ruleExpression", "assignee_id = ");
            MvcResult invalid = mockMvc.perform(post("/system/data-permission/rules")
                            .header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(invalidExpression.toString()))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(400, resultCode(invalid));

            ObjectNode unsupportedType = rule.deepCopy();
            unsupportedType.put("permissionType", 2)
                    .put("allowedColumns", "id,title");
            MvcResult unsupported = mockMvc.perform(post("/system/data-permission/rules")
                            .header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(unsupportedType.toString()))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(400, resultCode(unsupported));

            rule.put("id", ruleId)
                    .put("ruleExpression", "assignee_id = 9001 OR reporter_id = 9001")
                    .put("status", 0);
            MvcResult updated = mockMvc.perform(put("/system/data-permission/rules")
                            .header("Authorization", "Bearer " + admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(rule.toString()))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(200, resultCode(updated));
            assertEquals(0, jdbcTemplate.queryForObject(
                    "SELECT status FROM sys_data_permission_rule WHERE id = ?", Integer.class, ruleId));

            // A disabled row is visible to management but must not be returned to the runtime resolver.
            MvcResult active = mockMvc.perform(get("/system/data-permission/rules/11/3000")
                            .header("Authorization", "Bearer " + admin))
                    .andExpect(status().isOk())
                    .andReturn();
            JsonNode activeBody = objectMapper.readTree(active.getResponse().getContentAsByteArray());
            assertTrue(activeBody.isArray(), "runtime endpoint returns a rule array");
            assertFalse(activeBody.findValues("id").stream()
                    .anyMatch(id -> id.asLong() == createdRuleId),
                    "disabled rule must not be returned to the runtime resolver");

            MvcResult deleted = mockMvc.perform(delete("/system/data-permission/rules/" + ruleId)
                            .header("Authorization", "Bearer " + admin))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(200, resultCode(deleted));
            assertEquals(1, jdbcTemplate.queryForObject(
                    "SELECT deleted FROM sys_data_permission_rule WHERE id = ?", Integer.class, ruleId));
        } finally {
            if (ruleId > 0) {
                jdbcTemplate.update("DELETE FROM sys_data_permission_rule WHERE id = ?", ruleId);
            }
        }
    }

    @Test
    void detailSupportsCommentsAndAttachments() throws Exception {
        String token = login("admin").path("accessToken").asText();
        MvcResult create = mockMvc.perform(post("/system/workorder")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"协作测试\",\"equipmentName\":\"设备\"}"))
                .andExpect(status().isOk())
                .andReturn();
        long id = objectMapper.readTree(create.getResponse().getContentAsString())
                .path("data").path("workOrderId").asLong();

        MvcResult detail = mockMvc.perform(get("/system/workorder/" + id + "/detail")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode detailData = objectMapper.readTree(detail.getResponse().getContentAsString()).path("data");
        assertTrue(detailData.path("events").size() > 0);

        mockMvc.perform(post("/system/workorder/" + id + "/comments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"更换密封圈\"}"))
                .andExpect(status().isOk());

        MockMultipartFile file = new MockMultipartFile("file", "fault.png", "image/png",
                new byte[]{(byte) 0x89, 'P', 'N', 'G'});
        MvcResult upload = mockMvc.perform(multipart("/system/workorder/" + id + "/attachments")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        long attachmentId = objectMapper.readTree(upload.getResponse().getContentAsString())
                .path("data").path("attachmentId").asLong();

        MvcResult detail2 = mockMvc.perform(get("/system/workorder/" + id + "/detail")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode detail2Data = objectMapper.readTree(detail2.getResponse().getContentAsString()).path("data");
        assertEquals(1, detail2Data.path("comments").size());
        assertEquals(1, detail2Data.path("attachments").size());

        MvcResult download = mockMvc.perform(get("/system/workorder/" + id + "/attachments/" + attachmentId + "/download")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertArrayEquals(file.getBytes(), download.getResponse().getContentAsByteArray());

        mockMvc.perform(delete("/system/workorder/" + id + "/attachments/" + attachmentId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void cancelRunningWorkOrderEndsProcess() throws Exception {
        JsonNode login = login();
        String token = login.path("accessToken").asText();
        MvcResult create = mockMvc.perform(post("/system/workorder")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"取消测试\",\"equipmentName\":\"设备\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode created = objectMapper.readTree(create.getResponse().getContentAsString()).path("data");
        long id = created.path("workOrderId").asLong();
        String processId = created.path("processInstanceId").asText();

        mockMvc.perform(put("/system/workorder/" + id + "/cancel")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        MvcResult detail = mockMvc.perform(get("/system/workorder/" + id)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(5, objectMapper.readTree(detail.getResponse().getContentAsString())
                .path("data").path("status").asInt());
        assertTrue(runtimeService.createProcessInstanceQuery()
                .processInstanceId(processId).singleResult() == null, "cancelled work order must end the process");
    }

    @Test
    void todoMutationsRequireOwnershipAndBatchIsAtomic() throws Exception {
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, status, create_time, deleted) " +
                        "VALUES (9001, 'api-tech', ?, 'API 维修人', 1, NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password), status = 1, deleted = 0",
                passwordHash);
        jdbcTemplate.update("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (9001, 11)");
        jdbcTemplate.update("DELETE FROM sys_todo WHERE todo_id IN (880001, 880002, 880003, 880004)");
        insertTodo(880001, 9001);
        insertTodo(880002, 9001);
        insertTodo(880003, 1);
        insertTodo(880004, 1);

        String tech = login("api-tech").path("accessToken").asText();
        String admin = login("admin").path("accessToken").asText();

        MvcResult ownComplete = mockMvc.perform(put("/system/todo/complete/880001")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, resultCode(ownComplete));
        assertEquals(1, todoStatus(880001));

        MvcResult foreignComplete = mockMvc.perform(put("/system/todo/complete/880003")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(foreignComplete));
        assertEquals(0, todoStatus(880003));

        MvcResult foreignCancel = mockMvc.perform(put("/system/todo/cancel/880004")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(foreignCancel));
        assertEquals(0, todoStatus(880004));

        MvcResult batch = mockMvc.perform(put("/system/todo/batch-complete")
                        .header("Authorization", "Bearer " + tech)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[880002,880003]"))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(batch));
        assertEquals(0, todoStatus(880002), "batch must roll back owner todo when a foreign todo is denied");
        assertEquals(0, todoStatus(880003));

        MvcResult adminComplete = mockMvc.perform(put("/system/todo/complete/880003")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, resultCode(adminComplete));
        assertEquals(1, todoStatus(880003));
    }

    @Test
    void uploadedFileCanBeDownloadedByFileId() throws Exception {
        String token = login().path("accessToken").asText();
        byte[] content = "download-check".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "download-check.txt", "text/plain", content);

        MvcResult uploaded = mockMvc.perform(multipart("/system/file/upload")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode data = objectMapper.readTree(uploaded.getResponse().getContentAsString()).path("data");
        long fileId = data.path("fileId").asLong();
        assertTrue(fileId > 0);

        MvcResult downloaded = mockMvc.perform(get("/system/file/" + fileId + "/download")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        assertArrayEquals(content, downloaded.getResponse().getContentAsByteArray());
        assertTrue(downloaded.getResponse().getHeader("Content-Disposition").contains("download-check.txt"));

        mockMvc.perform(delete("/system/file/" + fileId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void avatarUploadRejectsPathLikeFilename() throws Exception {
        String token = login().path("accessToken").asText();
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.png/../../escape", "image/png", "image".getBytes(StandardCharsets.UTF_8));

        MvcResult result = mockMvc.perform(multipart("/system/user/avatar")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertTrue(body.path("code").asInt() != 200);
        assertTrue(body.path("message").asText().contains("头像仅支持"));
    }

    @Test
    void taskAttachmentsRequireTodoAccess() throws Exception {
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, status, create_time, deleted) " +
                        "VALUES (9001, 'api-tech', ?, 'API 维修人', 1, NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password), status = 1, deleted = 0",
                passwordHash);
        jdbcTemplate.update("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (9001, 11)");
        jdbcTemplate.update("DELETE FROM sys_todo WHERE todo_id = 880010");
        insertTodo(880010, 1);
        String admin = login("admin").path("accessToken").asText();
        String tech = login("api-tech").path("accessToken").asText();
        byte[] content = "private-attachment".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "private.txt", "text/plain", content);

        MvcResult uploaded = mockMvc.perform(multipart("/system/todo/attachment/upload")
                        .file(file)
                        .param("todoId", "880010")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode uploadBody = objectMapper.readTree(uploaded.getResponse().getContentAsByteArray());
        assertEquals(200, uploadBody.path("code").asInt());
        long attachmentId = uploadBody.path("data").path("attachmentId").asLong();
        assertTrue(attachmentId > 0);
        String attachmentPath = jdbcTemplate.queryForObject(
                "SELECT attachment_path FROM sys_task_attachment WHERE attachment_id = ?",
                String.class, attachmentId);
        Path stored = Path.of(System.getProperty("java.io.tmpdir"), "micro-platform-test-uploads",
                        "attachments")
                .resolve(attachmentPath);
        assertTrue(Files.exists(stored), "任务附件应保存在配置的 file.upload.path 目录下");

        MvcResult list = mockMvc.perform(get("/system/todo/attachment/list")
                        .param("todoId", "880010")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(list));

        MvcResult count = mockMvc.perform(get("/system/todo/attachment/count")
                        .param("todoId", "880010")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(count));

        mockMvc.perform(get("/system/todo/attachment/download/" + attachmentId)
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isForbidden());

        MvcResult downloaded = mockMvc.perform(get("/system/todo/attachment/download/" + attachmentId)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        assertArrayEquals(content, downloaded.getResponse().getContentAsByteArray());

        mockMvc.perform(delete("/system/todo/attachment/" + attachmentId)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        assertFalse(Files.exists(stored), "删除任务附件后应同时删除物理文件");
        jdbcTemplate.update("DELETE FROM sys_todo WHERE todo_id = 880010");
    }

    @Test
    void taskCommentsRequireTodoAccess() throws Exception {
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, status, create_time, deleted) " +
                        "VALUES (9001, 'api-tech', ?, 'API 维修人', 1, NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password), status = 1, deleted = 0",
                passwordHash);
        jdbcTemplate.update("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (9001, 11)");
        jdbcTemplate.update("DELETE FROM sys_todo WHERE todo_id = 880011");
        insertTodo(880011, 1);
        String admin = login("admin").path("accessToken").asText();
        String tech = login("api-tech").path("accessToken").asText();

        MvcResult added = mockMvc.perform(post("/system/todo/comment")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"todoId\":880011,\"commentContent\":\"private comment\"}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode addBody = objectMapper.readTree(added.getResponse().getContentAsByteArray());
        assertEquals(200, addBody.path("code").asInt());
        long commentId = addBody.path("data").path("commentId").asLong();
        assertTrue(commentId > 0);

        MvcResult list = mockMvc.perform(get("/system/todo/comment/list")
                        .param("todoId", "880011")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(list));

        MvcResult count = mockMvc.perform(get("/system/todo/comment/count")
                        .param("todoId", "880011")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(count));

        MvcResult adminList = mockMvc.perform(get("/system/todo/comment/list")
                        .param("todoId", "880011")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode adminListBody = objectMapper.readTree(adminList.getResponse().getContentAsByteArray());
        assertEquals(200, adminListBody.path("code").asInt());
        assertTrue(adminListBody.path("data").size() >= 1);
        JsonNode firstComment = adminListBody.path("data").get(0);
        assertEquals("private comment", firstComment.path("commentContent").asText());
        assertFalse(firstComment.path("userName").asText().isBlank());

        mockMvc.perform(delete("/system/todo/comment/" + commentId)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        jdbcTemplate.update("DELETE FROM sys_todo WHERE todo_id = 880011");
    }

    @Test
    void formDataListSupportsExistingRows() throws Exception {
        jdbcTemplate.update("DELETE FROM form_data WHERE id = 990001");
        jdbcTemplate.update("INSERT INTO form_data (id, form_id, form_data, status, submit_time, create_time, deleted) " +
                "VALUES (990001, 1, '{}', 1, NOW(), NOW(), 0)");
        String token = login().path("accessToken").asText();

        MvcResult result = mockMvc.perform(get("/system/form-data/list")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(200, body.path("code").asInt());
        boolean found = false;
        for (JsonNode row : body.path("data").path("records")) {
            if (row.path("id").asLong() == 990001L) {
                found = true;
            }
        }
        assertTrue(found, "form-data list must return an existing row instead of failing on submit_type");

        jdbcTemplate.update("DELETE FROM form_data WHERE id = 990001");
    }

    @Test
    void todoTagsRequireTodoAccess() throws Exception {
        ensureApiTechUser();
        jdbcTemplate.update("DELETE FROM sys_todo WHERE todo_id = 880012");
        insertTodo(880012, 1);
        String admin = login("admin").path("accessToken").asText();
        String tech = login("api-tech").path("accessToken").asText();

        MvcResult created = mockMvc.perform(post("/system/todo/tag")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tagName\":\"private-tag\",\"tagColor\":\"#ff0000\",\"sort\":1}"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode createdBody = objectMapper.readTree(created.getResponse().getContentAsByteArray());
        assertEquals(200, createdBody.path("code").asInt());
        long tagId = createdBody.path("data").path("tagId").asLong();
        assertTrue(tagId > 0);

        mockMvc.perform(post("/system/todo/tag/todo/880012")
                        .header("Authorization", "Bearer " + admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("[" + tagId + "]"))
                .andExpect(status().isOk());

        MvcResult techTags = mockMvc.perform(get("/system/todo/tag/todo/880012")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(techTags));

        MvcResult techDetail = mockMvc.perform(get("/system/todo/tag/" + tagId)
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(403, resultCode(techDetail));

        MvcResult adminTags = mockMvc.perform(get("/system/todo/tag/todo/880012")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode adminTagsBody = objectMapper.readTree(adminTags.getResponse().getContentAsByteArray());
        assertEquals(200, adminTagsBody.path("code").asInt());
        assertTrue(adminTagsBody.path("data").size() >= 1);

        mockMvc.perform(delete("/system/todo/tag/" + tagId)
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk());
        jdbcTemplate.update("DELETE FROM sys_todo WHERE todo_id = 880012");
    }

    @Test
    void configLookupRequiresPermission() throws Exception {
        ensureApiTechUser();
        String tech = login("api-tech").path("accessToken").asText();

        mockMvc.perform(get("/system/config/configValue/any-key")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/system/config/configKey/any-key")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isForbidden());
    }

    @Test
    void messageStatsRequiresPermission() throws Exception {
        ensureApiTechUser();
        String tech = login("api-tech").path("accessToken").asText();
        mockMvc.perform(get("/system/message/stats")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isForbidden());

        String admin = login().path("accessToken").asText();
        MvcResult result = mockMvc.perform(get("/system/message/stats")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, objectMapper.readTree(result.getResponse().getContentAsByteArray())
                .path("code").asInt());
    }

    @Test
    void noticeReadStatsRequiresQueryPermission() throws Exception {
        ensureApiTechUser();
        String tech = login("api-tech").path("accessToken").asText();
        mockMvc.perform(get("/system/notice/stats/880099")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isForbidden());

        String admin = login().path("accessToken").asText();
        MvcResult result = mockMvc.perform(get("/system/notice/stats/880099")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(200, body.path("code").asInt());
        assertEquals(0, body.path("data").path("readCount").asInt());
        assertEquals(0, body.path("data").path("unreadCount").asInt());
    }

    @Test
    void disabledRoleOrMenuRevokesPermissionsOnExistingSession() throws Exception {
        ensureApiTechUser();
        String tech = login("api-tech").path("accessToken").asText();
        mockMvc.perform(get("/system/workorder/list")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk());

        String afterRoleDisabled = null;
        try {
            jdbcTemplate.update("UPDATE sys_role SET status = 0 WHERE role_id = 11");

            mockMvc.perform(get("/system/workorder/list")
                            .header("Authorization", "Bearer " + tech))
                    .andExpect(status().isForbidden());

            afterRoleDisabled = login("api-tech").path("accessToken").asText();
            mockMvc.perform(get("/system/workorder/list")
                            .header("Authorization", "Bearer " + afterRoleDisabled))
                    .andExpect(status().isForbidden());
        } finally {
            jdbcTemplate.update("UPDATE sys_role SET status = 1 WHERE role_id = 11");
        }

        mockMvc.perform(get("/system/workorder/list")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        // 停用期间登录的会话 roleIds 快照为空；角色恢复后无需重新登录即可自愈。
        mockMvc.perform(get("/system/workorder/list")
                        .header("Authorization", "Bearer " + afterRoleDisabled))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        String afterRoleEnabled = login("api-tech").path("accessToken").asText();
        mockMvc.perform(get("/system/workorder/list")
                        .header("Authorization", "Bearer " + afterRoleEnabled))
                .andExpect(status().isOk());

        try {
            jdbcTemplate.update("UPDATE sys_menu SET status = 0 WHERE menu_id = 3000");

            mockMvc.perform(get("/system/workorder/list")
                            .header("Authorization", "Bearer " + afterRoleEnabled))
                    .andExpect(status().isForbidden());
        } finally {
            jdbcTemplate.update("UPDATE sys_menu SET status = 1 WHERE menu_id = 3000");
        }

        mockMvc.perform(get("/system/workorder/list")
                        .header("Authorization", "Bearer " + afterRoleEnabled))
                .andExpect(status().isOk());
    }

    @Test
    void userTemplateRequiresPermission() throws Exception {
        ensureApiTechUser();
        String tech = login("api-tech").path("accessToken").asText();
        mockMvc.perform(get("/system/user/downloadTemplate")
                        .header("Authorization", "Bearer " + tech))
                .andExpect(status().isForbidden());

        String admin = login().path("accessToken").asText();
        MvcResult result = mockMvc.perform(get("/system/user/downloadTemplate")
                        .header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andReturn();
        byte[] bytes = result.getResponse().getContentAsByteArray();
        assertTrue(bytes.length > 2 && bytes[0] == 0x50 && bytes[1] == 0x4B,
                "user import template should be a valid xlsx (zip) payload");
    }

    @Test
    void todoPermissionFallbackUsesCurrentDatabasePermissions() throws Exception {
        ensureApiTechUser();
        Integer originalMenuStatus = jdbcTemplate.queryForObject(
                "SELECT status FROM sys_menu WHERE menu_id = 6311", Integer.class);
        jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = 6311");
        jdbcTemplate.update("DELETE FROM sys_todo WHERE todo_id = 880099");
        insertTodo(880099, 1);
        try {
            String tech = login("api-tech").path("accessToken").asText();
            MvcResult before = mockMvc.perform(get("/system/todo/attachment/list")
                            .param("todoId", "880099")
                            .header("Authorization", "Bearer " + tech))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(403, resultCode(before));

            jdbcTemplate.update("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (11, 6311)");
            String granted = login("api-tech").path("accessToken").asText();
            MvcResult allowed = mockMvc.perform(get("/system/todo/attachment/list")
                            .param("todoId", "880099")
                            .header("Authorization", "Bearer " + granted))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(200, resultCode(allowed));

            jdbcTemplate.update("UPDATE sys_menu SET status = 0 WHERE menu_id = 6311");
            MvcResult revoked = mockMvc.perform(get("/system/todo/attachment/list")
                            .param("todoId", "880099")
                            .header("Authorization", "Bearer " + granted))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(403, resultCode(revoked));

            jdbcTemplate.update("UPDATE sys_menu SET status = 1 WHERE menu_id = 6311");
            MvcResult restored = mockMvc.perform(get("/system/todo/attachment/list")
                            .param("todoId", "880099")
                            .header("Authorization", "Bearer " + granted))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(200, resultCode(restored));

            jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = 6311");
            MvcResult withoutGrant = mockMvc.perform(get("/system/todo/attachment/list")
                            .param("todoId", "880099")
                            .header("Authorization", "Bearer " + granted))
                    .andExpect(status().isOk())
                    .andReturn();
            assertEquals(403, resultCode(withoutGrant));
        } finally {
            jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = 11 AND menu_id = 6311");
            jdbcTemplate.update("UPDATE sys_menu SET status = ? WHERE menu_id = 6311", originalMenuStatus);
            jdbcTemplate.update("DELETE FROM sys_todo WHERE todo_id = 880099");
        }
    }

    @Test
    void uploadedAvatarUrlIsPubliclyServed() throws Exception {
        String token = login().path("accessToken").asText();
        byte[] image = "avatar-image".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile(
                "file", "avatar-test.png", "image/png", image);

        MvcResult uploaded = mockMvc.perform(multipart("/system/user/avatar")
                        .file(file)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(uploaded.getResponse().getContentAsByteArray());
        assertEquals(200, body.path("code").asInt());
        String avatarUrl = body.path("data").asText();
        assertTrue(avatarUrl.matches("/uploads/avatar/1/[0-9a-f]{32}\\.png"));

        MvcResult served = mockMvc.perform(get(avatarUrl))
                .andExpect(status().isOk())
                .andReturn();
        assertArrayEquals(image, served.getResponse().getContentAsByteArray());

        Path stored = Path.of(System.getProperty("java.io.tmpdir"), "micro-platform-test-uploads")
                .resolve(avatarUrl.substring("/uploads/".length()));
        Files.deleteIfExists(stored);
        jdbcTemplate.update("UPDATE sys_user SET avatar = NULL WHERE user_id = 1");
    }

    private void ensureApiTechUser() {
        String passwordHash = jdbcTemplate.queryForObject(
                "SELECT password FROM sys_user WHERE username = 'admin'", String.class);
        jdbcTemplate.update("INSERT INTO sys_user (user_id, username, password, nickname, status, create_time, deleted) " +
                        "VALUES (9001, 'api-tech', ?, 'API 维修人', 1, NOW(), 0) " +
                        "ON DUPLICATE KEY UPDATE password = VALUES(password), status = 1, deleted = 0",
                passwordHash);
        jdbcTemplate.update("INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (9001, 11)");
    }

    private void insertTodo(long id, long userId) {
        jdbcTemplate.update("INSERT INTO sys_todo (todo_id, user_id, todo_title, priority, status, create_time, deleted) " +
                "VALUES (?, ?, ?, 1, 0, NOW(), 0)", id, userId, "todo-" + id);
    }

    private int todoStatus(long id) {
        return jdbcTemplate.queryForObject("SELECT status FROM sys_todo WHERE todo_id = ?", Integer.class, id);
    }

    private int resultCode(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).path("code").asInt();
    }

    private JsonNode workOrderStats(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/workorder/stats")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(200, body.path("code").asInt());
        return body.path("data");
    }

    private long workOrderListTotal(String token, String status) throws Exception {
        var request = get("/system/workorder/list")
                .param("pageNum", "1")
                .param("pageSize", "1")
                .header("Authorization", "Bearer " + token);
        if (status != null) {
            request.param("status", status);
        }
        MvcResult result = mockMvc.perform(request)
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        assertEquals(200, body.path("code").asInt());
        return body.path("data").path("total").asLong();
    }

    private JsonNode login() throws Exception {
        return login("admin");
    }

    private boolean workOrderListContains(String token, long workOrderId) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/workorder/list")
                        .param("pageNum", "1")
                        .param("pageSize", "100")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode body = objectMapper.readTree(result.getResponse().getContentAsString());
        assertEquals(200, body.path("code").asInt());
        for (JsonNode record : body.path("data").path("records")) {
            if (record.path("workOrderId").asLong() == workOrderId) {
                return true;
            }
        }
        return false;
    }

    private JsonNode userList(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/system/user/list")
                        .param("pageNum", "1")
                        .param("pageSize", "100")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private JsonNode login(String username) throws Exception {
        return loginWithPassword(username, "admin123");
    }

    private JsonNode loginWithPassword(String username, String password) throws Exception {
        MvcResult captcha = mockMvc.perform(get("/auth/captcha"))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode captchaData = objectMapper.readTree(captcha.getResponse().getContentAsString()).path("data");
        String captchaKey = captchaData.path("captchaKey").asText();
        String raw = stringRedisTemplate.opsForValue().get("captcha:" + captchaKey);
        String captchaCode = objectMapper.readValue(raw, String.class);

        String body = objectMapper.createObjectNode()
                .put("username", username)
                .put("password", password)
                .put("captchaKey", captchaKey)
                .put("captchaCode", captchaCode)
                .toString();
        MvcResult login = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(login.getResponse().getContentAsString()).path("data");
    }
}
