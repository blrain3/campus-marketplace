<template>
  <header>
    <div class="wrap bar">
      <div class="logo" @click="$router.push('/')">校园二手交易</div>
      <nav v-if="auth.loggedIn">
        <router-link to="/">商品</router-link>
        <router-link to="/publish">发布</router-link>
        <router-link to="/my-products">我的商品</router-link>
        <router-link to="/my-orders">订单</router-link>
        <router-link to="/report">举报</router-link>
        <router-link to="/stats">报表</router-link>
        <router-link v-if="auth.isAdmin" to="/admin">管理</router-link>
      </nav>
      <div class="spacer"></div>
      <div class="user" v-if="auth.loggedIn">
        {{ auth.me.nickname }} · 信用 {{ auth.me.creditScore }}
        <button class="ghost" @click="logout">退出</button>
      </div>
    </div>
  </header>
  <main class="wrap">
    <router-view />
  </main>
</template>

<script setup>
import { useAuthStore } from './stores/auth'
import { useOrderStore } from './stores/orders'
import { useRouter } from 'vue-router'

const auth = useAuthStore()
const router = useRouter()

function logout() {
  auth.logout()
  useOrderStore().reset()
  router.push('/login')
}
</script>
