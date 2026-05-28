<template>
  <div class="profile-page">
    <section class="profile-hero">
      <div class="hero-layout">
        <div class="hero-main">
          <p class="hero-kicker">PROFILE</p>
          <h2 class="hero-title">个人设置</h2>
          <p class="hero-description">
            管理你的基础资料与公开信息，保存后将同步到工作台和协作场景中。
          </p>
          <div class="hero-status-row">
            <span
              class="status-chip"
              :class="fetching ? 'status-chip-loading' : 'status-chip-ready'"
            >
              {{ fetching ? '资料同步中' : '资料已同步' }}
            </span>
            <span class="status-text">最后操作会自动更新到当前账号档案</span>
          </div>
        </div>

        <button class="primary-button" :disabled="loading" @click="handleSave">
          {{ loading ? '保存中...' : '保存更改' }}
        </button>
      </div>
    </section>

    <LoadingSpinner v-if="fetching" />

    <div v-else class="profile-content">
      <section class="panel-card">
        <header class="section-header">
          <h3 class="section-title">基本信息</h3>
          <p class="section-description">按分组维护资料，方便快速定位需要更新的字段。</p>
        </header>

        <div class="info-group">
          <div class="group-header">
            <h4 class="group-title">身份信息</h4>
            <p class="group-description">用于联系人信息与通知发送。</p>
          </div>
          <div class="form-grid form-grid-identity">
            <div class="field-item">
              <label class="required field-label">姓名</label>
              <Input v-model="form.name" placeholder="您的姓名" :error="errors.name" />
            </div>

            <div class="field-item">
              <label class="required field-label">邮箱</label>
              <Input v-model="form.email" placeholder="您的邮箱" :error="errors.email" />
            </div>
          </div>
        </div>

        <div class="info-group">
          <div class="group-header">
            <h4 class="group-title">工作信息</h4>
            <p class="group-description">帮助团队识别你的岗位职责。</p>
          </div>
          <div class="form-grid">
            <div class="field-item">
              <label class="field-label">职位</label>
              <Input v-model="form.job_title" placeholder="您的职位" />
            </div>
          </div>
        </div>
      </section>

      <section class="security-card">
        <div class="security-copy">
          <h3 class="section-title">账号安全</h3>
          <p class="section-description">
            密码、登录设备和安全策略已统一到账号中心，建议定期检查并更新。
          </p>
          <ul class="security-list">
            <li>修改密码与双重验证设置</li>
            <li>查看异常登录提醒和设备记录</li>
          </ul>
        </div>
        <router-link to="/settings/account" class="security-entry">前往账号设置</router-link>
      </section>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, reactive, onMounted } from 'vue'
  import Input from '@/components/Form/Input.vue'
  import { useUserStore } from '@/stores/user'
  import { getCurrentUser } from '@/api/auth'
  import { updateCurrentUser } from '@/api/settings'

  const userStore = useUserStore()
  const loading = ref(false)
  const fetching = ref(true)
  const currentUserId = ref(null)

  const form = reactive({
    name: '',
    email: '',
    job_title: '',
  })

  const errors = reactive({
    name: '',
    email: '',
  })

  const clearErrors = () => {
    errors.name = ''
    errors.email = ''
  }

  const loadProfile = async () => {
    fetching.value = true
    try {
      const userData = (await getCurrentUser()) || {}
      if (!userData.id) throw new Error('用户数据为空')
      currentUserId.value = userData.id
      form.name = userData.nickname || userData.name || userData.username || ''
      form.email = userData.email || ''
      form.job_title = userData.job_title || userData.jobTitle || ''
      // Update user store as well
      userStore.setUserInfo(userData)
    } catch (error) {
      console.error('加载用户信息失败:', error)
      window.$toast.error('加载用户信息失败')
    } finally {
      fetching.value = false
    }
  }

  const handleSave = async () => {
    clearErrors()

    if (!form.name) {
      errors.name = '请输入姓名'
      return
    }
    if (!form.email) {
      errors.email = '请输入邮箱'
      return
    }
    loading.value = true
    try {
      const payload = {
        nickname: form.name,
        email: form.email,
      }

      await updateCurrentUser(payload)

      // Update user store
      userStore.setUserInfo({
        ...userStore.userInfo,
        nickname: form.name,
        email: form.email,
      })

      window.$toast.success('个人设置已保存')
    } catch (error) {
      console.error('保存失败:', error)
      if (error.response?.data?.message) {
        window.$toast.error(error.response.data.message)
      } else {
        window.$toast.error('保存失败，请稍后重试')
      }
    } finally {
      loading.value = false
    }
  }

  onMounted(() => {
    loadProfile()
  })
</script>

<style scoped>
  .profile-page {
    @apply flex flex-col gap-6;
  }

  .profile-hero {
    @apply rounded-2xl border border-gray-200 bg-white px-6 py-6 shadow-sm dark:border-gray-800 dark:bg-gray-900 sm:px-7;
  }

  .hero-layout {
    @apply flex flex-col gap-5 lg:flex-row lg:items-end lg:justify-between;
  }

  .hero-main {
    @apply flex max-w-2xl flex-col gap-3;
  }

  .hero-kicker {
    @apply text-xs font-semibold uppercase tracking-[0.2em] text-gray-500 dark:text-gray-400;
  }

  .hero-title {
    @apply text-2xl font-bold text-gray-900 dark:text-white;
  }

  .hero-description {
    @apply text-sm leading-6 text-gray-600 dark:text-gray-300;
  }

  .hero-status-row {
    @apply flex flex-wrap items-center gap-2;
  }

  .status-chip {
    @apply inline-flex min-h-7 items-center rounded-full px-3 text-xs font-semibold;
  }

  .status-chip-loading {
    @apply bg-amber-100 text-amber-700 dark:bg-amber-500/20 dark:text-amber-300;
  }

  .status-chip-ready {
    @apply bg-emerald-100 text-emerald-700 dark:bg-emerald-500/20 dark:text-emerald-300;
  }

  .status-text {
    @apply text-xs text-gray-500 dark:text-gray-400;
  }

  .profile-content {
    @apply grid gap-6;
  }

  .panel-card {
    @apply rounded-xl border border-gray-200 bg-white p-6 dark:border-gray-800 dark:bg-gray-900;
  }

  .section-header {
    @apply mb-5 flex flex-col gap-2;
  }

  .section-title {
    @apply text-lg font-semibold text-gray-900 dark:text-white;
  }

  .section-description {
    @apply text-sm leading-6 text-gray-500 dark:text-gray-400;
  }

  .info-group {
    @apply rounded-lg border border-gray-100 bg-gray-50/60 p-4 dark:border-gray-800 dark:bg-gray-800/40;
  }

  .info-group + .info-group {
    @apply mt-4;
  }

  .group-header {
    @apply mb-4;
  }

  .group-title {
    @apply text-sm font-semibold text-gray-800 dark:text-gray-200;
  }

  .group-description {
    @apply mt-1 text-xs text-gray-500 dark:text-gray-400;
  }

  .form-grid {
    @apply grid grid-cols-1 gap-4;
  }

  .form-grid-identity {
    @apply md:grid-cols-2;
  }

  .field-item {
    @apply flex flex-col gap-1.5;
  }

  .field-label {
    @apply text-sm font-medium text-gray-700 dark:text-gray-300;
  }

  .security-card {
    @apply flex flex-col gap-5 rounded-xl border border-sky-100 bg-sky-50/70 p-6 dark:border-sky-900/60 dark:bg-sky-900/20 md:flex-row md:items-center md:justify-between;
  }

  .security-copy {
    @apply flex max-w-2xl flex-col gap-2;
  }

  .security-list {
    @apply mt-1 list-disc space-y-1 pl-5 text-sm leading-6 text-sky-900 dark:text-sky-100;
  }

  .security-entry {
    @apply inline-flex min-h-11 cursor-pointer items-center justify-center rounded-lg border border-brandColor bg-white px-5 text-sm font-semibold text-brandColor transition-colors duration-200 hover:bg-brandColor hover:text-white focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor dark:bg-transparent;
  }

  .primary-button {
    @apply inline-flex min-h-11 cursor-pointer items-center justify-center gap-x-1.5 rounded-lg bg-brandColor px-5 text-sm font-semibold text-white shadow-sm transition-colors duration-200 hover:bg-indigo-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor disabled:cursor-not-allowed disabled:opacity-50;
  }
</style>
