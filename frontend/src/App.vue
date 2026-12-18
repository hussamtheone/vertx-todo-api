<script setup>
import { ref, computed, onMounted } from 'vue'

const API = 'http://localhost:9000/todos'

const todos = ref([])
const title = ref('')
const error = ref('')
const filter = ref('all')

async function load() {
  try {
    const res = await fetch(API)
    todos.value = await res.json()
    error.value = ''
  } catch (e) {
    error.value = 'Ma9dertch nt-connecta l server (port 9000)'
  }
}

async function add() {
  const t = title.value.trim()
  if (!t) return
  try {
    const res = await fetch(API, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title: t })
    })
    if (!res.ok) {
      const data = await res.json()
      error.value = data.error || 'Error'
      return
    }
    title.value = ''
    await load()
  } catch (e) {
    error.value = 'Ma9dertch nt-connecta l server (port 9000)'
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

const shown = computed(() => {
  if (filter.value === 'done') return todos.value.filter(t => t.done)
  if (filter.value === 'todo') return todos.value.filter(t => !t.done)
  return todos.value
})

onMounted(load)
</script>

<template>
  <main class="app">
    <h1>Task Manager</h1>
    <p class="sub">Vue.js + Vert.x + MongoDB</p>

    <form class="add" @submit.prevent="add">
      <input v-model="title" placeholder="Zid task jdida..." />
      <button type="submit">Zid</button>
    </form>

    <p v-if="error" class="error">{{ error }}</p>

    <div class="filters">
      <button :class="{ on: filter === 'all' }" @click="filter = 'all'">Kol chi</button>
      <button :class="{ on: filter === 'todo' }" @click="filter = 'todo'">Mazal</button>
      <button :class="{ on: filter === 'done' }" @click="filter = 'done'">Salat</button>
    </div>

    <ul>
      <li v-for="t in shown" :key="t.id" :class="{ done: t.done }">
        <span>{{ t.title }}</span>
        <span class="actions">
          <button v-if="!t.done" @click="markDone(t)">Salat</button>
          <button class="del" @click="remove(t)">Ms7</button>
        </span>
      </li>
    </ul>

    <p v-if="!shown.length && !error" class="empty">Ma kayn ta task.</p>
  </main>
</template>

<style scoped>
.app { max-width: 520px; margin: 40px auto; font-family: system-ui, sans-serif; padding: 0 16px; }
h1 { margin-bottom: 0; color: #7f3fbf; }
.sub { margin-top: 4px; color: #777; }
.add { display: flex; gap: 8px; margin: 16px 0; }
.add input { flex: 1; padding: 8px 10px; border: 1px solid #ccc; border-radius: 6px; }
button { padding: 8px 12px; border: none; border-radius: 6px; background: #7f3fbf; color: #fff; cursor: pointer; }
.filters { display: flex; gap: 6px; margin-bottom: 12px; }
.filters button { background: #eee; color: #333; }
.filters button.on { background: #7f3fbf; color: #fff; }
ul { list-style: none; padding: 0; }
li { display: flex; justify-content: space-between; align-items: center; padding: 10px 0; border-bottom: 1px solid #eee; }
li.done span:first-child { text-decoration: line-through; color: #999; }
.actions { display: flex; gap: 6px; }
.del { background: #d9534f; }
.error { color: #d9534f; }
.empty { color: #999; }
</style>