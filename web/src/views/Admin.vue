<template>
  <div class="card">
    <h2>超阈值举报治理列表（阈值 3）</h2>
    <table>
      <thead><tr><th>类型</th><th>对象</th><th>举报数</th><th>成立数</th></tr></thead>
      <tbody><tr v-for="r in overThreshold" :key="r.targetType + r.targetName">
        <td>{{ r.targetType }}</td><td>{{ r.targetName }}</td>
        <td>{{ r.reportCount }}</td><td>{{ r.validCount }}</td></tr></tbody>
    </table>
    <div class="empty" v-if="!overThreshold.length">暂无超阈值对象</div>
  </div>
  <div class="card">
    <h2>处理举报</h2>
    <div class="row">
      <div><label>举报编号</label><input v-model.number="handle.reportId" type="number"></div>
      <div><label>是否成立</label>
        <select v-model="handle.valid"><option :value="true">成立</option><option :value="false">不成立</option></select></div>
      <div><label>处理意见</label><input v-model="handle.result"></div>
    </div>
    <div class="row" style="margin-top:12px"><button class="primary" @click="submitHandle">提交处理</button></div>
  </div>
  <div class="card">
    <h2>冻结 / 解冻用户</h2>
    <div class="row">
      <div><label>用户编号</label><input data-testid="freezeId" v-model.number="freezeId" type="number"></div>
      <div style="display:flex;gap:8px">
        <button class="primary" data-testid="freeze" @click="doFreeze(true)">冻结</button>
        <button class="ghost" @click="doFreeze(false)">解冻</button>
      </div>
    </div>
  </div>
  <Toast :message="toast" />
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { reportApi } from '../api'
import Toast from '../components/Toast.vue'

const overThreshold = ref([])
const handle = reactive({ reportId: null, valid: true, result: '' })
const freezeId = ref(null)
const toast = ref('')

onMounted(load)
async function load() { overThreshold.value = await reportApi.overThreshold(3) }
async function submitHandle() {
  try {
    await reportApi.handle(handle.reportId, { valid: handle.valid, result: handle.result })
    toast.value = '处理完成'
    await load()
  } catch (e) { toast.value = '处理失败：' + e.message }
}
async function doFreeze(freeze) {
  try {
    await (freeze ? reportApi.freeze(freezeId.value) : reportApi.unfreeze(freezeId.value))
    toast.value = freeze ? '已冻结' : '已解冻'
  } catch (e) { toast.value = '操作失败：' + e.message }
}
</script>
