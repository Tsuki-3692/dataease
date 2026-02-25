package io.dataease.permissions.manage;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.dataease.permissions.dao.auto.entity.PerRolePermission;
import io.dataease.permissions.dao.auto.mapper.PerRolePermissionMapper;
import jakarta.annotation.Resource;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class RolePermissionManage {

    @Resource
    private PerRolePermissionMapper perRolePermissionMapper;

    public List<String> listPermissionsByRoleIds(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return new ArrayList<>();
        }
        QueryWrapper<PerRolePermission> wrapper = new QueryWrapper<>();
        wrapper.in("rid", roleIds);
        return perRolePermissionMapper.selectList(wrapper).stream()
                .map(PerRolePermission::getPermission)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
    }

    public List<String> listPermissionsByRole(Long rid) {
        QueryWrapper<PerRolePermission> wrapper = new QueryWrapper<>();
        wrapper.eq("rid", rid);
        return perRolePermissionMapper.selectList(wrapper).stream()
                .map(PerRolePermission::getPermission)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
    }

    public void saveRolePermissions(Long rid, List<String> permissions) {
        QueryWrapper<PerRolePermission> wrapper = new QueryWrapper<>();
        wrapper.eq("rid", rid);
        perRolePermissionMapper.delete(wrapper);
        if (CollectionUtils.isEmpty(permissions)) {
            return;
        }
        for (String permission : permissions) {
            if (StringUtils.isBlank(permission)) {
                continue;
            }
            PerRolePermission rolePermission = new PerRolePermission();
            rolePermission.setRid(rid);
            rolePermission.setPermission(permission);
            rolePermission.setBusiFlag(null);
            perRolePermissionMapper.insert(rolePermission);
        }
    }

    public boolean hasPermission(List<String> permissions, String permission, String busiFlag) {
        if (CollectionUtils.isEmpty(permissions)) {
            return false;
        }
        if (permissions.contains("*")) {
            return true;
        }
        List<String> candidates = new ArrayList<>();
        if (StringUtils.isNotBlank(busiFlag)) {
            candidates.add(busiFlag + ":" + permission);
        }
        candidates.add(permission);
        if (candidates.stream().anyMatch(permissions::contains)) {
            return true;
        }
        if (StringUtils.endsWith(permission, ":read")) {
            String managePermission = permission.substring(0, permission.length() - 5) + ":manage";
            if (permissions.contains(managePermission)) {
                return true;
            }
            if (StringUtils.isNotBlank(busiFlag)) {
                return permissions.contains(busiFlag + ":" + managePermission);
            }
        }
        return false;
    }
}
