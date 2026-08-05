<script setup>
import { ref } from 'vue';
import { authenticationErrorMessage, login } from '../../services/authApi.js';

const emit = defineEmits(['authenticated']);
const username = ref('');
const password = ref('');
const errorMessage = ref('');
const isSubmitting = ref(false);

async function submitLogin() {
  errorMessage.value = '';
  if (!username.value) {
    errorMessage.value = '请输入用户名';
    return;
  }
  if (!password.value) {
    errorMessage.value = '请输入密码';
    return;
  }

  isSubmitting.value = true;
  try {
    const user = await login({ username: username.value, password: password.value });
    emit('authenticated', user);
  } catch (error) {
    errorMessage.value = authenticationErrorMessage(error, '登录失败，请稍后重试');
  } finally {
    isSubmitting.value = false;
  }
}
</script>

<template>
  <main class="login-page">
    <form class="login-form" @submit.prevent="submitLogin">
      <h1>AI TestPilot</h1>
      <label for="login-username">用户名</label>
      <input id="login-username" v-model.trim="username" autocomplete="username" :disabled="isSubmitting" />
      <label for="login-password">密码</label>
      <input id="login-password" v-model="password" type="password" autocomplete="current-password" :disabled="isSubmitting" />
      <p v-if="errorMessage" class="login-error" role="alert">{{ errorMessage }}</p>
      <button type="submit" :disabled="isSubmitting">{{ isSubmitting ? '登录中...' : '登录' }}</button>
    </form>
  </main>
</template>
