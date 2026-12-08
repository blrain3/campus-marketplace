// 页面层端到端测试：注册 → 登录 → 发布 → 购买 → 确认 → 完成 → 评价 → 管理治理
// 运行：node flow.mjs（需服务已在 8080 端口运行）
import { chromium } from 'playwright'
import fs from 'node:fs'

const BASE = 'http://127.0.0.1:8080'
const SHOT_DIR = '/root/projects/campus-marketplace/docs/e2e'
fs.mkdirSync(SHOT_DIR, { recursive: true })

const stamp = Date.now().toString().slice(-6)
const SELLER = { username: 'sel' + stamp, password: 'pass123456', nickname: '端到端卖家', studentNo: 'S' + stamp }
const BUYER = { username: 'buy' + stamp, password: 'pass123456', nickname: '端到端买家', studentNo: 'B' + stamp }
const ADMIN = { username: 'admin', password: 'admin123456' }

const log = []
// 直接调接口的辅助（用于并发场景：浏览器里并发两次点击无法保证真正同时到达）
async function api(path, opt = {}) {
  const resp = await fetch(BASE + path, {
    ...opt,
    headers: { 'Content-Type': 'application/json', ...(opt.headers || {}) }
  })
  const body = await resp.json().catch(() => ({}))
  return { status: resp.status, body }
}
async function apiRegister(u, p, nickname, studentNo) {
  return api('/api/auth/register', { method: 'POST', body: JSON.stringify({ username: u, password: p, nickname, studentNo }) })
}
async function apiLogin(u) {
  const r = await api('/api/auth/login', { method: 'POST', body: JSON.stringify({ username: u, password: 'pass123456' }) })
  return r.body?.data?.token
}
const auth = (t) => ({ Authorization: 'Bearer ' + t })
function say(msg) { console.log(msg); log.push(msg) }
let step = 0
async function shot(page, name) {
  const file = `${SHOT_DIR}/${String(++step).padStart(2, '0')}-${name}.png`
  await page.screenshot({ path: file, fullPage: true })
  return file
}

async function register(page, user) {
  await page.goto(`${BASE}/#/register`)
  await page.waitForSelector('[data-testid=password]', { timeout: 10000 })
  await page.fill('[data-testid=username]', user.username)
  await page.fill('[data-testid=password]', user.password)
  await page.fill('[data-testid=nickname]', user.nickname)
  await page.fill('[data-testid=studentNo]', user.studentNo)
  await page.click('[data-testid=submit]')
  try {
    await page.waitForFunction(() => location.hash.startsWith('#/login'), null, { timeout: 10000 })
  } catch (e) {
    const err = await page.locator('.err').innerText().catch(() => '(无错误提示)')
    throw new Error(`注册失败：${user.username} → ${err}，当前 URL ${page.url()}`)
  }
}

async function login(page, user) {
  await page.goto(`${BASE}/#/login`)
  await page.waitForSelector('[data-testid=password]', { timeout: 10000 })
  await page.fill('[data-testid=username]', user.username)
  await page.fill('[data-testid=password]', user.password)
  await page.click('[data-testid=submit]')
  try {
    await page.waitForFunction(() => location.hash === '#/' || location.hash === '', null, { timeout: 10000 })
  } catch (e) {
    const err = await page.locator('.err').innerText().catch(() => '(无错误提示)')
    throw new Error(`登录失败：${user.username} → ${err}，当前 URL ${page.url()}`)
  }
  await page.waitForTimeout(800)
}

async function logout(page) {
  await page.click('button:has-text("退出")')
  await page.waitForFunction(() => location.hash.startsWith('#/login'), null, { timeout: 10000 })
}

const browser = await chromium.launch()
const page = await browser.newPage({ viewport: { width: 1280, height: 900 } })

try {
  // 1. 注册两个账号
  await register(page, SELLER)
  await register(page, BUYER)
  say(`[1] 注册成功：${SELLER.username} / ${BUYER.username}`)

  // 2. 卖家登录并发布商品
  await login(page, SELLER)
  const sellerId = await page.evaluate(async () => {
    const r = await fetch('/api/users/me', { headers: { Authorization: 'Bearer ' + localStorage.getItem('token') } })
    return (await r.json()).data.userId
  })
  await page.goto(`${BASE}/#/publish`)
  await page.waitForSelector('[data-testid=title]', { timeout: 10000 })
  await page.fill('[data-testid=title]', `端到端测试商品 ${stamp}`)
  await page.fill('[data-testid=description]', '页面层自动化测试创建的商品，九成新。')
  await page.fill('[data-testid=price]', '66.00')
  await page.fill('[data-testid=originalPrice]', '120.00')
  // 先上传一张图片（走 /api/upload），验证图片链路
  await page.setInputFiles('[data-testid=file]', '/root/projects/campus-marketplace/e2e/fixture.png')
  await page.waitForTimeout(1500)
  const uploaded = await page.locator('img[src^="/uploads/"]').count()
  say(`    图片上传：${uploaded} 张预览`)
  if (uploaded < 1) throw new Error('图片上传未出现在预览中')
  const publishResp = page.waitForResponse(r => r.url().includes('/api/products') && r.request().method() === 'POST', { timeout: 20000 }).catch(() => null)
  await page.click('[data-testid=submit]')
  const pr = await publishResp
  const prStatus = pr ? pr.status() : 'no-request'
  const prBody = pr ? (await pr.text().catch(() => '')).slice(0, 200) : ''
  try {
    await page.waitForFunction(() => location.hash.startsWith('#/my-products'), null, { timeout: 10000 })
  } catch (e) {
    const pageErr = await page.locator('.err').innerText().catch(() => '(无)')
    throw new Error(`发布未跳转：HTTP ${prStatus} ${prBody}；页面错误：${pageErr}`)
  }
  await page.waitForTimeout(800)
  const myProductsShot = await shot(page, '卖家-我的商品')
  say(`[2] 卖家发布商品成功（sellerId=${sellerId}），截图 ${myProductsShot}`)

  const productId = await page.evaluate(async () => {
    const r = await fetch('/api/products?page=1&size=100', { headers: { Authorization: 'Bearer ' + localStorage.getItem('token') } })
    const d = await r.json()
    return d.data.records.find(p => p.title.startsWith('端到端测试商品')).productId
  })
  say(`    商品编号 = ${productId}`)
  await logout(page)

  // 3. 买家登录、首页下单
  await login(page, BUYER)
  await page.waitForTimeout(600)
  const homeShot = await shot(page, '买家-商品列表')
  await page.click(`.item:has-text("端到端测试商品") button:has-text("购买")`)
  await page.waitForTimeout(1200)
  say(`[3] 买家下单成功，截图 ${homeShot}`)

  // 4. 卖家确认订单
  await logout(page)
  await login(page, SELLER)
  await page.goto(`${BASE}/#/my-orders`)
  await page.waitForTimeout(700)
  await page.click('button:has-text("我卖出的")')
  await page.waitForTimeout(700)
  await page.click('button:has-text("确认")')
  await page.waitForTimeout(1200)
  const sellingShot = await shot(page, '卖家-订单已确认')
  say(`[4] 卖家确认订单，截图 ${sellingShot}`)

  // 5. 卖家完成交易
  await page.click('button:has-text("完成")')
  await page.waitForTimeout(1200)
  say('[5] 卖家标记交易完成')

  // 6. 买家确认收货并评价
  await logout(page)
  await login(page, BUYER)
  await page.goto(`${BASE}/#/my-orders`)
  await page.waitForTimeout(800)
  await page.click('button:has-text("评价")')
  await page.waitForTimeout(800)
  await page.fill('[data-testid=rating]', '5')
  await page.fill('[data-testid=content]', '成色与描述一致，卖家准时，交易顺利。')
  await shot(page, '买家-评价表单')
  await page.click('[data-testid=submit]')
  await page.waitForTimeout(1200)
  const reviewShot = await shot(page, '买家-评价完成')
  const credit = await page.evaluate(async () => {
    const r = await fetch('/api/users/me', { headers: { Authorization: 'Bearer ' + localStorage.getItem('token') } })
    return (await r.json()).data.creditScore
  })
  say(`[6] 买家提交 5 星评价（被评价方信用分 +2），买家自身信用分 ${credit}，截图 ${reviewShot}`)

  // 7. 并发确认：同一商品两笔订单，只允许一笔成交（唯一约束在并发下依然生效）
  const buyer2 = { username: 'buy' + stamp + 'b', password: 'pass123456', nickname: '端到端买家二', studentNo: 'C' + stamp }
  await apiRegister(buyer2.username, buyer2.password, buyer2.nickname, buyer2.studentNo)
  const tSeller = await apiLogin(SELLER.username)
  const tBuyer = await apiLogin(BUYER.username)
  const tBuyer2 = await apiLogin(buyer2.username)
  if (!tSeller || !tBuyer || !tBuyer2) throw new Error('并发用例：测试账号登录失败')

  const pub = await api('/api/products', {
    method: 'POST', headers: auth(tSeller),
    body: JSON.stringify({ title: '端到端测试商品 并发 ' + stamp, description: '并发确认用例', price: 88, originalPrice: 100, conditionLevel: 'good', categoryId: 1, images: [] })
  })
  const pid = pub.body?.data?.productId
  if (!pid) throw new Error('并发用例：商品发布失败 ' + JSON.stringify(pub.body))

  const o1 = await api('/api/orders', { method: 'POST', headers: auth(tBuyer), body: JSON.stringify({ productId: pid }) })
  const o2 = await api('/api/orders', { method: 'POST', headers: auth(tBuyer2), body: JSON.stringify({ productId: pid }) })
  const id1 = o1.body?.data?.orderId, id2 = o2.body?.data?.orderId
  if (!id1 || !id2) throw new Error('并发用例：下单失败 ' + JSON.stringify([o1.body, o2.body]))

  const [c1, c2] = await Promise.all([
    api(`/api/orders/${id1}/confirm`, { method: 'PUT', headers: auth(tSeller) }),
    api(`/api/orders/${id2}/confirm`, { method: 'PUT', headers: auth(tSeller) })
  ])
  const codes = [c1.status, c2.status].sort()
  say(`[7] 并发确认同一商品：返回状态 ${codes.join(' / ')}（期望 200 / 409）`)
  if (codes[0] !== 200 || codes[1] !== 409) throw new Error('并发确认未做到“一笔成功一笔失败”：' + codes.join(','))

  const detail = await api(`/api/products/${pid}`, { headers: auth(tBuyer) })
  const st = detail.body?.data?.status
  if (st !== 'reserved') throw new Error('并发确认后商品状态应为 reserved，实际 ' + st)
  say(`    商品状态 = ${st}，唯一约束在并发下生效`)

  // 7. 管理员治理：报表页 + 管理页 + 冻结/解冻
  await logout(page)
  await login(page, ADMIN)
  await page.goto(`${BASE}/#/stats`)
  await page.waitForTimeout(900)
  const statsShot = await shot(page, '管理员-报表')
  await page.goto(`${BASE}/#/admin`)
  await page.waitForTimeout(900)
  const adminShot = await shot(page, '管理员-治理列表')
  say(`[8] 管理员查看报表与管理页，截图 ${statsShot} / ${adminShot}`)

  await page.fill('[data-testid=freezeId]', String(sellerId))
  await page.click('[data-testid=freeze]')
  await page.waitForTimeout(900)
  say('[9] 管理员冻结卖家账号（页面操作）')

  // 10. 被冻结账号登录失败（新开上下文，避免复用 token）
  const ctx2 = await browser.newContext()
  const page2 = await ctx2.newPage()
  await page2.goto(`${BASE}/#/login`)
  await page2.waitForSelector('[data-testid=password]')
  await page2.fill('[data-testid=username]', SELLER.username)
  await page2.fill('[data-testid=password]', SELLER.password)
  await page2.click('[data-testid=submit]')
  await page2.waitForTimeout(1200)
  const errText = await page2.locator('.err').innerText().catch(() => '')
  const frozenShot = await `${SHOT_DIR}/${String(++step).padStart(2, '0')}-冻结后登录被拒.png`
  await page2.screenshot({ path: frozenShot, fullPage: true })
  say(`[10] 冻结后登录提示：「${errText}」，截图 ${frozenShot}`)
  if (!errText.includes('冻结')) throw new Error('冻结后登录未被拦截')
  await ctx2.close()

  say('=== 页面层端到端测试全部通过 ===')
} catch (err) {
  say('!!! 失败：' + err.message)
  await page.screenshot({ path: `${SHOT_DIR}/error.png`, fullPage: true })
  process.exitCode = 1
} finally {
  await browser.close()
  fs.writeFileSync('/root/projects/campus-marketplace/docs/e2e/运行日志.txt', log.join('\n'))
}
