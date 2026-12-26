import { useEffect, useState } from 'react';
import { Heart, Moon, Sun, BookOpen, BookmarkCheck } from 'lucide-react';
import { SADAQAH_TEXT, toArabicDigits, type WebTheme } from './data/quranMeta';
import { loadUserStats, type UserStatsData } from './data/islamicData';
import { WebMushafPreview } from './components/WebMushafPreview';
import { PrayerHubSection } from './components/PrayerHubSection';
import { MuslimToolsSection } from './components/MuslimToolsSection';
import { ProgressSummarySection } from './components/ProgressSummarySection';
import { AndroidProjectExplorer } from './components/AndroidProjectExplorer';
import { SadaqahModal } from './components/SadaqahModal';

const HERO_IMAGE = '/src/assets/images/quran_hero_sanctuary_1798282306304.jpg';
const MUSHAF_IMAGE = '/src/assets/images/quran_mushaf_rehal_1798282305246.jpg';

const FEATURES = [
  {
    num: '٠١',
    title: 'حفظ مكان القراءة بضغطة واحدة',
    desc: 'احفظ تقدمك في القرآن في أي صفحة سواء كنت تتبع ختمة أو تقرأ بحرية، وعُد مباشرة إلى حيث توقفت في أي وقت.',
  },
  {
    num: '٠٢',
    title: 'أذكار صوتية بأصوات المشايخ',
    desc: 'استمع إلى أذكار الصباح والمساء بتسجيلات حقيقية لمشاري العفاسي، فارس عباد، محمد جبريل، وهاني الرفاعي.',
  },
  {
    num: '٠٣',
    title: 'مواقيت الصلاة والقبلة والهجري',
    desc: 'أوقات الصلاة حسب منطقتك مع تنبيه قبل الأذان أو عنده بأصوات مؤذنين متعددة، وبوصلة قبلة، وتنبيهات الأيام البيض ورمضان.',
  },
  {
    num: '٠٤',
    title: 'إنجازات هادئة تشجّع على الثبات',
    desc: 'إحصائيات بسيطة لصفحاتك اليومية، وسلسلة أذكار الصباح والمساء، وجلسات التسبيح، والختمات المكتملة.',
  },
];

export default function App() {
  const [theme, setTheme] = useState<WebTheme>(() => {
    const saved = localStorage.getItem('web_theme') as WebTheme | null;
    return saved === 'light' || saved === 'sepia' || saved === 'dark' ? saved : 'sepia';
  });
  const [sadaqahOpen, setSadaqahOpen] = useState(false);
  const [stats, setStats] = useState<UserStatsData>(() => loadUserStats());

  useEffect(() => {
    const root = document.documentElement;
    root.classList.remove('dark', 'theme-sepia');
    if (theme === 'dark') root.classList.add('dark');
    if (theme === 'sepia') root.classList.add('theme-sepia');
    localStorage.setItem('web_theme', theme);
  }, [theme]);

  useEffect(() => {
    const refresh = () => setStats(loadUserStats());
    window.addEventListener('quran-stats-updated', refresh);
    return () => window.removeEventListener('quran-stats-updated', refresh);
  }, []);

  const resumeSavedReading = () => {
    window.dispatchEvent(new CustomEvent('quran-jump-page', { detail: stats.lastSavedPage }));
    const reader = document.getElementById('reader');
    if (reader) reader.scrollIntoView({ behavior: 'smooth' });
  };

  return (
    <div className="min-h-screen bg-[var(--canvas)] text-[var(--ink)]">
      {/* Top Bar Contract: 1-line brand wordmark — 5 concise links — 1 primary action */}
      <header className="sticky top-0 z-30 border-b border-[var(--hairline)] bg-[var(--surface)]/95 backdrop-blur-sm">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-6 px-5 py-3.5">
          <a
            href="#top"
            className="font-quran shrink-0 whitespace-nowrap text-2xl font-bold text-[var(--accent)]"
          >
            القرآن الكريم
          </a>

          <nav className="hidden items-center gap-6 text-sm font-medium text-[var(--ink-muted)] md:flex">
            <a href="#reader" className="shrink-0 whitespace-nowrap transition-colors hover:text-[var(--ink)]">
              المصحف
            </a>
            <a href="#prayer" className="shrink-0 whitespace-nowrap transition-colors hover:text-[var(--ink)]">
              الصلاة
            </a>
            <a href="#tools" className="shrink-0 whitespace-nowrap transition-colors hover:text-[var(--ink)]">
              الأذكار
            </a>
            <a href="#progress" className="shrink-0 whitespace-nowrap transition-colors hover:text-[var(--ink)]">
              إنجازاتي
            </a>
            <a href="#project-files" className="shrink-0 whitespace-nowrap transition-colors hover:text-[var(--ink)]">
              نسخة الأندرويد
            </a>
          </nav>

          <a
            href="#reader"
            className="shrink-0 whitespace-nowrap rounded-xl bg-[var(--accent)] px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-[var(--accent-hover)] sm:text-sm"
          >
            ابدأ القراءة
          </a>
        </div>
      </header>

      <main id="top">
        {/* Hero Split */}
        <section className="mx-auto max-w-6xl px-5 pb-12 pt-10 sm:pt-14">
          <div className="grid items-stretch gap-8 lg:grid-cols-12">
            <div className="flex flex-col justify-center lg:col-span-6">
              <p className="text-xs font-semibold text-[var(--accent-gold)]">
                ۞ &nbsp; مجاني بالكامل · بدون إعلانات · تجربة هادئة ومنظمة
              </p>
              <h1 className="mt-3 text-balance text-[clamp(2.25rem,4vw,3.5rem)] font-bold leading-[1.2] text-[var(--ink)]">
                القرآن الكريم بهدوء المصحف الورقي على هاتفك
              </h1>
              <p className="mt-4 max-w-xl text-base leading-8 text-[var(--ink-muted)]">
                مصحف يومي متكامل يجمع التلاوة والتفسير، حفظ التقدم في القرآن، مواقيت الصلاة والأذان بأصوات متعددة، اتجاه القبلة، التقويم الهجري والمناسبات، والأذكار الصوتية بأصوات المشايخ.
              </p>

              <div className="mt-7 flex flex-wrap items-center gap-3">
                <a
                  href="#reader"
                  className="inline-flex items-center gap-2 whitespace-nowrap rounded-xl bg-[var(--accent)] px-6 py-3 text-sm font-semibold text-white transition-colors hover:bg-[var(--accent-hover)]"
                >
                  <BookOpen className="h-4 w-4" />
                  <span>تصفّح المصحف الآن</span>
                </a>
                {stats.lastSavedAt && (
                  <button
                    type="button"
                    onClick={resumeSavedReading}
                    className="inline-flex items-center gap-2 whitespace-nowrap rounded-xl border border-[var(--accent-gold)]/55 bg-[var(--surface-subtle)] px-4 py-3 text-xs font-bold text-[var(--ink)] transition-colors hover:bg-[var(--accent-soft)] sm:text-sm"
                  >
                    <BookmarkCheck className="h-4 w-4 shrink-0 text-[var(--accent-gold)]" />
                    <span>تابع: {stats.lastSavedSurahName} (ص {toArabicDigits(stats.lastSavedPage)})</span>
                  </button>
                )}
              </div>

              <div className="mt-3">
                <button
                  type="button"
                  onClick={() => setSadaqahOpen(true)}
                  className="inline-flex items-center gap-2 text-xs font-bold text-[var(--ink-muted)] transition-colors hover:text-[var(--accent)]"
                >
                  <Heart className="h-3.5 w-3.5 shrink-0 text-[var(--accent-gold)]" />
                  <span>{SADAQAH_TEXT}</span>
                </button>
              </div>

              {/* Theme Switcher */}
              <div className="mt-6 flex flex-wrap items-center gap-2 text-xs">
                <span className="text-[var(--ink-muted)]">المظهر:</span>
                <div className="inline-flex rounded-lg bg-[var(--surface-subtle)] p-1">
                  <button
                    type="button"
                    onClick={() => setTheme('light')}
                    className={`inline-flex items-center gap-1 whitespace-nowrap rounded-md px-3 py-1 font-medium transition-colors ${
                      theme === 'light' ? 'bg-[var(--surface)] text-[var(--accent)] shadow-sm' : 'text-[var(--ink-muted)]'
                    }`}
                  >
                    <Sun className="h-3.5 w-3.5" />
                    <span>نهاري</span>
                  </button>
                  <button
                    type="button"
                    onClick={() => setTheme('sepia')}
                    className={`whitespace-nowrap rounded-md px-3 py-1 font-medium transition-colors ${
                      theme === 'sepia' ? 'bg-[var(--surface)] text-[var(--accent)] shadow-sm' : 'text-[var(--ink-muted)]'
                    }`}
                  >
                    ورقي دافئ
                  </button>
                  <button
                    type="button"
                    onClick={() => setTheme('dark')}
                    className={`inline-flex items-center gap-1 whitespace-nowrap rounded-md px-3 py-1 font-medium transition-colors ${
                      theme === 'dark' ? 'bg-[var(--surface)] text-[var(--accent)] shadow-sm' : 'text-[var(--ink-muted)]'
                    }`}
                  >
                    <Moon className="h-3.5 w-3.5" />
                    <span>ليلي داكن</span>
                  </button>
                </div>
              </div>
            </div>

            <div className="relative overflow-hidden rounded-2xl border border-[var(--accent-gold)]/35 bg-[var(--surface-subtle)] lg:col-span-6">
              <img
                src={HERO_IMAGE}
                alt="مكتبة إسلامية هادئة بأقواس حجرية ونور الصباح"
                referrerPolicy="no-referrer"
                className="h-72 w-full object-cover lg:h-full"
              />
            </div>
          </div>

          {/* 4-Column Summary Strip */}
          <div className="mt-10 grid grid-cols-2 gap-6 border-t border-[var(--hairline)] pt-7 md:grid-cols-4">
            <div>
              <p className="text-2xl font-bold tabular-nums text-[var(--accent)]">٦٠٤</p>
              <p className="mt-0.5 text-xs text-[var(--ink-muted)]">صفحة عثمانية كاملة الفهرس</p>
            </div>
            <div>
              <p className="text-2xl font-bold tabular-nums text-[var(--accent)]">٧</p>
              <p className="mt-0.5 text-xs text-[var(--ink-muted)]">أصوات أذان حقيقية متعددة</p>
            </div>
            <div>
              <p className="text-2xl font-bold tabular-nums text-[var(--accent)]">٤</p>
              <p className="mt-0.5 text-xs text-[var(--ink-muted)]">مشايخ لأذكار الصباح والمساء</p>
            </div>
            <div>
              <p className="text-2xl font-bold tabular-nums text-[var(--accent)]">١٠٠٪</p>
              <p className="mt-0.5 text-xs text-[var(--ink-muted)]">مجاني بالكامل بدون إعلانات</p>
            </div>
          </div>
        </section>

        {/* 1. Interactive Mushaf Reader */}
        <WebMushafPreview />

        {/* 2. Prayer Times, Adhan Voices, Qibla & Hijri Calendar */}
        <PrayerHubSection />

        {/* 3. Adhkar Audio, Digital Tasbeeh & Khatmah Tracker */}
        <MuslimToolsSection />

        {/* 4. Achievements, Daily Stats & Resume Reading */}
        <ProgressSummarySection />

        {/* Features Asymmetric Grid */}
        <section id="features" className="border-t border-[var(--hairline)] py-14">
          <div className="mx-auto max-w-6xl px-5">
            <div className="grid items-stretch gap-8 lg:grid-cols-12">
              <div className="overflow-hidden rounded-2xl border border-[var(--accent-gold)]/35 bg-[var(--surface-subtle)] lg:col-span-5">
                <img
                  src={MUSHAF_IMAGE}
                  alt="مصحف مفتوح على حامل خشبي منقوش"
                  referrerPolicy="no-referrer"
                  className="h-72 w-full object-cover lg:h-full"
                />
              </div>
              <div className="flex flex-col justify-center lg:col-span-7">
                <p className="text-xs font-semibold text-[var(--accent-gold)]">تنظيم متكامل</p>
                <h2 className="mt-1 text-2xl font-bold text-[var(--ink)] sm:text-3xl">
                  كل عباداتك اليومية في خمسة أقسام واضحة
                </h2>
                <div className="mt-6 grid gap-5 sm:grid-cols-2">
                  {FEATURES.map((feat) => (
                    <div
                      key={feat.num}
                      className="border-t border-[var(--hairline)] pt-4"
                    >
                      <span className="text-xs font-semibold tabular-nums text-[var(--accent-gold)]">
                        {feat.num}.
                      </span>
                      <h3 className="mt-1 text-base font-bold text-[var(--ink)]">{feat.title}</h3>
                      <p className="mt-1.5 text-sm leading-7 text-[var(--ink-muted)]">{feat.desc}</p>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Full Android Project Explorer & ZIP Export */}
        <AndroidProjectExplorer />
      </main>

      {/* Quiet Footer with Mandatory Sadaqah Jariyah Button */}
      <footer className="border-t border-[var(--hairline)] bg-[var(--surface)] py-10">
        <div className="mx-auto flex max-w-6xl flex-col items-center gap-4 px-5 text-center">
          <button
            type="button"
            onClick={() => setSadaqahOpen(true)}
            className="inline-flex items-center gap-2 rounded-xl border border-[var(--accent-gold)]/50 bg-[var(--accent-soft)] px-6 py-3 text-sm font-bold text-[var(--ink)] transition-colors hover:bg-[var(--accent)] hover:text-white"
          >
            <Heart className="h-4 w-4 shrink-0" />
            <span>{SADAQAH_TEXT}</span>
          </button>
          <p className="text-xs text-[var(--ink-muted)]">
            القرآن الكريم · مجاني بالكامل بدون إعلانات
          </p>
        </div>
      </footer>

      <SadaqahModal open={sadaqahOpen} onClose={() => setSadaqahOpen(false)} />
    </div>
  );
}
