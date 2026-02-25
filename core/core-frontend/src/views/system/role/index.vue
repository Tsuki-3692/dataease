<template>
  <div class="role-page">
    <el-row :gutter="16">
      <el-col :span="8">
        <el-card shadow="never">
          <div class="card-header">
            <span>{{ t('role.role_title') }}</span>
            <el-button type="primary" size="small" @click="createRole">
              {{ t('common.add') }}
            </el-button>
          </div>
          <el-table
            :data="roles"
            highlight-current-row
            @row-click="selectRole"
            style="width: 100%"
            height="520"
          >
            <el-table-column prop="name" :label="t('role.name')" />
            <el-table-column :label="t('role.type')" width="90">
              <template #default="{ row }">
                <span v-if="row.readonly">{{ t('role.system_role') }}</span>
                <span v-else>{{ t('role.custom_role') }}</span>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
      <el-col :span="16">
        <el-card shadow="never">
          <div class="card-header">
            <span>{{ currentRole?.name || t('role.role_title') }}</span>
            <div class="card-actions">
              <el-button type="primary" size="small" :disabled="!currentRole" @click="saveRole">
                {{ t('common.save') }}
              </el-button>
              <el-button
                type="danger"
                size="small"
                :disabled="!currentRole || currentRole.readonly"
                @click="removeRole"
              >
                {{ t('common.delete') }}
              </el-button>
            </div>
          </div>

          <el-form label-width="80px" class="role-form">
            <el-form-item :label="t('role.name')">
              <el-input v-model="roleForm.name" :disabled="!currentRole || currentRole.readonly" />
            </el-form-item>
            <el-form-item label="权限表达式">
              <el-input
                v-model="permissionText"
                type="textarea"
                :rows="6"
                placeholder="m:read&#10;m:manage"
                :disabled="!currentRole"
              />
            </el-form-item>
          </el-form>

          <div class="section-title">菜单权限</div>
          <el-tree
            ref="menuTreeRef"
            :data="menuTree"
            node-key="id"
            :props="menuTreeProps"
            show-checkbox
            default-expand-all
            :disabled="!currentRole"
          />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus-secondary'
import { useI18n } from '@/hooks/web/useI18n'
import { searchRoleApi, roleCreateApi, roleEditApi, roleDelApi, roleDetailApi } from '@/api/user'
import {
  getAllMenusApi,
  getRoleMenusApi,
  saveRoleMenusApi,
  getRolePermissionsApi,
  saveRolePermissionsApi
} from '@/api/role'

const { t } = useI18n()
const roles = ref<any[]>([])
const currentRole = ref<any | null>(null)
const roleForm = reactive({
  id: '',
  name: ''
})
const menuTree = ref<any[]>([])
const menuTreeRef = ref()
const permissionText = ref('')

const menuTreeProps = {
  children: 'children',
  label: 'label'
}

const loadRoles = async () => {
  const res = await searchRoleApi('')
  roles.value = res?.data || []
  if (!currentRole.value && roles.value.length) {
    selectRole(roles.value[0])
  }
}

const loadMenus = async () => {
  const menus = await getAllMenusApi()
  menuTree.value = mapMenuTree(menus || [])
}

const collectMenuIds = (nodes: any[]) => {
  const ids: string[] = []
  const walk = (items: any[]) => {
    items.forEach(item => {
      if (item?.id != null) {
        ids.push(item.id)
      }
      if (Array.isArray(item.children) && item.children.length) {
        walk(item.children)
      }
    })
  }
  walk(nodes || [])
  return ids
}

const selectRole = async role => {
  currentRole.value = role
  roleForm.id = role.id
  const detail = await roleDetailApi(role.id)
  roleForm.name = detail?.data?.name || role.name
  const menuIds = role.readonly ? collectMenuIds(menuTree.value) : await getRoleMenusApi(role.id)
  const permissions = await getRolePermissionsApi(role.id)
  permissionText.value = (permissions || []).join('\n')
  await nextTick()
  menuTreeRef.value?.setCheckedKeys(menuIds || [])
}

const createRole = async () => {
  try {
    const result = await ElMessageBox.prompt(t('commons.input_role_name'), t('role.add_title'))
    if (!result?.value) {
      return
    }
    await roleCreateApi({ name: result.value, typeCode: 0 })
    ElMessage.success(t('common.save_success'))
    await loadRoles()
  } catch (error) {
    return
  }
}

const saveRole = async () => {
  if (!currentRole.value) {
    return
  }
  await roleEditApi({ id: roleForm.id, name: roleForm.name })
  const checkedKeys = menuTreeRef.value?.getCheckedKeys() || []
  await saveRoleMenusApi({ rid: roleForm.id, menuIds: checkedKeys })
  const permissions = permissionText.value
    .split('\n')
    .map(item => item.trim())
    .filter(Boolean)
  const allMenuIds = collectMenuIds(menuTree.value)
  if (
    permissions.length === 0 &&
    allMenuIds.length > 0 &&
    checkedKeys.length >= allMenuIds.length
  ) {
    permissions.push('*')
  }
  await saveRolePermissionsApi({ rid: roleForm.id, permissions })
  ElMessage.success(t('common.save_success'))
  await loadRoles()
}

const removeRole = async () => {
  if (!currentRole.value) {
    return
  }
  try {
    await ElMessageBox.confirm(t('role.confirm_delete'), t('common.delete'))
    await roleDelApi(currentRole.value.id)
    ElMessage.success(t('common.delete_success'))
    currentRole.value = null
    roleForm.id = ''
    roleForm.name = ''
    permissionText.value = ''
    await loadRoles()
  } catch (error) {
    return
  }
}

const mapMenuTree = (menus: any[]) => {
  return (menus || []).map(item => ({
    id: item.id,
    label: item?.meta?.title || item.name || item.path,
    children: mapMenuTree(item.children || [])
  }))
}

onMounted(async () => {
  await Promise.all([loadMenus(), loadRoles()])
})
</script>

<style lang="less" scoped>
.role-page {
  padding: 16px;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.card-actions {
  display: flex;
  gap: 8px;
}

.role-form {
  margin-bottom: 16px;
}

.section-title {
  margin: 12px 0;
  font-weight: 600;
}
</style>
