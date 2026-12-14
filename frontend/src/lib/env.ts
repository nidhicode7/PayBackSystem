type NodeProcessLike = {
  env?: Record<string, string | undefined>
}

type GlobalEnvLike = {
  __APP_ENV__?: Record<string, string | undefined>
}

const nodeProcess: NodeProcessLike | undefined =
  typeof process !== 'undefined' ? (process as unknown as NodeProcessLike) : undefined

// Keep environment access runtime-safe for both Jest (CJS) and browser builds.
// Browser apps can optionally inject `window.__APP_ENV__` during bootstrap.
// Vite replaces `__VITE_ENV__` at build time with the VITE_* variables (see vite.config.ts);
// it is undeclared under Jest, hence the typeof guard.
declare const __VITE_ENV__: Record<string, string | undefined> | undefined

const buildEnv: Record<string, string | undefined> =
  typeof __VITE_ENV__ !== 'undefined' ? { ...__VITE_ENV__ } : {}

const runtimeEnv: Record<string, string | undefined> =
  typeof globalThis !== 'undefined' && (globalThis as GlobalEnvLike).__APP_ENV__
    ? { ...buildEnv, ...(globalThis as GlobalEnvLike).__APP_ENV__ }
    : buildEnv

export function getEnv(key: string, fallback = ''): string {
  return runtimeEnv[key] ?? nodeProcess?.env?.[key] ?? fallback
}
