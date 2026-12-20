import { type LayoutItem } from './types/dashboard-config'

export function validLayout(items: LayoutItem[]) {
  return items.every((a, i) => [a.x, a.y, a.w, a.h].every(Number.isInteger)
    && a.x >= 0 && a.y >= 0 && a.w > 0 && a.h > 0 && a.x + a.w <= 12
    && !items.slice(0, i).some(b => a.x < b.x + b.w && b.x < a.x + a.w
      && a.y < b.y + b.h && b.y < a.y + a.h))
}
