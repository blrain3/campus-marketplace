import { createRouter, createWebHashHistory } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes = [
  { path: '/', name: 'home', component: () => import('../views/Home.vue') },
  { path: '/login', name: 'login', component: () => import('../views/Login.vue'), meta: { public: true } },
  { path: '/register', name: 'register', component: () => import('../views/Register.vue'), meta: { public: true } },
  { path: '/product/:id', name: 'product-detail', component: () => import('../views/ProductDetail.vue') },
  { path: '/publish', name: 'publish', component: () => import('../views/Publish.vue') },
  { path: '/my-products', name: 'my-products', component: () => import('../views/MyProducts.vue') },
  { path: '/my-orders', name: 'my-orders', component: () => import('../views/MyOrders.vue') },
  { path: '/review', name: 'review', component: () => import('../views/Review.vue') },
  { path: '/report', name: 'report', component: () => import('../views/Report.vue') },
  { path: '/admin', name: 'admin', component: () => import('../views/Admin.vue'), meta: { admin: true } },
  { path: '/stats', name: 'stats', component: () => import('../views/Stats.vue') }
]

const router = createRouter({ history: createWebHashHistory(), routes })

router.beforeEach(async (to) => {
  const auth = useAuthStore()
  if (to.meta.public) return true
  if (!auth.token) return { name: 'login', query: { redirect: to.fullPath } }
  if (!auth.me.userId) {
    try { await auth.fetchMe() } catch { auth.logout(); return { name: 'login' } }
  }
  if (to.meta.admin && !auth.isAdmin) return { name: 'home' }
  return true
})

export default router
