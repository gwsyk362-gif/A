// Local OpenAI-compatible test stub. It is intentionally not a real model.
// Run: node scripts/ai-stub.mjs
// Switch mode: http://127.0.0.1:19090/mode?value=valid|invalid|error|slow
import http from 'node:http'

const port = Number(process.env.AI_STUB_PORT || 19090)
let mode = 'valid'

const validContent = JSON.stringify({
  errorReason: '测试桩：当前错答把标准答案误选为其他选项，需要回到题干确认知识点。',
  correctApproach: '测试桩：先定位题干考查的知识点，再逐项判断选项是否符合定义。',
  keyKnowledge: '测试桩：本题的关键是区分相近概念，并确认题干限定的条件。',
  memoryTip: '测试桩：先回忆定义，再检查题干条件，最后核对选项。',
})

const server = http.createServer((req, res) => {
  const url = new URL(req.url, `http://127.0.0.1:${port}`)
  if (url.pathname === '/mode') {
    mode = url.searchParams.get('value') || 'valid'
    res.writeHead(200, { 'Content-Type': 'text/plain; charset=utf-8' })
    res.end('mode=' + mode)
    return
  }
  if (url.pathname !== '/chat/completions') {
    res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' })
    res.end('not found')
    return
  }

  let body = ''
  req.on('data', chunk => { body += chunk })
  req.on('end', () => {
    if (req.headers.authorization !== 'Bearer test-key') {
      res.writeHead(401, { 'Content-Type': 'application/json' })
      res.end(JSON.stringify({ error: { message: 'bad test key' } }))
      return
    }

    if (mode === 'error') {
      res.writeHead(500, { 'Content-Type': 'application/json' })
      res.end(JSON.stringify({ error: { message: 'stub server error' } }))
      return
    }

    const respond = () => {
      res.writeHead(200, { 'Content-Type': 'application/json' })
      if (mode === 'invalid') {
        res.end(JSON.stringify({ choices: [{ message: { role: 'assistant', content: '这不是JSON' } }] }))
        return
      }
      res.end(JSON.stringify({
        id: 'stub-completion',
        choices: [{ message: { role: 'assistant', content: validContent } }],
      }))
    }

    if (mode === 'slow') {
      setTimeout(respond, 5000)
    } else {
      respond()
    }
  })
})

server.listen(port, '127.0.0.1', () => {
  console.log('AI test stub listening on ' + port + ' (modes: valid, invalid, error, slow)')
})
