import { mkdir, readFile, rename, writeFile, copyFile } from 'node:fs/promises';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..');
const dataDir = path.join(root, '.data');
const filePath = path.join(dataDir, 'library.json');
let queue = Promise.resolve();

export async function readStore() {
  try {
    const state = JSON.parse(await readFile(filePath, 'utf8'));
    if (state.version !== 1 || !Array.isArray(state.books) || !Array.isArray(state.members)) {
      throw new Error('Unexpected library data shape.');
    }
    return state;
  } catch (error) {
    if (error.code === 'ENOENT') return null;
    throw new Error(`Cannot read ${filePath}: ${error.message}`);
  }
}

export async function writeStore(state) {
  const operation = queue.then(async () => {
    await mkdir(dataDir, { recursive: true });
    const tempPath = `${filePath}.tmp`;
    await writeFile(tempPath, `${JSON.stringify(state, null, 2)}\n`, 'utf8');
    try { await copyFile(filePath, `${filePath}.bak`); } catch (error) { if (error.code !== 'ENOENT') throw error; }
    await rename(tempPath, filePath);
  });
  queue = operation.catch(() => {});
  return operation;
}

export async function updateStore(mutator) {
  const operation = queue.then(async () => {
    const state = await readStore();
    if (!state) throw new Error('Library data has not been initialized.');
    const result = await mutator(state);
    await mkdir(dataDir, { recursive: true });
    const tempPath = `${filePath}.tmp`;
    await writeFile(tempPath, `${JSON.stringify(state, null, 2)}\n`, 'utf8');
    try { await copyFile(filePath, `${filePath}.bak`); } catch (error) { if (error.code !== 'ENOENT') throw error; }
    await rename(tempPath, filePath);
    return result;
  });
  queue = operation.catch(() => {});
  return operation;
}

export function storagePath() { return filePath; }
