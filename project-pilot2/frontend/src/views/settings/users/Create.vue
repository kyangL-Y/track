<template>
  <div class="flex flex-col gap-4">
    <form
      class="flex flex-col gap-4"
      novalidate
      :aria-busy="loading ? 'true' : 'false'"
      @submit.prevent="handleSubmit"
    >
      <div
        class="flex items-center justify-between rounded-lg border border-gray-200 bg-white px-4 py-2 text-sm dark:border-gray-800 dark:bg-gray-900 dark:text-gray-300"
      >
        <div class="flex flex-col gap-2">
          <nav aria-label="面包屑导航">
            <ol class="flex flex-wrap items-center gap-2 text-gray-500">
              <li>
                <router-link to="/dashboard" class="crumb-link">总览</router-link>
              </li>
              <li aria-hidden="true">/</li>
              <li>
                <router-link to="/settings/users" class="crumb-link">用户管理</router-link>
              </li>
              <li aria-hidden="true">/</li>
              <li aria-current="page" class="text-gray-800 dark:text-white">创建用户</li>
            </ol>
          </nav>

          <h1 class="text-xl font-bold dark:text-white">创建用户</h1>
        </div>

        <div class="flex items-center gap-x-2.5">
          <button
            class="primary-button"
            type="submit"
            :disabled="loading || initialLoading"
            :aria-disabled="loading || initialLoading ? 'true' : 'false'"
          >
            {{ loading ? '保存中...' : '保存用户' }}
          </button>
        </div>
      </div>

      <div
        class="rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
      >
        <p
          id="user-create-form-title"
          class="mb-4 text-base font-semibold text-gray-800 dark:text-white"
        >
          基本信息
        </p>

        <div v-if="errorMessages.length" class="sr-only" role="alert" aria-live="assertive">
          <p>表单存在以下错误：</p>
          <ul>
            <li v-for="message in errorMessages" :key="message">{{ message }}</li>
          </ul>
        </div>

        <div class="grid gap-4 lg:grid-cols-2" aria-labelledby="user-create-form-title">
          <!-- Name -->
          <div class="flex flex-col gap-1.5">
            <label
              :for="fieldIds.name"
              class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
            >
              姓名
            </label>
            <Input
              :id="fieldIds.name"
              v-model="form.name"
              name="name"
              :input-class="controlClass"
              placeholder="请输入用户姓名"
              :error="errors.name"
              required
            />
          </div>

          <!-- Email -->
          <div class="flex flex-col gap-1.5">
            <label
              :for="fieldIds.email"
              class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
            >
              邮箱
            </label>
            <Input
              :id="fieldIds.email"
              v-model="form.email"
              name="email"
              type="email"
              :input-class="controlClass"
              placeholder="请输入用户邮箱"
              :error="errors.email"
              required
              autocomplete="email"
            />
          </div>

          <!-- Password -->
          <div class="flex flex-col gap-1.5">
            <label
              :for="fieldIds.password"
              class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
            >
              密码
            </label>
            <Input
              :id="fieldIds.password"
              v-model="form.password"
              name="password"
              type="password"
              :input-class="controlClass"
              placeholder="请输入登录密码"
              :error="errors.password"
              required
              autocomplete="new-password"
            />
          </div>

          <!-- Confirm Password -->
          <div class="flex flex-col gap-1.5">
            <label
              :for="fieldIds.passwordConfirmation"
              class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
            >
              确认密码
            </label>
            <Input
              :id="fieldIds.passwordConfirmation"
              v-model="form.password_confirmation"
              name="password_confirmation"
              type="password"
              :input-class="controlClass"
              placeholder="请再次输入密码"
              :error="errors.password_confirmation"
              required
              autocomplete="new-password"
            />
          </div>

          <!-- Role -->
          <div class="flex flex-col gap-1.5">
            <label
              :for="fieldIds.roleId"
              class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
            >
              角色
            </label>
            <Select
              :id="fieldIds.roleId"
              v-model="form.role_id"
              name="role_id"
              :options="roleOptions"
              :select-class="controlClass"
              placeholder="请选择角色"
              :error="errors.role_id"
              required
            />
          </div>

          <!-- View Permission -->
          <div class="flex flex-col gap-1.5">
            <label
              :for="fieldIds.viewPermission"
              class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white"
            >
              查看权限
            </label>
            <Select
              :id="fieldIds.viewPermission"
              v-model="form.view_permission"
              name="view_permission"
              :options="viewPermissionOptions"
              :select-class="controlClass"
              placeholder="请选择查看权限"
              :error="errors.view_permission"
              required
            />
          </div>

          <!-- Groups (shown when view_permission is 'group') -->
          <fieldset
            v-if="form.view_permission === 'group'"
            class="col-span-2 flex flex-col gap-1.5"
          >
            <legend class="required flex gap-1 text-xs font-medium text-gray-800 dark:text-white">
              所属分组
            </legend>
            <div
              class="flex flex-wrap gap-3 rounded-md border border-gray-300 p-3 dark:border-gray-700"
            >
              <label
                v-for="group in groups"
                :key="group.id"
                :for="`group-create-${group.id}`"
                class="flex min-h-11 cursor-pointer items-center gap-2 rounded-md px-2 focus-within:outline focus-within:outline-2 focus-within:outline-offset-2 focus-within:outline-brandColor"
              >
                <input
                  :id="`group-create-${group.id}`"
                  type="checkbox"
                  :checked="form.group_ids.includes(group.id)"
                  class="h-4 w-4 rounded border-gray-300 text-brandColor focus-visible:ring-2 focus-visible:ring-brandColor/40"
                  @change="toggleGroup(group.id)"
                />
                <span class="text-sm text-gray-700 dark:text-gray-300">{{ group.name }}</span>
              </label>
            </div>
            <p v-if="errors.group_ids" class="text-xs text-red-500" role="alert">
              {{ errors.group_ids }}
            </p>
          </fieldset>

          <!-- Status -->
          <fieldset class="col-span-2 flex flex-col gap-1.5">
            <legend class="text-xs font-medium text-gray-800 dark:text-white">状态</legend>
            <label
              :for="fieldIds.status"
              class="relative inline-flex min-h-11 cursor-pointer items-center"
            >
              <input
                :id="fieldIds.status"
                v-model="form.status"
                type="checkbox"
                class="peer sr-only"
              />
              <div
                class="peer h-6 w-11 rounded-full bg-gray-200 after:absolute after:left-[2px] after:top-[2px] after:h-5 after:w-5 after:rounded-full after:border after:border-gray-300 after:bg-white after:transition-all after:content-[''] peer-checked:bg-brandColor peer-checked:after:translate-x-full peer-checked:after:border-white peer-focus-visible:ring-2 peer-focus-visible:ring-brandColor/40 dark:border-gray-600 dark:bg-gray-700"
              ></div>
              <span class="ml-3 text-sm font-medium text-gray-700 dark:text-gray-300">
                {{ form.status ? '启用' : '禁用' }}
              </span>
            </label>
          </fieldset>
        </div>
      </div>
    </form>
  </div>
</template>

<script setup>
  import { ref, reactive, onMounted, computed } from 'vue'
  import { useRouter } from 'vue-router'
  import Input from '@/components/Form/Input.vue'
  import Select from '@/components/Form/Select.vue'
  import { createUser } from '@/api/user'
  import { getRoles, getGroups } from '@/api/settings'
  import { extractList, showApiError } from '@/utils/formatters'

  const router = useRouter()
  const loading = ref(false)
  const initialLoading = ref(true)

  const roles = ref([])
  const groups = ref([])
  const roleOptions = ref([])
  const controlClass = 'min-h-11'

  const fieldIds = {
    name: 'user-create-name',
    email: 'user-create-email',
    password: 'user-create-password',
    passwordConfirmation: 'user-create-password-confirmation',
    roleId: 'user-create-role-id',
    viewPermission: 'user-create-view-permission',
    status: 'user-create-status',
  }

  const viewPermissionOptions = [
    { value: 'global', label: '全局 - 可查看所有数据' },
    { value: 'group', label: '分组 - 仅查看所属分组数据' },
    { value: 'individual', label: '个人 - 仅查看自己的数据' },
  ]

  const form = reactive({
    name: '',
    email: '',
    password: '',
    password_confirmation: '',
    role_id: '',
    view_permission: 'individual',
    group_ids: [],
    status: true,
  })

  const errors = reactive({
    name: '',
    email: '',
    password: '',
    password_confirmation: '',
    role_id: '',
    view_permission: '',
    group_ids: '',
  })

  const errorMessages = computed(() => Object.values(errors).filter(Boolean))

  const loadInitialData = async () => {
    initialLoading.value = true
    try {
      const rolesResponse = await getRoles()
      roles.value = extractList(rolesResponse)
      roleOptions.value = roles.value.map(role => ({ value: role.id, label: role.name }))
    } catch (error) {
      showApiError(error, '加载角色列表失败')
    }
    try {
      const groupsResponse = await getGroups()
      groups.value = extractList(groupsResponse)
    } catch (error) {
      showApiError(error, '加载分组列表失败')
    }
    initialLoading.value = false
  }

  const clearErrors = () => {
    Object.keys(errors).forEach(key => {
      errors[key] = ''
    })
  }

  const validate = () => {
    let isValid = true
    clearErrors()
    if (!form.name.trim()) {
      errors.name = '请输入用户姓名'
      isValid = false
    }
    if (!form.email.trim()) {
      errors.email = '请输入用户邮箱'
      isValid = false
    } else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) {
      errors.email = '请输入有效的邮箱地址'
      isValid = false
    }
    if (!form.password) {
      errors.password = '请输入登录密码'
      isValid = false
    } else if (form.password.length < 6) {
      errors.password = '密码长度至少为6位'
      isValid = false
    }
    if (!form.password_confirmation) {
      errors.password_confirmation = '请确认密码'
      isValid = false
    } else if (form.password !== form.password_confirmation) {
      errors.password_confirmation = '两次输入的密码不一致'
      isValid = false
    }
    if (!form.role_id) {
      errors.role_id = '请选择角色'
      isValid = false
    }
    if (!form.view_permission) {
      errors.view_permission = '请选择查看权限'
      isValid = false
    }
    if (form.view_permission === 'group' && form.group_ids.length === 0) {
      errors.group_ids = '请至少选择一个分组'
      isValid = false
    }
    return isValid
  }

  const toggleGroup = groupId => {
    const index = form.group_ids.indexOf(groupId)
    if (index === -1) {
      form.group_ids.push(groupId)
    } else {
      form.group_ids.splice(index, 1)
    }
  }

  const handleSubmit = async () => {
    if (!validate()) return

    loading.value = true
    try {
      await createUser(form)
      window.$toast.success('用户创建成功')
      router.push('/settings/users')
    } catch (error) {
      showApiError(error, '创建失败，请稍后重试')
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    loadInitialData()
  })
</script>

<style scoped>
  .crumb-link {
    @apply inline-flex min-h-11 items-center rounded px-2 transition-colors duration-200 hover:text-brandColor focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .primary-button {
    @apply inline-flex min-h-11 items-center justify-center gap-x-1.5 rounded-md bg-brandColor px-4 py-2 text-sm font-semibold text-white shadow-sm transition-colors duration-200 hover:bg-indigo-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:cursor-not-allowed disabled:opacity-50;
  }
</style>
