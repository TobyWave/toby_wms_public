export function createDraftGate() {
  let generation = 0
  return {
    next() {
      return ++generation
    },
    invalidate() {
      generation++
    },
    stale(id: number) {
      return id !== generation
    },
    async take<T>(id: number, task: Promise<T>) {
      const value = await task
      return id === generation ? value : undefined
    }
  }
}
