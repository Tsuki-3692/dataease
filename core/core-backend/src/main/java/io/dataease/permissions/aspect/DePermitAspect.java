package io.dataease.permissions.aspect;

import io.dataease.auth.DePermit;
import io.dataease.exception.DEException;
import io.dataease.permissions.manage.RoleManage;
import io.dataease.permissions.manage.RolePermissionManage;
import io.dataease.result.ResultCode;
import io.dataease.utils.AuthUtils;
import io.dataease.utils.LogUtil;
import jakarta.annotation.Resource;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.List;

@Aspect
@Component
public class DePermitAspect {

    @Resource
    private RoleManage roleManage;
    @Resource
    private RolePermissionManage rolePermissionManage;

    private final ExpressionParser parser = new SpelExpressionParser();

    @Around("@within(org.springframework.web.bind.annotation.RestController)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        MethodSignature signature = (MethodSignature) joinPoint.getSignature();
        Method method = signature.getMethod();
        DePermit permit = resolvePermit(method, joinPoint.getTarget().getClass());
        if (permit == null || permit.value().length == 0) {
            return joinPoint.proceed();
        }
        if (AuthUtils.isSysAdmin()) {
            return joinPoint.proceed();
        }
        if (ObjectUtils.isEmpty(AuthUtils.getUser())) {
            DEException.throwException(ResultCode.USER_NOT_LOGGED_IN.code(), ResultCode.USER_NOT_LOGGED_IN.message());
        }
        Long uid = AuthUtils.getUser().getUserId();
        List<Long> roleIds = roleManage.roleIdsForUser(uid);
        List<String> permissions = rolePermissionManage.listPermissionsByRoleIds(roleIds);
        boolean sysSettingAllowed = roleManage.hasSysSettingMenu(roleIds);
        if (CollectionUtils.isEmpty(permissions) && !sysSettingAllowed) {
            DEException.throwException(ResultCode.PERMISSION_NO_ACCESS.code(), ResultCode.PERMISSION_NO_ACCESS.message());
        }
        Object[] args = joinPoint.getArgs();
        String busiFlag = resolveValue(permit.busiFlag(), args);
        for (String expression : permit.value()) {
            String permission = resolveValue(expression, args);
            if ("m:read".equals(permission) && sysSettingAllowed) {
                continue;
            }
            if (!rolePermissionManage.hasPermission(permissions, permission, busiFlag)) {
                LogUtil.warn("permission denied: uid=" + uid + ", permission=" + permission + ", busiFlag=" + busiFlag);
                DEException.throwException(ResultCode.PERMISSION_NO_ACCESS.code(), ResultCode.PERMISSION_NO_ACCESS.message());
            }
        }
        return joinPoint.proceed();
    }

    private DePermit resolvePermit(Method method, Class<?> targetClass) {
        DePermit permit = AnnotationUtils.findAnnotation(method, DePermit.class);
        if (permit != null) {
            return permit;
        }
        for (Class<?> iface : targetClass.getInterfaces()) {
            try {
                Method interfaceMethod = iface.getMethod(method.getName(), method.getParameterTypes());
                permit = AnnotationUtils.findAnnotation(interfaceMethod, DePermit.class);
                if (permit != null) {
                    return permit;
                }
            } catch (NoSuchMethodException e) {
                // ignore
            }
        }
        return null;
    }

    private String resolveValue(String expression, Object[] args) {
        if (StringUtils.isBlank(expression)) {
            return "";
        }
        if (!expression.contains("#")) {
            return expression;
        }
        StandardEvaluationContext context = new StandardEvaluationContext();
        for (int i = 0; i < args.length; i++) {
            context.setVariable("p" + i, args[i]);
        }
        Object value = parser.parseExpression(expression).getValue(context);
        return value == null ? "" : value.toString();
    }
}
