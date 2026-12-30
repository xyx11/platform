package com.micro.platform.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.micro.platform.system.entity.SysTodo;
import org.apache.ibatis.annotations.Mapper;

/**
 * 待办事项 Mapper 接口
 */
@Mapper
public interface SysTodoMapper extends BaseMapper<SysTodo> {
}
