import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

const API = 'http://localhost:9000/todos'

export const useTodosStore = defineStore('todos', () => {
  // state
  const todos = ref([])
  const filter = ref('all')
  const error = ref('')

  // getters
  const shown = computed(() => {
    if (filter.value === 'done') return todos.value.filter(t => t.done)
    if (filter.value === 'todo') return todos.value.filter(t => !t.done)
    return todos.value
  })
  const remaining = computed(() => todos.value.filter(t => !t.done).length)

  // actions
  async function load() {
    try {
      const res = await fetch(API)
      todos.value = await res.json()
      error.value = ''
    } catch (e) {
      error.value = 'Ma9dertch nt-connecta l server (port 9000)'
    }
  }

  async function add(title) {
    const t = title.trim()
    if (!t) return false
    try {
      const res = await fetch(API, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title: t })
      })
      if (!res.ok) {
        const data = await res.json()
        error.value = data.error || 'Error'
        return false
      }
      await load()
      return true
    } catch (e) {
      error.value = 'Ma9dertch nt-connecta l server (port 9000)'
      return false
    }
  }

  async function markDone(todo) {
    await fetch(`${API}/${todo.id}/done`, { method: 'PUT' })
    await load()
  }

  async function remove(todo) {
    await fetch(`${API}/${todo.id}`, { method: 'DELETE' })
    await load()
  }

  function setFilter(value) {
    filter.value = value
  }

  return { todos, filter, error, shown, remaining, load, add, markDone, remove, setFilter }
})