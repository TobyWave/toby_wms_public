// 无时区的数据库时间直接显示，只有明确携带时区的时间才换算到浏览器本地。
const dateTime = /^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2})(?::(\d{2})(?:\.\d+)?)?(Z|[+-]\d{2}:?\d{2})?$/
const pad = (n: number) => String(n).padStart(2, '0')

export function displayDateTime<T>(value: T): T | string {
  if (typeof value !== 'string') return value
  const match = dateTime.exec(value)
  if (!match) return value
  const [, day, time, seconds = '00', zone] = match
  if (!zone) return `${day} ${time}:${seconds}`

  const date = new Date(`${day}T${time}:${seconds}${zone}`)
  if (Number.isNaN(date.getTime())) return value
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ` +
    `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}
