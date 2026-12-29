<template>
  <span class="data-mode-badge" :class="'mode-' + mode" :title="description">
    <span class="data-mode-dot"></span>
    {{ label }}
  </span>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import axios from 'axios'
import { API_BASE_URL } from '@/api/base'

const meta = ref(null)
const failed = ref(false)

onMounted(async () => {
  try {
    const response = await axios.get(`${API_BASE_URL}/api/meta/data-mode`, { timeout: 5000 })
    meta.value = response.data
  } catch (error) {
    console.warn('无法读取数据模式标识:', error)
    failed.value = true
  }
})

const mode = computed(() => {
  if (failed.value) return 'unknown'
  const value = String(meta.value?.mode || 'unknown')
  return ['demo', 'trial'].includes(value) ? value : 'unknown'
})

const label = computed(() => {
  if (failed.value) return '数据模式未知'
  return meta.value?.label || '数据模式未标注'
})

const description = computed(() => {
  if (failed.value) return '无法从后端读取当前数据模式。'
  return meta.value?.description || '请确认当前数据库是演示库还是个人试用库。'
})
</script>

<style scoped>
.data-mode-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  margin-left: 12px;
  padding: 4px 10px;
  border: 1px solid #dcdfe6;
  border-radius: 999px;
  background: #f4f4f5;
  color: #606266;
  font-size: 12px;
  font-weight: 600;
  line-height: 1.4;
  white-space: nowrap;
  cursor: help;
}

.data-mode-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: currentColor;
}

.mode-demo {
  border-color: #f3c27a;
  background: #fff7e8;
  color: #ad6800;
}

.mode-trial {
  border-color: #a8dcb6;
  background: #f0faf3;
  color: #237804;
}
</style>
