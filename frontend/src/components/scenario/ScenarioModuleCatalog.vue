<script setup>
defineProps({
  modules: {
    type: Array,
    default: () => []
  },
  canManage: { type: Boolean, default: false }
});

const emit = defineEmits(['open-module', 'open-create', 'delete-scenario']);
</script>

<template>
  <section class="scenario-module-catalog" aria-label="场景模块列表">
    <div class="scenario-module-grid">
      <article v-for="module in modules" :key="module.id" class="scenario-module-card">
        <header>
          <span class="scenario-module-icon" :data-tone="module.tone" aria-hidden="true">⌘</span>
          <div>
            <h2>{{ module.label }}</h2>
            <p>{{ module.description }}</p>
          </div>
          <button type="button" title="查看模块" :aria-label="`查看 ${module.label}`" @click="emit('open-module', module.id)">⋮</button>
        </header>

        <div class="scenario-module-preview">
          <div
            v-for="scenario in module.scenarios.slice(0, 4)"
            :key="scenario.id"
            class="scenario-module-preview-row"
          >
            <button
              class="scenario-module-preview-open"
              type="button"
              @click="emit('open-module', module.id, scenario.id)"
            >
              <span>{{ scenario.name }}</span>
              <small>{{ scenario.status === 'published' ? '已发布' : '草稿' }}</small>
            </button>
            <button
              v-if="canManage"
              class="scenario-module-preview-delete"
              type="button"
              title="删除场景"
              :aria-label="`删除场景 ${scenario.name}`"
              @click.stop="emit('delete-scenario', scenario)"
            >删除</button>
          </div>
        </div>

        <footer>
          <span><b>{{ module.scenarioCount }}</b> 个场景</span>
          <button type="button" @click="emit('open-module', module.id)">查看详情 <i aria-hidden="true">›</i></button>
        </footer>
      </article>

      <button v-if="canManage" class="scenario-module-add-card" type="button" @click="emit('open-create')">
        <span aria-hidden="true">＋</span>
        <strong>添加新模块</strong>
      </button>
    </div>
  </section>
</template>
