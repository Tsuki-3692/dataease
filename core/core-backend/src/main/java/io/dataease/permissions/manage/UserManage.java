package io.dataease.permissions.manage;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.dataease.api.permissions.role.dto.UserRequest;
import io.dataease.api.permissions.role.vo.RoleVO;
import io.dataease.api.permissions.user.dto.UserCreator;
import io.dataease.api.permissions.user.dto.UserEditor;
import io.dataease.api.permissions.user.dto.UserGridRequest;
import io.dataease.api.permissions.user.vo.UserFormVO;
import io.dataease.api.permissions.user.vo.UserGridRoleItem;
import io.dataease.api.permissions.user.vo.UserGridVO;
import io.dataease.api.permissions.user.vo.UserItemVO;
import io.dataease.exception.DEException;
import io.dataease.auth.config.SubstituleLoginConfig;
import io.dataease.utils.AuthUtils;
import io.dataease.permissions.dao.auto.entity.PerRole;
import io.dataease.permissions.dao.auto.entity.PerUser;
import io.dataease.permissions.dao.auto.entity.PerUserRole;
import io.dataease.permissions.dao.auto.mapper.PerRoleMapper;
import io.dataease.permissions.dao.auto.mapper.PerUserMapper;
import io.dataease.permissions.dao.auto.mapper.PerUserRoleMapper;
import io.dataease.utils.RsaUtils;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import io.dataease.utils.Md5Utils;

import jakarta.annotation.Resource;
import java.util.*;
import java.util.stream.Collectors;

@Component
public class UserManage {

    @Resource
    private PerUserMapper perUserMapper;
    @Resource
    private PerUserRoleMapper perUserRoleMapper;
    @Resource
    private PerRoleMapper perRoleMapper;

    public IPage<UserGridVO> pager(int goPage, int pageSize, UserGridRequest request) {
        Page<PerUser> page = new Page<>(goPage, pageSize);
        QueryWrapper<PerUser> wrapper = new QueryWrapper<>();
        if (request != null && StringUtils.isNotBlank(request.getKeyword())) {
            String keyword = request.getKeyword();
            wrapper.and(q -> q.like("account", keyword)
                    .or().like("name", keyword)
                    .or().like("email", keyword)
                    .or().like("phone", keyword));
        }
        if (request != null && CollectionUtils.isNotEmpty(request.getStatusList())) {
            wrapper.in("enable", request.getStatusList());
        }
        if (request != null && CollectionUtils.isNotEmpty(request.getOriginList())) {
            wrapper.in("origin", request.getOriginList());
        }
        if (request != null && CollectionUtils.isNotEmpty(request.getRoleIdList())) {
            List<Long> userIds = userIdsByRoleIds(request.getRoleIdList());
            if (CollectionUtils.isEmpty(userIds)) {
                return emptyPage(page);
            }
            wrapper.in("id", userIds);
        }
        if (request != null && Boolean.TRUE.equals(request.getTimeDesc())) {
            wrapper.orderByDesc("create_time");
        } else {
            wrapper.orderByDesc("update_time");
        }
        IPage<PerUser> userPage = perUserMapper.selectPage(page, wrapper);
        List<UserGridVO> records = toGridVO(userPage.getRecords());
        IPage<UserGridVO> result = new Page<>();
        result.setCurrent(userPage.getCurrent());
        result.setPages(userPage.getPages());
        result.setSize(userPage.getSize());
        result.setTotal(userPage.getTotal());
        result.setRecords(records);
        return result;
    }

    public UserFormVO queryById(Long id) {
        PerUser user = perUserMapper.selectById(id);
        if (user == null) {
            return null;
        }
        UserFormVO form = new UserFormVO();
        form.setId(user.getId());
        form.setAccount(user.getAccount());
        form.setName(user.getName());
        form.setEmail(user.getEmail());
        form.setPhonePrefix(user.getPhonePrefix());
        form.setPhone(user.getPhone());
        form.setEnable(user.getEnable());
        form.setMfaEnable(Boolean.TRUE.equals(user.getMfaEnable()));
        form.setOrigin(user.getOrigin());
        List<Long> roleIds = roleIdsByUserId(id);
        form.setRoleIds(roleIds.stream().map(String::valueOf).collect(Collectors.toList()));
        return form;
    }

    public Long create(UserCreator creator) {
        if (creator == null || StringUtils.isBlank(creator.getAccount())) {
            DEException.throwException("账号不能为空");
        }
        if (existsAccount(creator.getAccount(), null)) {
            DEException.throwException("账号已存在");
        }
        String pwd = creator.getPwd();
        if (StringUtils.isBlank(pwd)) {
            pwd = SubstituleLoginConfig.getPwd();
        } else {
            pwd = decryptPwd(pwd);
        }
        PerUser user = new PerUser();
        user.setAccount(creator.getAccount());
        user.setName(creator.getName());
        user.setEmail(creator.getEmail());
        user.setPhonePrefix(creator.getPhonePrefix());
        user.setPhone(creator.getPhone());
        user.setEnable(creator.getEnable() != null ? creator.getEnable() : Boolean.TRUE);
        user.setMfaEnable(Boolean.TRUE.equals(creator.getMfaEnable()));
        user.setPwd(Md5Utils.md5(pwd));
        user.setOrigin(creator.getUid() == null ? 0 : 1);
        long now = System.currentTimeMillis();
        user.setCreateTime(now);
        user.setUpdateTime(now);
        perUserMapper.insert(user);
        updateUserRoles(user.getId(), creator.getRoleIds());
        return user.getId();
    }

    public void edit(UserEditor editor) {
        PerUser user = perUserMapper.selectById(editor.getId());
        if (user == null) {
            DEException.throwException("用户不存在");
        }
        if (StringUtils.isNotBlank(editor.getAccount()) && existsAccount(editor.getAccount(), editor.getId())) {
            DEException.throwException("账号已存在");
        }
        user.setAccount(editor.getAccount());
        user.setName(editor.getName());
        user.setEmail(editor.getEmail());
        user.setPhonePrefix(editor.getPhonePrefix());
        user.setPhone(editor.getPhone());
        user.setEnable(editor.getEnable());
        user.setMfaEnable(Boolean.TRUE.equals(editor.getMfaEnable()));
        if (StringUtils.isNotBlank(editor.getPwd())) {
            user.setPwd(Md5Utils.md5(decryptPwd(editor.getPwd())));
        }
        user.setUpdateTime(System.currentTimeMillis());
        perUserMapper.updateById(user);
        updateUserRoles(user.getId(), editor.getRoleIds());
    }

    public void delete(Long id) {
        if (id == null) {
            return;
        }
        PerUser user = perUserMapper.selectById(id);
        if (user != null && (Objects.equals(user.getId(), 1L) || "admin".equalsIgnoreCase(user.getAccount()))) {
            DEException.throwException("管理员用户不可删除");
        }
        perUserMapper.deleteById(id);
        perUserRoleMapper.delete(new QueryWrapper<PerUserRole>().eq("uid", id));
    }

    public void batchDelete(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return;
        }
        if (ids.stream().anyMatch(id -> Objects.equals(id, 1L))) {
            DEException.throwException("管理员用户不可删除");
        }
        List<PerUser> users = perUserMapper.selectBatchIds(ids);
        if (users.stream().anyMatch(user -> user != null && "admin".equalsIgnoreCase(user.getAccount()))) {
            DEException.throwException("管理员用户不可删除");
        }
        perUserMapper.deleteBatchIds(ids);
        perUserRoleMapper.delete(new QueryWrapper<PerUserRole>().in("uid", ids));
    }

    public List<UserItemVO> optionForRole(UserRequest request) {
        QueryWrapper<PerUser> wrapper = new QueryWrapper<>();
        if (request != null && StringUtils.isNotBlank(request.getKeyword())) {
            wrapper.like("account", request.getKeyword()).or().like("name", request.getKeyword());
        }
        List<PerUser> users = perUserMapper.selectList(wrapper);
        if (CollectionUtils.isEmpty(users)) {
            return new ArrayList<>();
        }
        return users.stream().map(this::toUserItemVO).collect(Collectors.toList());
    }

    public IPage<UserItemVO> selectedForRole(int goPage, int pageSize, UserRequest request) {
        Page<PerUser> page = new Page<>(goPage, pageSize);
        if (request == null || request.getRid() == null) {
            return emptyPage(page);
        }
        List<Long> userIds = userIdsByRoleIds(Collections.singletonList(request.getRid()));
        if (CollectionUtils.isEmpty(userIds)) {
            return emptyPage(page);
        }
        QueryWrapper<PerUser> wrapper = new QueryWrapper<>();
        wrapper.in("id", userIds);
        IPage<PerUser> userPage = perUserMapper.selectPage(page, wrapper);
        IPage<UserItemVO> result = new Page<>();
        result.setCurrent(userPage.getCurrent());
        result.setPages(userPage.getPages());
        result.setSize(userPage.getSize());
        result.setTotal(userPage.getTotal());
        result.setRecords(userPage.getRecords().stream().map(this::toUserItemVO).collect(Collectors.toList()));
        return result;
    }

    public List<UserItemVO> allUsers() {
        List<PerUser> users = perUserMapper.selectList(new QueryWrapper<>());
        return users.stream().map(this::toUserItemVO).collect(Collectors.toList());
    }

    public List<UserItemVO> byCurOrg(UserGridRequest request) {
        return optionForRole(null);
    }

    public void updateUserRoles(Long userId, List<Long> roleIds) {
        perUserRoleMapper.delete(new QueryWrapper<PerUserRole>().eq("uid", userId));
        if (CollectionUtils.isEmpty(roleIds)) {
            return;
        }
        long now = System.currentTimeMillis();
        Long oid = AuthUtils.getUser() != null ? AuthUtils.getUser().getDefaultOid() : 1L;
        for (Long rid : roleIds) {
            PerUserRole userRole = new PerUserRole();
            userRole.setUid(userId);
            userRole.setRid(rid);
            userRole.setOid(oid);
            userRole.setCreateTime(now);
            perUserRoleMapper.insert(userRole);
        }
    }

    private List<UserGridVO> toGridVO(List<PerUser> users) {
        if (CollectionUtils.isEmpty(users)) {
            return new ArrayList<>();
        }
        List<Long> userIds = users.stream().map(PerUser::getId).collect(Collectors.toList());
        Map<Long, List<Long>> userRoleMap = userRoleMap(userIds);
        Map<Long, String> roleNameMap = roleNameMap(userRoleMap.values().stream().flatMap(List::stream).distinct().collect(Collectors.toList()));
        return users.stream().map(user -> {
            UserGridVO vo = new UserGridVO();
            vo.setId(user.getId());
            vo.setAccount(user.getAccount());
            vo.setName(user.getName());
            vo.setEmail(user.getEmail());
            vo.setPhonePrefix(user.getPhonePrefix());
            vo.setPhone(user.getPhone());
            vo.setEnable(user.getEnable());
            vo.setCreateTime(user.getCreateTime());
            vo.setOrigin(user.getOrigin());
            List<Long> roleIds = userRoleMap.getOrDefault(user.getId(), new ArrayList<>());
            List<UserGridRoleItem> roleItems = roleIds.stream().map(roleId -> {
                UserGridRoleItem item = new UserGridRoleItem();
                item.setId(roleId);
                item.setName(roleNameMap.getOrDefault(roleId, String.valueOf(roleId)));
                return item;
            }).collect(Collectors.toList());
            vo.setRoleItems(roleItems);
            return vo;
        }).collect(Collectors.toList());
    }

    private Map<Long, List<Long>> userRoleMap(List<Long> userIds) {
        if (CollectionUtils.isEmpty(userIds)) {
            return new HashMap<>();
        }
        QueryWrapper<PerUserRole> wrapper = new QueryWrapper<>();
        wrapper.in("uid", userIds);
        List<PerUserRole> mappings = perUserRoleMapper.selectList(wrapper);
        Map<Long, List<Long>> map = new HashMap<>();
        for (PerUserRole mapping : mappings) {
            map.computeIfAbsent(mapping.getUid(), key -> new ArrayList<>()).add(mapping.getRid());
        }
        return map;
    }

    private Map<Long, String> roleNameMap(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return new HashMap<>();
        }
        List<PerRole> roles = perRoleMapper.selectBatchIds(roleIds);
        return roles.stream().collect(Collectors.toMap(PerRole::getId, PerRole::getName, (a, b) -> a));
    }

    private List<Long> userIdsByRoleIds(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return new ArrayList<>();
        }
        QueryWrapper<PerUserRole> wrapper = new QueryWrapper<>();
        wrapper.in("rid", roleIds);
        return perUserRoleMapper.selectList(wrapper).stream().map(PerUserRole::getUid).distinct().collect(Collectors.toList());
    }

    private List<Long> roleIdsByUserId(Long userId) {
        QueryWrapper<PerUserRole> wrapper = new QueryWrapper<>();
        wrapper.eq("uid", userId);
        return perUserRoleMapper.selectList(wrapper).stream().map(PerUserRole::getRid).distinct().collect(Collectors.toList());
    }

    private boolean existsAccount(String account, Long excludeId) {
        QueryWrapper<PerUser> wrapper = new QueryWrapper<>();
        wrapper.eq("account", account);
        if (excludeId != null) {
            wrapper.ne("id", excludeId);
        }
        return perUserMapper.selectCount(wrapper) > 0;
    }

    private String decryptPwd(String pwd) {
        try {
            return RsaUtils.decryptStr(pwd);
        } catch (RuntimeException ex) {
            return pwd;
        }
    }

    public boolean validatePassword(Long userId, String plainPwd) {
        PerUser user = perUserMapper.selectById(userId);
        if (user == null || StringUtils.isBlank(user.getPwd())) {
            return false;
        }
        return StringUtils.equals(user.getPwd(), Md5Utils.md5(plainPwd));
    }

    public void updatePassword(Long userId, String plainPwd) {
        PerUser user = perUserMapper.selectById(userId);
        if (user == null) {
            DEException.throwException("用户不存在");
        }
        user.setPwd(Md5Utils.md5(plainPwd));
        user.setUpdateTime(System.currentTimeMillis());
        perUserMapper.updateById(user);
    }

    private <T> IPage<T> emptyPage(Page<?> page) {
        IPage<T> result = new Page<>();
        result.setCurrent(page.getCurrent());
        result.setPages(0);
        result.setSize(page.getSize());
        result.setTotal(0);
        result.setRecords(new ArrayList<>());
        return result;
    }

    private UserItemVO toUserItemVO(PerUser user) {
        UserItemVO vo = new UserItemVO();
        vo.setId(user.getId());
        vo.setAccount(user.getAccount());
        vo.setName(user.getName());
        vo.setEmail(user.getEmail());
        return vo;
    }
}
