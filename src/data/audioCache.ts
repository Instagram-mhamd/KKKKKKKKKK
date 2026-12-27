export const AUDIO_CACHE_NAME = 'quran-audio-cache-v1';
const META_KEY = 'quran_audio_cache_meta_v1';

export interface CachedAudioMeta {
  url: string;
  sizeBytes: number;
  cachedAt: number;
  label?: string;
}

export interface AudioDownloadProgress {
  status: 'idle' | 'downloading' | 'cached' | 'streaming' | 'error';
  loadedBytes: number;
  totalBytes: number;
  percent: number; // 0..100, or -1 if indeterminate
  errorMessage?: string;
}

const memoryBlobs = new Map<string, Blob>();
const objectUrlMap = new Map<string, string>();

function loadMetaMap(): Record<string, CachedAudioMeta> {
  try {
    const raw = localStorage.getItem(META_KEY);
    return raw ? (JSON.parse(raw) as Record<string, CachedAudioMeta>) : {};
  } catch {
    return {};
  }
}

function saveMetaMap(map: Record<string, CachedAudioMeta>) {
  try {
    localStorage.setItem(META_KEY, JSON.stringify(map));
  } catch {
    // ignore storage quota
  }
}

export function getCachedAudioMeta(url: string): CachedAudioMeta | null {
  const map = loadMetaMap();
  return map[url] || null;
}

export function listCachedAudioUrls(): Record<string, CachedAudioMeta> {
  return loadMetaMap();
}

export function getTotalCachedAudioBytes(): number {
  return Object.values(loadMetaMap()).reduce((sum, m) => sum + (m.sizeBytes || 0), 0);
}

export function formatBytesAr(bytes: number): string {
  if (!Number.isFinite(bytes) || bytes <= 0) return '٠ ك.ب';
  if (bytes < 1024 * 1024) {
    return `${(bytes / 1024).toFixed(0)} ك.ب`;
  }
  return `${(bytes / (1024 * 1024)).toFixed(1)} م.ب`;
}

function supportsCacheApi(): boolean {
  return typeof window !== 'undefined' && 'caches' in window && typeof window.caches?.open === 'function';
}

export async function isAudioCachedLocally(url: string): Promise<boolean> {
  if (memoryBlobs.has(url)) return true;
  if (!supportsCacheApi()) return false;
  try {
    const cache = await window.caches.open(AUDIO_CACHE_NAME);
    const match = await cache.match(url);
    if (match) {
      return true;
    }
    // Sync stale metadata
    const meta = loadMetaMap();
    if (meta[url]) {
      delete meta[url];
      saveMetaMap(meta);
    }
    return false;
  } catch {
    return false;
  }
}

export async function getCachedAudioObjectUrl(url: string): Promise<string | null> {
  const existing = objectUrlMap.get(url);
  if (existing) return existing;

  let blob: Blob | null = memoryBlobs.get(url) || null;
  if (!blob && supportsCacheApi()) {
    try {
      const cache = await window.caches.open(AUDIO_CACHE_NAME);
      const match = await cache.match(url);
      if (match) {
        blob = await match.blob();
      }
    } catch {
      return null;
    }
  }
  if (!blob) return null;
  const objUrl = URL.createObjectURL(blob);
  objectUrlMap.set(url, objUrl);
  return objUrl;
}

export async function removeCachedAudio(url: string): Promise<void> {
  const existing = objectUrlMap.get(url);
  if (existing) {
    URL.revokeObjectURL(existing);
    objectUrlMap.delete(url);
  }
  memoryBlobs.delete(url);
  if (supportsCacheApi()) {
    try {
      const cache = await window.caches.open(AUDIO_CACHE_NAME);
      await cache.delete(url);
    } catch {
      // ignore
    }
  }
  const meta = loadMetaMap();
  if (meta[url]) {
    delete meta[url];
    saveMetaMap(meta);
  }
  emitAudioCacheChanged();
}

export async function clearAllCachedAudio(): Promise<void> {
  for (const objUrl of objectUrlMap.values()) {
    URL.revokeObjectURL(objUrl);
  }
  objectUrlMap.clear();
  memoryBlobs.clear();
  if (supportsCacheApi()) {
    try {
      await window.caches.delete(AUDIO_CACHE_NAME);
    } catch {
      // ignore
    }
  }
  saveMetaMap({});
  emitAudioCacheChanged();
}

export function emitAudioCacheChanged() {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new Event('quran-audio-cache-updated'));
  }
}

export interface DownloadAndCacheResult {
  playableUrl: string;
  cachedLocally: boolean;
  sizeBytes: number;
  usedFallbackStream?: boolean;
}

/**
 * Downloads an audio file with live byte-level progress, stores it locally in the Cache API,
 * and returns a local Blob Object URL for instant zero-latency offline playback.
 * If the remote host blocks CORS fetch, gracefully reports streaming fallback so playback still works.
 */
export async function downloadAndCacheAudio(
  url: string,
  options?: {
    label?: string;
    signal?: AbortSignal;
    onProgress?: (p: AudioDownloadProgress) => void;
  }
): Promise<DownloadAndCacheResult> {
  const onProgress = options?.onProgress;

  // 1. Check local cache first
  const cachedObjUrl = await getCachedAudioObjectUrl(url);
  if (cachedObjUrl) {
    const meta = getCachedAudioMeta(url);
    onProgress?.({
      status: 'cached',
      loadedBytes: meta?.sizeBytes || 0,
      totalBytes: meta?.sizeBytes || 0,
      percent: 100,
    });
    return {
      playableUrl: cachedObjUrl,
      cachedLocally: true,
      sizeBytes: meta?.sizeBytes || 0,
    };
  }

  onProgress?.({
    status: 'downloading',
    loadedBytes: 0,
    totalBytes: 0,
    percent: -1,
  });

  try {
    const response = await fetch(url, {
      mode: 'cors',
      signal: options?.signal,
    });

    if (!response.ok) {
      throw new Error(`HTTP ${response.status}`);
    }

    const totalBytes = Number(response.headers.get('content-length')) || 0;
    const contentType = response.headers.get('content-type') || 'audio/mpeg';

    let blob: Blob;
    if (response.body) {
      const reader = response.body.getReader();
      const chunks: Uint8Array[] = [];
      let loadedBytes = 0;

      while (true) {
        const { done, value } = await reader.read();
        if (done) break;
        if (value) {
          chunks.push(value);
          loadedBytes += value.byteLength;
          onProgress?.({
            status: 'downloading',
            loadedBytes,
            totalBytes,
            percent: totalBytes > 0 ? Math.min(99, Math.round((loadedBytes / totalBytes) * 100)) : -1,
          });
        }
      }
      const bufferChunks = chunks.map((chunk) =>
        chunk.buffer.slice(chunk.byteOffset, chunk.byteOffset + chunk.byteLength) as ArrayBuffer
      );
      blob = new Blob(bufferChunks, { type: contentType });
    } else {
      blob = await response.blob();
    }

    const sizeBytes = blob.size;

    // Persist in Cache API (or memory fallback)
    if (supportsCacheApi()) {
      try {
        const cache = await window.caches.open(AUDIO_CACHE_NAME);
        await cache.put(
          url,
          new Response(blob, {
            headers: {
              'Content-Type': contentType,
              'Content-Length': String(sizeBytes),
            },
          })
        );
      } catch {
        memoryBlobs.set(url, blob);
      }
    } else {
      memoryBlobs.set(url, blob);
    }

    const meta = loadMetaMap();
    meta[url] = {
      url,
      sizeBytes,
      cachedAt: Date.now(),
      label: options?.label,
    };
    saveMetaMap(meta);

    const existingObj = objectUrlMap.get(url);
    if (existingObj) URL.revokeObjectURL(existingObj);
    const objUrl = URL.createObjectURL(blob);
    objectUrlMap.set(url, objUrl);

    onProgress?.({
      status: 'cached',
      loadedBytes: sizeBytes,
      totalBytes: sizeBytes,
      percent: 100,
    });
    emitAudioCacheChanged();

    return {
      playableUrl: objUrl,
      cachedLocally: true,
      sizeBytes,
    };
  } catch (err) {
    if (err instanceof DOMException && err.name === 'AbortError') {
      throw err;
    }
    // CORS or network error on fetch: fall back cleanly to direct <audio> streaming
    onProgress?.({
      status: 'streaming',
      loadedBytes: 0,
      totalBytes: 0,
      percent: -1,
    });
    return {
      playableUrl: url,
      cachedLocally: false,
      sizeBytes: 0,
      usedFallbackStream: true,
    };
  }
}
