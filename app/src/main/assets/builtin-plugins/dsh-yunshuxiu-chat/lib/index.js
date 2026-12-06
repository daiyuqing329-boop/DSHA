/**
 * 云舒袖内置产品插件（空宿主）。
 *
 * 产品的全部行为都由同目录 cordis.patch.yml 以补丁层声明：
 * 纯聊天裁剪、云舒袖人设、出品方标注、OFM 聚合网关路由。
 * 这里不需要运行时逻辑，只提供一个可被 dsh 加载的 cordis 插件入口。
 *
 * 出品方：泓枝昭网络科技工作室
 */
export const name = 'dsh-yunshuxiu-chat'

export function apply() {}
