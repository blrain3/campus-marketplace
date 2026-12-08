<template>
  <div class="card">
    <h2>发布商品</h2>
    <label>标题</label><input data-testid="title" v-model="form.title">
    <label>描述</label><textarea data-testid="description" v-model="form.description"></textarea>
    <div class="row">
      <div><label>价格</label><input data-testid="price" v-model.number="form.price" type="number" step="0.01"></div>
      <div><label>原价</label><input data-testid="originalPrice" v-model.number="form.originalPrice" type="number" step="0.01"></div>
      <div><label>成色</label>
        <select data-testid="condition" v-model="form.conditionLevel">
          <option value="brand_new">全新</option><option value="like_new">九五新</option>
          <option value="good">九成新</option><option value="fair">八成新</option><option value="old">七成及以下</option>
        </select></div>
      <div><label>分类</label>
        <select data-testid="category" v-model.number="form.categoryId">
          <option v-for="c in categories" :key="c.categoryId" :value="c.categoryId">{{ c.name }}</option>
        </select></div>
    </div>
    <label>商品图片（可选，jpg/png/webp，≤5MB）</label>
    <input data-testid="file" type="file" accept="image/*" @change="onPick" />
    <div class="meta" v-if="uploading">上传中…</div>
    <div class="row" v-if="images.length" style="margin-top:8px">
      <div v-for="(u, i) in images" :key="u" class="meta" style="min-width:auto">
        <img :src="u" style="height:64px;border:1px solid #e5e7eb;border-radius:6px" />
        <button class="ghost" style="margin-left:6px" @click="images.splice(i, 1)">移除</button>
      </div>
    </div>
    <label>或直接填图片地址（一行一个）</label><textarea v-model="imagesText"></textarea>
    <p class="err" v-if="err">{{ err }}</p>
    <div class="row" style="margin-top:14px"><button class="primary" data-testid="submit" @click="submit">发布</button></div>
  </div>
  <Toast :message="toast" />
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { productApi, uploadApi } from '../api'
import Toast from '../components/Toast.vue'

const router = useRouter()
const categories = ref([])
const imagesText = ref('')
const images = ref([])
const uploading = ref(false)
const err = ref('')
const toast = ref('')
const form = reactive({ title: '', description: '', price: null, originalPrice: null, conditionLevel: 'good', categoryId: null })

onMounted(async () => {
  categories.value = await productApi.categories()
  if (categories.value.length) form.categoryId = categories.value[0].categoryId
})

async function onPick(e) {
  const file = e.target.files?.[0]
  if (!file) return
  uploading.value = true
  try {
    const data = await uploadApi.image(file)
    images.value.push(data.url)
    toast.value = '图片已上传'
  } catch (err) {
    err.value = err.message
  } finally {
    uploading.value = false
    e.target.value = ''
  }
}

async function submit() {
  err.value = ''
  try {
    const typed = imagesText.value.split('\n').map(s => s.trim()).filter(Boolean)
    const payload = { ...form, images: [...images.value, ...typed] }
    await productApi.create(payload)
    toast.value = '发布成功'
    setTimeout(() => router.push('/my-products'), 700)
  } catch (e) { err.value = e.message }
}
</script>
