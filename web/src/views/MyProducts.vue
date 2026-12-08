<template>
  <div class="card">
    <h2>我的商品</h2>
    <table>
      <thead><tr><th>编号</th><th>标题</th><th>价格</th><th>状态</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="p in list" :key="p.productId">
          <td>{{ p.productId }}</td>
          <td>{{ p.title }}</td>
          <td>￥{{ p.price }}</td>
          <td><span class="badge">{{ statusText(p.status) }}</span></td>
          <td>
            <button class="ghost" v-if="p.status === 'on_sale'" @click="act(p.productId, 'offShelf')">下架</button>
            <button class="ghost" v-if="p.status === 'off_shelf'" @click="act(p.productId, 'onSale')">上架</button>
            <button class="ghost" @click="remove(p.productId)">删除</button>
          </td>
        </tr>
      </tbody>
    </table>
    <div class="empty" v-if="!list.length">还没有发布商品</div>
  </div>
  <Toast :message="toast" />
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { productApi } from '../api'
import { useAuthStore } from '../stores/auth'
import Toast from '../components/Toast.vue'
import { statusText } from '../utils/format'

const auth = useAuthStore()
const list = ref([])
const toast = ref('')

async function load() {
  const data = await productApi.page({ page: 1, size: 100 })
  list.value = (data.records || []).filter(p => p.sellerId === auth.me.userId)
}
onMounted(load)

async function act(id, action) {
  try { await productApi[action](id); toast.value = '操作成功'; await load() }
  catch (e) { toast.value = '操作失败：' + e.message }
}
async function remove(id) {
  try { await productApi.remove(id); toast.value = '已删除'; await load() }
  catch (e) { toast.value = '删除失败：' + e.message }
}
</script>
