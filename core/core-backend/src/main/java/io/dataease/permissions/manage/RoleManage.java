package io.dataease.permissions.manage;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.dataease.api.permissions.role.dto.*;
import io.dataease.api.permissions.role.vo.RoleDetailVO;
import io.dataease.api.permissions.role.vo.RoleVO;
import io.dataease.exception.DEException;
import io.dataease.model.KeywordRequest;
import io.dataease.permissions.dao.auto.entity.PerRole;
import io.dataease.permissions.dao.auto.entity.PerRoleMenu;
import io.dataease.permissions.dao.auto.entity.PerUserRole;
import io.dataease.menu.dao.auto.entity.CoreMenu;
import io.dataease.menu.dao.auto.mapper.CoreMenuMapper;
import io.dataease.permissions.dao.auto.entity.PerRolePermission;
import io.dataease.permissions.dao.auto.mapper.PerRoleMapper;
import io.dataease.permissions.dao.auto.mapper.PerRoleMenuMapper;
import io.dataease.permissions.dao.auto.mapper.PerRolePermissionMapper;
import io.dataease.permissions.dao.auto.mapper.PerUserRoleMapper;
import io.dataease.utils.AuthUtils;
import jakarta.annotation.Resource;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class RoleManage {

    @Resource
    private PerRoleMapper perRoleMapper;
    @Resource
    private PerUserRoleMapper perUserRoleMapper;
    @Resource
    private PerRoleMenuMapper perRoleMenuMapper;
    @Resource
    private PerRolePermissionMapper perRolePermissionMapper;
    @Resource
    private CoreMenuMapper coreMenuMapper;

    public List<RoleVO> query(KeywordRequest request) {
        QueryWrapper<PerRole> wrapper = new QueryWrapper<>();
        if (request != null && StringUtils.isNotBlank(request.getKeyword())) {
            wrapper.like("name", request.getKeyword());
        }
        List<PerRole> roles = perRoleMapper.selectList(wrapper);
        return roles.stream().map(this::toRoleVO).collect(Collectors.toList());
    }

    public Long create(RoleCreator creator) {
        PerRole role = new PerRole();
        role.setName(creator.getName());
        role.setTypeCode(creator.getTypeCode());
        role.setDescription(creator.getDesc());
        role.setReadonly(false);
        role.setRoot(false);
        long now = System.currentTimeMillis();
        role.setCreateTime(now);
        role.setUpdateTime(now);
        perRoleMapper.insert(role);
        return role.getId();
    }

    public void edit(RoleEditor editor) {
        PerRole role = perRoleMapper.selectById(editor.getId());
        if (role == null) {
            DEException.throwException("角色不存在");
        }
        if (Boolean.TRUE.equals(role.getReadonly())) {
            DEException.throwException("系统角色不可编辑");
        }
        role.setName(editor.getName());
        role.setDescription(editor.getDesc());
        role.setUpdateTime(System.currentTimeMillis());
        perRoleMapper.updateById(role);
    }

    public void delete(Long rid) {
        PerRole role = perRoleMapper.selectById(rid);
        if (role == null) {
            return;
        }
        if (Boolean.TRUE.equals(role.getReadonly())) {
            DEException.throwException("系统角色不可删除");
        }
        perRoleMapper.deleteById(rid);
        perUserRoleMapper.delete(new QueryWrapper<PerUserRole>().eq("rid", rid));
        perRoleMenuMapper.delete(new QueryWrapper<PerRoleMenu>().eq("rid", rid));
        perRolePermissionMapper.delete(new QueryWrapper<PerRolePermission>().eq("rid", rid));
    }

    public RoleDetailVO detail(Long rid) {
        PerRole role = perRoleMapper.selectById(rid);
        if (role == null) {
            return null;
        }
        RoleDetailVO detail = new RoleDetailVO();
        detail.setId(role.getId());
        detail.setName(role.getName());
        detail.setTypeCode(role.getTypeCode());
        detail.setDesc(role.getDescription());
        return detail;
    }

    public void mountUser(MountUserRequest request) {
        if (CollectionUtils.isEmpty(request.getUids())) {
            return;
        }
        List<Long> uids = request.getUids();
        Long rid = request.getRid();
        QueryWrapper<PerUserRole> wrapper = new QueryWrapper<>();
        wrapper.eq("rid", rid).in("uid", uids);
        List<PerUserRole> existing = perUserRoleMapper.selectList(wrapper);
        List<Long> exists = existing.stream().map(PerUserRole::getUid).collect(Collectors.toList());
        List<PerUserRole> inserts = new ArrayList<>();
        long now = System.currentTimeMillis();
        for (Long uid : uids) {
            if (exists.contains(uid)) {
                continue;
            }
            PerUserRole userRole = new PerUserRole();
            userRole.setUid(uid);
            userRole.setRid(rid);
            if (AuthUtils.getUser() != null) {
                userRole.setOid(AuthUtils.getUser().getDefaultOid());
            }
            userRole.setCreateTime(now);
            inserts.add(userRole);
        }
        for (PerUserRole item : inserts) {
            perUserRoleMapper.insert(item);
        }
    }

    public void unMountUser(UnmountUserRequest request) {
        QueryWrapper<PerUserRole> wrapper = new QueryWrapper<>();
        wrapper.eq("rid", request.getRid()).eq("uid", request.getUid());
        perUserRoleMapper.delete(wrapper);
    }

    public List<RoleVO> rolesForUser(RoleRequest request) {
        List<Long> roleIds = roleIdsForUser(request.getUid());
        if (CollectionUtils.isEmpty(roleIds)) {
            return new ArrayList<>();
        }
        List<PerRole> roles = perRoleMapper.selectBatchIds(roleIds);
        return roles.stream().map(this::toRoleVO).collect(Collectors.toList());
    }

    public List<Long> roleIdsForUser(Long uid) {
        if (uid == null) {
            return new ArrayList<>();
        }
        QueryWrapper<PerUserRole> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", uid);
        if (AuthUtils.getUser() != null
                && Objects.equals(uid, AuthUtils.getUser().getUserId())
                && AuthUtils.getUser().getDefaultOid() != null) {
            Long oid = AuthUtils.getUser().getDefaultOid();
            wrapper.and(q -> q.eq("oid", oid).or().isNull("oid"));
        }
        List<PerUserRole> userRoles = perUserRoleMapper.selectList(wrapper);
        return userRoles.stream().map(PerUserRole::getRid).distinct().collect(Collectors.toList());
    }

    public List<Long> menuIdsForRoles(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return new ArrayList<>();
        }
        QueryWrapper<PerRoleMenu> wrapper = new QueryWrapper<>();
        wrapper.in("rid", roleIds);
        return perRoleMenuMapper.selectList(wrapper).stream()
                .map(PerRoleMenu::getMenuId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    public boolean hasSysSettingMenu(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return false;
        }
        List<Long> menuIds = menuIdsForRoles(roleIds);
        if (CollectionUtils.isEmpty(menuIds)) {
            return false;
        }
        QueryWrapper<CoreMenu> wrapper = new QueryWrapper<>();
        wrapper.in("id", menuIds);
        List<CoreMenu> menus = coreMenuMapper.selectList(wrapper);
        return menus.stream().anyMatch(menu -> {
            String path = menu.getPath();
            return StringUtils.startsWith(path, "/sys-setting") || StringUtils.startsWith(path, "sys-setting");
        });
    }

    private RoleVO toRoleVO(PerRole role) {
        RoleVO vo = new RoleVO();
        vo.setId(role.getId());
        vo.setName(role.getName());
        vo.setReadonly(Boolean.TRUE.equals(role.getReadonly()));
        vo.setRoot(Boolean.TRUE.equals(role.getRoot()));
        return vo;
    }
}
