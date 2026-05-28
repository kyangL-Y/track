<template>
  <div class="flex flex-col gap-3">
    <!-- 页面头部 -->
    <div class="flex items-center justify-between gap-3">
      <div class="flex items-center gap-3">
        <h1 class="text-lg font-semibold text-slate-900 dark:text-slate-100">报价管理</h1>
        <span
          v-if="isSourceEntry"
          class="inline-flex items-center rounded-full bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-600 dark:bg-slate-800 dark:text-slate-200"
        >
          来源：{{ sourceLabel }}
        </span>
      </div>

      <button
        v-if="isSourceEntry && returnTo"
        type="button"
        class="secondary-button h-8 rounded-md px-2.5 text-xs"
        @click="handleBackToSource"
      >
        {{ sourceBackLabel }}
      </button>

      <router-link
        :to="quoteCreateRoute"
        class="primary-button h-8 rounded-md px-2.5 text-xs"
        data-tour="quotes-create"
      >
        <span class="icon-add text-base"></span>
        创建报价
      </router-link>
    </div>

    <!-- DataGrid -->
    <DataGrid
      ref="datagridRef"
      :src="apiUrl"
      :request-params="datagridRequestParams"
      :record-filter="matchesClientContext"
      class="rounded-2xl overflow-hidden shadow-sm"
    />
  </div>
</template>

<script setup>
  import { computed, ref } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import DataGrid from '@/components/DataGrid/index.vue'
  import {
    buildRouteQueryBase,
    buildSourceContext,
    getSourceBackLabel,
    getSourceLabel,
  } from '../shared/composables/sourceContext.js'

  const datagridRef = ref(null)
  const apiUrl = '/quotes'
  const route = useRoute()
  const router = useRouter()
  const sourceContext = computed(() => buildSourceContext(route.query))
  const returnTo = computed(() => sourceContext.value.returnTo)
  const sourceLabel = computed(() => getSourceLabel(sourceContext.value.from))
  const sourceBackLabel = computed(() => getSourceBackLabel(sourceContext.value.from))
  const isSourceEntry = computed(() => !!sourceContext.value.from || !!sourceContext.value.returnTo)
  const hasClientScope = computed(() =>
    Boolean(sourceContext.value.clientId || sourceContext.value.clientName)
  )
  const routeQueryBase = computed(() => buildRouteQueryBase(sourceContext.value))

  const quoteCreateRoute = computed(() => ({
    path: '/quotes/create',
    query: buildRouteQueryBase(sourceContext.value, {
      personId: hasClientScope.value ? sourceContext.value.clientId || undefined : undefined,
    }),
  }))

  const datagridRequestParams = computed(() => ({
    personId: hasClientScope.value ? sourceContext.value.clientId || undefined : undefined,
    clientId: hasClientScope.value ? sourceContext.value.clientId || undefined : undefined,
    clientName: hasClientScope.value ? sourceContext.value.clientName || undefined : undefined,
  }))

  const normalizeText = value => (typeof value === 'string' ? value.trim() : '')
  const normalizeId = value => {
    const textValue = normalizeText(value)
    if (textValue) return textValue
    const numberValue = Number(value)
    return Number.isFinite(numberValue) ? String(numberValue) : ''
  }

  const matchesClientContext = record => {
    if (!hasClientScope.value) return true

    const routeClientId = normalizeId(sourceContext.value.clientId)
    const routeClientName = normalizeText(sourceContext.value.clientName)
    if (!routeClientId && !routeClientName) return true

    const recordPersonId = normalizeId(
      record?.personId ?? record?.person_id ?? record?.clientId ?? record?.client_id
    )
    const recordClientName = normalizeText(
      record?.clientName ?? record?.client_name ?? record?.personName ?? record?.person_name
    )

    if (routeClientId) {
      return recordPersonId === routeClientId
    }
    if (routeClientName) {
      // 某些接口不返回客户名，避免误筛空。
      if (!recordClientName) return true
      return recordClientName === routeClientName
    }
    return false
  }

  const handleBackToSource = () => {
    if (returnTo.value) {
      router.push(returnTo.value)
      return
    }
    router.push({
      path: '/quotes',
      query: Object.keys(routeQueryBase.value).length ? routeQueryBase.value : undefined,
    })
  }
</script>

<style scoped>
  .primary-button {
    @apply inline-flex items-center justify-center gap-x-2 rounded-xl bg-brandColor px-4 py-2 text-sm font-semibold text-white shadow-sm hover:bg-blue-700 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-brandColor;
  }

  .secondary-button {
    @apply inline-flex items-center justify-center gap-x-2 rounded-xl border border-slate-200 bg-white px-4 py-2 text-sm font-semibold text-slate-700 shadow-sm hover:bg-slate-50 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-slate-300 dark:border-slate-700 dark:bg-slate-900 dark:text-slate-200 dark:hover:bg-slate-800;
  }
</style>
