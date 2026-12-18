import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

const API = 'http://localhost:9000/todos'
const NETWORK_ERROR = 'Impossible de joindre le serveur (port 9000).'

export const useTodosStore = defineStore('todos', () => {
  const todos = ref([])
  const filter = ref('all')
  const error = ref('')
  const loading = ref(false)

  const shown = computed(() => {
    if (filter.value === 'done') return todos.value.filter(t => t.done)
    if (filter.value === 'todo') return todos.value.filter(t => !t.done)
    return todos.value
  })
  const remaining = computed(() => todos.value.filter(t => !t.done).length)

  async function request(url, options) {
    try {
      const res = await fetch(url, options)
      if (!res.ok) {
        let message = 'Une erreur est survenue.'
        try {
          const data = await res.json()
          if (data.error) message = data.error
        } catch (e) {}
        error.value = message
        return null
      }
      error.value = ''
      return res
    } catch (e) {
      error.value = NETWORK_ERROR
      return null
    }
  }

  async function load() {
    loading.value = true
    const res = await request(API)
    if (res) todos.value = await res.json()
    loading.value = false
  }

  async function add(title) {
    const t = title.trim()
    if (!t) return false
    const res = await request(API, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title: t })
    })
    if (!res) return false
    await load()
    return true
  }

  async function markDone(todo) {
    const res = await request(`${API}/${todo.id}/done`, { method: 'PUT' })
    if (res) await load()
  }

  async function remove(todo) {
    const res = await request(`${API}/${todo.id}`, { method: 'DELETE' })
    if (res) await load()
  }

  function setFilter(value) {
    filter.value = value
  }

  return {
    todos, filter, error, loading, shown, remaining,
    load, add, markDone, remove, setFilter
  }
})