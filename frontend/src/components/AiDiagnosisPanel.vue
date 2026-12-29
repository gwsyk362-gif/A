<template>
  <div class="ai-diagnosis">
    <button
      v-if="!result && !error"
      class="ai-trigger"
      :disabled="!canRequest || loading"
      @click="requestDiagnosis"
    >
      {{ loading ? 'AI 分析中...' : 'AI 错题诊断' }}
    </button>

    <div v-if="result" class="ai-result" :class="{ 'is-fallback': result.fallback }">
      <div class="ai-result-header">
        <strong>{{ result.fallback ? 'AI 暂不可用' : 'AI 错题诊断' }}</strong>
        <span v-if="!result.fallback" class="ai-badge">
          {{ result.cached ? '来自缓存' : '本次生成' }}
        </span>
      </div>

      <p v-if="result.fallback" class="ai-notice">
        {{ result.message }} 下方为题库原解析，不是大模型生成内容。
      </p>
      <p v-else class="ai-notice">
        AI 生成内容仅供学习参考，不参与判分；答案以题库标准答案为准。
      </p>

      <template v-if="result.fallback">
        <div class="ai-section">
          <div class="ai-label">题库原解析</div>
          <div class="ai-text">{{ result.fallbackAnalysis }}</div>
        </div>
      </template>

      <template v-else>
        <div v-for="section in sections" :key="section.key" class="ai-section">
          <div class="ai-label">{{ section.label }}</div>
          <div class="ai-text">{{ section.text }}</div>
        </div>
        <div class="ai-meta">{{ result.model }} · 仅解释本题，不修改题库与学习状态</div>
      </template>
    </div>

    <p v-if="error" class="ai-error">{{ error }}</p>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import axios from 'axios'
import { API_BASE_URL } from '@/api/base'

const props = defineProps({
  userId: { type: [Number, String], default: null },
  quesId: { type: [Number, String], default: null },
  userAnswer: { type: String, default: '' },
})

const loading = ref(false)
const result = ref(null)
const error = ref('')

const canRequest = computed(() =>
  Boolean(props.userId && props.quesId && /^[A-Fa-f]$/.test(props.userAnswer || ''))
)

const sections = computed(() => {
  if (!result.value?.diagnosis) return []
  return [
    { key: 'errorReason', label: '错因分析', text: result.value.diagnosis.errorReason },
    { key: 'correctApproach', label: '正确思路', text: result.value.diagnosis.correctApproach },
    { key: 'keyKnowledge', label: '关键知识点', text: result.value.diagnosis.keyKnowledge },
    { key: 'memoryTip', label: '记忆提示', text: result.value.diagnosis.memoryTip },
  ]
})

const reset = () => {
  result.value = null
  error.value = ''
  loading.value = false
}

watch(() => [props.userId, props.quesId, props.userAnswer], reset)

const requestDiagnosis = async () => {
  if (!canRequest.value || loading.value) return
  loading.value = true
  error.value = ''
  try {
    const response = await axios.post(`${API_BASE_URL}/api/ai/wrong-question`, {
      userId: Number(props.userId),
      quesId: Number(props.quesId),
      userAnswer: props.userAnswer,
    })
    result.value = response.data
  } catch (requestError) {
    console.error('AI 错题诊断请求失败:', requestError)
    error.value = 'AI 诊断请求失败，请检查后端服务后重试。'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.ai-diagnosis {
  width: 100%;
  margin-top: 14px;
}

.ai-trigger {
  padding: 9px 18px;
  border: 1px solid #8b5cf6;
  border-radius: 8px;
  background: #f5f3ff;
  color: #6d28d9;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.2s ease;
}

.ai-trigger:hover:not(:disabled) {
  background: #ede9fe;
  box-shadow: 0 3px 10px rgb(109 40 217 / 14%);
}

.ai-trigger:disabled {
  cursor: not-allowed;
  opacity: 0.6;
}

.ai-result {
  padding: 16px 18px;
  border: 1px solid #ddd6fe;
  border-left: 4px solid #8b5cf6;
  border-radius: 10px;
  background: #fbfaff;
  text-align: left;
}

.ai-result.is-fallback {
  border-color: #f5d9a8;
  border-left-color: #e6a23c;
  background: #fffaf0;
}

.ai-result-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: #4c1d95;
}

.is-fallback .ai-result-header {
  color: #9a5b00;
}

.ai-badge {
  padding: 2px 8px;
  border-radius: 999px;
  background: #ede9fe;
  color: #6d28d9;
  font-size: 12px;
  font-weight: 600;
  white-space: nowrap;
}

.ai-notice {
  margin: 8px 0 14px;
  color: #7c7393;
  font-size: 12px;
  line-height: 1.6;
}

.ai-section {
  margin-top: 12px;
}

.ai-label {
  margin-bottom: 4px;
  color: #4c1d95;
  font-size: 13px;
  font-weight: 700;
}

.ai-text {
  color: #3f3f46;
  font-size: 14px;
  line-height: 1.75;
  white-space: pre-wrap;
}

.ai-meta {
  margin-top: 14px;
  padding-top: 10px;
  border-top: 1px dashed #e4def5;
  color: #9a94ad;
  font-size: 12px;
}

.ai-error {
  margin: 0;
  color: #c0392b;
  font-size: 13px;
}
</style>
