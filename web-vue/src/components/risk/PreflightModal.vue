<template>
  <n-modal
    :show="show"
    preset="card"
    :title="title || $t('i18n_27a224be22')"
    class="preflight-modal"
    :mask-closable="false"
    :bordered="false"
    @update:show="onUpdateShow"
  >
    <n-descriptions :column="2" label-placement="left" size="small" bordered>
      <n-descriptions-item :label="$t('i18n_bc15bf0b06')">
        <n-tag type="info" size="small">{{ targetVersion || '--' }}</n-tag>
      </n-descriptions-item>
      <n-descriptions-item :label="$t('i18n_9b10249783')">
        <strong>{{ nodes.length }}</strong>
      </n-descriptions-item>
    </n-descriptions>

    <n-alert v-if="risks.length" type="warning" :show-icon="true" class="preflight-block">
      <template #header>{{ $t('i18n_6d57635760') }}</template>
      <ul class="preflight-list">
        <li v-for="risk in risks" :key="risk">{{ risk }}</li>
      </ul>
    </n-alert>

    <n-alert type="info" :show-icon="true" class="preflight-block">
      <template #header>{{ $t('i18n_4ae45589ab') }}</template>
      {{ rollbackText || $t('i18n_a3ae32b593') }}
    </n-alert>

    <n-checkbox v-model:checked="acknowledged" class="preflight-ack">
      {{ $t('i18n_10ef2d04e1') }}
    </n-checkbox>

    <div class="preflight-confirm">
      <span class="preflight-confirm__hint">{{ $t('i18n_3fc4c27ef1') }}</span>
      <n-input-number v-model:value="typedCount" :min="0" :max="9999" size="small" class="preflight-confirm__input" />
      <span v-if="typedCount !== null && typedCount !== nodes.length" class="preflight-confirm__error">
        {{ $t('i18n_2149216075') }}
      </span>
    </div>

    <template #footer>
      <n-space justify="end">
        <n-button @click="close">{{ $t('i18n_625fb26b4b') }}</n-button>
        <n-button type="warning" :disabled="!canConfirm" @click="confirm">
          {{ $t('i18n_34dc139251') }}
        </n-button>
      </n-space>
    </template>
  </n-modal>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'

interface PreflightNode {
  id: string | number
  name?: string
}

const props = withDefaults(
  defineProps<{
    show: boolean
    title?: string
    targetVersion?: string
    nodes: PreflightNode[]
    risks?: string[]
    rollbackText?: string
  }>(),
  {
    title: '',
    targetVersion: '',
    risks: () => [],
    rollbackText: ''
  }
)

const emit = defineEmits<{
  (e: 'update:show', value: boolean): void
  (e: 'confirm'): void
}>()

const { t: $t } = useI18n()
const acknowledged = ref(false)
const typedCount = ref<number | null>(null)

watch(
  () => props.show,
  (visible) => {
    if (visible) {
      acknowledged.value = false
      typedCount.value = null
    }
  }
)

const canConfirm = computed(
  () => acknowledged.value && props.nodes.length > 0 && typedCount.value === props.nodes.length
)

const onUpdateShow = (value: boolean) => emit('update:show', value)
const close = () => emit('update:show', false)
const confirm = () => {
  if (!canConfirm.value) {
    return
  }
  emit('confirm')
  emit('update:show', false)
}
</script>

<style scoped>
.preflight-modal {
  width: min(92vw, 580px);
}
.preflight-block {
  margin-top: 12px;
}
.preflight-list {
  margin: 0;
  padding-left: 18px;
}
.preflight-list li + li {
  margin-top: 4px;
}
.preflight-ack {
  margin-top: 16px;
}
.preflight-confirm {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  color: var(--v1-text-secondary);
  font-size: 13px;
}
.preflight-confirm__input {
  width: 96px;
}
.preflight-confirm__error {
  color: var(--v1-danger);
}
</style>
