export interface SortChange {
  prop: string
  order: 'ascending' | 'descending' | null
}

export function tableSort({ prop, order }: SortChange) {
  return {
    sortField: order ? prop : '',
    sortOrder: order ? (order === 'descending' ? 'DESC' as const : 'ASC' as const) : undefined
  }
}
