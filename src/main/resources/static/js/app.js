const $ = (sel, root = document) => root.querySelector(sel);
const money = (n) => new Intl.NumberFormat('es-CO', { style: 'currency', currency: 'COP', maximumFractionDigits: 0 }).format(n ?? 0);
const dt = (s) => s ? s.replace('T', ' ').slice(0, 16) : '';
const esc = (s) => String(s ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
let me = null;
let currentTab = null;

function toast(msg, isError = false) {
  const t = $('#toast');
  t.textContent = msg;
  t.className = 'show' + (isError ? ' error' : '');
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => (t.className = ''), 4500);
}
async function run(fn, okMsg) {
  try {
    const r = await fn();
    if (okMsg) toast(okMsg);
    return r;
  } catch (e) {
    if (e.status === 401) return logout();
    toast(`${e.codigo ? e.codigo + ': ' : ''}${e.message}`, true);
  }
}
const isStaff = () => me && (me.role === 'ADMIN' || me.role === 'RECEPTIONIST');
const isAdmin = () => me && me.role === 'ADMIN';

// ---------------- sesión ----------------
$('#login-form').addEventListener('submit', async (ev) => {
  ev.preventDefault();
  const f = new FormData(ev.target);
  const r = await run(() => api('/auth/login', { method: 'POST', body: { username: f.get('username'), password: f.get('password') } }));
  if (r) { Auth.token = r.token; await start(); }
});
$('#logout').addEventListener('click', logout);
function logout() { Auth.token = null; me = null; $('#app-view').hidden = true; $('#login-view').hidden = false; }

async function start() {
  me = await run(() => api('/auth/perfil'));
  if (!me) return;
  $('#login-view').hidden = true; $('#app-view').hidden = false;
  $('#whoami').textContent = `${me.username} (${me.role})`;
  const tabs = [['disp', 'Disponibilidad'], ['reservas', 'Reservas']];
  if (me.role === 'MEMBER') tabs.push(['consumo', 'Mi consumo']);
  if (isStaff()) tabs.push(['miembros', 'Miembros']);
  tabs.push(['catalogos', 'Catálogos']);
  $('#nav').innerHTML = tabs.map(([id, label]) => `<button data-tab="${id}">${label}</button>`).join('');
  $('#nav').onclick = (e) => { const t = e.target.dataset.tab; if (t) show(t); };
  show(tabs[0][0]);
}
function show(tab) {
  currentTab = tab;
  document.querySelectorAll('#nav button').forEach((b) => b.classList.toggle('active', b.dataset.tab === tab));
  ({ disp: viewAvailability, reservas: viewBookings, consumo: viewConsumption, miembros: viewMembers, catalogos: viewCatalogs })[tab]();
}
const table = (cols, rows, actions) => rows.length === 0
  ? '<p class="empty">No hay resultados.</p>'
  : `<div class="table-wrap"><table><thead><tr>${cols.map((c) => `<th>${c[0]}</th>`).join('')}${actions ? '<th></th>' : ''}</tr></thead><tbody>${
    rows.map((r) => `<tr>${cols.map((c) => `<td>${c[1](r)}</td>`).join('')}${actions ? `<td class="actions">${actions(r)}</td>` : ''}</tr>`).join('')}</tbody></table></div>`;
const badge = (s) => `<span class="badge ${s}">${s}</span>`;
const opts = (list, label) => list.map((x) => `<option value="${x.id}">${esc(label(x))}</option>`).join('');

// ---------------- disponibilidad ----------------
async function viewAvailability() {
  const sedes = await run(() => api('/api/sedes')) || [];
  const eq = await run(() => api('/api/equipamientos')) || [];
  const today = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
  $('#main').innerHTML = `<div class="panel"><h2>Salas libres</h2>
    <form id="f" class="row">
      <label>Sede<select name="sedeId">${opts(sedes, (s) => s.name)}</select></label>
      <label>Fecha<input type="date" name="fecha" value="${today}" required></label>
      <label>Desde<input type="time" name="horaInicio" value="10:00" required></label>
      <label>Hasta<input type="time" name="horaFin" value="11:00" required></label>
      <label>Capacidad mínima<input type="number" min="1" name="capacidadMinima"></label>
      <label>Equipamiento<select name="equipamientoIds"><option value="">Cualquiera</option>${opts(eq, (e) => e.name)}</select></label>
      <button>Buscar salas</button></form></div>
    <div class="panel" id="out"><p class="empty">Elige sede, fecha y horario para ver las salas libres.</p></div>`;
  $('#f').onsubmit = async (e) => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.target));
    const rooms = await run(() => api('/api/disponibilidad' + qs(f)));
    if (!rooms) return;
    $('#out').innerHTML = table([
      ['Sala', (r) => esc(r.name)], ['Tipo', (r) => r.type], ['Capacidad', (r) => r.capacity],
      ['Tarifa/hora', (r) => money(r.hourlyRate)], ['Equipamiento', (r) => esc(r.equipment.map((x) => x.name).join(', '))],
    ], rooms, (r) => `<button class="small" data-book="${r.id}">Reservar</button>`);
    $('#out').onclick = (ev) => { const id = ev.target.dataset.book; if (id) { window.prefill = { roomId: id, fecha: f.fecha, ini: f.horaInicio, fin: f.horaFin }; show('reservas'); } };
  };
}

// ---------------- reservas ----------------
async function viewBookings() {
  const [rooms, services, members] = await Promise.all([
    run(() => api('/api/salas')), run(() => api('/api/servicios-adicionales')), isStaff() ? run(() => api('/api/miembros')) : [],
  ]);
  const pf = window.prefill || {}; window.prefill = null;
  const tomorrow = new Date(Date.now() + 86400000).toISOString().slice(0, 10);
  $('#main').innerHTML = `<div class="panel"><h2>Nueva reserva</h2>
    <form id="nb" class="row">
      <label>Sala<select name="roomId">${opts((rooms || []).filter((r) => r.active), (r) => `${r.name} · ${r.locationName}`)}</select></label>
      ${isStaff() ? `<label>Miembro<select name="memberId">${opts(members || [], (m) => m.fullName)}</select></label>` : ''}
      <label>Inicio<input type="datetime-local" name="startTime" value="${pf.fecha || tomorrow}T${pf.ini || '10:00'}" required></label>
      <label>Fin<input type="datetime-local" name="endTime" value="${pf.fecha || tomorrow}T${pf.fin || '11:00'}" required></label>
      <label>Asistentes<input type="number" min="1" name="attendees" value="2" required></label>
      <label>Servicio<select name="serviceId"><option value="">Ninguno</option>${opts(services || [], (s) => `${s.name} (${money(s.unitPrice)})`)}</select></label>
      <label>Cantidad<input type="number" min="1" name="quantity" value="1"></label>
      <button>Reservar</button></form></div>
    <div class="panel"><h2>Reservas</h2>
      <form id="fb" class="row">
        ${isStaff() ? `<label>Estado<select name="estado"><option value="">Todos</option><option>PENDING</option><option>CONFIRMED</option><option>COMPLETED</option><option>CANCELLED</option></select></label>
        <label>Miembro<select name="miembroId"><option value="">Todos</option>${opts(members || [], (m) => m.fullName)}</select></label>` : ''}
        <button class="ghost">Filtrar</button></form><div id="list"></div></div>`;
  $('#nb').onsubmit = async (e) => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.target));
    const body = { roomId: +f.roomId, memberId: f.memberId ? +f.memberId : null, startTime: f.startTime + ':00', endTime: f.endTime + ':00',
      attendees: +f.attendees, services: f.serviceId ? [{ serviceId: +f.serviceId, quantity: +f.quantity || 1 }] : [] };
    const r = await run(() => api('/api/reservas', { method: 'POST', body }), 'Reserva creada');
    if (r) { toast(`Reserva #${r.id} creada. Total: ${money(r.totalCost)}`); loadBookings(); }
  };
  $('#fb').onsubmit = (e) => { e.preventDefault(); loadBookings(); };
  $('#list').onclick = bookingAction;
  loadBookings();
}
async function loadBookings() {
  const f = Object.fromEntries(new FormData($('#fb')));
  const list = await run(() => api('/api/reservas' + qs(f)));
  if (!list) return;
  $('#list').innerHTML = table([
    ['#', (b) => b.id], ['Sala', (b) => esc(b.roomName)], ['Miembro', (b) => esc(b.memberName)],
    ['Inicio', (b) => dt(b.startTime)], ['Fin', (b) => dt(b.endTime)], ['Estado', (b) => badge(b.status)],
    ['Servicios', (b) => esc(b.items.map((i) => `${i.serviceName} x${i.quantity}`).join(', ') || '—')],
    ['Total', (b) => money(b.totalCost)], ['Cargo canc.', (b) => money(b.cancellationFee)],
  ], list, (b) => {
    const open = b.status === 'PENDING' || b.status === 'CONFIRMED';
    return [b.status === 'PENDING' ? `<button class="small" data-act="confirmar" data-id="${b.id}">Confirmar</button>` : '',
      b.status === 'PENDING' ? `<button class="small ghost" data-act="servicio" data-id="${b.id}">+ Servicio</button>` : '',
      b.status === 'CONFIRMED' && isStaff() ? `<button class="small" data-act="completar" data-id="${b.id}">Completar</button>` : '',
      open ? `<button class="small danger" data-act="cancelar" data-id="${b.id}">Cancelar</button>` : ''].join('');
  });
}
async function bookingAction(e) {
  const { act, id } = e.target.dataset;
  if (!act) return;
  if (act === 'cancelar' && !confirm('¿Cancelar la reserva? Puede generar un cargo según la anticipación.')) return;
  let r;
  if (act === 'servicio') {
    const sid = prompt('ID del servicio adicional a agregar (1, 2 o 3):');
    if (!sid) return;
    r = await run(() => api(`/api/reservas/${id}/servicios`, { method: 'POST', body: { serviceId: +sid, quantity: 1 } }), 'Servicio agregado');
  } else {
    r = await run(() => api(`/api/reservas/${id}/${act}`, { method: 'PATCH' }), 'Reserva actualizada');
    if (r && act === 'cancelar') toast(`Reserva cancelada. Cargo: ${money(r.cancellationFee)}`);
  }
  if (r) loadBookings();
}

// ---------------- consumo ----------------
async function viewConsumption() {
  $('#main').innerHTML = `<div class="panel"><h2>Mi consumo del mes</h2><div id="c"></div></div>`;
  const c = await run(() => api(`/api/miembros/${me.miembroId}/consumo`));
  if (!c) return;
  const pct = Math.min(100, c.includedHours ? (c.usedHours / c.includedHours) * 100 : 100);
  $('#c').innerHTML = `<p class="muted">Mes ${esc(c.month)}</p><div class="meter"><span style="width:${pct}%"></span></div>
    <p>Incluidas: <b>${c.includedHours} h</b> · Usadas: <b>${c.usedHours} h</b> · Restantes: <b>${c.remainingHours} h</b> · Excedentes: <b>${c.overageHours} h</b></p>`;
}

// ---------------- miembros ----------------
async function viewMembers() {
  const plans = await run(() => api('/api/planes')) || [];
  $('#main').innerHTML = `<div class="panel"><h2>Registrar miembro</h2>
    <form id="nm" class="row">
      <label>Documento<input name="documentNumber" required></label><label>Nombre completo<input name="fullName" required></label>
      <label>Email<input type="email" name="email" required></label><label>Plan<select name="planId">${opts(plans, (p) => p.name)}</select></label>
      <label>Usuario<input name="username" required></label><label>Contraseña<input type="password" name="password" minlength="6" required></label>
      <button>Registrar</button></form></div>
    <div class="panel"><h2>Miembros</h2><form id="fm" class="row">
      <label>Nombre<input name="nombre"></label>
      <label>Estado<select name="estado"><option value="">Todos</option><option>ACTIVE</option><option>SUSPENDED</option></select></label>
      <button class="ghost">Filtrar</button></form><div id="list"></div></div>`;
  $('#nm').onsubmit = async (e) => {
    e.preventDefault();
    const f = Object.fromEntries(new FormData(e.target)); f.planId = +f.planId;
    if (await run(() => api('/api/miembros', { method: 'POST', body: f }), 'Miembro registrado')) { e.target.reset(); loadMembers(); }
  };
  $('#fm').onsubmit = (e) => { e.preventDefault(); loadMembers(); };
  $('#list').onclick = async (e) => {
    const { act, id } = e.target.dataset;
    if (!act) return;
    if (act === 'consumo') {
      const c = await run(() => api(`/api/miembros/${id}/consumo`));
      if (c) toast(`Mes ${c.month}: incluidas ${c.includedHours} h, usadas ${c.usedHours} h, restantes ${c.remainingHours} h, excedentes ${c.overageHours} h`);
      return;
    }
    if (act === 'eliminar' && !confirm('¿Eliminar el miembro y su usuario?')) return;
    const call = act === 'eliminar' ? api(`/api/miembros/${id}`, { method: 'DELETE' }) : api(`/api/miembros/${id}/${act}`, { method: 'PATCH' });
    await run(() => call, 'Listo'); loadMembers();
  };
  loadMembers();
}
async function loadMembers() {
  const list = await run(() => api('/api/miembros' + qs(Object.fromEntries(new FormData($('#fm'))))));
  if (!list) return;
  $('#list').innerHTML = table([
    ['#', (m) => m.id], ['Documento', (m) => esc(m.documentNumber)], ['Nombre', (m) => esc(m.fullName)], ['Email', (m) => esc(m.email)],
    ['Plan', (m) => esc(m.planName)], ['Usuario', (m) => esc(m.username || 'sin cuenta')], ['Estado', (m) => badge(m.status)],
  ], list, (m) => `<button class="small ghost" data-act="consumo" data-id="${m.id}">Consumo</button>
    ${m.status === 'ACTIVE' ? `<button class="small ghost" data-act="suspender" data-id="${m.id}">Suspender</button>` : `<button class="small" data-act="activar" data-id="${m.id}">Reactivar</button>`}
    <button class="small danger" data-act="eliminar" data-id="${m.id}">Eliminar</button>`);
}

// ---------------- catálogos ----------------
const CATALOGS = {
  sedes: { label: 'Sedes', fields: [['name', 'Nombre'], ['city', 'Ciudad'], ['address', 'Dirección'], ['openingTime', 'Apertura (HH:mm)'], ['closingTime', 'Cierre (HH:mm)']], cols: ['name', 'city', 'address', 'openingTime', 'closingTime'] },
  salas: { label: 'Salas', fields: [['name', 'Nombre'], ['type', 'Tipo (MEETING_ROOM, PRIVATE_OFFICE, DESK)'], ['capacity', 'Capacidad', 'n'], ['hourlyRate', 'Tarifa por hora', 'n'], ['locationId', 'ID de sede', 'n'], ['equipmentIds', 'IDs de equipamiento (1,2)', 'l']], cols: ['name', 'type', 'capacity', 'hourlyRate', 'locationName', 'active'] },
  equipamientos: { label: 'Equipamientos', fields: [['name', 'Nombre']], cols: ['name'] },
  'servicios-adicionales': { label: 'Servicios adicionales', fields: [['name', 'Nombre'], ['unitPrice', 'Precio unitario', 'n']], cols: ['name', 'unitPrice'] },
  planes: { label: 'Planes', fields: [['name', 'Nombre'], ['includedHoursPerMonth', 'Horas incluidas', 'n'], ['overageDiscount', 'Descuento excedente (%)', 'n'], ['maxActiveBookings', 'Máx. reservas activas', 'n']], cols: ['name', 'includedHoursPerMonth', 'overageDiscount', 'maxActiveBookings'] },
};
async function viewCatalogs(key = 'sedes') {
  const c = CATALOGS[key];
  $('#main').innerHTML = `<div class="panel"><div class="row"><label>Catálogo<select id="cat">${Object.entries(CATALOGS).map(([k, v]) => `<option value="${k}" ${k === key ? 'selected' : ''}>${v.label}</option>`).join('')}</select></label></div></div>
    ${isAdmin() ? `<div class="panel"><h2>Agregar a ${c.label.toLowerCase()}</h2><form id="nc" class="row">${c.fields.map(([n, l]) => `<label>${l}<input name="${n}"></label>`).join('')}<button>Crear</button></form></div>` : ''}
    <div class="panel"><h2>${c.label}</h2><div id="list"></div></div>`;
  $('#cat').onchange = (e) => viewCatalogs(e.target.value);
  const reload = async () => {
    const rows = await run(() => api(`/api/${key}`)); if (!rows) return;
    $('#list').innerHTML = table([['#', (r) => r.id], ...c.cols.map((k) => [k, (r) => esc(r[k])])], rows,
      isAdmin() ? (r) => `<button class="small danger" data-id="${r.id}">Eliminar</button>` : null);
  };
  $('#list').onclick = async (e) => {
    const id = e.target.dataset.id;
    if (id && confirm('¿Eliminar este registro?')) { await run(() => api(`/api/${key}/${id}`, { method: 'DELETE' }), 'Eliminado'); reload(); }
  };
  if (isAdmin()) $('#nc').onsubmit = async (e) => {
    e.preventDefault();
    const raw = Object.fromEntries(new FormData(e.target)); const body = {};
    c.fields.forEach(([n, , t]) => { const v = raw[n]; if (v === '') return; body[n] = t === 'n' ? +v : t === 'l' ? v.split(',').map((x) => +x.trim()) : v; });
    if (await run(() => api(`/api/${key}`, { method: 'POST', body }), 'Registro creado')) { e.target.reset(); reload(); }
  };
  reload();
}

if (Auth.token) start();
