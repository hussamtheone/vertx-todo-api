import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

// L'URL de l'API peut être configurée avec VITE_API_BASE_URL.
const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:9000')
  .replace(/\/$/, '')
const API = `${API_BASE_URL}/todos`
const WS_URL = `${API_BASE_URL.replace(/^http/, 'ws')}/ws`
const NETWORK_ERROR = 'Impossible de joindre le serveur. Vérifiez que l’API est démarrée.'

// Le store Pinia centralise l'état et la logique de l'application
export const useTodosStore = defineStore('todos', () => {
  // État
  const todos = ref([])
  const filter = ref('all')
  const error = ref('')
  const loading = ref(false)
  const live = ref(false)

  let socket = null
  let retryTimer = null
  let closedByUser = false

  // Getters
  // Tâches affichées selon le filtre choisi
  const shown = computed(() => {
    if (filter.value === 'done') return todos.value.filter(t => t.done)
    if (filter.value === 'todo') return todos.value.filter(t => !t.done)
    return todos.value
  })
  // Nombre de tâches non terminées
  const remaining = computed(() => todos.value.filter(t => !t.done).length)

  // Appel HTTP commun : gère les erreurs réseau et serveur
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

  // Charge la liste (silent = sans afficher "Chargement…")
  async function load(silent = false) {
    if (!silent) loading.value = true
    const res = await request(API)
    if (res) todos.value = await res.json()
    loading.value = false
  }

  // Ajoute une tâche puis recharge la liste
  async function add(title) {
    const t = title.trim()
    if (!t) return false
    const res = await request(API, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title: t })
    })
    if (!res) return false
    await load(true)
    return true
  }

  // Marque une tâche comme terminée
  async function markDone(todo) {
    const res = await request(`${API}/${todo.id}/done`, { method: 'PUT' })
    if (res) await load(true)
  }

  // Supprime une tâche
  async function remove(todo) {
    const res = await request(`${API}/${todo.id}`, { method: 'DELETE' })
    if (res) await load(true)
  }

  // Change le filtre (Toutes / À faire / Terminées)
  function setFilter(value) {
    filter.value = value
  }

  // Temps réel (WebSocket)
  // Ouvre la connexion ; à chaque message du serveur on recharge la liste
  function connect() {
    closedByUser = false
    if (socket && socket.readyState === WebSocket.OPEN) return

    socket = new WebSocket(WS_URL)
    socket.onopen = () => {
      live.value = true
      load(true)
    }
    socket.onmessage = () => load(true)
    socket.onclose = () => {
      live.value = false
      if (!closedByUser) retryTimer = setTimeout(connect, 2000)
    }
    socket.onerror = () => socket.close()
  }

  // Ferme proprement la connexion
  function disconnect() {
    closedByUser = true
    clearTimeout(retryTimer)
    if (socket) {
      socket.close()
      socket = null
    }
    live.value = false
  }

  return {
    todos, filter, error, loading, live, shown, remaining,
    load, add, markDone, remove, setFilter, connect, disconnect
  }
})
