<template>
  <div class="card">
    <div class="tabs">
      <button :class="{ on: store.scope === 'buying' }" @click="load('buying')">我买到的</button>
      <button :class="{ on: store.scope === 'selling' }" @click="load('selling')">我卖出的</button>
    </div>
    <table>
      <thead><tr><th>订单号</th><th>商品</th><th>金额</th><th>状态</th><th>操作</th></tr></thead>
      <tbody>
        <tr v-for="o in store.list" :key="o.orderId">
          <td>{{ o.orderNo }}</td>
          <td>{{ o.productTitle }}</td>
          <td>￥{{ o.dealPrice }}</td>
          <td><span class="badge">{{ orderStatusText(o.status) }}</span></td>
          <td>
            <template v-if="store.scope === 'selling'">
              <button class="ghost" v-if="o.status === 'pending'" @click="act(o.orderId, 'confirm')">确认</button>
              <button class="ghost" v-if="o.status === 'pending'" @click="act(o.orderId, 'reject')">拒绝</button>
              <button class="ghost" v-if="o.status === 'confirmed'" @click="act(o.orderId, 'complete')">完成</button>
            </template>
            <template v-else>
              <button class="ghost" v-if="['pending','confirmed'].includes(o.status)" @click="act(o.orderId, 'cancel')">取消</button>
              <button class="ghost" v-if="o.status === 'confirmed'" @click="act(o.orderId, 'complete')">确认收货</button>
              <button class="ghost" v-if="o.status === 'completed'" @click="$router.push('/review?orderId=' + o.orderId)">评价</button>
            </template>
          </td>
        </tr>
      </tbody>
    </table>
    <div class="empty" v-if="!store.list.length">暂无订单</div>
  </div>
  <Toast :message="toast" />
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useOrderStore } from '../stores/orders'
import Toast from '../components/Toast.vue'
import { orderStatusText } from '../utils/format'

const store = useOrderStore()
const toast = ref('')

onMounted(() => load('buying'))
async function load(scope) {
  try { await store.load(scope) } catch (e) { toast.value = e.message }
}
async function act(orderId, action) {
  try { await store.act(orderId, action); toast.value = '操作成功'; await load(store.scope) }
  catch (e) { toast.value = '操作失败：' + e.message }
}
</script>
