<template>
  <div class="account-page flex flex-col gap-6">
    <header class="hero-shell">
      <nav aria-label="面包屑导航">
        <ol class="hero-breadcrumb">
          <li>
            <router-link to="/dashboard" class="hero-breadcrumb-link">总览</router-link>
          </li>
          <li class="hero-breadcrumb-divider" aria-hidden="true">/</li>
          <li class="hero-breadcrumb-current" aria-current="page">账号安全</li>
        </ol>
      </nav>

      <div class="hero-main">
        <div>
          <h1 class="hero-title">账号安全</h1>
          <p class="hero-description">维护资料信息并定期更新密码，确保账户安全可靠。</p>
        </div>

        <button class="primary-button" :disabled="submitting" @click="handleSubmit">
          {{ submitting ? '保存中...' : '保存更改' }}
        </button>
      </div>
    </header>

    <!-- Loading State -->
    <LoadingSpinner v-if="loading" />

    <!-- Form Content -->
    <div v-else class="grid grid-cols-1 gap-4 xl:grid-cols-[1.2fr_1fr]">
      <section class="panel-shell">
        <header class="panel-header">
          <h2 class="panel-title">资料信息</h2>
          <p class="panel-description">更新你的头像、姓名和联系邮箱。</p>
        </header>

        <div class="avatar-uploader">
          <div class="avatar-frame">
            <img
              v-if="formData.imagePreview"
              :src="formData.imagePreview"
              class="h-24 w-24 rounded-full border-2 border-white/80 object-cover shadow-lg dark:border-gray-700"
              alt="Avatar"
            />
            <div v-else class="avatar-fallback">
              {{ getInitials(formData.name) }}
            </div>
          </div>

          <div class="flex min-w-0 flex-1 flex-col gap-2">
            <p class="text-sm font-semibold text-gray-800 dark:text-white">个人头像</p>
            <p class="text-xs text-gray-500 dark:text-gray-400">
              支持 JPG、PNG、GIF，文件大小不超过 2MB。
            </p>

            <label for="account-avatar-upload" class="upload-trigger">选择图片</label>
            <input
              id="account-avatar-upload"
              ref="imageInput"
              type="file"
              accept="image/*"
              class="sr-only"
              @change="handleImageUpload"
            />
          </div>
        </div>

        <div class="field-group">
          <label for="account-name" class="field-label">
            姓名
            <span class="text-red-600">*</span>
          </label>
          <input
            id="account-name"
            v-model="formData.name"
            type="text"
            class="form-input"
            placeholder="输入姓名"
          />
        </div>

        <div class="field-group">
          <label for="account-email" class="field-label">
            邮箱
            <span class="text-red-600">*</span>
          </label>
          <input
            id="account-email"
            v-model="formData.email"
            type="email"
            class="form-input"
            placeholder="输入邮箱"
          />
        </div>
      </section>

      <section class="panel-shell">
        <header class="panel-header">
          <h2 class="panel-title">密码安全</h2>
          <p class="panel-description">密码需至少 8 位，包含大小写字母、数字和特殊字符。</p>
        </header>

        <div class="field-group">
          <label for="current-password" class="field-label">当前密码</label>
          <input
            id="current-password"
            v-model="passwordData.currentPassword"
            type="password"
            class="form-input"
            placeholder="修改密码时必填"
          />
          <p v-if="passwordErrors.currentPassword" class="error-text">
            {{ passwordErrors.currentPassword }}
          </p>
        </div>

        <div class="field-group">
          <label for="new-password" class="field-label">新密码</label>
          <input
            id="new-password"
            v-model="passwordData.newPassword"
            type="password"
            class="form-input"
            placeholder="输入新密码（至少8位）"
          />
          <p v-if="passwordErrors.newPassword" class="error-text">
            {{ passwordErrors.newPassword }}
          </p>
        </div>

        <div class="field-group">
          <label for="confirm-password" class="field-label">确认密码</label>
          <input
            id="confirm-password"
            v-model="passwordData.confirmPassword"
            type="password"
            class="form-input"
            placeholder="再次输入新密码"
          />
          <p v-if="passwordErrors.confirmPassword" class="error-text">
            {{ passwordErrors.confirmPassword }}
          </p>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, onMounted } from 'vue'
  import { useUserStore } from '@/stores/user'
  import { getCurrentUser } from '@/api/auth'
  import { updateCurrentUser } from '@/api/settings'

  const userStore = useUserStore()
  const loading = ref(true)
  const submitting = ref(false)
  const imageInput = ref(null)

  const formData = ref({
    name: '',
    email: '',
    image: null,
    imagePreview: '',
  })

  const passwordData = ref({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  })
  const passwordErrors = ref({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  })

  const getInitials = name => {
    if (!name) return 'U'
    const parts = name.split(' ')
    if (parts.length >= 2) {
      return (parts[0][0] + parts[1][0]).toUpperCase()
    }
    return name.substring(0, 2).toUpperCase()
  }

  const loadUserData = async () => {
    loading.value = true
    try {
      const data = await getCurrentUser()

      formData.value = {
        name: data.nickname || data.name || data.username || '',
        email: data.email || '',
        image: null,
        imagePreview: data.image_url || data.imageUrl || data.avatar || '',
      }
    } catch (error) {
      console.error('加载用户信息失败:', error)
      window.$toast.error('加载用户信息失败')
    } finally {
      loading.value = false
    }
  }

  const handleImageUpload = event => {
    const file = event.target.files[0]
    if (file) {
      // Check file size (2MB max)
      if (file.size > 2 * 1024 * 1024) {
        window.$toast.error('图片大小不能超过 2MB')
        return
      }

      formData.value.image = file

      // Create preview
      const reader = new FileReader()
      reader.onload = e => {
        formData.value.imagePreview = e.target.result
      }
      reader.readAsDataURL(file)
    }
  }

  const handleSubmit = async () => {
    passwordErrors.value = {
      currentPassword: '',
      newPassword: '',
      confirmPassword: '',
    }

    // Validate required fields
    if (!formData.value.name || !formData.value.email) {
      window.$toast.error('请填写所有必填字段')
      return
    }

    const hasAnyPasswordInput =
      !!passwordData.value.currentPassword ||
      !!passwordData.value.newPassword ||
      !!passwordData.value.confirmPassword

    if (hasAnyPasswordInput) {
      if (!passwordData.value.currentPassword) {
        passwordErrors.value.currentPassword = '请输入当前密码'
      }
      if (!passwordData.value.newPassword) {
        passwordErrors.value.newPassword = '请输入新密码'
      } else if (passwordData.value.newPassword.length < 8) {
        passwordErrors.value.newPassword = '新密码至少8位'
      } else if (
        !/[a-z]/.test(passwordData.value.newPassword) ||
        !/[A-Z]/.test(passwordData.value.newPassword) ||
        !/\d/.test(passwordData.value.newPassword) ||
        !/[^A-Za-z\d]/.test(passwordData.value.newPassword)
      ) {
        passwordErrors.value.newPassword = '需包含大小写字母、数字和特殊字符'
      } else if (passwordData.value.newPassword === passwordData.value.currentPassword) {
        passwordErrors.value.newPassword = '新密码不能与当前密码一致'
      }

      if (!passwordData.value.confirmPassword) {
        passwordErrors.value.confirmPassword = '请再次输入新密码'
      } else if (passwordData.value.newPassword !== passwordData.value.confirmPassword) {
        passwordErrors.value.confirmPassword = '两次输入的密码不一致'
      }
    }

    if (
      passwordErrors.value.currentPassword ||
      passwordErrors.value.newPassword ||
      passwordErrors.value.confirmPassword
    ) {
      window.$toast.error('请修正密码输入后再保存')
      return
    }

    submitting.value = true
    try {
      if (formData.value.image) {
        const formDataToSend = new FormData()
        formDataToSend.append('nickname', formData.value.name)
        formDataToSend.append('email', formData.value.email)
        formDataToSend.append('image', formData.value.image)

        if (hasAnyPasswordInput) {
          formDataToSend.append('current_password', passwordData.value.currentPassword)
          formDataToSend.append('password', passwordData.value.newPassword)
          formDataToSend.append('password_confirmation', passwordData.value.confirmPassword)
        }

        await updateCurrentUser(formDataToSend, {
          headers: {
            'Content-Type': 'multipart/form-data',
          },
        })
      } else {
        const payload = {
          nickname: formData.value.name,
          email: formData.value.email,
        }

        if (hasAnyPasswordInput) {
          payload.current_password = passwordData.value.currentPassword
          payload.password = passwordData.value.newPassword
          payload.password_confirmation = passwordData.value.confirmPassword
        }

        await updateCurrentUser(payload)
      }

      userStore.setUserInfo({
        nickname: formData.value.name,
        email: formData.value.email,
      })

      window.$toast.success('账户信息更新成功')
      formData.value.image = null
      if (imageInput.value) {
        imageInput.value.value = ''
      }

      // Clear password fields
      passwordData.value = {
        currentPassword: '',
        newPassword: '',
        confirmPassword: '',
      }
    } catch (error) {
      console.error('更新失败:', error)
      if (error.response?.data?.message) {
        window.$toast.error(error.response.data.message)
      } else {
        window.$toast.error('更新失败，请稍后重试')
      }
    } finally {
      submitting.value = false
    }
  }

  onMounted(() => {
    loadUserData()
  })
</script>

<style scoped>
  .account-page {
    @apply pb-2;
  }

  .hero-shell {
    @apply rounded-xl border border-gray-200 bg-gradient-to-r from-white via-emerald-50 to-cyan-50 p-5 shadow-sm dark:border-gray-800 dark:from-gray-900 dark:via-gray-900 dark:to-gray-950;
  }

  .hero-breadcrumb {
    @apply flex flex-wrap items-center gap-2 text-xs text-gray-500 dark:text-gray-400;
  }

  .hero-breadcrumb-link {
    @apply rounded px-1 py-0.5 text-gray-600 transition-colors duration-200 hover:text-brandColor focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor dark:text-gray-300;
  }

  .hero-breadcrumb-divider {
    @apply text-gray-400 dark:text-gray-500;
  }

  .hero-breadcrumb-current {
    @apply font-medium text-gray-800 dark:text-gray-100;
  }

  .hero-main {
    @apply mt-3 flex flex-wrap items-end justify-between gap-4;
  }

  .hero-title {
    @apply text-2xl font-semibold tracking-tight text-gray-900 dark:text-white;
  }

  .hero-description {
    @apply mt-1 text-sm leading-6 text-gray-600 dark:text-gray-300;
  }

  .panel-shell {
    @apply box-shadow rounded-xl bg-white p-5 dark:bg-gray-900;
  }

  .panel-header {
    @apply mb-5 border-b border-gray-100 pb-4 dark:border-gray-800;
  }

  .panel-title {
    @apply text-lg font-semibold text-gray-900 dark:text-white;
  }

  .panel-description {
    @apply mt-1 text-sm leading-6 text-gray-500 dark:text-gray-400;
  }

  .avatar-uploader {
    @apply mb-5 flex flex-wrap items-center gap-4 rounded-xl border border-dashed border-emerald-200 bg-emerald-50/70 p-4 dark:border-emerald-900/60 dark:bg-emerald-950/40;
  }

  .avatar-frame {
    @apply relative flex h-24 w-24 items-center justify-center rounded-full bg-gradient-to-b from-white to-emerald-100 p-1 shadow-sm dark:from-gray-800 dark:to-emerald-900/50;
  }

  .avatar-fallback {
    @apply flex h-24 w-24 items-center justify-center rounded-full border-2 border-white/90 bg-gray-200 text-2xl font-bold text-gray-600 shadow-lg dark:border-gray-700 dark:bg-gray-700 dark:text-gray-300;
  }

  .upload-trigger {
    @apply inline-flex min-h-11 w-fit cursor-pointer items-center justify-center rounded-lg border border-brandColor bg-white px-4 text-sm font-medium text-brandColor transition-colors duration-200 hover:bg-brandColor hover:text-white focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor dark:bg-gray-900;
  }

  .field-group {
    @apply mb-4 last:mb-0;
  }

  .field-label {
    @apply mb-1.5 block text-sm font-medium text-gray-800 dark:text-white;
  }

  .form-input {
    @apply min-h-11 w-full rounded-lg border border-gray-300 bg-white px-3 text-sm text-gray-900 transition-colors duration-200 placeholder:text-gray-400 focus:border-brandColor focus:outline-none focus:ring-2 focus:ring-brandColor dark:border-gray-700 dark:bg-gray-950 dark:text-white dark:placeholder:text-gray-500;
  }

  .error-text {
    @apply mt-1 text-xs text-red-600;
  }

  .primary-button {
    @apply inline-flex min-h-11 items-center justify-center gap-x-1.5 rounded-lg bg-brandColor px-4 text-sm font-semibold text-white shadow-sm transition-colors duration-200 hover:bg-indigo-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor disabled:cursor-not-allowed disabled:opacity-50;
  }

  .box-shadow {
    box-shadow: 0 0 0 1px rgba(0, 0, 0, 0.05);
  }
</style>
