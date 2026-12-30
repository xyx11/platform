package com.micro.platform.system.config;

import com.micro.platform.system.mapper.SysUserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StpInterfaceImplTest {

    @Mock
    private SysUserMapper userMapper;

    @InjectMocks
    private StpInterfaceImpl stpInterface;

    @Test
    void adminRoleGetsWildcardPermission() {
        when(userMapper.selectRoleCodesByUserId(1L)).thenReturn(List.of("admin"));
        assertEquals(List.of("*"), stpInterface.getPermissionList(1L, "login"));
    }

    @Test
    void normalUserGetsDatabasePermissions() {
        when(userMapper.selectRoleCodesByUserId(2L)).thenReturn(List.of("technician"));
        when(userMapper.selectPermissionsByUserId(2L)).thenReturn(List.of("workorder:query", "workorder:start"));
        assertEquals(List.of("workorder:query", "workorder:start"),
                stpInterface.getPermissionList(2L, "login"));
    }

    @Test
    void unknownLoginIdGetsNothing() {
        assertTrue(stpInterface.getPermissionList("not-a-number", "login").isEmpty());
        assertTrue(stpInterface.getRoleList(null, "login").isEmpty());
    }
}
