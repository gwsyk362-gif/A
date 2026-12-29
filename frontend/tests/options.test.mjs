import test from 'node:test'
import assert from 'node:assert/strict'
import { formatOptions, getOptionLetter } from '../src/utils/options.js'

const letters = (text) => formatOptions(text).map(getOptionLetter)

test('splits standard dotted options', () => {
  const options = formatOptions('A. 字符 B. 程序行 C. 语句 D. 函数')
  assert.deepEqual(options, ['A. 字符', 'B. 程序行', 'C. 语句', 'D. 函数'])
  assert.deepEqual(letters('A. 字符 B. 程序行 C. 语句 D. 函数'), ['A', 'B', 'C', 'D'])
})

test('does not split the trailing A in an option word', () => {
  const options = formatOptions('A. CHINA B. byte-size C. double D. A+a')
  assert.deepEqual(options, ['A. CHINA', 'B. byte-size', 'C. double', 'D. A+a'])
})

test('does not treat an answer-like word ending as a new option', () => {
  const options = formatOptions('A. DEBCA B. DEBAC C. DBEAC D. EDBAC')
  assert.deepEqual(options, ['A. DEBCA', 'B. DEBAC', 'C. DBEAC', 'D. EDBAC'])
})

test('splits Chinese quoted options with ideographic comma separators', () => {
  const options = formatOptions('A、“STRUCTURE” B、“DATA ” C、“ASTRUCTUR” D、“DATASTRUCTURE”')
  assert.deepEqual(options, [
    'A、“STRUCTURE”',
    'B、“DATA ”',
    'C、“ASTRUCTUR”',
    'D、“DATASTRUCTURE”',
  ])
})

test('supports comma separators after option letters', () => {
  const options = formatOptions('A, n-1 B, 2n-1 C, n+1 D, 2n+1')
  assert.deepEqual(options, ['A, n-1', 'B, 2n-1', 'C, n+1', 'D, 2n+1'])
})

test('keeps a newline inside the last option', () => {
  const options = formatOptions('A. int a(10); B. int n=10,a[n]; C. int n; int a[n]; D. #define SIZE 10\nint a[SIZE];')
  assert.equal(options.length, 4)
  assert.equal(options[3], 'D. #define SIZE 10\nint a[SIZE];')
})

test('returns an empty list for empty input', () => {
  assert.deepEqual(formatOptions(''), [])
  assert.deepEqual(formatOptions(null), [])
})
