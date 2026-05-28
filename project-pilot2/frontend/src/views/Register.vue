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
                START YOUR WORKSPACE
              </div>
              <h2 class="mt-5 text-[2.35rem] font-semibold leading-[1.08] tracking-[-0.04em]">
                创建你的团队入口，把客户、项目和知识放进同一工作台
              </h2>
              <p class="mt-4 max-w-[360px] text-sm leading-7 text-white/84">
                账号创建完成后即可回到登录入口，接入客户协同、任务推进、智能表格与知识资产闭环。
              </p>
            </div>

            <div class="mt-10 grid gap-3 sm:grid-cols-2">
              <div class="rounded-2xl border border-white/15 bg-white/10 p-4 backdrop-blur">
                <div class="text-[11px] font-semibold tracking-[0.18em] text-white/65">
                  自助开通
                </div>
                <div class="mt-2 text-2xl font-semibold">低摩擦</div>
                <p class="mt-2 text-xs leading-6 text-white/78">
                  用户名、邮箱和密码即可完成注册，流程更直接。
                </p>
              </div>
              <div class="rounded-2xl border border-white/15 bg-white/10 p-4 backdrop-blur">
                <div class="text-[11px] font-semibold tracking-[0.18em] text-white/65">
                  身份沉淀
                </div>
                <div class="mt-2 text-2xl font-semibold">可追溯</div>
                <p class="mt-2 text-xs leading-6 text-white/78">
                  邮箱作为后续通知与密码找回凭据，入口一致。
                </p>
              </div>
            </div>
          </div>

          <div class="relative space-y-3">
            <div class="text-xs font-semibold tracking-[0.2em] text-white/65">注册后能力</div>
            <ul class="grid gap-3 text-sm">
              <li
                class="flex items-center gap-3 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur"
              >
                <span class="h-2.5 w-2.5 rounded-full bg-cyan-300"></span>
                统一客户、项目与任务协同
              </li>
              <li
                class="flex items-center gap-3 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur"
              >
                <span class="h-2.5 w-2.5 rounded-full bg-violet-200"></span>
                智能表格与知识库在同一空间协作
              </li>
              <li
                class="flex items-center gap-3 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur"
              >
                <span class="h-2.5 w-2.5 rounded-full bg-emerald-300"></span>
                更稳定的身份与找回密码链路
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
              创建账号后即可回到统一工作台入口
            </p>
            <p class="mt-2 text-sm leading-6 text-slate-500 dark:text-slate-400">
              保留登录、找回密码与注册的同一视觉语言，减少认证流程跳转割裂感。
            </p>
          </div>

          <div class="mx-auto flex max-w-[460px] flex-col">
            <div class="mb-6 flex items-center gap-3 lg:hidden">
              <img class="h-7 w-auto dark:hidden" src="/images/logo.svg" alt="ProjectPilot" />
              <img
                class="hidden h-7 w-auto dark:block"
                src="/images/dark-logo.svg"
                alt="ProjectPilot"
              />
            </div>

            <form class="grid gap-5" @submit.prevent="handleRegister">
              <div class="mb-1">
                <div
                  class="inline-flex items-center rounded-full border border-brandColor/10 bg-brandColor/5 px-3 py-1 text-xs font-semibold tracking-[0.22em] text-brandColor dark:border-brandColor/20 dark:bg-brandColor/10"
                >
                  ACCOUNT SETUP
                </div>
                <h1
                  class="mt-4 text-[2rem] font-semibold tracking-[-0.04em] text-slate-950 dark:text-white"
                >
                  创建 ProjectPilot 账号
                </h1>
                <p class="mt-2 text-sm leading-7 text-slate-500 dark:text-slate-400">
                  填写基础身份信息后即可开通账号，注册成功会直接带你回到登录入口。
                </p>
              </div>

              <div
                class="rounded-[28px] border border-slate-200/75 bg-white/84 p-5 shadow-[0_22px_60px_rgba(148,163,184,0.14)] backdrop-blur dark:border-slate-800/80 dark:bg-slate-950/62 sm:p-6"
              >
                <div class="mb-5 flex items-start justify-between gap-4">
                  <div>
                    <div class="text-sm font-semibold text-slate-900 dark:text-white">账号信息</div>
                    <p class="mt-1 text-xs leading-6 text-slate-500 dark:text-slate-400">
                      邮箱将作为通知与密码找回凭据，昵称可选。
                    </p>
                  </div>
                  <div
                    class="hidden rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1 text-[11px] font-semibold text-emerald-700 dark:border-emerald-900/60 dark:bg-emerald-950/40 dark:text-emerald-300 sm:inline-flex"
                  >
                    安全创建
                  </div>
                </div>

                <div class="grid gap-4">
                  <div>
                    <label
                      for="register-username"
                      class="mb-1.5 flex items-center gap-1 text-xs font-semibold tracking-[0.08em] text-slate-700 dark:text-slate-200 required"
                    >
                      用户名
                    </label>
                    <Input
                      id="register-username"
                      v-model="form.username"
                      name="username"
                      autocomplete="username"
                      type="text"
                      class="max-w-full"
                      input-class="min-h-[48px] rounded-xl border-slate-200/90 bg-white/90 text-[15px] shadow-[inset_0_1px_2px_rgba(15,23,42,0.04)] dark:border-slate-700 dark:bg-slate-900/90"
                      placeholder="请输入 3-20 位用户名"
                      :error="errors.username"
                      @blur="validateUsername"
                    />
                  </div>

                  <div>
                    <label
                      for="register-nickname"
                      class="mb-1.5 flex items-center gap-1 text-xs font-semibold tracking-[0.08em] text-slate-700 dark:text-slate-200"
                    >
                      昵称
                    </label>
                    <Input
                      id="register-nickname"
                      v-model="form.nickname"
                      name="nickname"
                      autocomplete="nickname"
                      type="text"
                      class="max-w-full"
                      input-class="min-h-[48px] rounded-xl border-slate-200/90 bg-white/90 text-[15px] shadow-[inset_0_1px_2px_rgba(15,23,42,0.04)] dark:border-slate-700 dark:bg-slate-900/90"
                      placeholder="可选，默认使用用户名"
                    />
                  </div>

                  <div>
                    <label
                      for="register-email"
                      class="mb-1.5 flex items-center gap-1 text-xs font-semibold tracking-[0.08em] text-slate-700 dark:text-slate-200 required"
                    >
                      邮箱
                    </label>
                    <Input
                      id="register-email"
                      v-model="form.email"
                      name="email"
                      autocomplete="email"
                      type="email"
                      class="max-w-full"
                      input-class="min-h-[48px] rounded-xl border-slate-200/90 bg-white/90 text-[15px] shadow-[inset_0_1px_2px_rgba(15,23,42,0.04)] dark:border-slate-700 dark:bg-slate-900/90"
                      placeholder="请输入常用邮箱"
                      :error="errors.email"
                      @blur="validateEmail"
                    />
                  </div>

                  <div class="grid gap-4 md:grid-cols-2">
                    <div class="relative">
                      <label
                        for="register-password"
                        class="mb-1.5 flex items-center gap-1 text-xs font-semibold tracking-[0.08em] text-slate-700 dark:text-slate-200 required"
                      >
                        密码
                      </label>
                      <div class="relative">
                        <Input
                          id="register-password"
                          v-model="form.password"
                          name="password"
                          autocomplete="new-password"
                          :type="passwordVisible ? 'text' : 'password'"
                          input-class="min-h-[48px] rounded-xl border-slate-200/90 bg-white/90 pr-14 text-[15px] shadow-[inset_0_1px_2px_rgba(15,23,42,0.04)] dark:border-slate-700 dark:bg-slate-900/90"
                          placeholder="至少 6 位"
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

                    <div class="relative">
                      <label
                        for="register-confirm-password"
                        class="mb-1.5 flex items-center gap-1 text-xs font-semibold tracking-[0.08em] text-slate-700 dark:text-slate-200 required"
                      >
                        确认密码
                      </label>
                      <div class="relative">
                        <Input
                          id="register-confirm-password"
                          v-model="form.confirmPassword"
                          name="confirmPassword"
                          autocomplete="new-password"
                          :type="confirmPasswordVisible ? 'text' : 'password'"
                          input-class="min-h-[48px] rounded-xl border-slate-200/90 bg-white/90 pr-14 text-[15px] shadow-[inset_0_1px_2px_rgba(15,23,42,0.04)] dark:border-slate-700 dark:bg-slate-900/90"
                          placeholder="再次输入密码"
                          :error="errors.confirmPassword"
                          @blur="validateConfirmPassword"
                        />
                        <button
                          type="button"
                          class="absolute right-2 top-1/2 z-10 inline-flex min-h-[42px] min-w-[42px] -translate-y-1/2 items-center justify-center rounded-xl text-xl text-slate-500 transition hover:bg-slate-100 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/60 dark:text-slate-300 dark:hover:bg-slate-800"
                          :aria-label="confirmPasswordVisible ? '隐藏密码' : '显示密码'"
                          :aria-pressed="confirmPasswordVisible ? 'true' : 'false'"
                          @click="confirmPasswordVisible = !confirmPasswordVisible"
                        >
                          <svg
                            v-if="confirmPasswordVisible"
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
                </div>

                <div
                  class="mt-5 flex flex-col gap-3 border-t border-slate-200/80 pt-4 dark:border-slate-800 sm:flex-row sm:items-center sm:justify-between"
                >
                  <router-link
                    class="rounded-lg px-2.5 py-1.5 text-xs font-semibold text-brandColor transition hover:bg-brandColor/5 hover:text-blue-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/60"
                    to="/login"
                  >
                    已有账号？去登录
                  </router-link>
                  <div class="text-xs text-slate-500 dark:text-slate-400">
                    注册成功后会回到登录页继续进入工作台。
                  </div>
                </div>
              </div>

              <div class="grid gap-3">
                <button
                  class="inline-flex min-h-[52px] w-full items-center justify-center rounded-2xl bg-[linear-gradient(135deg,#4f46e5_0%,#4338ca_45%,#2563eb_100%)] px-5 text-sm font-semibold text-white shadow-[0_18px_40px_rgba(79,70,229,0.32)] transition hover:-translate-y-0.5 hover:shadow-[0_22px_44px_rgba(79,70,229,0.38)] disabled:cursor-not-allowed disabled:opacity-60 disabled:hover:translate-y-0"
                  :disabled="loading"
                >
                  {{ loading ? '注册中...' : '创建账号并返回登录' }}
                </button>

                <div
                  class="grid gap-2 rounded-2xl border border-slate-200/70 bg-white/70 px-4 py-3 text-xs text-slate-500 dark:border-slate-800 dark:bg-slate-900/55 dark:text-slate-400"
                >
                  <div class="flex items-center gap-2">
                    <span class="h-1.5 w-1.5 rounded-full bg-emerald-500"></span>
                    用户名用于登录，昵称可选并默认继承用户名。
                  </div>
                  <div class="flex items-center gap-2">
                    <span class="h-1.5 w-1.5 rounded-full bg-sky-500"></span>
                    邮箱将作为密码找回凭据，和登录页/找回页保持同一认证链路。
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
  import { reactive, ref } from 'vue'
  import { useRouter } from 'vue-router'
  import { register } from '@/api/auth'
  import Input from '@/components/Form/Input.vue'

  const router = useRouter()

  const loading = ref(false)
  const passwordVisible = ref(false)
  const confirmPasswordVisible = ref(false)

  const form = reactive({
    username: '',
    nickname: '',
    email: '',
    password: '',
    confirmPassword: '',
  })

  const errors = reactive({
    username: '',
    email: '',
    password: '',
    confirmPassword: '',
  })

  const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

  const validateUsername = () => {
    const value = form.username.trim()
    if (!value) {
      errors.username = '请输入用户名'
      return false
    }
    if (value.length < 3 || value.length > 20) {
      errors.username = '用户名长度需在 3-20 位之间'
      return false
    }
    errors.username = ''
    return true
  }

  const validateEmail = () => {
    const value = form.email.trim()
    if (!value) {
      errors.email = '请输入邮箱'
      return false
    }
    if (!emailPattern.test(value)) {
      errors.email = '邮箱格式不正确'
      return false
    }
    errors.email = ''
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

  const validateConfirmPassword = () => {
    if (!form.confirmPassword) {
      errors.confirmPassword = '请再次输入密码'
      return false
    }
    if (form.confirmPassword !== form.password) {
      errors.confirmPassword = '两次输入的密码不一致'
      return false
    }
    errors.confirmPassword = ''
    return true
  }

  async function handleRegister() {
    const validators = [
      validateUsername(),
      validateEmail(),
      validatePassword(),
      validateConfirmPassword(),
    ]
    if (validators.some(valid => !valid)) {
      return
    }

    loading.value = true
    try {
      await register({
        username: form.username.trim(),
        nickname: form.nickname.trim() || undefined,
        email: form.email.trim(),
        password: form.password,
      })
      window.$toast?.success('成功', '注册成功，请登录')
      router.push({ path: '/login', query: { registered: form.username.trim() } })
    } catch (error) {
      const msg = error.response?.data?.message || error.message || '注册失败，请稍后重试'
      window.$toast?.error('错误', msg)
    } finally {
      loading.value = false
    }
  }
</script>
