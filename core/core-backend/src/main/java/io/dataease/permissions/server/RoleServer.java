package io.dataease.permissions.server;

import io.dataease.api.permissions.role.api.RoleApi;
import io.dataease.api.permissions.role.dto.*;
import io.dataease.api.permissions.role.vo.ExternalUserVO;
import io.dataease.api.permissions.role.vo.RoleDetailVO;
import io.dataease.api.permissions.role.vo.RoleVO;
import io.dataease.model.KeywordRequest;
import io.dataease.permissions.dto.RoleMenuEditor;
import io.dataease.permissions.dto.RolePermissionEditor;
import io.dataease.permissions.manage.RoleManage;
import io.dataease.permissions.manage.RoleMenuManage;
import io.dataease.permissions.manage.RolePermissionManage;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/role")
public class RoleServer implements RoleApi {

    @Resource
    private RoleManage roleManage;
    @Resource
    private RoleMenuManage roleMenuManage;
    @Resource
    private RolePermissionManage rolePermissionManage;

    @Override
    public List<RoleVO> query(KeywordRequest request) {
        return roleManage.query(request);
    }

    @Override
    public Long create(RoleCreator creator) {
        return roleManage.create(creator);
    }

    @Override
    public void edit(RoleEditor editor) {
        roleManage.edit(editor);
    }

    @Override
    public void mountUser(MountUserRequest request) {
        roleManage.mountUser(request);
    }

    @Override
    public void mountExternalUser(MountExternalUserRequest request) {
        // 暂不支持组织外用户
    }

    @Override
    public ExternalUserVO searchExternalUser(String keyword) {
        return new ExternalUserVO();
    }

    @Override
    public void unMountUser(UnmountUserRequest request) {
        roleManage.unMountUser(request);
    }

    @Override
    public List<RoleVO> optionForUser(RoleRequest request) {
        return roleManage.query(request);
    }

    @Override
    public List<RoleVO> selectedForUser(RoleRequest request) {
        return roleManage.rolesForUser(request);
    }

    @Override
    public RoleDetailVO detail(Long rid) {
        return roleManage.detail(rid);
    }

    @Override
    public void delete(Long rid) {
        roleManage.delete(rid);
    }

    @Override
    public Integer beforeUnmountInfo(UnmountUserRequest request) {
        return 0;
    }

    @Override
    public void copy(RoleCopyRequest request) {
        RoleDetailVO source = roleManage.detail(request.getCopyId());
        if (source == null) {
            return;
        }
        RoleCreator creator = new RoleCreator();
        creator.setName(request.getName());
        creator.setTypeCode(source.getTypeCode());
        creator.setDesc(request.getDesc());
        Long newRoleId = roleManage.create(creator);
        List<Long> menuIds = roleMenuManage.listMenuIdsByRole(request.getCopyId());
        roleMenuManage.saveRoleMenus(newRoleId, menuIds);
        List<String> permissions = rolePermissionManage.listPermissionsByRole(request.getCopyId());
        rolePermissionManage.saveRolePermissions(newRoleId, permissions);
    }

    @Override
    public List<RoleVO> byCurOrg(KeywordRequest request) {
        return roleManage.query(request);
    }

    @Override
    public List<RoleVO> queryWithOid(Long oid) {
        return roleManage.query(new KeywordRequest());
    }

    @GetMapping("/menu/{rid}")
    public List<Long> menuIds(@PathVariable("rid") Long rid) {
        return roleMenuManage.listMenuIdsByRole(rid);
    }

    @PostMapping("/menu/save")
    public void saveMenus(@RequestBody RoleMenuEditor editor) {
        roleMenuManage.saveRoleMenus(editor.getRid(), editor.getMenuIds());
    }

    @GetMapping("/permission/{rid}")
    public List<String> permissions(@PathVariable("rid") Long rid) {
        return rolePermissionManage.listPermissionsByRole(rid);
    }

    @PostMapping("/permission/save")
    public void savePermissions(@RequestBody RolePermissionEditor editor) {
        rolePermissionManage.saveRolePermissions(editor.getRid(), editor.getPermissions());
    }
}
