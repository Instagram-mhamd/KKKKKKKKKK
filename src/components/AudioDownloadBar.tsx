import { CheckCircle2, Loader2, WifiOff, X } from 'lucide-react';
import { formatBytesAr, type AudioDownloadProgress } from '../data/audioCache';
import { toArabicDigits } from '../data/quranMeta';

interface AudioDownloadBarProps {
  progress: AudioDownloadProgress;
  label?: string;
  onCancel?: () => void;
  compact?: boolean;
}

export function AudioDownloadBar({ progress, label, onCancel, compact = false }: AudioDownloadBarProps) {
  if (progress.status === 'idle') return null;

  const isDownloading = progress.status === 'downloading';
  const isStreaming = progress.status === 'streaming';
  const isCached = progress.status === 'cached';
  const isError = progress.status === 'error';
  const hasPercent = progress.percent >= 0 && progress.totalBytes > 0;

  return (
    <div
      className={`rounded-lg border px-3 ${compact ? 'py-2' : 'py-2.5'} text-xs transition-colors ${
        isError
          ? 'border-[var(--accent-gold)]/55 bg-[var(--surface-subtle)] text-[var(--ink)]'
          : isCached
            ? 'border-[var(--accent)]/35 bg-[var(--accent-soft)]/70 text-[var(--accent)]'
            : 'border-[var(--accent-gold)]/45 bg-[var(--surface)] text-[var(--ink)]'
      }`}
    >
      <div className="flex items-center justify-between gap-2">
        <div className="flex min-w-0 items-center gap-2 font-semibold">
          {(isDownloading || isStreaming) && (
            <Loader2 className="h-3.5 w-3.5 shrink-0 animate-spin text-[var(--accent)]" />
          )}
          {isCached && <CheckCircle2 className="h-3.5 w-3.5 shrink-0 text-[var(--accent)]" />}
          {isError && <WifiOff className="h-3.5 w-3.5 shrink-0 text-[var(--accent-gold)]" />}

          <span className="truncate">
            {isDownloading && (label ? `جاري تحميل ${label}...` : 'جاري تحميل الصوت وحفظه محلياً...')}
            {isStreaming && (label ? `جاري تجهيز البث المباشر: ${label}...` : 'جاري تجهيز البث المباشر...')}
            {isCached && (label ? `${label} — محفوظ محلياً (بدون إنترنت)` : 'محفوظ محلياً ويعمل فوراً بدون إنترنت')}
            {isError && (progress.errorMessage || 'تعذر التحميل. تحقق من الاتصال وأعد المحاولة.')}
          </span>
        </div>

        <div className="flex shrink-0 items-center gap-2 font-mono text-[11px] tabular-nums text-[var(--ink-muted)]">
          {isDownloading && (
            <span>
              {hasPercent
                ? `${toArabicDigits(progress.percent)}٪`
                : formatBytesAr(progress.loadedBytes)}
            </span>
          )}
          {isCached && progress.totalBytes > 0 && <span>{formatBytesAr(progress.totalBytes)}</span>}
          {isDownloading && onCancel && (
            <button
              type="button"
              onClick={onCancel}
              aria-label="إلغاء التحميل"
              className="rounded p-0.5 text-[var(--ink-muted)] hover:bg-[var(--surface-subtle)] hover:text-[var(--ink)]"
            >
              <X className="h-3.5 w-3.5" />
            </button>
          )}
        </div>
      </div>

      {(isDownloading || isStreaming) && (
        <div className="mt-2 space-y-1">
          <div className="h-2 w-full overflow-hidden rounded-full bg-[var(--surface-subtle)]">
            {isDownloading && hasPercent ? (
              <div
                className="h-full rounded-full bg-[var(--accent)] transition-all duration-150"
                style={{ width: `${Math.max(4, progress.percent)}%` }}
              />
            ) : (
              <div className="h-full w-1/3 rounded-full bg-[var(--accent)] animate-indeterminate" />
            )}
          </div>
          {isDownloading && (
            <div className="flex items-center justify-between text-[11px] text-[var(--ink-muted)] tabular-nums">
              <span>
                {progress.totalBytes > 0
                  ? `${formatBytesAr(progress.loadedBytes)} من ${formatBytesAr(progress.totalBytes)}`
                  : `تم تحميل ${formatBytesAr(progress.loadedBytes)}...`}
              </span>
              <span>سيُحفظ محلياً ولن يُعاد تحميله</span>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
