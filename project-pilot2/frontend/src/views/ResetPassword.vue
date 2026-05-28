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
                RESET SECURITY
              </div>
              <h2 class="mt-5 text-[2.35rem] font-semibold leading-[1.08] tracking-[-0.04em]">
                设置新的访问密码，把账号重新拉回安全、可控的状态
              </h2>
              <p class="mt-4 max-w-[360px] text-sm leading-7 text-white/84">
                旧链接当前不可用，人工重置申请马上就绪，只需联系管理员或走上方支持通道。
              </p>
            </div>

            <div class="mt-10 grid gap-3 sm:grid-cols-2">
              <div class="rounded-2xl border border-white/15 bg-white/10 p-4 backdrop-blur">
                <div class="text-[11px] font-semibold tracking-[0.18em] text-white/65">
                  安全验证
                </div>
                <div class="mt-2 text-2xl font-semibold">线下流程</div>
                <p class="mt-2 text-xs leading-6 text-white/78">
                  由管理员审核申请后重置密码，确保旧链接不会被滥用。
                </p>
              </div>
              <div class="rounded-2xl border border-white/15 bg-white/10 p-4 backdrop-blur">
                <div class="text-[11px] font-semibold tracking-[0.18em] text-white/65">
                  可控流程
                </div>
                <div class="mt-2 text-2xl font-semibold">持续透明</div>
                <p class="mt-2 text-xs leading-6 text-white/78">
                  所有手动请求都记录在案，便于追踪和复查。
                </p>
              </div>
            </div>
          </div>

          <div class="relative space-y-3">
            <div class="text-xs font-semibold tracking-[0.2em] text-white/65">完成后可继续</div>
            <ul class="grid gap-3 text-sm">
              <li
                class="flex items-center gap-3 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur"
              >
                <span class="h-2.5 w-2.5 rounded-full bg-cyan-300"></span>
                使用新密码回到登录页继续访问工作台
              </li>
              <li
                class="flex items-center gap-3 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur"
              >
                <span class="h-2.5 w-2.5 rounded-full bg-violet-200"></span>
                放弃旧重置链接，走人工申请路径避免误导
              </li>
              <li
                class="flex items-center gap-3 rounded-2xl border border-white/15 bg-white/10 px-4 py-3 backdrop-blur"
              >
                <span class="h-2.5 w-2.5 rounded-full bg-emerald-300"></span>
                移动端与暗色模式也保持同一风格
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
              密码重置申请已转为人工流程
            </p>
            <p class="mt-2 text-sm leading-6 text-slate-500 dark:text-slate-400">
              旧重置链接当前不可用，但你可以填写下方表单，由管理员协助处理。
            </p>
          </div>

          <div class="mx-auto flex max-w-[520px] flex-col space-y-6">
            <div>
              <div
                class="inline-flex items-center rounded-full border border-brandColor/10 bg-brandColor/5 px-3 py-1 text-xs font-semibold tracking-[0.22em] text-brandColor dark:border-brandColor/20 dark:bg-brandColor/10"
              >
                RESET FLOW MANUAL
              </div>
              <h1
                class="mt-4 text-[2rem] font-semibold tracking-[-0.04em] text-slate-950 dark:text-white"
              >
                旧链接已过期？尝试人工重置
              </h1>
              <p class="mt-2 text-sm leading-7 text-slate-500 dark:text-slate-400">
                当前实例尚未开通邮箱找回，管理员才能直接重置。填写下面的信息并复制申请内容，立即发给管理员或通过下方支持入口提交。
              </p>
            </div>

            <div
              class="rounded-[28px] border border-slate-200/75 bg-white/84 p-5 shadow-[0_22px_60px_rgba(148,163,184,0.14)] backdrop-blur dark:border-slate-800/80 dark:bg-slate-950/62 sm:p-6"
            >
              <div class="grid gap-4">
                <div>
                  <label
                    class="mb-1.5 block text-xs font-semibold tracking-[0.12em] text-slate-700 dark:text-slate-200 required"
                  >
                    用户名 / 邮箱
                  </label>
                  <input
                    v-model="form.identifier"
                    type="text"
                    placeholder="请输入用户名或注册邮箱"
                    class="w-full rounded-xl border border-slate-200/80 bg-white/90 px-4 py-3 text-[15px] shadow-[inset_0_1px_2px_rgba(15,23,42,0.04)] focus:border-brandColor focus:outline-none dark:border-slate-700 dark:bg-slate-900/90 dark:text-white"
                  />
                </div>

                <div>
                  <label
                    class="mb-1.5 block text-xs font-semibold tracking-[0.12em] text-slate-700 dark:text-slate-200"
                  >
                    情况说明 / 备注
                  </label>
                  <textarea
                    v-model="form.note"
                    rows="3"
                    placeholder="例如：旧链接失效、账号归属人、紧急程度等"
                    class="w-full rounded-xl border border-slate-200/80 bg-white/90 px-4 py-3 text-[15px] shadow-[inset_0_1px_2px_rgba(15,23,42,0.04)] focus:border-brandColor focus:outline-none dark:border-slate-700 dark:bg-slate-900/90 dark:text-white"
                  ></textarea>
                </div>

                <div
                  class="rounded-2xl border border-slate-200/70 bg-white/70 px-4 py-4 text-sm text-slate-600 dark:border-slate-800 dark:bg-slate-900/55 dark:text-slate-300"
                >
                  <p
                    class="text-xs font-semibold tracking-[0.18em] text-slate-500 dark:text-slate-400"
                  >
                    人工重置申请内容
                  </p>
                  <p class="mt-2 leading-6 whitespace-pre-line">{{ manualRequestText }}</p>
                </div>

                <div class="flex flex-col gap-3 sm:flex-row sm:items-center">
                  <button
                    type="button"
                    class="flex-1 rounded-2xl border border-brandColor bg-brandColor/95 px-5 py-3 text-sm font-semibold text-white transition hover:bg-brandColor/80 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/60"
                    @click="copyManualRequest"
                  >
                    {{ copied ? '已复制申请内容' : '复制人工重置申请' }}
                  </button>
                  <span class="text-xs text-slate-500 dark:text-slate-400">
                    如果本地剪贴板受限，请手动选择并复制。
                  </span>
                </div>

                <div class="grid gap-3 text-sm">
                  <a
                    v-if="supportEmailHref"
                    :href="supportEmailHref"
                    class="rounded-2xl border border-slate-200/80 bg-white/80 px-4 py-3 text-center text-sm font-semibold text-brandColor transition hover:bg-brandColor/10 dark:border-slate-800 dark:bg-slate-900/60"
                  >
                    通过邮件联系管理员：{{ supportEmail }}
                  </a>
                  <a
                    v-if="supportUrl"
                    :href="supportUrl"
                    target="_blank"
                    rel="noopener noreferrer"
                    class="rounded-2xl border border-slate-200/80 bg-slate-900/80 px-4 py-3 text-center text-sm font-semibold text-white transition hover:bg-slate-800 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/60"
                  >
                    前往支持入口提交工单
                  </a>
                </div>

                <div
                  class="mt-3 border-t border-slate-200/70 pt-4 text-xs text-slate-500 dark:border-slate-800 dark:text-slate-400"
                >
                  <p>旧重置链接当前无效，请勿再次尝试访问它。</p>
                  <p>管理员确认身份后，会手动执行密码重置。</p>
                </div>
              </div>
            </div>

            <div class="flex justify-between text-xs text-slate-500 dark:text-slate-400">
              <router-link
                class="rounded-lg px-2.5 py-1.5 font-semibold text-brandColor transition hover:bg-brandColor/5 hover:text-blue-700 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-brandColor/60"
                to="/login"
              >
                返回登录
              </router-link>
              <span>此页面仅展示人工降级入口，不再调用不存在的重置接口。</span>
            </div>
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
  import { computed, reactive, ref } from 'vue'

  const form = reactive({
    identifier: '',
    note: '',
  })
  const copied = ref(false)

  const supportEmail = import.meta.env.VITE_SUPPORT_EMAIL || ''
  const supportUrl = import.meta.env.VITE_SUPPORT_URL || ''

  const manualRequestText = computed(() => {
    const headline = '人工密码重置请求'
    const identifier = form.identifier?.trim() || '（未填写用户名/邮箱）'
    const note = form.note?.trim() || '（未填写备注）'
    return `${headline}\n账号：${identifier}\n说明：${note}\n旧重置链接已失效，请审核身份并手动重置。`
  })

  const supportEmailHref = computed(() => {
    if (!supportEmail) {
      return ''
    }

    const params = new URLSearchParams({
      subject: '人工密码重置申请',
      body: manualRequestText.value,
    })

    return `mailto:${supportEmail}?${params.toString()}`
  })

  function fallbackCopy(text) {
    const textarea = document.createElement('textarea')
    textarea.value = text
    textarea.style.position = 'fixed'
    textarea.style.top = '-9999px'
    document.body.appendChild(textarea)
    textarea.focus()
    textarea.select()
    document.execCommand('copy')
    document.body.removeChild(textarea)
  }

  async function copyManualRequest() {
    try {
      if (navigator.clipboard?.writeText) {
        await navigator.clipboard.writeText(manualRequestText.value)
      } else {
        fallbackCopy(manualRequestText.value)
      }
      copied.value = true
      setTimeout(() => {
        copied.value = false
      }, 2000)
    } catch {
      fallbackCopy(manualRequestText.value)
      copied.value = true
      setTimeout(() => {
        copied.value = false
      }, 2000)
    }
  }
</script>
