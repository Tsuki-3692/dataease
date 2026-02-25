package io.dataease.permissions.dao.auto.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import io.dataease.permissions.dao.auto.entity.PerRolePermission;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PerRolePermissionMapper extends BaseMapper<PerRolePermission> {
}
