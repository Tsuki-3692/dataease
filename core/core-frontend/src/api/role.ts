import request from '@/config/axios'

export const getAllMenusApi = async () => {
  return request.get({ url: '/menu/all' }).then(res => res?.data)
}

export const getRoleMenusApi = (rid: number | string) => {
  return request.get({ url: `/role/menu/${rid}` }).then(res => res?.data)
}

export const saveRoleMenusApi = (data: { rid: number | string; menuIds: number[] }) => {
  return request.post({ url: '/role/menu/save', data }).then(res => res?.data)
}

export const getRolePermissionsApi = (rid: number | string) => {
  return request.get({ url: `/role/permission/${rid}` }).then(res => res?.data)
}

export const saveRolePermissionsApi = (data: { rid: number | string; permissions: string[] }) => {
  return request.post({ url: '/role/permission/save', data }).then(res => res?.data)
}
