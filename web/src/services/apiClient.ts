export function getApiBaseUrl(): string {
  const configured = (import.meta.env.VITE_API_BASE_URL || "").trim();
  return configured.replace(/\/+$/, "");
}

export function apiUrl(path: string): string {
  const normalizedPath = path.startsWith("/") ? path : `/${path}`;
  const base = getApiBaseUrl();
  return base ? `${base}${normalizedPath}` : normalizedPath;
}

export function isStaticPagesHost(): boolean {
  if (typeof window === "undefined") return false;
  if (getApiBaseUrl()) return false;
  return window.location.hostname.endsWith(".github.io");
}

export function isJsonResponse(res: Response): boolean {
  if (!res.ok) return false;
  const ct = res.headers.get("content-type") || "";
  return ct.toLowerCase().includes("application/json");
}

let backendAvailableCache: boolean | null = null;

export function setBackendProxyAvailable(available: boolean): void {
  backendAvailableCache = available;
}

export function isBackendProxyLikelyAvailable(): boolean {
  if (getApiBaseUrl()) return true;
  if (isStaticPagesHost()) return false;
  if (backendAvailableCache !== null) return backendAvailableCache;
  return true;
}
