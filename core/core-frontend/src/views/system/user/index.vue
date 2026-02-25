<template>
  <div class="user-page">
    <el-card shadow="never">
      <div class="card-header">
        <span>{{ t('user.user_management') }}</span>
        <div class="card-actions">
          <el-input
            v-model="keyword"
            class="search-input"
            :placeholder="t('user.search_placeholder')"
            clearable
            @keyup.enter="refresh"
          />
          <el-button type="primary" size="small" @click="openCreate">
            {{ t('common.add') }}
          </el-button>
        </div>
      </div>
      <el-table :data="tableData" border style="width: 100%" v-loading="loading">
        <el-table-column prop="account" :label="t('user.account')" />
        <el-table-column prop="name" :label="t('user.name')" />
        <el-table-column prop="email" :label="t('common.email')" />
        <el-table-column :label="t('user.role')">
          <template #default="{ row }">
            <span>{{ formatRoles(row.roleItems) }}</span>
          </template>
        </el-table-column>
        <el-table-column :label="t('user.state')" width="110">
          <template #default="{ row }">
            <el-tag v-if="row.enable" type="success">{{ t('common.yes') }}</el-tag>
            <el-tag v-else type="info">{{ t('common.no') }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column :label="t('common.operate')" width="160">
          <template #default="{ row }">
            <el-button type="primary" link @click="openEdit(row)">{{ t('common.edit') }}</el-button>
            <el-button type="danger" link @click="removeUser(row)">
              {{ t('common.delete') }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          background
          layout="total, prev, pager, next, sizes"
          :page-size="pagination.pageSize"
          :current-page="pagination.currentPage"
          :total="pagination.total"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="520px">
      <el-form ref="formRef" :model="form" label-width="90px">
        <el-form-item :label="t('user.account')" prop="account">
          <el-input v-model="form.account" />
        </el-form-item>
        <el-form-item :label="t('user.name')" prop="name">
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item :label="t('common.email')" prop="email">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item :label="t('common.phone')" prop="phone">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item v-if="!form.id" :label="t('common.pwd')" prop="pwd">
          <el-input v-model="form.pwd" show-password />
        </el-form-item>
        <el-form-item :label="t('user.role')" prop="roleIds">
          <el-select v-model="form.roleIds" multiple filterable style="width: 100%">
            <el-option
              v-for="role in roleOptions"
              :key="role.id"
              :label="role.name"
              :value="role.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item :label="t('user.state')" prop="enable">
          <el-switch v-model="form.enable" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">{{ t('common.cancel') }}</el-button>
        <el-button type="primary" @click="saveUser">{{ t('common.save') }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus-secondary'
import { useI18n } from '@/hooks/web/useI18n'
import { userPageApi, userCreateApi, userEditApi, userDelApi, queryFormApi } from '@/api/user'
import { roleOptionForUserApi } from '@/api/user'
import { rsaEncryp } from '@/utils/encryption'

const { t } = useI18n()

const loading = ref(false)
const keyword = ref('')
const tableData = ref<any[]>([])
const pagination = reactive({
  currentPage: 1,
  pageSize: 10,
  total: 0
})

const dialogVisible = ref(false)
const dialogTitle = ref('')
const roleOptions = ref<any[]>([])
const formRef = ref()
const form = reactive<any>({
  id: null,
  account: '',
  name: '',
  email: '',
  phone: '',
  roleIds: [],
  enable: true,
  pwd: ''
})

const loadRoles = async () => {
  const res = await roleOptionForUserApi({ keyword: '' })
  roleOptions.value = res?.data || []
}

const loadUsers = async () => {
  loading.value = true
  try {
    const res = await userPageApi(pagination.currentPage, pagination.pageSize, {
      keyword: keyword.value
    })
    const data = res?.data || {}
    tableData.value = data.records || []
    pagination.total = data.total || 0
  } finally {
    loading.value = false
  }
}

const refresh = async () => {
  pagination.currentPage = 1
  await loadUsers()
}

const handleSizeChange = async (val: number) => {
  pagination.pageSize = val
  await loadUsers()
}

const handlePageChange = async (val: number) => {
  pagination.currentPage = val
  await loadUsers()
}

const openCreate = () => {
  dialogTitle.value = t('user.add_title')
  form.id = null
  form.account = ''
  form.name = ''
  form.email = ''
  form.phone = ''
  form.roleIds = []
  form.enable = true
  form.pwd = ''
  dialogVisible.value = true
}

const openEdit = async row => {
  dialogTitle.value = t('user.edit_title')
  const res = await queryFormApi(row.id)
  const data = res?.data || {}
  form.id = data.id
  form.account = data.account
  form.name = data.name
  form.email = data.email
  form.phone = data.phone
  form.enable = data.enable !== false
  form.roleIds = (data.roleIds || []).map(item => Number(item))
  form.pwd = ''
  dialogVisible.value = true
}

const saveUser = async () => {
  const payload = { ...form }
  if (!payload.pwd) {
    delete payload.pwd
  } else {
    payload.pwd = rsaEncryp(payload.pwd)
  }
  if (form.id) {
    await userEditApi(payload)
  } else {
    await userCreateApi(payload)
  }
  ElMessage.success(t('common.save_success'))
  dialogVisible.value = false
  await loadUsers()
}

const removeUser = async row => {
  await ElMessageBox.confirm(t('user.confirm_delete'), t('common.delete'))
  await userDelApi(row.id)
  ElMessage.success(t('common.delete_success'))
  await loadUsers()
}

const formatRoles = roles => {
  if (!roles || !roles.length) return '-'
  return roles.map(role => role.name).join(' / ')
}

onMounted(async () => {
  await Promise.all([loadRoles(), loadUsers()])
})
</script>

<style lang="less" scoped>
.user-page {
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
  align-items: center;
  gap: 8px;
}

.search-input {
  width: 240px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}
</style>
