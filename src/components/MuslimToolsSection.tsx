import { useState } from 'react';
import { RotateCcw } from 'lucide-react';
import { ADHKAR_DATA, TASBEEH_PHRASES, toArabicDigits } from '../data/quranMeta';

export function MuslimToolsSection() {
  const [activeTab, setActiveTab] = useState<'khatmah' | 'tasbeeh' | 'adhkar'>('khatmah');

  // Khatmah state
  const [khatmahDays, setKhatmahDays] = useState(30);
  const dailyPages = Math.ceil(604 / Math.max(1, khatmahDays));

  // Tasbeeh state persisted in localStorage
  const [phraseIdx, setPhraseIdx] = useState(0);
  const [tasbeehMap, setTasbeehMap] = useState<Record<string, number>>(() => {
    try {
      const raw = localStorage.getItem('web_tasbeeh_counts');
      return raw ? JSON.parse(raw) : {};
    } catch {
      return {};
    }
  });

  // Adhkar state
  const [adhkarCat, setAdhkarCat] = useState<'morning' | 'evening' | 'prayer'>('morning');
  const [adhkarCounts, setAdhkarCounts] = useState<Record<string, number>>({});

  const currentPhrase = TASBEEH_PHRASES[phraseIdx];
  const currentTasbeehCount = tasbeehMap[currentPhrase] || 0;

  const incrementTasbeeh = () => {
    if (navigator.vibrate) navigator.vibrate(20);
    const next = { ...tasbeehMap, [currentPhrase]: currentTasbeehCount + 1 };
    setTasbeehMap(next);
    localStorage.setItem('web_tasbeeh_counts', JSON.stringify(next));
  };

  const resetTasbeeh = () => {
    const next = { ...tasbeehMap, [currentPhrase]: 0 };
    setTasbeehMap(next);
    localStorage.setItem('web_tasbeeh_counts', JSON.stringify(next));
  };

  const filteredAdhkar = ADHKAR_DATA.filter((item) => item.category === adhkarCat);

  return (
    <section id="tools" className="border-t border-[var(--hairline)] py-14">
      <div className="mx-auto max-w-6xl px-5">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-xs font-semibold text-[var(--accent-gold)]">02. أدوات المسلم اليومية</p>
            <h2 className="mt-1 text-2xl font-bold text-[var(--ink)] sm:text-3xl">
              الختمة والمسبحة والأذكار بدون إنترنت
            </h2>
          </div>

          <div className="inline-flex rounded-xl bg-[var(--surface-subtle)] p-1 self-start">
            {[
              { id: 'khatmah', label: 'متتبع الختمة' },
              { id: 'tasbeeh', label: 'المسبحة' },
              { id: 'adhkar', label: 'الأذكار' },
            ].map((tab) => (
              <button
                key={tab.id}
                type="button"
                onClick={() => setActiveTab(tab.id as 'khatmah' | 'tasbeeh' | 'adhkar')}
                className={`whitespace-nowrap rounded-lg px-4 py-1.5 text-xs font-semibold transition-colors ${
                  activeTab === tab.id
                    ? 'bg-[var(--surface)] text-[var(--accent)] shadow-sm'
                    : 'text-[var(--ink-muted)] hover:text-[var(--ink)]'
                }`}
              >
                {tab.label}
              </button>
            ))}
          </div>
        </div>

        <div className="mt-6 rounded-2xl border border-[var(--hairline)] bg-[var(--surface)] p-6 sm:p-8">
          {activeTab === 'khatmah' && (
            <div className="grid gap-8 md:grid-cols-2 md:items-center">
              <div>
                <h3 className="text-lg font-bold text-[var(--ink)]">حاسبة الورد اليومي للختمة</h3>
                <p className="mt-1.5 text-sm text-[var(--ink-muted)]">
                  اختر عدد الأيام التي ترغب في ختم المصحف فيها (٦٠٤ صفحة) ليحسب التطبيق وردك اليومي ويذكّرك محلياً.
                </p>
                <div className="mt-6">
                  <div className="mb-2 flex items-center justify-between text-sm font-semibold">
                    <span>مدة الختمة</span>
                    <span className="tabular-nums text-[var(--accent)]">{toArabicDigits(khatmahDays)} يوماً</span>
                  </div>
                  <input
                    type="range"
                    min={7}
                    max={120}
                    value={khatmahDays}
                    onChange={(e) => setKhatmahDays(Number(e.target.value))}
                    className="w-full accent-[var(--accent)]"
                  />
                  <div className="mt-1 flex justify-between text-xs text-[var(--ink-muted)]">
                    <span>٧ أيام</span>
                    <span>٣٠ يوماً</span>
                    <span>١٢٠ يوماً</span>
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-6 border-t border-[var(--hairline)] pt-6 md:border-r md:border-t-0 md:pr-8 md:pt-0">
                <div>
                  <p className="text-xs text-[var(--ink-muted)]">الورد اليومي</p>
                  <p className="mt-1 text-3xl font-bold tabular-nums text-[var(--accent)]">
                    {toArabicDigits(dailyPages)}
                  </p>
                  <p className="text-xs text-[var(--ink-muted)]">صفحة يومياً</p>
                </div>
                <div>
                  <p className="text-xs text-[var(--ink-muted)]">لكل صلاة</p>
                  <p className="mt-1 text-3xl font-bold tabular-nums text-[var(--accent-gold)]">
                    {toArabicDigits(Math.ceil(dailyPages / 5))}
                  </p>
                  <p className="text-xs text-[var(--ink-muted)]">صفحات تقريباً</p>
                </div>
              </div>
            </div>
          )}

          {activeTab === 'tasbeeh' && (
            <div className="flex flex-col items-center py-4 text-center">
              <p className="font-quran text-2xl text-[var(--accent)] sm:text-3xl">{currentPhrase}</p>
              <button
                type="button"
                onClick={incrementTasbeeh}
                className="mt-6 flex h-44 w-44 flex-col items-center justify-center rounded-full bg-[var(--accent)] text-white shadow-lg transition-transform active:scale-95 hover:bg-[var(--accent-hover)]"
              >
                <span className="text-5xl font-bold tabular-nums">{toArabicDigits(currentTasbeehCount)}</span>
                <span className="mt-1 text-xs opacity-90">اضغط للتسبيح</span>
              </button>
              <div className="mt-6 flex flex-wrap items-center justify-center gap-2.5">
                <button
                  type="button"
                  onClick={resetTasbeeh}
                  className="inline-flex items-center gap-1.5 rounded-lg border border-[var(--hairline)] px-4 py-2 text-xs font-semibold text-[var(--ink)] hover:bg-[var(--surface-subtle)]"
                >
                  <RotateCcw className="h-3.5 w-3.5" />
                  <span>تصفير</span>
                </button>
                <button
                  type="button"
                  onClick={() => setPhraseIdx((i) => (i + 1) % TASBEEH_PHRASES.length)}
                  className="rounded-lg bg-[var(--surface-subtle)] px-4 py-2 text-xs font-semibold text-[var(--ink)] hover:bg-[var(--accent-soft)]"
                >
                  الذكر التالي
                </button>
              </div>
            </div>
          )}

          {activeTab === 'adhkar' && (
            <div>
              <div className="mb-5 flex flex-wrap gap-2">
                {[
                  { id: 'morning', label: 'أذكار الصباح' },
                  { id: 'evening', label: 'أذكار المساء' },
                  { id: 'prayer', label: 'أذكار ما بعد الصلاة' },
                ].map((c) => (
                  <button
                    key={c.id}
                    type="button"
                    onClick={() => setAdhkarCat(c.id as 'morning' | 'evening' | 'prayer')}
                    className={`rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                      adhkarCat === c.id
                        ? 'bg-[var(--accent)] text-white'
                        : 'bg-[var(--surface-subtle)] text-[var(--ink)] hover:bg-[var(--accent-soft)]'
                    }`}
                  >
                    {c.label}
                  </button>
                ))}
              </div>
              <div className="divide-y divide-[var(--hairline)]">
                {filteredAdhkar.map((item) => {
                  const current = adhkarCounts[item.id] || 0;
                  const done = current >= item.target;
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => {
                        if (!done) {
                          setAdhkarCounts((prev) => ({ ...prev, [item.id]: current + 1 }));
                        }
                      }}
                      className="flex w-full flex-col gap-2 py-4 text-right transition-colors hover:bg-[var(--surface-subtle)]/60 sm:flex-row sm:items-center sm:justify-between sm:px-3 rounded-lg"
                    >
                      <div className="max-w-3xl">
                        <p className="text-base leading-8 text-[var(--ink)]">{item.text}</p>
                        <p className="text-xs text-[var(--ink-muted)]">{item.ref}</p>
                      </div>
                      <span
                        className={`shrink-0 text-sm font-bold tabular-nums ${
                          done ? 'text-[var(--accent)]' : 'text-[var(--accent-gold)]'
                        }`}
                      >
                        {toArabicDigits(current)} / {toArabicDigits(item.target)}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
