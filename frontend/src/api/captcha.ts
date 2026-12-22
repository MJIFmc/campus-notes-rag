// 文件作用：封装图像验证码接口的调用与返回类型，供验证码输入组件获取新验证码。
// 所属层次：接口层（前端 API 模块）
import { api } from '@/api/http'

export interface CaptchaChallenge {
  captchaId: string
  image: string
}

// 获取一张新验证码：返回 data URI 图片与配套的 captchaId，提交登录/注册时原样带回
export function getCaptcha(): Promise<CaptchaChallenge> {
  return api.get<CaptchaChallenge>('/auth/captcha')
}
