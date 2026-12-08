<template>
  <div class="card">
    <h2>提交举报</h2>
    <div class="row">
      <div><label>对象类型</label>
        <select v-model="form.targetType">
          <option value="product">商品</option><option value="user">用户</option>
        </select></div>
      <div v-if="form.targetType === 'product'"><label>商品编号</label><input v-model.number="form.targetProductId" type="number"></div>
      <div v-else><label>用户编号</label><input v-model.number="form.targetUserId" type="number"></div>
      <div><label>原因类型</label><input v-model="form.reasonType" placeholder="fake / fraud / abuse"></div>
    </div>
    <label>说明</label><textarea v-model="form.reasonDetail"></textarea>
    <div class="row" style="margin-top:12px"><button class="primary" @click="submit">提交</button></div>
  </div>
  <div class="card">
    <h2>我发起的举报</h2>
    <table>
      <thead><tr><th>编号</th><th>对象</th><th>原因</th><th>状态</th><th>处理结果</th></tr></thead>
      <tbody><tr v-for="r in list" :key="r.reportId">
        <td>{{ r.reportId }}</td>
        <td>{{ r.targetType }} {{ r.targetProductId || r.targetUserId }}</td>
        <td>{{ r.reasonType }}</td>
        <td><span class="badge">{{ reportStatusText(r.status) }}</span></td>
        <td>{{ r.handleResult || '—' }}</td></tr></tbody>
    </table>
    <div class="empty" v-if="!list.length">暂无举报</div>
  </div>
  <Toast :message="toast" />
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { reportApi } from '../api'
import Toast from '../components/Toast.vue'
import { reportStatusText } from '../utils/format'

const form = reactive({ targetType: 'product', targetProductId: null, targetUserId: null, reasonType: 'fake', reasonDetail: '' })
const list = ref([])
const toast = ref('')

onMounted(load)
async function load() { list.value = await reportApi.mine() }
async function submit() {
  try {
    await reportApi.create({ ...form })
    toast.value = '举报已提交'
    form.reasonDetail = ''
    await load()
  } catch (e) { toast.value = '提交失败：' + e.message }
}
</script>
