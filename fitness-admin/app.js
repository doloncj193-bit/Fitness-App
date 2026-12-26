// Fitness App — Super Admin panel
// Uses ONLY the publishable (public) key + the admin's logged-in session.
// Access is enforced by Supabase RLS admin policies (schema-admin.sql).
// NEVER put the secret / service_role key here.

const SUPABASE_URL = 'https://skoopwblgcyqduuwphyi.supabase.co';
const SUPABASE_PUBLISHABLE_KEY = 'sb_publishable_mzfrE4dcxofrG0nZtwkdkQ_GAGnKqpp';

const db = window.supabase.createClient(SUPABASE_URL, SUPABASE_PUBLISHABLE_KEY);

const $ = (id) => document.getElementById(id);
const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) =>
  ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const fmtDate = (v) => v ? new Date(v).toLocaleDateString() : '—';

let currentUser = null;
let allUsers = [];

function toast(text) {
  const t = $('toast');
  t.textContent = text;
  t.classList.remove('hidden');
  setTimeout(() => t.classList.add('hidden'), 3000);
}

function show(view) {
  ['loginView', 'deniedView', 'appView'].forEach((id) =>
    $(id).classList.toggle('hidden', id !== view));
}

// ---------- Auth ----------
async function checkSession() {
  const { data: { session } } = await db.auth.getSession();
  if (!session) { show('loginView'); return; }
  currentUser = session.user;
  const { data: profile, error } = await db
    .from('profiles').select('is_admin').eq('id', currentUser.id).maybeSingle();
  if (error || !profile || profile.is_admin !== true) {
    $('deniedEmail').textContent = currentUser.email || '';
    show('deniedView');
    return;
  }
  $('adminEmail').textContent = currentUser.email || '';
  show('appView');
  loadDashboard();
  loadUsers();
  loadExercises();
  loadFoods();
  loadConfig();
  loadNotifications();
}

async function signIn() {
  const email = $('emailInput').value.trim();
  const password = $('passwordInput').value;
  const msg = $('loginMsg');
  if (!email || !password) {
    msg.textContent = 'Enter your email and password.';
    msg.className = 'msg error';
    return;
  }
  $('signInBtn').disabled = true;
  const { error } = await db.auth.signInWithPassword({ email, password });
  $('signInBtn').disabled = false;
  if (error) { msg.textContent = error.message; msg.className = 'msg error'; return; }
  msg.textContent = '';
  checkSession();
}
$('signInBtn').addEventListener('click', signIn);
$('passwordInput').addEventListener('keydown', (e) => {
  if (e.key === 'Enter') signIn();
});

async function signOut() {
  await db.auth.signOut();
  currentUser = null;
  show('loginView');
}
$('signOutBtn').addEventListener('click', signOut);
$('deniedSignOutBtn').addEventListener('click', signOut);

// ---------- Navigation ----------
document.querySelectorAll('.nav-item').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.nav-item').forEach((b) => b.classList.remove('active'));
    btn.classList.add('active');
    document.querySelectorAll('.section').forEach((s) => s.classList.add('hidden'));
    $('section-' + btn.dataset.section).classList.remove('hidden');
    const pt = $('pageTitle'); if (pt) pt.textContent = btn.dataset.title || btn.textContent.trim();
  });
});

// ---------- Dashboard ----------
async function countRows(table, filter) {
  let q = db.from(table).select('*', { count: 'exact', head: true });
  if (filter) q = filter(q);
  const { count, error } = await q;
  return error ? '–' : count;
}

async function loadDashboard() {
  const weekAgo = new Date(Date.now() - 7 * 24 * 3600 * 1000).toISOString().slice(0, 10);
  $('statUsers').textContent = await countRows('profiles');
  $('statOnboarded').textContent = await countRows('profiles',
    (q) => q.eq('onboarding_completed', true));
  $('statWorkouts').textContent = await countRows('workout_logs',
    (q) => q.gte('log_date', weekAgo));
  $('statMeals').textContent = await countRows('meal_logs',
    (q) => q.gte('log_date', weekAgo));

  const { data, error } = await db.from('profiles')
    .select('display_name, goal, created_at')
    .order('created_at', { ascending: false }).limit(5);
  $('recentUsers').innerHTML = error
    ? esc(error.message)
    : (data.length
        ? data.map((u) => `<div class="recent-row"><span class="avatar">${esc((u.display_name || 'U').trim().charAt(0).toUpperCase())}</span><span class="recent-main"><strong>${esc(u.display_name || 'Unnamed')}</strong><span class="muted small">${esc(u.goal || '—')}</span></span><span class="muted small">${fmtDate(u.created_at)}</span></div>`).join('')
        : 'No users yet.');
}

// ---------- Users ----------
async function loadUsers() {
  const { data, error } = await db.from('profiles')
    .select('*').order('created_at', { ascending: false });
  if (error) { toast(error.message); return; }
  allUsers = data;
  renderUsers();
}

function renderUsers() {
  const term = $('userSearch').value.trim().toLowerCase();
  const rows = allUsers.filter((u) =>
    !term || (u.display_name || '').toLowerCase().includes(term) ||
    (u.goal || '').toLowerCase().includes(term));
  $('usersEmpty').classList.toggle('hidden', rows.length > 0);
  $('usersBody').innerHTML = rows.map((u) => `
    <tr>
      <td><span class="user-cell"><span class="avatar">${esc((u.display_name || 'U').trim().charAt(0).toUpperCase())}</span><strong>${esc(u.display_name || 'Unnamed')}</strong>${u.is_admin ? '<span class="badge admin">Admin</span>' : ''}</span></td>
      <td>${esc(u.goal || '—')}</td>
      <td>${esc(u.weight_kg ?? '—')} → ${esc(u.target_kg ?? '—')} kg</td>
      <td>${esc(u.fitness_level || '—')}</td>
      <td><span class="badge ${u.onboarding_completed ? 'yes' : 'no'}">${u.onboarding_completed ? 'Onboarded' : 'Pending'}</span></td>
      <td><input type="checkbox" ${u.is_admin ? 'checked' : ''} onchange="toggleAdmin('${u.id}', this.checked)"></td>
      <td>${fmtDate(u.created_at)}</td>
      <td style="white-space:nowrap">
        <button class="btn-ghost btn-sm" onclick="viewUser('${u.id}')">View</button>
        <button class="btn-ghost btn-sm btn-danger" onclick="deleteUser('${u.id}')">Delete</button>
      </td>
    </tr>`).join('');
}

$('userSearch').addEventListener('input', renderUsers);
$('refreshUsersBtn').addEventListener('click', () => { loadUsers(); loadDashboard(); });

window.toggleAdmin = async (id, value) => {
  const { error } = await db.from('profiles').update({ is_admin: value }).eq('id', id);
  if (error) { toast(error.message); loadUsers(); return; }
  toast(value ? 'Admin access granted' : 'Admin access removed');
  loadUsers();
};

window.deleteUser = async (id) => {
  const user = allUsers.find((u) => u.id === id);
  if (!confirm(`Delete profile of "${user?.display_name || 'Unnamed'}"?\nThis removes their profile row (auth account stays).`)) return;
  const { error } = await db.from('profiles').delete().eq('id', id);
  if (error) { toast(error.message); return; }
  toast('Profile deleted');
  loadUsers(); loadDashboard();
};

window.viewUser = async (id) => {
  const u = allUsers.find((x) => x.id === id);
  if (!u) return;
  $('modalContent').innerHTML = '<p class="muted">Loading…</p>';
  $('userModal').classList.remove('hidden');
  const [weights, workouts, meals] = await Promise.all([
    db.from('weight_logs').select('*').eq('user_id', id).order('log_date', { ascending: false }).limit(10),
    db.from('workout_logs').select('*').eq('user_id', id).order('log_date', { ascending: false }).limit(10),
    db.from('meal_logs').select('*').eq('user_id', id).order('log_date', { ascending: false }).limit(10),
  ]);
  const list = (rows, fn) => rows && rows.length
    ? `<ul class="log-list">${rows.map(fn).join('')}</ul>`
    : '<p class="muted">None yet.</p>';
  $('modalContent').innerHTML = `
    <h3>${esc(u.display_name || 'Unnamed')}</h3>
    <div class="detail-grid">
      <div><span class="k">Goal:</span> ${esc(u.goal || '—')}</div>
      <div><span class="k">Gender:</span> ${esc(u.gender || '—')}</div>
      <div><span class="k">Height:</span> ${esc(u.height_cm ?? '—')} cm</div>
      <div><span class="k">Weight:</span> ${esc(u.weight_kg ?? '—')} → ${esc(u.target_kg ?? '—')} kg</div>
      <div><span class="k">Level:</span> ${esc(u.fitness_level || '—')}</div>
      <div><span class="k">Location:</span> ${esc(u.workout_location || '—')}</div>
      <div><span class="k">Frequency:</span> ${esc(u.frequency ?? '—')} days/week</div>
      <div><span class="k">Duration:</span> ${esc(u.duration_min ?? '—')} min</div>
      <div><span class="k">Meal plan:</span> ${esc(u.meal_plan || '—')}</div>
      <div><span class="k">Allergies:</span> ${esc(u.allergies || '—')}</div>
      <div><span class="k">Onboarded:</span> ${u.onboarding_completed ? 'Yes' : 'No'}</div>
      <div><span class="k">Joined:</span> ${fmtDate(u.created_at)}</div>
    </div>
    <h3>Weight logs</h3>${list(weights.data, (r) => `<li>${esc(r.log_date)} — ${esc(r.weight_kg)} kg</li>`)}
    <h3>Workout logs</h3>${list(workouts.data, (r) => `<li>${esc(r.log_date)} — ${esc(r.day_name || 'Workout')} (${esc(r.duration_min ?? '—')} min)</li>`)}
    <h3>Meal logs</h3>${list(meals.data, (r) => `<li>${esc(r.log_date)} — ${esc(r.meals || '')}</li>`)}`;
};

$('modalCloseBtn').addEventListener('click', () => $('userModal').classList.add('hidden'));
$('userModal').addEventListener('click', (e) => {
  if (e.target === $('userModal')) $('userModal').classList.add('hidden');
});

// ---------- Generic CRUD (exercises / foods) ----------
function setupCrud({ table, bodyId, formId, fields, renderRow, formTitleId, cancelBtnId, idFieldId }) {
  let rows = [];
  async function load() {
    const { data, error } = await db.from(table).select('*').order('name');
    if (error) { toast(error.message); return; }
    rows = data;
    $(bodyId).innerHTML = rows.map((r) => `
      <tr>${renderRow(r)}
        <td style="white-space:nowrap">
          <button class="btn-ghost btn-sm" data-edit="${r.id}">Edit</button>
          <button class="btn-ghost btn-sm btn-danger" data-del="${r.id}">Delete</button>
        </td></tr>`).join('') || '<tr><td class="muted">Nothing yet.</td></tr>';
    $(bodyId).querySelectorAll('[data-edit]').forEach((b) =>
      b.addEventListener('click', () => startEdit(b.dataset.edit)));
    $(bodyId).querySelectorAll('[data-del]').forEach((b) =>
      b.addEventListener('click', () => remove(b.dataset.del)));
  }
  function startEdit(id) {
    const row = rows.find((r) => String(r.id) === String(id));
    if (!row) return;
    $(idFieldId).value = row.id;
    fields.forEach(([inputId, column]) => { $(inputId).value = row[column] ?? ''; });
    $(formTitleId).textContent = 'Edit ' + (row.name || '');
    $(cancelBtnId).classList.remove('hidden');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }
  function resetForm() {
    $(formId).reset();
    $(idFieldId).value = '';
    $(formTitleId).textContent = formTitleId === 'exerciseFormTitle' ? 'Add exercise' : 'Add food';
    $(cancelBtnId).classList.add('hidden');
  }
  async function remove(id) {
    const row = rows.find((r) => String(r.id) === String(id));
    if (!confirm(`Delete "${row?.name}"?`)) return;
    const { error } = await db.from(table).delete().eq('id', id);
    if (error) { toast(error.message); return; }
    toast('Deleted'); load();
  }
  $(cancelBtnId).addEventListener('click', resetForm);
  $(formId).addEventListener('submit', async (e) => {
    e.preventDefault();
    const payload = {};
    fields.forEach(([inputId, column, numeric]) => {
      const v = $(inputId).value.trim();
      payload[column] = v === '' ? null : (numeric ? Number(v) : v);
    });
    payload.updated_at = new Date().toISOString();
    const id = $(idFieldId).value;
    const { error } = id
      ? await db.from(table).update(payload).eq('id', id)
      : await db.from(table).insert(payload);
    if (error) { toast(error.message); return; }
    toast('Saved'); resetForm(); load();
  });
  return load;
}

const loadExercises = setupCrud({
  table: 'exercises', bodyId: 'exercisesBody', formId: 'exerciseForm',
  formTitleId: 'exerciseFormTitle', cancelBtnId: 'exCancelBtn', idFieldId: 'exId',
  fields: [['exName', 'name'], ['exMuscle', 'muscle_group'], ['exSets', 'sets', true], ['exReps', 'reps']],
  renderRow: (r) => `<td><strong>${esc(r.name)}</strong></td><td>${esc(r.muscle_group || '—')}</td><td>${esc(r.sets ?? '—')}</td><td>${esc(r.reps || '—')}</td>`,
});

const loadFoods = setupCrud({
  table: 'foods', bodyId: 'foodsBody', formId: 'foodForm',
  formTitleId: 'foodFormTitle', cancelBtnId: 'foodCancelBtn', idFieldId: 'foodId',
  fields: [['foodName', 'name'], ['foodCategory', 'category'], ['foodKcal', 'kcal', true],
           ['foodProtein', 'protein_g', true], ['foodCarbs', 'carbs_g', true], ['foodFat', 'fat_g', true]],
  renderRow: (r) => `<td><strong>${esc(r.name)}</strong></td><td>${esc(r.category || '—')}</td><td>${esc(r.kcal ?? '—')}</td><td>${esc(r.protein_g ?? '—')} / ${esc(r.carbs_g ?? '—')} / ${esc(r.fat_g ?? '—')}</td>`,
});

// ---------- App control ----------
async function loadConfig() {
  const { data, error } = await db.from('app_config').select('*');
  if (error) { toast(error.message); return; }
  const cfg = Object.fromEntries(data.map((r) => [r.key, r.value]));
  $('cfgAnnouncement').value = cfg.announcement || '';
  $('cfgForceUpdate').value = cfg.force_update_version || '';
  $('cfgMaintenance').checked = cfg.maintenance_mode === 'true';
  $('cfgWeightLossDeficit').value = cfg.weight_loss_deficit || '750';
  $('cfgMuscleGainSurplus').value = cfg.muscle_gain_surplus || '300';
  $('cfgWeightGainSurplus').value = cfg.weight_gain_surplus || '300';
  $('cfgMinCalories').value = cfg.min_calories || '1200';
}

$('saveConfigBtn').addEventListener('click', async () => {
  const rows = [
    { key: 'announcement', value: $('cfgAnnouncement').value.trim() },
    { key: 'force_update_version', value: $('cfgForceUpdate').value.trim() },
    { key: 'maintenance_mode', value: $('cfgMaintenance').checked ? 'true' : 'false' },
    { key: 'weight_loss_deficit', value: String(Math.max(0, parseInt($('cfgWeightLossDeficit').value, 10) || 750)) },
    { key: 'muscle_gain_surplus', value: String(Math.max(0, parseInt($('cfgMuscleGainSurplus').value, 10) || 300)) },
    { key: 'weight_gain_surplus', value: String(Math.max(0, parseInt($('cfgWeightGainSurplus').value, 10) || 300)) },
    { key: 'min_calories', value: String(Math.max(800, parseInt($('cfgMinCalories').value, 10) || 1200)) },
  ].map((r) => ({ ...r, updated_at: new Date().toISOString() }));
  const { error } = await db.from('app_config').upsert(rows, { onConflict: 'key' });
  const msg = $('configMsg');
  msg.textContent = error ? error.message : 'Saved. The app reads this on next launch.';
  msg.className = 'msg ' + (error ? 'error' : 'ok');
});

// ---------- Notifications (queued; push not connected yet) ----------
async function loadNotifications() {
  const { data, error } = await db.from('notifications')
    .select('*').order('created_at', { ascending: false }).limit(20);
  $('notifList').innerHTML = error
    ? esc(error.message)
    : (data.length
        ? data.map((n) => `<div class="notif-card">
            <strong>${esc(n.title)}</strong>
            <span class="badge queued">${esc(n.status)}</span>
            <div>${esc(n.body)}</div>
            <div class="muted small">${new Date(n.created_at).toLocaleString()}</div>
          </div>`).join('')
        : 'No notifications queued yet.');
}

$('notifForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const { error } = await db.from('notifications').insert({
    title: $('notifTitle').value.trim(),
    body: $('notifBody').value.trim(),
    status: 'queued',
  });
  const msg = $('notifMsg');
  if (error) { msg.textContent = error.message; msg.className = 'msg error'; return; }
  msg.textContent = 'Queued. It will be sent once push (FCM) is connected.';
  msg.className = 'msg ok';
  e.target.reset();
  loadNotifications();
});

// ---------- Boot ----------
db.auth.onAuthStateChange((event) => {
  if (event === 'SIGNED_OUT') show('loginView');
});
checkSession();
