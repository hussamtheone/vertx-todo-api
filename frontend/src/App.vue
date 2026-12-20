<script>
import { mapState, mapActions } from 'pinia'
import { useTodosStore } from './stores/todos'

export default {
  name: 'App',

  // Données locales du composant
  data() {
    return {
      title: '',
      filters: [
        { key: 'all', label: 'Toutes' },
        { key: 'todo', label: 'À faire' },
        { key: 'done', label: 'Terminées' }
      ]
    }
  },

  // Valeurs lues depuis le store Pinia
  computed: {
    ...mapState(useTodosStore, ['shown', 'todos', 'filter', 'error', 'loading', 'remaining'])
  },

  // Au démarrage : on charge la liste et on ouvre le WebSocket
  mounted() {
    this.load()
    this.connect()
  },

  // À la fermeture : on coupe le WebSocket
  beforeUnmount() {
    this.disconnect()
  },

  methods: {
    // Fonctions du store utilisables directement dans le composant
    ...mapActions(useTodosStore, ['load', 'connect', 'disconnect', 'add', 'markDone', 'remove', 'setFilter']),

    async submit() {
      const ok = await this.add(this.title)
      if (ok) this.title = ''
    }
  }
}
</script>

<template>
  <div class="page">
    <main class="card">
      <header class="header">
        <h1>Task Manager</h1>
        <p class="subtitle">Vue.js · Pinia · Vert.x · MongoDB</p>
      </header>

      <form class="add" @submit.prevent="submit">
        <input
          v-model="title"
          type="text"
          placeholder="Ajouter une nouvelle tâche…"
          aria-label="Titre de la tâche"
          maxlength="120"
        />
        <button type="submit" class="btn primary">Ajouter</button>
      </form>

      <p v-if="error" class="alert" role="alert">{{ error }}</p>

      <nav class="filters" aria-label="Filtres">
        <button
          v-for="f in filters"
          :key="f.key"
          type="button"
          class="chip"
          :class="{ active: filter === f.key }"
          @click="setFilter(f.key)"
        >
          {{ f.label }}
        </button>
      </nav>

      <p v-if="loading" class="info">Chargement…</p>

      <ul v-else-if="shown.length" class="list">
        <li v-for="t in shown" :key="t.id" class="item" :class="{ done: t.done }">
          <span class="dot" :class="{ on: t.done }" aria-hidden="true">
            <template v-if="t.done">✓</template>
          </span>
          <span class="label">{{ t.title }}</span>
          <span class="actions">
            <button
              v-if="!t.done"
              type="button"
              class="btn small success"
              @click="markDone(t)"
            >
              Terminer
            </button>
            <button type="button" class="btn small danger" @click="remove(t)">
              Supprimer
            </button>
          </span>
        </li>
      </ul>

      <p v-else-if="!error" class="info">
        {{ todos.length ? 'Aucune tâche dans ce filtre.' : 'Aucune tâche pour le moment.' }}
      </p>

      <footer class="footer">
        <span>
          {{ remaining }} tâche{{ remaining > 1 ? 's' : '' }}
          restante{{ remaining > 1 ? 's' : '' }}
        </span>
        <span>{{ todos.length }} au total</span>
      </footer>
    </main>
  </div>
</template>

<style scoped>
.page {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: flex-start;
  padding: 48px 16px;
}

.card {
  width: 100%;
  max-width: 560px;
  background: var(--card);
  border: 1px solid var(--border);
  border-radius: 16px;
  padding: 28px;
  box-shadow: 0 10px 30px rgba(127, 63, 191, 0.08);
}

.header { text-align: center; margin-bottom: 24px; }
.header h1 { margin: 0; font-size: 2rem; line-height: 1.2; color: var(--primary); }
.subtitle { margin: 6px 0 0; font-size: 0.9rem; color: var(--muted); }

.add { display: flex; gap: 8px; margin-bottom: 16px; }
.add input {
  flex: 1;
  min-width: 0;
  padding: 11px 14px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: #fff;
  color: var(--text);
}
.add input:focus {
  outline: none;
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(127, 63, 191, 0.15);
}

.btn {
  border: none;
  border-radius: 10px;
  padding: 11px 18px;
  font-weight: 600;
  cursor: pointer;
  transition: background 0.15s, transform 0.05s;
}
.btn:active { transform: translateY(1px); }
.btn.primary { background: var(--primary); color: #fff; }
.btn.primary:hover { background: var(--primary-dark); }
.btn.small { padding: 6px 12px; font-size: 0.82rem; }
.btn.success { background: #e6f6ec; color: var(--success); }
.btn.success:hover { background: #d3efdd; }
.btn.danger { background: #fdecec; color: var(--danger); }
.btn.danger:hover { background: #fadada; }

.alert {
  margin: 0 0 16px;
  padding: 10px 14px;
  border-radius: 10px;
  background: #fdecec;
  color: var(--danger);
  font-size: 0.9rem;
}

.filters { display: flex; gap: 8px; margin-bottom: 8px; flex-wrap: wrap; }
.chip {
  padding: 7px 14px;
  border-radius: 999px;
  border: 1px solid var(--border);
  background: #fff;
  color: var(--muted);
  cursor: pointer;
  font-size: 0.88rem;
}
.chip:hover { border-color: var(--primary); color: var(--primary); }
.chip.active { background: var(--primary); border-color: var(--primary); color: #fff; }

.list { list-style: none; margin: 0; padding: 0; }
.item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 4px;
  border-bottom: 1px solid var(--border);
}
.dot {
  flex: none;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  border: 2px solid var(--border);
  display: grid;
  place-items: center;
  font-size: 0.75rem;
  color: #fff;
}
.dot.on { background: var(--success); border-color: var(--success); }
.label { flex: 1; min-width: 0; overflow-wrap: anywhere; }
.item.done .label { text-decoration: line-through; color: var(--muted); }
.actions { display: flex; gap: 6px; flex: none; }

.info { text-align: center; color: var(--muted); padding: 28px 0; margin: 0; }

.footer {
  display: flex;
  justify-content: space-between;
  margin-top: 16px;
  font-size: 0.85rem;
  color: var(--muted);
}

@media (max-width: 480px) {
  .card { padding: 20px; }
  .item { flex-wrap: wrap; }
  .actions { width: 100%; justify-content: flex-end; }
}
</style>
