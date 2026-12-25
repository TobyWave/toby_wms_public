export interface WatermarkLineInput {
  text?: string | null
  username?: string | null
  nickname?: string | null
}

export type WatermarkPosition = {
  top: string
  left: string
}

export function getWatermarkUser(input: Pick<WatermarkLineInput, 'username' | 'nickname'>): string {
  return (input.username?.trim() || input.nickname?.trim() || '')
}

export function buildWatermarkLines(input: WatermarkLineInput): string[] {
  const text = input.text?.trim() || ''
  const user = getWatermarkUser(input)
  return [text, user].filter(Boolean)
}

export const WATERMARK_POSITIONS: readonly WatermarkPosition[] = [
  // 第一排 (4个)
  { top: '7%', left: '12.5%' },
  { top: '7%', left: '37.5%' },
  { top: '7%', left: '62.5%' },
  { top: '7%', left: '87.5%' },

  // 第二排 (3个，交错)
  { top: '24%', left: '25%' },
  { top: '24%', left: '50%' },
  { top: '24%', left: '75%' },

  // 第三排 (4个)
  { top: '41%', left: '12.5%' },
  { top: '41%', left: '37.5%' },
  { top: '41%', left: '62.5%' },
  { top: '41%', left: '87.5%' },

  // 第四排 (3个，交错)
  { top: '58%', left: '25%' },
  { top: '58%', left: '50%' },
  { top: '58%', left: '75%' },

  // 第五排 (4个)
  { top: '75%', left: '12.5%' },
  { top: '75%', left: '37.5%' },
  { top: '75%', left: '62.5%' },
  { top: '75%', left: '87.5%' },

  // 第六排 (3个，交错)
  { top: '92%', left: '25%' },
  { top: '92%', left: '50%' },
  { top: '92%', left: '75%' }
]
