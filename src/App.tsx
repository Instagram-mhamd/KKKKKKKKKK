import { useEffect, useState } from 'react';
import { Heart, Moon, Sun, BookOpen } from 'lucide-react';
import { SADAQAH_TEXT, type WebTheme } from './data/quranMeta';
import { WebMushafPreview } from './components/WebMushafPreview';
import { MuslimToolsSection } from './components/MuslimToolsSection';
import { AndroidProjectExplorer } from './components/AndroidProjectExplorer';
import { SadaqahModal } from './components/SadaqahModal';

const HERO_IMAGE = '/src/assets/images/quran_hero_sanctuary_1798282306304.jpg';
const MUSHAF_IMAGE = '/src/assets/images/quran_mushaf_rehal_1798282305246.jpg';

const FEATURES = [
  {
    num: '٠١',
    title: 'قراءة كاملة بدون إنترنت',
    desc: 'تصفح أفقي سلس لـ ٦٠٤ صفحات بإطار ذهبي هادئ مع إمكانية حفظ المصحف والتفسير كاملاً للقراءة في أي وقت.',
  },
  {
    num: '٠٢',
    title: 'بطاقة التفسير الميسر بالصوت',
    desc: 'انقر على أي آية ليظهر تفسيرها في بطاقة واضحة مع زر لقراءة التفسير صوتياً والتنقل بين الآيات بلمسة واحدة.',
  },
  {
    num: '٠٣',
    title: 'تشغيل الصفحة أو نطاق آيات',
    desc: 'استمع إلى الصفحة كاملةً متصلةً أو حدّد من أي آية إلى أي آية مع خيارات التكرار للحفظ والمراجعة بصوت أشهر القراء.',
  },
  {
    num: '٠٤',
    title: 'ختمة مخصصة ومسبحة رقمية',
    desc: 'حدد عدد الأيام وموعد التذكير اليومي ليرشدك التطبيق لوردك من صفحة إلى صفحة، ويحفظ كل ختمة مكتملة في سجلك.',
  },
];

export default function App() {
  const [theme, setTheme] = useState<WebTheme>(() => {
    const saved = localStorage.getItem('web_theme') as WebTheme | null;
    return saved === 'light' || saved === 'sepia' || saved === 'dark' ? saved : 'sepia';
  });
  const [sadaqahOpen, setSadaqahOpen] = useState(false);

  useEffect(() => {
    const root = document.documentElement;
    root.classList.remove('dark', 'theme-sepia');
    if (theme === 'dark') root.classList.add('dark');
    if (theme === 'sepia') root.classList.add('theme-sepia');
    localStorage.setItem('web_theme', theme);
  }, [theme]);

  return (
    <div className="min-h-screen bg-[var(--canvas)] text-[var(--ink)]">
      {/* Top Bar Contract: 1-line brand wordmark — 4 concise links — 1 primary action */}
      <header className="sticky top-0 z-30 border-b border-[var(--hairline)] bg-[var(--surface)]/95 backdrop-blur-sm">
        <div className="mx-auto flex max-w-6xl items-center justify-between gap-8 px-5 py-3.5">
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
            <a href="#tools" className="shrink-0 whitespace-nowrap transition-colors hover:text-[var(--ink)]">
              الأدوات
            </a>
            <a href="#features" className="shrink-0 whitespace-nowrap transition-colors hover:text-[var(--ink)]">
              المزايا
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
                ۞ &nbsp; مجاني بالكامل · بدون إعلانات · يعمل دون إنترنت
              </p>
              <h1 className="mt-3 text-balance text-[clamp(2.25rem,4vw,3.5rem)] font-bold leading-[1.2] text-[var(--ink)]">
                القرآن الكريم بهدوء المصحف الورقي على هاتفك
              </h1>
              <p className="mt-4 max-w-xl text-base leading-8 text-[var(--ink-muted)]">
                رفيقك اليومي لتلاوة كتاب الله وتدبره، يجمع الرسم العثماني، بطاقة التفسير الميسر بالصوت، تلاوة الصفحة كاملة أو تحديد نطاق آيات للتكرار، الفواصل الملونة، المسبحة الرقمية، الأذكار، ومتابعة الختمة.
              </p>

              <div className="mt-7 flex flex-wrap items-center gap-3">
                <a
                  href="#reader"
                  className="inline-flex items-center gap-2 whitespace-nowrap rounded-xl bg-[var(--accent)] px-6 py-3 text-sm font-semibold text-white transition-colors hover:bg-[var(--accent-hover)]"
                >
                  <BookOpen className="h-4 w-4" />
                  <span>تصفّح المصحف الآن</span>
                </a>
                <button
                  type="button"
                  onClick={() => setSadaqahOpen(true)}
                  className="inline-flex items-center gap-2 whitespace-nowrap rounded-xl border border-[var(--accent-gold)]/45 bg-[var(--surface-subtle)] px-5 py-3 text-xs font-bold text-[var(--ink)] transition-colors hover:bg-[var(--accent-soft)] sm:text-sm"
                >
                  <Heart className="h-4 w-4 shrink-0 text-[var(--accent-gold)]" />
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
              <p className="text-2xl font-bold tabular-nums text-[var(--accent)]">١١٤</p>
              <p className="mt-0.5 text-xs text-[var(--ink-muted)]">سورة و٣٠ جزءاً مرتبة بوضوح</p>
            </div>
            <div>
              <p className="text-2xl font-bold tabular-nums text-[var(--accent)]">٤</p>
              <p className="mt-0.5 text-xs text-[var(--ink-muted)]">من كبار القراء مع خيار التكرار</p>
            </div>
            <div>
              <p className="text-2xl font-bold tabular-nums text-[var(--accent)]">١٠٠٪</p>
              <p className="mt-0.5 text-xs text-[var(--ink-muted)]">مجاني بالكامل بدون إعلانات</p>
            </div>
          </div>
        </section>

        {/* Live Interactive Mushaf Reader */}
        <WebMushafPreview />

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
                <p className="text-xs font-semibold text-[var(--accent-gold)]">تجربة قراءة مريحة</p>
                <h2 className="mt-1 text-2xl font-bold text-[var(--ink)] sm:text-3xl">
                  مصمم للخشوع والسكينة في كل تلاوة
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

        {/* Muslim Daily Tools */}
        <MuslimToolsSection />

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
