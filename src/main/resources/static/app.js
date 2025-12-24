// Minimal front-end JS to interact with API
const API_BASE = '/api';
let TOKEN = null;

// global load marker and error handler for easier debugging
(function(){
  try{
    console.log('app.js loaded');
    window.addEventListener('error', function(e){
      try{ console.error('Unhandled JS error', e.message, e.error); alert('前端发生错误：' + e.message); }catch(ignore){}
    });
  }catch(e){/* ignore */}

  // Defensive stubs to avoid ReferenceError from inline onclick if functions aren't yet initialized
  try{
    window.adminFetchOrders = window.adminFetchOrders || function(){ console.warn('adminFetchOrders not ready'); };
    window.adminFetchProducts = window.adminFetchProducts || function(){ console.warn('adminFetchProducts not ready'); };
    window.adminSetStock = window.adminSetStock || function(){ console.warn('adminSetStock not ready'); };
    window.adminToggleActive = window.adminToggleActive || function(){ console.warn('adminToggleActive not ready'); };
    window.adminDeleteProduct = window.adminDeleteProduct || function(){ console.warn('adminDeleteProduct not ready'); };
    window.adminFetchCustomers = window.adminFetchCustomers || function(){ console.warn('adminFetchCustomers not ready'); };
    window.adminFetchLogs = window.adminFetchLogs || function(){ console.warn('adminFetchLogs not ready'); };
    window.adminSalesReport = window.adminSalesReport || function(){ console.warn('adminSalesReport not ready'); };
    window.createProduct = window.createProduct || function(){ console.warn('createProduct not ready'); };
    window.adminViewOrderDetail = window.adminViewOrderDetail || function(){ console.warn('adminViewOrderDetail not ready'); };
    window.adminUpdateOrderStatus = window.adminUpdateOrderStatus || function(){ console.warn('adminUpdateOrderStatus not ready'); };
    window.isAdmin = window.isAdmin || function(){ console.warn('isAdmin not ready'); };
    window.apiNoAlert = window.apiNoAlert || function(){ console.warn('apiNoAlert not ready'); };
  }catch(e){/* ignore */}
})();

function setToken(t){ TOKEN = t; localStorage.setItem('token', t); document.dispatchEvent(new Event('auth-changed')); }
function getToken(){ if(TOKEN) return TOKEN; const t = localStorage.getItem('token'); TOKEN = t; return t; }

async function api(path, opts={}){
  try{
    const headers = opts.headers || {};
    headers['Content-Type'] = 'application/json';
    const token = getToken();
    if(token) headers['Authorization'] = 'Bearer '+token;
    const res = await fetch(API_BASE+path, {...opts, headers, credentials: 'include'});
    if(res.status===401) { alert('未授权，请先登录'); }
    if(!res.ok){
      let t = '';
      try{ 
        // 检查响应体是否已被读取
        if(!res.bodyUsed) {
          t = await res.text(); 
        } else {
          t = 'Response body already read';
        }
      }catch(e){
        t = 'Error reading response';
      }
      console.error('API error', API_BASE+path, res.status, t);
    }
    return res;
  }catch(e){
    console.error('api helper failed', e);
    alert('网络或脚本错误：' + (e && e.message ? e.message : e));
    throw e;
  }
}

// 用于权限检查的API函数，不自动弹出警告
async function apiNoAlert(path, opts={}){
  try{
    const headers = opts.headers || {};
    headers['Content-Type'] = 'application/json';
    const token = getToken();
    if(token) headers['Authorization'] = 'Bearer '+token;
    const res = await fetch(API_BASE+path, {...opts, headers});
    if(!res.ok){
      try{ 
        // 检查响应体是否已被读取
        if(!res.bodyUsed) {
          await res.text(); // consume the body to avoid issues
        }
      }catch(e){
        // ignore error when consuming response body
      }
    }
    return res;
  }catch(e){
    console.error('apiNoAlert helper failed', e);
    throw e;
  }
}

// Small retry wrapper to handle transient network errors (useful for admin list fetches)
async function apiWithRetry(path, opts={}, retries=2, delayMs=400){
  let attempt = 0;
  while(true){
    try{
      return await api(path, opts);
    }catch(e){
      attempt++;
      if(attempt>retries){
        throw e;
      }
      console.warn('apiWithRetry attempt', attempt, 'failed for', path, e);
      // small backoff
      await new Promise(r => setTimeout(r, delayMs));
      delayMs *= 1.5;
    }
  }
}

// CART - localStorage based
function getCart(){
  try{ return JSON.parse(localStorage.getItem('cart')||'{}'); }catch(e){ console.error('parse cart failed', e); return {}; }
}
function saveCart(cart){ localStorage.setItem('cart', JSON.stringify(cart)); document.dispatchEvent(new Event('cart-changed')); }
function addToCartLocal(productId, qty=1){
  const cart = getCart();
  cart[productId] = (cart[productId]||0) + qty;
  saveCart(cart);
  alert('已加入购物车');
}
function removeFromCart(productId){ const cart = getCart(); delete cart[productId]; saveCart(cart); }
async function cartCount(){ 
  const token = getToken();
  if(token) {
    // 尝试从后端获取购物车数量
    console.log('尝试从后端获取购物车数量');
    try {
      const res = await api('/cart');
      console.log('后端购物车API响应状态：', res.status);
      if(res.ok) {
        const cartData = await res.json();
        console.log('后端购物车数据：', cartData);
        const cartItems = cartData.cart || {};
        const count = Object.values(cartItems).reduce((s,v) => s + v, 0);
        console.log('后端购物车数量：', count);
        return count;
      }
    } catch(e) {
      console.error('Failed to fetch cart from backend', e);
      // 如果后端API失败，回退到本地存储
    }
  }
  // 使用本地购物车
  const cart = getCart(); 
  const localCount = Object.values(cart).reduce((s,v)=>s+v,0);
  console.log('本地购物车数量：', localCount);
  return localCount; 
}

// 同步版本，用于非异步上下文
function cartCountSync(){ 
  const cart = getCart(); 
  return Object.values(cart).reduce((s,v)=>s+v,0); 
}

// product list
async function loadProducts(){
  try{
    const searchInput = document.getElementById('search-q');
    const q = searchInput ? searchInput.value : null;
    const url = q ? '/products?q='+encodeURIComponent(q) : '/products';
    const res = await api(url);
    if(!res.ok){ const grid = document.getElementById('products'); if(grid) grid.innerHTML = '<p>无法加载商品：' + res.status + '</p>'; return; }
    const list = await res.json();
    const grid = document.getElementById('products');
    if(!grid) return;
    grid.innerHTML='';
    list.forEach(p=>{
      const el = document.createElement('div'); el.className='card';
      el.innerHTML = `<h3><a href="product.html?id=${p.id}">${escapeHtml(p.name)}</a></h3><p>${escapeHtml(p.description||'')}</p><div class="controls"><div class="price">¥${p.price}</div><button class="btn" onclick="addToCart(${p.id})">加入购物车</button></div>`;
      grid.appendChild(el);
    });
  }catch(e){
    console.error('loadProducts failed', e);
    const grid = document.getElementById('products'); if(grid) grid.innerHTML = '<p>加载商品时发生错误</p>';
  }
}

function escapeHtml(s){ if(!s) return ''; return s.replace(/[&<>\"]/g, c=>({'&':'&amp;','<':'&lt;','>':'&gt;','\"':'&quot;'}[c])); }

// addToCart - support both local storage and backend session cart
function addToCart(productId){
  console.log('尝试添加商品到购物车，商品ID：', productId);
  const token = getToken();
  console.log('当前用户token：', token ? '已登录' : '未登录');
  if(token) {
    // 使用后端API添加到购物车
    console.log('使用后端API添加到购物车');
    api('/cart/add?productId=' + encodeURIComponent(productId) + '&qty=1', { method: 'POST' }).then(res => {
      console.log('后端API响应状态：', res.status);
      if(res.ok) {
        alert('已加入购物车');
        updateCartBadge();
      } else {
        res.text().then(t => {
          console.log('添加到购物车失败：', t);
          alert('添加到购物车失败：' + t);
        });
      }
    }).catch(e => {
      console.error('addToCart API failed', e);
      // 后端API失败时，回退到本地存储
      addToCartLocal(productId,1);
      alert('已加入购物车（本地模式）');
      updateCartBadge();
    });
  } else {
    // 使用本地购物车存储
    console.log('使用本地购物车存储');
    addToCartLocal(productId,1);
    alert('已加入购物车');
    updateCartBadge();
  }
}

// cart page rendering
async function renderCartPage(){
  try{
    const cartDiv = document.getElementById('cart-list');
    if(!cartDiv) return;
    const token = getToken(); 
    
    // 如果用户已登录，尝试从后端获取购物车数据
    if(token) {
      console.log('用户已登录，尝试从后端获取购物车数据');
      // 后端购物车API
      try {
        const res = await api('/cart');
        console.log('后端购物车API响应状态：', res.status);
        if(res.ok) {
          const cartData = await res.json();
          console.log('后端购物车数据：', cartData);
          const cartItems = cartData.cart || {};
          
          if(Object.keys(cartItems).length === 0){ 
            console.log('后端购物车为空，检查本地购物车是否有数据');
            // 后端购物车为空，检查本地购物车是否有数据
            const localCart = getCart();
            console.log('本地购物车数据：', localCart);
            if(Object.keys(localCart).length > 0) {
              // 本地有购物车数据，询问用户是否同步到后端
              cartDiv.innerHTML = '<p>后端购物车为空，但本地有购物车数据。是否同步到云端购物车？ <button class="btn" onclick="syncLocalCartToBackend()">同步购物车</button></p>';
              return;
            } else {
              cartDiv.innerHTML = '<p>购物车为空</p>'; 
              return; 
            }
          }
          
          // 获取商品详情
          const productsRes = await api('/products');
          if(!productsRes.ok){ cartDiv.innerHTML = '<p>无法加载商品信息</p>'; return; }
          const productsList = await productsRes.json();
          const productsById = {};
          productsList.forEach(p => productsById[p.id] = p);
          
          let html = '<table class="table"><tr><th>商品</th><th>价格</th><th>数量</th><th>小计</th><th>操作</th></tr>';
          let total = 0;
          for(const idStr of Object.keys(cartItems)){
            const id = parseInt(idStr);
            const qty = cartItems[idStr];
            const p = productsById[id];
            if(!p) continue;
            const subtotal = parseFloat(p.price || 0) * qty;
            total += subtotal;
            html += `<tr><td>${escapeHtml(p.name)}</td><td>¥${p.price}</td><td>${qty}</td><td>¥${subtotal.toFixed(2)}</td><td><button class="btn secondary" onclick="removeFromCartAndRender(${id})">移除</button></td></tr>`;
          }
          html += `</table><p style="text-align:right;font-weight:700">总计：¥${total.toFixed(2)}</p>`;
          cartDiv.innerHTML = html;
          return; // 成功从后端获取数据，直接返回
        }
      } catch(e) {
        console.error('Failed to fetch cart from backend', e);
        // 如果后端API失败，回退到本地存储
      }
      
      // 后端API失败或返回错误时，使用本地购物车存储作为备选
      console.log('Using local cart as fallback');
      const cart = getCart();
      console.log('回退到本地购物车，本地购物车数据：', cart);
      if(Object.keys(cart).length===0){ 
        cartDiv.innerHTML = '<p>购物车为空（本地存储）</p>'; 
        return; 
      }
      
      // 加载商品详情
      const res = await api('/products');
      if(!res.ok){ cartDiv.innerHTML = '<p>无法加载商品信息</p>'; return; }
      const list = await res.json();
      const productsById = {}; 
      list.forEach(p=>productsById[p.id]=p);
      
      let html = '<table class="table"><tr><th>商品</th><th>价格</th><th>数量</th><th>小计</th><th>操作</th></tr>';
      let total = 0;
      for(const id of Object.keys(cart)){
        const qty = cart[id]; 
        const p = productsById[id]; 
        if(!p) continue; 
        const subtotal = parseFloat(p.price || 0) * qty; 
        total += subtotal;
        html += `<tr><td>${escapeHtml(p.name)}</td><td>¥${p.price}</td><td>${qty}</td><td>¥${subtotal.toFixed(2)}</td><td><button class="btn secondary" onclick="removeFromCartAndRenderLocal(${id})">移除</button></td></tr>`;
      }
      html += `</table><p style="text-align:right;font-weight:700">总计：¥${total.toFixed(2)}</p>`;
      cartDiv.innerHTML = html;
    } else {
      // 使用本地购物车存储
      const cart = getCart();
      if(Object.keys(cart).length===0){ cartDiv.innerHTML = '<p>购物车为空</p>'; return; }
      // load product details
      const res = await api('/products');
      if(!res.ok){ cartDiv.innerHTML = '<p>无法加载商品信息</p>'; return; }
      const list = await res.json();
      const productsById = {}; list.forEach(p=>productsById[p.id]=p);
      let html = '<table class="table"><tr><th>商品</th><th>价格</th><th>数量</th><th>小计</th><th>操作</th></tr>';
      let total = 0;
      for(const id of Object.keys(cart)){
        const qty = cart[id]; const p = productsById[id]; if(!p) continue; const subtotal = parseFloat(p.price || 0) * qty; total += subtotal;
        html += `<tr><td>${escapeHtml(p.name)}</td><td>¥${p.price}</td><td>${qty}</td><td>¥${subtotal.toFixed(2)}</td><td><button class="btn secondary" onclick="removeFromCartAndRenderLocal(${id})">移除</button></td></tr>`;
      }
      html += `</table><p style="text-align:right;font-weight:700">总计：¥${total.toFixed(2)}</p>`;
      cartDiv.innerHTML = html;
    }
  }catch(e){ console.error('renderCartPage failed', e); const cartDiv = document.getElementById('cart-list'); if(cartDiv) cartDiv.innerHTML = '<p>渲染购物车时出错</p>'; }
}

function removeFromCartAndRenderLocal(id){ removeFromCart(id); renderCartPage(); updateCartBadge(); }

// 同步本地购物车到后端
async function syncLocalCartToBackend() {
  const localCart = getCart();
  if(Object.keys(localCart).length === 0) {
    alert('本地购物车为空，无需同步');
    return;
  }
  
  // 遍历本地购物车，逐个添加到后端
  for(const productIdStr in localCart) {
    const qty = localCart[productIdStr];
    const productId = parseInt(productIdStr);
    try {
      const res = await api('/cart/add?productId=' + productId + '&qty=' + qty, { method: 'POST' });
      if(!res.ok) {
        console.error('同步商品到后端失败：', productId);
      }
    } catch(e) {
      console.error('同步商品到后端时出错：', e);
    }
  }
  
  // 同步完成后清空本地购物车并重新渲染
  localStorage.removeItem('cart');
  alert('购物车已同步到云端');
  renderCartPage();
  updateCartBadge();
}

function removeFromCartAndRender(id){ 
  const token = getToken();
  if(token) {
    // 调用后端API从购物车中移除商品
    api(`/cart/${id}`, { method: 'DELETE' }).then(() => {
      renderCartPage();
      updateCartBadge();
    });
  } else {
    // 使用本地存储
    removeFromCart(id); 
    renderCartPage(); 
    updateCartBadge(); 
  }
}

// checkout using backend cart API
async function checkoutCart(){
  try{
    const token = getToken(); 
    if(!token){ 
      alert('请先登录'); 
      window.location.href='login.html'; 
      return; 
    }
    
    // 使用后端购物车API进行结算
    const res = await api('/cart/checkout', { method:'POST' });
    if(res.ok){ 
      const result = await res.json(); 
      if(result.orderId) {
        alert('下单成功，订单号：' + result.orderId); 
        // 清空本地购物车存储（如果存在）
        localStorage.removeItem('cart'); 
        renderCartPage(); 
        updateCartBadge(); 
      } else {
        alert('下单失败：' + (result.error || '未知错误')); 
      }
    }
    else { 
      const t = await res.text(); 
      alert('下单失败：' + t); 
    }
  }catch(e){ 
    console.error('checkoutCart failed', e); 
    alert('下单时出现错误'); 
  }
}

// auth
async function doLogin(){
  try{
    const email = document.getElementById('email').value;
    const pwd = document.getElementById('password').value;
    const res = await fetch('/api/auth/login',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({email, password:pwd})});
    if(!res.ok){ alert('登录失败'); return; }
    const j = await res.json(); setToken(j.token); alert('登录成功'); 
    
    // 登录成功后，检查本地购物车是否有数据，如有则同步到后端
    const localCart = getCart();
    if(Object.keys(localCart).length > 0) {
      if(confirm('检测到本地购物车有商品，是否同步到云端购物车？')) {
        await syncLocalCartToBackend();
      } else {
        // 如果用户选择不同步，清空本地购物车以避免混淆
        localStorage.removeItem('cart');
      }
    }
    
    updateUser(); updateCartBadge(); window.location.href = 'index.html';
  }catch(e){ console.error('doLogin failed', e); alert('登录时发生错误'); }
}

async function doRegister(){
  try{
    const name = document.getElementById('name').value;
    const email = document.getElementById('email').value;
    const pwd = document.getElementById('password').value;
    const confirmPwd = document.getElementById('confirmPassword').value;
    
    if (!name || !email || !pwd) {
      alert('请填写所有字段');
      return;
    }
    
    if (pwd !== confirmPwd) {
      alert('两次输入的密码不一致');
      return;
    }
    
    if (pwd.length < 6) {
      alert('密码长度至少为6位');
      return;
    }
    
    const res = await fetch('/api/auth/register',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({name, email, password:pwd})});
    if(!res.ok){ 
      const errorText = await res.text();
      alert('注册失败: ' + errorText); 
      return; 
    }
    const j = await res.json(); 
    alert('注册成功！'); 
    
    // 询问用户是直接登录还是返回首页
    if (confirm('注册成功！是否现在登录？')) {
      window.location.href = 'login.html';
    } else {
      window.location.href = 'index.html';
    }
  }catch(e){ 
    console.error('doRegister failed', e); 
    alert('注册时发生错误'); 
  }
}

function logout(){ 
  // 询问用户是否将购物车内容保存到本地（如果当前使用的是后端购物车）
  if(getToken()) {
    // 用户当前使用后端购物车，询问是否保存到本地
    if(confirm('登出后购物车内容将不会保存，是否继续？')) {
      localStorage.removeItem('token'); 
      TOKEN=null; 
      document.dispatchEvent(new Event('auth-changed')); 
    }
  } else {
    localStorage.removeItem('token'); 
    TOKEN=null; 
    document.dispatchEvent(new Event('auth-changed')); 
  }
}

// 检查用户是否为管理员
async function isAdmin() {
  try {
    const token = getToken();
    if (!token) {
      return false; // 未登录，肯定不是管理员
    }
    
    // 尝试访问需要管理员权限的API来验证权限，不显示警告
    const res = await apiNoAlert('/admin/orders', { method: 'GET' });
    
    // 如果是401未授权或403禁止访问，则不是管理员
    if (res.status === 401 || res.status === 403) {
      return false;
    }
    
    // 如果请求成功，则用户是管理员
    return res.ok;
  } catch (e) {
    console.error('检查管理员权限失败', e);
    return false;
  }
}

// orders - quick buy sample
async function placeOrder(){
  try{
    const token = getToken(); if(!token){ alert('需要先登录'); return; }
    const body = { items: [{ productId: 1, quantity: 1 }] };
    const res = await api('/orders',{method:'POST',body:JSON.stringify(body)});
    if(res.ok){ const j = await res.json(); alert('订单已创建: '+j.id); } else { const t = await res.text(); alert('下单失败: '+t); }
  }catch(e){ console.error('placeOrder failed', e); alert('下单出错'); }
}

// load user's orders
async function loadMyOrders() {
  try {
    const token = getToken(); 
    if (!token) { 
      alert('需要先登录'); 
      window.location.href = 'login.html';
      return; 
    }
    
    const res = await api('/orders');
    if (!res.ok) {
      document.getElementById('orders-area').innerHTML = '<p>获取订单失败</p>';
      const t = await res.text();
      console.error('Failed to fetch orders:', t);
      return;
    }
    
    const orders = await res.json();
    
    if (!orders || orders.length === 0) {
      document.getElementById('orders-area').innerHTML = '<p>暂无订单</p>';
      return;
    }
    
    let html = '<table class="table"><tr><th>订单ID</th><th>状态</th><th>创建时间</th><th>总金额</th><th>操作</th></tr>';
    orders.forEach(order => {
      // 计算订单总金额
      const total = order.items.reduce((sum, item) => {
        return sum + (parseFloat(item.price || 0) * parseInt(item.quantity || 0));
      }, 0);
      
      const createdAt = order.createdAt ? new Date(order.createdAt).toLocaleString() : 'N/A';
      
      html += `<tr>
        <td>${order.id}</td>
        <td>${order.status || 'N/A'}</td>
        <td>${createdAt}</td>
        <td>¥${total.toFixed(2)}</td>
        <td><button class="btn" onclick="viewOrderDetail(${order.id})">查看详情</button></td>
      </tr>`;
    });
    html += '</table>';
    
    document.getElementById('orders-area').innerHTML = html;
  } catch (e) {
    console.error('loadMyOrders failed', e);
    document.getElementById('orders-area').innerHTML = '<p>加载订单时出错</p>';
  }
}

// view order detail
async function viewOrderDetail(orderId) {
  try {
    const token = getToken(); 
    if (!token) { 
      alert('需要先登录'); 
      window.location.href = 'login.html';
      return; 
    }
    
    const res = await api('/orders/' + orderId);
    if (!res.ok) {
      alert('获取订单详情失败');
      const t = await res.text();
      console.error('Failed to fetch order:', t);
      return;
    }
    
    const order = await res.json();
    
    // 计算订单总金额
    const total = order.items.reduce((sum, item) => {
      return sum + (parseFloat(item.price || 0) * parseInt(item.quantity || 0));
    }, 0);
    
    const createdAt = order.createdAt ? new Date(order.createdAt).toLocaleString() : 'N/A';
    
    let itemsHtml = '<table class="table"><tr><th>商品</th><th>单价</th><th>数量</th><th>小计</th></tr>';
    order.items.forEach(item => {
      const subtotal = parseFloat(item.price || 0) * parseInt(item.quantity || 0);
      itemsHtml += `<tr>
        <td>${escapeHtml(item.productName || 'N/A')}</td>
        <td>¥${item.price || '0.00'}</td>
        <td>${item.quantity || 0}</td>
        <td>¥${subtotal.toFixed(2)}</td>
      </tr>`;
    });
    itemsHtml += '</table>';
    
    // 创建订单详情弹窗
    const modal = document.createElement('div');
    modal.className = 'modal';
    modal.style.position = 'fixed';
    modal.style.left = '0';
    modal.style.top = '0';
    modal.style.width = '100%';
    modal.style.height = '100%';
    modal.style.backgroundColor = 'rgba(0,0,0,0.5)';
    modal.style.display = 'flex';
    modal.style.justifyContent = 'center';
    modal.style.alignItems = 'center';
    modal.style.zIndex = '1000';
    
    modal.innerHTML = `
      <div style="background:white; padding:20px; border-radius:5px; width:80%; max-width:600px; max-height:80vh; overflow-y:auto;">
        <h3>订单详情 #${order.id}</h3>
        <p><strong>订单状态：</strong>${order.status || 'N/A'}</p>
        <p><strong>创建时间：</strong>${createdAt}</p>
        <p><strong>总金额：</strong>¥${total.toFixed(2)}</p>
        <div><strong>订单明细：</strong>${itemsHtml}</div>
        <div style="margin-top:15px; text-align:right;">
          <button class="btn secondary" onclick="this.closest('.modal').remove()">关闭</button>
        </div>
      </div>
    `;
    
    document.body.appendChild(modal);
  } catch (e) {
    console.error('viewOrderDetail failed', e);
    alert('查看订单详情时出错');
  }
}

// admin: create product (use admin endpoint)
async function createProduct(){
  try{
    const name = prompt('请输入商品名称'); if(!name) return;
    const data = { name, description: '', price: 9.99, stock: 50, active: true };
    const res = await api('/admin/products', { method:'POST', body: JSON.stringify(data) });
    if(res.ok) { alert('商品已创建'); adminFetchProducts(); } else { const t = await res.text(); alert('创建失败：'+t); }
  }catch(e){ console.error('createProduct failed', e); alert('创建商品时出错'); }
}

// update cart badge in header
async function updateCartBadge(){
  try{
    const ui = document.getElementById('user-info');
    if(!ui) return;
    const token = getToken();
    const count = await cartCount();
    if(token){ ui.innerHTML = `<span class="badge">已登录</span> <button class="btn secondary" onclick="logout()">退出</button> <a class="btn" href="cart.html">购物车(${count})</a>`; }
    else { ui.innerHTML = '<a class="btn" href="login.html">登录</a>'; }
  }catch(e){ console.error('updateCartBadge failed', e); }
}

async function updateUser(){
  try{
    const token = getToken();
    const ui = document.getElementById('user-info');
    if(!ui) return;
    const count = await cartCount();
    if(token){ ui.innerHTML = `<span class="badge">已登录</span> <button class="btn secondary" onclick="logout()">退出</button> <a class="btn" href="cart.html">购物车(${count})</a>`; }
    else { ui.innerHTML = '<a class="btn" href="login.html">登录</a>'; }
  }catch(e){ console.error('updateUser failed', e); }
}

// Admin: product management
async function adminFetchProducts(){
  try{
    const res = await apiWithRetry('/admin/products');
    if(res.ok){ const list = await res.json(); renderAdminArea(renderAdminProductsTable(list)); }
    else { const t = await res.text(); alert('获取商品失败：'+t); }
  }catch(e){ console.error('adminFetchProducts failed', e); alert('获取商品列表出错'); }
}

function renderAdminProductsTable(list){
  if(!list || list.length===0) return '<p>暂无商品</p>';
  let html = '<table class="table"><tr><th>ID</th><th>名称</th><th>库存</th><th>状态</th><th>操作</th></tr>';
  list.forEach(p=>{
    html += `<tr><td>${p.id}</td><td>${escapeHtml(p.name)}</td><td><input style="width:80px" id="stock-${p.id}" type="number" value="${p.stock||0}" /></td><td>${p.active? '上架':'下架'}</td><td><button class="btn" onclick="adminSetStock(${p.id})" id="setstock-${p.id}">更新库存</button> <button class="btn secondary" onclick="adminToggleActive(${p.id},${!p.active})" id="toggle-${p.id}">${p.active? '下架':'上架'}</button> <button class="btn danger" onclick="adminDeleteProduct(${p.id})" id="delete-${p.id}">删除</button></td></tr>`;
  });
  html += '</table>';
  return html;
}

async function adminSetStock(id){
  try{
    const el = document.getElementById('stock-'+id);
    if(!el) return; 
    const v = Number(el.value);
    
    // 输入验证
    if (isNaN(v) || v < 0 || !Number.isInteger(v)) {
      alert('库存数量必须是非负整数');
      el.focus();
      return;
    }
    
    if (!confirm('确定要更新商品 #' + id + ' 的库存数量为 ' + v + ' 吗？')) {
      return;
    }
    
    // 显示加载状态 - 查找所在行并定位对应按钮（按钮在同一行的另一个单元格）
    const row = el.closest('tr');
    const btn = row ? (row.querySelector('#setstock-'+id) || row.querySelector('.btn')) : null;
    const originalText = btn ? btn.innerText : null;
    if(btn){ btn.innerText = '更新中...'; btn.disabled = true; }

    const res = await api('/products/'+id+'/stock?stock='+encodeURIComponent(v), { method: 'PATCH' });
    
    // 恢复按钮状态
    if(btn) {
      btn.innerText = originalText || '更新库存';
      btn.disabled = false;
    }
    
    if(res.ok){ 
      alert('库存已更新'); 
      adminFetchProducts(); 
    } else { 
      let t = '未知错误';
      try { t = await res.text(); } catch(e) {}
      alert('更新失败：'+t); 
    }
  }catch(e){ 
    // 恢复按钮状态
    const el = document.getElementById('stock-'+id);
    if(el) {
      const row = el.closest('tr');
      const btn = row ? (row.querySelector('#setstock-'+id) || row.querySelector('.btn')) : null;
      if(btn) {
        btn.innerText = '更新库存';
        btn.disabled = false;
      }
    }
    console.error('adminSetStock failed', e); 
    alert('更新库存时出错'); 
  }
}

async function adminToggleActive(id, active){
  try{
    const actionText = active ? '上架' : '下架';
    const confirmText = active ? '上架' : '下架';
    if (!confirm('确定要将商品 #' + id + ' ' + confirmText + ' 吗？')) {
      return;
    }
    
    // 获取按钮并显示加载状态 - 按钮位于与 stock input 同一行的其他单元格
    const input = document.querySelector(`#stock-${id}`);
    const row = input ? input.closest('tr') : null;
    const allButtons = row ? row.querySelectorAll('.btn') : [];
    let targetButton;
    for (let btn of allButtons) {
      if (btn.textContent.includes(actionText)) {
        targetButton = btn;
        break;
      }
    }
    
    let originalText;
    if(targetButton) {
      originalText = targetButton.textContent;
      targetButton.textContent = actionText + '中...';
      targetButton.disabled = true;
    }
    
    const res = await api('/products/'+id+'/active?active='+active, { method: 'PATCH' });
    
    // 恢复按钮状态
    if(targetButton) {
      targetButton.textContent = originalText || (active ? '上架' : '下架');
      targetButton.disabled = false;
    }
    
    if(res.ok){ 
      alert(actionText + '成功'); 
      adminFetchProducts(); 
    } else { 
      let t = '未知错误';
      try { t = await res.text(); } catch(e) {}
      alert('操作失败：'+t); 
    }
  }catch(e){ 
    // 恢复按钮状态
    const input = document.querySelector(`#stock-${id}`);
    const row = input ? input.closest('tr') : null;
    const allButtons = row ? row.querySelectorAll('.btn') : [];
    let targetButton;
    for (let btn of allButtons) {
      if (btn.textContent.includes('上架') || btn.textContent.includes('下架')) {
        targetButton = btn;
        break;
      }
    }
    if(targetButton) {
      targetButton.textContent = targetButton.textContent.replace('中...', '');
      targetButton.disabled = false;
    }
    
    console.error('adminToggleActive failed', e); 
    alert('切换上下架时出错'); 
  }
}

// 删除商品
async function adminDeleteProduct(id){
  try{
    if (!confirm('确定要删除商品 #' + id + ' 吗？此操作不可撤销！')) {
      return;
    }
    
    // 获取按钮并显示加载状态 - 按钮位于与 stock input 同一行的其他单元格
    const input = document.querySelector(`#stock-${id}`);
    const row = input ? input.closest('tr') : null;
    const buttons = row ? row.querySelectorAll('.btn') : [];
    let targetButton;
    for (let btn of buttons) {
      if (btn.textContent.includes('删除')) {
        targetButton = btn;
        break;
      }
    }
    
    let originalText;
    if(targetButton) {
      originalText = targetButton.textContent;
      targetButton.textContent = '删除中...';
      targetButton.disabled = true;
    }
    
    const res = await api('/admin/products/'+id, { method: 'DELETE' });
    
    // 恢复按钮状态
    if(targetButton) {
      targetButton.textContent = originalText || '删除';
      targetButton.disabled = false;
    }
    
    if(res.ok){ 
      alert('商品已删除'); 
      adminFetchProducts(); 
    } else { 
      const t = await res.text(); 
      alert('删除失败：'+t); 
    }
  }catch(e){ 
    // 恢复按钮状态
    const input = document.querySelector(`#stock-${id}`);
    const row = input ? input.closest('tr') : null;
    const buttons = row ? row.querySelectorAll('.btn') : [];
    let targetButton;
    for (let btn of buttons) {
      if (btn.textContent.includes('删除')) {
        targetButton = btn;
        break;
      }
    }
    if(targetButton) {
      targetButton.textContent = '删除';
      targetButton.disabled = false;
    }
    
    console.error('adminDeleteProduct failed', e); 
    alert('删除商品时出错'); 
  }
}

// New admin utilities: render area and fetch orders/customers/logs/sales
function renderAdminArea(content){
  const area = document.getElementById('admin-area'); if(!area) return;
  if(typeof content === 'string') area.innerHTML = content; else { area.innerHTML = ''; area.appendChild(content); }
}

async function adminFetchOrders(){
  try{
    const res = await apiWithRetry('/admin/orders');
    if(!res.ok){ const t = await res.text(); alert('获取订单失败：'+t); return; }
    const j = await res.json(); const list = j.content || [];
    renderAdminArea(renderAdminOrdersTable(list));
  }catch(e){ console.error('adminFetchOrders failed', e); alert('获取订单出错'); }
}

// 查看订单详情（管理员）
async function adminViewOrderDetail(id) {
  try {
    const res = await api('/admin/orders/' + encodeURIComponent(id));
    if(!res.ok) { 
      const t = await res.text(); 
      alert('获取订单详情失败：'+t); 
      return; 
    }
    const order = await res.json();
    renderAdminArea(renderAdminOrderDetail(order));
  } catch(e) { 
    console.error('adminViewOrderDetail failed', e); 
    alert('获取订单详情出错'); 
  }
}

// 更新订单状态（管理员）
async function adminUpdateOrderStatus(id, status) {
  try {
    if (!confirm('确定要将订单状态更新为 ' + status + ' 吗？')) {
      return;
    }
    
    // 显示加载状态
    const buttons = document.querySelectorAll(`[data-order-id='${id}'] .status-btn`);
    let targetButton;
    for (let btn of buttons) {
      if (btn.textContent.includes('更新')) {
        targetButton = btn;
        break;
      }
    }
    
    let originalText;
    if(targetButton) {
      originalText = targetButton.textContent;
      targetButton.textContent = '更新中...';
      targetButton.disabled = true;
    }
    
    const res = await api('/admin/orders/' + id + '/status', { 
      method: 'PATCH', 
      body: JSON.stringify({ status: status }) 
    });
    
    // 恢复按钮状态
    if(targetButton) {
      targetButton.textContent = originalText;
      targetButton.disabled = false;
    }
    
    if(res.ok) {
      alert('订单状态已更新'); 
      adminFetchOrders(); // 重新获取订单列表
    } else {
      let t = '未知错误';
      try { t = await res.text(); } catch(e) {}
      alert('更新失败：'+t); 
    }
  } catch(e) {
    // 恢复按钮状态
    const buttons = document.querySelectorAll(`[data-order-id='${id}'] .status-btn`);
    let targetButton;
    for (let btn of buttons) {
      if (btn.textContent.includes('更新')) {
        targetButton = btn;
        break;
      }
    }
    if(targetButton) {
      targetButton.textContent = '更新状态';
      targetButton.disabled = false;
    }
    console.error('adminUpdateOrderStatus failed', e); 
    alert('更新订单状态时出错'); 
  }
}

// 渲染管理员订单详情
function renderAdminOrderDetail(order) {
  const total = (order.items||[]).reduce((s,it)=>s + (parseFloat(it.price||0) * parseInt(it.quantity||0)), 0);
  const created = order.createdAt ? new Date(order.createdAt).toLocaleString() : '';
  
  let itemsHtml = '';
  if(order.items && order.items.length > 0) {
    itemsHtml = '<table class="table"><tr><th>商品</th><th>单价</th><th>数量</th><th>小计</th></tr>';
    order.items.forEach(it => {
      const subtotal = parseFloat(it.price||0) * parseInt(it.quantity||0);
      itemsHtml += `<tr><td>${escapeHtml(it.productName||('产品#'+it.productId))}</td><td>¥${it.price}</td><td>${it.quantity}</td><td>¥${subtotal.toFixed(2)}</td></tr>`;
    });
    itemsHtml += '</table>';
  } else {
    itemsHtml = '<p>暂无订单明细</p>';
  }
  
  const div = document.createElement('div');
  div.className = 'card';
  div.innerHTML = `
    <h3>订单详情 #${order.id}</h3>
    <p><strong>订单号：</strong>${order.orderNo || order.id}</p>
    <p><strong>客户：</strong>${order.customer ? escapeHtml(order.customer.name || order.customer.email || '') : '未知'}</p>
    <p><strong>订单状态：</strong>${order.status||'-'}</p>
    <p><strong>创建时间：</strong>${created}</p>
    <p><strong>总金额：</strong>¥${total.toFixed(2)}</p>
    <div><strong>订单明细：</strong>${itemsHtml}</div>
    <div style="margin-top:15px">
      <select id="status-select-${order.id}" class="input" style="margin-right:8px">
        <option value="待处理" ${order.status === '待处理' ? 'selected' : ''}>待处理</option>
        <option value="已确认" ${order.status === '已确认' ? 'selected' : ''}>已确认</option>
        <option value="已发货" ${order.status === '已发货' ? 'selected' : ''}>已发货</option>
        <option value="已完成" ${order.status === '已完成' ? 'selected' : ''}>已完成</option>
        <option value="已取消" ${order.status === '已取消' ? 'selected' : ''}>已取消</option>
      </select>
      <button class="btn status-btn" onclick="adminUpdateOrderStatus(${order.id}, document.getElementById('status-select-${order.id}').value)">更新状态</button>
      <button class="btn" onclick="adminFetchOrders()" style="margin-left:8px">返回订单列表</button>
    </div>
  `;
  return div;
}

function renderAdminOrdersTable(list){
  if(!list || list.length===0) return '<p>暂无订单</p>';
  let html = '<table class="table"><tr><th>ID</th><th>客户</th><th>创建时间</th><th>金额</th><th>状态</th><th>操作</th></tr>';
  list.forEach(o=>{
    const total = (o.items||[]).reduce((s,it)=>s + (Number(it.price||0) * Number(it.quantity||0)), 0);
    const created = o.createdAt ? new Date(o.createdAt).toLocaleString() : '';
    html += `<tr><td>${o.id}</td><td>${o.customer? escapeHtml(o.customer.name||o.customer.email||'') : ''}</td><td>${created}</td><td>¥${total.toFixed(2)}</td><td>${o.status||'-'}</td><td><button class="btn" onclick="adminViewOrderDetail(${o.id})">查看详情</button></td></tr>`;
  });
  html += '</table>';
  return html;
}

async function adminFetchCustomers(){
  try{
    // 弹出搜索框
    const q = prompt('请输入客户姓名或邮箱搜索（可留空）') || '';
    let url = '/admin/customers';
    if(q) {
      url += '?q=' + encodeURIComponent(q);
    }
    
    const res = await api(url);
    if(!res.ok){ const t = await res.text(); alert('获取客户失败：'+t); return; }
    const j = await res.json(); const list = j.content || [];
    renderAdminArea(renderAdminCustomersTable(list));
  }catch(e){ console.error('adminFetchCustomers failed', e); alert('获取客户出错'); }
}

function renderAdminCustomersTable(list){
  if(!list || list.length===0) return '<p>暂无客户</p>';
  let html = '<table class="table"><tr><th>ID</th><th>姓名</th><th>邮箱</th><th>角色</th><th>操作</th></tr>';
  list.forEach(c=>{
    html += `<tr><td>${c.id}</td><td>${escapeHtml(c.name)}</td><td>${escapeHtml(c.email)}</td><td>${c.role||''}</td><td><button class="btn" onclick="adminViewCustomerOrders(${c.id})">查看订单</button></td></tr>`;
  });
  html += '</table>';
  return html;
}

async function adminViewCustomerOrders(customerId) {
  try {
    const res = await api(`/admin/customers/${customerId}/orders`);
    if(!res.ok) { 
      const t = await res.text(); 
      alert('获取客户订单失败：'+t); 
      return; 
    }
    const orders = await res.json();
    
    let html = `<h3>客户 #${customerId} 的订单</h3>`;
    if(!orders || orders.length === 0) {
      html += '<p>该客户暂无订单</p>';
      html += '<button class="btn" onclick="adminFetchCustomers()">返回客户列表</button>';
      renderAdminArea(html);
      return;
    }
    
    html += '<table class="table"><tr><th>订单ID</th><th>状态</th><th>创建时间</th><th>金额</th><th>操作</th></tr>';
    let totalRevenue = 0;
    orders.forEach(order => {
      const orderTotal = (order.items || []).reduce((sum, item) => 
        sum + (parseFloat(item.price || 0) * parseInt(item.quantity || 0)), 0);
      totalRevenue += orderTotal;
      const created = order.createdAt ? new Date(order.createdAt).toLocaleString() : '';
      html += `<tr><td>${order.id}</td><td>${order.status||'-'}</td><td>${created}</td><td>¥${orderTotal.toFixed(2)}</td><td><button class="btn" onclick="adminViewOrderDetail(${order.id})">查看详情</button></td></tr>`;
    });
    html += `</table>`;
    html += `<p><strong>客户总消费：¥${totalRevenue.toFixed(2)}</strong></p>`;
    html += '<button class="btn" onclick="adminFetchCustomers()">返回客户列表</button>';
    
    renderAdminArea(html);
  } catch(e) {
    console.error('adminViewCustomerOrders failed', e);
    alert('获取客户订单时出错');
  }
}

async function adminFetchLogs(){
  try{
    // 提供选项：查看详细日志或客户行为统计
    const choice = prompt('请选择操作：\n1 - 查看系统日志\n2 - 查看客户行为统计\n请输入数字（1或2）');
    
    if (choice === '1') {
      const q = prompt('请输入日志搜索关键字（可留空）') || '';
      const res = await api('/admin/logs' + (q?('?q='+encodeURIComponent(q)) : ''));
      if(!res.ok){ const t = await res.text(); alert('获取日志失败：'+t); return; }
      const j = await res.json(); const list = j.content || [];
      renderAdminArea(renderAdminLogsTable(list));
    } else if (choice === '2') {
      await adminCustomerBehaviorStats();
    } else if (choice !== null) {
      alert('无效选择');
    }
  }catch(e){ console.error('adminFetchLogs failed', e); alert('获取日志出错'); }
}

function renderAdminLogsTable(list){
  if(!list || list.length===0) return '<p>暂无日志</p>';
  let html = '<table class="table"><tr><th>ID</th><th>用户</th><th>路径</th><th>详情</th><th>时间</th></tr>';
  list.forEach(l=>{
    const time = l.createdAt ? new Date(l.createdAt).toLocaleString() : '';
    html += `<tr><td>${l.id}</td><td>${escapeHtml(l.user)}</td><td>${escapeHtml(l.path)}</td><td>${escapeHtml(l.details)}</td><td>${time}</td></tr>`;
  });
  html += '</table>';
  return html;
}

async function adminCustomerBehaviorStats() {
  try {
    // 获取日期范围
    const from = prompt('请输入开始时间（可留空，格式：2023-01-01T00:00:00Z）') || null;
    const to = prompt('请输入结束时间（可留空，格式：2023-12-31T23:59:59Z）') || null;
    
    let url = '/admin/customer-behavior';
    const params = [];
    if(from) params.push('from='+encodeURIComponent(from));
    if(to) params.push('to='+encodeURIComponent(to));
    if(params.length>0) url += '?'+params.join('&');
    
    const res = await api(url);
    if(!res.ok) { 
      const t = await res.text(); 
      alert('获取客户行为统计失败：'+t); 
      return; 
    }
    
    const stats = await res.json();
    
    let html = '<h3>客户行为统计</h3>';
    html += `<p><strong>总操作数：</strong>${stats.totalActions || 0}</p>`;
    html += `<p><strong>独立用户数：</strong>${stats.uniqueUsers || 0}</p>`;
    
    // 显示用户活跃度
    if(stats.userActivity && Object.keys(stats.userActivity).length > 0) {
      html += '<h4>用户活跃度排名：</h4><ul>';
      // 按操作数排序
      const sortedUsers = Object.entries(stats.userActivity)
        .sort((a, b) => b[1] - a[1])
        .slice(0, 10); // 只显示前10名
        
      for(const [user, count] of sortedUsers) {
        html += `<li>${escapeHtml(user)} - ${count} 次操作</li>`;
      }
      html += '</ul>';
    }
    
    // 显示热门页面
    if(stats.pathCounts && Object.keys(stats.pathCounts).length > 0) {
      html += '<h4>页面访问统计：</h4><ul>';
      // 按访问次数排序
      const sortedPaths = Object.entries(stats.pathCounts)
        .sort((a, b) => b[1] - a[1])
        .slice(0, 10); // 只显示前10名
        
      for(const [path, count] of sortedPaths) {
        html += `<li>${escapeHtml(path)} - ${count} 次访问</li>`;
      }
      html += '</ul>';
    }
    
    // 显示热门商品浏览
    if(stats.productViews && Object.keys(stats.productViews).length > 0) {
      html += '<h4>商品浏览统计：</h4><ul>';
      // 按浏览次数排序
      const sortedProducts = Object.entries(stats.productViews)
        .sort((a, b) => b[1] - a[1])
        .slice(0, 10); // 只显示前10名
        
      for(const [productId, count] of sortedProducts) {
        html += `<li>商品 #${productId} - ${count} 次浏览</li>`;
      }
      html += '</ul>';
    }
    
    html += '<button class="btn" onclick="adminFetchLogs()">返回日志菜单</button>';
    
    renderAdminArea(html);
    
  } catch(e) {
    console.error('adminCustomerBehaviorStats failed', e);
    alert('获取客户行为统计时出错');
  }
}

async function adminSalesReport(){
  try{
    const from = document.getElementById('sales-from').value || null;
    const to = document.getElementById('sales-to').value || null;
    let q = '/admin/sales/detailed'; // 使用详细报表API
    const params = [];
    if(from) params.push('from='+encodeURIComponent(from));
    if(to) params.push('to='+encodeURIComponent(to));
    if(params.length>0) q += '?'+params.join('&');
    const res = await api(q);
    if(!res.ok){ const t = await res.text(); alert('查询失败：'+t); return; }
    const j = await res.json(); const el = document.getElementById('sales-result'); if(!el) return;
    
    // 显示详细报表
    let html = `<p>订单数：${j.totalOrders || 0}</p><p>总收入：¥${j.totalRevenue || 0}</p><p>销售商品总数：${j.totalItems || 0}</p>`;
    
    // 显示产品销售统计
    if(j.productSales && Object.keys(j.productSales).length > 0) {
      html += '<h4>产品销售统计：</h4><ul>';
      for(const [productName, quantity] of Object.entries(j.productSales)) {
        const revenue = j.productRevenue[productName] || 0;
        html += `<li>${escapeHtml(productName)} - 销量：${quantity}，收入：¥${revenue}</li>`;
      }
      html += '</ul>';
    }
    
    el.innerHTML = html;
  }catch(e){ console.error('adminSalesReport failed', e); alert('销售统计查询出错'); }
}

// product detail loader
async function loadProductDetail(id){
  try{
    const res = await api('/products/' + encodeURIComponent(id));
    if(!res.ok){ const area=document.getElementById('product-area'); if(area) area.innerHTML = '<p>未找到商品</p>'; return; }
    const p = await res.json();
    const area = document.getElementById('product-area');
    if(!area) return;
    area.innerHTML = `<div class="card"><h2>${escapeHtml(p.name)}</h2><p>${escapeHtml(p.description||'')}</p><p>价格：¥${p.price}</p><p>库存：${p.stock}</p><div style="margin-top:12px"><button class="btn" onclick="addToCart(${p.id})">加入购物车</button></div></div>`;
    
    // 记录浏览历史
    try {
      await api('/history/view-product?productId=' + encodeURIComponent(id), { method: 'POST' });
    } catch (err) {
      console.log('Failed to record browsing history:', err);
    }
  }catch(e){ console.error('loadProductDetail failed', e); const area=document.getElementById('product-area'); if(area) area.innerHTML='<p>加载商品详情时出错</p>'; }
}

// load current user's orders
async function loadMyOrders(){
  try{
    const el = document.getElementById('orders-area');
    if(!el) return;
    const token = getToken(); if(!token){ el.innerHTML = '<p>请先 <a href="login.html">登录</a> 查看订单</p>'; return; }
    
    const res = await api('/orders');
    if(!res.ok){ 
      el.innerHTML = '<p>获取订单失败</p>'; 
      return; 
    }
    
    const list = await res.json();
    if(!list || list.length===0){ 
      el.innerHTML = '<p>暂无订单</p>'; 
      return; 
    }
    
    // 按状态分组订单
    const statusGroups = {};
    list.forEach(order => {
      const status = order.status || '未知';
      if (!statusGroups[status]) {
        statusGroups[status] = [];
      }
      statusGroups[status].push(order);
    });
    
    let html = '';
    
    // 为每个状态创建一个分组
    for (const [status, orders] of Object.entries(statusGroups)) {
      html += `<div class="order-group">
        <h3>${status} (${orders.length})</h3>
        <div class="order-list">`;
        
      orders.forEach(order => {
        const total = (order.items||[]).reduce((s,it)=>s + (Number(it.price||0) * Number(it.quantity||0)), 0);
        const created = order.createdAt ? new Date(order.createdAt).toLocaleString() : '';
        
        html += `<div class="order-card">
          <div class="order-header">
            <span class="order-id">订单 #${order.id}</span>
            <span class="order-date">${created}</span>
          </div>
          <div class="order-summary">
            <div class="order-total">¥${total.toFixed(2)}</div>
            <div class="order-items">共 ${order.items ? order.items.length : 0} 件商品</div>
          </div>
          <div class="order-actions">
            <a href="order.html?id=${order.id}" class="btn">查看详情</a>
          </div>
        </div>`;
      });
      
      html += '</div></div>';
    }
    
    el.innerHTML = html;
  }catch(e){ 
    console.error('loadMyOrders failed', e); 
    const el=document.getElementById('orders-area'); 
    if(el) el.innerHTML='<p>加载订单时出错</p>'; 
  }
}

// load order detail
async function loadOrderDetail(id){
  try{
    const token = getToken();
    if(!token){ 
      const area = document.getElementById('order-area');
      if(area) area.innerHTML = '<p>请先 <a href="login.html">登录</a> 查看订单详情</p>'; 
      return; 
    }
    
    const res = await api('/orders/' + encodeURIComponent(id));
    if(!res.ok){ 
      const t = await res.text();
      const area = document.getElementById('order-area');
      if(area) area.innerHTML = '<p>获取订单失败：' + t + '</p>'; 
      return; 
    }
    
    const order = await res.json();
    const area = document.getElementById('order-area');
    if(!area) return;
    
    const total = (order.items||[]).reduce((s,it)=>s + (parseFloat(it.price||0) * parseInt(it.quantity||0)), 0);
    const created = order.createdAt ? new Date(order.createdAt).toLocaleString() : '';
    
    let itemsHtml = '';
    if(order.items && order.items.length > 0) {
      itemsHtml = '<table class="table"><tr><th>商品</th><th>单价</th><th>数量</th><th>小计</th></tr>';
      order.items.forEach(it => {
        const subtotal = parseFloat(it.price||0) * parseInt(it.quantity||0);
        itemsHtml += `<tr><td>${escapeHtml(it.productName||('产品#'+it.productId))}</td><td>¥${it.price}</td><td>${it.quantity}</td><td>¥${subtotal.toFixed(2)}</td></tr>`;
      });
      itemsHtml += '</table>';
    } else {
      itemsHtml = '<p>暂无订单明细</p>';
    }
    
    // 根据订单状态显示不同的状态信息
    let statusInfo = '';
    switch(order.status) {
      case 'CREATED':
        statusInfo = '<span class="status-badge status-created">待处理</span>';
        break;
      case 'CONFIRMED':
        statusInfo = '<span class="status-badge status-confirmed">已确认</span>';
        break;
      case 'SHIPPED':
        statusInfo = '<span class="status-badge status-shipped">已发货</span>';
        break;
      case 'DELIVERED':
        statusInfo = '<span class="status-badge status-delivered">已送达</span>';
        break;
      case 'COMPLETED':
        statusInfo = '<span class="status-badge status-completed">已完成</span>';
        break;
      case 'CANCELLED':
        statusInfo = '<span class="status-badge status-cancelled">已取消</span>';
        break;
      default:
        statusInfo = `<span class="status-badge status-unknown">${order.status}</span>`;
    }
    
    area.innerHTML = `
      <div class="card order-detail">
        <div class="order-header">
          <h3>订单详情 #${order.id}</h3>
          <div class="order-status">${statusInfo}</div>
        </div>
        <div class="order-info">
          <p><strong>订单号：</strong>${order.orderNo || order.id}</p>
          <p><strong>订单状态：</strong>${order.status||'-'}</p>
          <p><strong>创建时间：</strong>${created}</p>
          <p><strong>总金额：</strong>¥${total.toFixed(2)}</p>
        </div>
        <div class="order-items-section">
          <h4>订单明细</h4>
          ${itemsHtml}
        </div>
      </div>
    `;
  }catch(e){ 
    console.error('loadOrderDetail failed', e); 
    const area = document.getElementById('order-area'); 
    if(area) area.innerHTML='<p>加载订单详情时出错</p>'; 
  }
}

// call loadProducts on index page and update badge/user
document.addEventListener('DOMContentLoaded', async ()=>{
  await updateCartBadge();
  await updateUser();
  if(document.getElementById('products')){
    loadProducts();
  }
  if(document.getElementById('orders-area')){
    loadMyOrders();
  }
});

// ensure admin and my orders pages load when present
if(document.getElementById('admin-area')){
  // nothing on load; admin actions via buttons
}
if(document.getElementById('orders-area')){
  document.addEventListener('DOMContentLoaded', ()=>{ loadMyOrders(); });
}
if(document.getElementById('order-area')){
  document.addEventListener('DOMContentLoaded', async ()=>{ 
    // load order id from query
    const params = new URLSearchParams(location.search);
    const id = params.get('id');
    if(id) await window.loadOrderDetail(id);
  });
}

// expose to global for inline onclick handlers (guarded to avoid ReferenceError stopping the script)
try{
  window.doLogin = doLogin;
  window.doRegister = doRegister;
  window.logout = logout;
  window.addToCart = addToCart;
  window.placeOrder = placeOrder;
  window.createProduct = createProduct;
  window.checkoutCart = checkoutCart;
  window.removeFromCartAndRender = removeFromCartAndRender;
  window.removeFromCartAndRenderLocal = removeFromCartAndRenderLocal;
  window.adminFetchOrders = adminFetchOrders;
  window.adminFetchCustomers = adminFetchCustomers;
  window.adminFetchLogs = adminFetchLogs;
  window.adminSalesReport = adminSalesReport;
  window.adminFetchProducts = adminFetchProducts;
  window.adminSetStock = adminSetStock;
  window.adminToggleActive = adminToggleActive;
  window.adminDeleteProduct = adminDeleteProduct;
  window.adminViewOrderDetail = adminViewOrderDetail;
  window.adminUpdateOrderStatus = adminUpdateOrderStatus;
  window.isAdmin = isAdmin;
  window.apiNoAlert = apiNoAlert;
  window.loadOrderDetail = loadOrderDetail;
  window.loadMyOrders = loadMyOrders;
  window.viewOrderDetail = viewOrderDetail;
}catch(e){ console.warn('expose globals failed', e); }

// initial badge update
document.addEventListener('DOMContentLoaded', async () => await updateCartBadge());
