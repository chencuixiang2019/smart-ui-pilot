<script setup>
import { computed, ref, watch } from 'vue';
import { scenarioModuleTones } from '../../services/scenarioModules.js';

const props = defineProps({
  open: Boolean,
  busy: Boolean
});

const emit = defineEmits(['close', 'submit']);
const draft = ref({ name: '', description: '', tone: 'blue' });

const canSubmit = computed(() => draft.value.name.trim().length > 0 && !props.busy);

watch(() => props.open, (open) => {
  if (open) draft.value = { name: '', description: '', tone: 'blue' };
});

function submit() {
  if (!canSubmit.value) return;
  emit('submit', {
    name: draft.value.name.trim(),
    description: draft.value.description.trim(),
    tone: draft.value.tone
  });
}
</script>

<template>
  <div v-if="open" class="scenario-v2-modal-backdrop">
    <form class="scenario-v2-modal scenario-module-create-modal" aria-label="新建模块" @submit.prevent="submit">
      <header>
        <div class="scenario-module-create-title">
          <span aria-hidden="true">⌘</span>
          <strong>新建模块</strong>
        </div>
        <button type="button" title="关闭" aria-label="关闭新建模块" :disabled="busy" @click="emit('close')">×</button>
      </header>

      <div class="scenario-module-create-body">
        <label>
          <span><i aria-hidden="true">*</i> 模块名称</span>
          <input v-model="draft.name" maxlength="50" required autocomplete="off" placeholder="例如：用户管理模块">
        </label>

        <label>
          <span>模块描述</span>
          <textarea v-model="draft.description" maxlength="200" placeholder="描述该模块的功能和用途..."></textarea>
          <small>{{ draft.description.length }} / 200</small>
        </label>

        <fieldset>
          <legend>模块颜色</legend>
          <div class="scenario-module-tone-grid">
            <button
              v-for="tone in scenarioModuleTones"
              :key="tone"
              type="button"
              :data-tone="tone"
              :aria-label="`选择${tone}模块颜色`"
              :aria-pressed="draft.tone === tone"
              @click="draft.tone = tone"
            ></button>
          </div>
        </fieldset>
      </div>

      <footer>
        <button type="button" :disabled="busy" @click="emit('close')">取消</button>
        <button class="primary" type="submit" :disabled="!canSubmit">{{ busy ? '创建中...' : '创建' }}</button>
      </footer>
    </form>
  </div>
</template>
