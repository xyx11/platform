# MP Job - 定时任务调度

`mp-job` 模块提供定时任务调度功能，基于 Quartz/Spring Task 实现。

## 目录结构

```
mp-job/
├── src/main/java/com/micro/platform/job/
│   ├── controller/
│   │   └── SysJobController.java      # 任务管理接口
│   ├── service/
│   │   ├── ISysJobService.java        # 任务服务
│   │   └── ISysJobLogService.java     # 任务日志服务
│   ├── mapper/
│   │   ├── SysJobMapper.java
│   │   └── SysJobLogMapper.java
│   ├── entity/
│   │   ├── SysJob.java                # 任务实体
│   │   └── SysJobLog.java             # 任务日志实体
│   ├── task/
│   │   └── JobTask.java               # 任务执行器
│   └── JobApplication.java
└── src/main/resources/
    ├── application.yml
    └── mapper/
        ├── SysJobMapper.xml
        └── SysJobLogMapper.xml
```

## 功能特性

### 1. 任务管理

| 功能 | 接口 | 说明 |
|------|------|------|
| 任务列表 | GET /system/job/list | 分页查询任务 |
| 任务详情 | GET /system/job/{id} | 获取任务详情 |
| 新增任务 | POST /system/job | 创建任务 |
| 修改任务 | PUT /system/job | 更新任务 |
| 删除任务 | DELETE /system/job/{ids} | 批量删除 |
| 立即执行 | POST /system/job/run | 立即执行一次 |
| 暂停任务 | POST /system/job/stop | 暂停任务 |
| 启动任务 | POST /system/job/start | 启动任务 |

---

### 2. 任务实体

```java
@Table(name = "sys_job")
public class SysJob {
    @Id
    private Long jobId;
    private String jobName;           // 任务名称
    private String jobGroup;          // 任务分组
    private String invokeTarget;      // 调用目标
    private String cronExpression;    // Cron 表达式
    private String misfirePolicy;     // 执行策略
    private Integer status;           // 状态 (0 正常 1 暂停)
    private String createTime;        // 创建时间
}
```

---

### 3. Cron 表达式

Cron 表达式格式：`秒 分 时 日 月 周`

| 字段 | 允许值 | 允许特殊字符 |
|------|--------|--------------|
| 秒 | 0-59 | , - * / |
| 分 | 0-59 | , - * / |
| 时 | 0-23 | , - * / |
| 日 | 1-31 | , - * ? / L W |
| 月 | 1-12 | , - * / |
| 周 | 1-7 | , - * ? / L # |

### 常用示例

| 表达式 | 说明 |
|--------|------|
| `0 0 12 * * ?` | 每天 12 点执行 |
| `0 0/5 14 * * ?` | 每天 14 点到 15 点，每 5 分钟执行 |
| `0 0 10 15 * ?` | 每月 15 日 10 点执行 |
| `0 0 22 * * 1-5` | 周一到周五 22 点执行 |
| `0 0 1 ? * 6L` | 每月最后一个星期五 1 点执行 |
| `0 0 12 1/3 * ?` | 每 3 天的 12 点执行 |

---

### 4. 任务执行器

```java
@Component("jobTask")
public class JobTask {

    /**
     * 执行有参数方法
     * @param params 参数
     */
    public void execute(String params) {
        System.out.println("执行任务，参数：" + params);
        // 业务逻辑
    }

    /**
     * 执行无参数方法
     */
    public void execute() {
        System.out.println("执行任务");
        // 业务逻辑
    }
}
```

---

### 5. 任务调用目标

调用目标格式：`Bean 名称。方法名 (参数)`

| 调用类型 | 示例 |
|----------|------|
| 无参数 | `jobTask.execute` |
| 有参数 | `jobTask.execute('params')` |
| 多参数 | `jobTask.execute('param1', 'param2')` |

---

### 6. 执行策略

| 策略 | 说明 |
|------|------|
| 立即执行 | 错过的任务立即执行一次 |
| 放弃执行 | 错过任务后不执行 |
| 触发一次 | 错过任务后触发一次执行 |

---

## 使用示例

### 1. 创建定时任务

```java
SysJob job = new SysJob();
job.setJobName("用户数据清理");
job.setJobGroup("system");
job.setInvokeTarget("jobTask.cleanUserData");
job.setCronExpression("0 0 2 * * ?");  // 每天凌晨 2 点执行
job.setMisfirePolicy(SysJob.MISFIRE_DEFAULT);
job.setStatus(SysJob.STATUS_NORMAL);

jobService.addJob(job);
```

### 2. 立即执行任务

```java
// 立即执行一次
jobService.runJob(jobId);
```

### 3. 暂停/启动任务

```java
// 暂停任务
jobService.stopJob(jobId);

// 启动任务
jobService.startJob(jobId);
```

---

## 任务日志

### 日志实体

```java
@Table(name = "sys_job_log")
public class SysJobLog {
    @Id
    private Long jobLogId;
    private Long jobId;               // 任务 ID
    private String jobName;           // 任务名称
    private String jobGroup;          // 任务分组
    private String invokeTarget;      // 调用目标
    private Date jobTime;             // 执行时间
    private Long jobMessage;          // 执行信息
    private String status;            // 执行状态
    private String exceptionInfo;     // 异常信息
    private Date createTime;          // 创建时间
}
```

### 查询任务日志

```http
GET /system/jobLog/list?jobId=1&pageNum=1&pageSize=10
```

---

## 配置说明

### application.yml

```yaml
spring:
  quartz:
    job-store-type: jdbc
    jdbc:
      initialize-schema: never
    properties:
      org:
        quartz:
          scheduler:
            instanceName: MicroPlatformScheduler
            instanceId: AUTO
          jobStore:
            class: org.springframework.scheduling.quartz.LocalDataSourceJobStore
            driverDelegateClass: org.quartz.impl.jdbcjobstore.StdJDBCDelegate
            tablePrefix: QRTZ_
            isClustered: true
            clusterCheckinInterval: 10000
          threadPool:
            class: org.quartz.simpl.SimpleThreadPool
            threadCount: 10
            threadPriority: 5
```

---

## 注意事项

1. **集群部署**: 多实例部署时，确保 `isClustered: true`，避免重复执行
2. **数据库表**: 需要初始化 Quartz 的 11 张表
3. **时区**: 确保服务器时区一致，避免执行时间偏差
4. **异常处理**: 任务执行异常会记录到日志，不会影响其他任务

---

## 相关文档

- [定时任务使用指南](../docs/guide/scheduled-tasks.md)
- [Quartz 官方文档](http://www.quartz-scheduler.org/)
- [Spring Task 官方文档](https://docs.spring.io/spring-framework/docs/current/reference/html/integration.html#scheduling)