<template>
  <section class="basehub-card member-panel">
    <div class="basehub-section-header">
      <div>
        <strong>成员协作</strong>
        <p>当前角色：{{ currentRoleLabel }}。Owner 可管理成员，Editor 与 Viewer 可查看协作者。</p>
      </div>
      <span>{{ members.length }}</span>
    </div>

    <div class="member-toolbar">
      <div class="member-role-strip">
        <span class="member-pill role-owner">owner</span>
        <span class="member-pill role-editor">editor</span>
        <span class="member-pill role-viewer">viewer</span>
      </div>
      <span class="member-mode" :class="{ limited: !canManageMembers }">
        {{ canManageMembers ? '可邀请与调整角色' : '仅查看成员列表' }}
      </span>
    </div>

    <form v-if="canManageMembers" class="member-search-form" @submit.prevent="handleSearch">
      <input
        v-model.trim="keyword"
        class="basehub-input"
        type="text"
        placeholder="搜索用户名 / 昵称 / 邮箱"
        :disabled="inviteSearching"
      />
      <select v-model="selectedRole" class="basehub-select" :disabled="saving">
        <option value="editor">editor</option>
        <option value="viewer">viewer</option>
      </select>
      <button class="basehub-secondary" type="submit" :disabled="inviteSearching">
        {{ inviteSearching ? '搜索中...' : '搜索候选人' }}
      </button>
    </form>

    <div v-if="canManageMembers" class="candidate-list">
      <div class="member-subtitle">
        <strong>可邀请用户</strong>
        <small>{{ inviteCandidates.length }}</small>
      </div>
      <div v-if="!inviteCandidates.length" class="member-empty">
        先搜索用户，再从结果中添加到当前 Base。
      </div>
      <article
        v-for="candidate in inviteCandidates"
        :key="candidate.id"
        class="member-row candidate-row"
      >
        <div class="member-meta">
          <strong>{{ candidate.nickname || candidate.username || `用户 #${candidate.id}` }}</strong>
          <span>{{ candidate.email || candidate.username || '未提供邮箱' }}</span>
        </div>
        <button
          class="basehub-primary slim"
          type="button"
          :disabled="saving"
          @click="handleAddMember(candidate)"
        >
          添加为 {{ selectedRole }}
        </button>
      </article>
    </div>

    <div class="member-list">
      <div class="member-subtitle">
        <strong>当前成员</strong>
        <small>{{ members.length }}</small>
      </div>
      <div v-if="membersLoading" class="member-empty">成员列表加载中...</div>
      <div v-else-if="!members.length" class="member-empty">当前 Base 还没有协作者。</div>
      <article
        v-for="member in members"
        :key="`${member.isOwner}-${member.id}-${member.userId}`"
        class="member-row"
      >
        <div class="member-meta">
          <strong>{{ member.nickname || member.username || `用户 #${member.userId}` }}</strong>
          <span>{{ member.email || member.username || '未提供邮箱' }}</span>
        </div>
        <div class="member-actions">
          <span v-if="member.isOwner" class="member-pill role-owner">owner</span>
          <template v-else-if="canManageMembers">
            <select
              class="basehub-select slim"
              :value="member.role"
              :disabled="saving"
              @change="handleRoleChange(member, $event)"
            >
              <option value="editor">editor</option>
              <option value="viewer">viewer</option>
            </select>
            <button
              class="basehub-ghost slim"
              type="button"
              :disabled="saving"
              @click="$emit('remove-member', member)"
            >
              移除
            </button>
          </template>
          <span v-else class="member-pill" :class="`role-${member.role || 'viewer'}`">
            {{ member.role || 'viewer' }}
          </span>
        </div>
      </article>
    </div>
  </section>
</template>

<script setup>
  import { computed, ref } from 'vue'

  const props = defineProps({
    members: {
      type: Array,
      default: () => [],
    },
    inviteCandidates: {
      type: Array,
      default: () => [],
    },
    membersLoading: {
      type: Boolean,
      default: false,
    },
    inviteSearching: {
      type: Boolean,
      default: false,
    },
    saving: {
      type: Boolean,
      default: false,
    },
    currentRole: {
      type: String,
      default: '',
    },
    canManageMembers: {
      type: Boolean,
      default: false,
    },
  })

  const emit = defineEmits([
    'search-candidates',
    'add-member',
    'update-member-role',
    'remove-member',
  ])

  const keyword = ref('')
  const selectedRole = ref('editor')

  const currentRoleLabel = computed(() => props.currentRole || '未加入')

  function handleSearch() {
    emit('search-candidates', keyword.value)
  }

  function handleAddMember(candidate) {
    emit('add-member', {
      userId: candidate.id,
      role: selectedRole.value,
    })
  }

  function handleRoleChange(member, event) {
    const nextRole = event.target.value
    if (nextRole === member.role) return
    emit('update-member-role', {
      memberId: member.id,
      role: nextRole,
    })
  }
</script>

<style scoped>
  .basehub-card {
    border: 1px solid rgba(148, 163, 184, 0.18);
    border-radius: 20px;
    background: rgba(255, 255, 255, 0.88);
    box-shadow: 0 18px 40px -26px rgba(15, 23, 42, 0.4);
    backdrop-filter: blur(12px);
    padding: 16px;
  }

  .basehub-section-header {
    display: flex;
    align-items: flex-start;
    justify-content: space-between;
    gap: 12px;
    margin-bottom: 12px;
  }

  .basehub-section-header strong,
  .member-subtitle strong,
  .member-meta strong {
    color: #0f172a;
    font-size: 14px;
  }

  .basehub-section-header p,
  .member-meta span,
  .member-empty,
  .member-subtitle small {
    margin: 6px 0 0;
    color: #64748b;
    font-size: 12px;
    line-height: 1.5;
  }

  .basehub-section-header > span {
    color: #64748b;
    font-size: 12px;
  }

  .member-panel,
  .member-list,
  .candidate-list {
    display: flex;
    flex-direction: column;
    gap: 10px;
  }

  .member-toolbar,
  .member-role-strip,
  .member-subtitle,
  .member-actions {
    display: flex;
    align-items: center;
    gap: 8px;
  }

  .member-toolbar,
  .member-subtitle {
    justify-content: space-between;
  }

  .member-search-form {
    display: grid;
    grid-template-columns: minmax(0, 1fr) 120px 132px;
    gap: 10px;
  }

  .member-row {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 12px;
    border: 1px solid rgba(226, 232, 240, 0.9);
    border-radius: 16px;
    background: linear-gradient(
      180deg,
      rgba(255, 255, 255, 0.98) 0%,
      rgba(248, 250, 252, 0.96) 100%
    );
    padding: 12px 14px;
  }

  .candidate-row {
    border-style: dashed;
  }

  .member-meta {
    min-width: 0;
  }

  .member-meta strong,
  .member-meta span {
    display: block;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .member-pill,
  .member-mode {
    display: inline-flex;
    align-items: center;
    border-radius: 999px;
    padding: 6px 10px;
    font-size: 12px;
    font-weight: 700;
    text-transform: lowercase;
  }

  .member-pill {
    background: rgba(226, 232, 240, 0.8);
    color: #334155;
  }

  .member-pill.role-owner {
    background: rgba(245, 158, 11, 0.16);
    color: #b45309;
  }

  .member-pill.role-editor {
    background: rgba(37, 99, 235, 0.12);
    color: #1d4ed8;
  }

  .member-pill.role-viewer,
  .member-mode.limited {
    background: rgba(148, 163, 184, 0.16);
    color: #475569;
  }

  .member-mode {
    background: rgba(220, 252, 231, 0.75);
    color: #166534;
  }

  .basehub-input,
  .basehub-select {
    width: 100%;
    border: 1px solid #cbd5e1;
    border-radius: 14px;
    background: #fff;
    color: #0f172a;
    font: inherit;
    padding: 10px 12px;
  }

  .basehub-primary,
  .basehub-secondary,
  .basehub-ghost {
    border: none;
    border-radius: 14px;
    cursor: pointer;
    font: inherit;
    font-weight: 600;
    padding: 10px 14px;
  }

  .basehub-primary {
    background: linear-gradient(135deg, #2563eb 0%, #0f766e 100%);
    color: #fff;
  }

  .basehub-secondary {
    background: #e2e8f0;
    color: #0f172a;
  }

  .basehub-ghost {
    background: rgba(254, 226, 226, 0.9);
    color: #b91c1c;
  }

  .slim {
    padding: 8px 12px;
  }

  .basehub-input:disabled,
  .basehub-select:disabled,
  .basehub-primary:disabled,
  .basehub-secondary:disabled,
  .basehub-ghost:disabled {
    cursor: not-allowed;
    opacity: 0.65;
  }

  @media (max-width: 760px) {
    .member-search-form {
      grid-template-columns: 1fr;
    }

    .member-row,
    .member-toolbar,
    .member-actions,
    .member-subtitle {
      align-items: stretch;
      flex-direction: column;
    }
  }
</style>
