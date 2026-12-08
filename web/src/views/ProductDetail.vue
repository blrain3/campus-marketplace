<template>
  <div class="card" v-if="p">
    <h2>{{ p.title }}</h2>
    <div class="meta">￥{{ p.price }} · {{ p.categoryName }} · {{ conditionText(p.conditionLevel) }}
      · 浏览 {{ p.viewCount }} · 卖家 {{ p.sellerName }}（信用 {{ p.sellerCredit }}）</div>
    <div class="row" v-if="p.images && p.images.length" style="margin:12px 0">
      <img v-for="u in p.images" :key="u" :src="u" style="max-height:180px;border:1px solid #e5e7eb;border-radius:8px" />
    </div>
    <p style="margin:14px 0">{{ p.description }}</p>
    <div class="row">
      <button class="primary" v-if="p.sellerId !== auth.me.userId && p.status === 'on_sale'" @click="buy">立即购买</button>
      <button class="ghost" @click="$router.push('/')">返回列表</button>
    </div>
  </div>
  <Toast :message="toast" />
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { productApi, orderApi } from '../api'
import { useAuthStore } from '../stores/auth'
import Toast from '../components/Toast.vue'
import { conditionText } from '../utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const p = ref(null)
const toast = ref('')

onMounted(async () => { p.value = await productApi.detail(route.params.id) })

async function buy() {
  try {
    await orderApi.create({ productId: p.value.productId })
    toast.value = '已发起购买请求'
    setTimeout(() => router.push('/my-orders'), 800)
  } catch (e) { toast.value = '下单失败：' + e.message }
}
</script>
