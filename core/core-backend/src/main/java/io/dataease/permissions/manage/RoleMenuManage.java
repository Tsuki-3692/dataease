package io.dataease.permissions.manage;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import io.dataease.permissions.dao.auto.entity.PerRoleMenu;
import io.dataease.permissions.dao.auto.mapper.PerRoleMenuMapper;
import jakarta.annotation.Resource;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Component
public class RoleMenuManage {

    @Resource
    private PerRoleMenuMapper perRoleMenuMapper;

    public List<Long> listMenuIdsByRoleIds(List<Long> roleIds) {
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

    public List<Long> listMenuIdsByRole(Long rid) {
        QueryWrapper<PerRoleMenu> wrapper = new QueryWrapper<>();
        wrapper.eq("rid", rid);
        return perRoleMenuMapper.selectList(wrapper).stream()
                .map(PerRoleMenu::getMenuId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    public void saveRoleMenus(Long rid, List<Long> menuIds) {
        QueryWrapper<PerRoleMenu> wrapper = new QueryWrapper<>();
        wrapper.eq("rid", rid);
        perRoleMenuMapper.delete(wrapper);
        if (CollectionUtils.isEmpty(menuIds)) {
            return;
        }
        for (Long menuId : menuIds) {
            PerRoleMenu roleMenu = new PerRoleMenu();
            roleMenu.setRid(rid);
            roleMenu.setMenuId(menuId);
            perRoleMenuMapper.insert(roleMenu);
        }
    }
}
