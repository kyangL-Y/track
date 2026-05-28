<template>
  <div class="flex flex-col gap-3">
    <div class="flex items-center">
      <button
        type="button"
        class="inline-flex items-center gap-1 text-sm text-brandColor hover:underline"
        @click="router.push('/clients')"
      >
        <span class="icon-left-arrow text-xs"></span>
        返回客户列表
      </button>
    </div>

    <div class="flex gap-3 max-lg:flex-wrap">
      <!-- 左侧面板 -->
      <div
        class="max-lg:min-w-full max-lg:max-w-full lg:sticky lg:top-[73px] flex min-w-[394px] max-w-[394px] flex-col self-start rounded-lg border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900 [&>div:last-child]:border-b-0"
      >
        <!-- 客户信息 -->
        <div class="flex w-full flex-col gap-2 border-b border-gray-200 p-4 dark:border-gray-800">
          <!-- 标签 -->
          <Tags v-model="client.tags" @add="handleAddTag" @remove="handleRemoveTag" />

          <!-- 标题 -->
          <div class="mb-4 flex flex-col gap-0.5" data-tour="client-detail-overview">
            <h3 class="text-lg font-semibold text-slate-900 dark:text-slate-100">
              {{ client.name }}
            </h3>
            <p class="text-gray-600 dark:text-gray-400">
              {{ client.jobTitle || '-' }}
            </p>
          </div>

          <!-- 活动操作按钮 -->
          <div class="flex flex-wrap gap-2">
            <button class="secondary-button flex items-center gap-1" @click="handleAddFile">
              <span class="icon-file text-xl"></span>
              添加文件
            </button>

            <button class="secondary-button flex items-center gap-1" @click="handleAddNote">
              <span class="icon-note text-xl"></span>
              添加备注
            </button>

            <button
              class="secondary-button flex items-center gap-1"
              data-tour="client-add-activity"
              @click="handleAddActivity"
            >
              <span class="icon-activity text-xl"></span>
              添加活动
            </button>
          </div>
        </div>

        <!-- 客户属性 -->
        <div class="flex w-full flex-col gap-4 border-b border-gray-200 p-4 dark:border-gray-800">
          <Accordion title="关于客户" :default-open="true">
            <div class="space-y-3">
              <!-- 邮箱 -->
              <div v-if="client.emails && client.emails.length">
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">邮箱</label>
                <div class="mt-1 flex flex-col gap-1">
                  <a
                    v-for="(email, index) in client.emails"
                    :key="index"
                    :href="`mailto:${email}`"
                    class="text-brandColor hover:underline"
                  >
                    {{ email }}
                  </a>
                </div>
              </div>

              <!-- 联系电话 -->
              <div v-if="client.contactNumbers && client.contactNumbers.length">
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">联系电话</label>
                <div class="mt-1 flex flex-col gap-1">
                  <a
                    v-for="(phone, index) in client.contactNumbers"
                    :key="index"
                    :href="`tel:${phone}`"
                    class="text-brandColor hover:underline"
                  >
                    {{ phone }}
                  </a>
                </div>
              </div>

              <!-- 公司 -->
              <div v-if="client.organization">
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">公司</label>
                <p class="mt-1 dark:text-white">{{ client.organization }}</p>
              </div>

              <!-- 地址 -->
              <div v-if="client.address">
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">地址</label>
                <p class="mt-1 dark:text-white">{{ client.address }}</p>
              </div>

              <!-- 健康分 -->
              <div>
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">健康分</label>
                <div class="mt-1 flex items-center gap-2">
                  <div class="flex-1">
                    <div class="h-2 w-full rounded-full bg-gray-200 dark:bg-gray-700">
                      <div
                        class="h-2 rounded-full transition-all"
                        :class="{
                          'bg-emerald-500': client.healthScore >= 80,
                          'bg-yellow-500': client.healthScore >= 60 && client.healthScore < 80,
                          'bg-red-500': client.healthScore < 60,
                        }"
                        :style="{ width: `${client.healthScore || 0}%` }"
                      ></div>
                    </div>
                  </div>
                  <span class="text-sm font-semibold dark:text-white">
                    {{ client.healthScore || 0 }}
                  </span>
                </div>
              </div>

              <!-- 创建时间 -->
              <div>
                <label class="text-sm font-medium text-gray-600 dark:text-gray-400">创建时间</label>
                <p class="mt-1 dark:text-white">{{ formatDate(client.createdAt) }}</p>
              </div>

              <!-- 编辑按钮 -->
              <button class="primary-button w-full" @click="handleEdit">
                <span class="icon-edit text-xl"></span>
                编辑客户信息
              </button>
            </div>
          </Accordion>
        </div>

        <!-- 所属组织 -->
        <div
          v-if="client.organizationDetails"
          class="flex w-full flex-col gap-4 border-b border-gray-200 p-4 dark:border-gray-800"
        >
          <h4 class="flex items-center justify-between font-semibold dark:text-white">
            关于组织
            <button
              class="icon-edit rounded-md p-1 text-2xl transition-all hover:bg-gray-100 dark:hover:bg-gray-950"
              @click="handleEditOrganization"
            ></button>
          </h4>

          <div class="flex gap-2">
            <!-- 组织头像 -->
            <div
              class="flex h-10 w-10 items-center justify-center rounded-full bg-brandColor text-sm font-semibold text-white"
            >
              {{ client.organizationDetails.name.charAt(0).toUpperCase() }}
            </div>

            <!-- 组织详情 -->
            <div class="flex flex-col gap-1">
              <span class="font-semibold text-brandColor">
                {{ client.organizationDetails.name }}
              </span>

              <div
                v-if="client.organizationDetails.address"
                class="flex flex-col gap-0.5 text-sm dark:text-white"
              >
                <span v-if="client.organizationDetails.address.street">
                  {{ client.organizationDetails.address.street }}
                </span>
                <span v-if="client.organizationDetails.address.city">
                  {{ client.organizationDetails.address.postcode }}
                  {{ client.organizationDetails.address.city }}
                </span>
                <span v-if="client.organizationDetails.address.state">
                  {{ client.organizationDetails.address.state }}
                </span>
                <span v-if="client.organizationDetails.address.country">
                  {{ client.organizationDetails.address.country }}
                </span>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 右侧面板 -->
      <div class="flex w-full flex-col gap-3 rounded-lg">
        <div
          class="rounded-xl border border-gray-200 bg-white p-4 dark:border-gray-800 dark:bg-gray-900"
          data-testid="client-tracking-panel"
        >
          <div class="mb-4 flex items-start justify-between gap-3">
            <div>
              <p class="text-xs font-medium uppercase tracking-[0.2em] text-blue-500">大客户追踪</p>
              <h3 class="mt-1 text-lg font-semibold text-gray-800 dark:text-white">
                下一步行动面板
              </h3>
            </div>
            <span
              v-if="clientJourney"
              class="rounded-full px-2.5 py-1 text-xs font-medium"
              :class="getJourneyToneClass(clientJourney.currentStage.tone)"
            >
              {{ clientJourney.currentStage.label }}
            </span>
          </div>

          <div v-if="journeyLoading && !clientJourney" class="py-6 text-sm text-gray-500">
            正在生成客户追踪摘要...
          </div>
          <div v-else-if="clientJourney" class="space-y-4">
            <p class="text-sm leading-6 text-gray-600 dark:text-gray-300">
              {{ clientJourney.currentStage.reason }}
            </p>

            <div class="grid gap-3 sm:grid-cols-4">
              <div class="rounded-lg bg-slate-50 p-3 dark:bg-gray-800/80">
                <p class="text-xs text-gray-500">客户健康</p>
                <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                  {{ clientJourney.summary.healthScore }}
                </p>
              </div>
              <div class="rounded-lg bg-slate-50 p-3 dark:bg-gray-800/80">
                <p class="text-xs text-gray-500">进行中项目</p>
                <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                  {{ clientJourney.summary.inProgressProjects }}
                </p>
              </div>
              <div class="rounded-lg bg-slate-50 p-3 dark:bg-gray-800/80">
                <p class="text-xs text-gray-500">风险项</p>
                <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                  {{ clientJourney.summary.riskCount }}
                </p>
              </div>
              <div class="rounded-lg bg-slate-50 p-3 dark:bg-gray-800/80">
                <p class="text-xs text-gray-500">机会项</p>
                <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                  {{ clientJourney.summary.opportunityCount }}
                </p>
              </div>
            </div>

            <div class="grid gap-2 sm:grid-cols-4">
              <div
                v-for="phase in clientJourney.phases"
                :key="phase.key"
                class="rounded-lg border p-3"
                :class="getJourneyStageClass(phase.status)"
                data-testid="client-tracking-stage"
              >
                <div class="mb-2 flex items-center justify-between gap-2">
                  <span class="text-sm font-semibold">{{ phase.label }}</span>
                  <span class="text-[11px] font-medium">
                    {{ getJourneyStageStatusLabel(phase.status) }}
                  </span>
                </div>
                <p class="text-xs leading-5 opacity-80">{{ phase.summary }}</p>
              </div>
            </div>

            <div class="grid gap-2 lg:grid-cols-2">
              <button
                v-for="action in clientJourney.actionLinks"
                :key="action.key"
                type="button"
                class="rounded-lg border border-gray-200 p-3 text-left transition hover:border-brandColor hover:bg-blue-50/70 dark:border-gray-700 dark:hover:border-brandColor dark:hover:bg-blue-900/10"
                data-testid="client-tracking-action"
                @click="openJourneyAction(action)"
              >
                <div class="flex items-center justify-between gap-3">
                  <span class="text-sm font-semibold text-gray-900 dark:text-white">
                    {{ action.label }}
                  </span>
                  <span
                    class="rounded-full px-2 py-0.5 text-[11px] font-medium"
                    :class="getJourneyToneClass(action.tone)"
                  >
                    {{ action.ctaLabel || '去执行' }}
                  </span>
                </div>
                <p class="mt-2 text-xs leading-5 text-gray-600 dark:text-gray-300">
                  {{ action.description }}
                </p>
              </button>
            </div>

            <div
              v-if="clientJourney.nextActions.length"
              class="rounded-lg bg-gray-50 px-4 py-3 dark:bg-gray-800/70"
            >
              <p class="mb-2 text-xs font-medium text-gray-500">跟进提示</p>
              <ul class="space-y-2 text-sm text-gray-700 dark:text-gray-200">
                <li
                  v-for="(tip, index) in clientJourney.nextActions"
                  :key="`${tip}-${index}`"
                  class="flex items-start gap-2"
                >
                  <span class="mt-1 h-1.5 w-1.5 rounded-full bg-brandColor"></span>
                  <span>{{ tip }}</span>
                </li>
              </ul>
            </div>
          </div>
          <div v-else class="py-6 text-sm text-gray-500">
            暂未生成客户追踪面板，可稍后刷新页面再试。
          </div>
        </div>

        <!-- 活动时间线 -->
        <div
          class="rounded-xl border border-gray-200 bg-white dark:border-gray-800 dark:bg-gray-900"
        >
          <!-- 标签页 -->
          <div class="flex border-b border-gray-200 dark:border-gray-800">
            <button
              v-for="tab in tabs"
              :key="tab.key"
              class="px-4 py-3 text-sm font-medium transition-all"
              :data-tour="tab.key === 'communications' ? 'client-communications-tab' : null"
              :class="
                activeTab === tab.key
                  ? 'border-b-2 border-brandColor text-brandColor'
                  : 'text-gray-600 hover:text-gray-800 dark:text-gray-400 dark:hover:text-gray-300'
              "
              @click="activeTab = tab.key"
            >
              {{ tab.label }}
            </button>
          </div>

          <!-- 标签页内容 -->
          <div class="p-4">
            <div
              v-if="isInsightEntry"
              class="mb-4 flex items-center justify-between gap-3 rounded-lg border border-blue-200 bg-blue-50 px-4 py-3 text-sm text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200"
            >
              <p>
                当前页面承接
                {{ sourceLabel }} 的客户经营链路，可直接记录沟通、查看进展或处理续约提醒后返回。
              </p>
              <button
                type="button"
                class="text-brandColor hover:underline"
                data-testid="client-return-insights"
                @click="goBackToInsights"
              >
                {{ sourceBackLabel }}
              </button>
            </div>

            <!-- 加载状态 -->
            <LoadingSpinner v-if="activitiesLoading" />

            <!-- 全部活动 -->
            <div v-else-if="activeTab === 'all'" class="space-y-4">
              <div
                v-for="activity in filteredActivities"
                :key="activity.id"
                class="flex gap-3 border-b border-gray-100 pb-4 last:border-0 dark:border-gray-800"
              >
                <div
                  class="flex h-10 w-10 items-center justify-center rounded-full bg-gray-100 dark:bg-gray-800"
                >
                  <span
                    :class="activity.icon"
                    class="text-xl text-gray-600 dark:text-gray-400"
                  ></span>
                </div>
                <div class="flex-1">
                  <div class="flex items-start justify-between">
                    <div>
                      <p class="font-medium dark:text-white">{{ activity.title }}</p>
                      <p class="text-sm text-gray-600 dark:text-gray-400">
                        {{ activity.description }}
                      </p>
                    </div>
                    <div class="flex items-center gap-2">
                      <span class="text-xs text-gray-500 dark:text-gray-500">
                        {{ formatDate(activity.createdAt) }}
                      </span>
                      <button
                        class="icon-edit rounded p-1 text-base text-gray-500 transition hover:bg-gray-100 dark:text-gray-300 dark:hover:bg-gray-800"
                        title="编辑活动"
                        @click="handleEditActivity(activity)"
                      ></button>
                      <button
                        class="icon-delete rounded p-1 text-base text-red-500 transition hover:bg-red-50 dark:hover:bg-red-900/20"
                        title="删除活动"
                        @click="handleDeleteActivity(activity)"
                      ></button>
                    </div>
                  </div>
                </div>
              </div>

              <!-- 空状态 -->
              <div
                v-if="filteredActivities.length === 0"
                class="flex flex-col items-center justify-center py-12 text-gray-400"
              >
                <span class="icon-activity text-6xl"></span>
                <p class="mt-2">暂无活动记录</p>
              </div>
            </div>

            <!-- 邮件 -->
            <div v-else-if="activeTab === 'emails'" class="space-y-4">
              <div
                v-for="activity in filteredActivities"
                :key="activity.id"
                class="flex gap-3 border-b border-gray-100 pb-4 last:border-0 dark:border-gray-800"
              >
                <div
                  class="flex h-10 w-10 items-center justify-center rounded-full bg-gray-100 dark:bg-gray-800"
                >
                  <span class="icon-mail text-xl text-gray-600 dark:text-gray-400"></span>
                </div>
                <div class="flex-1">
                  <div class="flex items-start justify-between">
                    <div>
                      <p class="font-medium dark:text-white">{{ activity.title }}</p>
                      <p class="text-sm text-gray-600 dark:text-gray-400">
                        {{ activity.description }}
                      </p>
                    </div>
                    <div class="flex items-center gap-2">
                      <span class="text-xs text-gray-500">{{ formatDate(activity.createdAt) }}</span>
                      <button
                        class="icon-edit rounded p-1 text-base text-gray-500 transition hover:bg-gray-100 dark:text-gray-300 dark:hover:bg-gray-800"
                        title="编辑活动"
                        @click="handleEditActivity(activity)"
                      ></button>
                      <button
                        class="icon-delete rounded p-1 text-base text-red-500 transition hover:bg-red-50 dark:hover:bg-red-900/20"
                        title="删除活动"
                        @click="handleDeleteActivity(activity)"
                      ></button>
                    </div>
                  </div>
                </div>
              </div>
              <div v-if="filteredActivities.length === 0" class="text-center text-gray-400 py-12">
                暂无邮件记录
              </div>
            </div>

            <!-- 文件 -->
            <div v-else-if="activeTab === 'files'" class="space-y-4">
              <div
                v-for="activity in filteredActivities"
                :key="activity.id"
                class="flex gap-3 border-b border-gray-100 pb-4 last:border-0 dark:border-gray-800"
              >
                <div
                  class="flex h-10 w-10 items-center justify-center rounded-full bg-gray-100 dark:bg-gray-800"
                >
                  <span class="icon-file text-xl text-gray-600 dark:text-gray-400"></span>
                </div>
                <div class="flex-1">
                  <div class="flex items-start justify-between">
                    <div>
                      <p class="font-medium dark:text-white">{{ activity.title }}</p>
                      <p class="text-sm text-gray-600 dark:text-gray-400">
                        {{ activity.description }}
                      </p>
                    </div>
                    <div class="flex items-center gap-2">
                      <span class="text-xs text-gray-500">{{ formatDate(activity.createdAt) }}</span>
                      <button
                        class="icon-edit rounded p-1 text-base text-gray-500 transition hover:bg-gray-100 dark:text-gray-300 dark:hover:bg-gray-800"
                        title="编辑活动"
                        @click="handleEditActivity(activity)"
                      ></button>
                      <button
                        class="icon-delete rounded p-1 text-base text-red-500 transition hover:bg-red-50 dark:hover:bg-red-900/20"
                        title="删除活动"
                        @click="handleDeleteActivity(activity)"
                      ></button>
                    </div>
                  </div>
                </div>
              </div>
              <div v-if="filteredActivities.length === 0" class="text-center text-gray-400 py-12">
                暂无文件
              </div>
            </div>

            <!-- 备注 -->
            <div v-else-if="activeTab === 'notes'" class="space-y-4">
              <div
                v-for="note in notes"
                :key="note.id"
                class="flex gap-3 border-b border-gray-100 pb-4 last:border-0 dark:border-gray-800"
              >
                <div
                  class="flex h-10 w-10 items-center justify-center rounded-full bg-gray-100 dark:bg-gray-800"
                >
                  <span class="icon-note text-xl text-gray-600 dark:text-gray-400"></span>
                </div>
                <div class="flex-1">
                  <div class="flex items-start justify-between">
                    <div>
                      <p class="font-medium dark:text-white">备注</p>
                      <p class="text-sm text-gray-600 dark:text-gray-400">{{ note.description }}</p>
                    </div>
                    <div class="flex items-center gap-2">
                      <span class="text-xs text-gray-500">{{ formatDate(note.createdAt) }}</span>
                      <button
                        class="icon-edit rounded p-1 text-base text-gray-500 transition hover:bg-gray-100 dark:text-gray-300 dark:hover:bg-gray-800"
                        title="编辑备注"
                        @click="handleEditNote(note)"
                      ></button>
                      <button
                        class="icon-delete rounded p-1 text-base text-red-500 transition hover:bg-red-50 dark:hover:bg-red-900/20"
                        title="删除备注"
                        @click="handleDeleteNote(note)"
                      ></button>
                    </div>
                  </div>
                </div>
              </div>
              <div v-if="notes.length === 0" class="text-center text-gray-400 py-12">暂无备注</div>
            </div>

            <!-- 通话 -->
            <div v-else-if="activeTab === 'calls'" class="space-y-4">
              <div
                v-for="activity in filteredActivities"
                :key="activity.id"
                class="flex gap-3 border-b border-gray-100 pb-4 last:border-0 dark:border-gray-800"
              >
                <div
                  class="flex h-10 w-10 items-center justify-center rounded-full bg-gray-100 dark:bg-gray-800"
                >
                  <span class="icon-phone text-xl text-gray-600 dark:text-gray-400"></span>
                </div>
                <div class="flex-1">
                  <div class="flex items-start justify-between">
                    <div>
                      <p class="font-medium dark:text-white">{{ activity.title }}</p>
                      <p class="text-sm text-gray-600 dark:text-gray-400">
                        {{ activity.description }}
                      </p>
                    </div>
                    <div class="flex items-center gap-2">
                      <span class="text-xs text-gray-500">{{ formatDate(activity.createdAt) }}</span>
                      <button
                        class="icon-edit rounded p-1 text-base text-gray-500 transition hover:bg-gray-100 dark:text-gray-300 dark:hover:bg-gray-800"
                        title="编辑活动"
                        @click="handleEditActivity(activity)"
                      ></button>
                      <button
                        class="icon-delete rounded p-1 text-base text-red-500 transition hover:bg-red-50 dark:hover:bg-red-900/20"
                        title="删除活动"
                        @click="handleDeleteActivity(activity)"
                      ></button>
                    </div>
                  </div>
                </div>
              </div>
              <div v-if="filteredActivities.length === 0" class="text-center text-gray-400 py-12">
                暂无通话记录
              </div>
            </div>

            <!-- 沟通记录 -->
            <div v-else-if="activeTab === 'communications'">
              <div
                class="mb-4 rounded-xl border border-gray-200 bg-slate-50 p-4 dark:border-gray-800 dark:bg-gray-800/60"
                data-testid="client-renewal-panel"
              >
                <div class="flex flex-wrap items-start justify-between gap-3">
                  <div>
                    <p class="text-xs font-medium uppercase tracking-[0.2em] text-blue-500">
                      续约沟通闭环
                    </p>
                    <h3 class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                      {{ renewalCommunicationPanel.currentStage.label }}
                    </h3>
                    <p class="mt-2 text-sm leading-6 text-gray-600 dark:text-gray-300">
                      {{ renewalCommunicationPanel.currentStage.reason }}
                    </p>
                  </div>
                  <span
                    class="rounded-full px-2.5 py-1 text-xs font-medium"
                    :class="getJourneyToneClass(renewalCommunicationPanel.currentStage.tone)"
                  >
                    {{ renewalCommunicationPanel.currentStage.label }}
                  </span>
                </div>

                <div class="mt-4 grid gap-3 sm:grid-cols-2 xl:grid-cols-5">
                  <div class="rounded-lg bg-white p-3 dark:bg-gray-900/80">
                    <p class="text-xs text-gray-500">已交付项目</p>
                    <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                      {{ renewalCommunicationPanel.metrics.completedProjects }}
                    </p>
                  </div>
                  <div class="rounded-lg bg-white p-3 dark:bg-gray-900/80">
                    <p class="text-xs text-gray-500">续约沟通数</p>
                    <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                      {{ renewalCommunicationPanel.metrics.renewalCommunicationCount }}
                    </p>
                  </div>
                  <div class="rounded-lg bg-white p-3 dark:bg-gray-900/80">
                    <p class="text-xs text-gray-500">最近续约沟通</p>
                    <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                      {{ renewalCommunicationPanel.metrics.lastRenewalLabel }}
                    </p>
                  </div>
                  <div class="rounded-lg bg-white p-3 dark:bg-gray-900/80">
                    <p class="text-xs text-gray-500">最近联系</p>
                    <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                      {{ renewalCommunicationPanel.metrics.lastContactLabel }}
                    </p>
                  </div>
                  <div class="rounded-lg bg-white p-3 dark:bg-gray-900/80">
                    <p class="text-xs text-gray-500">待处理提醒</p>
                    <p class="mt-1 text-lg font-semibold text-gray-900 dark:text-white">
                      {{ renewalCommunicationPanel.metrics.reminderCount }}
                    </p>
                  </div>
                </div>

                <div
                  v-if="renewalCommunicationPanel.reminders.length"
                  class="mt-4 grid gap-2 lg:grid-cols-3"
                >
                  <button
                    v-for="reminder in renewalCommunicationPanel.reminders"
                    :key="reminder.key"
                    type="button"
                    class="rounded-lg border border-dashed border-gray-300 bg-white p-3 text-left transition hover:border-brandColor hover:bg-blue-50/70 dark:border-gray-700 dark:bg-gray-900/80 dark:hover:border-brandColor dark:hover:bg-blue-900/10"
                    data-testid="client-renewal-reminder"
                    @click="handleRenewalPanelAction(reminder.action)"
                  >
                    <div class="flex items-center justify-between gap-3">
                      <span class="text-sm font-semibold text-gray-900 dark:text-white">
                        {{ reminder.label }}
                      </span>
                      <span
                        class="rounded-full px-2 py-0.5 text-[11px] font-medium"
                        :class="getJourneyToneClass(reminder.tone)"
                      >
                        {{ reminder.ctaLabel }}
                      </span>
                    </div>
                    <p class="mt-2 text-xs leading-5 text-gray-600 dark:text-gray-300">
                      {{ reminder.description }}
                    </p>
                  </button>
                </div>

                <div
                  v-if="renewalCommunicationPanel.lastCommunication"
                  class="mt-4 rounded-lg border border-gray-200 bg-white p-4 dark:border-gray-700 dark:bg-gray-900/80"
                  data-testid="client-renewal-last-communication"
                >
                  <div
                    class="flex flex-wrap items-center gap-2 text-xs text-gray-500 dark:text-gray-400"
                  >
                    <span
                      class="inline-flex items-center rounded-full bg-blue-100 px-2 py-0.5 text-blue-700 dark:bg-blue-900/50 dark:text-blue-300"
                    >
                      最近续约沟通
                    </span>
                    <span>
                      {{ formatDateTime(renewalCommunicationPanel.lastCommunication.commTime) }}
                    </span>
                    <span v-if="renewalCommunicationPanel.lastCommunication.followUpUserName">
                      &middot; {{ renewalCommunicationPanel.lastCommunication.followUpUserName }}
                    </span>
                  </div>
                  <p class="mt-2 font-medium text-gray-900 dark:text-white">
                    {{ renewalCommunicationPanel.lastCommunication.summary }}
                  </p>
                  <p
                    v-if="renewalCommunicationPanel.lastCommunication.content"
                    class="mt-1 text-sm whitespace-pre-wrap text-gray-600 dark:text-gray-300"
                  >
                    {{ renewalCommunicationPanel.lastCommunication.content }}
                  </p>
                  <p
                    v-if="renewalCommunicationPanel.lastCommunication.projectName"
                    class="mt-2 text-xs text-gray-500 dark:text-gray-400"
                  >
                    关联项目：{{ renewalCommunicationPanel.lastCommunication.projectName }}
                  </p>
                </div>

                <div class="mt-4 grid gap-2 lg:grid-cols-2">
                  <button
                    v-for="action in renewalCommunicationPanel.actions"
                    :key="action.key"
                    type="button"
                    class="rounded-lg border border-gray-200 bg-white p-3 text-left transition hover:border-brandColor hover:bg-blue-50/70 dark:border-gray-700 dark:bg-gray-900/80 dark:hover:border-brandColor dark:hover:bg-blue-900/10"
                    data-testid="client-renewal-action"
                    @click="handleRenewalPanelAction(action)"
                  >
                    <div class="flex items-center justify-between gap-3">
                      <span class="text-sm font-semibold text-gray-900 dark:text-white">
                        {{ action.label }}
                      </span>
                      <span
                        class="rounded-full px-2 py-0.5 text-[11px] font-medium"
                        :class="getJourneyToneClass(action.tone)"
                      >
                        {{ action.ctaLabel }}
                      </span>
                    </div>
                    <p class="mt-2 text-xs leading-5 text-gray-600 dark:text-gray-300">
                      {{ action.description }}
                    </p>
                  </button>
                </div>

                <div
                  v-if="renewalCommunicationPanel.nextActions.length"
                  class="mt-4 rounded-lg bg-white px-4 py-3 dark:bg-gray-900/80"
                >
                  <p class="mb-2 text-xs font-medium text-gray-500">闭环提示</p>
                  <ul class="space-y-2 text-sm text-gray-700 dark:text-gray-200">
                    <li
                      v-for="(tip, index) in renewalCommunicationPanel.nextActions"
                      :key="`${tip}-${index}`"
                      class="flex items-start gap-2"
                    >
                      <span class="mt-1 h-1.5 w-1.5 rounded-full bg-brandColor"></span>
                      <span>{{ tip }}</span>
                    </li>
                  </ul>
                </div>
              </div>

              <div class="mb-4 flex justify-end">
                <button
                  class="primary-button flex items-center gap-1"
                  data-tour="client-add-communication"
                  @click="handleAddComm"
                >
                  <span class="text-xl">+</span>
                  添加沟通记录
                </button>
              </div>

              <!-- 加载状态 -->
              <LoadingSpinner v-if="communicationsLoading" />

              <!-- 时间线 -->
              <div v-else class="space-y-4">
                <div
                  v-for="comm in communications"
                  :key="comm.id"
                  class="relative flex gap-3 border-b border-gray-100 pb-4 last:border-0 dark:border-gray-800"
                >
                  <!-- 方式图标 -->
                  <div
                    class="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-blue-50 dark:bg-blue-900/30"
                  >
                    <span
                      :class="getCommMethodIcon(comm.commMethod)"
                      class="text-xl text-blue-600 dark:text-blue-400"
                    ></span>
                  </div>
                  <!-- 内容 -->
                  <div class="flex-1 min-w-0">
                    <div class="flex items-start justify-between gap-2">
                      <div class="min-w-0 flex-1">
                        <div class="flex items-center gap-2 flex-wrap">
                          <span
                            class="inline-flex items-center rounded-full bg-blue-100 px-2 py-0.5 text-xs font-medium text-blue-700 dark:bg-blue-900/50 dark:text-blue-300"
                          >
                            {{ getCommMethodLabel(comm.commMethod) }}
                          </span>
                          <span class="text-xs text-gray-500 dark:text-gray-500">
                            {{ formatDateTime(comm.commTime) }}
                          </span>
                          <span
                            v-if="comm.followUpUserName"
                            class="text-xs text-gray-500 dark:text-gray-500"
                          >
                            &middot; {{ comm.followUpUserName }}
                          </span>
                          <span
                            v-if="getCommunicationRecordMeta(comm).isRenewal"
                            class="inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium"
                            :class="getJourneyToneClass(getCommunicationRecordMeta(comm).badgeTone)"
                          >
                            {{ getCommunicationRecordMeta(comm).badgeLabel }}
                          </span>
                        </div>
                        <p class="mt-1 font-medium dark:text-white">{{ comm.summary }}</p>
                        <p
                          v-if="comm.content"
                          class="mt-1 text-sm text-gray-600 dark:text-gray-400 whitespace-pre-wrap"
                        >
                          {{ comm.content }}
                        </p>
                        <p v-if="comm.projectName" class="mt-1 text-xs text-gray-500">
                          关联项目: {{ comm.projectName }}
                        </p>
                        <div
                          v-if="getCommunicationRecordMeta(comm).followUpDraft"
                          class="mt-3 flex flex-wrap gap-2"
                        >
                          <button
                            type="button"
                            class="rounded-md border border-blue-200 px-2.5 py-1 text-xs font-medium text-blue-700 transition hover:bg-blue-50 dark:border-blue-900/40 dark:text-blue-300 dark:hover:bg-blue-900/20"
                            data-testid="client-communication-followup"
                            @click="
                              openCommunicationDraft(getCommunicationRecordMeta(comm).followUpDraft)
                            "
                          >
                            {{ getCommunicationRecordMeta(comm).followUpLabel }}
                          </button>
                        </div>
                      </div>
                      <!-- 操作按钮 -->
                      <div class="flex shrink-0 gap-1">
                        <button
                          class="rounded p-1 text-gray-400 hover:bg-gray-100 hover:text-gray-600 dark:hover:bg-gray-800 dark:hover:text-gray-300"
                          title="编辑"
                          @click="handleEditComm(comm)"
                        >
                          <span class="icon-edit text-lg"></span>
                        </button>
                        <button
                          class="rounded p-1 text-gray-400 hover:bg-red-50 hover:text-red-500 dark:hover:bg-red-900/30"
                          title="删除"
                          @click="handleDeleteComm(comm)"
                        >
                          <span class="icon-trash text-lg"></span>
                        </button>
                      </div>
                    </div>
                  </div>
                </div>

                <!-- 空状态 -->
                <div
                  v-if="communications.length === 0"
                  class="flex flex-col items-center justify-center py-12 text-gray-400"
                >
                  <span class="icon-message text-6xl"></span>
                  <p class="mt-2">暂无沟通记录</p>
                  <button
                    class="mt-3 text-sm text-brandColor hover:underline"
                    @click="handleAddComm"
                  >
                    添加第一条沟通记录
                  </button>
                </div>

                <!-- 加载更多 -->
                <div
                  v-if="communicationsTotal > 20 && communications.length < communicationsTotal"
                  class="flex justify-center pt-2"
                >
                  <button
                    class="text-sm text-brandColor hover:underline"
                    @click="loadCommunications(communicationsPage + 1)"
                  >
                    加载更多
                  </button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- 添加备注对话框 -->
      <div
        v-if="showNoteDialog"
        class="fixed inset-0 z-50 flex items-center justify-center bg-black/50"
      >
        <div class="w-full max-w-md rounded-lg bg-white p-6 dark:bg-gray-900">
          <h3 class="mb-4 text-lg font-semibold dark:text-white">添加备注</h3>
          <div class="mb-4">
            <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
              备注内容
            </label>
            <textarea
              v-model="noteForm.content"
              rows="4"
              class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              placeholder="请输入备注内容..."
            ></textarea>
          </div>
          <div class="flex justify-end gap-3">
            <button
              type="button"
              class="rounded-md border border-gray-300 px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 dark:border-gray-600 dark:text-gray-300 dark:hover:bg-gray-800"
              @click="showNoteDialog = false"
            >
              取消
            </button>
            <button
              type="button"
              class="rounded-md bg-brandColor px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
              @click="submitNote"
            >
              保存
            </button>
          </div>
        </div>
      </div>

      <!-- 添加活动对话框 -->
      <div
        v-if="showActivityDialog"
        class="fixed inset-0 z-50 flex items-center justify-center bg-black/50"
      >
        <div class="w-full max-w-lg rounded-lg bg-white p-6 dark:bg-gray-900">
          <h3 class="mb-4 text-lg font-semibold dark:text-white">添加活动</h3>
          <div class="space-y-4">
            <div>
              <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                活动标题 *
              </label>
              <input
                v-model="activityForm.title"
                type="text"
                class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                placeholder="请输入活动标题"
              />
            </div>
            <div>
              <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                活动类型
              </label>
              <select
                v-model="activityForm.type"
                class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
              >
                <option v-for="type in activityTypes" :key="type.value" :value="type.value">
                  {{ type.label }}
                </option>
              </select>
            </div>
            <div class="grid grid-cols-2 gap-4">
              <div>
                <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                  开始时间
                </label>
                <input
                  v-model="activityForm.scheduleFrom"
                  type="datetime-local"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                />
              </div>
              <div>
                <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                  结束时间
                </label>
                <input
                  v-model="activityForm.scheduleTo"
                  type="datetime-local"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                />
              </div>
            </div>
            <div>
              <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                地点
              </label>
              <input
                v-model="activityForm.location"
                type="text"
                class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                placeholder="请输入地点"
              />
            </div>
            <div>
              <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                备注
              </label>
              <textarea
                v-model="activityForm.comment"
                rows="3"
                class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                placeholder="请输入活动备注..."
              ></textarea>
            </div>
          </div>
          <div class="mt-6 flex justify-end gap-3">
            <button
              type="button"
              class="rounded-md border border-gray-300 px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 dark:border-gray-600 dark:text-gray-300 dark:hover:bg-gray-800"
              @click="showActivityDialog = false"
            >
              取消
            </button>
            <button
              type="button"
              class="rounded-md bg-brandColor px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
              @click="submitActivity"
            >
              保存
            </button>
          </div>
        </div>
      </div>

      <!-- 添加/编辑沟通记录对话框 -->
      <div
        v-if="showCommDialog"
        class="fixed inset-0 z-50 flex items-center justify-center bg-black/50"
      >
        <div class="w-full max-w-lg rounded-lg bg-white p-6 dark:bg-gray-900">
          <h3 class="mb-4 text-lg font-semibold dark:text-white">
            {{ editingComm ? '编辑沟通记录' : '添加沟通记录' }}
          </h3>
          <div class="space-y-4">
            <div class="grid grid-cols-2 gap-4">
              <div>
                <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                  沟通时间 *
                </label>
                <input
                  v-model="commForm.commTime"
                  type="datetime-local"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                />
              </div>
              <div>
                <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                  沟通方式 *
                </label>
                <select
                  v-model="commForm.commMethod"
                  class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                >
                  <option v-for="opt in commMethodOptions" :key="opt.value" :value="opt.value">
                    {{ opt.label }}
                  </option>
                </select>
              </div>
            </div>
            <div>
              <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                沟通摘要 *
              </label>
              <input
                v-model="commForm.summary"
                type="text"
                class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                placeholder="简要描述本次沟通内容"
              />
            </div>
            <div>
              <label class="mb-2 block text-sm font-medium text-gray-700 dark:text-gray-300">
                详细内容
              </label>
              <textarea
                v-model="commForm.content"
                rows="4"
                class="w-full rounded-md border border-gray-300 px-3 py-2 focus:border-brandColor focus:outline-none dark:border-gray-700 dark:bg-gray-800 dark:text-white"
                placeholder="记录沟通的详细内容、关键决策、待办事项等..."
              ></textarea>
            </div>
          </div>
          <div class="mt-6 flex justify-end gap-3">
            <button
              type="button"
              class="rounded-md border border-gray-300 px-4 py-2 text-sm font-medium text-gray-700 hover:bg-gray-50 dark:border-gray-600 dark:text-gray-300 dark:hover:bg-gray-800"
              @click="showCommDialog = false"
            >
              取消
            </button>
            <button
              type="button"
              class="rounded-md bg-brandColor px-4 py-2 text-sm font-medium text-white hover:bg-blue-700"
              @click="submitComm"
            >
              {{ editingComm ? '更新' : '保存' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
  import LoadingSpinner from '@/components/common/LoadingSpinner.vue'
  import { ref, computed, onMounted, watch } from 'vue'
  import { useRoute, useRouter } from 'vue-router'
  import Tags from '@/components/Tags.vue'
  import Accordion from '@/components/Accordion.vue'
  import { getDetail as getClientDetail, getInsights as getClientInsights } from '@/api/client'
  import { getPerson, addPersonTag, removePersonTag } from '@/api/person'
  import {
    useClientCommunications,
    buildCommunicationDraftFromQuery,
    getCommMethodLabel,
    getCommMethodIcon,
    commMethodOptions,
  } from './composables/useClientCommunications.js'
  import {
    useClientActivities,
    getActivityIcon,
    getActivityTitle,
  } from './composables/useClientActivities.js'
  import { buildClientLifecycleJourney, formatDate, formatDateTime } from './composables/helpers.js'
  import {
    buildRenewalCommunicationPanel,
    getRenewalCommunicationRecordMeta,
  } from './composables/detailCommunication.js'
  import {
    buildRouteQueryBase,
    buildSourceContext,
    getSourceBackLabel,
    getSourceLabel,
    readQueryString,
  } from '../shared/composables/sourceContext.js'

  const route = useRoute()
  const router = useRouter()
  const clientId = route.params.id

  // 客户数据
  const client = ref({
    id: null,
    name: '',
    jobTitle: '',
    emails: [],
    contactNumbers: [],
    organization: '',
    address: '',
    healthScore: 0,
    tags: [],
    createdAt: '',
    organizationDetails: null,
  })
  const loading = ref(true)
  const journeyLoading = ref(false)
  const clientJourneyDetail = ref(null)
  const clientJourneyInsights = ref(null)

  // 标签页
  const activeTab = ref('all')
  const tabs = [
    { key: 'all', label: '全部' },
    { key: 'emails', label: '邮件' },
    { key: 'files', label: '文件' },
    { key: 'notes', label: '备注' },
    { key: 'calls', label: '通话' },
    { key: 'communications', label: '沟通记录' },
  ]
  const supportedTabKeys = new Set(tabs.map(tab => tab.key))

  const resolveTabKey = rawTab => {
    const nextTab = typeof rawTab === 'string' ? rawTab : 'all'
    return supportedTabKeys.has(nextTab) ? nextTab : 'all'
  }
  const sourceContext = computed(() =>
    buildSourceContext(
      route.query,
      readQueryString(route.query.from) === 'client-insights' ? `/clients/${clientId}/insights` : ''
    )
  )
  const insightReturnTo = computed(() => sourceContext.value.returnTo)
  const routeQueryBase = computed(() => buildRouteQueryBase(sourceContext.value))
  const isInsightEntry = computed(
    () => !!sourceContext.value.from || !!sourceContext.value.returnTo
  )
  const sourceLabel = computed(() => getSourceLabel(sourceContext.value.from))
  const sourceBackLabel = computed(() => getSourceBackLabel(sourceContext.value.from))

  const goBackToInsights = () => {
    if (insightReturnTo.value) {
      router.push(insightReturnTo.value)
      return
    }
    router.push(`/clients/${clientId}/insights`)
  }

  const clientJourney = computed(() => {
    if (!clientJourneyDetail.value || !clientJourneyInsights.value) return null
    return buildClientLifecycleJourney(clientJourneyDetail.value, clientJourneyInsights.value, {
      clientId,
    })
  })

  const getJourneyStageClass = status => {
    const map = {
      done: 'border-green-200 bg-green-50 text-green-700 dark:border-green-900/40 dark:bg-green-900/20 dark:text-green-300',
      current:
        'border-blue-200 bg-blue-50 text-blue-700 dark:border-blue-900/40 dark:bg-blue-900/20 dark:text-blue-200',
      pending:
        'border-gray-200 bg-gray-50 text-gray-600 dark:border-gray-700 dark:bg-gray-800/70 dark:text-gray-300',
    }
    return map[status] || map.pending
  }

  const getJourneyToneClass = tone => {
    const map = {
      primary: 'bg-blue-100 text-blue-700 dark:bg-blue-900/30 dark:text-blue-200',
      success: 'bg-green-100 text-green-700 dark:bg-green-900/30 dark:text-green-300',
      warning: 'bg-amber-100 text-amber-700 dark:bg-amber-900/30 dark:text-amber-300',
      info: 'bg-slate-100 text-slate-700 dark:bg-slate-800 dark:text-slate-200',
    }
    return map[tone] || map.info
  }

  const getJourneyStageStatusLabel = status => {
    const map = {
      done: '已完成',
      current: '当前',
      pending: '待推进',
    }
    return map[status] || '待推进'
  }

  const openJourneyAction = action => {
    if (!action?.to) return
    router.push(action.to)
  }

  const handleRenewalPanelAction = action => {
    if (!action) return
    if (action.type === 'draft' && action.draft) {
      openCommunicationDraft(action.draft)
      return
    }
    if (action.to) {
      router.push(action.to)
    }
  }

  const clearCommunicationDraftQuery = () => {
    const nextQuery = { ...route.query }
    delete nextQuery.action
    delete nextQuery.summary
    delete nextQuery.content
    delete nextQuery.commMethod
    delete nextQuery.projectId
    router.replace({ path: route.path, query: nextQuery })
  }

  // --- Composables ---
  const {
    activities,
    notes,
    activitiesLoading,
    filteredActivities,
    loadActivities,
    loadNotes,
    showNoteDialog,
    noteForm,
    handleAddNote,
    submitNote,
    handleEditNote,
    handleDeleteNote,
    showActivityDialog,
    activityForm,
    activityTypes,
    handleAddActivity,
    submitActivity,
    handleEditActivity,
    handleDeleteActivity,
  } = useClientActivities(clientId, activeTab)

  const {
    communications,
    communicationsLoading,
    communicationsTotal,
    communicationsPage,
    showCommDialog,
    editingComm,
    commForm,
    loadCommunications,
    openCommunicationDraft,
    handleAddComm,
    handleEditComm,
    submitComm,
    handleDeleteComm,
  } = useClientCommunications(clientId)
  const renewalCommunicationPanel = computed(() =>
    buildRenewalCommunicationPanel({
      clientJourney: clientJourney.value,
      clientName: client.value.name,
      projects: clientJourneyDetail.value?.projects || [],
      communications: communications.value,
      insightReturnTo: insightReturnTo.value,
      routeQueryBase: routeQueryBase.value,
    })
  )
  const communicationRecordMetaMap = computed(
    () =>
      new Map(
        communications.value.map(comm => [
          comm.id,
          getRenewalCommunicationRecordMeta({
            clientName: client.value.name,
            comm,
            projects: clientJourneyDetail.value?.projects || [],
            recommendation: renewalCommunicationPanel.value?.nextActions?.[0] || '',
          }),
        ])
      )
  )
  const getCommunicationRecordMeta = comm => communicationRecordMetaMap.value.get(comm.id) || {}

  // 加载客户数据
  const loadClient = async () => {
    loading.value = true
    try {
      const response = await getPerson(clientId)
      const data = response
      client.value = {
        id: data.id,
        name: data.name || '',
        jobTitle: data.jobTitle || data.job_title || '',
        emails: data.emails || [],
        contactNumbers: data.contactNumbers || data.contact_numbers || [],
        organization: data.organization?.name || data.organizationName || '',
        organizationId: data.organizationId || data.organization_id,
        address: data.address || '',
        healthScore: data.healthScore || data.health_score || 0,
        tags: data.tags || [],
        createdAt: data.createdAt || data.created_at || '',
        organizationDetails: data.organization || null,
      }
      return true
    } catch (error) {
      console.error('加载客户失败', error)
      window.$toast.error('加载客户数据失败')
      client.value = {
        id: clientId,
        name: '加载失败',
        jobTitle: '',
        emails: [],
        contactNumbers: [],
        organization: '',
        address: '',
        healthScore: 0,
        tags: [],
        createdAt: '',
        organizationDetails: null,
      }
      return false
    } finally {
      loading.value = false
    }
  }

  const loadJourneyPanel = async () => {
    journeyLoading.value = true
    try {
      const [detailData, insightsData] = await Promise.all([
        getClientDetail(clientId),
        getClientInsights(clientId),
      ])
      clientJourneyDetail.value = detailData
      clientJourneyInsights.value = insightsData
    } catch (error) {
      console.error('加载客户追踪面板失败', error)
      clientJourneyDetail.value = null
      clientJourneyInsights.value = null
    } finally {
      journeyLoading.value = false
    }
  }

  // 标签管理
  const handleAddTag = async tag => {
    try {
      await addPersonTag(clientId, { tag })
      window.$toast.success('标签添加成功')
    } catch (error) {
      console.error('添加标签失败', error)
      window.$toast.error('添加标签失败')
    }
  }

  const handleRemoveTag = async tag => {
    try {
      await removePersonTag(clientId, tag.id)
      window.$toast.success('标签移除成功')
    } catch (error) {
      console.error('移除标签失败', error)
      window.$toast.error('移除标签失败')
    }
  }

  // 导航操作
  const handleEdit = () => {
    router.push(`/clients/${clientId}/edit`)
  }

  const handleEditOrganization = () => {
    if (client.value.organizationId) {
      router.push(`/organizations/${client.value.organizationId}/edit`)
    } else {
      window.$toast.info('该客户未关联组织')
    }
  }

  const handleAddFile = () => {
    window.$toast.info('添加文件功能开发中')
  }

  watch(
    () => route.query.tab,
    tab => {
      const nextTab = resolveTabKey(tab)
      if (activeTab.value !== nextTab) {
        activeTab.value = nextTab
      }
    },
    { immediate: true }
  )

  watch(activeTab, tab => {
    const nextTab = tab === 'all' ? undefined : tab
    const currentTab = typeof route.query.tab === 'string' ? route.query.tab : undefined
    if (nextTab === currentTab || (!nextTab && !currentTab)) return

    const nextQuery = { ...route.query }
    if (nextTab) {
      nextQuery.tab = nextTab
    } else {
      delete nextQuery.tab
    }
    router.replace({ path: route.path, query: nextQuery })
  })

  watch(
    [activeTab, () => route.query.action],
    ([tab, action]) => {
      if (tab !== 'communications' || action !== 'new-communication') return
      openCommunicationDraft(buildCommunicationDraftFromQuery(route.query))
      clearCommunicationDraftQuery()
    },
    { immediate: true }
  )

  onMounted(async () => {
    const loaded = await loadClient()
    if (!loaded) return
    await loadJourneyPanel()
    loadActivities()
    loadNotes()
    loadCommunications()
  })
</script>
