import { useEffect, useRef, useState } from 'react';
import {
  Bookmark,
  BookmarkCheck,
  ChevronLeft,
  ChevronRight,
  Copy,
  Download,
  Pause,
  Play,
  Volume2,
  Check,
  BookOpen,
  ListMusic,
  Loader2,
  Square,
  X,
} from 'lucide-react';
import {
  BASMALAH,
  QUICK_SURAHS,
  RECITERS,
  SURAH_NAMES,
  type WebAyah,
  toArabicDigits,
} from '../data/quranMeta';
import { recordPageRead, saveReadingProgressPoint } from '../data/islamicData';
import { downloadAndCacheAudio } from '../data/audioCache';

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
  const [showTafsirModal, setShowTafsirModal] = useState(false);
  const [isSpeakingTafsir, setIsSpeakingTafsir] = useState(false);
  const [fontSize, setFontSize] = useState(26);
  const [reciterId, setReciterId] = useState<string>(RECITERS[0].id);

  // Audio playback & queue (full page or custom range)
  const [playingKey, setPlayingKey] = useState<string | null>(null);
  const [audioLoading, setAudioLoading] = useState(false);
  const [audioCached, setAudioCached] = useState(false);
  const [queueLabel, setQueueLabel] = useState<string | null>(null);
  const queueRef = useRef<WebAyah[]>([]);
  const queueIdxRef = useRef(0);
  const repeatTotalRef = useRef(1);
  const repeatDoneRef = useRef(0);
  const audioRef = useRef<HTMLAudioElement | null>(null);
  const audioAbortRef = useRef<AbortController | null>(null);

  // Range picker state
  const [showRangeModal, setShowRangeModal] = useState(false);
  const [rangeSurah, setRangeSurah] = useState<number>(1);
  const [rangeStart, setRangeStart] = useState<number>(1);
  const [rangeEnd, setRangeEnd] = useState<number>(7);
  const [rangeRepeat, setRangeRepeat] = useState<number>(1);

  const [khatmahBookmark, setKhatmahBookmark] = useState<{ page: number; label: string } | null>(() => {
    try {
      const raw = localStorage.getItem('quran_khatmah_bm');
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  });
  const [copiedKey, setCopiedKey] = useState<string | null>(null);
  const [progressSavedToast, setProgressSavedToast] = useState<string | null>(null);
  const lastTrackedPageRef = useRef<number | null>(null);

  useEffect(() => {
    const onJump = (e: Event) => {
      const targetPage = Number((e as CustomEvent<number>).detail);
      if (targetPage >= 1 && targetPage <= 604) {
        setPageNo(targetPage);
      }
    };
    window.addEventListener('quran-jump-page', onJump);
    return () => window.removeEventListener('quran-jump-page', onJump);
  }, []);

  const stopTafsirSpeech = () => {
    if (typeof window !== 'undefined' && 'speechSynthesis' in window) {
      window.speechSynthesis.cancel();
    }
    setIsSpeakingTafsir(false);
  };

  useEffect(() => {
    let active = true;
    localStorage.setItem('quran_last_page', String(pageNo));
    stopTafsirSpeech();

    async function loadPage() {
      setLoading(true);
      setError(null);
      setSelectedAyah(null);
      setShowTafsirModal(false);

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
            : (uthmaniData?.data?.ayahs || []).map(
                (a: { surah?: { number?: number }; numberInSurah?: number; text?: string }) => ({
                  chapter: a.surah?.number || 0,
                  verse: a.numberInSurah || 0,
                  text: (a.text || '').replace(/^\uFEFF/, ''),
                })
              );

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
              // ignore individual failure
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
            // storage full
          }
        }
      } catch {
        if (active) {
          setError('تعذر تحميل الصفحة حالياً. تحقق من اتصال الإنترنت ثم أعد المحاولة.');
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
      stopTafsirSpeech();
    };
  }, []);

  const currentSurahName = ayahs[0] ? SURAH_NAMES[ayahs[0].chapter] || 'الفاتحة' : 'الفاتحة';

  useEffect(() => {
    if (loading || error || ayahs.length === 0) return;
    if (lastTrackedPageRef.current === null) {
      lastTrackedPageRef.current = pageNo;
      return;
    }
    if (lastTrackedPageRef.current !== pageNo) {
      lastTrackedPageRef.current = pageNo;
      recordPageRead(pageNo, currentSurahName);
    }
  }, [pageNo, loading, error, ayahs.length, currentSurahName]);

  const handleSaveProgressClick = () => {
    saveReadingProgressPoint(pageNo, currentSurahName);
    setProgressSavedToast(`تم حفظ مكان وصولك: سورة ${currentSurahName} · صفحة ${toArabicDigits(pageNo)}`);
    setTimeout(() => setProgressSavedToast(null), 3500);
  };

  const playUrlForAyah = async (ayah: WebAyah) => {
    const reciter = RECITERS.find((r) => r.id === reciterId) || RECITERS[0];
    const s = String(ayah.chapter).padStart(3, '0');
    const a = String(ayah.verse).padStart(3, '0');
    const url = `https://everyayah.com/data/${reciter.folder}/${s}${a}.mp3`;

    if (!audioRef.current) {
      audioRef.current = new Audio();
      audioRef.current.addEventListener('playing', () => setAudioLoading(false));
      audioRef.current.addEventListener('ended', () => {
        if (repeatDoneRef.current + 1 < repeatTotalRef.current) {
          repeatDoneRef.current += 1;
          audioRef.current!.currentTime = 0;
          audioRef.current!.play().catch(() => stopPlayback());
          return;
        }
        repeatDoneRef.current = 0;
        if (queueIdxRef.current + 1 < queueRef.current.length) {
          queueIdxRef.current += 1;
          const nextAyah = queueRef.current[queueIdxRef.current];
          playUrlForAyah(nextAyah);
        } else {
          stopPlayback();
        }
      });
      audioRef.current.addEventListener('error', () => stopPlayback());
    }

    audioAbortRef.current?.abort();
    const ctrl = new AbortController();
    audioAbortRef.current = ctrl;

    setPlayingKey(`${ayah.chapter}:${ayah.verse}`);
    setAudioLoading(true);
    setAudioCached(false);

    try {
      const res = await downloadAndCacheAudio(url, {
        label: `سورة ${SURAH_NAMES[ayah.chapter] || ''} آية ${ayah.verse}`,
        signal: ctrl.signal,
      });
      if (ctrl.signal.aborted) return;
      setAudioCached(res.cachedLocally);
      audioRef.current.src = res.playableUrl;
      await audioRef.current.play();
      setAudioLoading(false);
    } catch (err) {
      if (!(err instanceof DOMException && err.name === 'AbortError')) {
        stopPlayback();
      }
    }
  };

  const stopPlayback = () => {
    audioAbortRef.current?.abort();
    audioAbortRef.current = null;
    audioRef.current?.pause();
    queueRef.current = [];
    queueIdxRef.current = 0;
    repeatDoneRef.current = 0;
    setPlayingKey(null);
    setAudioLoading(false);
    setAudioCached(false);
    setQueueLabel(null);
  };

  const handleTogglePlay = (ayah: WebAyah) => {
    const key = `${ayah.chapter}:${ayah.verse}`;
    if (playingKey === key && queueRef.current.length <= 1) {
      stopPlayback();
      return;
    }
    queueRef.current = [ayah];
    queueIdxRef.current = 0;
    repeatTotalRef.current = 1;
    repeatDoneRef.current = 0;
    setQueueLabel(`سورة ${SURAH_NAMES[ayah.chapter] || ''} · آية ${toArabicDigits(ayah.verse)}`);
    playUrlForAyah(ayah);
  };

  const handlePlayFullPage = () => {
    if (ayahs.length === 0) return;
    if (playingKey && queueRef.current.length > 1) {
      stopPlayback();
      return;
    }
    queueRef.current = [...ayahs];
    queueIdxRef.current = 0;
    repeatTotalRef.current = 1;
    repeatDoneRef.current = 0;
    setQueueLabel(`تلاوة الصفحة ${toArabicDigits(pageNo)} كاملة`);
    playUrlForAyah(ayahs[0]);
  };

  const openRangeDialog = () => {
    if (ayahs.length === 0) return;
    const first = ayahs[0];
    const sameSurahAyahs = ayahs.filter((a) => a.chapter === first.chapter);
    setRangeSurah(first.chapter);
    setRangeStart(sameSurahAyahs[0].verse);
    setRangeEnd(sameSurahAyahs[sameSurahAyahs.length - 1].verse);
    setRangeRepeat(1);
    setShowRangeModal(true);
  };

  const startRangePlayback = () => {
    const from = Math.max(1, Math.min(rangeStart, rangeEnd));
    const to = Math.max(from, rangeEnd);
    const items: WebAyah[] = [];
    for (let v = from; v <= to; v++) {
      items.push({ chapter: rangeSurah, verse: v, text: '' });
    }
    queueRef.current = items;
    queueIdxRef.current = 0;
    repeatTotalRef.current = rangeRepeat;
    repeatDoneRef.current = 0;
    setQueueLabel(
      `سورة ${SURAH_NAMES[rangeSurah] || ''} · من ${toArabicDigits(from)} إلى ${toArabicDigits(to)} (×${toArabicDigits(rangeRepeat)})`
    );
    playUrlForAyah(items[0]);
    setShowRangeModal(false);
  };

  const handleReadTafsirAloud = (ayah: WebAyah) => {
    if (typeof window === 'undefined' || !('speechSynthesis' in window)) return;
    if (isSpeakingTafsir) {
      stopTafsirSpeech();
      return;
    }
    const text = ayah.tafsir || '';
    if (!text) return;
    stopTafsirSpeech();
    const utter = new SpeechSynthesisUtterance(text);
    utter.lang = 'ar-SA';
    utter.rate = 0.92;
    utter.onend = () => setIsSpeakingTafsir(false);
    utter.onerror = () => setIsSpeakingTafsir(false);
    setIsSpeakingTafsir(true);
    window.speechSynthesis.speak(utter);
  };

  const openTafsirForAyah = (ayah: WebAyah) => {
    stopTafsirSpeech();
    setSelectedAyah(ayah);
    setShowTafsirModal(true);
  };

  const navigateTafsir = (delta: number) => {
    if (!selectedAyah) return;
    const idx = ayahs.findIndex((a) => a.chapter === selectedAyah.chapter && a.verse === selectedAyah.verse);
    if (idx === -1) return;
    const nextIdx = idx + delta;
    if (nextIdx >= 0 && nextIdx < ayahs.length) {
      stopTafsirSpeech();
      setSelectedAyah(ayahs[nextIdx]);
    }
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

    ctx.fillStyle = '#FAF3E3';
    ctx.fillRect(0, 0, 1080, 1080);

    ctx.strokeStyle = '#0D4A2E';
    ctx.lineWidth = 10;
    ctx.strokeRect(48, 48, 984, 984);
    ctx.strokeStyle = '#B08420';
    ctx.lineWidth = 3;
    ctx.strokeRect(68, 68, 944, 944);

    ctx.direction = 'rtl';
    ctx.textAlign = 'center';
    ctx.fillStyle = '#0D4A2E';
    ctx.font = 'bold 46px Cairo, sans-serif';
    ctx.fillText(`سورة ${SURAH_NAMES[ayah.chapter] || ''}`, 540, 170);

    ctx.fillStyle = '#282012';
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

    ctx.fillStyle = '#A47616';
    ctx.font = 'bold 30px Cairo, sans-serif';
    ctx.fillText(`الآية ${toArabicDigits(ayah.verse)} · الصفحة ${toArabicDigits(pageNo)}`, 540, 910);

    ctx.fillStyle = '#6B5B41';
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

  const pageSurahs = Array.from(new Set(ayahs.map((a) => a.chapter)));
  const selectedIdx = selectedAyah
    ? ayahs.findIndex((a) => a.chapter === selectedAyah.chapter && a.verse === selectedAyah.verse)
    : -1;

  return (
    <section id="reader" className="py-14 border-t border-[var(--hairline)]">
      <div className="mx-auto max-w-6xl px-5">
        <div className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
          <div>
            <p className="text-xs font-semibold text-[var(--accent-gold)]">٠١. تصفّح المصحف الشريف</p>
            <h2 className="mt-1 text-2xl font-bold text-[var(--ink)] sm:text-3xl">
              اقرأ وتدبّر واستمع للصفحة كاملة أو لنطاق آيات
            </h2>
            <p className="mt-1.5 text-sm text-[var(--ink-muted)]">
              انقر على أي آية ليظهر التفسير الميسر فوراً في بطاقة أنيقة مع زر للاستماع للتفسير صوتياً أو تلاوة الآية أو حفظها كصورة.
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
              className={`whitespace-nowrap rounded-lg px-3.5 py-1.5 text-xs font-semibold transition-colors ${
                pageNo === s.startPage
                  ? 'bg-[var(--accent)] text-white'
                  : 'bg-[var(--surface-subtle)] text-[var(--ink)] hover:bg-[var(--accent-soft)]'
              }`}
            >
              {s.nameAr}
            </button>
          ))}
        </div>

        {/* Reader Canvas with double hairline brass frame */}
        <div className="mt-4 overflow-hidden rounded-2xl border border-[var(--accent-gold)]/45 bg-[var(--surface)] shadow-sm">
          {/* Reader Toolbar */}
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[var(--hairline)] bg-[var(--surface-subtle)] px-4 py-3 sm:px-6">
            <div className="flex items-center gap-2 text-sm">
              <BookOpen className="h-4 w-4 text-[var(--accent)]" />
              <span className="font-quran text-lg font-bold text-[var(--ink)]">سورة {currentSurahName}</span>
              <span className="text-[var(--ink-muted)]">·</span>
              <span className="tabular-nums text-[var(--ink-muted)]">صفحة {toArabicDigits(pageNo)} من ٦٠٤</span>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={handleSaveProgressClick}
                disabled={ayahs.length === 0}
                className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg border border-[var(--accent-gold)]/65 bg-[var(--surface)] px-3 py-1.5 text-xs font-bold text-[var(--accent)] transition-colors hover:bg-[var(--accent-soft)] disabled:opacity-40"
              >
                <BookmarkCheck className="h-3.5 w-3.5 text-[var(--accent-gold)]" />
                <span>حفظ التقدم في القرآن</span>
              </button>

              <button
                type="button"
                onClick={handlePlayFullPage}
                disabled={ayahs.length === 0}
                className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg bg-[var(--accent)] px-3 py-1.5 text-xs font-semibold text-white transition-colors hover:bg-[var(--accent-hover)] disabled:opacity-40"
              >
                {playingKey && queueRef.current.length > 1 ? (
                  <>
                    <Square className="h-3.5 w-3.5" />
                    <span>إيقاف التلاوة</span>
                  </>
                ) : (
                  <>
                    <Play className="h-3.5 w-3.5" />
                    <span>تشغيل الصفحة كاملة</span>
                  </>
                )}
              </button>

              <button
                type="button"
                onClick={openRangeDialog}
                disabled={ayahs.length === 0}
                className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg border border-[var(--accent-gold)]/50 bg-[var(--surface)] px-3 py-1.5 text-xs font-semibold text-[var(--ink)] transition-colors hover:bg-[var(--accent-soft)] disabled:opacity-40"
              >
                <ListMusic className="h-3.5 w-3.5 text-[var(--accent-gold)]" />
                <span>تحديد نطاق آيات</span>
              </button>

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
                <span className="tabular-nums text-[var(--ink-muted)]">{toArabicDigits(fontSize)}</span>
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

          {/* Progress saved banner */}
          {progressSavedToast && (
            <div className="flex items-center justify-between border-b border-[var(--hairline)] bg-[var(--accent-soft)] px-5 py-2 text-xs font-bold text-[var(--accent)]">
              <div className="flex items-center gap-2">
                <BookmarkCheck className="h-4 w-4 shrink-0 text-[var(--accent-gold)]" />
                <span>{progressSavedToast}</span>
              </div>
              <button
                type="button"
                onClick={() => setProgressSavedToast(null)}
                className="text-[var(--ink-muted)] hover:text-[var(--ink)]"
              >
                إغلاق
              </button>
            </div>
          )}

          {/* Active audio banner */}
          {playingKey && queueLabel && (
            <div className="border-b border-[var(--hairline)] bg-[var(--accent-soft)] px-5 py-2 text-xs text-[var(--accent)]">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 font-semibold">
                  {audioLoading ? (
                    <Loader2 className="h-4 w-4 shrink-0 animate-spin" />
                  ) : (
                    <Volume2 className="h-4 w-4 shrink-0" />
                  )}
                  <span>
                    {audioLoading ? 'جاري تحميل التلاوة وحفظها محلياً: ' : ''}
                    {queueLabel} · {(RECITERS.find((r) => r.id === reciterId) || RECITERS[0]).nameAr}
                    {!audioLoading && audioCached ? ' · محفوظ محلياً' : ''}
                  </span>
                </div>
                <button
                  type="button"
                  onClick={stopPlayback}
                  className="font-bold underline hover:opacity-80"
                >
                  إيقاف
                </button>
              </div>
              {audioLoading && (
                <div className="mt-1.5 h-1.5 w-full overflow-hidden rounded-full bg-[var(--surface)]">
                  <div className="h-full w-1/3 rounded-full bg-[var(--accent)] animate-indeterminate" />
                </div>
              )}
            </div>
          )}

          {/* Page Content */}
          <div className="p-3 sm:p-6">
            <div className="min-h-[300px] rounded-xl border border-[var(--accent)]/20 bg-[var(--surface)] px-5 py-8 sm:px-10 sm:py-10">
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
                            <div className="mx-auto max-w-md rounded-xl border border-[var(--accent-gold)]/55 bg-[var(--surface-subtle)] py-2.5 px-4">
                              <h3 className="font-quran text-2xl text-[var(--accent)]">
                                ۞ &nbsp; سورة {SURAH_NAMES[group.chapter] || ''} &nbsp; ۞
                              </h3>
                            </div>
                            {group.chapter !== 1 && group.chapter !== 9 && (
                              <p className="font-quran mt-4 text-xl text-[var(--ink)]">{BASMALAH}</p>
                            )}
                          </div>
                        )}

                        <p
                          className="font-quran text-justify leading-[2.3] text-[var(--ink)]"
                          style={{ fontSize: `${fontSize}px` }}
                        >
                          {group.items.map((ayah) => {
                            const key = `${ayah.chapter}:${ayah.verse}`;
                            const active =
                              playingKey === key ||
                              (selectedAyah?.chapter === ayah.chapter && selectedAyah?.verse === ayah.verse);
                            return (
                              <span
                                key={key}
                                role="button"
                                tabIndex={0}
                                onClick={() => openTafsirForAyah(ayah)}
                                onKeyDown={(e) => {
                                  if (e.key === 'Enter' || e.key === ' ') {
                                    e.preventDefault();
                                    openTafsirForAyah(ayah);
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

                  <p className="pt-4 text-center text-xs font-bold text-[var(--accent-gold)]">
                    ۞ &nbsp; {toArabicDigits(pageNo)} &nbsp; ۞
                  </p>
                </div>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* Instant Tafsir Card Modal with Voice Reader */}
      {showTafsirModal && selectedAyah && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4 backdrop-blur-[2px]"
          onClick={() => {
            stopTafsirSpeech();
            setShowTafsirModal(false);
          }}
        >
          <div
            className="w-full max-w-xl rounded-2xl border border-[var(--accent-gold)]/55 bg-[var(--surface)] p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="flex items-start justify-between gap-3">
              <div>
                <h3 className="text-lg font-bold text-[var(--accent)]">التفسير الميسر</h3>
                <p className="text-xs font-semibold text-[var(--accent-gold)]">
                  سورة {SURAH_NAMES[selectedAyah.chapter] || ''} · الآية {toArabicDigits(selectedAyah.verse)}
                </p>
              </div>
              <button
                type="button"
                onClick={() => {
                  stopTafsirSpeech();
                  setShowTafsirModal(false);
                }}
                aria-label="إغلاق"
                className="rounded-lg p-1.5 text-[var(--ink-muted)] hover:bg-[var(--surface-subtle)]"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            <div className="mt-4 rounded-xl border border-[var(--accent-gold)]/30 bg-[var(--surface-subtle)] p-4 text-center">
              <p className="font-quran text-xl leading-[2.1] text-[var(--ink)]">
                {selectedAyah.text} ﴿{toArabicDigits(selectedAyah.verse)}﴾
              </p>
            </div>

            <div className="mt-4 max-h-56 overflow-y-auto text-sm leading-8 text-[var(--ink)]">
              {selectedAyah.tafsir || 'التفسير الميسر غير متوفر مؤقتاً لهذه الآية.'}
            </div>

            <div className="mt-5 flex flex-wrap items-center gap-2 border-t border-[var(--hairline)] pt-4">
              <button
                type="button"
                onClick={() => handleReadTafsirAloud(selectedAyah)}
                disabled={!selectedAyah.tafsir}
                className={`inline-flex flex-1 items-center justify-center gap-2 whitespace-nowrap rounded-xl px-4 py-2.5 text-xs font-bold text-white transition-colors disabled:opacity-40 ${
                  isSpeakingTafsir ? 'bg-[var(--accent-gold)]' : 'bg-[var(--accent)] hover:bg-[var(--accent-hover)]'
                }`}
              >
                {isSpeakingTafsir ? <Square className="h-3.5 w-3.5" /> : <Volume2 className="h-4 w-4" />}
                <span>{isSpeakingTafsir ? 'إيقاف قراءة التفسير' : 'قراءة التفسير صوتياً'}</span>
              </button>

              <button
                type="button"
                onClick={() => handleTogglePlay(selectedAyah)}
                className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-xl border border-[var(--hairline)] bg-[var(--surface)] px-3.5 py-2.5 text-xs font-semibold text-[var(--ink)] hover:bg-[var(--accent-soft)]"
              >
                {playingKey === `${selectedAyah.chapter}:${selectedAyah.verse}` ? (
                  <Pause className="h-3.5 w-3.5 text-[var(--accent)]" />
                ) : (
                  <Play className="h-3.5 w-3.5 text-[var(--accent)]" />
                )}
                <span>الآية</span>
              </button>

              <button
                type="button"
                onClick={() => handleSaveKhatmah(selectedAyah)}
                title="حفظ فاصل الختمة"
                className="inline-flex items-center gap-1 rounded-xl border border-[var(--hairline)] px-3 py-2.5 text-xs font-semibold text-[var(--ink)] hover:bg-[var(--accent-soft)]"
              >
                <Bookmark className="h-3.5 w-3.5 text-[var(--accent)]" />
                <span>فاصل</span>
              </button>

              <button
                type="button"
                onClick={() => handleCopyAyah(selectedAyah)}
                title="نسخ"
                className="inline-flex items-center justify-center rounded-xl border border-[var(--hairline)] p-2.5 text-[var(--ink)] hover:bg-[var(--accent-soft)]"
              >
                {copiedKey === `${selectedAyah.chapter}:${selectedAyah.verse}` ? (
                  <Check className="h-3.5 w-3.5 text-[var(--accent)]" />
                ) : (
                  <Copy className="h-3.5 w-3.5" />
                )}
              </button>

              <button
                type="button"
                onClick={() => handleDownloadCard(selectedAyah)}
                title="تحميل بطاقة صورة"
                className="inline-flex items-center justify-center rounded-xl border border-[var(--hairline)] p-2.5 text-[var(--accent-gold)] hover:bg-[var(--accent-soft)]"
              >
                <Download className="h-3.5 w-3.5" />
              </button>
            </div>

            <div className="mt-3 flex items-center justify-between text-xs font-semibold">
              <button
                type="button"
                onClick={() => navigateTafsir(-1)}
                disabled={selectedIdx <= 0}
                className="inline-flex items-center gap-1 text-[var(--accent)] disabled:opacity-35"
              >
                <ChevronRight className="h-4 w-4" />
                <span>الآية السابقة</span>
              </button>
              <button
                type="button"
                onClick={() => navigateTafsir(1)}
                disabled={selectedIdx === -1 || selectedIdx >= ayahs.length - 1}
                className="inline-flex items-center gap-1 text-[var(--accent)] disabled:opacity-35"
              >
                <span>الآية التالية</span>
                <ChevronLeft className="h-4 w-4" />
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Custom Ayah Range Playback Modal */}
      {showRangeModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4 backdrop-blur-[2px]"
          onClick={() => setShowRangeModal(false)}
        >
          <div
            className="w-full max-w-md rounded-2xl border border-[var(--accent-gold)]/55 bg-[var(--surface)] p-6 shadow-2xl"
            onClick={(e) => e.stopPropagation()}
          >
            <h3 className="text-lg font-bold text-[var(--accent)]">تحديد نطاق التلاوة</h3>
            <p className="mt-1 text-xs text-[var(--ink-muted)]">
              اختر من أي آية إلى أي آية مع عدد التكرار للمساعدة على الحفظ والمراجعة.
            </p>

            {pageSurahs.length > 1 && (
              <div className="mt-4">
                <label className="text-xs font-semibold text-[var(--ink-muted)]">السورة</label>
                <select
                  value={rangeSurah}
                  onChange={(e) => setRangeSurah(Number(e.target.value))}
                  className="mt-1 w-full rounded-lg border border-[var(--hairline)] bg-[var(--surface-subtle)] px-3 py-2 text-sm text-[var(--ink)]"
                >
                  {pageSurahs.map((num) => (
                    <option key={num} value={num}>
                      سورة {SURAH_NAMES[num] || num}
                    </option>
                  ))}
                </select>
              </div>
            )}

            <div className="mt-4 grid grid-cols-2 gap-3">
              <div>
                <label className="text-xs font-semibold text-[var(--ink-muted)]">من الآية</label>
                <input
                  type="number"
                  min={1}
                  max={286}
                  value={rangeStart}
                  onChange={(e) => setRangeStart(Math.max(1, Number(e.target.value)))}
                  className="mt-1 w-full rounded-lg border border-[var(--hairline)] bg-[var(--surface-subtle)] px-3 py-2 text-sm font-bold text-[var(--ink)] tabular-nums"
                />
              </div>
              <div>
                <label className="text-xs font-semibold text-[var(--ink-muted)]">إلى الآية</label>
                <input
                  type="number"
                  min={rangeStart}
                  max={286}
                  value={rangeEnd}
                  onChange={(e) => setRangeEnd(Math.max(rangeStart, Number(e.target.value)))}
                  className="mt-1 w-full rounded-lg border border-[var(--hairline)] bg-[var(--surface-subtle)] px-3 py-2 text-sm font-bold text-[var(--ink)] tabular-nums"
                />
              </div>
            </div>

            <div className="mt-4">
              <p className="text-xs font-semibold text-[var(--ink-muted)]">تكرار كل آية</p>
              <div className="mt-2 grid grid-cols-5 gap-2">
                {[1, 3, 5, 7, 10].map((c) => (
                  <button
                    key={c}
                    type="button"
                    onClick={() => setRangeRepeat(c)}
                    className={`rounded-lg py-2 text-xs font-bold transition-colors ${
                      rangeRepeat === c
                        ? 'bg-[var(--accent)] text-white'
                        : 'bg-[var(--surface-subtle)] text-[var(--ink)]'
                    }`}
                  >
                    ×{toArabicDigits(c)}
                  </button>
                ))}
              </div>
            </div>

            <div className="mt-6 flex items-center justify-end gap-2">
              <button
                type="button"
                onClick={() => setShowRangeModal(false)}
                className="rounded-lg px-4 py-2 text-xs font-semibold text-[var(--ink-muted)] hover:bg-[var(--surface-subtle)]"
              >
                إلغاء
              </button>
              <button
                type="button"
                onClick={startRangePlayback}
                className="inline-flex items-center gap-1.5 rounded-lg bg-[var(--accent)] px-5 py-2 text-xs font-bold text-white hover:bg-[var(--accent-hover)]"
              >
                <Play className="h-3.5 w-3.5" />
                <span>بدء التلاوة</span>
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
