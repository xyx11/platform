package com.micro.platform.auth.password;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.micro.platform.auth.security.AuthSecurityProperties;
import com.micro.platform.common.core.exception.BusinessException;
import com.micro.platform.system.mapper.SysPasswordHistoryMapper;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 密码历史：禁止复用最近 N 次密码，并清理超出保留数量的旧记录。
 */
@Service
public class PasswordHistoryService {

    private static final BCryptPasswordEncoder ENCODER = new BCryptPasswordEncoder();

    private final SysPasswordHistoryMapper historyMapper;
    private final AuthSecurityProperties properties;

    public PasswordHistoryService(SysPasswordHistoryMapper historyMapper,
                                  AuthSecurityProperties properties) {
        this.historyMapper = historyMapper;
        this.properties = properties;
    }

    public void checkNotReused(Long userId, String rawPassword, String currentHash) {
        if (userId == null || rawPassword == null) {
            return;
        }
        if (currentHash != null && !currentHash.isBlank() && ENCODER.matches(rawPassword, currentHash)) {
            throw new BusinessException(400, "新密码不能与当前密码相同");
        }
        int count = Math.max(1, properties.getPasswordHistoryCount());
        List<SysPasswordHistory> history = historyMapper.selectList(
                new LambdaQueryWrapper<SysPasswordHistory>()
                        .eq(SysPasswordHistory::getUserId, userId)
                        .orderByDesc(SysPasswordHistory::getCreateTime)
                        .last("LIMIT " + count));
        for (SysPasswordHistory item : history) {
            if (ENCODER.matches(rawPassword, item.getPasswordHash())) {
                throw new BusinessException(400, "新密码不能复用最近 " + count + " 次历史密码");
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void record(Long userId, String encodedPassword) {
        if (userId == null || encodedPassword == null) {
            return;
        }
        SysPasswordHistory history = new SysPasswordHistory();
        history.setUserId(userId);
        history.setPasswordHash(encodedPassword);
        history.setCreateTime(LocalDateTime.now());
        historyMapper.insert(history);

        int keep = Math.max(1, properties.getPasswordHistoryCount());
        List<SysPasswordHistory> all = historyMapper.selectList(
                new LambdaQueryWrapper<SysPasswordHistory>()
                        .eq(SysPasswordHistory::getUserId, userId)
                        .orderByDesc(SysPasswordHistory::getCreateTime));
        for (int i = keep; i < all.size(); i++) {
            historyMapper.deleteById(all.get(i).getId());
        }
    }
}
