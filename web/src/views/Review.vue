<template>
  <div class="card" style="max-width:560px">
    <h2>评价订单</h2>
    <label>订单编号</label><input v-model.number="orderId" type="number">
    <label>评分（1–5）</label><input data-testid="rating" v-model.number="rating" type="number" min="1" max="5">
    <label>评价内容</label><textarea data-testid="content" v-model="content"></textarea>
    <p class="err" v-if="err">{{ err }}</p>
    <div class="row" style="margin-top:14px">
      <button class="primary" data-testid="submit" @click="submit">提交评价</button>
      <button class="ghost" @click="$router.push('/my-orders')">返回订单</button>
    </div>
  </div>
  <div class="card" v-if="received.length">
    <h2>我收到的评价</h2>
    <table>
      <thead><tr><th>评分</th><th>内容</th><th>评价人</th><th>时间</th></tr></thead>
      <tbody><tr v-for="r in received" :key="r.reviewId">
        <td>{{ r.rating }} 星</td><td>{{ r.content || '—' }}</td>
        <td>{{ r.reviewerName }}</td><td>{{ r.createdAt }}</td></tr></tbody>
    </table>
  </div>
  <Toast :message="toast" />
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { reviewApi } from '../api'
import { useAuthStore } from '../stores/auth'
import Toast from '../components/Toast.vue'

const route = useRoute()
const auth = useAuthStore()
const orderId = ref(route.query.orderId ? Number(route.query.orderId) : null)
const rating = ref(5)
const content = ref('')
const err = ref('')
const toast = ref('')
const received = ref([])

onMounted(async () => {
  received.value = await reviewApi.received(auth.me.userId)
})

async function submit() {
  err.value = ''
  try {
    await reviewApi.create({ orderId: orderId.value, rating: rating.value, content: content.value })
    toast.value = '评价已提交，信用分已更新'
    await auth.fetchMe()
    received.value = await reviewApi.received(auth.me.userId)
  } catch (e) { err.value = e.message }
}
</script>
