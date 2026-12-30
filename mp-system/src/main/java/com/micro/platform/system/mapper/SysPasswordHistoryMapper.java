package com.micro.platform.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.micro.platform.auth.password.SysPasswordHistory;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysPasswordHistoryMapper extends BaseMapper<SysPasswordHistory> {
}
