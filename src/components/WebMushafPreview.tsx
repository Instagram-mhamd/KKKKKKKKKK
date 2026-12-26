import { useEffect, useRef, useState } from 'react';
import {
  Bookmark,
  ChevronLeft,
  ChevronRight,
  Copy,
  Download,
  Pause,
  Play,
  Volume2,
  Check,
  BookOpen,
} from 'lucide-react';
import {
  BASMALAH,
  QUICK_SURAHS,
  RECITERS,
  SURAH_NAMES,
  type WebAyah,
  toArabicDigits,
} from '../data/quranMeta';

const CDN_BASE = 'https://cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1';
const CACHE_PREFIX = 'quran_page_v1_';

async function fetchWithFallback(primaryUrl: string, fallbackUrl: string) {
  try {
    const res = await fetch(primaryUrl);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return await res.json();
  } catch {
    const res = await fetch(fallbackUrl);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return await res.json();
  }
}

export function WebMushafPreview() {
  const [pageNo, setPageNo] = useState<number>(() => {
    const saved = Number(localStorage.getItem('quran_last_page'));
    return saved >= 1 && saved <= 604 ? saved : 1;
  });
  const [ayahs, setAyahs] = useState<WebAyah[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [selectedAyah, setSelectedAyah] = useState<WebAyah | null>(null);
  const [fontSize, setFontSize] = useState(26);
  const [reciterId, setReciterId] = useState<string>(RECITERS[0].id);
  const [playingKey, setPlayingKey] = useState<string | null>(null);
  const [khatmahBookmark, setKhatmahBookmark] = useState<{ page: number; label: string } | null>(() => {
    try {
      const raw = localStorage.getItem('quran_khatmah_bm');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [copiedKey, setCopiedKey] = useState<string | null>(null);
  const audioRef = useRef<HTMLAudioElement | null>(null);

  useEffect(() => {
    let active = true;
    localStorage.setItem('quran_last_page', String(pageNo));

    async function loadPage() {
      setLoading(true);
      setError(null);
      setSelectedAyah(null);

      try {
        const cachedRaw = localStorage.getItem(CACHE_PREFIX + pageNo);
        if (cachedRaw) {
          const cached = JSON.parse(cachedRaw) as WebAyah[];
          if (active && cached.length > 0) {
            setAyahs(cached);
            setLoading(false);
            return;
          }
        }

        const uthmaniData = await fetchWithFallback(
          `${CDN_BASE}/editions/ara-quranuthmanihaf/pages/${pageNo}.min.json`,
          `https://raw.githubusercontent.com/fawazahmed0/quran-api/1/editions/ara-quranuthmanihaf/pages/${pageNo}.min.json`
        ).catch(() =>
          fetchWithFallback(
            `${CDN_BASE}/editions/ara-quranuthmanihaf/pages/${pageNo}.json`,
            `https://api.alquran.cloud/v1/page/${pageNo}/quran-uthmani`
          )
        );

        const rawVerses: { chapter: number; verse: number; text: string }[] = Array.isArray(uthmaniData?.pages)
          ? uthmaniData.pages
          : Array.isArray(uthmaniData?.quran)
            ? uthmaniData.quran
            : (uthmaniData?.data?.ayahs || []).map((a: { surah?: { number?: number }; numberInSurah?: number; text?: string }) => ({
                chapter: a.surah?.number || 0,
                verse: a.numberInSurah || 0,
                text: (a.text || '').replace(/^\uFEFF/, ''),
              }));

        const uniqueSurahs = Array.from(new Set(rawVerses.map((v) => v.chapter).filter(Boolean)));
        const tafsirMap = new Map<string, string>();

        await Promise.all(
          uniqueSurahs.map(async (surahNum) => {
            try {
              const tRes = await fetch(
                `https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/ar-tafsir-muyassar/${surahNum}.json`
              );
              if (tRes.ok) {
                const tArr = await tRes.json();
                if (Array.isArray(tArr)) {
                  for (const item of tArr) {
                    tafsirMap.set(`${item.surah || surahNum}:${item.ayah}`, item.text || '');
                  }
                }
              }
            } catch {
              // ignore individual surah tafsir failure
            }
          })
        );

        if (tafsirMap.size === 0) {
          try {
            const fbRes = await fetch(`https://api.alquran.cloud/v1/page/${pageNo}/ar.muyassar`);
            if (fbRes.ok) {
              const fbJson = await fbRes.json();
              for (const a of fbJson?.data?.ayahs || []) {
                tafsirMap.set(`${a.surah?.number}:${a.numberInSurah}`, a.text || '');
              }
            }
          } catch {
            // ignore
          }
        }

        const mapped: WebAyah[] = rawVerses
          .filter((v) => v.chapter > 0 && v.verse > 0 && v.text)
          .map((v) => ({
            chapter: v.chapter,
            verse: v.verse,
            text: v.text.replace(/^\uFEFF/, '').trim(),
            tafsir: tafsirMap.get(`${v.chapter}:${v.verse}`) || '',
          }));

        if (active) {
          setAyahs(mapped);
          try {
            localStorage.setItem(CACHE_PREFIX + pageNo, JSON.stringify(mapped));
          } catch {
            // Storage quota reached; ignore
          }
        }
      } catch {
        if (active) {
          setError('تعذر تحميل الصفحة من شبكة jsDelivr حالياً. تحقق من اتصال الإنترنت أو حاول مجدداً.');
        }
      } finally {
        if (active) setLoading(false);
      }
    }

    loadPage();
    return () => {
      active = false;
    };
  }, [pageNo]);

  useEffect(() => {
    return () => {
      audioRef.current?.pause();
    };
  }, []);

  const currentSurahName = ayahs[0] ? SURAH_NAMES[ayahs[0].chapter] || 'الفاتحة' : 'الفاتحة';

  const handleTogglePlay = (ayah: WebAyah) => {
    const key = `${ayah.chapter}:${ayah.verse}`;
    if (playingKey === key) {
      audioRef.current?.pause();
      setPlayingKey(null);
      return;
    }

    const reciter = RECITERS.find((r) => r.id === reciterId) || RECITERS[0];
    const s = String(ayah.chapter).padStart(3, '0');
    const a = String(ayah.verse).padStart(3, '0');
    const url = `https://everyayah.com/data/${reciter.folder}/${s}${a}.mp3`;

    if (!audioRef.current) {
      audioRef.current = new Audio();
      audioRef.current.addEventListener('ended', () => setPlayingKey(null));
      audioRef.current.addEventListener('error', () => setPlayingKey(null));
    }

    audioRef.current.src = url;
    audioRef.current.play().catch(() => setPlayingKey(null));
    setPlayingKey(key);
  };

  const handleSaveKhatmah = (ayah: WebAyah) => {
    const label = `سورة ${SURAH_NAMES[ayah.chapter] || ''} · آية ${toArabicDigits(ayah.verse)}`;
    const next = { page: pageNo, label };
    setKhatmahBookmark(next);
    localStorage.setItem('quran_khatmah_bm', JSON.stringify(next));
  };

  const handleCopyAyah = async (ayah: WebAyah) => {
    const text = `﴿${ayah.text}﴾ — سورة ${SURAH_NAMES[ayah.chapter] || ''}، الآية ${toArabicDigits(ayah.verse)}`;
    try {
      await navigator.clipboard.writeText(text);
      setCopiedKey(`${ayah.chapter}:${ayah.verse}`);
      setTimeout(() => setCopiedKey(null), 1800);
    } catch {
      // ignore
    }
  };

  const handleDownloadCard = (ayah: WebAyah) => {
    const canvas = document.createElement('canvas');
    canvas.width = 1080;
    canvas.height = 1080;
    const ctx = canvas.getContext('2d');
    if (!ctx) return;

    ctx.fillStyle = '#FBF5E6';
    ctx.fillRect(0, 0, 1080, 1080);

    ctx.strokeStyle = '#0F5132';
    ctx.lineWidth = 10;
    ctx.strokeRect(48, 48, 984, 984);
    ctx.strokeStyle = '#B8860B';
    ctx.lineWidth = 3;
    ctx.strokeRect(68, 68, 944, 944);

    ctx.direction = 'rtl';
    ctx.textAlign = 'center';
    ctx.fillStyle = '#0F5132';
    ctx.font = 'bold 46px Cairo, sans-serif';
    ctx.fillText(`سورة ${SURAH_NAMES[ayah.chapter] || ''}`, 540, 170);

    ctx.fillStyle = '#2C2416';
    ctx.font = '48px "Amiri Quran", serif';
    const words = ayah.text.split(' ');
    const lines: string[] = [];
    let current = '';
    for (const w of words) {
      const test = current ? `${current} ${w}` : w;
      if (ctx.measureText(test).width > 800 && current) {
        lines.push(current);
        current = w;
      } else {
        current = test;
      }
    }
    if (current) lines.push(current);

    const lineHeight = 86;
    const startY = 540 - ((lines.length - 1) * lineHeight) / 2;
    lines.forEach((line, i) => {
      ctx.fillText(line, 540, startY + i * lineHeight);
    });

    ctx.fillStyle = '#946811';
    ctx.font = 'bold 30px Cairo, sans-serif';
    ctx.fillText(`الآية ${toArabicDigits(ayah.verse)} · الصفحة ${toArabicDigits(pageNo)}`, 540, 910);

    ctx.fillStyle = '#6E5F46';
    ctx.font = '22px Cairo, sans-serif';
    ctx.fillText('تطبيق القرآن الكريم · صدقة جارية: ABDULRAHMAN DAWOOD', 540, 965);

    const link = document.createElement('a');
    link.download = `ayah_${ayah.chapter}_${ayah.verse}.png`;
    link.href = canvas.toDataURL('image/png');
    link.click();
  };

  // Group ayahs by surah on this page
  const grouped: { chapter: number; items: WebAyah[] }[] = [];
  for (const ayah of ayahs) {
    const last = grouped[grouped.length - 1];
    if (!last || last.chapter !== ayah.chapter) {
      grouped.push({ chapter: ayah.chapter, items: [ayah] });
    } else {
      last.items.push(ayah);
    }
  }

  return (
    <section id="reader" className="py-14 border-t border-[var(--hairline)]">
      <div className="mx-auto max-w-6xl px-5">
        <div className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
          <div>
            <p className="text-xs font-semibold text-[var(--accent-gold)]">01. معاينة حية للمصحف</p>
            <h2 className="mt-1 text-2xl font-bold text-[var(--ink)] sm:text-3xl">
              تصفّح المصحف وجرّب التفسير والتلاوة
            </h2>
            <p className="mt-1.5 text-sm text-[var(--ink-muted)]">
              تُجلب الصفحات مباشرةً من jsDelivr مع حفظ محلي فوري، وانقر على أي آية لعرض التفسير الميسر أو التلاوة أو تحميل بطاقة صورة.
            </p>
          </div>
          {khatmahBookmark && (
            <button
              type="button"
              onClick={() => setPageNo(khatmahBookmark.page)}
              className="inline-flex items-center gap-2 self-start whitespace-nowrap rounded-lg border border-[var(--hairline)] bg-[var(--surface)] px-3.5 py-2 text-xs font-semibold text-[var(--accent)] transition-colors hover:bg-[var(--accent-soft)] md:self-auto"
            >
              <Bookmark className="h-3.5 w-3.5" />
              <span>فاصل الختمة: {khatmahBookmark.label}</span>
            </button>
          )}
        </div>

        {/* Quick Surah Selector */}
        <div className="mt-6 flex flex-wrap items-center gap-2">
          {QUICK_SURAHS.map((s) => (
            <button
              key={s.number}
              type="button"
              onClick={() => setPageNo(s.startPage)}
              className={`whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                pageNo === s.startPage
                  ? 'bg-[var(--accent)] text-white'
                  : 'bg-[var(--surface-subtle)] text-[var(--ink)] hover:bg-[var(--accent-soft)]'
              }`}
            >
              {s.nameAr}
            </button>
          ))}
        </div>

        {/* Reader Canvas */}
        <div className="mt-4 overflow-hidden rounded-2xl border border-[var(--hairline)] bg-[var(--surface)]">
          {/* Reader Toolbar */}
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[var(--hairline)] bg-[var(--surface-subtle)] px-4 py-3 sm:px-6">
            <div className="flex items-center gap-2 text-sm">
              <BookOpen className="h-4 w-4 text-[var(--accent)]" />
              <span className="font-bold text-[var(--ink)]">سورة {currentSurahName}</span>
              <span className="text-[var(--ink-muted)]">·</span>
              <span className="tabular-nums text-[var(--ink-muted)]">صفحة {toArabicDigits(pageNo)} من ٦٠٤</span>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <select
                value={reciterId}
                onChange={(e) => setReciterId(e.target.value)}
                aria-label="اختيار القارئ"
                className="rounded-lg border border-[var(--hairline)] bg-[var(--surface)] px-2.5 py-1.5 text-xs font-medium text-[var(--ink)]"
              >
                {RECITERS.map((r) => (
                  <option key={r.id} value={r.id}>
                    {r.nameAr}
                  </option>
                ))}
              </select>

              <div className="flex items-center gap-1 rounded-lg border border-[var(--hairline)] bg-[var(--surface)] px-2 py-1 text-xs">
                <button
                  type="button"
                  onClick={() => setFontSize((s) => Math.max(18, s - 2))}
                  className="px-1.5 font-bold text-[var(--ink)] hover:text-[var(--accent)]"
                  aria-label="تصغير الخط"
                >
                  أ-
                </button>
                <span className="tabular-nums text-[var(--ink-muted)]">{fontSize}</span>
                <button
                  type="button"
                  onClick={() => setFontSize((s) => Math.min(38, s + 2))}
                  className="px-1.5 font-bold text-[var(--ink)] hover:text-[var(--accent)]"
                  aria-label="تكبير الخط"
                >
                  أ+
                </button>
              </div>

              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => setPageNo((p) => Math.max(1, p - 1))}
                  disabled={pageNo <= 1}
                  className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-[var(--hairline)] bg-[var(--surface)] text-[var(--ink)] disabled:opacity-40"
                  aria-label="الصفحة السابقة"
                >
                  <ChevronRight className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => setPageNo((p) => Math.min(604, p + 1))}
                  disabled={pageNo >= 604}
                  className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-[var(--hairline)] bg-[var(--surface)] text-[var(--ink)] disabled:opacity-40"
                  aria-label="الصفحة التالية"
                >
                  <ChevronLeft className="h-4 w-4" />
                </button>
              </div>
            </div>
          </div>

          {/* Page Content */}
          <div className="min-h-[300px] px-5 py-8 sm:px-10 sm:py-10">
            {loading && (
              <div className="flex min-h-[220px] items-center justify-center text-sm text-[var(--ink-muted)]">
                جاري تحميل الصفحة {toArabicDigits(pageNo)}...
              </div>
            )}

            {error && (
              <div className="flex min-h-[220px] flex-col items-center justify-center gap-3 text-center">
                <p className="text-sm text-[var(--ink-muted)]">{error}</p>
                <button
                  type="button"
                  onClick={() => setPageNo((p) => p)}
                  className="rounded-lg bg-[var(--accent)] px-4 py-2 text-xs font-semibold text-white"
                >
                  إعادة المحاولة
                </button>
              </div>
            )}

            {!loading && !error && (
              <div className="mx-auto max-w-4xl space-y-6">
                {grouped.map((group) => {
                  const startsSurah = group.items[0]?.verse === 1;
                  return (
                    <div key={group.chapter}>
                      {startsSurah && (
                        <div className="mb-5 text-center">
                          <div className="mx-auto max-w-md rounded-xl border border-[var(--accent-gold)]/40 bg-[var(--surface-subtle)] py-2.5">
                            <h3 className="font-quran text-2xl text-[var(--accent)]">
                              سورة {SURAH_NAMES[group.chapter] || ''}
                            </h3>
                          </div>
                          {group.chapter !== 1 && group.chapter !== 9 && (
                            <p className="font-quran mt-4 text-xl text-[var(--ink)]">{BASMALAH}</p>
                          )}
                        </div>
                      )}

                      <p
                        className="font-quran text-justify leading-[2.25] text-[var(--ink)]"
                        style={{ fontSize: `${fontSize}px` }}
                      >
                        {group.items.map((ayah) => {
                          const key = `${ayah.chapter}:${ayah.verse}`;
                          const active = selectedAyah?.chapter === ayah.chapter && selectedAyah?.verse === ayah.verse;
                          return (
                            <span
                              key={key}
                              role="button"
                              tabIndex={0}
                              onClick={() => setSelectedAyah(ayah)}
                              onKeyDown={(e) => {
                                if (e.key === 'Enter' || e.key === ' ') {
                                  e.preventDefault();
                                  setSelectedAyah(ayah);
                                }
                              }}
                              className={`cursor-pointer rounded px-1 transition-colors ${
                                active
                                  ? 'bg-[var(--accent-soft)] text-[var(--accent)]'
                                  : 'hover:bg-[var(--surface-subtle)]'
                              }`}
                            >
                              {ayah.text}{' '}
                              <span className="text-[var(--accent-gold)]">
                                ﴿{toArabicDigits(ayah.verse)}﴾
                              </span>{' '}
                            </span>
                          );
                        })}
                      </p>
                    </div>
                  );
                })}
              </div>
            )}
          </div>

          {/* Interactive Ayah Action Bar */}
          {selectedAyah && (
            <div className="border-t border-[var(--hairline)] bg-[var(--surface-subtle)] px-5 py-5 sm:px-8 animate-subtle-fade">
              <div className="flex flex-col gap-4 lg:flex-row lg:items-start lg:justify-between">
                <div className="max-w-2xl">
                  <div className="flex items-center gap-2 text-xs font-semibold text-[var(--accent)]">
                    <span>التفسير الميسر</span>
                    <span className="text-[var(--ink-muted)]">·</span>
                    <span>
                      سورة {SURAH_NAMES[selectedAyah.chapter] || ''} آية {toArabicDigits(selectedAyah.verse)}
                    </span>
                  </div>
                  <p className="mt-1.5 text-sm leading-7 text-[var(--ink)]">
                    {selectedAyah.tafsir || 'التفسير الميسر غير متوفر مؤقتاً لهذه الآية.'}
                  </p>
                </div>

                <div className="flex flex-wrap items-center gap-2">
                  <button
                    type="button"
                    onClick={() => handleTogglePlay(selectedAyah)}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg bg-[var(--accent)] px-3.5 py-2 text-xs font-semibold text-white"
                  >
                    {playingKey === `${selectedAyah.chapter}:${selectedAyah.verse}` ? (
                      <>
                        <Pause className="h-3.5 w-3.5" />
                        <span>إيقاف</span>
                      </>
                    ) : (
                      <>
                        <Play className="h-3.5 w-3.5" />
                        <span>استماع</span>
                      </>
                    )}
                  </button>

                  <button
                    type="button"
                    onClick={() => handleSaveKhatmah(selectedAyah)}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg border border-[var(--hairline)] bg-[var(--surface)] px-3 py-2 text-xs font-semibold text-[var(--ink)] hover:bg-[var(--accent-soft)]"
                  >
                    <Bookmark className="h-3.5 w-3.5 text-[var(--accent)]" />
                    <span>فاصل الختمة</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => handleCopyAyah(selectedAyah)}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg border border-[var(--hairline)] bg-[var(--surface)] px-3 py-2 text-xs font-semibold text-[var(--ink)] hover:bg-[var(--accent-soft)]"
                  >
                    {copiedKey === `${selectedAyah.chapter}:${selectedAyah.verse}` ? (
                      <Check className="h-3.5 w-3.5 text-[var(--accent)]" />
                    ) : (
                      <Copy className="h-3.5 w-3.5" />
                    )}
                    <span>نسخ</span>
                  </button>

                  <button
                    type="button"
                    onClick={() => handleDownloadCard(selectedAyah)}
                    className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg border border-[var(--hairline)] bg-[var(--surface)] px-3 py-2 text-xs font-semibold text-[var(--ink)] hover:bg-[var(--accent-soft)]"
                  >
                    <Download className="h-3.5 w-3.5 text-[var(--accent-gold)]" />
                    <span>بطاقة صورة</span>
                  </button>
                </div>
              </div>

              {playingKey && (
                <div className="mt-3 flex items-center gap-2 text-xs text-[var(--accent)]">
                  <Volume2 className="h-3.5 w-3.5" />
                  <span>
                    جاري التلاوة بصوت {(RECITERS.find((r) => r.id === reciterId) || RECITERS[0]).nameAr} من EveryAyah
                  </span>
                </div>
              )}
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
