const app = document.querySelector('#app');
const notices = document.querySelector('#notices');
let user = null;
let state = null;
let activeDialog = null;
let bookFilters = { q: '', category: 'all', availability: 'all', sort: 'title' };

const esc = (value = '') => String(value).replace(/[&<>"']/g, (char) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' })[char]);
const date = (value) => value ? new Date(`${value.slice(0, 10)}T12:00:00`).toLocaleDateString(undefined, { year: 'numeric', month: 'short', day: 'numeric' }) : '—';
const money = (n) => `$${Number(n || 0).toFixed(2)}`;
const isLibrarian = () => user?.role === 'LIBRARIAN';

async function api(url, options = {}) {
  const response = await fetch(url, { credentials: 'same-origin', ...options, headers: { ...(options.body ? { 'Content-Type': 'application/json' } : {}), ...options.headers } });
  const result = await response.json().catch(() => ({}));
  if (!response.ok) throw new Error(result.error || `Request failed (${response.status}).`);
  return result;
}
const send = (url, method = 'POST', body) => api(url, { method, ...(body ? { body: JSON.stringify(body) } : {}) });

function toast(message, kind = 'success') {
  const item = document.createElement('div'); item.className = `notice ${kind}`; item.textContent = message; notices.append(item); setTimeout(() => item.remove(), 3500);
}
function go(route) { location.hash = route; }
function route() { return (location.hash.slice(1) || (isLibrarian() ? 'dashboard' : 'books')).split('?')[0]; }

function shell(content, active) {
  const links = [
    ['dashboard', 'Overview', '⌂', true], ['books', 'Book catalogue', '▤', true],
    ['members', 'Members', '♙', isLibrarian()], ['loans', 'Loans', '↗', isLibrarian()],
    ['reservations', 'Reservations', '☆', true], ['my-library', 'My library', '▣', !isLibrarian()]
  ].filter(([, , , show]) => show);
  return `<div class="layout"><aside class="sidebar"><a class="brand" href="#dashboard"><span class="brand-mark">A</span><span><b>Athenaeum</b><small>PUBLIC LIBRARY</small></span></a><div class="side-label">LIBRARY</div><nav>${links.map(([id, label, icon]) => `<a class="nav-link ${active === id ? 'active' : ''}" href="#${id}"><span aria-hidden="true">${icon}</span>${label}</a>`).join('')}</nav><div class="sidebar-bottom"><div class="mini-profile"><span class="avatar">${esc(initials(user.fullName))}</span><span><b>${esc(user.fullName)}</b><small>${isLibrarian() ? 'Librarian' : 'Member'}</small></span></div><button class="text-button" id="logout">Sign out <span aria-hidden="true">↗</span></button></div></aside><main class="main"><header class="topbar"><span class="eyebrow">CYPERS KNOWLEDGE HUB</span><span class="top-date">${new Date().toLocaleDateString(undefined, { weekday: 'long', month: 'long', day: 'numeric' })}</span></header><section class="content">${content}</section></main></div><dialog id="dialog" class="dialog"></dialog>`;
}
function initials(name) { return String(name || 'U').trim().split(/\s+/).map((part) => part[0]).slice(0, 2).join('').toUpperCase(); }
function pageHead(kicker, title, description, action = '') { return `<div class="page-head"><div><p class="eyebrow">${kicker}</p><h1>${title}</h1><p class="subhead">${description}</p></div>${action}</div>`; }
function actionButton(label, action, primary = true) { return `<button class="button ${primary ? 'primary' : 'secondary'}" data-action="${action}">${label}</button>`; }
function bookCover(book, large = false) { return `<div class="book-cover ${large ? 'large' : ''}" style="--cover:${esc(book.accentColor || '#214663')}"><span>${esc(book.title.replace(/^(the|a|an)\s+/i, '').split(/\s+/).slice(0, 2).map((part) => part[0]).join('').toUpperCase())}</span><small>${esc(book.category)}</small></div>`; }
function status(text, type = '') { return `<span class="pill ${type}">${esc(text)}</span>`; }

function dashboard() {
  const stats = state.stats;
  const cards = isLibrarian() ? [['Books in collection', stats.books, 'catalogue titles'], ['Total copies', stats.copies, 'across all shelves'], ['Active members', stats.members, 'member accounts'], ['Currently on loan', stats.activeLoans, `${stats.overdueLoans} overdue`]] : [['Books in collection', stats.books, 'browse the catalogue'], ['My active loans', state.loans.filter((l) => l.status === 'ACTIVE').length, 'including renewals'], ['My reservations', state.reservations.filter((r) => r.status === 'WAITING').length, 'waiting for a copy'], ['Overdue items', state.loans.filter((l) => l.overdue).length, 'please return promptly']];
  const recent = [...state.loans].sort((a, b) => b.loanDate.localeCompare(a.loanDate)).slice(0, 5);
  return `${pageHead('YOUR LIBRARY AT A GLANCE', `Welcome back, ${esc(user.fullName.split(' ')[0])}.`, 'A considered collection, ready when you are.', isLibrarian() ? actionButton('Add a book', 'book-new') : actionButton('Browse catalogue', 'navigate-books'))}<div class="stats-grid">${cards.map(([label, value, hint], i) => `<article class="stat-card"><span class="stat-symbol">${['▤','◫','♙','↗'][i]}</span><p>${label}</p><strong>${value}</strong><small>${hint}</small></article>`).join('')}</div><div class="section-title"><div><p class="eyebrow">RECENT ACTIVITY</p><h2>${isLibrarian() ? 'Latest loans' : 'Your latest loans'}</h2></div><a href="#${isLibrarian() ? 'loans' : 'my-library'}">View all <span>→</span></a></div>${recent.length ? `<div class="table-wrap"><table><thead><tr><th>Book</th>${isLibrarian() ? '<th>Member</th>' : ''}<th>Borrowed</th><th>Due date</th><th>Status</th></tr></thead><tbody>${recent.map((l) => `<tr><td><b>${esc(l.book?.title || 'Removed book')}</b><small>${esc(l.book?.author || '')}</small></td>${isLibrarian() ? `<td>${esc(l.member?.fullName || 'Unknown')}</td>` : ''}<td>${date(l.loanDate)}</td><td>${date(l.dueDate)}</td><td>${l.status === 'RETURNED' ? status('Returned', 'muted') : l.overdue ? status('Overdue', 'danger') : status('On loan', 'good')}</td></tr>`).join('')}</tbody></table></div>` : '<div class="empty">No loan activity yet.</div>'}`;
}

function booksPage() {
  const categories = [...new Set(state.books.map((b) => b.category))].sort();
  const q = esc(bookFilters.q);
  const books = state.books.filter((b) => !q || `${b.title} ${b.author} ${b.isbn} ${b.category}`.toLowerCase().includes(q.toLowerCase())).filter((b) => bookFilters.category === 'all' || b.category === bookFilters.category).filter((b) => bookFilters.availability === 'all' || (bookFilters.availability === 'available' ? b.availableCopies > 0 : b.availableCopies === 0)).sort((a, b) => bookFilters.sort === 'author' ? a.author.localeCompare(b.author) : bookFilters.sort === 'newest' ? b.publicationYear - a.publicationYear : a.title.localeCompare(b.title));
  return `${pageHead('THE COLLECTION', 'Book catalogue', `${state.books.length} titles to explore. Search, filter, and find your next read.`, isLibrarian() ? actionButton('＋ Add book', 'book-new') : '')}<div class="filters"><label class="search"><span>⌕</span><input id="book-search" type="search" value="${q}" placeholder="Search title, author, ISBN…" aria-label="Search books"></label><select id="category-filter" aria-label="Filter by category"><option value="all">All categories</option>${categories.map((c) => `<option ${bookFilters.category === c ? 'selected' : ''}>${esc(c)}</option>`).join('')}</select><select id="availability-filter" aria-label="Filter by availability"><option value="all">Any availability</option><option value="available" ${bookFilters.availability === 'available' ? 'selected' : ''}>Available</option><option value="unavailable" ${bookFilters.availability === 'unavailable' ? 'selected' : ''}>Checked out</option></select><select id="sort-filter" aria-label="Sort books"><option value="title">Sort: title</option><option value="author" ${bookFilters.sort === 'author' ? 'selected' : ''}>Sort: author</option><option value="newest" ${bookFilters.sort === 'newest' ? 'selected' : ''}>Sort: newest</option></select></div><div class="book-grid">${books.map((book) => `<article class="book-card">${bookCover(book)}<div class="book-info"><div class="book-meta">${esc(book.category)} ${book.availableCopies ? status(`${book.availableCopies} available`, 'good') : status('Checked out', 'danger')}</div><h3>${esc(book.title)}</h3><p class="muted">${esc(book.author)}</p><p class="book-description">${esc(book.description || '')}</p><div class="book-foot"><span>${esc(book.shelfLocation || '—')} · ${book.publicationYear || 'Year unknown'}</span>${isLibrarian() ? `<span><button class="icon-button" data-action="book-edit" data-id="${book.id}" aria-label="Edit ${esc(book.title)}">Edit</button> <button class="icon-button danger-text" data-action="book-delete" data-id="${book.id}" aria-label="Remove ${esc(book.title)}">Remove</button></span>` : book.availableCopies ? `<button class="text-button" data-action="borrow-request" data-id="${book.id}">Request →</button>` : `<button class="text-button" data-action="reserve" data-id="${book.id}">Reserve →</button>`}</div></div></article>`).join('') || '<div class="empty">No books match these filters.</div>'}</div>`;
}

function membersPage() {
  const active = state.members.filter((m) => m.active).length;
  return `${pageHead('PEOPLE & ACCOUNTS', 'Members', `${active} active members · ${state.members.length} accounts`, actionButton('＋ Add member', 'member-new'))}<div class="toolbar"><label class="search"><span>⌕</span><input id="member-search" type="search" placeholder="Search name, email, code…" aria-label="Search members"></label><select id="member-status"><option value="all">All statuses</option><option value="true">Active</option><option value="false">Inactive</option></select></div><div id="member-table" class="table-wrap"><table><thead><tr><th>Member</th><th>Member code</th><th>Department</th><th>Joined</th><th>Status</th><th></th></tr></thead><tbody>${state.members.map((m) => `<tr data-member-row="${esc(`${m.fullName} ${m.email} ${m.memberCode} ${m.department}`.toLowerCase())}" data-active="${m.active}"><td><span class="person-cell"><span class="avatar">${initials(m.fullName)}</span><span><b>${esc(m.fullName)}</b><small>${esc(m.email)}</small></span></span></td><td>${esc(m.memberCode)}</td><td>${esc(m.department || '—')}</td><td>${date(m.joinedDate)}</td><td>${m.active ? status('Active', 'good') : status('Inactive', 'muted')}</td><td class="row-actions"><button class="icon-button" data-action="member-edit" data-id="${m.id}">Edit</button><button class="icon-button danger-text" data-action="member-delete" data-id="${m.id}">Remove</button></td></tr>`).join('')}</tbody></table><p class="empty hidden" id="no-members">No members match.</p></div>`;
}

function loansPage() {
  const loans = [...state.loans].sort((a, b) => b.loanDate.localeCompare(a.loanDate));
  return `${pageHead('LENDING DESK', 'Loans', `${loans.filter((l) => l.status === 'ACTIVE').length} active loans · ${loans.filter((l) => l.overdue).length} overdue`, actionButton('＋ New loan', 'loan-new'))}<div class="table-wrap"><table><thead><tr><th>Book</th><th>Member</th><th>Loan date</th><th>Due date</th><th>Renewals</th><th>Status</th><th>Actions</th></tr></thead><tbody>${loans.map((l) => `<tr><td><b>${esc(l.book?.title || 'Removed book')}</b><small>${esc(l.book?.isbn || '')}</small></td><td>${esc(l.member?.fullName || 'Unknown')}</td><td>${date(l.loanDate)}</td><td>${date(l.dueDate)}</td><td>${l.renewalsCount}/${state.policy.maxRenewals}</td><td>${l.status === 'RETURNED' ? status('Returned', 'muted') : l.overdue ? status('Overdue', 'danger') : status('On loan', 'good')}</td><td class="row-actions">${l.status === 'ACTIVE' ? `<button class="icon-button" data-action="loan-renew" data-id="${l.id}">Renew</button><button class="icon-button" data-action="loan-return" data-id="${l.id}">Return</button>` : '—'}</td></tr>`).join('') || '<tr><td colspan="7">No loans yet.</td></tr>'}</tbody></table></div>`;
}

function reservationsPage() {
  const reservations = [...state.reservations].sort((a, b) => b.reservedAt.localeCompare(a.reservedAt));
  return `${pageHead('HOLD QUEUE', 'Reservations', `${reservations.filter((r) => r.status === 'WAITING').length} waiting reservations`, actionButton('＋ New reservation', 'reservation-new'))}<div class="table-wrap"><table><thead><tr><th>Book</th><th>Member</th><th>Requested</th><th>Status</th><th></th></tr></thead><tbody>${reservations.map((r) => `<tr><td><b>${esc(r.book?.title || 'Removed book')}</b><small>${esc(r.book?.author || '')}</small></td><td>${esc(r.member?.fullName || 'Unknown')}</td><td>${date(r.reservedAt)}</td><td>${r.status === 'WAITING' ? status('Waiting', 'warm') : status(r.status, 'muted')}</td><td>${r.status === 'WAITING' ? `<button class="icon-button" data-action="reservation-cancel" data-id="${r.id}">Cancel</button>` : '—'}</td></tr>`).join('') || '<tr><td colspan="5">No reservations.</td></tr>'}</tbody></table></div>`;
}

function myLibraryPage() {
  const loans = state.loans;
  return `${pageHead('YOUR ACCOUNT', 'My library', 'Keep track of your reading, due dates, and holds.')}<div class="stats-grid compact-stats"><article class="stat-card"><p>Active loans</p><strong>${loans.filter((l) => l.status === 'ACTIVE').length}</strong></article><article class="stat-card"><p>Returned books</p><strong>${loans.filter((l) => l.status === 'RETURNED').length}</strong></article><article class="stat-card"><p>Reservations</p><strong>${state.reservations.filter((r) => r.status === 'WAITING').length}</strong></article></div><div class="section-title"><div><p class="eyebrow">CURRENTLY BORROWED</p><h2>Your loans</h2></div></div><div class="table-wrap"><table><thead><tr><th>Book</th><th>Borrowed</th><th>Due date</th><th>Status</th><th></th></tr></thead><tbody>${loans.map((l) => `<tr><td><b>${esc(l.book?.title || 'Removed book')}</b><small>${esc(l.book?.author || '')}</small></td><td>${date(l.loanDate)}</td><td>${date(l.dueDate)}</td><td>${l.status === 'RETURNED' ? status('Returned', 'muted') : l.overdue ? status('Overdue', 'danger') : status('On loan', 'good')}</td><td>${l.status === 'ACTIVE' && !l.overdue ? `<button class="icon-button" data-action="loan-renew" data-id="${l.id}">Renew</button>` : ''}</td></tr>`).join('') || '<tr><td colspan="5">No loans yet.</td></tr>'}</tbody></table></div><div class="section-title spaced"><div><p class="eyebrow">ON YOUR HOLD LIST</p><h2>Reservations</h2></div></div><div class="table-wrap"><table><thead><tr><th>Book</th><th>Requested</th><th>Status</th><th></th></tr></thead><tbody>${state.reservations.map((r) => `<tr><td><b>${esc(r.book?.title || 'Removed book')}</b></td><td>${date(r.reservedAt)}</td><td>${status(r.status, r.status === 'WAITING' ? 'warm' : 'muted')}</td><td>${r.status === 'WAITING' ? `<button class="icon-button" data-action="reservation-cancel" data-id="${r.id}">Cancel</button>` : ''}</td></tr>`).join('') || '<tr><td colspan="4">No reservations.</td></tr>'}</tbody></table></div>`;
}

function render() {
  if (!user) return renderLogin();
  if (!state) { app.innerHTML = '<main class="loading">Loading your library…</main>'; return; }
  const current = route();
  const pages = { dashboard, books: booksPage, members: membersPage, loans: loansPage, reservations: reservationsPage, 'my-library': myLibraryPage };
  const allowed = ['dashboard', 'books', 'reservations', isLibrarian() ? 'members' : 'my-library', ...(isLibrarian() ? ['loans'] : [])];
  const page = pages[allowed.includes(current) ? current : allowed[0]];
  app.innerHTML = shell(page(), allowed.includes(current) ? current : allowed[0]);
  document.querySelector('#logout')?.addEventListener('click', logout);
}

function renderLogin(error = '') {
  app.innerHTML = `<main class="login-layout"><section class="login-art"><a class="brand light" href="#"><span class="brand-mark">A</span><span><b>Athenaeum</b><small>PUBLIC LIBRARY</small></span></a><div class="login-quote"><span class="eyebrow">A PLACE FOR EVERY IDEA</span><h1>Good books.<br>Good company.<br><i>Room to think.</i></h1><p>Explore a collection built for curiosity and connection.</p></div><span class="login-art-foot">CYPERS KNOWLEDGE HUB · EST. 2026</span></section><section class="login-panel"><div class="login-form-wrap login-card"><span class="eyebrow">MEMBER ACCESS</span><h2>Welcome back.</h2><p class="muted">Sign in to your library account.</p>${error ? `<div class="form-error" role="alert">${esc(error)}</div>` : ''}<form id="login-form"><label>Email address<input name="email" type="email" autocomplete="username" required autofocus></label><label>Password<div class="password-control"><input id="login-password" name="password" type="password" autocomplete="current-password" required><button class="password-toggle" type="button" data-action="password-toggle" aria-controls="login-password" aria-label="Show password" aria-pressed="false">Show</button></div></label><button class="button primary full" type="submit">Sign in <span aria-hidden="true">→</span></button></form><details class="demo-details"><summary>Demo accounts</summary><p><b>Librarian</b> librarian@athenaeum.edu · librarian123</p><p><b>Member</b> claire.bennett@athenaeum.edu · member123</p></details></div><span class="login-foot">Thoughtful reading starts here.</span></section></main>`;
}

function formField(label, name, value = '', type = 'text', required = false, extra = '') { return `<label>${label}<input name="${name}" type="${type}" value="${esc(value)}" ${required ? 'required' : ''} ${extra}></label>`; }
function passwordField(label, name, required = false, extra = '') {
  const id = `password-${name}`;
  return `<label>${label}<div class="password-control"><input id="${id}" name="${name}" type="password" autocomplete="new-password" ${required ? 'required' : ''} ${extra}><button class="password-toggle" type="button" data-action="password-toggle" aria-controls="${id}" aria-label="Show password" aria-pressed="false">Show</button></div></label>`;
}
function openDialog(title, body, submitLabel, kind) {
  const dialog = document.querySelector('#dialog'); activeDialog = kind;
  dialog.innerHTML = `<form id="modal-form" method="dialog"><div class="dialog-head"><div><p class="eyebrow">LIBRARY DESK</p><h2>${title}</h2></div><button type="button" class="close-button" data-action="dialog-close" aria-label="Close">×</button></div><div class="dialog-body">${body}</div><div class="dialog-actions"><button type="button" class="button secondary" data-action="dialog-close">Cancel</button><button class="button primary" type="submit">${submitLabel}</button></div></form>`;
  dialog.showModal();
}
function bookDialog(book = {}) {
  openDialog(book.id ? 'Edit book' : 'Add a book', `${formField('Title','title',book.title,'text',true)}${formField('Author','author',book.author,'text',true)}${formField('ISBN','isbn',book.isbn,'text',true)}<div class="form-row">${formField('Category','category',book.category,'text',true)}${formField('Copies','totalCopies',book.totalCopies ?? 1,'number',true,'min="1"')}</div><div class="form-row">${formField('Publication year','publicationYear',book.publicationYear,'number',false,'min="0" max="2100"')}${formField('Shelf location','shelfLocation',book.shelfLocation)}</div>${formField('Publisher','publisher',book.publisher)}${formField('Description','description',book.description)}<input type="hidden" name="id" value="${book.id || ''}">`, book.id ? 'Save book' : 'Add book', 'book');
}
function memberDialog(member = {}) {
  openDialog(member.id ? 'Edit member' : 'Add a member', `${formField('Full name','fullName',member.fullName,'text',true)}${formField('Email','email',member.email,'email',true)}<div class="form-row">${formField('Member code','memberCode',member.memberCode,'text',true)}${formField('Department','department',member.department)}</div>${formField('Phone','phone',member.phone,'tel')}${member.id ? '' : passwordField('Initial password','password',true,'minlength="6"')}${member.id ? passwordField('New password (optional)','password',false,'minlength="6"') : ''}<label class="check-label"><input name="active" type="checkbox" ${member.active !== false ? 'checked' : ''}> Account active</label><input type="hidden" name="id" value="${member.id || ''}">`, member.id ? 'Save member' : 'Create member', 'member');
}
function loanDialog() {
  const members = state.members.filter((m) => m.role === 'MEMBER' && m.active);
  openDialog('Create a loan', `<label>Book<select name="bookId" required>${state.books.filter((b) => b.availableCopies > 0).map((b) => `<option value="${b.id}">${esc(b.title)} (${b.availableCopies} available)</option>`).join('')}</select></label><label>Member<select name="memberId" required>${members.map((m) => `<option value="${m.id}">${esc(m.fullName)} · ${esc(m.memberCode)}</option>`).join('')}</select></label>${formField('Notes','notes')}`, 'Create loan', 'loan');
}
function reservationDialog(bookId = '') {
  const members = state.members.filter((m) => m.role === 'MEMBER' && m.active);
  const candidates = state.books.filter((b) => !b.availableCopies);
  openDialog('Place a reservation', `<label>Book<select name="bookId" required>${candidates.map((b) => `<option value="${b.id}" ${Number(bookId) === b.id ? 'selected' : ''}>${esc(b.title)}</option>`).join('')}</select></label>${isLibrarian() ? `<label>Member<select name="memberId" required>${members.map((m) => `<option value="${m.id}">${esc(m.fullName)}</option>`).join('')}</select></label>` : ''}`, 'Reserve book', 'reservation');
}

async function refresh(message) {
  state = await api('/api/bootstrap'); render(); if (message) toast(message);
}
async function logout() { await send('/api/auth/logout'); user = null; state = null; renderLogin(); }
async function performAction(action, id, button) {
  if (action === 'password-toggle') {
    const input = document.getElementById(button?.getAttribute('aria-controls'));
    const toggle = button;
    if (!input || !toggle) return;
    const visible = input.type === 'password';
    input.type = visible ? 'text' : 'password';
    toggle.textContent = visible ? 'Hide' : 'Show';
    toggle.setAttribute('aria-label', `${visible ? 'Hide' : 'Show'} password`);
    toggle.setAttribute('aria-pressed', String(visible));
    input.focus({ preventScroll: true });
    return;
  }
  if (action === 'navigate-books') return go('books');
  if (action === 'book-new') return bookDialog();
  if (action === 'member-new') return memberDialog();
  if (action === 'loan-new') {
    if (!state.books.some((b) => b.availableCopies > 0)) return toast('No books are currently available.', 'error');
    return loanDialog();
  }
  if (action === 'reservation-new') {
    if (!state.books.some((b) => !b.availableCopies)) return toast('All books are currently available.', 'error');
    return reservationDialog();
  }
  if (action === 'book-edit') return bookDialog(state.books.find((b) => b.id === Number(id)));
  if (action === 'member-edit') return memberDialog(state.members.find((m) => m.id === Number(id)));
  if (action === 'dialog-close') return document.querySelector('#dialog')?.close();
  if (action === 'book-delete' || action === 'member-delete') {
    if (!confirm('Remove this record? This action cannot be undone.')) return;
    await send(`/api/${action.startsWith('book') ? 'books' : 'members'}/${id}`, 'DELETE'); return refresh('Record removed.');
  }
  if (action === 'loan-return') { await send(`/api/loans/${id}/return`); return refresh('Book marked as returned.'); }
  if (action === 'loan-renew') { await send(`/api/loans/${id}/renew`); return refresh('Loan renewed.'); }
  if (action === 'reservation-cancel') { await send(`/api/reservations/${id}/cancel`); return refresh('Reservation cancelled.'); }
  if (action === 'reserve') return reservationDialog(id);
  if (action === 'borrow-request') return toast('Please ask a librarian to check out an available copy.', 'error');
}

document.addEventListener('click', async (event) => {
  const button = event.target.closest('[data-action]'); if (!button) return;
  try { await performAction(button.dataset.action, button.dataset.id, button); } catch (error) { toast(error.message, 'error'); }
});
document.addEventListener('submit', async (event) => {
  const form = event.target;
  try {
    if (form.id === 'login-form') {
      event.preventDefault(); const data = Object.fromEntries(new FormData(form));
      const result = await send('/api/auth/login', 'POST', data); user = result.user; state = await api('/api/bootstrap'); go(user.role === 'LIBRARIAN' ? 'dashboard' : 'books'); render(); return;
    }
    if (form.id !== 'modal-form') return;
    event.preventDefault(); const data = Object.fromEntries(new FormData(form)); const kind = activeDialog;
    if (kind === 'book') { const id = data.id; delete data.id; await send(id ? `/api/books/${id}` : '/api/books', id ? 'PUT' : 'POST', data); }
    if (kind === 'member') { data.active = form.elements.active.checked; const id = data.id; delete data.id; await send(id ? `/api/members/${id}` : '/api/members', id ? 'PUT' : 'POST', data); }
    if (kind === 'loan') await send('/api/loans', 'POST', data);
    if (kind === 'reservation') await send('/api/reservations', 'POST', data);
    document.querySelector('#dialog').close(); await refresh(kind === 'book' ? 'Book saved.' : kind === 'member' ? 'Member saved.' : kind === 'loan' ? 'Loan created.' : 'Reservation placed.');
  } catch (error) { toast(error.message, 'error'); }
});
document.addEventListener('input', (event) => {
  if (event.target.id === 'book-search') { bookFilters.q = event.target.value; const cursor = event.target.selectionStart; render(); const next = document.querySelector('#book-search'); next.focus(); next.setSelectionRange(cursor, cursor); }
  if (event.target.id === 'member-search') filterMembers();
});
document.addEventListener('change', (event) => {
  if (event.target.id === 'category-filter') bookFilters.category = event.target.value;
  if (event.target.id === 'availability-filter') bookFilters.availability = event.target.value;
  if (event.target.id === 'sort-filter') bookFilters.sort = event.target.value;
  if (['category-filter', 'availability-filter', 'sort-filter'].includes(event.target.id)) render();
  if (event.target.id === 'member-status') filterMembers();
});
function filterMembers() {
  const query = (document.querySelector('#member-search')?.value || '').toLowerCase(); const statusValue = document.querySelector('#member-status')?.value || 'all'; let shown = 0;
  document.querySelectorAll('[data-member-row]').forEach((row) => { const visible = row.dataset.memberRow.includes(query) && (statusValue === 'all' || row.dataset.active === statusValue); row.classList.toggle('hidden', !visible); shown += Number(visible); });
  document.querySelector('#no-members')?.classList.toggle('hidden', shown > 0);
}
window.addEventListener('hashchange', () => { if (user && state) render(); });

try { const session = await api('/api/session'); user = session.user; if (user) state = await api('/api/bootstrap'); render(); }
catch (error) { app.innerHTML = `<main class="loading">Could not connect to library service: ${esc(error.message)}</main>`; }
