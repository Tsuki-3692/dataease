package io.dataease.permissions.server;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.dataease.api.permissions.login.dto.MfaLoginDTO;
import io.dataease.api.permissions.login.vo.MfaQrVO;
import io.dataease.api.permissions.role.dto.UserRequest;
import io.dataease.api.permissions.user.api.UserApi;
import io.dataease.api.permissions.user.dto.*;
import io.dataease.api.permissions.user.vo.*;
import io.dataease.auth.config.SubstituleLoginConfig;
import io.dataease.auth.vo.TokenVO;
import io.dataease.exception.DEException;
import io.dataease.i18n.Lang;
import io.dataease.model.KeywordRequest;
import io.dataease.permissions.manage.UserManage;
import io.dataease.utils.*;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

import static io.dataease.constant.CacheConstant.UserCacheConstant.USER_COMMUNITY_LANGUAGE;

@RestController("userServer")
@RequestMapping("/user")
public class UserServer implements UserApi {

    @Resource
    private UserManage userManage;
    @Resource
    private SubstituleLoginConfig substituleLoginConfig;

    @Override
    public IPage<UserGridVO> pager(int goPage, int pageSize, UserGridRequest request) {
        return userManage.pager(goPage, pageSize, request);
    }

    @Override
    public UserFormVO queryById(Long id) {
        return userManage.queryById(id);
    }

    @Override
    public UserFormVO personInfo() {
        Long uid = currentUserId();
        UserFormVO vo = userManage.queryById(uid);
        if (vo == null) {
            vo = new UserFormVO();
            vo.setId(uid);
            vo.setAccount("admin");
            vo.setName("管理员");
        }
        vo.setIp(IPUtils.get());
        vo.setModel("lose");
        return vo;
    }

    @Override
    public UserGridVO personSysVariableInfo(Long id) {
        return new UserGridVO();
    }

    @Override
    public CurIpVO ipInfo() {
        CurIpVO curIpVO = new CurIpVO();
        Long uid = currentUserId();
        UserFormVO userFormVO = userManage.queryById(uid);
        if (userFormVO != null) {
            curIpVO.setAccount(userFormVO.getAccount());
            curIpVO.setName(userFormVO.getName());
        } else {
            curIpVO.setAccount("admin");
            curIpVO.setName("管理员");
        }
        curIpVO.setIp(IPUtils.get());
        return curIpVO;
    }

    @Override
    public Long create(UserCreator creator) {
        return userManage.create(creator);
    }

    @Override
    public void createPlatform(PlatformUserCreator creator) {
        DEException.throwException("暂不支持第三方用户");
    }

    @Override
    public void edit(UserEditor editor) {
        userManage.edit(editor);
    }

    @Override
    public void personEdit(UserEditor editor) {
        userManage.edit(editor);
    }

    @Override
    public void delete(Long id) {
        userManage.delete(id);
    }

    @Override
    public void batchDel(List<Long> ids) {
        userManage.batchDelete(ids);
    }

    @Override
    public List<UserItemVO> optionForRole(UserRequest request) {
        return userManage.optionForRole(request);
    }

    @Override
    public List<UserItemVO> optionForOrg() {
        return userManage.allUsers();
    }

    @Override
    public IPage<UserItemVO> selectedForRole(int goPage, int pageSize, UserRequest request) {
        return userManage.selectedForRole(goPage, pageSize, request);
    }

    @Override
    public TokenVO switchOrg(Long oId) {
        return new TokenVO("", 0L);
    }

    @Override
    public CurUserVO info() {
        CurUserVO curUserVO = new CurUserVO();
        Long uid = currentUserId();
        curUserVO.setId(uid);
        UserFormVO userFormVO = userManage.queryById(uid);
        if (userFormVO != null) {
            curUserVO.setName(userFormVO.getName());
        } else {
            curUserVO.setName("管理员");
        }
        curUserVO.setOid(currentOrgId());
        curUserVO.setLanguage(resolveLanguage());
        return curUserVO;
    }

    @Override
    public List<UserItem> byCurOrg(KeywordRequest request) {
        List<UserItemVO> users = userManage.allUsers();
        return users.stream().map(user -> {
            UserItem item = new UserItem();
            item.setId(user.getId());
            item.setAccount(user.getAccount());
            item.setName(user.getName());
            return item;
        }).toList();
    }

    @Override
    public int userCount() {
        return userManage.allUsers().size();
    }

    @Override
    public void switchLanguage(LangSwitchRequest request) {
        String lang = request.getLang();
        if (StringUtils.equalsIgnoreCase(Lang.zh_CN.getDesc(), lang)) {
            lang = Lang.zh_CN.getDesc();
        } else if (StringUtils.equalsAnyIgnoreCase(lang, "en", "tw")) {
            lang = lang.toLowerCase();
        } else {
            DEException.throwException("无效language");
        }
        CacheUtils.put(USER_COMMUNITY_LANGUAGE, "de", lang);
    }

    @Override
    public void excelTemplate() {
    }

    @Override
    public UserImportVO batchImport(MultipartFile file) {
        return new UserImportVO();
    }

    @Override
    public void errorRecord(String key) {
    }

    @Override
    public void clearErrorRecord(String key) {
    }

    @Override
    public String defaultPwd() {
        return SubstituleLoginConfig.getPwd();
    }

    @Override
    public void resetPwd(Long id) {
        userManage.updatePassword(id, SubstituleLoginConfig.getPwd());
    }

    @Override
    public void enable(EnableSwitchRequest request) {
        if (request == null || request.getId() == null) {
            return;
        }
        UserEditor editor = new UserEditor();
        editor.setId(request.getId());
        editor.setEnable(request.getEnable());
        userManage.edit(editor);
    }

    @Override
    public void modifyPwd(ModifyPwdRequest request) {
        if (request == null || StringUtils.isBlank(request.getPwd()) || StringUtils.isBlank(request.getNewPwd())) {
            DEException.throwException("密码不能为空");
        }
        String oldPwd = RsaUtils.decryptStr(request.getPwd());
        String newPwd = RsaUtils.decryptStr(request.getNewPwd());
        if (AuthUtils.getUser() == null) {
            DEException.throwException("用户未登录");
        }
        Long uid = AuthUtils.getUser().getUserId();
        if (!userManage.validatePassword(uid, oldPwd)) {
            DEException.throwException("原始密码错误");
        }
        userManage.updatePassword(uid, newPwd);
    }

    @Override
    public List<Long> firstEchelon(Long limit) {
        return new ArrayList<>();
    }

    @Override
    public CurUserVO queryByAccount(String account) {
        CurUserVO curUserVO = new CurUserVO();
        curUserVO.setId(1L);
        curUserVO.setName("管理员");
        curUserVO.setOid(1L);
        curUserVO.setLanguage("zh-CN");
        return curUserVO;
    }

    @Override
    public List<UserItem> allUser(KeywordRequest request) {
        return byCurOrg(null);
    }

    @Override
    public void adminBind(AdminBindRequest request) {
    }

    @Override
    public void bind(UserBindRequest request) {
    }

    @Override
    public void unBind(Integer origin) {
    }

    @Override
    public List<Integer> bindStatus() {
        return new ArrayList<>();
    }

    @Override
    public List<Map<String, Object>> getRecipient(UserReciRequest request) {
        return new ArrayList<>();
    }

    @Override
    public boolean orgAdmin() {
        return false;
    }

    @Override
    public boolean defaultOrgAdmin() {
        return false;
    }

    @Override
    public List<UserItem> subOrgUser(List<Long> oidList) {
        return new ArrayList<>();
    }

    @Override
    public List<Long> getRecipientUserIds(UserReciRequest request) {
        return new ArrayList<>();
    }

    @Override
    public List<Long> getUserIdByAccount(String account) {
        return new ArrayList<>();
    }

    @Override
    public List<Long> getUserIdByName(String name) {
        return new ArrayList<>();
    }

    @Override
    public List<Map<String, Object>> listUserInfosByIds(List<Long> ids) {
        return new ArrayList<>();
    }

    @Override
    public MfaQrVO mfaQr() {
        return new MfaQrVO();
    }

    @Override
    public Boolean mfaBound() {
        return false;
    }

    @Override
    public void mfaBind(MfaLoginDTO dto) {
    }

    @Override
    public String mfaUnbind(String code) {
        return "";
    }

    @Override
    public void resetBind(Long id) {
    }

    @Override
    public String userLang() {
        return "zh-CN";
    }

    private Long currentUserId() {
        if (AuthUtils.getUser() != null && AuthUtils.getUser().getUserId() != null) {
            return AuthUtils.getUser().getUserId();
        }
        return 1L;
    }

    private Long currentOrgId() {
        if (AuthUtils.getUser() != null && AuthUtils.getUser().getDefaultOid() != null) {
            return AuthUtils.getUser().getDefaultOid();
        }
        return 1L;
    }

    private String resolveLanguage() {
        Object langObj = CacheUtils.get(USER_COMMUNITY_LANGUAGE, "de");
        return ObjectUtils.isNotEmpty(langObj) ? langObj.toString() : "zh-CN";
    }
}
