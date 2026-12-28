(() => {
  'use strict';

  const API = {
    AUTH: 'http://localhost:8080',
    PRODUCT: 'http://localhost:8081',
    ORDER: 'http://localhost:8082',
    REPORT: 'http://localhost:8083'
  };

  const state = {
    token: sessionStorage.getItem('soa_jwt') || '',
    username: sessionStorage.getItem('soa_user') || '',
    products: [],
    orders: [],
    orderReports: [],
    productReports: [],
    cart: new Map()
  };

  const $ = (id) => document.getElementById(id);
  const fmtMoney = (v) =>
    new Intl.NumberFormat('vi-VN', { maximumFractionDigits: 0 }).format(Number(v || 0)) + ' ₫';

  function esc(val) {
    return String(val ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;');
  }

  function notify(msg, type = 'success') {
    const el = $('status-banner');
    el.textContent = msg;
    el.className = `status-banner is-${type}`;
    el.hidden = false;
  }

  async function request(url, options = {}) {
    const headers = new Headers(options.headers || {});
    if (state.token) {
      headers.set('Authorization', `Bearer ${state.token}`);
    }
    if (options.body && !headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json');
    }
    const res = await fetch(url, { ...options, headers });
    const text = await res.text();
    let data = null;
    if (text) {
      try { data = JSON.parse(text); } catch { data = text; }
    }
    if (!res.ok) {
      throw new Error(data?.message || data?.error || `Lỗi HTTP ${res.status}`);
    }
    return data;
  }

  function setupDialogFallback() {
    if ('closedBy' in HTMLDialogElement.prototype) return;
    const outside = (e, d) => {
      const r = d.getBoundingClientRect();
      return e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom;
    };
    document.querySelectorAll('dialog[closedby="any"]').forEach((d) => {
      let downOut = false;
      d.addEventListener('pointerdown', (e) => { downOut = outside(e, d); });
      d.addEventListener('pointerup', (e) => { if (downOut && outside(e, d)) d.close(); });
    });
  }

  function setupTabs() {
    const tabs = Array.from(document.querySelectorAll('[role="tab"]'));
    const panels = Array.from(document.querySelectorAll('[role="tabpanel"]'));

    function select(tab, focus = false) {
      tabs.forEach((t) => {
        const active = t === tab;
        t.setAttribute('aria-selected', String(active));
        t.tabIndex = active ? 0 : -1;
      });
      panels.forEach((p) => {
        if (p.id === tab.dataset.panel) {
          p.removeAttribute('hidden');
          p.tabIndex = 0;
        } else {
          p.setAttribute('hidden', 'until-found');
          p.removeAttribute('tabindex');
        }
      });
      if (focus) tab.focus();
      if (!state.token) return;
      if (tab.dataset.panel === 'panel-shop') loadProducts();
      if (tab.dataset.panel === 'panel-orders') loadOrders();
      if (tab.dataset.panel === 'panel-reports') loadReports();
    }

    tabs.forEach((tab, i) => {
      tab.addEventListener('click', () => select(tab));
      tab.addEventListener('keydown', (e) => {
        if (e.key === 'ArrowRight') { e.preventDefault(); select(tabs[(i + 1) % tabs.length], true); }
        if (e.key === 'ArrowLeft') { e.preventDefault(); select(tabs[(i - 1 + tabs.length) % tabs.length], true); }
      });
    });
  }

  function syncAuth() {
    const ok = Boolean(state.token);
    $('user-badge').hidden = !ok;
    $('user-badge').textContent = ok ? state.username : '';
    $('btn-open-auth').hidden = ok;
    $('btn-logout').hidden = !ok;
  }

  async function authenticate(path) {
    const errEl = $('auth-error');
    errEl.hidden = true;
    const username = $('auth-username').value.trim();
    const password = $('auth-password').value;
    if (!username || !password) {
      errEl.textContent = 'Nhập đầy đủ tên đăng nhập và mật khẩu.';
      errEl.hidden = false;
      return;
    }
    try {
      const data = await request(`${API.AUTH}${path}`, {
        method: 'POST',
        body: JSON.stringify({ username, password })
      });
      state.token = data.token;
      state.username = data.username || username;
      sessionStorage.setItem('soa_jwt', state.token);
      sessionStorage.setItem('soa_user', state.username);
      syncAuth();
      $('auth-dialog').close();
      notify(`Xin chào ${state.username}!`);
      await Promise.allSettled([loadProducts(), loadOrders(), loadReports()]);
    } catch (err) {
      errEl.textContent = err.message;
      errEl.hidden = false;
    }
  }

  async function loadProducts() {
    try {
      state.products = (await request(`${API.PRODUCT}/products`)) || [];
      renderProducts();
    } catch (err) {
      notify(`Không tải được sản phẩm: ${err.message}`, 'error');
    }
  }

  function renderProducts() {
    const q = ($('search-input').value || '').trim().toLowerCase();
    const list = state.products.filter(
      (p) => !q || (p.name || '').toLowerCase().includes(q) || (p.description || '').toLowerCase().includes(q)
    );
    const el = $('product-list');
    if (!list.length) {
      el.innerHTML = '<p class="empty-state">Không có sản phẩm.</p>';
      return;
    }
    el.innerHTML = list.map((p) => {
      const out = Number(p.quantity) <= 0;
      return `
        <article class="product-card">
          <h3>${esc(p.name)}</h3>
          <p class="product-desc">${esc(p.description || '')}</p>
          <div class="product-meta">
            <span class="price mono">${fmtMoney(p.price)}</span>
            <span class="stock ${out ? 'out' : ''}">${out ? 'Hết hàng' : `Kho: ${esc(p.quantity)}`}</span>
          </div>
          <button type="button" class="btn btn-primary btn-sm" data-add="${esc(p.id)}" ${out ? 'disabled' : ''}>
            ${out ? 'Hết hàng' : '+ Thêm vào giỏ'}
          </button>
        </article>`;
    }).join('');
  }

  function renderCart() {
    const el = $('cart-list');
    if (!state.cart.size) {
      el.innerHTML = '<p class="empty-state">Chưa chọn sản phẩm.</p>';
      $('cart-total-value').textContent = '0 ₫';
      return;
    }
    let total = 0;
    const html = [];
    for (const [id, item] of state.cart.entries()) {
      const sum = Number(item.product.price) * item.quantity;
      total += sum;
      html.push(`
        <div class="cart-item">
          <div>
            <div><strong>${esc(item.product.name)}</strong></div>
            <div class="muted mono">${fmtMoney(item.product.price)} × ${item.quantity}</div>
          </div>
          <div class="qty-controls">
            <button type="button" class="qty-btn" data-dec="${id}" aria-label="Giảm">−</button>
            <span class="mono">${item.quantity}</span>
            <button type="button" class="qty-btn" data-inc="${id}" aria-label="Tăng">+</button>
          </div>
        </div>`);
    }
    el.innerHTML = html.join('');
    $('cart-total-value').textContent = fmtMoney(total);
  }

  async function placeOrder(e) {
    e.preventDefault();
    if (!state.token) { $('auth-dialog').showModal(); return; }
    if (!state.cart.size) { notify('Hãy chọn ít nhất 1 sản phẩm.', 'error'); return; }
    if (!e.currentTarget.reportValidity()) return;

    const btn = $('btn-place-order');
    btn.disabled = true;
    try {
      const order = await request(`${API.ORDER}/orders`, {
        method: 'POST',
        body: JSON.stringify({
          customer_name: $('customer-name').value.trim(),
          customer_email: $('customer-email').value.trim()
        })
      });

      for (const [, entry] of state.cart.entries()) {
        const p = entry.product;
        await request(`${API.ORDER}/order_items`, {
          method: 'POST',
          body: JSON.stringify({
            order_id: order.id,
            product_id: p.id,
            product_name: p.name,
            quantity: entry.quantity,
            unit_price: p.price
          })
        });

        await request(`${API.PRODUCT}/products/${p.id}`, {
          method: 'PUT',
          body: JSON.stringify({ quantity: Math.max(0, Number(p.quantity) - entry.quantity) })
        });
      }

      state.cart.clear();
      renderCart();
      await Promise.allSettled([loadProducts(), loadOrders()]);
      notify(`Đã tạo đơn hàng #${order.id} và cập nhật tồn kho thành công!`);
    } catch (err) {
      notify(`Đặt hàng thất bại: ${err.message}`, 'error');
    } finally {
      btn.disabled = false;
    }
  }

  async function loadOrders() {
    try {
      state.orders = (await request(`${API.ORDER}/orders`)) || [];
      renderOrders();
    } catch (err) {
      notify(`Không tải được đơn hàng: ${err.message}`, 'error');
    }
  }

  function renderOrders() {
    const tbody = $('orders-tbody');
    if (!state.orders.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="empty-cell">Chưa có đơn hàng.</td></tr>';
      return;
    }
    tbody.innerHTML = [...state.orders].reverse().map((o) => {
      const items = (o.items || []).map((i) => `${esc(i.product_name)} ×${esc(i.quantity)}`).join(', ');
      return `
        <tr>
          <th scope="row" class="mono">#${esc(o.id)}</th>
          <td data-label="Khách hàng"><div><strong>${esc(o.customer_name)}</strong></div><div class="muted">${esc(o.customer_email)}</div></td>
          <td data-label="Sản phẩm">${items || '—'}</td>
          <td data-label="Tổng tiền" class="mono"><strong>${fmtMoney(o.total_amount)}</strong></td>
          <td data-label="Trạng thái"><span class="badge badge-${esc(o.status)}">${esc(o.status)}</span></td>
          <td data-label="Thao tác">
            <div class="actions">
              ${o.status === 'pending' ? `<button type="button" class="btn btn-success btn-sm" data-complete="${esc(o.id)}">Hoàn thành &amp; Báo cáo</button>` : ''}
              ${o.status === 'pending' ? `<button type="button" class="btn btn-secondary btn-sm" data-cancel="${esc(o.id)}">Hủy</button>` : ''}
              ${o.status === 'completed' ? `<button type="button" class="btn btn-primary btn-sm" data-report="${esc(o.id)}">Tạo báo cáo</button>` : ''}
              <button type="button" class="btn btn-danger btn-sm" data-del-order="${esc(o.id)}">Xóa</button>
            </div>
          </td>
        </tr>`;
    }).join('');
  }

  async function completeAndReport(orderId) {
    const ratio = Number($('cost-ratio').value || 0.7);
    const order = await request(`${API.ORDER}/orders/${orderId}`, {
      method: 'PUT',
      body: JSON.stringify({ status: 'completed' })
    });

    const orderReport = await request(`${API.REPORT}/reports/orders`, {
      method: 'POST',
      body: JSON.stringify({ order_id: orderId })
    });

    for (const item of order.items || []) {
      const revenue = Number(item.total_price || Number(item.unit_price) * Number(item.quantity));
      const cost = Math.round(revenue * ratio * 100) / 100;
      await request(`${API.REPORT}/reports/products`, {
        method: 'POST',
        body: JSON.stringify({
          order_report_id: orderReport.id,
          product_id: item.product_id,
          total_sold: item.quantity,
          revenue,
          cost
        })
      });
    }
  }

  async function loadReports() {
    try {
      const [oReps, pReps] = await Promise.all([
        request(`${API.REPORT}/reports/orders`),
        request(`${API.REPORT}/reports/products`)
      ]);
      state.orderReports = oReps || [];
      state.productReports = pReps || [];
      renderReports();
    } catch (err) {
      notify(`Không tải được báo cáo: ${err.message}`, 'error');
    }
  }

  function renderReports() {
    const rev = state.orderReports.reduce((s, r) => s + Number(r.total_revenue || 0), 0);
    const cost = state.orderReports.reduce((s, r) => s + Number(r.total_cost || 0), 0);
    const profit = state.orderReports.reduce((s, r) => s + Number(r.total_profit || 0), 0);
    const sold = state.productReports.reduce((s, r) => s + Number(r.total_sold || 0), 0);

    $('kpi-revenue').textContent = fmtMoney(rev);
    $('kpi-cost').textContent = fmtMoney(cost);
    $('kpi-profit').textContent = fmtMoney(profit);
    $('kpi-sold').textContent = String(sold);

    $('order-reports-tbody').innerHTML = state.orderReports.length
      ? state.orderReports.map((r) => `
          <tr>
            <th scope="row" class="mono">#${esc(r.id)}</th>
            <td data-label="Mã đơn" class="mono">#${esc(r.order_id)}</td>
            <td data-label="Khách hàng">${esc(r.customer_name || '—')}</td>
            <td data-label="Doanh thu" class="mono">${fmtMoney(r.total_revenue)}</td>
            <td data-label="Chi phí" class="mono">${fmtMoney(r.total_cost)}</td>
            <td data-label="Lợi nhuận" class="mono"><strong>${fmtMoney(r.total_profit)}</strong></td>
            <td data-label="Thao tác">
              <div class="actions">
                <button type="button" class="btn btn-secondary btn-sm" data-view-orep="${esc(r.id)}">Xem</button>
                <button type="button" class="btn btn-danger btn-sm" data-del-orep="${esc(r.id)}">Xóa</button>
              </div>
            </td>
          </tr>`).join('')
      : '<tr><td colspan="7" class="empty-cell">Chưa có báo cáo đơn hàng.</td></tr>';

    $('product-reports-tbody').innerHTML = state.productReports.length
      ? state.productReports.map((r) => `
          <tr>
            <th scope="row" class="mono">#${esc(r.id)}</th>
            <td data-label="Sản phẩm">${esc(r.product_name || 'SP #' + r.product_id)}</td>
            <td data-label="Tồn kho" class="mono">${r.inventory_quantity ?? '—'}</td>
            <td data-label="Đã bán" class="mono">${esc(r.total_sold)}</td>
            <td data-label="Doanh thu" class="mono">${fmtMoney(r.revenue)}</td>
            <td data-label="Chi phí" class="mono">${fmtMoney(r.cost)}</td>
            <td data-label="Lợi nhuận" class="mono"><strong>${fmtMoney(r.profit)}</strong></td>
            <td data-label="Thao tác">
              <div class="actions">
                <button type="button" class="btn btn-secondary btn-sm" data-view-prep="${esc(r.id)}">Xem</button>
                <button type="button" class="btn btn-danger btn-sm" data-del-prep="${esc(r.id)}">Xóa</button>
              </div>
            </td>
          </tr>`).join('')
      : '<tr><td colspan="8" class="empty-cell">Chưa có báo cáo sản phẩm.</td></tr>';
  }

  function showDetail(title, data) {
    $('detail-title').textContent = title;
    $('detail-body').textContent = JSON.stringify(data, null, 2);
    $('detail-dialog').showModal();
  }

  function bindEvents() {
    $('btn-open-auth').addEventListener('click', () => $('auth-dialog').showModal());
    $('btn-logout').addEventListener('click', () => {
      state.token = '';
      state.username = '';
      sessionStorage.clear();
      syncAuth();
      notify('Đã đăng xuất.');
    });

    $('auth-form').addEventListener('submit', (e) => { e.preventDefault(); authenticate('/login'); });
    $('btn-register').addEventListener('click', () => authenticate('/register'));
    $('search-form').addEventListener('submit', (e) => { e.preventDefault(); renderProducts(); });
    $('search-input').addEventListener('input', renderProducts);

    $('btn-reload-products').addEventListener('click', loadProducts);
    $('btn-reload-orders').addEventListener('click', loadOrders);
    $('btn-reload-reports').addEventListener('click', loadReports);
    $('btn-clear-cart').addEventListener('click', () => { state.cart.clear(); renderCart(); });
    $('order-form').addEventListener('submit', placeOrder);

    document.body.addEventListener('click', async (e) => {
      const btn = e.target.closest('button');
      if (!btn) return;

      if (btn.dataset.add) {
        const p = state.products.find((x) => String(x.id) === btn.dataset.add);
        if (!p) return;
        const cur = state.cart.get(p.id);
        const qty = cur ? cur.quantity + 1 : 1;
        if (qty > p.quantity) { notify(`Vượt tồn kho (${p.quantity}).`, 'error'); return; }
        state.cart.set(p.id, { product: p, quantity: qty });
        renderCart();
      } else if (btn.dataset.inc) {
        const item = state.cart.get(Number(btn.dataset.inc));
        if (item && item.quantity < item.product.quantity) { item.quantity++; renderCart(); }
      } else if (btn.dataset.dec) {
        const id = Number(btn.dataset.dec);
        const item = state.cart.get(id);
        if (!item) return;
        item.quantity--;
        if (item.quantity <= 0) state.cart.delete(id);
        renderCart();
      } else if (btn.dataset.complete || btn.dataset.report) {
        const id = Number(btn.dataset.complete || btn.dataset.report);
        btn.disabled = true;
        try {
          await completeAndReport(id);
          await Promise.allSettled([loadOrders(), loadReports()]);
          notify(`Đã hoàn thành đơn #${id} và tạo báo cáo!`);
        } catch (err) { notify(err.message, 'error'); }
        finally { btn.disabled = false; }
      } else if (btn.dataset.cancel) {
        try {
          await request(`${API.ORDER}/orders/${btn.dataset.cancel}`, {
            method: 'PUT', body: JSON.stringify({ status: 'cancelled' })
          });
          await loadOrders();
          notify(`Đã hủy đơn #${btn.dataset.cancel}.`);
        } catch (err) { notify(err.message, 'error'); }
      } else if (btn.dataset.delOrder) {
        try {
          await request(`${API.ORDER}/orders/${btn.dataset.delOrder}`, { method: 'DELETE' });
          await loadOrders();
          notify(`Đã xóa đơn #${btn.dataset.delOrder}.`);
        } catch (err) { notify(err.message, 'error'); }
      } else if (btn.dataset.viewOrep) {
        try {
          const data = await request(`${API.REPORT}/reports/orders/${btn.dataset.viewOrep}`);
          showDetail(`Báo cáo đơn hàng #${btn.dataset.viewOrep}`, data);
        } catch (err) { notify(err.message, 'error'); }
      } else if (btn.dataset.delOrep) {
        try {
          await request(`${API.REPORT}/reports/orders/${btn.dataset.delOrep}`, { method: 'DELETE' });
          await loadReports();
          notify(`Đã xóa báo cáo đơn hàng #${btn.dataset.delOrep}.`);
        } catch (err) { notify(err.message, 'error'); }
      } else if (btn.dataset.viewPrep) {
        try {
          const data = await request(`${API.REPORT}/reports/products/${btn.dataset.viewPrep}`);
          showDetail(`Báo cáo sản phẩm #${btn.dataset.viewPrep}`, data);
        } catch (err) { notify(err.message, 'error'); }
      } else if (btn.dataset.delPrep) {
        try {
          await request(`${API.REPORT}/reports/products/${btn.dataset.delPrep}`, { method: 'DELETE' });
          await loadReports();
          notify(`Đã xóa báo cáo sản phẩm #${btn.dataset.delPrep}.`);
        } catch (err) { notify(err.message, 'error'); }
      }
    });
  }

  setupDialogFallback();
  setupTabs();
  bindEvents();
  syncAuth();
  if (state.token) {
    Promise.allSettled([loadProducts(), loadOrders(), loadReports()]);
  } else {
    $('auth-dialog').showModal();
  }
})();
