import { createReservation, cancelReservation, createLoan, deleteBook, deleteMember, getMembers, listBooks, listMembers, overview, renewLoan, returnLoan, saveBook, saveMember } from '../services/library.js';
import { verifyPassword } from '../services/seed.js';
import { readStore } from '../infrastructure/store.js';
import { AppError, requireRole } from '../domain/errors.js';

const sessions = new Map();
const attempts = new Map();
const safeUser = (member) => ({ id: member.id, memberCode: member.memberCode, fullName: member.fullName, email: member.email, role: member.role, department: member.department });

function cookieValue(request, key) {
  const raw = request.headers.cookie || '';
  const pair = raw.split(';').map((part) => part.trim()).find((part) => part.startsWith(`${key}=`));
  return pair ? decodeURIComponent(pair.slice(key.length + 1)) : '';
}

export function currentUser(request) {
  const session = sessions.get(cookieValue(request, 'library_session'));
  if (!session || session.expiresAt < Date.now()) return null;
  session.expiresAt = Date.now() + 8 * 60 * 60 * 1000;
  return session.user;
}

export function clearSession(request, response) {
  sessions.delete(cookieValue(request, 'library_session'));
  response.setHeader('Set-Cookie', 'library_session=; HttpOnly; SameSite=Lax; Path=/; Max-Age=0');
}

function setSession(response, user) {
  const token = crypto.randomUUID();
  sessions.set(token, { user, expiresAt: Date.now() + 8 * 60 * 60 * 1000 });
  const secure = process.env.NODE_ENV === 'production' ? '; Secure' : '';
  response.setHeader('Set-Cookie', `library_session=${token}; HttpOnly; SameSite=Lax; Path=/; Max-Age=28800${secure}`);
}

export async function routeApi(request, response, url, body) {
  const method = request.method;
  const path = url.pathname;
  const user = currentUser(request);
  if (method === 'GET' && path === '/api/session') return { user };
  if (method === 'POST' && path === '/api/auth/login') {
    const key = request.socket.remoteAddress || 'unknown'; const block = attempts.get(key);
    if (block?.until > Date.now()) throw new AppError('Too many sign-in attempts. Try again in 15 minutes.', 429);
    const state = await readStore();
    const member = state.members.find((m) => m.email.toLowerCase() === String(body.email || '').trim().toLowerCase());
    if (!member || !member.active || !verifyPassword(body.password || '', member.passwordHash)) {
      const count = (block?.count || 0) + 1; attempts.set(key, { count, until: count >= 8 ? Date.now() + 15 * 60 * 1000 : Date.now() + 15 * 60 * 1000 });
      throw new AppError('Email or password is incorrect.', 401);
    }
    attempts.delete(key); const safe = safeUser(member); setSession(response, safe); return { user: safe };
  }
  if (method === 'POST' && path === '/api/auth/logout') { clearSession(request, response); return { ok: true }; }
  if (method === 'GET' && path === '/api/books') return { books: await listBooks(Object.fromEntries(url.searchParams)) };
  if (method === 'GET' && path === '/api/members') { requireRole(user, 'LIBRARIAN'); return { members: await listMembers(Object.fromEntries(url.searchParams)) }; }
  if (method === 'GET' && path === '/api/bootstrap') { requireRole(user, 'LIBRARIAN', 'MEMBER'); return overview(user); }
  if (method === 'GET' && path === '/api/active-members') { requireRole(user, 'LIBRARIAN'); return { members: await getMembers() }; }

  let match;
  if (method === 'POST' && path === '/api/books') { requireRole(user, 'LIBRARIAN'); return { book: await saveBook(body) }; }
  if ((match = path.match(/^\/api\/books\/(\d+)$/))) {
    requireRole(user, 'LIBRARIAN');
    if (method === 'PUT') return { book: await saveBook(body, match[1]) };
    if (method === 'DELETE') return deleteBook(match[1]);
  }
  if (method === 'POST' && path === '/api/members') { requireRole(user, 'LIBRARIAN'); return { member: await saveMember(body) }; }
  if ((match = path.match(/^\/api\/members\/(\d+)$/))) {
    requireRole(user, 'LIBRARIAN');
    if (method === 'PUT') return { member: await saveMember(body, match[1]) };
    if (method === 'DELETE') return deleteMember(match[1], user.id);
  }
  if (method === 'POST' && path === '/api/loans') { requireRole(user, 'LIBRARIAN'); return { loan: await createLoan(body) }; }
  if ((match = path.match(/^\/api\/loans\/(\d+)\/(return|renew)$/)) && method === 'POST') {
    if (match[2] === 'return') { requireRole(user, 'LIBRARIAN'); return { loan: await returnLoan(match[1]) }; }
    requireRole(user, 'LIBRARIAN', 'MEMBER'); return { loan: await renewLoan(match[1], user) };
  }
  if (method === 'POST' && path === '/api/reservations') { requireRole(user, 'LIBRARIAN', 'MEMBER'); return { reservation: await createReservation(body, user) }; }
  if ((match = path.match(/^\/api\/reservations\/(\d+)\/cancel$/)) && method === 'POST') { requireRole(user, 'LIBRARIAN', 'MEMBER'); return { reservation: await cancelReservation(match[1], user) }; }
  throw new AppError('API route not found.', 404);
}
