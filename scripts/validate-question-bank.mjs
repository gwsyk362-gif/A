// Validate the question bank through the read-only HTTP endpoint.
// Usage: node scripts/validate-question-bank.mjs http://localhost:18080
import { formatOptions, getOptionLetter } from '../frontend/src/utils/options.js'

const baseUrl = (process.argv[2] || process.env.API_BASE_URL || 'http://localhost:18080')
  .replace(/\/+$/, '')

const expected = {
  total: 115,
  bySubject: { 1: 34, 2: 31, 3: 50 },
  knowledgePoints: 19,
  optionsPerQuestion: 4,
}

async function main() {
  let response
  try {
    response = await fetch(
      `${baseUrl}/questions/page?current=1&size=9999`,
      { signal: AbortSignal.timeout(15000) }
    )
  } catch (error) {
    console.error(`FAIL: 无法读取题库接口 ${baseUrl}`)
    console.error('  - ' + String(error))
    process.exitCode = 1
    return
  }

  if (!response.ok) {
    console.error(`FAIL: 题库接口返回 HTTP ${response.status}`)
    process.exitCode = 1
    return
  }

  let page
  try {
    page = await response.json()
  } catch (error) {
    console.error('FAIL: 题库接口返回的不是 JSON')
    console.error('  - ' + String(error))
    process.exitCode = 1
    return
  }

  const questions = Array.isArray(page?.records) ? page.records : []
  const issues = []
  const subjectCounts = {}
  const knowledgePoints = new Set()
  const stems = new Map()

  if (questions.length !== expected.total) {
    issues.push(`题目总数应为 ${expected.total}，实际为 ${questions.length}`)
  }

  for (const question of questions) {
    const id = question?.quesId
    const label = `ques_id=${id ?? '<missing>'}`
    if (!Number.isInteger(id)) {
      issues.push(`${label}: quesId 不是整数`)
      continue
    }

    subjectCounts[question.quesSubId] = (subjectCounts[question.quesSubId] || 0) + 1
    const content = String(question.quesContent ?? '').trim()
    const analysis = String(question.quesAnalysis ?? '').trim()
    const knowledgePoint = String(question.quesKp ?? '').trim()
    const optionsText = String(question.quesOptions ?? '').trim()
    const answer = String(question.quesAnswer ?? '').trim()

    if (!content) issues.push(`${label}: 题干为空`)
    if (!analysis) issues.push(`${label}: 解析为空`)
    if (!knowledgePoint) issues.push(`${label}: 知识点为空`)
    if (/^test/i.test(content) || /^test-insert/i.test(content)) {
      issues.push(`${label}: 仍包含测试占位内容`)
    }
    if (!/^[A-D]$/.test(answer)) {
      issues.push(`${label}: 答案不是单个大写 A-D 字母（实际为 ${JSON.stringify(answer)}）`)
    }

    const normalizedStem = content.replace(/\s+/g, '')
    if (normalizedStem) {
      if (stems.has(normalizedStem)) {
        issues.push(`${label}: 题干与 ques_id=${stems.get(normalizedStem)} 重复`)
      } else {
        stems.set(normalizedStem, id)
      }
    }

    knowledgePoints.add(knowledgePoint)

    const options = formatOptions(optionsText)
    if (options.length !== expected.optionsPerQuestion) {
      issues.push(`${label}: 选项解析出 ${options.length} 项，应为 ${expected.optionsPerQuestion}`)
      continue
    }
    const letters = options.map(getOptionLetter)
    if (letters.join('') !== 'ABCD') {
      issues.push(`${label}: 选项字母顺序异常（${letters.join('') || '<empty>'}）`)
    }
    if (!letters.includes(answer)) {
      issues.push(`${label}: 标准答案 ${answer} 不在解析出的选项中`)
    }
  }

  for (const [subjectId, expectedCount] of Object.entries(expected.bySubject)) {
    const actual = subjectCounts[subjectId] || 0
    if (actual !== expectedCount) {
      issues.push(`科目 ${subjectId} 题数应为 ${expectedCount}，实际为 ${actual}`)
    }
  }
  if (knowledgePoints.size !== expected.knowledgePoints) {
    issues.push(`知识点数量应为 ${expected.knowledgePoints}，实际为 ${knowledgePoints.size}`)
  }

  if (issues.length > 0) {
    console.error(`FAIL: 题库校验发现 ${issues.length} 个问题`)
    for (const issue of issues) console.error('  - ' + issue)
    process.exitCode = 1
    return
  }

  console.log(
    `PASS 题库校验通过：${questions.length} 题，` +
    `科目题数 ${JSON.stringify(subjectCounts)}，` +
    `知识点 ${knowledgePoints.size} 个，每题 ${expected.optionsPerQuestion} 个可解析选项，` +
    '答案均为大写且存在于选项中，无重复题干、无测试占位题。'
  )
}

await main()
