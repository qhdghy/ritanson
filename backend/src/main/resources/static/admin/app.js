function cfg() {
  const base = (localStorage.getItem('admin.baseUrl') || '').trim()
  const baseUrl = base || (location.origin + '/api')
  const token = (localStorage.getItem('admin.token') || '').trim()
  return { baseUrl, token }
}

async function http(path, opts={}) {
  const { baseUrl, token } = cfg()
  const headers = Object.assign({ 'Content-Type': 'application/json' }, opts.headers || {})
  if (token) headers['X-Admin-Token'] = token
  setLoading(true)
  try {
    const res = await fetch(baseUrl + path, Object.assign({}, opts, { headers }))
    const ct = res.headers.get('content-type') || ''
    if (ct.includes('application/json')) {
      const json = await res.json()
      if (!res.ok || (json.code && json.code !== 0 && json.code >= 2000)) {
        const errMsg = json.msg || json.message || ('HTTP ' + res.status)
        const err = new Error(errMsg)
        err.status = res.status
        err.code = json.code
        throw err
      }
      return json
    }
    if (!res.ok) {
      const err = new Error('HTTP ' + res.status)
      err.status = res.status
      throw err
    }
    return await res.text()
  } finally {
    setLoading(false)
  }
}

// ===== Prizes =====
const RARITY_LABELS = { legendary:'传说', epic:'史诗', rare:'稀有', common:'普通' }
const RARITY_VALUES = ['legendary','epic','rare','common']
const POOL_TYPE_LABELS = { fanfare:'一番赏', infinite:'无限赏', wish:'心愿池' }
const POOL_STATUS_LABELS = { '1':'进行中', '2':'已结束', '3':'已关闭' }
let prizePage = 0, prizeSize = 10
async function loadPrizes() {
  const q = (document.getElementById('qPrize').value||'').trim()
  const data = await http(`/admin/prizes?page=${prizePage}&size=${prizeSize}&q=${encodeURIComponent(q)}`)
  const tbody = document.querySelector('#tblPrizes tbody')
  tbody.innerHTML = ''
  ;(data.content || []).forEach(p => {
    const tr = document.createElement('tr')
    const rarityText = p.rarity ? (RARITY_LABELS[p.rarity] || p.rarity) : ''
    tr.innerHTML = `<td><input type=\"checkbox\" class=\"rowChk\" data-id=\"${p.id}\"/></td><td>${p.id||''}</td><td class=\"editable\" data-field=\"name\">${p.name||''}</td><td class=\"editable editable-select\" data-field=\"rarity\" data-options=\"legendary,epic,rare,common\" data-value=\"${p.rarity||''}\">${rarityText}</td><td class=\"editable\" data-field=\"iconUrl\">${p.iconUrl||''}</td>
      <td class="actions">
        <button data-id="${p.id}" class="edit">编辑</button>
        <button data-id="${p.id}" class="del">删除</button>
      </td>`
    tbody.appendChild(tr)
  })
  const all = document.getElementById('chkAllPrizes')
  if (all) all.onclick = (e)=>{ document.querySelectorAll('#tblPrizes .rowChk').forEach(c=>c.checked=e.target.checked) }
  document.getElementById('prizePageInfo').textContent = `第 ${prizePage+1} 页 / 共 ${Math.max(1, Math.ceil((data.totalElements||0)/prizeSize))} 页`
}

function promptPrize(init={}) {
  const name = prompt('名称', init.name || '')
  if (name == null) return null
  const rarity = prompt('稀有度(legendary/epic/rare/common)', init.rarity || 'common')
  if (rarity == null) return null
  const iconUrl = prompt('图标URL', init.iconUrl || '')
  if (iconUrl == null) return null
  return { name, rarity, iconUrl, typeId: init.typeId || 3 }
}

async function createPrize() {
  const body = await openModalForm('新建奖品', [
    { key:'name', label:'名称', type:'text', required:true, maxlength:100, placeholder:'例如：奖品名称' , hint:'必填，最长100字符' },
    { key:'rarity', label:'稀有度', type:'select', options:[
      { value:'legendary', label:'传说' },
      { value:'epic', label:'史诗' },
      { value:'rare', label:'稀有' },
      { value:'common', label:'普通' }
    ], value:'common', required:true, hint:'用于分类显示' },
    { key:'iconUrl', label:'图标URL', type:'url', maxlength:500, placeholder:'https://...', hint:'可选，必须以 http/https 开头；或点击上传' }
  ])
  if (!body) return
  // 支持上传图片
  if (!body.iconUrl) {
    const uploaded = await uploadImage()
    if (uploaded) body.iconUrl = uploaded
  }
  try {
    await http('/admin/prizes', { method: 'POST', body: JSON.stringify(Object.assign({typeId:3}, body)) })
    toast('创建成功')
    await loadPrizes()
  } catch (e) {
    toast('创建失败: ' + (e.message || '未知错误'))
  }
}

async function onPrizeTableClick(e) {
  const id = e.target.getAttribute('data-id')
  if (!id) return
  if (e.target.classList.contains('del')) {
    if (!confirm('确认删除奖品 #' + id + ' ?')) return
    try {
      await http('/admin/prizes/' + id, { method: 'DELETE' })
      toast('删除成功')
      await loadPrizes()
    } catch (e) {
      toast('删除失败: ' + (e.message || '未知错误'))
    }
  } else if (e.target.classList.contains('edit')) {
    const tr = e.target.closest('tr').children
    const form = await openModalForm('编辑奖品', [
      { key:'name', label:'名称', type:'text', value: tr[2].textContent, required:true, maxlength:100, hint:'必填，最长100字符' },
      { key:'rarity', label:'稀有度', type:'select', options:[
        { value:'legendary', label:'传说' },
        { value:'epic', label:'史诗' },
        { value:'rare', label:'稀有' },
        { value:'common', label:'普通' }
      ], value: (Object.keys(RARITY_LABELS).find(k => RARITY_LABELS[k] === tr[3].textContent.trim()) || 'common'), required:true, hint:'用于分类显示' },
      { key:'iconUrl', label:'图标URL', type:'url', value: tr[4].textContent, maxlength:500, placeholder:'https://...', hint:'可选，必须以 http/https 开头；或点击上传' }
    ])
    if (!form) return
    if (!form.iconUrl) {
      const uploaded = await uploadImage()
      if (uploaded) form.iconUrl = uploaded
    }
    try {
      await http('/admin/prizes/' + id, { method: 'PUT', body: JSON.stringify(form) })
      toast('更新成功')
      await loadPrizes()
    } catch (e) {
      toast('更新失败: ' + (e.message || '未知错误'))
    }
  }
}

async function uploadImage(){
  return new Promise(resolve => {
    const input = document.createElement('input')
    input.type = 'file'
    input.accept = 'image/*'
    input.onchange = async () => {
      const file = input.files && input.files[0]
      if (!file) { resolve(''); return }
      try {
        const { baseUrl, token } = cfg()
        const fd = new FormData(); fd.append('file', file)
        const res = await fetch(baseUrl + '/admin/upload', { method:'POST', headers: token?{ 'X-Admin-Token': token }:undefined, body: fd })
        const json = await res.json()
        if (json && json.code===0 && json.url) { resolve(json.url); return }
        toast(json.msg || '上传失败'); resolve('')
      } catch (e) { toast('上传失败'); resolve('') }
    }
    input.click()
  })
}

// ===== Pools =====
let poolPage = 0, poolSize = 10
async function loadPools() {
  const q = (document.getElementById('qPool').value||'').trim()
  const type = document.getElementById('qPoolType').value
  const status = document.getElementById('qPoolStatus').value
  const qs = `?page=${poolPage}&size=${poolSize}&q=${encodeURIComponent(q)}&type=${encodeURIComponent(type)}&status=${encodeURIComponent(status)}`
  const data = await http('/admin/pools' + qs)
  const tbody = document.querySelector('#tblPools tbody')
  tbody.innerHTML = ''
  ;(data.content || []).forEach(p => {
    const tr = document.createElement('tr')
    const typeText = p.type ? (POOL_TYPE_LABELS[p.type] || p.type) : ''
    const statusText = (p.status==null) ? '' : (POOL_STATUS_LABELS[String(p.status)] || String(p.status))
    tr.innerHTML = `<td><input type="checkbox" class="poolChk" data-id="${p.id}"/></td><td>${p.id||''}</td><td class="editable" data-field="title">${p.title||''}</td><td class="editable editable-select" data-field="type" data-options="fanfare,infinite,wish" data-value="${p.type||''}">${typeText}</td><td class="editable editable-select" data-field="status" data-options="1,2,3" data-value="${p.status||''}">${statusText}</td>
      <td class="actions">
        <button data-id="${p.id}" class="edit">编辑</button>
        <button data-id="${p.id}" class="del">删除</button>
        <button data-id="${p.id}" class="fixed">固定库存</button>
        <button data-id="${p.id}" class="prob">概率配置</button>
      </td>`
    tbody.appendChild(tr)
  })
  const allPools = document.getElementById('chkAllPools'); if (allPools) allPools.onclick=(e)=>{ document.querySelectorAll('#tblPools .poolChk').forEach(c=>c.checked=e.target.checked) }
  document.getElementById('poolPageInfo').textContent = `第 ${poolPage+1} 页 / 共 ${Math.max(1, Math.ceil((data.totalElements||0)/poolSize))} 页`
}

function promptPool(init={}) {
  const title = prompt('标题', init.title || '')
  if (title == null) return null
  const type = prompt('类型(fanfare/infinite/wish)', init.type || 'fanfare')
  if (type == null) return null
  const status = parseInt(prompt('状态(1进行中,2已结束,3已关闭)', init.status || '1') || '1',10)
  return { title, type, status }
}

async function createPool() {
  const body = await openModalForm('新建奖池', [
    { key:'title', label:'标题', type:'text', required:true, maxlength:200, placeholder:'例如：2025夏季一番赏', hint:'必填，最长200字符' },
    { key:'type', label:'类型', type:'select', options:[
      { value:'fanfare', label:'一番赏' },
      { value:'infinite', label:'无限赏' },
      { value:'wish', label:'心愿池' }
    ], value:'fanfare', required:true, hint:'请选择奖池类型' },
    { key:'status', label:'状态', type:'select', options:[
      { value:'1', label:'进行中' },
      { value:'2', label:'已结束' },
      { value:'3', label:'已关闭' }
    ], value:'1', required:true, hint:'进行中/已结束/已关闭' },
    { key:'coverImage', label:'封面URL', type:'url', placeholder:'https://...', hint:'可选，http/https' },
    { key:'description', label:'描述', type:'text', placeholder:'奖池简介（可选）' },
    { key:'startTime', label:'开始时间', type:'text', placeholder:'YYYY-MM-DDTHH:mm:ss（可选）' },
    { key:'endTime', label:'结束时间', type:'text', placeholder:'YYYY-MM-DDTHH:mm:ss（可选）' },
    { key:'sortOrder', label:'排序', type:'number', value:'0', hint:'可选，默认0' }
  ])
  if (!body) return
  try {
    const payload = Object.assign({}, body, { status: parseInt(body.status,10), sortOrder: body.sortOrder?parseInt(body.sortOrder,10):undefined })
    await http('/admin/pools', { method: 'POST', body: JSON.stringify(payload) })
    toast('创建成功')
    await loadPools()
  } catch (e) {
    toast('创建失败: ' + (e.message || '未知错误'))
  }
}

async function onPoolsTableClick(e) {
  const id = e.target.getAttribute('data-id')
  if (!id) return
  if (e.target.classList.contains('del')) {
    if (!confirm('确认删除奖池 #' + id + ' ?')) return
    try {
      await http('/admin/pools/' + id, { method: 'DELETE' })
      toast('删除成功')
      await loadPools()
    } catch (e) {
      toast('删除失败: ' + (e.message || '未知错误'))
    }
  } else if (e.target.classList.contains('edit')) {
    const tr = e.target.closest('tr').children
    const form = await openModalForm('编辑奖池', [
      { key:'title', label:'标题', type:'text', value: tr[2].textContent, required:true, maxlength:200, hint:'必填，最长200字符' },
      { key:'type', label:'类型', type:'select', options:[
        { value:'fanfare', label:'一番赏' },
        { value:'infinite', label:'无限赏' },
        { value:'wish', label:'心愿池' }
      ], value: (tr[3].getAttribute && tr[3].getAttribute('data-value')) ? tr[3].getAttribute('data-value') : (Object.keys(POOL_TYPE_LABELS).find(k => POOL_TYPE_LABELS[k] === tr[3].textContent.trim()) || 'fanfare'), required:true, hint:'请选择奖池类型' },
      { key:'status', label:'状态', type:'select', options:[
        { value:'1', label:'进行中' },
        { value:'2', label:'已结束' },
        { value:'3', label:'已关闭' }
      ], value: (tr[4].getAttribute && tr[4].getAttribute('data-value')) ? tr[4].getAttribute('data-value') : (Object.keys(POOL_STATUS_LABELS).find(k => POOL_STATUS_LABELS[k] === tr[4].textContent.trim()) || '1'), required:true, hint:'进行中/已结束/已关闭' },
      { key:'coverImage', label:'封面URL', type:'url', placeholder:'https://...', hint:'可选，http/https' },
      { key:'description', label:'描述', type:'text', placeholder:'奖池简介（可选）' },
      { key:'startTime', label:'开始时间', type:'text', placeholder:'YYYY-MM-DDTHH:mm:ss（可选）' },
      { key:'endTime', label:'结束时间', type:'text', placeholder:'YYYY-MM-DDTHH:mm:ss（可选）' },
      { key:'sortOrder', label:'排序', type:'number', value:'0', hint:'可选，默认0' }
    ])
    if (!form) return
    try {
      const payload = Object.assign({}, form, { status: parseInt(form.status,10), sortOrder: form.sortOrder?parseInt(form.sortOrder,10):undefined })
      await http('/admin/pools/' + id, { method: 'PUT', body: JSON.stringify(payload) })
      toast('更新成功')
      await loadPools()
    } catch (e) {
      toast('更新失败: ' + (e.message || '未知错误'))
    }
  } else if (e.target.classList.contains('fixed')) {
    await manageFixed(id)
  } else if (e.target.classList.contains('prob')) {
    await manageProb(id)
  }
}

// ===== Fixed Inventory (fanfare) =====
let currentFixedPoolId = null
let fixedPage = 0, fixedSize = 10, fixedTotal = 0
async function manageFixed(poolId) {
  currentFixedPoolId = poolId
  const pool = await http(`/admin/pools/${poolId}`)
  document.getElementById('fixedListTitle').textContent = `固定库存管理 - ${pool.title || '奖池' + poolId}`
  document.getElementById('fixedListMask').style.display = 'flex'
  bindFixedListEvents()
  await loadFixedList()
}

async function loadFixedList() {
  if (!currentFixedPoolId) return
  try {
    const list = await http(`/admin/pools/${currentFixedPoolId}/fixed/list?page=${fixedPage}&size=${fixedSize}`)
    const tbody = document.querySelector('#tblFixedList tbody')
    tbody.innerHTML = ''
    ;((list && list.content) || []).forEach(f => {
      const tr = document.createElement('tr')
      tr.innerHTML = `<td><input type="checkbox" class="fixedChk" data-id="${f.id}"/></td>
        <td>${f.id||''}</td>
        <td>${f.prizeId||''}</td>
        <td>${f.grade||''}</td>
        <td>${f.stockTotal||0}</td>
        <td>${f.stockLeft||0}</td>
        <td class="actions">
          <button data-id="${f.id}" class="fixedEdit">编辑</button>
          <button data-id="${f.id}" class="fixedDel">删除</button>
        </td>`
      tbody.appendChild(tr)
    })
    fixedTotal = (list && list.totalElements) || 0
    document.getElementById('fixedPageInfo').textContent = `第 ${fixedPage+1} 页 / 共 ${Math.max(1, Math.ceil(fixedTotal/fixedSize))} 页`
    document.getElementById('chkAllFixed').onclick = (e)=>{
      document.querySelectorAll('#tblFixedList .fixedChk').forEach(c=>c.checked=e.target.checked)
    }
  } catch (e) {
    toast('加载失败: ' + e.message)
  }
}

async function addFixed() {
  const op = await openModalForm('新增固定库存', [
    { key:'prizeId', label:'奖品ID', type:'text', placeholder:'数字ID', hint:'必填，输入已存在的奖品ID', required:true },
    { key:'grade', label:'等级', type:'text', value:'A', placeholder:'例如：A/B/C', hint:'必填，建议用 A/B/C 等', required:true },
    { key:'stockTotal', label:'总库存', type:'text', value:'1', placeholder:'例如：100', hint:'必填，非负整数', required:true },
    { key:'stockLeft', label:'剩余库存', type:'text', value:'1', placeholder:'例如：100', hint:'必填，非负整数', required:true }
  ])
  if (!op) return
  if (!op.prizeId || isNaN(Number(op.prizeId))) { toast('奖品ID不能为空或无效'); return }
  if (!op.grade || !op.grade.trim()) { toast('等级不能为空'); return }
  const total = parseInt(op.stockTotal||'1',10)
  const left = parseInt(op.stockLeft||String(total),10)
  if (isNaN(total) || total < 0) { toast('总库存必须是有效数字'); return }
  if (isNaN(left) || left < 0) { toast('剩余库存必须是有效数字'); return }
  try {
    const body = { prizeId: Number(op.prizeId), grade: op.grade.trim(), stockTotal: total, stockLeft: left }
    await http(`/admin/pools/${currentFixedPoolId}/fixed`, { method:'POST', body: JSON.stringify(body) })
    toast('新增成功')
    await loadFixedList()
  } catch (e) {
    toast('新增失败: ' + (e.message || '未知错误'))
  }
}

async function editFixed(id) {
  const list = await http(`/admin/pools/${currentFixedPoolId}/fixed`)
  const found = (list||[]).find(x=>String(x.id)===String(id))
  if (!found) { toast('未找到记录'); return }
  const pick = await openModalForm('编辑固定库存', [
    { key:'prizeId', label:'奖品ID', type:'text', value: String(found.prizeId), hint:'必填，输入已存在的奖品ID', required:true },
    { key:'grade', label:'等级', type:'text', value: found.grade, hint:'必填', required:true },
    { key:'stockTotal', label:'总库存', type:'text', value: String(found.stockTotal), hint:'必填，非负整数', required:true },
    { key:'stockLeft', label:'剩余库存', type:'text', value: String(found.stockLeft), hint:'必填，非负整数', required:true }
  ])
  if (!pick) return
  if (!pick.prizeId || isNaN(Number(pick.prizeId))) { toast('奖品ID不能为空或无效'); return }
  if (!pick.grade || !pick.grade.trim()) { toast('等级不能为空'); return }
  const total = parseInt(pick.stockTotal,10)
  const left = parseInt(pick.stockLeft,10)
  if (isNaN(total) || total < 0) { toast('总库存必须是有效数字'); return }
  if (isNaN(left) || left < 0) { toast('剩余库存必须是有效数字'); return }
  try {
    const body = { prizeId: Number(pick.prizeId), grade: pick.grade.trim(), stockTotal: total, stockLeft: left }
    await http(`/admin/pools/${currentFixedPoolId}/fixed/${id}`, { method:'PUT', body: JSON.stringify(body) })
    toast('更新成功')
    await loadFixedList()
  } catch (e) {
    toast('更新失败: ' + (e.message || '未知错误'))
  }
}

// ===== Probability (infinite) =====
let currentProbPoolId = null
let probPage = 0, probSize = 10, probTotal = 0
async function manageProb(poolId) {
  currentProbPoolId = poolId
  const pool = await http(`/admin/pools/${poolId}`)
  document.getElementById('probListTitle').textContent = `概率配置管理 - ${pool.title || '奖池' + poolId}`
  document.getElementById('probListMask').style.display = 'flex'
  bindProbListEvents()
  await loadProbList()
}

async function loadProbList() {
  if (!currentProbPoolId) return
  try {
    const list = await http(`/admin/pools/${currentProbPoolId}/prob/list?page=${probPage}&size=${probSize}`)
    const tbody = document.querySelector('#tblProbList tbody')
    tbody.innerHTML = ''
    ;((list && list.content) || []).forEach(p => {
      const rarityText = p.rarity ? (RARITY_LABELS[p.rarity] || p.rarity) : ''
      const tr = document.createElement('tr')
      tr.innerHTML = `<td><input type="checkbox" class="probChk" data-id="${p.id}"/></td>
        <td>${p.id||''}</td>
        <td>${p.prizeId||''}</td>
        <td>${p.weight||0}</td>
        <td>${rarityText}</td>
        <td class="actions">
          <button data-id="${p.id}" class="probEdit">编辑</button>
          <button data-id="${p.id}" class="probDel">删除</button>
        </td>`
      tbody.appendChild(tr)
    })
    probTotal = (list && list.totalElements) || 0
    document.getElementById('probPageInfo').textContent = `第 ${probPage+1} 页 / 共 ${Math.max(1, Math.ceil(probTotal/probSize))} 页`
    document.getElementById('chkAllProb').onclick = (e)=>{
      document.querySelectorAll('#tblProbList .probChk').forEach(c=>c.checked=e.target.checked)
    }
  } catch (e) {
    toast('加载失败: ' + e.message)
  }
}

async function addProb() {
  const op = await openModalForm('新增概率配置', [
    { key:'prizeId', label:'奖品ID', type:'text', placeholder:'数字ID', hint:'必填，输入已存在的奖品ID', required:true },
    { key:'weight', label:'权重', type:'text', value:'1', placeholder:'例如：100', hint:'必填，非负整数', required:true },
    { key:'rarity', label:'稀有度', type:'select', options:[
      { value:'legendary', label:'传说' },
      { value:'epic', label:'史诗' },
      { value:'rare', label:'稀有' },
      { value:'common', label:'普通' }
    ], value:'common', hint:'可选，用于标识稀有度' }
  ])
  if (!op) return
  if (!op.prizeId || isNaN(Number(op.prizeId))) { toast('奖品ID不能为空或无效'); return }
  const weight = parseInt(op.weight||'1',10)
  if (isNaN(weight) || weight < 0) { toast('权重必须是有效数字'); return }
  try {
    const body = { prizeId: Number(op.prizeId), weight, rarity: op.rarity || null, version: 1, isActive: 1 }
    await http(`/admin/pools/${currentProbPoolId}/prob`, { method:'POST', body: JSON.stringify(body) })
    toast('新增成功')
    await loadProbList()
  } catch (e) {
    toast('新增失败: ' + (e.message || '未知错误'))
  }
}

async function editProb(id) {
  const list = await http(`/admin/pools/${currentProbPoolId}/prob`)
  const found = (list||[]).find(x=>String(x.id)===String(id))
  if (!found) { toast('未找到记录'); return }
  const pick = await openModalForm('编辑概率配置', [
    { key:'prizeId', label:'奖品ID', type:'text', value: String(found.prizeId), hint:'必填，输入已存在的奖品ID', required:true },
    { key:'weight', label:'权重', type:'text', value: String(found.weight), hint:'必填，非负整数', required:true },
    { key:'rarity', label:'稀有度', type:'select', options:[
      { value:'legendary', label:'传说' },
      { value:'epic', label:'史诗' },
      { value:'rare', label:'稀有' },
      { value:'common', label:'普通' }
    ], value: found.rarity || 'common', hint:'可选，用于标识稀有度' }
  ])
  if (!pick) return
  if (!pick.prizeId || isNaN(Number(pick.prizeId))) { toast('奖品ID不能为空或无效'); return }
  const weight = parseInt(pick.weight,10)
  if (isNaN(weight) || weight < 0) { toast('权重必须是有效数字'); return }
  try {
    const body = { prizeId: Number(pick.prizeId), weight, rarity: pick.rarity || null, version: found.version, isActive: found.isActive }
    await http(`/admin/pools/${currentProbPoolId}/prob/${id}`, { method:'PUT', body: JSON.stringify(body) })
    toast('更新成功')
    await loadProbList()
  } catch (e) {
    toast('更新失败: ' + (e.message || '未知错误'))
  }
}

// ===== Modal helpers =====
function buildFieldHTML(f){
  const id = 'f_' + f.key
  if (f.type==='select') {
    const opts = (f.options||[]).map(o=>{
      const val = (typeof o === 'string') ? o : (o.value ?? '')
      const label = (typeof o === 'string') ? o : (o.label ?? o.value ?? '')
      const selected = String(val)===String(f.value) ? 'selected' : ''
      return `<option value="${val}" ${selected}>${label}</option>`
    }).join('')
    const hint = f.hint ? `<div class=\"hint\">${f.hint}</div>` : ''
    return `<div class="form-row"><label for="${id}">${f.label}${f.required?' *':''}</label><select id="${id}">${opts}</select>${hint}</div>`
  }
  let type = 'text'
  if (f.type==='url') type = 'url'
  if (f.type==='number') type = 'number'
  const maxlength = f.maxlength ? ` maxlength="${f.maxlength}"` : ''
  const placeholder = f.placeholder ? ` placeholder="${f.placeholder}"` : ''
  const hint = f.hint ? `<div class=\"hint\">${f.hint}</div>` : ''
  return `<div class="form-row"><label for="${id}">${f.label}${f.required?' *':''}</label><input id="${id}" type="${type}" value="${f.value||''}"${maxlength}${placeholder} />${hint}</div>`
}

function getFieldValue(f){
  const el = document.getElementById('f_' + f.key)
  return el ? el.value.trim() : ''
}

function openModalForm(title, fields){
  return new Promise(resolve => {
    const mask = document.getElementById('modalMask')
    const form = document.getElementById('modalForm')
    document.getElementById('modalTitle').textContent = title
    form.innerHTML = fields.map(buildFieldHTML).join('')
    mask.style.display = 'flex'
    const close = ()=>{ mask.style.display='none'; cleanup() }
    const onCancel = ()=>{ resolve(null); close() }
    const onSubmit = ()=>{
      const data = {}
      for (const f of fields) {
        const val = getFieldValue(f)
        const inputEl = document.getElementById('f_' + f.key)
        inputEl.classList.remove('error')
        if (f.required && !val) { inputEl.classList.add('error'); toast(f.label + ' 为必填'); return }
        if (f.type==='number' && val && isNaN(Number(val))) { inputEl.classList.add('error'); toast(f.label + ' 需为数字'); return }
        if (f.type==='url' && val && !/^https?:\/\//i.test(val)) { inputEl.classList.add('error'); toast(f.label + ' 需为 http(s) URL'); return }
        if (f.maxlength && val && val.length > f.maxlength) { inputEl.classList.add('error'); toast(f.label + ' 长度不能超过 ' + f.maxlength + ' 字符'); return }
        if (f.min && Number(val) < f.min) { inputEl.classList.add('error'); toast(f.label + ' 不能小于 ' + f.min); return }
        if (f.max && Number(val) > f.max) { inputEl.classList.add('error'); toast(f.label + ' 不能大于 ' + f.max); return }
        data[f.key] = val
      }
      const submitBtn = document.getElementById('modalSubmit')
      submitBtn.disabled = true
      submitBtn.textContent = '提交中...'
      setTimeout(()=>{ submitBtn.disabled=false; submitBtn.textContent='保存' }, 1200)
      resolve(data)
      close()
    }
    function cleanup(){
      document.getElementById('modalClose').removeEventListener('click', onCancel)
      document.getElementById('modalCancel').removeEventListener('click', onCancel)
      document.getElementById('modalSubmit').removeEventListener('click', onSubmit)
    }
    document.getElementById('modalClose').addEventListener('click', onCancel)
    document.getElementById('modalCancel').addEventListener('click', onCancel)
    document.getElementById('modalSubmit').addEventListener('click', onSubmit)
  })
}

// ===== init binds =====
document.getElementById('btnLoadPrizes').addEventListener('click', ()=>{ prizePage=0; loadPrizes() })
document.getElementById('btnCreatePrize').addEventListener('click', createPrize)
document.querySelector('#tblPrizes tbody').addEventListener('click', onPrizeTableClick)
// 批量删除奖品
document.getElementById('btnBatchDelPrizes').addEventListener('click', async ()=>{
  const ids = Array.from(document.querySelectorAll('#tblPrizes .rowChk:checked')).map(c=>c.getAttribute('data-id'))
  if (ids.length===0) return toast('请选择要删除的行')
  if (!confirm('确认批量删除 ' + ids.length + ' 条记录？')) return
  for (const id of ids) { await http('/admin/prizes/' + id, { method:'DELETE' }) }
  await loadPrizes()
})
// 内联编辑（按下开始，避免点击抬起时立刻失焦）
document.querySelector('#tblPrizes tbody').addEventListener('mousedown', async (e)=>{
  const td = e.target.closest('td.editable-select')
  if (!td) return
  e.preventDefault(); e.stopPropagation()
  const tr = e.target.closest('tr')
  const id = tr.querySelector('.edit').getAttribute('data-id')
  const field = td.getAttribute('data-field')
  const options = (td.getAttribute('data-options')||'').split(',').filter(x=>x)
  const oldText = td.textContent.trim()
  // 优先从 data-value 读取真实枚举值
  let oldValue = td.getAttribute('data-value') || null
  // 兜底：根据中文反查
  if (!oldValue && oldText) {
    for (const opt of options) {
      if (RARITY_LABELS[opt] === oldText) { oldValue = opt; break }
    }
    if (!oldValue && options.includes(oldText)) oldValue = oldText
  }
  const select = document.createElement('select')
  options.forEach(opt => {
    const optEl = document.createElement('option')
    optEl.value = opt
    optEl.textContent = RARITY_LABELS[opt] || opt
    if (opt === oldValue) optEl.selected = true
    select.appendChild(optEl)
  })
  // 如果没有匹配的，默认选中第一个
  if (!oldValue && options.length > 0) {
    select.options[0].selected = true
  }
  td.innerHTML = ''
  td.appendChild(select)
  select.style.width = '100%'
  select.focus()
  // 尝试直接展开原生选择器
  try { if (select.showPicker) select.showPicker(); else select.click(); } catch(_) {}
  let changed = false
  const save = async () => {
    const val = select.value
    // 确保保存的是英文枚举值
    if (!options.includes(val)) {
      toast('无效的选项值')
      return
    }
    try {
      const body = {}; body[field] = val
      await http('/admin/prizes/' + id, { method:'PUT', body: JSON.stringify(body) })
      // 保存成功：更新单元格显示与 data-value
      td.textContent = RARITY_LABELS[val] || val
      td.setAttribute('data-value', val)
      changed = true
      toast('更新成功')
    } catch (err) {
      td.textContent = oldText
      toast('更新失败: ' + (err.message || '未知错误'))
    }
  }
  const cancel = () => { if (!changed) td.textContent = oldText }
  // 使用 change 事件保存，避免点击下拉时触发 blur 造成立即保存默认第一项
  select.addEventListener('change', save)
  // blur 仅在未改变时恢复文本，不触发保存
  select.addEventListener('blur', cancel)
  select.addEventListener('keydown', (ev) => { if (ev.key === 'Enter') save(); if (ev.key === 'Escape') cancel() })
})
document.querySelector('#tblPrizes tbody').addEventListener('dblclick', async (e)=>{
  const td = e.target.closest('td.editable:not(.editable-select)')
  if (!td) return
  const tr = e.target.closest('tr')
  const id = tr.querySelector('.edit').getAttribute('data-id')
  const field = td.getAttribute('data-field')
  const old = td.textContent.trim()
  let maxlength = null
  if (field === 'name') maxlength = 100
  if (field === 'iconUrl') maxlength = 500
  const input = document.createElement('input')
  input.type = field === 'iconUrl' ? 'url' : 'text'
  input.value = old
  if (maxlength) input.maxLength = maxlength
  td.innerHTML = ''
  td.appendChild(input)
  input.focus()
  input.select()
  const save = async () => {
    const val = input.value.trim()
    if (field === 'iconUrl' && val && !/^https?:\/\//i.test(val)) {
      td.textContent = old
      toast('图标URL必须是 http(s) 协议')
      return
    }
    if (val && maxlength && val.length > maxlength) {
      td.textContent = old
      toast('长度不能超过 ' + maxlength + ' 字符')
      return
    }
    try {
      const body = {}; body[field] = val
      await http('/admin/prizes/' + id, { method:'PUT', body: JSON.stringify(body) })
      td.textContent = val
      toast('更新成功')
    } catch (err) {
      td.textContent = old
      toast('更新失败: ' + (err.message || '未知错误'))
    }
  }
  const cancel = () => { td.textContent = old }
  input.addEventListener('blur', save)
  input.addEventListener('keydown', (ev) => { if (ev.key === 'Enter') save(); if (ev.key === 'Escape') cancel() })
})
document.getElementById('prizePrev').addEventListener('click', ()=>{ if(prizePage>0){prizePage--;loadPrizes()} })
document.getElementById('prizeNext').addEventListener('click', ()=>{ prizePage++; loadPrizes() })
document.getElementById('btnExportPrizes').addEventListener('click', async ()=>{
  const { baseUrl, token } = cfg()
  const res = await fetch(baseUrl + '/admin/prizes/export', { headers: token?{ 'X-Admin-Token': token }:{} })
  const blob = await res.blob(); const url = URL.createObjectURL(blob)
  const a = document.createElement('a'); a.href=url; a.download='prizes.csv'; a.click(); URL.revokeObjectURL(url)
})
document.getElementById('btnImportPrizes').addEventListener('click', async ()=>{
  const text = (await openModalForm('导入CSV文本', [ {key:'csv',label:'CSV 内容',type:'text'} ]))?.csv
  if (!text) return
  try {
    setLoading(true)
    const { baseUrl, token } = cfg()
    const previewRes = await fetch(baseUrl + '/admin/prizes/import/preview', { method:'POST', headers:{'Content-Type':'text/plain','X-Admin-Token':token}, body:text })
    if (!previewRes.ok) throw new Error('预览失败')
    const preview = await previewRes.json()
    const items = preview.items || []
    const hasErrors = items.some(x => (x.errors || []).length > 0)
    let msg = `共 ${items.length} 条，`
    if (hasErrors) {
      const errCount = items.filter(x => (x.errors || []).length > 0).length
      msg += `${errCount} 条有错误。是否仍要导入（将跳过错误行）？`
      if (!confirm(msg)) return
    } else {
      msg += '全部通过校验。'
      if (!confirm(msg + '确认导入？')) return
    }
    await fetch(baseUrl + '/admin/prizes/import', { method:'POST', headers:{'Content-Type':'text/plain','X-Admin-Token':token}, body:text })
    toast('导入完成')
    await loadPrizes()
  } catch (e) {
    toast('导入失败: ' + (e.message || '未知错误'))
  } finally {
    setLoading(false)
  }
})

document.getElementById('btnLoadPools').addEventListener('click', ()=>{ poolPage=0; loadPools() })
document.getElementById('btnCreatePool').addEventListener('click', createPool)
document.querySelector('#tblPools tbody').addEventListener('click', onPoolsTableClick)
// 批量删除奖池
document.getElementById('btnBatchDelPools').addEventListener('click', async ()=>{
  const ids = Array.from(document.querySelectorAll('#tblPools .poolChk:checked')).map(c=>c.getAttribute('data-id'))
  if (ids.length===0) return toast('请选择要删除的行')
  if (!confirm('确认批量删除 ' + ids.length + ' 个奖池？')) return
  for (const id of ids) { await http('/admin/pools/' + id, { method:'DELETE' }) }
  await loadPools()
})
// 内联编辑（双击或点击下拉选择）
document.querySelector('#tblPools tbody').addEventListener('mousedown', async (e)=>{
  const td = e.target.closest('td.editable-select')
  if (!td) return
  e.preventDefault(); e.stopPropagation()
  const tr = e.target.closest('tr')
  const id = tr.querySelector('.edit').getAttribute('data-id')
  const field = td.getAttribute('data-field')
  const options = (td.getAttribute('data-options')||'').split(',').filter(x=>x)
  const oldText = td.textContent.trim()
  let oldValue = td.getAttribute('data-value') || null
  const select = document.createElement('select')
  options.forEach(opt => {
    const optEl = document.createElement('option')
    optEl.value = opt
    optEl.textContent = field==='type' ? (POOL_TYPE_LABELS[opt] || opt) : (POOL_STATUS_LABELS[opt] || opt)
    if (!oldValue && oldText) {
      const label = field==='type' ? POOL_TYPE_LABELS[opt] : POOL_STATUS_LABELS[opt]
      if (label === oldText) oldValue = opt
    }
    if (opt === oldValue) optEl.selected = true
    select.appendChild(optEl)
  })
  td.innerHTML = ''
  td.appendChild(select)
  select.focus()
  try { if (select.showPicker) select.showPicker(); else select.click(); } catch(_) {}
  const save = async () => {
    const val = select.value
    try {
      const body = {}; body[field] = field === 'status' ? parseInt(val, 10) : val
      await http('/admin/pools/' + id, { method:'PUT', body: JSON.stringify(body) })
      td.textContent = field==='type' ? (POOL_TYPE_LABELS[val] || val) : (POOL_STATUS_LABELS[String(val)] || String(val))
      td.setAttribute('data-value', val)
      toast('更新成功')
    } catch (err) {
      td.textContent = oldText
      toast('更新失败: ' + (err.message || '未知错误'))
    }
  }
  const cancel = () => { td.textContent = oldText }
  select.addEventListener('change', save)
  select.addEventListener('blur', cancel)
  select.addEventListener('keydown', (ev) => { if (ev.key === 'Enter') save(); if (ev.key === 'Escape') cancel() })
})
document.querySelector('#tblPools tbody').addEventListener('dblclick', async (e)=>{
  const td = e.target.closest('td.editable:not(.editable-select)')
  if (!td) return
  const tr = e.target.closest('tr')
  const id = tr.querySelector('.edit').getAttribute('data-id')
  const field = td.getAttribute('data-field')
  const old = td.textContent.trim()
  const input = document.createElement('input')
  input.type = 'text'
  input.value = old
  if (field === 'title') input.maxLength = 200
  td.innerHTML = ''
  td.appendChild(input)
  input.focus()
  input.select()
  const save = async () => {
    const val = input.value.trim()
    if (val && val.length > 200) {
      td.textContent = old
      toast('标题长度不能超过200字符')
      return
    }
    try {
      const body = {}; body[field] = val
      await http('/admin/pools/' + id, { method:'PUT', body: JSON.stringify(body) })
      td.textContent = val
      toast('更新成功')
    } catch (err) {
      td.textContent = old
      toast('更新失败: ' + (err.message || '未知错误'))
    }
  }
  const cancel = () => { td.textContent = old }
  input.addEventListener('blur', save)
  input.addEventListener('keydown', (ev) => { if (ev.key === 'Enter') save(); if (ev.key === 'Escape') cancel() })
})
// 导出/导入固定库存与概率
document.addEventListener('click', async (e)=>{
  if (e.target.id === 'btnExportFixed') {
    const poolId = prompt('输入奖池ID'); if (!poolId) return
    const { baseUrl, token } = cfg();
    const res = await fetch(`${baseUrl}/admin/pools/${poolId}/fixed/export`, { headers: token?{ 'X-Admin-Token': token }:{} })
    const blob = await res.blob(); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href=url; a.download=`fixed_${poolId}.csv`; a.click(); URL.revokeObjectURL(url)
  }
  if (e.target.id === 'btnImportFixed') {
    const poolId = prompt('输入奖池ID'); if (!poolId) return
    const text = (await openModalForm('导入固定库存 CSV 文本(列: prize_id,grade,stock_total,stock_left)', [ {key:'csv',label:'CSV 内容',type:'text'} ]))?.csv
    if (!text) return
    await fetch(`${cfg().baseUrl}/admin/pools/${poolId}/fixed/import`, { method:'POST', headers:{'Content-Type':'text/plain','X-Admin-Token':cfg().token}, body:text })
    alert('导入完成')
  }
  if (e.target.id === 'btnExportProb') {
    const poolId = prompt('输入奖池ID'); if (!poolId) return
    const { baseUrl, token } = cfg();
    const res = await fetch(`${baseUrl}/admin/pools/${poolId}/prob/export`, { headers: token?{ 'X-Admin-Token': token }:{} })
    const blob = await res.blob(); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href=url; a.download=`prob_${poolId}.csv`; a.click(); URL.revokeObjectURL(url)
  }
  if (e.target.id === 'btnImportProb') {
    const poolId = prompt('输入奖池ID'); if (!poolId) return
    const text = (await openModalForm('导入概率 CSV 文本(列: prize_id,weight,rarity)', [ {key:'csv',label:'CSV 内容',type:'text'} ]))?.csv
    if (!text) return
    await fetch(`${cfg().baseUrl}/admin/pools/${poolId}/prob/import`, { method:'POST', headers:{'Content-Type':'text/plain','X-Admin-Token':cfg().token}, body:text })
    alert('导入完成')
  }
  if (e.target.id === 'btnExportPrizesTemplate') {
    const csv = '\uFEFFid,name,rarity,icon_url\n'
    const blob = new Blob([csv], { type:'text/csv;charset=utf-8' }); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href=url; a.download='prizes_template.csv'; a.click(); URL.revokeObjectURL(url)
  }
  if (e.target.id === 'btnExportFixedTemplate') {
    const csv = '\uFEFFprize_id,grade,stock_total,stock_left\n'
    const blob = new Blob([csv], { type:'text/csv;charset=utf-8' }); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href=url; a.download='fixed_template.csv'; a.click(); URL.revokeObjectURL(url)
  }
  if (e.target.id === 'btnExportProbTemplate') {
    const csv = '\uFEFFprize_id,weight,rarity\n'
    const blob = new Blob([csv], { type:'text/csv;charset=utf-8' }); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href=url; a.download='prob_template.csv'; a.click(); URL.revokeObjectURL(url)
  }
})
document.getElementById('poolPrev').addEventListener('click', ()=>{ if(poolPage>0){poolPage--;loadPools()} })
document.getElementById('poolNext').addEventListener('click', ()=>{ poolPage++; loadPools() })

// 初次加载
loadPrizes().catch(()=>{})
loadPools().catch(()=>{})

// ===== Wallet Ledgers =====
let wlPage = 0, wlSize = 10, wlTotal = 0
async function loadLedgers(){
  const userId = (document.getElementById('wlUserId').value||'').trim()
  const orderNo = (document.getElementById('wlOrderNo').value||'').trim()
  const type = document.getElementById('wlType').value
  const status = document.getElementById('wlStatus').value
  const qs = `?page=${wlPage}&size=${wlSize}&userId=${encodeURIComponent(userId)}&type=${encodeURIComponent(type)}&status=${encodeURIComponent(status)}&orderNo=${encodeURIComponent(orderNo)}`
  const data = await http('/admin/wallet-ledgers' + qs)
  const tbody = document.querySelector('#tblLedgers tbody')
  tbody.innerHTML = ''
  ;(data.content||[]).forEach(w => {
    const tr = document.createElement('tr')
    const statusText = w.status==0?'待确认':(w.status==1?'已确认':(w.status==2?'已回滚':String(w.status)))
    const canRefund = String(w.status)==='1'
    const op = canRefund ? `<button class="wlRefund" data-order="${w.orderNo||''}">退款</button>` : ''
    tr.innerHTML = `<td>${w.id||''}</td><td>${w.userId||''}</td><td>${w.changeAmount||0}</td><td>${w.type||''}</td><td>${statusText}</td><td>${w.orderNo||''}</td><td>${w.createdAt||''}</td><td>${op}</td>`
    tbody.appendChild(tr)
  })
  wlTotal = data.totalElements || 0
  const pages = Math.max(1, Math.ceil(wlTotal/wlSize))
  document.getElementById('wlPageInfo').textContent = `第 ${wlPage+1} 页 / 共 ${pages} 页`
}

document.getElementById('btnLoadLedgers').addEventListener('click', ()=>{ wlPage=0; loadLedgers() })
document.getElementById('wlPrev').addEventListener('click', ()=>{ if (wlPage>0){ wlPage--; loadLedgers() } })
document.getElementById('wlNext').addEventListener('click', ()=>{ const pages=Math.max(1, Math.ceil(wlTotal/wlSize)); if (wlPage+1<pages){ wlPage++; loadLedgers() } })
document.getElementById('btnExportLedgers').addEventListener('click', async ()=>{
  const userId = (document.getElementById('wlUserId').value||'').trim()
  const orderNo = (document.getElementById('wlOrderNo').value||'').trim()
  const type = document.getElementById('wlType').value
  const status = document.getElementById('wlStatus').value
  const { baseUrl, token } = cfg()
  const qs = `?userId=${encodeURIComponent(userId)}&type=${encodeURIComponent(type)}&status=${encodeURIComponent(status)}&orderNo=${encodeURIComponent(orderNo)}`
  const res = await fetch(`${baseUrl}/admin/wallet-ledgers/export` + qs, { headers: token?{ 'X-Admin-Token': token }:{} })
  const blob = await res.blob(); const url = URL.createObjectURL(blob)
  const a = document.createElement('a'); a.href=url; a.download=`wallet_ledgers.csv`; a.click(); URL.revokeObjectURL(url)
})

// 退款按钮事件
document.querySelector('#tblLedgers tbody').addEventListener('click', async (e)=>{
  if (e.target.classList.contains('wlRefund')){
    const orderNo = e.target.getAttribute('data-order')
    if (!orderNo) return
    if (!confirm(`确认对订单 ${orderNo} 发起退款？`)) return
    try {
      const reason = prompt('请输入退款原因', '管理员操作') || '管理员操作'
      await http(`/admin/wallet-ledgers/${encodeURIComponent(orderNo)}/refund?reason=${encodeURIComponent(reason)}`, { method:'POST' })
      toast('退款成功')
      await loadLedgers()
    } catch (err) {
      toast('退款失败: ' + (err.message || '未知错误'))
    }
  }
})

// ===== Audits =====
let auPage = 0, auSize = 10, auTotal = 0
async function loadAudits(){
  const userId = (document.getElementById('auUserId').value||'').trim()
  const entity = (document.getElementById('auEntity').value||'').trim()
  const entityId = (document.getElementById('auEntityId').value||'').trim()
  const action = (document.getElementById('auAction').value||'').trim()
  const from = (document.getElementById('auFrom').value||'').trim()
  const to = (document.getElementById('auTo').value||'').trim()
  const qs = `?page=${auPage}&size=${auSize}&userId=${encodeURIComponent(userId)}&entity=${encodeURIComponent(entity)}&entityId=${encodeURIComponent(entityId)}&action=${encodeURIComponent(action)}&from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`
  const data = await http('/admin/audits' + qs)
  const tbody = document.querySelector('#tblAudits tbody')
  tbody.innerHTML = ''
  ;(data.content||[]).forEach(a => {
    const tr = document.createElement('tr')
    tr.innerHTML = `<td>${a.id||''}</td><td>${a.userId||''}</td><td>${a.action||''}</td><td>${a.entity||''}</td><td>${a.entityId||''}</td><td>${a.createdAt||''}</td>`
    tbody.appendChild(tr)
  })
  auTotal = data.totalElements || 0
  const pages = Math.max(1, Math.ceil(auTotal/auSize))
  document.getElementById('auPageInfo').textContent = `第 ${auPage+1} 页 / 共 ${pages} 页`
}
document.getElementById('btnLoadAudits').addEventListener('click', ()=>{ auPage=0; loadAudits() })
document.getElementById('auPrev').addEventListener('click', ()=>{ if (auPage>0){ auPage--; loadAudits() } })
document.getElementById('auNext').addEventListener('click', ()=>{ const pages=Math.max(1, Math.ceil(auTotal/auSize)); if (auPage+1<pages){ auPage++; loadAudits() } })
document.getElementById('btnExportAudits').addEventListener('click', async ()=>{
  const userId = (document.getElementById('auUserId').value||'').trim()
  const entity = (document.getElementById('auEntity').value||'').trim()
  const entityId = (document.getElementById('auEntityId').value||'').trim()
  const action = (document.getElementById('auAction').value||'').trim()
  const from = (document.getElementById('auFrom').value||'').trim()
  const to = (document.getElementById('auTo').value||'').trim()
  const { baseUrl, token } = cfg()
  const qs = `?userId=${encodeURIComponent(userId)}&entity=${encodeURIComponent(entity)}&entityId=${encodeURIComponent(entityId)}&action=${encodeURIComponent(action)}&from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`
  const res = await fetch(`${baseUrl}/admin/audits/export` + qs, { headers: token?{ 'X-Admin-Token': token }:{} })
  const blob = await res.blob(); const url = URL.createObjectURL(blob)
  const a = document.createElement('a'); a.href=url; a.download=`audits.csv`; a.click(); URL.revokeObjectURL(url)
})

// 审计详情：点击行打开
document.querySelector('#tblAudits tbody').addEventListener('click', (e)=>{
  const tr = e.target.closest('tr'); if (!tr) return
  const idx = Array.from(tr.parentNode.children).indexOf(tr)
  // 简单复用最近一次加载的数据：重新拉取当前页并取 idx
  openAuditDetailByIndex(idx).catch(()=>{})
})

async function openAuditDetailByIndex(index){
  const userId = (document.getElementById('auUserId').value||'').trim()
  const entity = (document.getElementById('auEntity').value||'').trim()
  const entityId = (document.getElementById('auEntityId').value||'').trim()
  const action = (document.getElementById('auAction').value||'').trim()
  const from = (document.getElementById('auFrom').value||'').trim()
  const to = (document.getElementById('auTo').value||'').trim()
  const qs = `?page=${auPage}&size=${auSize}&userId=${encodeURIComponent(userId)}&entity=${encodeURIComponent(entity)}&entityId=${encodeURIComponent(entityId)}&action=${encodeURIComponent(action)}&from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`
  const data = await http('/admin/audits' + qs)
  const item = (data.content||[])[index]; if (!item) return
  openAuditDetail(item)
}

function openAuditDetail(a){
  const mask = document.getElementById('auditDetailMask')
  document.getElementById('auditDetailTitle').textContent = `审计详情 #${a.id||''}`
  document.getElementById('auditMeta').textContent = `用户ID: ${a.userId||''} · 动作: ${a.action||''} · 实体: ${a.entity||''}(${a.entityId||''}) · 时间: ${a.createdAt||''}`
  const before = safeJsonPretty(a.beforeData)
  const after = safeJsonPretty(a.afterData)
  document.getElementById('auditBefore').textContent = before
  document.getElementById('auditAfter').textContent = after
  document.getElementById('auditDiff').textContent = computeShallowDiff(before, after)
  const close = ()=>{ mask.style.display='none'; cleanup() }
  mask.style.display = 'flex'
  const onClose = ()=> close()
  function cleanup(){
    document.getElementById('auditDetailClose').removeEventListener('click', onClose)
  }
  document.getElementById('auditDetailClose').addEventListener('click', onClose)
}

function safeJsonPretty(v){
  if (!v) return ''
  try { return JSON.stringify(JSON.parse(v), null, 2) } catch(_) { return String(v) }
}

function computeShallowDiff(beforeStr, afterStr){
  try{
    const b = JSON.parse(beforeStr||'{}')
    const a = JSON.parse(afterStr||'{}')
    const keys = Array.from(new Set([...Object.keys(b), ...Object.keys(a)])).sort()
    const lines = []
    for (const k of keys){
      const bv = b[k]; const av = a[k]
      if (JSON.stringify(bv) !== JSON.stringify(av)){
        lines.push(`~ ${k}: ${JSON.stringify(bv)} -> ${JSON.stringify(av)}`)
      }
    }
    return lines.length? lines.join('\n') : '无变更'
  }catch(_){
    return '无法计算差异（非JSON或结构过深）'
  }
}

// ===== Fixed List View Events =====
function bindFixedListEvents(){
  const closeBtn = document.getElementById('fixedListClose')
  if (closeBtn) closeBtn.onclick = ()=>{ document.getElementById('fixedListMask').style.display='none'; currentFixedPoolId=null }
  const addBtn = document.getElementById('fixedListAdd')
  if (addBtn) addBtn.onclick = addFixed
  const refreshBtn = document.getElementById('fixedListRefresh')
  if (refreshBtn) refreshBtn.onclick = loadFixedList
  const prevBtn = document.getElementById('fixedPrev')
  if (prevBtn) prevBtn.onclick = ()=>{ if (fixedPage>0){ fixedPage--; loadFixedList() } }
  const nextBtn = document.getElementById('fixedNext')
  if (nextBtn) nextBtn.onclick = ()=>{ const pages = Math.max(1, Math.ceil(fixedTotal/fixedSize)); if (fixedPage+1<pages){ fixedPage++; loadFixedList() } }
  const batchDelBtn = document.getElementById('fixedListBatchDel')
  if (batchDelBtn) batchDelBtn.onclick = async ()=>{
    const ids = Array.from(document.querySelectorAll('#tblFixedList .fixedChk:checked')).map(c=>c.getAttribute('data-id'))
    if (ids.length===0) return toast('请选择要删除的行')
    if (!confirm('确认批量删除 ' + ids.length + ' 条记录？')) return
    try {
      for (const id of ids) { await http(`/admin/pools/${currentFixedPoolId}/fixed/${id}`, { method:'DELETE' }) }
      toast('批量删除成功'); await loadFixedList()
    } catch (e) { toast('批量删除失败: ' + (e.message || '未知错误')) }
  }
  const exportBtn = document.getElementById('fixedListExport')
  if (exportBtn) exportBtn.onclick = async ()=>{
    if (!currentFixedPoolId) return
    const { baseUrl, token } = cfg()
    const res = await fetch(`${baseUrl}/admin/pools/${currentFixedPoolId}/fixed/export`, { headers: token?{ 'X-Admin-Token': token }:{} })
    const blob = await res.blob(); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href=url; a.download=`fixed_${currentFixedPoolId}.csv`; a.click(); URL.revokeObjectURL(url)
  }
  const importBtn = document.getElementById('fixedListImport')
  if (importBtn) importBtn.onclick = async ()=>{
    if (!currentFixedPoolId) return
    const text = (await openModalForm('导入固定库存 CSV 文本(列: prize_id,grade,stock_total,stock_left)', [ {key:'csv',label:'CSV 内容',type:'text', hint:'格式：prize_id,grade,stock_total,stock_left'} ]))?.csv
    if (!text) return
    try {
      await openImportPreview('fixed', currentFixedPoolId, text)
      await loadFixedList()
    } catch (e) { toast('导入失败: ' + (e.message || '未知错误')) }
  }
  const tbody = document.querySelector('#tblFixedList tbody')
  if (tbody) tbody.onclick = async (e)=>{
    const id = e.target.getAttribute('data-id'); if (!id) return
    if (e.target.classList.contains('fixedDel')) {
      if (!confirm('确认删除固定库存 #' + id + ' ?')) return
      try { await http(`/admin/pools/${currentFixedPoolId}/fixed/${id}`, { method:'DELETE' }); toast('删除成功'); await loadFixedList() } catch (e) { toast('删除失败: ' + (e.message || '未知错误')) }
    } else if (e.target.classList.contains('fixedEdit')) { await editFixed(id) }
  }
}

// ===== Prob List View Events =====
function bindProbListEvents(){
  const closeBtn = document.getElementById('probListClose')
  if (closeBtn) closeBtn.onclick = ()=>{ document.getElementById('probListMask').style.display='none'; currentProbPoolId=null }
  const addBtn = document.getElementById('probListAdd')
  if (addBtn) addBtn.onclick = addProb
  const refreshBtn = document.getElementById('probListRefresh')
  if (refreshBtn) refreshBtn.onclick = loadProbList
  const prevBtn = document.getElementById('probPrev')
  if (prevBtn) prevBtn.onclick = ()=>{ if (probPage>0){ probPage--; loadProbList() } }
  const nextBtn = document.getElementById('probNext')
  if (nextBtn) nextBtn.onclick = ()=>{ const pages = Math.max(1, Math.ceil(probTotal/probSize)); if (probPage+1<pages){ probPage++; loadProbList() } }
  const batchDelBtn = document.getElementById('probListBatchDel')
  if (batchDelBtn) batchDelBtn.onclick = async ()=>{
    const ids = Array.from(document.querySelectorAll('#tblProbList .probChk:checked')).map(c=>c.getAttribute('data-id'))
    if (ids.length===0) return toast('请选择要删除的行')
    if (!confirm('确认批量删除 ' + ids.length + ' 条记录？')) return
    try { for (const id of ids) { await http(`/admin/pools/${currentProbPoolId}/prob/${id}`, { method:'DELETE' }) } toast('批量删除成功'); await loadProbList() } catch (e) { toast('批量删除失败: ' + (e.message || '未知错误')) }
  }
  const exportBtn = document.getElementById('probListExport')
  if (exportBtn) exportBtn.onclick = async ()=>{
    if (!currentProbPoolId) return
    const { baseUrl, token } = cfg()
    const res = await fetch(`${baseUrl}/admin/pools/${currentProbPoolId}/prob/export`, { headers: token?{ 'X-Admin-Token': token }:{} })
    const blob = await res.blob(); const url = URL.createObjectURL(blob)
    const a = document.createElement('a'); a.href=url; a.download=`prob_${currentProbPoolId}.csv`; a.click(); URL.revokeObjectURL(url)
  }
  const importBtn = document.getElementById('probListImport')
  if (importBtn) importBtn.onclick = async ()=>{
    if (!currentProbPoolId) return
    const text = (await openModalForm('导入概率 CSV 文本(列: prize_id,weight,rarity)', [ {key:'csv',label:'CSV 内容',type:'text', hint:'格式：prize_id,weight,rarity'} ]))?.csv
    if (!text) return
    try {
      await openImportPreview('prob', currentProbPoolId, text)
      await loadProbList()
    } catch (e) { toast('导入失败: ' + (e.message || '未知错误')) }
  }

async function openImportPreview(kind, poolId, text){
  const { baseUrl, token } = cfg()
  const url = kind==='fixed' ? `${baseUrl}/admin/pools/${poolId}/fixed/import/preview` : `${baseUrl}/admin/pools/${poolId}/prob/import/preview`
  const resp = await fetch(url, { method:'POST', headers:{'Content-Type':'text/plain','X-Admin-Token':token}, body:text })
  const json = await resp.json(); const items = json.items||[]
  const ok = items.filter(x => (x.errors||[]).length===0)
  // render modal
  const mask = document.getElementById('importPreviewMask')
  document.getElementById('importPreviewTitle').textContent = `导入预览（${kind==='fixed'?'固定库存':'概率配置'}）`
  document.getElementById('importPreviewSummary').textContent = `共 ${items.length} 条，其中 ${ok.length} 条无错误`
  const tbody = document.querySelector('#tblImportPreview tbody'); tbody.innerHTML=''
  for (const it of items){
    const tr = document.createElement('tr')
    const dataStr = JSON.stringify(it.data||{})
    const errStr = (it.errors||[]).join('; ')
    tr.innerHTML = `<td>${it.row||''}</td><td>${dataStr}</td><td style="color:${errStr?'#ef4444':'#10b981'}">${errStr||'OK'}</td>`
    tbody.appendChild(tr)
  }
  const close = ()=>{ mask.style.display='none'; cleanup() }
  mask.style.display='flex'
  const onClose = ()=> close()
  const onImportOnlyValid = async ()=>{
    if (ok.length===0){ toast('没有可导入的数据'); return }
    // 组装仅OK行的CSV文本
    let header = kind==='fixed' ? 'prize_id,grade,stock_total,stock_left\n' : 'prize_id,weight,rarity\n'
    let body = ok.map(it => {
      const d = it.data||{}
      if (kind==='fixed') return `${d.prizeId||''},${d.grade||''},${d.stockTotal||''},${d.stockLeft||''}`
      return `${d.prizeId||''},${d.weight||''},${d.rarity||''}`
    }).join('\n')
    const postUrl = kind==='fixed' ? `${baseUrl}/admin/pools/${poolId}/fixed/import` : `${baseUrl}/admin/pools/${poolId}/prob/import`
    await fetch(postUrl, { method:'POST', headers:{'Content-Type':'text/plain','X-Admin-Token':token}, body: header + body })
    toast('导入完成')
    close()
  }
  function cleanup(){
    document.getElementById('importPreviewClose').removeEventListener('click', onClose)
    document.getElementById('importOnlyValid').removeEventListener('click', onImportOnlyValid)
  }
  document.getElementById('importPreviewClose').addEventListener('click', onClose)
  document.getElementById('importOnlyValid').addEventListener('click', onImportOnlyValid)
}
  const tbody = document.querySelector('#tblProbList tbody')
  if (tbody) tbody.onclick = async (e)=>{
    const id = e.target.getAttribute('data-id'); if (!id) return
    if (e.target.classList.contains('probDel')) {
      if (!confirm('确认删除概率配置 #' + id + ' ?')) return
      try { await http(`/admin/pools/${currentProbPoolId}/prob/${id}`, { method:'DELETE' }); toast('删除成功'); await loadProbList() } catch (e) { toast('删除失败: ' + (e.message || '未知错误')) }
    } else if (e.target.classList.contains('probEdit')) { await editProb(id) }
  }
}

// ===== 图片管理 =====
let imageCategory = 'carousel'
let pendingUploads = []
let imageList = []
let multiSelectMode = false
let selectedImageUrls = new Set()

// 检测设备类型
function isMobileDevice() {
  return /Android|webOS|iPhone|iPad|iPod|BlackBerry|IEMobile|Opera Mini/i.test(navigator.userAgent) ||
         (window.matchMedia && window.matchMedia('(max-width: 768px)').matches)
}

// 加载图片列表
async function loadImages() {
  console.log('=== loadImages 开始 ===', imageCategory)
  const container = document.getElementById('imageList')
  const loading = document.getElementById('imageListLoading')
  const categoryLabel = document.getElementById('categoryLabel')
  
  if (loading) loading.style.display = 'block'
  if (container) container.style.display = 'none'
  
  try {
    const { baseUrl, token } = cfg()
    const res = await fetch(`${baseUrl}/admin/images/list?category=${imageCategory}`, {
      headers: token ? { 'X-Admin-Token': token } : {}
    })
    const data = await res.json()
    console.log('=== loadImages API响应 ===', data)
    // 验证文件名一致性
    if (data.data && Array.isArray(data.data)) {
      console.log('=== 图片列表文件名验证 ===')
      data.data.forEach((img, idx) => {
        const urlFilename = img.url ? img.url.split('/').pop() : 'unknown'
        const storedFilename = img.filename || 'unknown'
        const match = urlFilename === storedFilename
        console.log(`图片${idx + 1}: url中的文件名="${urlFilename}", 存储的文件名="${storedFilename}", 是否匹配=${match}`)
        if (!match) {
          console.warn(`警告: 图片${idx + 1}文件名不匹配!`, img)
        }
      })
    }
    if (data.code === 0) {
      imageList = data.data || []
      multiSelectMode = data.multiSelect === true
      selectedImageUrls.clear()
      imageList.forEach(img => {
        if (img.selected === 1) {
          selectedImageUrls.add(img.url)
        }
      })
      
      // 更新分类标签
      if (categoryLabel) {
        categoryLabel.textContent = `当前分类：${data.label || imageCategory} ${multiSelectMode ? '(多选)' : '(单选)'}`
      }
      
      // 显示图片要求：优先使用API返回的，如果API没有则使用本地映射
      console.log('=== 准备显示图片要求 ===')
      console.log('API返回的requirements:', data.requirements)
      console.log('本地映射CATEGORY_REQUIREMENTS_MAP[imageCategory]:', CATEGORY_REQUIREMENTS_MAP[imageCategory])
      const requirements = data.requirements || CATEGORY_REQUIREMENTS_MAP[imageCategory]
      console.log('最终使用的requirements:', requirements)
      console.log('当前分类 imageCategory:', imageCategory)
      
      // 检查容器是否存在
      const reqContainer = document.getElementById('imageRequirements')
      console.log('图片要求容器是否存在:', !!reqContainer)
      if (reqContainer) {
        console.log('容器当前display:', reqContainer.style.display)
      }
      
      displayImageRequirements(requirements, imageCategory)
      
      // 显示/隐藏批量操作按钮
      const btnBatchSelect = document.getElementById('btnBatchSelect')
      const btnBatchUnselect = document.getElementById('btnBatchUnselect')
      if (btnBatchSelect) btnBatchSelect.style.display = multiSelectMode ? 'inline-block' : 'none'
      if (btnBatchUnselect) btnBatchUnselect.style.display = multiSelectMode ? 'inline-block' : 'none'
      
      renderImageList()
    }
  } catch (e) {
    toast('加载图片列表失败: ' + e.message)
    if (container) container.innerHTML = '<div style="grid-column: 1/-1; text-align: center; padding: 40px; color: #dc3545;">加载失败: ' + e.message + '</div>'
  } finally {
    if (loading) loading.style.display = 'none'
    if (container) container.style.display = 'grid'
  }
}

// 渲染图片列表
function renderImageList() {
  const container = document.getElementById('imageList')
  if (!container) return
  
  if (imageList.length === 0) {
    container.innerHTML = '<div style="grid-column: 1/-1; text-align: center; padding: 40px; color: #999;">暂无图片</div>'
    return
  }

  container.innerHTML = imageList.map(img => {
    const isSelected = img.selected === 1 || selectedImageUrls.has(img.url)
    const inputType = multiSelectMode ? 'checkbox' : 'radio'
    const inputName = multiSelectMode ? 'imgCheckbox' : `imgRadio_${imageCategory}`
    
    return `
    <div class="image-item" style="border: 2px solid ${isSelected ? '#28a745' : '#ddd'}; border-radius: 8px; padding: 10px; background: ${isSelected ? '#f0fff4' : '#fff'}; position: relative;">
      ${multiSelectMode ? `
      <input type="checkbox" ${isSelected ? 'checked' : ''} 
             style="position: absolute; top: 15px; left: 15px; width: 20px; height: 20px; z-index: 10; cursor: pointer;"
             onchange="toggleImageSelection('${img.url}', this.checked); event.stopPropagation();" />
      ` : `
      <input type="radio" name="${inputName}" ${isSelected ? 'checked' : ''}
             style="position: absolute; top: 15px; left: 15px; width: 20px; height: 20px; z-index: 10; cursor: pointer;"
             onchange="toggleImageSelection('${img.url}', this.checked); event.stopPropagation();" />
      `}
      ${isSelected ? '<div style="position: absolute; top: 12px; right: 12px; background: #28a745; color: white; padding: 2px 8px; border-radius: 12px; font-size: 11px; z-index: 10;">已选中</div>' : ''}
      <div style="position: relative; width: 100%; height: 150px; overflow: hidden; border-radius: 4px; background: #f5f5f5; margin-bottom: 8px; cursor: pointer;" 
           onclick="if(typeof previewImage === 'function') { previewImage('${img.url}'); } else { console.error('previewImage函数不存在'); }" title="点击预览大图">
        <img src="${getFullImageUrl(img.url)}" 
             style="width: 100%; height: 100%; object-fit: contain; pointer-events: none;" 
             alt="${img.filename}"
             onerror="this.onerror=null; console.error('图片加载失败:', '${img.url}', '完整URL:', '${getFullImageUrl(img.url)}'); this.style.display='none'; this.parentElement.innerHTML='<div style=\\'padding: 20px; text-align: center; color: #999;\\'>图片加载失败<br><small style=\\'font-size: 10px;\\'>${img.filename}</small></div>';" 
             onload="console.log('图片加载成功:', '${img.url}');" />
      </div>
      <div style="font-size: 12px; color: #666; margin-bottom: 4px; word-break: break-all;" title="文件名: ${img.filename}">${img.filename}</div>
      <div style="font-size: 11px; color: #999; margin-bottom: 8px;">
        ${formatFileSize(img.size || 0)} · ${new Date(img.modified || Date.now()).toLocaleString('zh-CN')}
      </div>
      <div style="display: flex; gap: 4px;">
        <button onclick="event.stopPropagation(); toggleImageSelection('${img.url}', ${!isSelected});" 
                style="flex: 1; padding: 4px; font-size: 12px; background: ${isSelected ? '#6c757d' : '#28a745'}; color: white; border: none; border-radius: 4px; cursor: pointer;">
          ${isSelected ? '取消选中' : '选中'}
        </button>
        <button onclick="event.stopPropagation(); deleteImage('${img.filename}');" 
                style="flex: 1; padding: 4px; font-size: 12px; background: #dc3545; color: white; border: none; border-radius: 4px; cursor: pointer;">删除</button>
      </div>
    </div>
    `
  }).join('')
}

// 切换图片选中状态
async function toggleImageSelection(imageUrl, selected) {
  try {
    const { baseUrl, token } = cfg()
    const res = await fetch(`${baseUrl}/admin/images/select?category=${imageCategory}&imageUrl=${encodeURIComponent(imageUrl)}&selected=${selected ? 1 : 0}`, {
      method: 'POST',
      headers: token ? { 'X-Admin-Token': token } : {}
    })
    const data = await res.json()
    if (data.code === 0) {
      if (selected) {
        selectedImageUrls.add(imageUrl)
      } else {
        selectedImageUrls.delete(imageUrl)
      }
      
      // 更新本地列表状态
      const img = imageList.find(i => i.url === imageUrl)
      if (img) {
        img.selected = selected ? 1 : 0
      }
      
      // 如果是单选模式，取消其他选中
      if (!multiSelectMode && selected) {
        imageList.forEach(i => {
          if (i.url !== imageUrl && i.selected === 1) {
            i.selected = 0
            selectedImageUrls.delete(i.url)
          }
        })
      }
      
      renderImageList()
      toast(data.msg || (selected ? '已选中' : '已取消选中'))
    } else {
      toast('操作失败: ' + (data.msg || '未知错误'))
    }
  } catch (e) {
    toast('操作失败: ' + e.message)
  }
}

// 批量选中
async function batchSelect(selected = true) {
  if (!multiSelectMode) {
    toast('当前分类不支持批量操作')
    return
  }
  
  const checkboxes = document.querySelectorAll('#imageList input[type="checkbox"]:checked')
  const imageUrls = Array.from(checkboxes).map(cb => {
    // 从父元素中找到图片元素，获取src
    const item = cb.closest('.image-item')
    if (!item) return null
    const img = item.querySelector('img')
    if (!img) return null
    
    // 获取完整的URL（如果是相对路径需要转换为完整URL）
    let url = img.src
    // 如果URL包含完整域名，需要提取相对路径
    try {
      const urlObj = new URL(url)
      // 查找 /assets/images/home/ 路径
      const match = urlObj.pathname.match(/\/assets\/images\/home\/(.+)$/)
      if (match) {
        url = '/assets/images/home/' + match[1]
      }
    } catch (e) {
      // 如果已经是相对路径，直接使用
      if (url.startsWith('/assets/images/home/')) {
        // 已经是正确的格式
      }
    }
    return url
  }).filter(url => url && url.includes('/assets/images/home/'))

  if (imageUrls.length === 0) {
    toast('请先勾选要操作的图片')
    return
  }

  try {
    setLoading(true)
    const { baseUrl, token } = cfg()
    const res = await fetch(`${baseUrl}/admin/images/select/batch?category=${imageCategory}`, {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        ...(token ? { 'X-Admin-Token': token } : {})
      },
      body: JSON.stringify({ imageUrls, selected: selected ? 1 : 0 })
    })
    const data = await res.json()
    if (data.code === 0) {
      toast(`批量${selected ? '选中' : '取消'}成功: ${data.success || 0} 张`)
      await loadImages()
    } else {
      toast('批量操作失败: ' + (data.msg || '未知错误'))
    }
  } catch (e) {
    toast('批量操作失败: ' + e.message)
  } finally {
    setLoading(false)
  }
}

// 格式化文件大小
function formatFileSize(bytes) {
  if (bytes === 0) return '0 B'
  const k = 1024
  const sizes = ['B', 'KB', 'MB', 'GB']
  const i = Math.floor(Math.log(bytes) / Math.log(k))
  return Math.round(bytes / Math.pow(k, i) * 100) / 100 + ' ' + sizes[i]
}

// 获取完整图片URL
function getFullImageUrl(url) {
  if (!url) return ''
  // 如果已经是完整URL，直接返回
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url
  }
  // 如果是相对路径，拼接baseUrl
  const { baseUrl } = cfg()
  if (url.startsWith('/')) {
    // 绝对路径，使用origin + path
    // 注意：应用有context path /api，所以需要加上/api前缀
    // 对URL中的中文字符进行编码，但只对文件名部分编码，路径部分保持原样
    try {
      // 分离路径和查询参数
      const urlParts = url.split('?')
      let path = urlParts[0]
      const query = urlParts[1] ? '?' + urlParts[1] : ''
      
      // 确保路径以/api开头（context path）
      if (!path.startsWith('/api')) {
        path = '/api' + path
      }
      
      // 分离目录路径和文件名
      const lastSlashIndex = path.lastIndexOf('/')
      if (lastSlashIndex >= 0 && lastSlashIndex < path.length - 1) {
        const dirPath = path.substring(0, lastSlashIndex + 1) // 包含最后的/
        const filename = path.substring(lastSlashIndex + 1)
        // 只对文件名进行编码
        const encodedFilename = encodeURIComponent(filename)
        path = dirPath + encodedFilename
      }
      
      const fullUrl = window.location.origin + path + query
      console.log('getFullImageUrl: 原始URL=', url, '编码后URL=', fullUrl)
      return fullUrl
    } catch (e) {
      console.warn('URL编码失败，使用原始URL:', url, e)
      // 即使失败也要加上/api前缀
      const pathWithApi = url.startsWith('/api') ? url : '/api' + url
      return window.location.origin + pathWithApi
    }
  }
  // 相对路径，使用baseUrl
  return baseUrl.replace('/api', '') + url
}

// 预览图片
function previewImage(url) {
  if (!url) {
    console.error('预览图片: URL为空')
    toast('图片URL为空，无法预览')
    return
  }
  
  console.log('预览图片:', url)
  const fullUrl = getFullImageUrl(url)
  console.log('完整URL:', fullUrl)
  
  // 移除已存在的预览（避免重复）
  const existingMask = document.getElementById('imagePreviewMask')
  if (existingMask) {
    existingMask.remove()
  }
  
  const mask = document.createElement('div')
  mask.id = 'imagePreviewMask'
  mask.style.cssText = 'position: fixed; top: 0; left: 0; right: 0; bottom: 0; background: rgba(0,0,0,0.95); z-index: 3000; display: flex; align-items: center; justify-content: center; cursor: pointer;'
  
  const closePreview = () => {
    mask.remove()
    document.removeEventListener('keydown', closeOnEsc)
  }
  
  mask.onclick = closePreview
  
  const img = document.createElement('img')
  img.src = fullUrl
  img.style.cssText = 'max-width: 90vw; max-height: 90vh; object-fit: contain; pointer-events: none;'
  img.onload = () => {
    console.log('图片加载成功:', fullUrl)
  }
  img.onerror = () => {
    console.error('图片加载失败:', fullUrl)
    const errorDiv = document.createElement('div')
    errorDiv.style.cssText = 'color: white; font-size: 16px; padding: 20px; text-align: center;'
    errorDiv.innerHTML = `图片加载失败<br><small>${fullUrl}</small>`
    mask.replaceChild(errorDiv, img)
  }
  
  // 添加关闭按钮
  const closeBtn = document.createElement('button')
  closeBtn.textContent = '×'
  closeBtn.style.cssText = 'position: absolute; top: 20px; right: 20px; width: 40px; height: 40px; background: rgba(255,255,255,0.2); color: white; border: none; border-radius: 50%; font-size: 24px; cursor: pointer; z-index: 3001; display: flex; align-items: center; justify-content: center;'
  closeBtn.onclick = (e) => {
    e.stopPropagation()
    closePreview()
  }
  
  const container = document.createElement('div')
  container.style.cssText = 'position: relative; display: flex; align-items: center; justify-content: center;'
  container.appendChild(img)
  container.appendChild(closeBtn)
  
  mask.appendChild(container)
  document.body.appendChild(mask)
  
  // ESC键关闭
  const closeOnEsc = (e) => {
    if (e.key === 'Escape') {
      closePreview()
    }
  }
  document.addEventListener('keydown', closeOnEsc)
}

// 选择文件
function selectFiles(multiple = false) {
  const input = document.getElementById('fileInput')
  if (!input) return

  // 根据设备类型设置不同的文件选择方式
  if (isMobileDevice()) {
    // 移动设备：移除 capture 属性，让用户选择从相册或拍照
    // 或者根据需求设置：capture="user" 前置摄像头，capture="environment" 后置摄像头
    // 不设置 capture 属性，让用户自由选择
    input.removeAttribute('capture')
  } else {
    // PC端：移除 capture 属性，使用标准文件选择对话框
    input.removeAttribute('capture')
  }
  
  input.multiple = multiple
  input.onchange = (e) => {
    const files = Array.from(e.target.files || [])
    if (files.length === 0) return
    
    handleFileSelection(files)
    // 重置input，允许重复选择同一文件
    input.value = ''
  }
  input.click()
}

// 处理文件选择
function handleFileSelection(files) {
  pendingUploads = []
  const preview = document.getElementById('uploadPreview')
  const uploadArea = document.getElementById('uploadArea')
  const btnConfirm = document.getElementById('btnConfirmUpload')
  const btnCancel = document.getElementById('btnCancelUpload')
  
  if (!preview || !uploadArea) return

  uploadArea.style.display = 'block'
  preview.innerHTML = ''

  for (const file of files) {
    if (!file.type.startsWith('image/')) {
      toast(`跳过非图片文件: ${file.name}`)
      continue
    }

    const reader = new FileReader()
    reader.onload = (e) => {
      const item = {
        file,
        preview: e.target.result,
        filename: file.name,
        size: file.size
      }

      // 检查文件是否已存在
      checkImageExists(file.name).then(exists => {
        item.exists = exists
        pendingUploads.push(item)
        renderUploadPreview()
      })
    }
    reader.readAsDataURL(file)
  }
}

// 检查图片是否存在
async function checkImageExists(filename) {
  try {
    const { baseUrl, token } = cfg()
    const res = await fetch(`${baseUrl}/admin/images/check?filename=${encodeURIComponent(filename)}&category=${imageCategory}`, {
      headers: token ? { 'X-Admin-Token': token } : {}
    })
    const data = await res.json()
    return data.exists === true
  } catch {
    return false
  }
}

// 渲染上传预览
function renderUploadPreview() {
  const preview = document.getElementById('uploadPreview')
  const btnConfirm = document.getElementById('btnConfirmUpload')
  const btnCancel = document.getElementById('btnCancelUpload')
  const uploadCount = document.getElementById('uploadCount')
  
  if (!preview) return

  if (pendingUploads.length === 0) {
    preview.innerHTML = ''
    btnConfirm.style.display = 'none'
    btnCancel.style.display = 'none'
    if (uploadCount) uploadCount.textContent = '0'
    return
  }

  if (uploadCount) uploadCount.textContent = pendingUploads.length

  preview.innerHTML = pendingUploads.map((item, index) => `
    <div style="border: 1px solid #ddd; border-radius: 4px; padding: 8px; background: #fff; position: relative;">
      ${item.exists ? `<div style="position: absolute; top: 4px; right: 4px; background: #ff9800; color: white; padding: 2px 6px; border-radius: 4px; font-size: 10px; z-index: 1;">已存在</div>` : ''}
      <img src="${item.preview}" style="width: 100%; height: 120px; object-fit: contain; border-radius: 4px; margin-bottom: 4px;" />
      <div style="font-size: 11px; color: #666; margin-bottom: 4px; word-break: break-all; max-height: 32px; overflow: hidden;">${item.filename}</div>
      <div style="font-size: 10px; color: #999; margin-bottom: 4px;">${formatFileSize(item.size)}</div>
      <button onclick="removePendingUpload(${index})" style="width: 100%; padding: 4px; font-size: 11px; background: #dc3545; color: white; border: none; border-radius: 2px; cursor: pointer;">移除</button>
    </div>
  `).join('')

  btnConfirm.style.display = 'inline-block'
  btnCancel.style.display = 'inline-block'
}

// 移除待上传项
function removePendingUpload(index) {
  pendingUploads.splice(index, 1)
  renderUploadPreview()
}

// 确认上传
async function confirmUpload() {
  if (pendingUploads.length === 0) {
    toast('请先选择图片')
    return
  }

  // 如果有已存在的文件，确认是否替换
  const existingFiles = pendingUploads.filter(item => item.exists)
  let allowReplace = false
  if (existingFiles.length > 0) {
    const confirmed = confirm(`有 ${existingFiles.length} 个文件已存在，确定要替换吗？\n\n点击"确定"替换，点击"取消"跳过已存在的文件。`)
    if (confirmed) {
      allowReplace = true
    } else {
      // 用户取消替换，移除已存在的文件
      pendingUploads = pendingUploads.filter(item => !item.exists)
      if (pendingUploads.length === 0) {
        toast('没有可上传的新文件')
        cancelUpload()
        return
      }
    }
  }

  try {
    setLoading(true)
    const { baseUrl, token } = cfg()
    const formData = new FormData()
    
    pendingUploads.forEach(item => {
      formData.append('files', item.file)
    })
    formData.append('category', imageCategory)
    formData.append('replace', String(allowReplace))

    const res = await fetch(`${baseUrl}/admin/images/upload/batch`, {
      method: 'POST',
      headers: token ? { 'X-Admin-Token': token } : {},
      body: formData
    })

    const data = await res.json()
    if (data.code === 0) {
      const successCount = data.success || 0
      toast(`上传完成: ${successCount}/${data.total} 成功`)
      cancelUpload()
      await loadImages()
      
      // 上传成功后自动刷新首页预览（如果预览窗口已打开）
      const previewMask = document.getElementById('homePreviewMask')
      if (previewMask && previewMask.style.display === 'flex') {
        // 延迟刷新，让服务器有时间处理新上传的文件
        setTimeout(() => {
          const frame = document.getElementById('homePreviewFrame')
          if (frame && frame.contentWindow) {
            // 通知预览页面刷新
            frame.contentWindow.postMessage('refresh', '*')
            // 同时刷新iframe的src
            const currentSrc = frame.src.split('?')[0]
            frame.src = currentSrc + '?t=' + Date.now()
          }
        }, 1000)
      }
    } else {
      toast('上传失败: ' + (data.msg || '未知错误'))
    }
  } catch (e) {
    toast('上传失败: ' + e.message)
  } finally {
    setLoading(false)
  }
}

// 取消上传
function cancelUpload() {
  pendingUploads = []
  const uploadArea = document.getElementById('uploadArea')
  const preview = document.getElementById('uploadPreview')
  const btnConfirm = document.getElementById('btnConfirmUpload')
  const btnCancel = document.getElementById('btnCancelUpload')
  
  if (uploadArea) uploadArea.style.display = 'none'
  if (preview) preview.innerHTML = ''
  if (btnConfirm) btnConfirm.style.display = 'none'
  if (btnCancel) btnCancel.style.display = 'none'
}

// 删除图片
async function deleteImage(filename) {
  if (!confirm(`确定要删除 "${filename}" 吗？`)) return
  try {
    const { baseUrl, token } = cfg()
    const res = await fetch(`${baseUrl}/admin/images/delete?filename=${encodeURIComponent(filename)}&category=${imageCategory}`, {
      method: 'DELETE',
      headers: token ? { 'X-Admin-Token': token } : {}
    })
    const data = await res.json()
    if (data.code === 0) {
      toast('删除成功')
      await loadImages()
    } else {
      toast('删除失败: ' + (data.msg || '未知错误'))
    }
  } catch (e) {
    toast('删除失败: ' + e.message)
  }
}

// 图片分类要求映射（与后端保持一致）
const CATEGORY_REQUIREMENTS_MAP = {
  carousel: { size: '750×560px', fileSize: '建议 < 500KB', format: 'JPG/PNG', desc: '轮播图区域（约42%屏幕高度），横向比例 1.34:1' },
  welfare: { size: '367×293px', fileSize: '建议 < 150KB', format: 'PNG（透明背景）', desc: '福利中心图标（约22%屏幕高度，左侧）' },
  rank: { size: '367×293px', fileSize: '建议 < 150KB', format: 'PNG（透明背景）', desc: '排行榜图标（约22%屏幕高度，右侧）' },
  fanfare: { size: '750×293px', fileSize: '建议 < 300KB', format: 'JPG/PNG', desc: '一番赏展示图（约22%屏幕高度），横向比例 2.56:1' },
  nav_background: { size: '750×150px（@2x）或 1125×225px（@3x）', fileSize: '建议 < 250KB', format: 'PNG/JPG', desc: '导航栏背景图（全屏宽度，高度150px@2x），按钮图标（110×110px）将叠加在此背景上。推荐750×150px' },
  nav_home_1: { size: '110×110px（@2x）或 220×220px（@3x）', fileSize: '建议 < 40KB', format: 'PNG（透明背景）', desc: '底部导航-首页（未选中状态），推荐110×110px' },
  nav_home_2: { size: '110×110px（@2x）或 220×220px（@3x）', fileSize: '建议 < 40KB', format: 'PNG（透明背景）', desc: '底部导航-首页（选中状态），推荐110×110px' },
  nav_fanfare_1: { size: '110×110px（@2x）或 220×220px（@3x）', fileSize: '建议 < 40KB', format: 'PNG（透明背景）', desc: '底部导航-一番赏（未选中状态），推荐110×110px' },
  nav_fanfare_2: { size: '110×110px（@2x）或 220×220px（@3x）', fileSize: '建议 < 40KB', format: 'PNG（透明背景）', desc: '底部导航-一番赏（选中状态），推荐110×110px' },
  nav_infinite_1: { size: '110×110px（@2x）或 220×220px（@3x）', fileSize: '建议 < 40KB', format: 'PNG（透明背景）', desc: '底部导航-无限赏（未选中状态），推荐110×110px' },
  nav_infinite_2: { size: '110×110px（@2x）或 220×220px（@3x）', fileSize: '建议 < 40KB', format: 'PNG（透明背景）', desc: '底部导航-无限赏（选中状态），推荐110×110px' },
  nav_mine_1: { size: '110×110px（@2x）或 220×220px（@3x）', fileSize: '建议 < 40KB', format: 'PNG（透明背景）', desc: '底部导航-我的（未选中状态），推荐110×110px' },
  nav_mine_2: { size: '110×110px（@2x）或 220×220px（@3x）', fileSize: '建议 < 40KB', format: 'PNG（透明背景）', desc: '底部导航-我的（选中状态），推荐110×110px' }
}

// 从分类名称直接显示图片要求（立即显示，不等待API）
function displayImageRequirementsFromCategory(category) {
  if (!category) {
    console.warn('分类为空，无法显示要求')
    return
  }
  const requirements = CATEGORY_REQUIREMENTS_MAP[category]
  if (!requirements) {
    console.warn('未找到分类要求:', category)
    return
  }
  console.log('displayImageRequirementsFromCategory - 显示分类要求:', category, requirements)
  displayImageRequirements(requirements, category)
}

// 显示图片要求
function displayImageRequirements(requirements, fallbackCategory) {
  console.log('=== displayImageRequirements 调用 ===', { requirements, fallbackCategory })
  const container = document.getElementById('imageRequirements')
  const content = document.getElementById('requirementsContent')
  
  console.log('容器查找结果:', { container: !!container, content: !!content })
  
  if (!container || !content) {
    console.error('❌ 图片要求容器未找到!', { container: !!container, content: !!content })
    return
  }
  
  console.log('容器当前状态:', {
    display: container.style.display,
    visibility: container.style.visibility,
    opacity: container.style.opacity,
    computedDisplay: window.getComputedStyle(container).display
  })
  
  // 如果requirements为空，尝试使用本地映射作为兜底
  if (!requirements && fallbackCategory) {
    console.log('⚠️ requirements为空，使用本地映射作为兜底:', fallbackCategory)
    requirements = CATEGORY_REQUIREMENTS_MAP[fallbackCategory]
    console.log('✅ 本地映射结果:', requirements)
  }
  
  if (!requirements) {
    console.error('❌ 最终requirements为空，隐藏提示', { 
      fallbackCategory, 
      hasLocalMap: !!CATEGORY_REQUIREMENTS_MAP[fallbackCategory],
      localMapValue: CATEGORY_REQUIREMENTS_MAP[fallbackCategory]
    })
    container.style.display = 'none'
    return
  }
  
  // 强制显示，使用 !important 确保不被其他样式覆盖
  container.style.display = 'block'
  container.style.visibility = 'visible'
  container.style.opacity = '1'
  console.log('✅ 图片要求已设置显示', {
    requirements,
    display: container.style.display,
    visibility: container.style.visibility,
    opacity: container.style.opacity
  })
  
  // 使用更明显的样式，确保在深色模式下也可见
  content.innerHTML = `
    <div style="padding: 6px 8px; background: rgba(255,255,255,0.9); border-radius: 4px; margin-bottom: 6px;">
      <span style="color: #1976D2; font-weight: 600;">尺寸要求：</span>
      <span style="color: #333; font-weight: 500;">${requirements.size || '无限制'}</span>
    </div>
    <div style="padding: 6px 8px; background: rgba(255,255,255,0.9); border-radius: 4px; margin-bottom: 6px;">
      <span style="color: #1976D2; font-weight: 600;">文件大小：</span>
      <span style="color: #333; font-weight: 500;">${requirements.fileSize || '无限制'}</span>
    </div>
    <div style="padding: 6px 8px; background: rgba(255,255,255,0.9); border-radius: 4px; margin-bottom: 6px;">
      <span style="color: #1976D2; font-weight: 600;">文件格式：</span>
      <span style="color: #333; font-weight: 500;">${requirements.format || 'JPG/PNG'}</span>
    </div>
    ${requirements.desc ? `
    <div style="padding: 8px; background: rgba(255,255,255,0.9); border-radius: 4px; grid-column: 1/-1; margin-top: 4px;">
      <span style="color: #1976D2; font-weight: 600;">说明：</span>
      <span style="color: #333;">${requirements.desc}</span>
    </div>
    ` : ''}
  `
  
  console.log('图片要求已显示:', requirements)
}

// 预览首页
function previewHome() {
  const mask = document.getElementById('homePreviewMask')
  const frame = document.getElementById('homePreviewFrame')
  if (!mask || !frame) return

  // 使用管理端的预览页面
  const { baseUrl } = cfg()
  const origin = window.location.origin
  const apiPath = baseUrl.replace(origin, '') || '/api'
  
  // 预览页面URL
  const previewUrl = origin.replace(apiPath, '') + '/admin/home-preview.html'
  
  frame.src = previewUrl + '?t=' + Date.now()
  mask.style.display = 'flex'
  
  // 监听iframe加载完成
  frame.onload = () => {
    // 可以通过postMessage与预览页面通信
    console.log('首页预览加载完成')
  }
}

// 图片管理事件绑定
document.addEventListener('DOMContentLoaded', () => {
  // 分类切换
  const imgCategorySelect = document.getElementById('imgCategory')
  if (imgCategorySelect) {
    imgCategorySelect.onchange = () => {
      imageCategory = imgCategorySelect.value
      // 立即显示图片要求（不等待加载完成）
      displayImageRequirementsFromCategory(imageCategory)
      loadImages()
    }
    // 初始化时也显示要求
    if (imgCategorySelect.value) {
      displayImageRequirementsFromCategory(imgCategorySelect.value)
    }
  }

  // 刷新列表
  const btnLoadImages = document.getElementById('btnLoadImages')
  if (btnLoadImages) {
    btnLoadImages.onclick = loadImages
  }

  // 上传图片（根据分类决定是否多选）
  const btnUploadImage = document.getElementById('btnUploadImage')
  if (btnUploadImage) {
    btnUploadImage.onclick = () => {
      // 如果当前分类支持多选（如轮播区），则允许多选；否则单选
      const allowMultiple = imageCategory === 'carousel' || multiSelectMode
      selectFiles(allowMultiple)
    }
  }

  // 批量上传
  const btnBatchUpload = document.getElementById('btnBatchUpload')
  if (btnBatchUpload) {
    btnBatchUpload.onclick = () => selectFiles(true)
  }

  // 批量选中
  const btnBatchSelect = document.getElementById('btnBatchSelect')
  if (btnBatchSelect) {
    btnBatchSelect.onclick = () => batchSelect(true)
  }

  // 批量取消
  const btnBatchUnselect = document.getElementById('btnBatchUnselect')
  if (btnBatchUnselect) {
    btnBatchUnselect.onclick = () => batchSelect(false)
  }

  // 确认上传
  const btnConfirmUpload = document.getElementById('btnConfirmUpload')
  if (btnConfirmUpload) {
    btnConfirmUpload.onclick = confirmUpload
  }

  // 取消上传
  const btnCancelUpload = document.getElementById('btnCancelUpload')
  if (btnCancelUpload) {
    btnCancelUpload.onclick = cancelUpload
  }

  // 预览首页
  const btnPreviewHome = document.getElementById('btnPreviewHome')
  if (btnPreviewHome) {
    btnPreviewHome.onclick = previewHome
  }

  // 关闭预览
  const closeHomePreview = document.getElementById('closeHomePreview')
  if (closeHomePreview) {
    closeHomePreview.onclick = () => {
      const mask = document.getElementById('homePreviewMask')
      if (mask) mask.style.display = 'none'
    }
  }

  // 标签切换
  const tabButtons = document.querySelectorAll('.tab')
  tabButtons.forEach(btn => {
    btn.addEventListener('click', () => {
      const targetTab = btn.dataset.tab
      if (!targetTab) return
      
      // 移除所有tab和panel的active状态
      tabButtons.forEach(b => b.classList.remove('active'))
      document.querySelectorAll('.panel').forEach(p => p.classList.remove('active'))
      
      // 激活当前tab和对应的panel
      btn.classList.add('active')
      const panel = document.getElementById(`tab-${targetTab}`)
      if (panel) {
        panel.classList.add('active')
      }
      
      // 特殊处理：切换到图片管理时加载图片列表和显示要求
      if (targetTab === 'images') {
        const imgCategorySelect = document.getElementById('imgCategory')
        if (imgCategorySelect && imgCategorySelect.value) {
          displayImageRequirementsFromCategory(imgCategorySelect.value)
        }
        loadImages()
      }
      
      // 特殊处理：切换到系统设置时加载已保存的配置
      if (targetTab === 'settings') {
        const baseUrlInput = document.getElementById('baseUrl')
        const adminTokenInput = document.getElementById('adminToken')
        if (baseUrlInput) {
          baseUrlInput.value = localStorage.getItem('admin.baseUrl') || ''
        }
        if (adminTokenInput) {
          adminTokenInput.value = localStorage.getItem('admin.token') || ''
        }
      }
    })
  })
  
  // 连接设置：保存配置
  const saveCfgBtn = document.getElementById('saveCfg')
  if (saveCfgBtn) {
    saveCfgBtn.addEventListener('click', () => {
      const baseUrl = document.getElementById('baseUrl')?.value?.trim() || ''
      const token = document.getElementById('adminToken')?.value?.trim() || ''
      localStorage.setItem('admin.baseUrl', baseUrl)
      localStorage.setItem('admin.token', token)
      const msgEl = document.getElementById('cfgMsg')
      if (msgEl) {
        msgEl.textContent = '已保存'
        setTimeout(() => { msgEl.textContent = '' }, 2000)
      }
      toast('配置已保存')
    })
  }
  
  // 主题切换
  const themeToggleBtn = document.getElementById('themeToggle')
  if (themeToggleBtn) {
    themeToggleBtn.addEventListener('click', () => {
      document.body.classList.toggle('dark')
      const isDark = document.body.classList.contains('dark')
      localStorage.setItem('theme', isDark ? 'dark' : 'light')
    })
    // 初始化主题
    const savedTheme = localStorage.getItem('theme')
    if (savedTheme === 'dark' || (!savedTheme && window.matchMedia('(prefers-color-scheme: dark)').matches)) {
      document.body.classList.add('dark')
    }
  }

  // ===== 福利活动管理 =====
  let welfareActivityPage = 0, welfareActivitySize = 10
  async function loadWelfareActivities() {
    const q = (document.getElementById('qWelfareActivity')?.value || '').trim()
    const type = document.getElementById('qWelfareType')?.value || ''
    const status = document.getElementById('qWelfareStatus')?.value
    let url = `/admin/welfare/activities?page=${welfareActivityPage}&size=${welfareActivitySize}`
    if (q) url += `&q=${encodeURIComponent(q)}`
    if (type) url += `&type=${encodeURIComponent(type)}`
    if (status) url += `&status=${status}`
    const data = await http(url)
    const tbody = document.querySelector('#tblWelfareActivities tbody')
    if (!tbody) return
    tbody.innerHTML = ''
    ;(data.content || []).forEach(a => {
      const tr = document.createElement('tr')
      const typeText = a.type === 'recharge' ? '充值福利' : a.type === 'invite' ? '邀请福利' : a.type || ''
      const statusText = a.status === 1 ? '进行中' : a.status === 0 ? '已结束' : a.status === 2 ? '已关闭' : ''
      tr.innerHTML = `<td><input type="checkbox" class="rowChk" data-id="${a.id}"/></td><td>${a.id||''}</td><td>${a.title||''}</td><td>${typeText}</td><td>${statusText}</td>
        <td class="actions">
          <button data-id="${a.id}" class="edit-welfare-activity">编辑</button>
          <button data-id="${a.id}" class="del-welfare-activity">删除</button>
        </td>`
      tbody.appendChild(tr)
    })
    const all = document.getElementById('chkAllWelfareActivities')
    if (all) all.onclick = (e) => { document.querySelectorAll('#tblWelfareActivities .rowChk').forEach(c => c.checked = e.target.checked) }
    document.getElementById('welfareActivityPageInfo').textContent = `第 ${welfareActivityPage+1} 页 / 共 ${Math.max(1, Math.ceil((data.totalElements||0)/welfareActivitySize))} 页`
  }

  document.getElementById('btnLoadWelfareActivities')?.addEventListener('click', () => { welfareActivityPage = 0; loadWelfareActivities() })
  document.getElementById('qWelfareActivity')?.addEventListener('input', () => { welfareActivityPage = 0; loadWelfareActivities() })
  document.getElementById('qWelfareType')?.addEventListener('change', () => { welfareActivityPage = 0; loadWelfareActivities() })
  document.getElementById('qWelfareStatus')?.addEventListener('change', () => { welfareActivityPage = 0; loadWelfareActivities() })
  document.getElementById('btnCreateWelfareActivity')?.addEventListener('click', async () => {
    const body = await openModalForm('新建福利活动', [
      { key: 'title', label: '标题', type: 'text', required: true, maxlength: 100 },
      { key: 'type', label: '类型', type: 'select', options: [
        { value: 'recharge', label: '充值福利' },
        { value: 'invite', label: '邀请福利' }
      ], required: true },
      { key: 'description', label: '描述/规则', type: 'textarea', placeholder: '活动描述和规则说明' },
      { key: 'ruleConfig', label: '规则配置(JSON)', type: 'textarea', placeholder: '{"threshold": 100} 或 {"inviteCount": 3}' },
      { key: 'coverImage', label: '封面图片URL', type: 'url', maxlength: 500 },
      { key: 'status', label: '状态', type: 'select', options: [
        { value: 1, label: '进行中' },
        { value: 0, label: '已结束' },
        { value: 2, label: '已关闭' }
      ], value: 1 },
      { key: 'sortOrder', label: '排序', type: 'number', value: 0 }
    ])
    if (!body) return
    try {
      if (body.ruleConfig) {
        try { JSON.parse(body.ruleConfig) } catch { throw new Error('规则配置必须是有效的JSON') }
      }
      if (body.sortOrder) body.sortOrder = parseInt(body.sortOrder) || 0
      if (body.status) body.status = parseInt(body.status) || 1
      await http('/admin/welfare/activities', { method: 'POST', body: JSON.stringify(body) })
      toast('创建成功')
      await loadWelfareActivities()
    } catch (e) {
      toast('创建失败: ' + (e.message || '未知错误'))
    }
  })
  document.getElementById('welfareActivityPrev')?.addEventListener('click', () => { if (welfareActivityPage > 0) { welfareActivityPage--; loadWelfareActivities() } })
  document.getElementById('welfareActivityNext')?.addEventListener('click', () => { welfareActivityPage++; loadWelfareActivities() })
  document.querySelector('#tblWelfareActivities')?.addEventListener('click', async (e) => {
    if (e.target.classList.contains('edit-welfare-activity')) {
      const id = e.target.dataset.id
      const data = await http(`/admin/welfare/activities/${id}`)
      const body = await openModalForm('编辑福利活动', [
        { key: 'title', label: '标题', type: 'text', required: true, value: data.title || '', maxlength: 100 },
        { key: 'type', label: '类型', type: 'select', options: [
          { value: 'recharge', label: '充值福利' },
          { value: 'invite', label: '邀请福利' }
        ], value: data.type || '', required: true },
        { key: 'description', label: '描述/规则', type: 'textarea', value: data.description || '', placeholder: '活动描述和规则说明' },
        { key: 'ruleConfig', label: '规则配置(JSON)', type: 'textarea', value: data.ruleConfig || '', placeholder: '{"threshold": 100} 或 {"inviteCount": 3}' },
        { key: 'coverImage', label: '封面图片URL', type: 'url', value: data.coverImage || '', maxlength: 500 },
        { key: 'status', label: '状态', type: 'select', options: [
          { value: 1, label: '进行中' },
          { value: 0, label: '已结束' },
          { value: 2, label: '已关闭' }
        ], value: data.status || 1 },
        { key: 'sortOrder', label: '排序', type: 'number', value: data.sortOrder || 0 }
      ])
      if (!body) return
      try {
        if (body.ruleConfig) {
          try { JSON.parse(body.ruleConfig) } catch { throw new Error('规则配置必须是有效的JSON') }
        }
        if (body.sortOrder) body.sortOrder = parseInt(body.sortOrder) || 0
        if (body.status) body.status = parseInt(body.status) || 1
        await http(`/admin/welfare/activities/${id}`, { method: 'PUT', body: JSON.stringify(body) })
        toast('更新成功')
        await loadWelfareActivities()
      } catch (e) {
        toast('更新失败: ' + (e.message || '未知错误'))
      }
    } else if (e.target.classList.contains('del-welfare-activity')) {
      if (!confirm('确定删除？')) return
      const id = e.target.dataset.id
      try {
        await http(`/admin/welfare/activities/${id}`, { method: 'DELETE' })
        toast('删除成功')
        await loadWelfareActivities()
      } catch (e) {
        toast('删除失败: ' + (e.message || '未知错误'))
      }
    }
  })

  // ===== 福利商城管理 =====
  let mallItemPage = 0, mallItemSize = 10
  async function loadMallItems() {
    const q = (document.getElementById('qMallItem')?.value || '').trim()
    const status = document.getElementById('qMallStatus')?.value
    let url = `/admin/welfare/mall-items?page=${mallItemPage}&size=${mallItemSize}`
    if (q) url += `&q=${encodeURIComponent(q)}`
    if (status) url += `&status=${status}`
    const data = await http(url)
    const tbody = document.querySelector('#tblMallItems tbody')
    if (!tbody) return
    tbody.innerHTML = ''
    ;(data.content || []).forEach(m => {
      const tr = document.createElement('tr')
      const statusText = m.status === 1 ? '上架' : '下架'
      tr.innerHTML = `<td><input type="checkbox" class="rowChk" data-id="${m.id}"/></td><td>${m.id||''}</td><td>${m.name||''}</td><td>${m.priceCoin||0}</td><td>${m.pricePoints||0}</td><td>${m.stock === 0 ? '不限' : (m.stock - (m.soldCount||0))}</td><td>${statusText}</td>
        <td class="actions">
          <button data-id="${m.id}" class="edit-mall-item">编辑</button>
          <button data-id="${m.id}" class="del-mall-item">删除</button>
        </td>`
      tbody.appendChild(tr)
    })
    const all = document.getElementById('chkAllMallItems')
    if (all) all.onclick = (e) => { document.querySelectorAll('#tblMallItems .rowChk').forEach(c => c.checked = e.target.checked) }
    document.getElementById('mallItemPageInfo').textContent = `第 ${mallItemPage+1} 页 / 共 ${Math.max(1, Math.ceil((data.totalElements||0)/mallItemSize))} 页`
  }

  document.getElementById('btnLoadMallItems')?.addEventListener('click', () => { mallItemPage = 0; loadMallItems() })
  document.getElementById('qMallItem')?.addEventListener('input', () => { mallItemPage = 0; loadMallItems() })
  document.getElementById('qMallStatus')?.addEventListener('change', () => { mallItemPage = 0; loadMallItems() })
  document.getElementById('btnCreateMallItem')?.addEventListener('click', async () => {
    const body = await openModalForm('新建商品', [
      { key: 'name', label: '名称', type: 'text', required: true, maxlength: 100 },
      { key: 'description', label: '描述', type: 'textarea', placeholder: '商品描述' },
      { key: 'imageUrl', label: '图片URL', type: 'url', maxlength: 500 },
      { key: 'priceCoin', label: '价格(妖气币)', type: 'number', value: 0, min: 0 },
      { key: 'pricePoints', label: '价格(积分)', type: 'number', value: 0, min: 0 },
      { key: 'stock', label: '库存(0=不限)', type: 'number', value: 0, min: 0 },
      { key: 'status', label: '状态', type: 'select', options: [
        { value: 1, label: '上架' },
        { value: 0, label: '下架' }
      ], value: 1 },
      { key: 'sortOrder', label: '排序', type: 'number', value: 0 }
    ])
    if (!body) return
    try {
      if (body.priceCoin) body.priceCoin = parseInt(body.priceCoin) || 0
      if (body.pricePoints) body.pricePoints = parseInt(body.pricePoints) || 0
      if (body.stock) body.stock = parseInt(body.stock) || 0
      if (body.sortOrder) body.sortOrder = parseInt(body.sortOrder) || 0
      if (body.status) body.status = parseInt(body.status) || 1
      await http('/admin/welfare/mall-items', { method: 'POST', body: JSON.stringify(body) })
      toast('创建成功')
      await loadMallItems()
    } catch (e) {
      toast('创建失败: ' + (e.message || '未知错误'))
    }
  })
  document.getElementById('mallItemPrev')?.addEventListener('click', () => { if (mallItemPage > 0) { mallItemPage--; loadMallItems() } })
  document.getElementById('mallItemNext')?.addEventListener('click', () => { mallItemPage++; loadMallItems() })
  document.querySelector('#tblMallItems')?.addEventListener('click', async (e) => {
    if (e.target.classList.contains('edit-mall-item')) {
      const id = e.target.dataset.id
      const data = await http(`/admin/welfare/mall-items/${id}`)
      const body = await openModalForm('编辑商品', [
        { key: 'name', label: '名称', type: 'text', required: true, value: data.name || '', maxlength: 100 },
        { key: 'description', label: '描述', type: 'textarea', value: data.description || '', placeholder: '商品描述' },
        { key: 'imageUrl', label: '图片URL', type: 'url', value: data.imageUrl || '', maxlength: 500 },
        { key: 'priceCoin', label: '价格(妖气币)', type: 'number', value: data.priceCoin || 0, min: 0 },
        { key: 'pricePoints', label: '价格(积分)', type: 'number', value: data.pricePoints || 0, min: 0 },
        { key: 'stock', label: '库存(0=不限)', type: 'number', value: data.stock || 0, min: 0 },
        { key: 'status', label: '状态', type: 'select', options: [
          { value: 1, label: '上架' },
          { value: 0, label: '下架' }
        ], value: data.status || 1 },
        { key: 'sortOrder', label: '排序', type: 'number', value: data.sortOrder || 0 }
      ])
      if (!body) return
      try {
        if (body.priceCoin) body.priceCoin = parseInt(body.priceCoin) || 0
        if (body.pricePoints) body.pricePoints = parseInt(body.pricePoints) || 0
        if (body.stock) body.stock = parseInt(body.stock) || 0
        if (body.sortOrder) body.sortOrder = parseInt(body.sortOrder) || 0
        if (body.status) body.status = parseInt(body.status) || 1
        await http(`/admin/welfare/mall-items/${id}`, { method: 'PUT', body: JSON.stringify(body) })
        toast('更新成功')
        await loadMallItems()
      } catch (e) {
        toast('更新失败: ' + (e.message || '未知错误'))
      }
    } else if (e.target.classList.contains('del-mall-item')) {
      if (!confirm('确定删除？')) return
      const id = e.target.dataset.id
      try {
        await http(`/admin/welfare/mall-items/${id}`, { method: 'DELETE' })
        toast('删除成功')
        await loadMallItems()
      } catch (e) {
        toast('删除失败: ' + (e.message || '未知错误'))
      }
    }
  })
})

// 将函数暴露到全局，供HTML调用
window.deleteImage = deleteImage
window.removePendingUpload = removePendingUpload
window.previewImage = previewImage
window.toggleImageSelection = toggleImageSelection
window.getFullImageUrl = getFullImageUrl

// ===== UX helpers =====
function setLoading(on){ document.getElementById('loadingMask').style.display = on?'flex':'none' }
let toastTimer
function toast(msg){
  const el = document.getElementById('toast')
  el.textContent = msg
  el.style.display = 'block'
  clearTimeout(toastTimer)
  toastTimer = setTimeout(()=>{ el.style.display='none' }, 1800)
}


