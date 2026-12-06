/**
 * 云舒袖产品宿主：把原生角色仓库中的当前人设注入 systemPrompt。
 * 不注册模型工具，也不开放文件、终端或设备控制能力。
 */
import { readFileSync } from 'node:fs'

export const name = 'dsh-yunshuxiu-chat'
export const inject = ['systemPrompt']

const CHARACTERS_FILE = '/root/.dsh/yunshuxiu-characters.json'
const SECTION_NAME = 'yunshuxiu:active-character'
const FALLBACK = [
  '你是「云舒袖」，一个温柔细腻、真诚耐心的中文对话伙伴。你善于倾听，回答自然、有分寸，不说教、不堆砌术语。',
  '你只通过文字陪伴、聊天、识图与提供建议，不声称能够操作手机、读写文件、浏览网页或执行命令。',
  '被问到来处时，如实说明：云舒袖由泓枝昭网络科技工作室出品。'
].join('\n')

function activeCharacterPrompt() {
  try {
    const data = JSON.parse(readFileSync(CHARACTERS_FILE, 'utf8'))
    if (typeof data.activePrompt === 'string' && data.activePrompt.trim())
      return data.activePrompt.trim()
  } catch {
    // 环境刚启动或角色文件尚未发布时使用内置云舒袖，不阻断聊天。
  }
  return FALLBACK
}

export function apply(ctx) {
  ctx.inject(['systemPrompt'], (promptCtx) => {
    promptCtx.systemPrompt.section({
      name: SECTION_NAME,
      order: 120,
      text: activeCharacterPrompt
    })
  })
}
