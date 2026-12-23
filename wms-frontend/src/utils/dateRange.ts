// Element Plus 只取本地时分秒，日期由用户选择。
export const rangeDefaultTime: [Date, Date] = [
  new Date(2000, 0, 1, 0, 0, 0),
  new Date(2000, 0, 1, 23, 59, 59)
]

export function rangeEnd(value: string) {
  return /^\d{4}-\d{2}-\d{2}$/.test(value) ? value + ' 23:59:59' : value
}
