<template>
  <div class="card" style="max-width:420px;margin:40px auto;">
    <h2>登录</h2>
    <label>用户名</label><input data-testid="username" v-model="form.username" placeholder="如 demo01">
    <label>密码</label><input data-testid="password" v-model="form.password" type="password" placeholder="至少 6 位">
    <p class="err" v-if="err">{{ err }}</p>
    <div class="row" style="margin-top:14px">
      <button class="primary" data-testid="submit" @click="submit" :disabled="loading">登录</button>
      <button class="ghost" @click="$router.push('/register')">没有账号，去注册</button>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const form = reactive({ username: '', password: '' })
const err = ref('')
const loading = ref(false)
const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

async function submit() {
  err.value = ''
  loading.value = true
  try {
    await auth.login({ username: form.username, password: form.password })
    router.push(route.query.redirect || '/')
  } catch (e) {
    err.value = e.message
  } finally {
    loading.value = false
  }
}
</script>
