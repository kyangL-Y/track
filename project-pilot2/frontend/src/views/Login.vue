<template>
  <div
    class="relative min-h-svh overflow-hidden bg-[radial-gradient(circle_at_top_left,_rgba(79,70,229,0.12),_transparent_30%),radial-gradient(circle_at_bottom_right,_rgba(14,165,233,0.16),_transparent_28%),linear-gradient(135deg,#eef4ff_0%,#f8fbff_42%,#f7f9fc_100%)] dark:bg-[radial-gradient(circle_at_top_left,_rgba(99,102,241,0.18),_transparent_25%),radial-gradient(circle_at_bottom_right,_rgba(14,165,233,0.14),_transparent_22%),linear-gradient(160deg,#020617_0%,#0f172a_48%,#111827_100%)]"
  >
    <div class="pointer-events-none absolute inset-0 opacity-60">
      <div
        class="absolute left-[-6rem] top-[-4rem] h-72 w-72 rounded-full bg-brandColor/15 blur-3xl dark:bg-brandColor/20"
      ></div>
      <div
        class="absolute bottom-[-5rem] right-[-3rem] h-80 w-80 rounded-full bg-cyan-300/25 blur-3xl dark:bg-cyan-700/20"
      ></div>
      <div
        class="absolute left-1/2 top-1/3 h-56 w-56 -translate-x-1/2 rounded-full bg-indigo-200/30 blur-3xl dark:bg-indigo-900/20"
      ></div>
    </div>
    <div
      class="pointer-events-none absolute inset-0 bg-[linear-gradient(rgba(148,163,184,0.08)_1px,transparent_1px),linear-gradient(90deg,rgba(148,163,184,0.08)_1px,transparent_1px)] bg-[size:36px_36px] [mask-image:radial-gradient(circle_at_center,black,transparent_82%)] dark:bg-[linear-gradient(rgba(51,65,85,0.22)_1px,transparent_1px),linear-gradient(90deg,rgba(51,65,85,0.22)_1px,transparent_1px)]"
    ></div>

    <div class="relative z-10 flex min-h-svh items-center justify-center px-4 py-8 sm:px-6 lg:px-8">
      <div
        class="grid w-full max-w-[1140px] overflow-hidden rounded-[28px] border border-white/70 bg-white/82 shadow-[0_32px_90px_rgba(15,23,42,0.14)] backdrop-blur-xl dark:border-white/10 dark:bg-slate-950/80 dark:shadow-[0_30px_90px_rgba(2,6,23,0.62)] lg:grid-cols-[1.08fr_0.92fr]"
      >
        <aside
          class="relative hidden overflow-hidden border-r border-white/10 bg-[linear-gradient(160deg,#4f46e5_0%,#3b82f6_52%,#1d4ed8_100%)] p-9 text-white lg:flex lg:flex-col lg:justify-between"
        >
          <div class="pointer-events-none absolute inset-0">
            <div
              class="absolute -right-16 top-12 h-52 w-52 rounded-full bg-white/10 blur-3xl"
            ></div>
            <div
              class="absolute bottom-8 left-8 h-40 w-40 rounded-full bg-cyan-300/20 blur-3xl"
            ></div>
          </div>

          <div class="relative">
            <div
              class="inline-flex items-center gap-3 rounded-full border border-white/20 bg-white/10 px-4 py-2 shadow-[inset_0_1px_0_rgba(255,255,255,0.24)] backdrop-blur"
            >
              <img class="h-8 w-auto" src="/images/logo.svg" alt="ProjectPilot" />
              <span class="text-sm font-semibold tracking-wide text-white/95">ProjectPilot</span>
            </div>

            <div class="mt-10 max-w-[420px]">
              <div
                class="inline-flex rounded-full border border-white/20 bg-white/10 px-3 py-1 text-xs font-semibold tracking-[0.24em] text-white/80"
              >
                WORKSPACE ACCESS
              </div>
              <h2 class="mt-5 text-[2.35rem] font-semibold leading-[1.08] tracking-[-0.04em]">
                进入更专业的客户与项目协同工作台
              </h2>
              <p class="mt-4 max-w-[360px] text-sm leading-7 text-white/84">
                统一管理客户、项目、任务、智能表格与知识资产，减少切换成本，让团队执行路径更清晰。
              </p>
            </div>

            <div class="mt-10 grid gap-3 sm:grid-cols-2">
              <div class="rounded-2xl border border-white/15 bg-white/10 p-4 backdrop-blur">
                <div class="text-[11px] font-semibold tracking-[0.18em] text-white/65">
                  协同效率
                </div>
                <div class="mt-2 text-2xl font-semibold">统一入口</div>
                <p class="mt-2 text-xs leading-6 text-white/78">
                  销售、交付、知识与流程在同一工作台联动。
                </p>
              </div>
              <div class="rounded-2xl border border-white/15 bg-white/10 p-4 backdrop-blur">
                <div class="text-[11px] font-semibold tracking-[0.18em] text-white/65">可控性</div>
                <div class="mt-2 text-2xl font-semibold">权限清晰</div>
                <p class="mt-2 text-xs leading-6 text-white/78">
                  角色、成员、资产访问路径统一收敛，减少失控边界。
                </p>
              </div>
            </div>
          </div>

          <div class="relative space-y-3">
            <div class="text-xs font-semibold tracking-[0.2em] text-white/65">核心能力</div>
            <ul class="grid gap-3 text-sm">
              <li
                class="flex items-center gap-3 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur"
              >
                <span class="h-2.5 w-2.5 rounded-full bg-cyan-300"></span>
                统一销售与项目流程
              </li>
              <li
                class="flex items-center gap-3 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur"
              >
                <span class="h-2.5 w-2.5 rounded-full bg-violet-200"></span>
                智能表格与知识协作
              </li>
              <li
                class="flex items-center gap-3 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur"
              >
                <span class="h-2.5 w-2.5 rounded-full bg-emerald-300"></span>
                企业级权限与安全控制
              </li>
            </ul>
          </div>
        </aside>

        <div class="relative p-4 sm:p-7 lg:p-9">
          <div
            class="mb-6 rounded-[24px] border border-slate-200/70 bg-white/78 p-4 shadow-[0_18px_45px_rgba(148,163,184,0.12)] backdrop-blur dark:border-slate-800/80 dark:bg-slate-900/70 lg:hidden"
          >
            <div class="flex items-center gap-3">
              <img class="h-7 w-auto dark:hidden" src="/images/logo.svg" alt="ProjectPilot" />
              <img
                class="hidden h-7 w-auto dark:block"
                src="/images/dark-logo.svg"
                alt="ProjectPilot"
              />
              <span class="text-sm font-semibold text-slate-900 dark:text-white">ProjectPilot</span>
            </div>
            <p class="mt-4 text-lg font-semibold leading-8 text-slate-900 dark:text-white">
              欢迎回到你的协同工作台
            </p>
            <p class="mt-2 text-sm leading-6 text-slate-500 dark:text-slate-400">
              继续处理客户、项目、任务与知识资产，保持执行节奏。
            </p>
          </div>

          <div class="mx-auto flex max-w-[420px] flex-col">
            <div class="mb-6 flex items-center gap-3 lg:hidden">
              <img class="h-7 w-auto dark:hidden" src="/images/logo.svg" alt="ProjectPilot" />
              <img
                class="hidden h-7 w-auto dark:block"
                src="/images/dark-logo.svg"
                alt="ProjectPilot"
              />
            </div>

            <div class="mb-6">
              <div
                class="inline-flex items-center rounded-full border border-brandColor/10 bg-brandColor/5 px-3 py-1 text-xs font-semibold tracking-[0.22em] text-brandColor dark:border-brandColor/20 dark:bg-brandColor/10"
              >
                SECURE LOGIN
              </div>
              <h1
                class="mt-4 text-[2rem] font-semibold tracking-[-0.04em] text-slate-950 dark:text-white"
              >
                登录 ProjectPilot
              </h1>
              <p class="mt-2 text-sm leading-7 text-slate-500 dark:text-slate-400">
                输入账号信息继续访问你的工作台空间，保持当前任务与协作上下文。
              </p>
            </div>

            <form class="grid gap-5" @submit.prevent="handleLogin">
              <div
                class="rounded-[28px] border border-slate-200/75 bg-white/84 p-5 shadow-[0_22px_60px_rgba(148,163,184,0.14)] backdrop-blur dark:border-slate-800/80 dark:bg-slate-950/62 sm:p-6"
              >
                <div class="mb-5 flex items-start justify-between gap-4">
                  <div>
                    <div class="text-sm font-semibold text-slate-900 dark:text-white">账号登录</div>
                    <p class="mt-1 text-xs leading-6 text-slate-500 dark:text-slate-400">
                      推荐使用用户名或企业邮箱登录。
                    </p>
                  </div>
                  <div
                    class="hidden rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1 text-[11px] font-semibold text-emerald-700 dark:border-emerald-900/60 dark:bg-emerald-950/40 dark:text-emerald-300 sm:inline-flex"
                  >
                    安全连接
                  </div>
                </div>

                <div class="grid gap-4">
                  <div>
                    <label
                      for="login-username"
                      class="mb-1.5 flex items-center gap-1 text-xs font-semibold tracking-[0.08em] text-slate-700 dark:text-slate-200 required"
                    >
                      用户名 / 邮箱
                    </label>
                    <Input
                      id="login-username"
                      v-model="form.username"
                      name="username"
                      autocomplete="username"
                      type="text"
                      class="max-w-full"
                      input-class="min-h-[48px] rounded-xl border-slate-200/90 bg-white/90 text-[15px] shadow-[inset_0_1px_2px_rgba(15,23,42,0.04)] dark:border-slate-700 dark:bg-slate-900/90"
                      placeholder="请输入用户名或邮箱"
                      :error="errors.username"
                      @blur="validateUsername"
                    />
                  </div>

                  <div class="relative">
                    <label
                      for="login-password"
                      class="mb-1.5 flex items-center gap-1 text-xs font-semibold tracking-[0.08em] text-slate-700 dark:text-slate-200 required"
                    >
                      密码
                    </label>
                    <div class="relative">
                      <Input
                        id="login-password"
                        v-model="form.password"
                        name="password"
                        autocomplete="current-password"
                        :type="passwordVisible ? 'text' : 'password'"
                        input-class="min-h-[48px] rounded-xl border-slate-200/90 bg-white/90 pr-14 text-[15px] shadow-[inset_0_1px_2px_rgba(15,23,42,0.04)] dark:border-slate-700 dark:bg-slate-900/90"
                        placeholder="请输入密码"
                        :error="errors.password"
                        @blur="validatePassword"
                      />

                      <button
                        type="button"
                        class="absolute right-2 top-1/2 z-10 inline-flex min-h-[42px] min-w-[42px] -translate-y-1/2 items-center justify-center rounded-xl text-xl text-slate-500 transition hover:bg-slate-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/60 dark:text-slate-300 dark:hover:bg-slate-800"
                        :aria-label="passwordVisible ? '隐藏密码' : '显示密码'"
                        :aria-pressed="passwordVisible ? 'true' : 'false'"
                        @click="passwordVisible = !passwordVisible"
                      >
                        <svg
                          v-if="passwordVisible"
                          class="h-5 w-5"
                          viewBox="0 0 24 24"
                          fill="none"
                          stroke="currentColor"
                          stroke-width="1.8"
                          stroke-linecap="round"
                          stroke-linejoin="round"
                          aria-hidden="true"
                        >
                          <path d="M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6Z" />
                          <circle cx="12" cy="12" r="3" />
                        </svg>
                        <svg
                          v-else
                          class="h-5 w-5"
                          viewBox="0 0 24 24"
                          fill="none"
                          stroke="currentColor"
                          stroke-width="1.8"
                          stroke-linecap="round"
                          stroke-linejoin="round"
                          aria-hidden="true"
                        >
                          <path d="M3 3l18 18" />
                          <path d="M10.6 10.7a2 2 0 0 0 2.7 2.7" />
                          <path
                            d="M9.4 5.2A11 11 0 0 1 12 5c6.5 0 10 7 10 7a17.7 17.7 0 0 1-3.2 4.2"
                          />
                          <path
                            d="M6.6 6.7C4.2 8.3 2.8 10.7 2 12c0 0 3.5 7 10 7a10.7 10.7 0 0 0 4-.7"
                          />
                        </svg>
                      </button>
                    </div>
                  </div>
                </div>

                <div
                  class="mt-5 flex flex-col gap-3 border-t border-slate-200/80 pt-4 dark:border-slate-800 sm:flex-row sm:items-center sm:justify-between"
                >
                  <Checkbox v-model="form.remember" label="记住我" />
                  <div class="flex flex-wrap items-center gap-1.5">
                    <router-link
                      class="rounded-lg px-2.5 py-1.5 text-xs font-semibold text-brandColor transition hover:bg-brandColor/5 hover:text-blue-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/60"
                      to="/register"
                    >
                      立即注册
                    </router-link>
                    <router-link
                      class="rounded-lg px-2.5 py-1.5 text-xs font-semibold text-brandColor transition hover:bg-brandColor/5 hover:text-blue-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/60"
                      to="/forgot-password"
                    >
                      人工重置申请
                    </router-link>
                  </div>
                </div>
              </div>

              <div class="grid gap-3">
                <button
                  class="inline-flex min-h-[52px] w-full items-center justify-center rounded-2xl bg-[linear-gradient(135deg,#4f46e5_0%,#4338ca_45%,#2563eb_100%)] px-5 text-sm font-semibold text-white shadow-[0_18px_40px_rgba(79,70,229,0.32)] transition hover:-translate-y-0.5 hover:shadow-[0_22px_44px_rgba(79,70,229,0.38)] disabled:cursor-not-allowed disabled:opacity-60 disabled:hover:translate-y-0"
                  :disabled="loading"
                >
                  {{ loading ? '登录中...' : '登录并进入工作台' }}
                </button>

                <div
                  class="grid gap-2 rounded-2xl border border-slate-200/70 bg-white/70 px-4 py-3 text-xs text-slate-500 dark:border-slate-800 dark:bg-slate-900/55 dark:text-slate-400"
                >
                  <div class="flex items-center gap-2">
                    <span class="h-1.5 w-1.5 rounded-full bg-emerald-500"></span>
                    登录后将回到你原本要访问的页面或默认仪表盘。
                  </div>
                  <div class="flex items-center gap-2">
                    <span class="h-1.5 w-1.5 rounded-full bg-sky-500"></span>
                    当前实例已提供人工重置申请，可先提交需求并联系管理员处理。
                  </div>
                  <div v-if="isDev" class="flex items-start gap-2">
                    <span class="mt-1 h-1.5 w-1.5 rounded-full bg-violet-500"></span>
                    <div class="flex flex-wrap items-center gap-2">
                      <span>开发环境测试账号：admin / Admin@123456</span>
                      <button
                        type="button"
                        class="rounded-md border border-violet-200 px-2 py-0.5 text-[11px] font-semibold text-violet-700 transition hover:bg-violet-50 dark:border-violet-800 dark:text-violet-300 dark:hover:bg-violet-900/30"
                        @click="fillDevCredentials"
                      >
                        一键填充
                      </button>
                    </div>
                  </div>
                </div>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>

    <div
      class="relative z-10 pb-6 text-center text-sm font-normal text-slate-500 dark:text-slate-400"
    >
      © 2026 华智知行 ProjectPilot
    </div>
  </div>
</template>

<script setup>
  import { ref, reactive } from 'vue'
  import { useRouter, useRoute } from 'vue-router'
  import { useUserStore } from '@/stores/user'
  import Input from '@/components/Form/Input.vue'
  import Checkbox from '@/components/Form/Checkbox.vue'

  const router = useRouter()
  const route = useRoute()
  const userStore = useUserStore()

  const loading = ref(false)
  const passwordVisible = ref(false)
  const isDev = import.meta.env.DEV

  const form = reactive({
    username: typeof route.query.registered === 'string' ? route.query.registered : '',
    password: '',
    remember: false,
  })

  const errors = reactive({
    username: '',
    password: '',
  })

  const validateUsername = () => {
    if (!form.username) {
      errors.username = '请输入用户名或邮箱'
      return false
    }
    errors.username = ''
    return true
  }

  const validatePassword = () => {
    if (!form.password) {
      errors.password = '请输入密码'
      return false
    }
    if (form.password.length < 6) {
      errors.password = '密码长度不能少于6位'
      return false
    }
    errors.password = ''
    return true
  }

  function fillDevCredentials() {
    if (!isDev) return
    form.username = 'admin'
    form.password = 'Admin@123456'
    form.remember = true
    errors.username = ''
    errors.password = ''
  }

  async function handleLogin() {
    const isUsernameValid = validateUsername()
    const isPasswordValid = validatePassword()
    if (!isUsernameValid || !isPasswordValid) return

    loading.value = true
    try {
      await userStore.login(form.username.trim(), form.password.trim(), form.remember)
      window.$toast?.success('成功', '登录成功')

      const redirect = route.query.redirect || '/dashboard'
      router.push(redirect)
    } catch (error) {
      console.error('登录失败:', error)
      const status = error?.response?.status
      const msg =
        error?.response?.data?.message ||
        (status === 400 ? '用户名或密码错误' : '') ||
        error?.message ||
        '登录失败，请检查用户名和密码'
      window.$toast?.error('错误', msg)
    } finally {
      loading.value = false
    }
  }
</script>
