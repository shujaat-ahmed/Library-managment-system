import { randomBytes, pbkdf2Sync } from 'node:crypto';
import { readStore, writeStore } from '../infrastructure/store.js';

function hashPassword(password) {
  const salt = randomBytes(16).toString('hex');
  const hash = pbkdf2Sync(password, salt, 210000, 32, 'sha256').toString('hex');
  return `pbkdf2$210000$${salt}$${hash}`;
}

const today = () => new Date().toISOString().slice(0, 10);
const daysAgo = (n) => new Date(Date.now() - n * 86400000).toISOString().slice(0, 10);
const daysFromNow = (n) => new Date(Date.now() + n * 86400000).toISOString().slice(0, 10);

export async function initializeStore() {
  if (await readStore()) return;
  const members = [
    ['LIB-2026-001','Eleanor Vance','librarian@athenaeum.edu','librarian123','+92 300 1234567','Public Library','LIBRARIAN',true],
    ['PUB-2026-101','Claire Bennett','claire.bennett@athenaeum.edu','member123','+92 321 4821910','Computer Science','MEMBER',true],
    ['PUB-2026-102','Daniel Mercer','daniel.mercer@athenaeum.edu','member123','+92 333 8890671','Economics','MEMBER',true],
    ['PUB-2026-103','Sofia Ahmed','sofia.ahmed@athenaeum.edu','member123','+92 345 5632218','Literature','MEMBER',true],
    ['PUB-2026-104','James Wilson','james.wilson@athenaeum.edu','member123','+92 301 4419237','History','MEMBER',true]
  ].map(([memberCode, fullName, email, password, phone, department, role, active], i) => ({
    id: i + 1, memberCode, fullName, email, passwordHash: hashPassword(password), phone, department, role, active, joinedDate: daysAgo(300 - i * 35)
  }));
  const records = [
    ['978-1449373320','Designing Data-Intensive Applications','Martin Kleppmann','Computer Science','O’Reilly Media',2017,'CS-204-A',616,3,'#0f2238','A guide to reliable, scalable, maintainable data systems.'],
    ['978-0262046305','Introduction to Algorithms','Thomas H. Cormen et al.','Computer Science','MIT Press',2022,'CS-101-B',1312,4,'#1c3554','A comprehensive text on algorithms and analysis.'],
    ['978-0134494166','Clean Architecture','Robert C. Martin','Computer Science','Pearson',2017,'CS-310-C',432,2,'#214663','Practical principles for maintainable software structure.'],
    ['978-0262510875','Structure and Interpretation of Computer Programs','Harold Abelson and Gerald Jay Sussman','Computer Science','MIT Press',1996,'CS-112-A',657,2,'#173152','A classic text on abstraction, recursion, and computation.'],
    ['978-0674430006','Capital in the Twenty-First Century','Thomas Piketty','Economics','Harvard University Press',2014,'EC-402-A',696,2,'#5c2c2c','A study of wealth concentration and income inequality.'],
    ['978-1101912379','The Silk Roads','Peter Frankopan','History','Vintage Books',2017,'HI-215-B',672,3,'#7c5c26','A global history of trade, empires, and cultural exchange.'],
    ['978-0393089059','The Odyssey','Homer, translated by Emily Wilson','Literature','W. W. Norton',2017,'LT-102-A',592,3,'#2f4f4f','A modern verse translation of the ancient epic.'],
    ['978-0812968255','Meditations','Marcus Aurelius','Philosophy','Modern Library',2002,'PH-110-A',254,3,'#4f3e2d','Reflections on duty, composure, and rational virtue.']
  ];
  const books = records.map(([isbn,title,author,category,publisher,publicationYear,shelfLocation,pages,totalCopies,accentColor,description], i) => ({
    id: i + 1, isbn, title, author, category, publisher, publicationYear, shelfLocation, pages, edition: 'Library edition', description, totalCopies, availableCopies: totalCopies, accentColor, createdAt: new Date().toISOString()
  }));
  const loans = [
    { id: 1, bookId: 1, memberId: 2, loanDate: daysAgo(21), dueDate: daysAgo(7), returnDate: null, status: 'ACTIVE', renewalsCount: 0, notes: 'Seminar research copy' },
    { id: 2, bookId: 2, memberId: 3, loanDate: daysAgo(5), dueDate: daysFromNow(9), returnDate: null, status: 'ACTIVE', renewalsCount: 0, notes: '' },
    { id: 3, bookId: 3, memberId: 4, loanDate: daysAgo(42), dueDate: daysAgo(28), returnDate: daysAgo(29), status: 'RETURNED', renewalsCount: 0, notes: '' }
  ];
  books[0].totalCopies = 1; books[0].availableCopies = 0; books[1].availableCopies -= 1;
  const reservations = [{ id: 1, bookId: 1, memberId: 4, reservedAt: new Date().toISOString(), fulfilledAt: null, status: 'WAITING' }];
  await writeStore({ version: 1, nextIds: { book: 9, member: 6, loan: 4, reservation: 2 }, policy: { loanDays: 14, renewalDays: 7, maxRenewals: 2, holdDays: 3, dailyLateFee: 0.5 }, books, members, loans, reservations });
}

export function verifyPassword(password, encoded) {
  const [kind, iterations, salt, expected] = String(encoded).split('$');
  if (kind !== 'pbkdf2' || !iterations || !salt || !expected) return false;
  const actual = pbkdf2Sync(String(password), salt, Number(iterations), 32, 'sha256').toString('hex');
  return actual.length === expected.length && Buffer.from(actual).equals(Buffer.from(expected));
}

export function hashNewPassword(password) { return hashPassword(password); }
