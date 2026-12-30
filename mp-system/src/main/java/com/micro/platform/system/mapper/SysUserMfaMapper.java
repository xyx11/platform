package com.micro.platform.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.micro.platform.auth.mfa.SysUserMfa;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface SysUserMfaMapper extends BaseMapper<SysUserMfa> {
}
