package io.dataease.permissions.manage;

import io.dataease.auth.bo.TokenUserBO;
import io.dataease.menu.dao.auto.entity.CoreMenu;
import io.dataease.utils.AuthUtils;
import jakarta.annotation.Resource;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class MenuRoleFilter {

    @Resource
    private RoleManage roleManage;
    @Resource
    private RoleMenuManage roleMenuManage;

    public List<CoreMenu> filter(List<CoreMenu> coreMenus) {
        TokenUserBO user = AuthUtils.getUser();
        if (user == null || AuthUtils.isSysAdmin(user.getUserId())) {
            return coreMenus;
        }
        List<Long> roleIds = roleManage.roleIdsForUser(user.getUserId());
        List<Long> allowedMenuIds = roleMenuManage.listMenuIdsByRoleIds(roleIds);
        if (CollectionUtils.isEmpty(allowedMenuIds)) {
            return filterByAuthFlag(coreMenus, new HashSet<>());
        }
        return filterByAuthFlag(coreMenus, new HashSet<>(allowedMenuIds));
    }

    private List<CoreMenu> filterByAuthFlag(List<CoreMenu> coreMenus, Set<Long> allowedMenuIds) {
        Map<Long, CoreMenu> menuMap = coreMenus.stream()
                .collect(Collectors.toMap(CoreMenu::getId, item -> item, (a, b) -> a));
        Set<Long> keepIds = new HashSet<>();
        for (CoreMenu menu : coreMenus) {
            boolean keep = Boolean.FALSE.equals(menu.getAuth()) || allowedMenuIds.contains(menu.getId());
            if (!keep) {
                continue;
            }
            Long currentId = menu.getId();
            while (currentId != null && menuMap.containsKey(currentId)) {
                if (keepIds.contains(currentId)) {
                    break;
                }
                keepIds.add(currentId);
                currentId = menuMap.get(currentId).getPid();
            }
        }
        if (keepIds.isEmpty()) {
            return new ArrayList<>();
        }
        return coreMenus.stream().filter(menu -> keepIds.contains(menu.getId())).collect(Collectors.toList());
    }
}
