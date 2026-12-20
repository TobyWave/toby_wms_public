export function syncButtonOrder(rows: { sortNumber?: number }[]) {
  rows.forEach((row, index) => {
    row.sortNumber = index + 1
  })
}
