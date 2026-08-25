const COLORS = [
  {hex:'#ffffff',name:'기본'},{hex:'#f28b82',name:'빨강'},{hex:'#fbbc04',name:'주황'},
  {hex:'#fff475',name:'노랑'},{hex:'#ccff90',name:'초록'},{hex:'#a7ffeb',name:'청록'},
  {hex:'#cbf0f8',name:'파랑'},{hex:'#aecbfa',name:'남색'},{hex:'#d7aefb',name:'보라'},
  {hex:'#fdcfe8',name:'분홍'},{hex:'#e6c9a8',name:'갈색'},{hex:'#e8eaed',name:'회색'},
];

let memos = [], labels = [];
let currentView = 'all', activeLabel = null;
let editingMemoId = null, editPinned = false, editArchived = false;
let createColor = '#ffffff', editColor = '#ffffff';
let createLabelIds = new Set(), editLabelIds = new Set();
let searchTimer = null;

// ── Init ──
async function init() {
  await Promise.all([loadLabels(), loadMemos()]);
  renderColorDots('createColorDots', 'create');
  renderColorDots('editColorDots', 'edit');
}

async function loadMemos(q = '') {
  const url = q ? `/api/memos?q=${encodeURIComponent(q)}` : '/api/memos';
  memos = await fetchJson(url);
  renderNotes();
}

async function loadLabels() {
  labels = await fetchJson('/api/labels');
  renderLabelNav();
}

async function fetchJson(url, opts = {}) {
  const r = await fetch(url, opts);
  if (!r.ok) { const e = await r.json().catch(() => ({detail: r.statusText})); throw new Error(e.detail || r.statusText); }
  return r.status === 204 ? null : r.json();
}

// ── Color dots ──
function renderColorDots(containerId, mode) {
  const el = document.getElementById(containerId);
  el.innerHTML = COLORS.map(c => `
    <div class="color-dot ${(mode==='create'?createColor:editColor)===c.hex?'selected':''}"
         style="background:${c.hex};${c.hex==='#ffffff'?'border:1px solid #ccc':''}"
         title="${c.name}" onclick="selectColor('${c.hex}','${mode}')"></div>
  `).join('');
}

function selectColor(hex, mode) {
  if (mode === 'create') {
    createColor = hex;
    document.getElementById('createCard').style.background = hex === '#ffffff' ? '' : hex;
  } else {
    editColor = hex;
    document.getElementById('editModalBox').style.background = hex === '#ffffff' ? '' : hex;
  }
  renderColorDots(`${mode}ColorDots`, mode);
}

// ── Notes render ──
function getVisibleMemos() {
  if (currentView === 'archived') return memos.filter(m => m.archived);
  if (activeLabel) return memos.filter(m => !m.archived && m.labels.some(l => l.id === activeLabel));
  return memos.filter(m => !m.archived);
}

function renderNotes() {
  const visible = getVisibleMemos();
  const pinned = visible.filter(m => m.pinned);
  const others = visible.filter(m => !m.pinned);

  const pinnedSec = document.getElementById('pinnedSection');
  const otherTitle = document.getElementById('otherSectionTitle');
  const emptyState = document.getElementById('emptyState');

  pinnedSec.style.display = pinned.length ? '' : 'none';
  document.getElementById('pinnedGrid').innerHTML = pinned.map(noteCard).join('');
  document.getElementById('notesGrid').innerHTML = others.map(noteCard).join('');
  otherTitle.style.display = (pinned.length && others.length) ? '' : 'none';
  emptyState.style.display = visible.length === 0 ? '' : 'none';
}

function noteCard(m) {
  const bg = m.colorHex !== '#ffffff' ? `style="background:${m.colorHex}"` : '';
  const labelChips = m.labels.map(l => `<span class="label-chip">${l.name}</span>`).join('');
  const pinIcon = m.pinned
    ? `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M17 4a2 2 0 0 0-2-2H9a2 2 0 0 0-2 2v1H4v2h1v10H4v2h16v-2h-1V7h1V5h-3V4zm-2 1H9V4h6v1z"/></svg>`
    : `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M16 12V4h1V2H7v2h1v8l-2 2v2h5.2v6h1.6v-6H18v-2l-2-2z"/></svg>`;
  return `
    <div class="note-card" ${bg} onclick="openEdit(${m.id})">
      <button class="pin-btn ${m.pinned?'pinned':''}" title="${m.pinned?'고정 해제':'고정'}"
        onclick="event.stopPropagation();togglePin(${m.id},${m.pinned})">${pinIcon}</button>
      ${m.title ? `<div class="note-title">${esc(m.title)}</div>` : ''}
      ${m.content ? `<div class="note-content">${esc(m.content)}</div>` : ''}
      ${labelChips ? `<div class="note-labels">${labelChips}</div>` : ''}
      <div class="note-actions">
        <button class="icon-btn" title="삭제" onclick="event.stopPropagation();quickDelete(${m.id})">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M16 9v10H8V9h8m-1.5-6h-5l-1 1H5v2h14V4h-3.5l-1-1zM18 7H6v12c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7z"/></svg>
        </button>
        <button class="icon-btn" title="${m.archived?'보관 해제':'보관'}" onclick="event.stopPropagation();toggleArchiveById(${m.id},${m.archived})">
          <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M20.54 5.23l-1.39-1.68C18.88 3.21 18.47 3 18 3H6c-.47 0-.88.21-1.16.55L3.46 5.23C3.17 5.57 3 6.02 3 6.5V19c0 1.1.9 2 2 2h14c1.1 0 2-.9 2-2V6.5c0-.48-.17-.93-.46-1.27zM12 17.5L6.5 12H10v-2h4v2h3.5L12 17.5zM5.12 5l.82-1h12l.93 1H5.12z"/></svg>
        </button>
      </div>
    </div>`;
}

function esc(s) { return (s||'').replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;'); }

// ── View switch ──
function switchView(view, el) {
  currentView = view; activeLabel = null;
  document.querySelectorAll('.nav-item,.label-nav-item').forEach(n => n.classList.remove('active'));
  el.classList.add('active');
  document.getElementById('createCard').style.display = view === 'archived' ? 'none' : '';
  renderNotes();
}

function switchLabelView(labelId, el) {
  currentView = 'label'; activeLabel = labelId;
  document.querySelectorAll('.nav-item,.label-nav-item').forEach(n => n.classList.remove('active'));
  el.classList.add('active');
  document.getElementById('createCard').style.display = '';
  renderNotes();
}

// ── Label nav ──
function renderLabelNav() {
  const sec = document.getElementById('labelNavSection');
  if (!labels.length) { sec.innerHTML = ''; return; }
  sec.innerHTML = `<div class="nav-section">라벨</div>` +
    labels.map(l => `
      <div class="label-nav-item" onclick="switchLabelView(${l.id},this)">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M17.63 5.84C17.27 5.33 16.67 5 16 5L5 5.01C3.9 5.01 3 5.9 3 7v10c0 1.1.9 1.99 2 1.99L16 19c.67 0 1.27-.33 1.63-.84L22 12l-4.37-6.16z"/></svg>
        ${esc(l.name)}
      </div>`).join('');
}

// ── Create ──
function expandCreate() {
  document.getElementById('createPlaceholder').style.display = 'none';
  document.getElementById('createForm').style.display = '';
  document.getElementById('createTitle').focus();
}

function closeCreate() {
  document.getElementById('createPlaceholder').style.display = '';
  document.getElementById('createForm').style.display = 'none';
  document.getElementById('createTitle').value = '';
  document.getElementById('createContent').value = '';
  createLabelIds = new Set();
  createColor = '#ffffff';
  document.getElementById('createCard').style.background = '';
  renderCreateLabels();
  renderColorDots('createColorDots', 'create');
  document.getElementById('createLabelDropdown').style.display = 'none';
}

async function saveNewMemo() {
  const title = document.getElementById('createTitle').value;
  const content = document.getElementById('createContent').value;
  if (!title.trim() && !content.trim()) { closeCreate(); return; }
  try {
    await fetchJson('/api/memos', {
      method: 'POST', headers: {'Content-Type':'application/json'},
      body: JSON.stringify({ title, content, colorHex: createColor, labelIds: [...createLabelIds] }),
    });
    closeCreate();
    await loadMemos();
    showToast('메모가 저장되었습니다');
  } catch(e) { showToast('오류: ' + e.message); }
}

// ── Label picker (shared) ──
function toggleLabelPicker(mode) {
  const dd = document.getElementById(`${mode}LabelDropdown`);
  dd.style.display = dd.style.display === 'none' ? '' : 'none';
  if (dd.style.display !== 'none') renderLabelDropdown(mode);
}

function renderLabelDropdown(mode) {
  const ids = mode === 'create' ? createLabelIds : editLabelIds;
  const dd = document.getElementById(`${mode}LabelDropdown`);
  dd.innerHTML = labels.length
    ? labels.map(l => `
        <label class="label-dropdown-item">
          <input type="checkbox" ${ids.has(l.id)?'checked':''} onchange="toggleLabelCheck(${l.id},'${mode}',this.checked)" />
          ${esc(l.name)}
        </label>`).join('')
    : '<div style="padding:8px 16px;color:#999;font-size:13px">라벨 없음</div>';
}

function toggleLabelCheck(labelId, mode, checked) {
  if (mode === 'create') { checked ? createLabelIds.add(labelId) : createLabelIds.delete(labelId); renderCreateLabels(); }
  else { checked ? editLabelIds.add(labelId) : editLabelIds.delete(labelId); renderEditLabels(); }
}

function renderCreateLabels() {
  document.getElementById('createSelectedLabels').innerHTML =
    [...createLabelIds].map(id => {
      const l = labels.find(x => x.id === id);
      return l ? `<span class="label-chip">${esc(l.name)} <span class="rm" onclick="createLabelIds.delete(${id});renderCreateLabels();renderLabelDropdown('create')">×</span></span>` : '';
    }).join('');
}

function renderEditLabels() {
  document.getElementById('editSelectedLabels').innerHTML =
    [...editLabelIds].map(id => {
      const l = labels.find(x => x.id === id);
      return l ? `<span class="label-chip">${esc(l.name)} <span class="rm" onclick="editLabelIds.delete(${id});renderEditLabels();renderLabelDropdown('edit')">×</span></span>` : '';
    }).join('');
}

// ── Edit modal ──
function openEdit(id) {
  const m = memos.find(x => x.id === id);
  if (!m) return;
  editingMemoId = id; editPinned = m.pinned; editArchived = m.archived;
  editColor = m.colorHex || '#ffffff';
  editLabelIds = new Set(m.labels.map(l => l.id));
  document.getElementById('editTitle').value = m.title || '';
  document.getElementById('editContent').value = m.content || '';
  document.getElementById('editModalBox').style.background = editColor !== '#ffffff' ? editColor : '';
  renderEditLabels();
  renderColorDots('editColorDots', 'edit');
  document.getElementById('editModal').classList.add('open');
  document.getElementById('editLabelDropdown').style.display = 'none';
}

function closeEditModal(e) {
  if (e && e.target !== document.getElementById('editModal')) return;
  document.getElementById('editModal').classList.remove('open');
}

async function saveEditMemo() {
  const title = document.getElementById('editTitle').value;
  const content = document.getElementById('editContent').value;
  try {
    await fetchJson(`/api/memos/${editingMemoId}`, {
      method: 'PUT', headers: {'Content-Type':'application/json'},
      body: JSON.stringify({ title, content, colorHex: editColor, pinned: editPinned, archived: editArchived, labelIds: [...editLabelIds] }),
    });
    document.getElementById('editModal').classList.remove('open');
    await loadMemos();
    showToast('저장되었습니다');
  } catch(e) { showToast('오류: ' + e.message); }
}

function toggleArchive() {
  editArchived = !editArchived;
  showToast(editArchived ? '보관됩니다' : '보관 해제됩니다');
}

async function deleteMemo() {
  if (!confirm('삭제하시겠습니까?')) return;
  try {
    await fetchJson(`/api/memos/${editingMemoId}`, { method: 'DELETE' });
    document.getElementById('editModal').classList.remove('open');
    await loadMemos();
    showToast('삭제되었습니다');
  } catch(e) { showToast('오류: ' + e.message); }
}

async function quickDelete(id) {
  if (!confirm('삭제하시겠습니까?')) return;
  try {
    await fetchJson(`/api/memos/${id}`, { method: 'DELETE' });
    await loadMemos();
    showToast('삭제되었습니다');
  } catch(e) { showToast('오류: ' + e.message); }
}

async function togglePin(id, pinned) {
  const m = memos.find(x => x.id === id);
  if (!m) return;
  try {
    await fetchJson(`/api/memos/${id}`, {
      method: 'PUT', headers: {'Content-Type':'application/json'},
      body: JSON.stringify({ title: m.title, content: m.content, colorHex: m.colorHex, pinned: !pinned, archived: m.archived, labelIds: m.labels.map(l=>l.id) }),
    });
    await loadMemos();
  } catch(e) { showToast('오류: ' + e.message); }
}

async function toggleArchiveById(id, archived) {
  const m = memos.find(x => x.id === id);
  if (!m) return;
  try {
    await fetchJson(`/api/memos/${id}`, {
      method: 'PUT', headers: {'Content-Type':'application/json'},
      body: JSON.stringify({ title: m.title, content: m.content, colorHex: m.colorHex, pinned: m.pinned, archived: !archived, labelIds: m.labels.map(l=>l.id) }),
    });
    await loadMemos();
    showToast(archived ? '보관 해제되었습니다' : '보관되었습니다');
  } catch(e) { showToast('오류: ' + e.message); }
}

// ── Label manager ──
document.getElementById('btnLabelMgr').onclick = () => {
  renderLabelMgr();
  document.getElementById('labelMgrModal').classList.add('open');
};

function closeLabelMgr(e) {
  if (e && e.target !== document.getElementById('labelMgrModal')) return;
  document.getElementById('labelMgrModal').classList.remove('open');
}

function renderLabelMgr() {
  document.getElementById('labelMgrList').innerHTML = labels.map(l => `
    <li class="label-mgr-item" id="lmgr-${l.id}">
      <svg width="18" height="18" viewBox="0 0 24 24" fill="#5f6368"><path d="M17.63 5.84C17.27 5.33 16.67 5 16 5L5 5.01C3.9 5.01 3 5.9 3 7v10c0 1.1.9 1.99 2 1.99L16 19c.67 0 1.27-.33 1.63-.84L22 12l-4.37-6.16z"/></svg>
      <input type="text" value="${esc(l.name)}" id="lname-${l.id}"
        onkeydown="if(event.key==='Enter') saveLabel(${l.id})" />
      <button class="icon-btn" title="저장" onclick="saveLabel(${l.id})">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/></svg>
      </button>
      <button class="icon-btn" title="삭제" onclick="deleteLabel(${l.id})" style="color:#d32f2f">
        <svg width="16" height="16" viewBox="0 0 24 24" fill="currentColor"><path d="M16 9v10H8V9h8m-1.5-6h-5l-1 1H5v2h14V4h-3.5l-1-1zM18 7H6v12c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7z"/></svg>
      </button>
    </li>`).join('');
}

async function addLabel() {
  const input = document.getElementById('newLabelInput');
  const name = input.value.trim();
  if (!name) return;
  try {
    await fetchJson('/api/labels', { method:'POST', headers:{'Content-Type':'application/json'}, body: JSON.stringify({name}) });
    input.value = '';
    await loadLabels();
    renderLabelMgr();
    showToast('라벨이 추가되었습니다');
  } catch(e) { showToast('오류: ' + e.message); }
}

async function saveLabel(id) {
  const name = document.getElementById(`lname-${id}`).value.trim();
  if (!name) return;
  try {
    await fetchJson(`/api/labels/${id}`, { method:'PUT', headers:{'Content-Type':'application/json'}, body: JSON.stringify({name}) });
    await loadLabels();
    renderLabelMgr();
    showToast('라벨이 수정되었습니다');
  } catch(e) { showToast('오류: ' + e.message); }
}

async function deleteLabel(id) {
  if (!confirm('라벨을 삭제하시겠습니까?')) return;
  try {
    await fetchJson(`/api/labels/${id}`, { method:'DELETE' });
    await loadLabels();
    renderLabelMgr();
    await loadMemos();
    showToast('라벨이 삭제되었습니다');
  } catch(e) { showToast('오류: ' + e.message); }
}

// ── Search ──
document.getElementById('searchInput').addEventListener('input', e => {
  clearTimeout(searchTimer);
  searchTimer = setTimeout(() => loadMemos(e.target.value), 300);
});

// ── Toast ──
function showToast(msg) {
  const t = document.getElementById('toast');
  t.textContent = msg; t.classList.add('show');
  setTimeout(() => t.classList.remove('show'), 2500);
}

// ── Close dropdowns on outside click ──
document.addEventListener('click', e => {
  ['createLabelDropdown','editLabelDropdown'].forEach(id => {
    const dd = document.getElementById(id);
    if (!dd.contains(e.target) && !e.target.closest('.label-picker')) {
      dd.style.display = 'none';
    }
  });
});

// ── 보안 설정 모달 ──
let securityQrLoaded = false;
async function openSecurityModal() {
  document.getElementById('securityModal').classList.add('open');
  if (securityQrLoaded) return;
  try {
    const res = await fetch('/api/totp/setup');
    const data = await res.json();
    document.getElementById('securityQrImage').src = data.qrDataUri;
    document.getElementById('securitySecretBox').textContent = data.secret;
    securityQrLoaded = true;
  } catch {
    document.getElementById('securitySecretBox').textContent = '로드 실패. 새로고침 후 다시 시도하세요.';
  }
}
function closeSecurityModal(e) {
  if (e && e.target !== document.getElementById('securityModal')) return;
  document.getElementById('securityModal').classList.remove('open');
}

// ── 로그아웃 ──
async function doLogout() {
  await fetch('/api/totp/logout', { method: 'POST' });
  window.location.replace('/login.html');
}

init();
