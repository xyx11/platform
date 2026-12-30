# ADR 0013：会话可观测与单点登录策略

日期：2026-11-28
状态：已采纳（v0.14.0）

## 背景

在线用户页面此前扫描 `satoken:*` 并按错误方式解析 token，实际返回空列表；登录会话也没有写入浏览器/IP/登录时间等元数据。私有化客户需要知道谁在线、能强制下线，并可能要求同账号单点登录。

## 决策

1. **使用 Sa-Token API 检索 token**：`searchTokenValue` 返回的是带前缀的 Redis key，需去掉 `Authorization:login:token:` 后才是 token；再通过 `getLoginIdByToken` 获取 loginId，最后取 login session。
2. **登录时写入会话元数据**：用户名、昵称、IP、归属地、浏览器、OS、登录时间、角色。
3. **强制下线按 token**：使用 `logoutByTokenValue`，避免把 token 当 loginId 导致误踢/无效。
4. **会话策略可配置**：`SA_TOKEN_IS_CONCURRENT`、`SA_TOKEN_IS_SHARE`、`SA_TOKEN_MAX_LOGIN_COUNT`；默认保持多端登录，严格单点由客户显式开启。
5. **列表上限 1000**：当前私有化规模足够；分页/游标后续。

## 后果

- 在线用户页面恢复可用，且能看到完整登录信息。
- 单点登录是配置项，不改变默认行为。
- 会话注销/踢出仍依赖 Redis；Redis 不可用时登录本身也不可用。
- 被踢下线的具体原因前端尚未区分。

## 备选方案

- **直接扫 Redis key**：依赖内部 key 格式，已证明不可靠，否决。
- **在 Redis 维护在线 token Set**：需要处理过期/踢出同步，复杂度高，推迟。
- **默认单点登录**：会改变客户现有使用习惯，不做默认。
