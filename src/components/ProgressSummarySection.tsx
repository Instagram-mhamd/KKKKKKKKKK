import { useEffect, useState } from 'react';
import { Award, BookmarkCheck, Flame, BookOpen, Sparkles, CheckCircle2 } from 'lucide-react';
import {
  computeAchievements,
  loadUserStats,
  type UserStatsData,
} from '../data/islamicData';
import { toArabicDigits } from '../data/quranMeta';

function readCompletedKhatmahs(): number {
  try {
    const raw = localStorage.getItem('web_khatmah_history');
    const arr = raw ? JSON.parse(raw) : [];
    return Array.isArray(arr) ? arr.length : 0;
  } catch {
    return 0;
  }
}

export function ProgressSummarySection() {
  const [stats, setStats] = useState<UserStatsData>(() => loadUserStats());
  const [completedKhatmahs, setCompletedKhatmahs] = useState<number>(() => readCompletedKhatmahs());

  useEffect(() => {
    const refresh = () => {
      setStats(loadUserStats());
      setCompletedKhatmahs(readCompletedKhatmahs());
    };
    window.addEventListener('quran-stats-updated', refresh);
    window.addEventListener('storage', refresh);
    return () => {
      window.removeEventListener('quran-stats-updated', refresh);
      window.removeEventListener('storage', refresh);
    };
  }, []);

  const badges = computeAchievements(stats, completedKhatmahs);

  const jumpToSavedPage = () => {
    window.dispatchEvent(new CustomEvent('quran-jump-page', { detail: stats.lastSavedPage }));
    const reader = document.getElementById('reader');
    if (reader) reader.scrollIntoView({ behavior: 'smooth' });
  };

  return (
    <section id="progress" className="border-t border-[var(--hairline)] py-14">
      <div className="mx-auto max-w-6xl px-5">
        <div className="flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-xs font-semibold text-[var(--accent-gold)]">إنجازاتي والتحفيز</p>
            <h2 className="mt-1 text-2xl font-bold text-[var(--ink)] sm:text-3xl">
              تابع مواظبتك اليومية بهدوء واستمرارية
            </h2>
          </div>
          <p className="text-xs text-[var(--ink-muted)]">
            {stats.pagesToday > 0
              ? `قرأت اليوم ${toArabicDigits(stats.pagesToday)} صفحات — بارك الله في همّتك`
              : 'افتح المصحف وابدأ وردك اليوم لتسجيل إنجازك'}
          </p>
        </div>

        {/* Saved Reading Progress Resume Card */}
        <div className="mt-6 flex flex-col items-start justify-between gap-4 rounded-2xl border border-[var(--accent-gold)]/50 bg-[var(--surface-subtle)] p-6 sm:flex-row sm:items-center">
          <div className="flex items-start gap-3.5">
            <BookmarkCheck className="mt-1 h-6 w-6 shrink-0 text-[var(--accent-gold)]" />
            <div>
              <p className="text-xs font-semibold text-[var(--accent-gold)]">تابع القراءة من حيث توقفت</p>
              <p className="mt-0.5 font-quran text-xl font-bold text-[var(--ink)]">
                سورة {stats.lastSavedSurahName} · صفحة {toArabicDigits(stats.lastSavedPage)} من ٦٠٤
              </p>
              {stats.lastSavedAt && (
                <p className="mt-0.5 text-xs text-[var(--ink-muted)]">آخر حفظ: {stats.lastSavedAt}</p>
              )}
            </div>
          </div>
          <button
            type="button"
            onClick={jumpToSavedPage}
            className="inline-flex shrink-0 items-center gap-2 whitespace-nowrap rounded-xl bg-[var(--accent)] px-5 py-2.5 text-xs font-bold text-white transition-colors hover:bg-[var(--accent-hover)]"
          >
            <BookOpen className="h-4 w-4" />
            <span>العودة إلى مكان القراءة</span>
          </button>
        </div>

        {/* Calm Motivation Stats Row */}
        <div className="mt-6 grid grid-cols-2 gap-4 md:grid-cols-4">
          <div className="rounded-xl border border-[var(--hairline)] bg-[var(--surface)] p-5">
            <div className="flex items-center gap-2 text-xs font-semibold text-[var(--ink-muted)]">
              <BookOpen className="h-4 w-4 text-[var(--accent)]" />
              <span>صفحات اليوم</span>
            </div>
            <p className="mt-2 text-2xl font-bold tabular-nums text-[var(--accent)]">
              {toArabicDigits(stats.pagesToday)}
            </p>
            <p className="mt-0.5 text-xs text-[var(--ink-muted)]">
              الإجمالي: {toArabicDigits(stats.totalPagesRead)} صفحة
            </p>
          </div>

          <div className="rounded-xl border border-[var(--hairline)] bg-[var(--surface)] p-5">
            <div className="flex items-center gap-2 text-xs font-semibold text-[var(--ink-muted)]">
              <Flame className="h-4 w-4 text-[var(--accent-gold)]" />
              <span>سلسلة القراءة</span>
            </div>
            <p className="mt-2 text-2xl font-bold tabular-nums text-[var(--ink)]">
              {toArabicDigits(stats.readingStreakDays)} يوم
            </p>
            <p className="mt-0.5 text-xs text-[var(--ink-muted)]">قراءة متتالية دون انقطاع</p>
          </div>

          <div className="rounded-xl border border-[var(--hairline)] bg-[var(--surface)] p-5">
            <div className="flex items-center gap-2 text-xs font-semibold text-[var(--ink-muted)]">
              <Sparkles className="h-4 w-4 text-[var(--accent)]" />
              <span>أذكار الصباح</span>
            </div>
            <p className="mt-2 text-2xl font-bold tabular-nums text-[var(--accent)]">
              {toArabicDigits(stats.morningAdhkarStreak)} يوم
            </p>
            <p className="mt-0.5 text-xs text-[var(--ink-muted)]">
              {stats.morningAdhkarToday ? 'أتممت أذكار اليوم' : 'بانتظار إتمام أذكار اليوم'}
            </p>
          </div>

          <div className="rounded-xl border border-[var(--hairline)] bg-[var(--surface)] p-5">
            <div className="flex items-center gap-2 text-xs font-semibold text-[var(--ink-muted)]">
              <Award className="h-4 w-4 text-[var(--accent-gold)]" />
              <span>التسبيح اليوم</span>
            </div>
            <p className="mt-2 text-2xl font-bold tabular-nums text-[var(--ink)]">
              {toArabicDigits(stats.tasbeehToday)}
            </p>
            <p className="mt-0.5 text-xs text-[var(--ink-muted)]">
              الإجمالي: {toArabicDigits(stats.totalTasbeeh)} تسبيحة
            </p>
          </div>
        </div>

        {/* Achievement Badges */}
        <div className="mt-6 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
          {badges.map((b) => {
            const pct = Math.min(100, Math.round((b.progress / Math.max(1, b.target)) * 100));
            return (
              <div
                key={b.id}
                className={`rounded-xl border p-4 transition-colors ${
                  b.unlocked
                    ? 'border-[var(--accent-gold)]/65 bg-[var(--surface-subtle)]'
                    : 'border-[var(--hairline)] bg-[var(--surface)]'
                }`}
              >
                <div className="flex items-start justify-between gap-2">
                  <div>
                    <h3 className="text-sm font-bold text-[var(--ink)]">{b.title}</h3>
                    <p className="mt-0.5 text-xs text-[var(--ink-muted)]">{b.subtitle}</p>
                  </div>
                  {b.unlocked ? (
                    <CheckCircle2 className="h-5 w-5 shrink-0 text-[var(--accent)]" />
                  ) : (
                    <span className="text-xs font-bold tabular-nums text-[var(--accent-gold)]">
                      {toArabicDigits(b.progress)} / {toArabicDigits(b.target)}
                    </span>
                  )}
                </div>
                <div className="mt-3 h-1.5 w-full overflow-hidden rounded-full bg-[var(--hairline)]">
                  <div
                    className={`h-full rounded-full transition-all duration-300 ${
                      b.unlocked ? 'bg-[var(--accent)]' : 'bg-[var(--accent-gold)]'
                    }`}
                    style={{ width: `${pct}%` }}
                  />
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
