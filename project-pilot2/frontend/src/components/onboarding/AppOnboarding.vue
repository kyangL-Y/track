<template>
  <Teleport to="body">
    <Transition name="pp-onboarding-hub">
      <div
        v-if="hubOpen"
        class="fixed inset-0 z-[320] flex items-center justify-center bg-slate-950/60 p-4 backdrop-blur-sm"
        @click.self="closeHub"
      >
        <div
          class="w-full max-w-5xl rounded-3xl border border-slate-200 bg-white p-6 shadow-2xl dark:border-slate-700 dark:bg-slate-900 md:p-8"
        >
          <div class="flex flex-col gap-3 md:flex-row md:items-start md:justify-between">
            <div class="max-w-2xl">
              <p class="text-xs font-semibold uppercase tracking-[0.22em] text-indigo-500">
                新手引导
              </p>
              <h2 class="mt-2 text-2xl font-bold text-slate-900 dark:text-white">
                四层分级上手地图
              </h2>
              <p class="mt-3 text-sm leading-6 text-slate-600 dark:text-slate-300">
                你不用一次把所有功能都看完。先选一层开始，系统会按目标带你走完整段流程。
              </p>
            </div>
            <button
              type="button"
              class="inline-flex h-10 w-10 items-center justify-center rounded-full border border-slate-200 text-slate-500 transition hover:bg-slate-100 hover:text-slate-900 dark:border-slate-700 dark:text-slate-400 dark:hover:bg-slate-800 dark:hover:text-white"
              aria-label="关闭新手引导中心"
              @click="closeHub"
            >
              <span class="icon-close text-base"></span>
            </button>
          </div>

          <div class="mt-6 grid gap-4 xl:grid-cols-2">
            <article
              v-for="tour in visibleTours"
              :key="tour.id"
              class="rounded-2xl border p-5 transition-all"
              :class="cardClass(tour.id)"
            >
              <div class="flex items-start justify-between gap-3">
                <div>
                  <div class="flex flex-wrap items-center gap-2">
                    <h3 class="text-lg font-semibold text-slate-900 dark:text-white">
                      {{ tour.title }}
                    </h3>
                    <span
                      v-if="tour.recommended"
                      class="rounded-full bg-indigo-50 px-2.5 py-1 text-[11px] font-semibold text-indigo-600 dark:bg-indigo-500/15 dark:text-indigo-300"
                    >
                      推荐先看
                    </span>
                    <span
                      v-if="isCompleted(tour.id)"
                      class="rounded-full bg-emerald-50 px-2.5 py-1 text-[11px] font-semibold text-emerald-600 dark:bg-emerald-500/15 dark:text-emerald-300"
                    >
                      已完成
                    </span>
                  </div>
                  <p class="mt-2 text-sm leading-6 text-slate-600 dark:text-slate-300">
                    {{ tour.description }}
                  </p>
                </div>
                <span
                  class="rounded-full bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-500 dark:bg-slate-800 dark:text-slate-300"
                >
                  {{ tour.stepsCount }} 步
                </span>
              </div>

              <p class="mt-4 text-sm text-slate-500 dark:text-slate-400">{{ tour.summary }}</p>

              <p
                v-if="getTourNotice(tour.id)"
                class="mt-4 rounded-xl border border-amber-200 bg-amber-50 px-3 py-2 text-xs leading-5 text-amber-700 dark:border-amber-500/20 dark:bg-amber-500/10 dark:text-amber-200"
              >
                {{ getTourNotice(tour.id) }}
              </p>

              <div class="mt-5 flex flex-wrap items-center gap-3">
                <button
                  type="button"
                  class="inline-flex min-h-[42px] items-center justify-center rounded-xl px-4 text-sm font-semibold transition"
                  :class="startButtonClass(tour.id)"
                  :disabled="isTourDisabled(tour.id)"
                  @click="handleStart(tour.id)"
                >
                  {{ isCompleted(tour.id) ? '重新开始这一层' : '开始这一层' }}
                </button>
                <span class="text-xs text-slate-400 dark:text-slate-500">
                  {{
                    tour.id === 'main-flow'
                      ? '建议第一次先从这一层开始。'
                      : '可独立开始，不需要按顺序全部完成。'
                  }}
                </span>
              </div>
            </article>
          </div>
        </div>
      </div>
    </Transition>
  </Teleport>
</template>

<script setup>
  import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
  import { useRoute } from 'vue-router'
  import { useUserStore } from '@/stores/user'
  import {
    clearOnboardingAutoStartFlag,
    readOnboardingFlowContext,
    readOnboardingStatus,
    shouldAutoStartOnboarding,
  } from '@/composables/onboardingState'
  import {
    ONBOARDING_TOURS,
    getOnboardingTourBlocker,
    startOnboardingTour,
  } from '@/composables/useAppOnboarding'

  const route = useRoute()
  const userStore = useUserStore()
  const hubOpen = ref(false)

  const currentUserId = computed(() =>
    String(userStore.userInfo?.userId || userStore.userInfo?.id || '')
  )

  const visibleTours = computed(() => {
    return ONBOARDING_TOURS.filter(tour => !tour.requiresAdmin || userStore.isAdmin)
  })

  const isCompleted = tourId => {
    if (!currentUserId.value) return false
    return readOnboardingStatus(currentUserId.value, tourId)?.status === 'completed'
  }

  const getTourNotice = tourId => {
    if (tourId === 'admin-flow' && !userStore.isAdmin) {
      return '当前账号不是系统管理员，这一层不会开放。'
    }

    const blocker = getOnboardingTourBlocker(tourId)
    if (blocker) {
      return blocker
    }

    if (tourId === 'execution-flow') {
      const flowContext = readOnboardingFlowContext()
      if (flowContext.projectId) {
        return `已检测到项目 #${flowContext.projectId}，可以直接演示项目执行链路。`
      }
    }

    return ''
  }

  const isTourDisabled = tourId => {
    if (tourId === 'admin-flow' && !userStore.isAdmin) return true
    return Boolean(getOnboardingTourBlocker(tourId))
  }

  const cardClass = tourId => {
    if (isTourDisabled(tourId)) {
      return 'border-slate-200 bg-slate-50/80 dark:border-slate-700 dark:bg-slate-800/40'
    }

    if (isCompleted(tourId)) {
      return 'border-emerald-200 bg-emerald-50/60 dark:border-emerald-500/20 dark:bg-emerald-500/10'
    }

    return 'border-slate-200 bg-white dark:border-slate-700 dark:bg-slate-900'
  }

  const startButtonClass = tourId => {
    if (isTourDisabled(tourId)) {
      return 'cursor-not-allowed bg-slate-200 text-slate-400 dark:bg-slate-800 dark:text-slate-500'
    }

    return 'bg-indigo-600 text-white hover:bg-indigo-700 dark:bg-indigo-500 dark:hover:bg-indigo-600'
  }

  const openHub = () => {
    if (!userStore.isLoggedIn || route.meta.layout === 'anonymous') return
    hubOpen.value = true
  }

  const closeHub = () => {
    hubOpen.value = false
  }

  const tryAutoStart = () => {
    if (!userStore.isLoggedIn || route.meta.layout === 'anonymous') return
    if (!currentUserId.value) return
    if (!shouldAutoStartOnboarding(currentUserId.value)) return
    openHub()
    clearOnboardingAutoStartFlag()
  }

  const handleStart = async tourId => {
    if (isTourDisabled(tourId) || !currentUserId.value) return

    closeHub()
    await startOnboardingTour({
      userId: currentUserId.value,
      tourId,
      force: true,
    })
  }

  onMounted(() => {
    window.emitter?.on('onboarding:start-main', openHub)
  })

  onUnmounted(() => {
    window.emitter?.off('onboarding:start-main', openHub)
  })

  watch(
    [() => route.path, () => route.meta.layout, () => userStore.isLoggedIn, currentUserId],
    () => {
      tryAutoStart()
    },
    { immediate: true }
  )
</script>

<style scoped>
  .pp-onboarding-hub-enter-active,
  .pp-onboarding-hub-leave-active {
    transition: opacity 0.18s ease;
  }

  .pp-onboarding-hub-enter-active > div,
  .pp-onboarding-hub-leave-active > div {
    transition:
      transform 0.18s ease,
      opacity 0.18s ease;
  }

  .pp-onboarding-hub-enter-from,
  .pp-onboarding-hub-leave-to {
    opacity: 0;
  }

  .pp-onboarding-hub-enter-from > div,
  .pp-onboarding-hub-leave-to > div {
    opacity: 0;
    transform: translateY(8px) scale(0.985);
  }
</style>
