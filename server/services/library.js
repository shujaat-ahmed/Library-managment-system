import { AppError, requireValue } from '../domain/errors.js';
import { readStore, updateStore } from '../infrastructure/store.js';
import { hashNewPassword } from './seed.js';

const date = () => new Date().toISOString().slice(0, 10);
const plusDays = (days) => new Date(Date.now() + days * 86400000).toISOString().slice(0, 10);
const publicMember = ({ passwordHash, ...member }) => member;
const byId = (rows, id, name) => {
  const row = rows.find((item) => item.id === Number(id));
  if (!row) throw new AppError(`${name} not found.`, 404);
  return row;
};

function withDetails(state, loan) {
  return { ...loan, book: state.books.find((b) => b.id === loan.bookId), member: publicMember(state.members.find((m) => m.id === loan.memberId)), overdue: loan.status === 'ACTIVE' && loan.dueDate < date() };
}

export async function overview(user) {
  const state = await readStore();
  const loans = state.loans.map((loan) => withDetails(state, loan));
  const visibleLoans = user.role === 'MEMBER' ? loans.filter((loan) => loan.memberId === user.id) : loans;
  return {
    books: state.books,
    members: user.role === 'LIBRARIAN' ? state.members.map(publicMember) : [],
    loans: visibleLoans,
    reservations: state.reservations.map((reservation) => ({ ...reservation, book: state.books.find((b) => b.id === reservation.bookId), member: publicMember(state.members.find((m) => m.id === reservation.memberId)) })).filter((r) => user.role === 'LIBRARIAN' || r.memberId === user.id),
    policy: state.policy,
    stats: { books: state.books.length, copies: state.books.reduce((n, b) => n + b.totalCopies, 0), members: state.members.filter((m) => m.role === 'MEMBER').length, activeLoans: loans.filter((l) => l.status === 'ACTIVE').length, overdueLoans: loans.filter((l) => l.overdue).length, waitingReservations: state.reservations.filter((r) => r.status === 'WAITING').length }
  };
}

export async function listBooks(query = {}) {
  const state = await readStore();
  const q = String(query.q || '').toLowerCase();
  let books = state.books.filter((book) => !q || `${book.title} ${book.author} ${book.isbn} ${book.category}`.toLowerCase().includes(q));
  if (query.category && query.category !== 'all') books = books.filter((b) => b.category === query.category);
  if (query.availability === 'available') books = books.filter((b) => b.availableCopies > 0);
  if (query.availability === 'unavailable') books = books.filter((b) => b.availableCopies < 1);
  const sort = query.sort || 'title';
  books.sort((a, b) => sort === 'author' ? a.author.localeCompare(b.author) : sort === 'newest' ? b.publicationYear - a.publicationYear : a.title.localeCompare(b.title));
  return books;
}

export async function saveBook(input, id = null) {
  return updateStore((state) => {
    const values = {
      isbn: requireValue(input.isbn, 'ISBN'), title: requireValue(input.title, 'Title'), author: requireValue(input.author, 'Author'), category: requireValue(input.category, 'Category'),
      publisher: String(input.publisher || '').trim(), publicationYear: input.publicationYear ? Number(input.publicationYear) : null, shelfLocation: String(input.shelfLocation || '').trim(), pages: input.pages ? Number(input.pages) : null,
      edition: String(input.edition || '').trim(), description: String(input.description || '').trim(), totalCopies: Number(input.totalCopies || 1), accentColor: /^#[0-9a-f]{6}$/i.test(input.accentColor) ? input.accentColor : '#214663'
    };
    if (!Number.isInteger(values.totalCopies) || values.totalCopies < 1) throw new AppError('Total copies must be a positive whole number.');
    if (values.publicationYear && (values.publicationYear < 0 || values.publicationYear > new Date().getFullYear() + 1)) throw new AppError('Publication year is invalid.');
    const duplicate = state.books.find((b) => b.isbn.toLowerCase() === values.isbn.toLowerCase() && b.id !== Number(id));
    if (duplicate) throw new AppError('A book with this ISBN already exists.');
    if (id) {
      const book = byId(state.books, id, 'Book');
      const borrowed = book.totalCopies - book.availableCopies;
      if (values.totalCopies < borrowed) throw new AppError(`At least ${borrowed} total copies are currently on loan.`);
      Object.assign(book, values, { availableCopies: values.totalCopies - borrowed });
      return book;
    }
    const book = { id: state.nextIds.book++, ...values, availableCopies: values.totalCopies, createdAt: new Date().toISOString() };
    state.books.push(book); return book;
  });
}

export async function deleteBook(id) {
  return updateStore((state) => {
    const book = byId(state.books, id, 'Book');
    if (state.loans.some((l) => l.bookId === book.id && l.status === 'ACTIVE') || state.reservations.some((r) => r.bookId === book.id && r.status === 'WAITING')) throw new AppError('Return active loans and clear waiting reservations before removing this book.');
    state.books = state.books.filter((b) => b.id !== book.id); return { ok: true };
  });
}

export async function listMembers(query = {}) {
  const state = await readStore(); const q = String(query.q || '').toLowerCase();
  return state.members.filter((m) => m.role === 'MEMBER' && (!q || `${m.fullName} ${m.email} ${m.memberCode} ${m.department}`.toLowerCase().includes(q)) && (!query.status || query.status === 'all' || String(m.active) === query.status)).map(publicMember);
}

export async function saveMember(input, id = null) {
  return updateStore((state) => {
    const values = { memberCode: requireValue(input.memberCode, 'Member code'), fullName: requireValue(input.fullName, 'Full name'), email: requireValue(input.email, 'Email').toLowerCase(), phone: String(input.phone || '').trim(), department: String(input.department || '').trim(), role: input.role === 'LIBRARIAN' ? 'LIBRARIAN' : 'MEMBER', active: input.active !== false && input.active !== 'false' };
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(values.email)) throw new AppError('Enter a valid email address.');
    if (state.members.some((m) => m.id !== Number(id) && (m.email.toLowerCase() === values.email || m.memberCode.toLowerCase() === values.memberCode.toLowerCase()))) throw new AppError('Email or member code is already in use.');
    if (id) { const member = byId(state.members, id, 'Member'); Object.assign(member, values); if (input.password) member.passwordHash = hashNewPassword(input.password); return publicMember(member); }
    const password = requireValue(input.password, 'Initial password');
    if (password.length < 6) throw new AppError('Password must contain at least 6 characters.');
    const member = { id: state.nextIds.member++, ...values, passwordHash: hashNewPassword(password), joinedDate: date() };
    state.members.push(member); return publicMember(member);
  });
}

export async function deleteMember(id, actorId) {
  return updateStore((state) => {
    const member = byId(state.members, id, 'Member');
    if (member.id === actorId) throw new AppError('You cannot remove your own account.');
    if (state.loans.some((l) => l.memberId === member.id && l.status === 'ACTIVE')) throw new AppError('Return this member’s active loans before removing the account.');
    state.members = state.members.filter((m) => m.id !== member.id);
    state.reservations = state.reservations.filter((r) => r.memberId !== member.id);
    return { ok: true };
  });
}

export async function createLoan(input) {
  return updateStore((state) => {
    const book = byId(state.books, input.bookId, 'Book'); const member = byId(state.members, input.memberId, 'Member');
    if (member.role !== 'MEMBER' || !member.active) throw new AppError('Choose an active library member.');
    if (!book.availableCopies) throw new AppError('No copies are available. Add a reservation instead.');
    if (state.loans.some((l) => l.bookId === book.id && l.memberId === member.id && l.status === 'ACTIVE')) throw new AppError('Member already has an active loan for this book.');
    const loan = { id: state.nextIds.loan++, bookId: book.id, memberId: member.id, loanDate: date(), dueDate: plusDays(state.policy.loanDays), returnDate: null, status: 'ACTIVE', renewalsCount: 0, notes: String(input.notes || '').trim() };
    book.availableCopies--; state.loans.push(loan); return loan;
  });
}

export async function returnLoan(id) {
  return updateStore((state) => { const loan = byId(state.loans, id, 'Loan'); if (loan.status !== 'ACTIVE') throw new AppError('Loan has already been returned.'); loan.status = 'RETURNED'; loan.returnDate = date(); byId(state.books, loan.bookId, 'Book').availableCopies++; return loan; });
}

export async function renewLoan(id, user) {
  return updateStore((state) => {
    const loan = byId(state.loans, id, 'Loan');
    if (user.role === 'MEMBER' && loan.memberId !== user.id) throw new AppError('You can renew only your own loan.', 403);
    if (loan.status !== 'ACTIVE' || loan.dueDate < date()) throw new AppError('Only active, not-overdue loans can be renewed.');
    if (loan.renewalsCount >= state.policy.maxRenewals) throw new AppError('Maximum renewals reached.');
    loan.dueDate = plusDays(state.policy.renewalDays); loan.renewalsCount++; return loan;
  });
}

export async function createReservation(input, user) {
  return updateStore((state) => {
    const book = byId(state.books, input.bookId, 'Book'); const memberId = user.role === 'MEMBER' ? user.id : Number(input.memberId);
    const member = byId(state.members, memberId, 'Member');
    if (book.availableCopies > 0) throw new AppError('This book is available; create a loan instead.');
    if (state.reservations.some((r) => r.bookId === book.id && r.memberId === member.id && r.status === 'WAITING')) throw new AppError('Member already has a waiting reservation for this book.');
    const reservation = { id: state.nextIds.reservation++, bookId: book.id, memberId: member.id, reservedAt: new Date().toISOString(), fulfilledAt: null, status: 'WAITING' };
    state.reservations.push(reservation); return reservation;
  });
}

export async function cancelReservation(id, user) {
  return updateStore((state) => { const row = byId(state.reservations, id, 'Reservation'); if (user.role === 'MEMBER' && row.memberId !== user.id) throw new AppError('You can cancel only your own reservation.', 403); if (row.status !== 'WAITING') throw new AppError('Reservation is no longer waiting.'); row.status = 'CANCELLED'; return row; });
}

export async function getMembers() { return (await readStore()).members.filter((m) => m.role === 'MEMBER' && m.active).map(publicMember); }
