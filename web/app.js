const $ = id => document.getElementById(id);
const panel = $('panel');
const money = amount => '₹' + amount.toLocaleString('en-IN');
const escapeText = value => String(value).replaceAll('&', '&amp;').replaceAll('<', '&lt;')
  .replaceAll('>', '&gt;').replaceAll('"', '&quot;');
const farmer = id => state.farmers.find(f => f.id === id);
const photoNames = ['Farm basket', 'Tomatoes', 'Mangoes', 'Capsicum', 'Rice', 'Onions',
  'Watermelon', 'Toor dal', 'Carrots', 'Bananas', 'Wheat', 'Green moong', 'Spinach',
  'Chickpeas', 'Pomegranates', 'Ragi', 'Brinjal'];

let state, receipt, page, toastTimer;
let category = '', farmerId = 0, showOrders = false, busy = false, requestId = 0;

function toast(message, error = false) {
  clearTimeout(toastTimer);
  const box = $('toast');
  (panel.open ? panel : document.body).append(box);
  box.textContent = message;
  box.classList.toggle('error', error);
  box.hidden = false;
  toastTimer = setTimeout(() => box.hidden = true, 3000);
}

function closePanel() {
  document.body.append($('toast'));
  $('toast').hidden = true;
  panel.close();
}

function openPanel(title, body, drawer = false) {
  document.body.append($('toast'));
  $('toast').hidden = true;
  panel.className = drawer ? 'drawer' : '';
  panel.innerHTML = `<div class="heading"><h2 id="panelTitle">${title}</h2>
    <button data-act="close" aria-label="Close">${icon('close')}</button></div>${body}`;
  if (!panel.open) panel.showModal();
}
panel.oncancel = event => { event.preventDefault(); closePanel(); };
panel.onclick = event => {
  const bounds = panel.getBoundingClientRect();
  if (event.target === panel && (event.clientX < bounds.left || event.clientX > bounds.right ||
      event.clientY < bounds.top || event.clientY > bounds.bottom)) closePanel();
};

async function api(path, fields) {
  const options = fields ? { method: 'POST', headers: {'X-Demo': 'AgriConnect'},
    body: new URLSearchParams(fields) } : {};
  const response = await fetch('/api/' + path, options);
  const data = await response.json();
  if (!response.ok) throw new Error(data.error || 'Please try again.');
  return data;
}

// Search, filtering, stock checks and all money calculations run on the Java server.
async function refresh() {
  const request = ++requestId;
  const query = new URLSearchParams({ q: $('query').value, category,
    farmer: page === 'farmer' ? farmerId : 0, dashboard: page === 'farmer' });
  try {
    const data = await api('state?' + query);
    if (request !== requestId) return;
    state = data;
    $('count').textContent = state.count;
    $('roleText').textContent = page === 'farmer' ? state.farmers[0].role : state.customer.role;
    $('role').setAttribute('aria-label', 'Switch role, currently ' + $('roleText').textContent);
    if (page === 'farmer') dashboard();
    else if (page === 'confirmation') confirmation();
    else catalog();
    if (panel.open && panel.classList.contains('drawer')) drawCart();
  } catch (error) {
    toast('Could not load the marketplace. Check the local Java server.', true);
  }
}

function navigate() {
  closePanel();
  const route = location.hash.slice(1);
  page = ['marketplace','farmer'].includes(route) || (route === 'confirmation' && receipt) ? route : 'home';
  $('hero').hidden = $('benefits').hidden = page !== 'home';
  $('catalog').hidden = !['home','marketplace'].includes(page);
  $('dashboard').hidden = page !== 'farmer';
  $('receipt').hidden = page !== 'confirmation';
  $('title').textContent = page === 'home' ? 'Featured produce' : 'Marketplace';
  $('all').hidden = page !== 'home';
  document.querySelectorAll('nav a').forEach(a => {
    if (a.hash === '#' + page) a.setAttribute('aria-current', 'page');
    else a.removeAttribute('aria-current');
  });
  $('query').value = category = '';
  showOrders = false;
  farmerId = 0;
  window.scrollTo(0, 0);
  refresh();
}

function photo(index) {
  // Background positions select a tile in a four-column, four-row contact sheet.
  if (!index) return '<div class="photo basket"></div>';
  const tile = index - 1;
  return `<div class="photo" style="--x:${tile % 4 * 100 / 3}%;--y:${Math.floor(tile / 4) * 100 / 3}%"></div>`;
}

function empty(symbol, title, text, action = '') {
  return `<div class="empty">${icon(symbol)}<h3>${title}</h3><p>${text}</p>${action}</div>`;
}

function actionButton(action, id, symbol, label) {
  return `<button data-act="${action}" data-id="${id}" aria-label="${label}" title="${label}">${icon(symbol)}</button>`;
}

function stepper(p) {
  return `<div class="stepper">${actionButton('decrease', p.id, 'minus', 'Decrease quantity')}
    <b>${p.quantity}</b>${actionButton('increase', p.id, 'plus', 'Increase quantity')}</div>`;
}

function productCard(p) {
  const grower = farmer(p.farmer);
  const add = `<button class="add" data-act="increase" data-id="${p.id}" ${!p.stock ? 'disabled' : ''}>
    ${icon('plus')}Add</button>`;
  return `<article class="card">
    <div class="picture">${photo(p.photo)}
      <span class="stock ${!p.stock ? 'sold' : ''}">${p.stock ? p.stock + ' kg available' : 'Sold out'}</span>
    </div>
    <div class="details"><h3>${escapeText(p.name)}</h3>
      <p>${icon('pin')}${grower.name} · ${grower.location}</p>
      <div class="row"><div class="price">${money(p.price)} <small>/ kg</small></div>
      ${p.quantity ? stepper(p) : add}</div>
    </div></article>`;
}

function catalog() {
  $('filters').innerHTML = ['', ...state.categories].map(c =>
    `<button aria-pressed="${category === c}" data-category="${c}">${icon(c || 'grid')}${c || 'All products'}</button>`).join('');
  const featured = page === 'home' && !category && !$('query').value;
  const products = featured ? state.products.slice(0, 8) : state.products;
  $('title').textContent = featured ? 'Featured produce' : page === 'home' ? 'Fresh produce' : 'Marketplace';
  $('grid').innerHTML = products.length ? products.map(productCard).join('') :
    empty('search', 'No products found', 'Try a different name or category.',
      '<button class="btn" data-act="reset">Clear filters</button>');
}

function line(item, editable) {
  const grower = farmer(item.farmer);
  return `<div class="line">${photo(item.photo)}
    <div class="info"><b>${escapeText(item.name)}</b><p>${grower.name} · ${grower.location}</p>
      <p>${item.quantity} kg × ${money(item.price)}${editable ? ' · ' + item.stock + ' kg available' : ''}</p>
      ${editable ? stepper(item) : ''}</div>
    <div class="cost"><b>${money(item.subtotal)}</b>
      ${editable ? actionButton('remove', item.id, 'trash', 'Remove from cart') : ''}</div>
    </div>`;
}

function drawCart() {
  const content = state.cart.length ? `<div class="items">${state.cart.map(p => line(p, true)).join('')}</div>
    <div class="bill"><div class="row"><h3>Total bill</h3><strong>${money(state.total)}</strong></div>
    <p>Demo order · No payment required</p>
    <button class="btn" data-act="checkout">Place order ${icon('arrow')}</button></div>` :
    empty('cart', 'Your cart is empty', 'Add some fresh produce to get started.',
      '<a class="btn" href="#marketplace">Browse marketplace</a>');
  openPanel('Your cart', content, true);
}

function orderCard(order) {
  return `<article class="order"><div class="row"><b>Order #${order.id}</b><span>${order.customer}</span></div>
    ${order.items.map(i => line(i, false)).join('')}
    <div class="row"><b>Total</b><strong>${money(order.total)}</strong></div></article>`;
}

function confirmation() {
  $('receipt').innerHTML = `<div class="success">${icon('check')}</div><h1>Order confirmed!</h1>
    <p>Your order has been sent to the listed farmers. No payment was taken.</p>
    ${orderCard(receipt)}<a href="#marketplace" class="btn">Continue shopping ${icon('arrow')}</a>`;
}

function options(list, selected) {
  return list.map(([id, text]) => `<option value="${id}" ${id === selected ? 'selected' : ''}>${text}</option>`).join('');
}
function farmers() {
  return state.farmers.map(f => [f.id, f.name + ' · ' + f.location]);
}

function dashboard() {
  $('farmer').innerHTML = options([[0,'All demo farmers'], ...farmers()], farmerId);
  $('listings').setAttribute('aria-pressed', !showOrders);
  $('orders').setAttribute('aria-pressed', showOrders);
  if (showOrders) {
    $('records').innerHTML = state.orders.length ? state.orders.map(orderCard).join('') :
      empty('cart', 'No orders yet', 'Orders placed in the marketplace will appear here.');
    return;
  }
  $('records').innerHTML = state.products.length ? `<div class="inventory">
    ${state.products.map(p => `<article class="listing">${photo(p.photo)}
      <div class="info"><h3>${escapeText(p.name)}</h3><p>${farmer(p.farmer).name} · ${p.category}</p></div>
      <b>${money(p.price)} / kg</b><span>${p.stock} kg in stock</span>
      <div class="actions">${actionButton('edit', p.id, 'edit', 'Edit product')}
      ${actionButton('delete', p.id, 'trash', 'Delete product')}</div></article>`).join('')}</div>` :
    empty('store', 'No listings yet', 'Use Add product to create your first listing.');
}

function editor(p) {
  const fields = `<form id="editor">
    <input name="id" type="hidden" value="${p?.id || 0}">
    <label>Product name<input name="name" required maxlength="60" placeholder="e.g. Fresh carrots" value="${escapeText(p?.name || '')}"></label>
    <label>Farmer<select name="farmer">${options(farmers(), p?.farmer || farmerId)}</select></label>
    <label>Category<select name="category">${options(state.categories.map(c => [c,c]), p?.category)}</select></label>
    <div class="pair">
      <label>Price (₹ per kg)<input type="number" name="price" required min="1" max="100000" value="${p?.price ?? ''}"></label>
      <label>Stock (kg)<input type="number" name="stock" required min="0" max="100000" value="${p?.stock ?? ''}"></label>
    </div>
    <div class="row"><div id="thumbnail">${photo(p?.photo)}</div><label>Product photo
    <select id="photo" name="photo">${options(photoNames.map((n,i) => [i,n]), p?.photo)}</select></label></div>
    <div class="actions"><button type="button" class="btn outline" data-act="close">Cancel</button>
    <button type="submit" class="btn">${p ? 'Save changes' : 'Add product'}</button></div></form>`;
  openPanel(p ? 'Edit product' : 'Add product', fields);
  $('photo').onchange = e => $('thumbnail').innerHTML = photo(Number(e.target.value));
  $('editor').onsubmit = event => {
    event.preventDefault();
    const fields = new FormData(event.target);
    mutate('save', fields, p ? 'Product updated' : 'Product added');
  };
}

async function mutate(path, fields, message) {
  if (busy) return;
  busy = true;
  try {
    const result = await api(path, fields);
    if (path === 'order') {
      receipt = result;
      closePanel();
      location.hash = 'confirmation';
      return;
    }
    if (path !== 'cart') {
      closePanel();
      if (path === 'save') {
        showOrders = false;
        if (farmerId) farmerId = Number(fields.get('farmer'));
      }
    }
    await refresh();
    if (path === 'cart') {
      $('cart').classList.remove('bounce');
      requestAnimationFrame(() => requestAnimationFrame(() => $('cart').classList.add('bounce')));
    }
    if (message) toast(message);
  } catch (error) {
    await refresh();
    toast(error.message, true);
  } finally {
    busy = false;
  }
}

function toggleRoles(open) {
  $('choices').hidden = !open;
  $('role').setAttribute('aria-expanded', open);
}
document.addEventListener('keydown', e => { if (e.key === 'Escape') toggleRoles(false); });
document.addEventListener('click', event => {
  const target = event.target;
  toggleRoles(Boolean(target.closest('#role')) && $('choices').hidden);
  const link = target.closest('a');
  if (link && link.hash === location.hash) {
    event.preventDefault();
    navigate();
  }
  const button = target.closest('button');
  if (!button || !state) return;
  if (button.hasAttribute('data-category')) {
    category = button.dataset.category;
    refresh();
  }
  const action = button.dataset.act || button.id;
  const id = Number(button.dataset.id);
  const product = state.products.find(p => p.id === id);
  switch (action) {
    case 'reset': category = $('query').value = ''; refresh(); break;
    case 'cart': drawCart(); refresh(); break;
    case 'close': closePanel(); break;
    case 'increase':
    case 'decrease':
    case 'remove':
      mutate('cart', {id, action}, action === 'remove' ? 'Removed from cart' :
        action === 'increase' && !product?.quantity && !panel.open ? 'Added to cart' : '');
      break;
    case 'checkout': mutate('order', {}); break;
    case 'listings':
    case 'orders': showOrders = action === 'orders'; dashboard(); break;
    case 'add': editor(); break;
    case 'edit': editor(product); break;
    case 'delete':
      openPanel('Delete product?', `<p>Remove <b>${escapeText(product.name)}</b> from the marketplace and cart? Earlier orders will be kept.</p>
        <div class="actions"><button class="btn outline" data-act="close">Cancel</button>
        <button class="btn danger" data-act="confirm" data-id="${id}">Delete product</button></div>`);
      break;
    case 'confirm': mutate('delete', {id}, 'Product deleted'); break;
  }
});

$('query').oninput = refresh;
$('farmer').onchange = event => { farmerId = Number(event.target.value); refresh(); };
window.addEventListener('hashchange', navigate);
navigate();
