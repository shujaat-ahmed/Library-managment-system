export class AppError extends Error {
  constructor(message, status = 400) {
    super(message);
    this.name = 'AppError';
    this.status = status;
  }
}

export function requireValue(value, label) {
  if (value === undefined || value === null || String(value).trim() === '') {
    throw new AppError(`${label} is required.`);
  }
  return String(value).trim();
}

export function requireRole(user, ...roles) {
  if (!user) throw new AppError('Sign in to continue.', 401);
  if (!roles.includes(user.role)) throw new AppError('You do not have permission to do that.', 403);
}
