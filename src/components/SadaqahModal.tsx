import { useState } from 'react';
import { Copy, Share2, X, Check } from 'lucide-react';
import { SADAQAH_TEXT } from '../data/quranMeta';

interface SadaqahModalProps {
  open: boolean;
  onClose: () => void;
}

export function SadaqahModal({ open, onClose }: SadaqahModalProps) {
  const [copied, setCopied] = useState(false);

  if (!open) return null;

  const shareUrl = typeof window !== 'undefined' ? window.location.href : 'https://github.com/abdulrahmandawood/AlQuranAlKareem';
  const shareText = `تطبيق القرآن الكريم — ${SADAQAH_TEXT}\n${shareUrl}`;

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(shareUrl);
      setCopied(true);
      setTimeout(() => setCopied(false), 2000);
    } catch {
      setCopied(false);
    }
  };

  const handleShare = async () => {
    if (navigator.share) {
      try {
        await navigator.share({
          title: 'القرآن الكريم',
          text: shareText,
          url: shareUrl,
        });
        return;
      } catch {
        // Fallback to copy
      }
    }
    await handleCopy();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4 backdrop-blur-[2px]"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-labelledby="sadaqah-title"
    >
      <div
        className="w-full max-w-lg rounded-2xl border border-[var(--hairline)] bg-[var(--surface)] p-6 text-center shadow-2xl animate-subtle-fade sm:p-8"
        onClick={(e) => e.stopPropagation()}
      >
        <div className="mb-4 flex items-center justify-between">
          <span className="text-xs font-semibold text-[var(--accent-gold)]">صدقة جارية لوجه الله تعالى</span>
          <button
            type="button"
            onClick={onClose}
            className="inline-flex h-9 w-9 items-center justify-center rounded-lg text-[var(--ink-muted)] transition-colors hover:bg-[var(--surface-subtle)] hover:text-[var(--ink)]"
            aria-label="إغلاق"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <h3 id="sadaqah-title" className="font-quran text-3xl text-[var(--accent)]">
          دعاء للمطور وللمسلمين
        </h3>

        <p className="mt-4 text-sm leading-8 text-[var(--ink)] sm:text-base">
          اللهم اجعل هذا العمل خالصاً لوجهك الكريم، وتقبله صدقة جارية عن{' '}
          <span className="font-bold">ABDULRAHMAN DAWOOD</span> وعن والديه وعن جميع المسلمين والمسلمات الأحياء منهم والأموات.
        </p>

        <p className="mt-3 text-sm font-semibold leading-7 text-[var(--accent-gold)]">
          اللهم اغفر لهم وارحمهم، واجعل القرآن الكريم ربيع قلوبنا ونور صدورنا وجلاء أحزاننا.
        </p>

        <div className="mt-6 flex flex-col gap-2.5 sm:flex-row">
          <button
            type="button"
            onClick={handleShare}
            className="inline-flex flex-1 items-center justify-center gap-2 whitespace-nowrap rounded-xl bg-[var(--accent)] px-4 py-3 text-sm font-semibold text-white transition-colors hover:bg-[var(--accent-hover)]"
          >
            <Share2 className="h-4 w-4 shrink-0" />
            <span>مشاركة التطبيق كصدقة جارية</span>
          </button>
          <button
            type="button"
            onClick={handleCopy}
            className="inline-flex items-center justify-center gap-2 whitespace-nowrap rounded-xl border border-[var(--hairline)] bg-[var(--surface-subtle)] px-4 py-3 text-sm font-semibold text-[var(--ink)] transition-colors hover:bg-[var(--accent-soft)]"
          >
            {copied ? <Check className="h-4 w-4 shrink-0 text-[var(--accent)]" /> : <Copy className="h-4 w-4 shrink-0" />}
            <span>{copied ? 'تم النسخ' : 'نسخ رابط المشاركة'}</span>
          </button>
        </div>
      </div>
    </div>
  );
}
