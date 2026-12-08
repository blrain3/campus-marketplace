<template>
  <div class="card">
    <div class="row">
      <input v-model="kw" placeholder="搜索标题或描述，如 教材" @keyup.enter="doSearch">
      <button class="primary" @click="doSearch">搜索</button>
      <button class="ghost" @click="reset">重置</button>
    </div>
  </div>
  <div class="grid">
    <div class="item" v-for="p in catalog.products" :key="p.productId">
      <div class="t">{{ p.title }}</div>
      <div><span class="price">￥{{ p.price }}</span>
        <span class="meta" v-if="p.originalPrice">原价 ￥{{ p.originalPrice }}</span></div>
      <div class="meta">{{ p.categoryName }} · {{ conditionText(p.conditionLevel) }} · {{ statusText(p.status) }}</div>
      <div class="meta">卖家 {{ p.sellerName }} · 信用 {{ p.sellerCredit }}</div>
      <div class="row" style="margin-top:10px">
        <button class="ghost" @click="$router.push('/product/' + p.productId)">详情</button>
        <button class="primary" v-if="p.sellerId !== auth.me.userId && p.status === 'on_sale'" @click="buy(p.productId)">购买</button>
      </div>
    </div>
  </div>
  <div class="empty" v-if="!catalog.products.length">暂无商品</div>
  <Toast :message="toast" />
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useCatalogStore } from '../stores/catalog'
import { useAuthStore } from '../stores/auth'
import { orderApi } from '../api'
import Toast from '../components/Toast.vue'
import { conditionText, statusText } from '../utils/format'

const catalog = useCatalogStore()
const auth = useAuthStore()
const kw = ref('')
const toast = ref('')

onMounted(async () => {
  await catalog.loadCategories()
  await catalog.loadProducts()
})

async function doSearch() {
  if (!kw.value.trim()) return catalog.loadProducts()
  await catalog.search(kw.value.trim())
}
async function reset() { kw.value = ''; await catalog.loadProducts() }
async function buy(productId) {
  try {
    await orderApi.create({ productId })
    toast.value = '已发起购买请求，等待卖家确认'
  } catch (e) { toast.value = '下单失败：' + e.message }
}
</script>
