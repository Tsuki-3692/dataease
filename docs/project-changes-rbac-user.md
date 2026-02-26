## 变更概览

本次修改主要完成“角色权限控制 + 用户管理”模块的接入与修复，并打通前后端权限校验、菜单过滤与相关系统设置页面访问。

## 功能变化

- 新增角色管理：角色 CRUD、角色菜单权限、角色权限表达式（接口权限）维护。
- 新增用户管理：用户 CRUD、角色绑定/解绑、用户启用/禁用、密码重置/修改。
- 菜单权限过滤：非管理员只显示有权限的菜单；系统设置入口根据权限显示。
- 接口权限校验：`@DePermit` + AOP 校验角色权限表达式，支持 `*`、`xxx:manage` 覆盖 `xxx:read`。
- 修复用户信息：非管理员登录后可正确获取自身信息（不再固定显示管理员）。

## 权限表达式使用方法

- 基本格式：`资源:动作`，例如 `m:read`、`m:manage`。
- 全部权限：`*` 表示拥有所有接口权限。
- 读写关系：同一资源下，`xxx:manage` 自动包含 `xxx:read`。
- 业务前缀：当接口使用 `busiFlag`（如某些资源类型区分）时，权限会被拼成 `busiFlag:资源:动作`，例如 `dataset:123:manage`。
- 取值规则：`@DePermit` 支持 SpEL，从参数中动态拼装权限，如 `#p0.id + ':manage'`。

示例：
- 只读用户管理：`m:read`
- 管理用户管理：`m:manage`
- 全部接口权限：`*`

## 后端主要改动

### 新增/修改模块

- 角色权限核心
  - `core/core-backend/src/main/java/io/dataease/permissions/aspect/DePermitAspect.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/manage/RoleManage.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/manage/RoleMenuManage.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/manage/RolePermissionManage.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/manage/MenuRoleFilter.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/server/RoleServer.java`
- 用户管理核心
  - `core/core-backend/src/main/java/io/dataease/permissions/manage/UserManage.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/server/UserServer.java`
  - `core/core-backend/src/main/java/io/dataease/substitute/permissions/login/SubstituleLoginServer.java`
- 引擎配置权限
  - `core/core-backend/src/main/java/io/dataease/datasource/server/EngineServer.java`

### 数据访问层新增

- 实体/Mapper
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/entity/PerRole.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/entity/PerUserRole.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/entity/PerRoleMenu.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/entity/PerRolePermission.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/entity/PerUser.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/mapper/PerRoleMapper.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/mapper/PerUserRoleMapper.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/mapper/PerRoleMenuMapper.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/mapper/PerRolePermissionMapper.java`
  - `core/core-backend/src/main/java/io/dataease/permissions/dao/auto/mapper/PerUserMapper.java`

### API/DTO 扩展

- `sdk/api/api-permissions/src/main/java/io/dataease/api/permissions/role/api/RoleApi.java`
- `sdk/api/api-permissions/src/main/java/io/dataease/api/permissions/user/api/UserApi.java`
- `sdk/api/api-permissions/src/main/java/io/dataease/api/permissions/user/dto/UserCreator.java`（新增 `pwd` 字段）
- `sdk/api/api-base/src/main/java/io/dataease/api/menu/vo/MenuVO.java`（暴露菜单 `id`）

### 关键修复

- 用户角色的 `oid` 为空导致权限丢失：`RoleManage.roleIdsForUser` 兼容 `oid` 为空的历史数据。
- 非管理员 `user/info` 返回管理员：`UserServer` 使用当前登录用户 ID 查询自身信息。
- 系统设置可进但接口无权限：`DePermitAspect` 允许“系统设置菜单权限 + m:read”组合通过。
- `/engine/getEngine` 仅管理员可访问：改为按角色权限校验。

## 前端主要改动

- 角色管理页面
  - `core/core-frontend/src/views/system/role/index.vue`
  - 功能：角色列表、角色详情、菜单树、权限表达式维护。
  - 修复：接口返回结构、权限表达式为空时自动写入 `*`。
- 用户管理页面
  - `core/core-frontend/src/views/system/user/index.vue`
  - 功能：用户列表、创建/编辑、角色绑定。
- 角色/权限 API
  - `core/core-frontend/src/api/role.ts`
  - `core/core-frontend/src/api/user.ts`（用户接口补齐）
- 系统设置入口显示
  - `core/core-frontend/src/layout/components/AccountOperator.vue`
  - 修复：系统设置入口不再仅限 `uid=1`，改为权限判断。
- 路由与权限
  - `core/core-frontend/src/permission.ts`
  - `core/core-frontend/src/store/modules/permission.ts`

## 数据库迁移

- 角色权限表
  - `core/core-backend/src/main/resources/db/migration/V2.10.20__rbac_ddl.sql`
  - `core/core-backend/src/main/resources/db/desktop/V2.10.20__rbac_ddl.sql`
- 用户管理表
  - `core/core-backend/src/main/resources/db/migration/V2.10.21__user_ddl.sql`
  - `core/core-backend/src/main/resources/db/desktop/V2.10.21__user_ddl.sql`
- 兼容补丁
  - `core/core-backend/src/main/resources/db/migration/V2.10.22__user_pwd_ddl.sql`
  - `core/core-backend/src/main/resources/db/desktop/V2.10.22__user_pwd_ddl.sql`

## i18n 更新

- `core/core-backend/src/main/resources/i18n/core_zh_CN.properties`
- `core/core-backend/src/main/resources/i18n/core_zh_TW.properties`
- `core/core-backend/src/main/resources/i18n/core_en_US.properties`

## 启动脚本

- `scripts/start-backend.sh`：补充构建 `sdk/api/api-permissions`，避免后端编译找不到 `pwd` 字段。

## 说明与注意事项

- 角色权限表达式为空时：若勾选了全部菜单，前端会自动保存 `*`，用于接口权限校验。
- 系统设置菜单权限仅用于页面入口展示，接口权限仍以 `@DePermit` 和权限表达式为准。

## 效果预览
### 角色控制

![角色控制](./img/role_control.png)

### 用户管理

![用户管理](./img/user_control.png)

### 用户编辑/创建

![用户编辑](./img/edit_user.png)

### 访问限制
![访问限制](./img/difference.png)

