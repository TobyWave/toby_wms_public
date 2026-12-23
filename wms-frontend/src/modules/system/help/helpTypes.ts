export interface HelpDoc {
  version?: number
  locale?: string
  faq?: { question: string; answer: string; exception: boolean }[]
  images?: { caption: string; dataUrl: string }[]
  intro: string
  steps: string
  cautions: string
  auto: boolean
}

export interface HelpSection {
  title: string
  items: string[]
}
