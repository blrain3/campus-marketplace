<template>
  <div class="card"><h2>R1 各分类成交均价与成交量</h2>
    <table><thead><tr><th>分类</th><th>成交单数</th><th>均价</th><th>总成交额</th></tr></thead>
      <tbody><tr v-for="r in category" :key="r.categoryId">
        <td>{{ r.categoryName }}</td><td>{{ r.dealCount }}</td>
        <td>￥{{ r.avgDealPrice }}</td><td>￥{{ r.totalAmount }}</td></tr></tbody></table>
    <div class="empty" v-if="!category.length">暂无成交数据</div>
  </div>
  <div class="card"><h2>R2 信用分低于阈值的活跃卖家</h2>
    <table><thead><tr><th>卖家</th><th>信用分</th><th>在售</th><th>近90天成交</th></tr></thead>
      <tbody><tr v-for="r in lowCredit" :key="r.userId">
        <td>{{ r.nickname }}</td><td>{{ r.creditScore }}</td>
        <td>{{ r.onSaleCount }}</td><td>{{ r.dealCount90d }}</td></tr></tbody></table>
    <div class="empty" v-if="!lowCredit.length">暂无数据</div>
  </div>
  <div class="card"><h2>R3 卖家综合排行</h2>
    <table><thead><tr><th>卖家</th><th>成交单数</th><th>成交额</th><th>平均评分</th><th>评价数</th></tr></thead>
      <tbody><tr v-for="r in sellers" :key="r.sellerName">
        <td>{{ r.sellerName }}</td><td>{{ r.dealCount }}</td><td>￥{{ r.totalAmount }}</td>
        <td>{{ r.avgRating ?? '—' }}</td><td>{{ r.reviewCount ?? 0 }}</td></tr></tbody></table>
  </div>
  <div class="card"><h2>R4 超阈值举报治理列表（阈值 3）</h2>
    <table v-if="isAdmin"><thead><tr><th>类型</th><th>对象</th><th>举报数</th><th>成立数</th></tr></thead>
      <tbody><tr v-for="r in overThreshold" :key="r.targetType + r.targetName">
        <td>{{ r.targetType }}</td><td>{{ r.targetName }}</td>
        <td>{{ r.reportCount }}</td><td>{{ r.validCount }}</td></tr></tbody></table>
    <div class="empty" v-if="isAdmin && !overThreshold.length">暂无超阈值对象</div>
    <div class="empty" v-if="!isAdmin">该报表仅管理员可见（涉及治理数据）</div>
  </div>
  <div class="card"><h2>R5 月度交易趋势</h2>
    <table><thead><tr><th>月份</th><th>成交单数</th><th>成交额</th><th>均价</th></tr></thead>
      <tbody><tr v-for="r in monthly" :key="r.month">
        <td>{{ r.month ?? '（完成时间为空）' }}</td><td>{{ r.dealCount }}</td>
        <td>￥{{ r.totalAmount }}</td><td>￥{{ r.avgPrice }}</td></tr></tbody></table>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { statsApi, reportApi } from '../api'
import { useAuthStore } from '../stores/auth'

const auth = useAuthStore()
const isAdmin = computed(() => auth.isAdmin)
const category = ref([]), lowCredit = ref([]), sellers = ref([]), monthly = ref([]), overThreshold = ref([])
onMounted(async () => {
  category.value = await statsApi.category()
  lowCredit.value = await statsApi.lowCreditSellers()
  sellers.value = await statsApi.sellers()
  monthly.value = await statsApi.monthly()
  if (auth.isAdmin) {
    try { overThreshold.value = await reportApi.overThreshold(3) } catch { overThreshold.value = [] }
  }
})
</script>
