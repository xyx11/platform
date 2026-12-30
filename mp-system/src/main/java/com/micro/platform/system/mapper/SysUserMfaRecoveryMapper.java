package com.micro.platform.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.micro.platform.auth.mfa.SysUserMfaRecovery;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserMfaRecoveryMapper extends BaseMapper<SysUserMfaRecovery> {
}
