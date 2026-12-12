<template>
  <n-modal
    :show="show"
    preset="card"
    :title="title || $t('i18n_b55cfd099a')"
    class="risk-modal"
    :bordered="false"
    :mask-closable="false"
    @update:show="onUpdateShow"
  >
    <n-descriptions v-if="summary.length" :column="2" label-placement="left" size="small" bordered>
      <n-descriptions-item v-for="item in summary" :key="item.label" :label="item.label">
        {{ item.value ?? '--' }}
      </n-descriptions-item>
    </n-descriptions>

    <n-alert v-if="risks.length" type="warning" :show-icon="true" class="risk-block">
      <template #header>{{ $t('i18n_6d57635760') }}</template>
      <ul class="risk-list">
        <li v-for="risk in risks" :key="risk">{{ risk }}</li>
      </ul>
    </n-alert>

    <n-alert v-if="rollbackHint" type="info" :show-icon="true" class="risk-block">
      <template #header>{{ $t('i18n_4ae45589ab') }}</template>
      {{ rollbackHint }}
    </n-alert>

    <n-checkbox v-model:checked="acknowledged" class="risk-ack">
      {{ $t('i18n_b82ce0f9fc') }}
    </n-checkbox>

    <n-input
      v-if="confirmWord"
      v-model:value="typed"
      class="risk-word"
      :placeholder="$t('i18n_d200f07574') + '：' + confirmWord"
    />

    <template #footer>
      <n-space justify="end">
        <n-button @click="close">{{ $t('i18n_625fb26b4b') }}</n-button>
        <n-button type="warning" :disabled="!canConfirm" @click="confirm">
          {{ $t('i18n_d575bfd288') }}
        </n-button>
      </n-space>
    </template>
  </n-modal>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'

interface SummaryItem {
  label: string
  value?: string | number | null
}

const props = withDefaults(
  defineProps<{
    show: boolean
    title?: string
    summary?: SummaryItem[]
    risks?: string[]
    rollbackHint?: string
    confirmWord?: string
  }>(),
  { title: '', summary: () => [], risks: () => [], rollbackHint: '', confirmWord: '' }
)

const emit = defineEmits<{ (e: 'update:show', value: boolean): void; (e: 'confirm'): void }>()

const acknowledged = ref(false)
const typed = ref('')

watch(
  () => props.show,
  (visible) => {
    if (visible) {
      acknowledged.value = false
      typed.value = ''
    }
  }
)

const canConfirm = computed(
  () => acknowledged.value && (!props.confirmWord || typed.value === props.confirmWord)
)

const onUpdateShow = (value: boolean) => emit('update:show', value)
const close = () => emit('update:show', false)
const confirm = () => {
  if (!canConfirm.value) return
  emit('confirm')
  emit('update:show', false)
}
</script>

<style scoped>
.risk-modal {
  width: min(92vw, 580px);
}
.risk-block {
  margin-top: 12px;
}
.risk-list {
  margin: 0;
  padding-left: 18px;
}
.risk-list li + li {
  margin-top: 4px;
}
.risk-ack {
  margin-top: 16px;
}
.risk-word {
  margin-top: 10px;
}
</style>
