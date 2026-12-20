import { defineStore } from 'pinia'

// L'URL de l'API peut être configurée avec VITE_API_BASE_URL.
const API_BASE_URL = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:9000')
  .replace(/\/$/, '')
const API = `${API_BASE_URL}/todos`
const WS_URL = `${API_BASE_URL.replace(/^http/, 'ws')}/ws`
const NETWORK_ERROR = 'Impossible de joindre le serveur. Vérifiez que l’API est démarrée.'

// Variables techniques (hors de l'état : l'interface n'en a pas besoin)
let socket = null
let retryTimer = null
let closedByUser = false

// Le store Pinia centralise l'état et la logique (Options API)
export const useTodosStore = defineStore('todos', {
  // État
  state: () => ({
    todos: [],
    filter: 'all',
    error: '',
    loading: false,
    live: false
  }),

  // Getters : valeurs calculées à partir de l'état
  getters: {
    // Tâches affichées selon le filtre choisi
    shown(state) {
      if (state.filter === 'done') return state.todos.filter(t => t.done)
      if (state.filter === 'todo') return state.todos.filter(t => !t.done)
      return state.todos
    },
    // Nombre de tâches non terminées
    remaining(state) {
      return state.todos.filter(t => !t.done).length
    }
  },

  // Actions : fonctions qui modifient l'état
  actions: {
    // Appel HTTP commun : gère les erreurs réseau et serveur
    async request(url, options) {
      try {
        const res = await fetch(url, options)
        if (!res.ok) {
          let message = 'Une erreur est survenue.'
          try {
            const data = await res.json()
            if (data.error) message = data.error
          } catch (e) {}
          this.error = message
          return null
        }
        this.error = ''
        return res
      } catch (e) {
        this.error = NETWORK_ERROR
        return null
      }
    },

    // Charge la liste (silent = sans afficher "Chargement…")
    async load(silent = false) {
      if (!silent) this.loading = true
      const res = await this.request(API)
      if (res) this.todos = await res.json()
      this.loading = false
    },

    // Si le WebSocket est connecté, c'est lui qui recharge la liste.
    // Sinon on la recharge nous-mêmes (évite de charger deux fois).
    async refreshIfOffline() {
      if (!this.live) await this.load(true)
    },

    // Ajoute une tâche puis recharge la liste
    async add(title) {
      const t = title.trim()
      if (!t) return false
      const res = await this.request(API, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title: t })
      })
      if (!res) return false
      await this.refreshIfOffline()
      return true
    },

    // Marque une tâche comme terminée
    async markDone(todo) {
      const res = await this.request(`${API}/${todo.id}/done`, { method: 'PUT' })
      if (res) await this.refreshIfOffline()
    },

    // Supprime une tâche
    async remove(todo) {
      const res = await this.request(`${API}/${todo.id}`, { method: 'DELETE' })
      if (res) await this.refreshIfOffline()
    },

    // Change le filtre (Toutes / À faire / Terminées)
    setFilter(value) {
      this.filter = value
    },

    // Temps réel (WebSocket)
    // Ouvre la connexion ; à chaque message du serveur on recharge la liste
    connect() {
      closedByUser = false
      if (socket) return

      socket = new WebSocket(WS_URL)
      socket.onopen = () => {
        this.live = true
        this.load(true)
      }
      socket.onmessage = () => this.load(true)
      socket.onclose = () => {
        this.live = false
        socket = null
        if (!closedByUser) retryTimer = setTimeout(() => this.connect(), 2000)
      }
      socket.onerror = () => socket?.close()
    },

    // Ferme proprement la connexion
    disconnect() {
      closedByUser = true
      clearTimeout(retryTimer)
      if (socket) {
        socket.close()
        socket = null
      }
      this.live = false
    }
  }
})