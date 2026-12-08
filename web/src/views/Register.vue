<template>
  <div class="card" style="max-width:420px;margin:40px auto;">
    <h2>注册</h2>
    <label>用户名</label><input data-testid="username" v-model="form.username">
    <label>密码</label><input data-testid="password" v-model="form.password" type="password">
    <label>昵称</label><input data-testid="nickname" v-model="form.nickname">
    <label>学号</label><input data-testid="studentNo" v-model="form.studentNo">
    <p class="err" v-if="err">{{ err }}</p>
    <div class="row" style="margin-top:14px">
      <button class="primary" data-testid="submit" @click="submit">注册</button>
      <button class="ghost" @click="$router.push('/login')">已有账号，去登录</button>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const form = reactive({ username: '', password: '', nickname: '', studentNo: '' })
const err = ref('')
const auth = useAuthStore()
const router = useRouter()

async function submit() {
  err.value = ''
  try {
    await auth.register({ ...form })
    router.push('/login')
  } catch (e) {
    err.value = e.message
  }
}
</script>
