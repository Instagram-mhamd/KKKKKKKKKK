import { useEffect, useRef, useState } from 'react';
import {
  Bell,
  BookmarkPlus,
  CheckCircle2,
  Download,
  Headphones,
  History,
  Loader2,
  Pause,
  Play,
  RotateCcw,
  Square,
  Trash2,
  Trophy,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { ADHKAR_DATA, SURAH_NAMES, TASBEEH_PHRASES, toArabicDigits } from '../data/quranMeta';
import {
  ADHKAR_RECITERS,
  emitStatsUpdated,
  incrementTasbeehStat,
  loadUserStats,
  markAdhkarCompleted,
} from '../data/islamicData';
import {
  downloadAndCacheAudio,
  formatBytesAr,
  isAudioCachedLocally,
  listCachedAudioUrls,
  removeCachedAudio,
  type AudioDownloadProgress,
} from '../data/audioCache';
import { AudioDownloadBar } from './AudioDownloadBar';

interface KhatmahHistoryRecord {
  id: number;
  totalDays: number;
  completedDate: string;
}

interface TasbeehSessionRecord {
  id: number;
  phrase: string;
  count: number;
  note: string;
  savedAt: string;
}

const FINISHES = [
  {
    id: 'emerald',
    label: 'الزمردي الملكي',
    bodyTop: '#1A6B46',
    bodyBottom: '#0A3A24',
    edge: '#3FA171',
    bezelOuter: '#071B12',
    bezelInner: '#C59B38',
    lcdBg: '#BDD0BF',
    lcdText: '#112118',
    btnTop: '#E7C86E',
    btnBottom: '#A77A1D',
    btnText: '#1A1E1B',
    swatch: '#0F5132',
  },
  {
    id: 'ivory',
    label: 'العاجي الذهبي',
    bodyTop: '#FCF7EC',
    bodyBottom: '#E3D5BC',
    edge: '#C9A652',
    bezelOuter: '#2B261C',
    bezelInner: '#C29A3E',
    lcdBg: '#D5DCD3',
    lcdText: '#1D221B',
    btnTop: '#1F6E4A',
    btnBottom: '#0D4229',
    btnText: '#FFFFFF',
    swatch: '#E8DCC6',
  },
  {
    id: 'obsidian',
    label: 'الأسود الليلي',
    bodyTop: '#262D2A',
    bodyBottom: '#0E1210',
    edge: '#5A6862',
    bezelOuter: '#050606',
    bezelInner: '#9FB0A8',
    lcdBg: '#C8CFB9',
    lcdText: '#131914',
    btnTop: '#DDE3DF',
    btnBottom: '#8C9690',
    btnText: '#161A18',
    swatch: '#1B211E',
  },
] as const;

const SURAH_STARTS: [number, number][] = [
  [1, 1], [2, 2], [3, 50], [4, 77], [5, 106], [6, 128], [7, 151], [8, 177], [9, 187],
  [10, 208], [11, 221], [12, 235], [13, 249], [14, 255], [15, 262], [16, 267], [17, 282],
  [18, 293], [19, 305], [20, 312], [21, 322], [22, 332], [23, 342], [24, 350], [25, 359],
  [26, 367], [27, 377], [28, 385], [29, 396], [30, 404], [31, 411], [32, 415], [33, 418],
  [34, 428], [35, 434], [36, 440], [37, 446], [38, 453], [39, 458], [40, 467], [41, 477],
  [42, 483], [43, 489], [44, 496], [45, 499], [46, 502], [47, 507], [48, 511], [49, 515],
  [50, 518], [51, 520], [52, 523], [53, 526], [54, 528], [55, 531], [56, 534], [57, 537],
  [58, 542], [59, 545], [60, 549], [61, 551], [62, 553], [63, 554], [64, 556], [65, 558],
  [66, 560], [67, 562], [68, 564], [69, 566], [70, 568], [71, 570], [72, 572], [73, 574],
  [74, 575], [75, 577], [76, 578], [77, 580], [78, 582], [79, 583], [80, 585], [81, 586],
  [82, 587], [84, 589], [85, 590], [86, 591], [88, 592], [89, 593], [90, 594], [91, 595],
  [93, 596], [95, 597], [97, 598], [99, 599], [101, 600], [103, 601], [106, 602], [109, 603],
  [112, 604],
];

function surahAtPage(page: number): string {
  let num = 1;
  for (const [surahNum, startPage] of SURAH_STARTS) {
    if (page >= startPage) num = surahNum;
    else break;
  }
  return SURAH_NAMES[num] || 'الفاتحة';
}

export function MuslimToolsSection() {
  const [activeTab, setActiveTab] = useState<'adhkar' | 'tasbeeh' | 'khatmah'>('adhkar');

  // Khatmah state persisted locally
  const [khatmahDays, setKhatmahDays] = useState<number>(() => {
    const saved = Number(localStorage.getItem('web_khatmah_days'));
    return saved >= 7 && saved <= 365 ? saved : 30;
  });
  const [currentPage, setCurrentPage] = useState<number>(() => {
    const saved = Number(localStorage.getItem('web_khatmah_page'));
    return saved >= 1 && saved <= 604 ? saved : 1;
  });
  const [reminderTime, setReminderTime] = useState<string>(() => {
    return localStorage.getItem('web_khatmah_time') || '20:00';
  });
  const [history, setHistory] = useState<KhatmahHistoryRecord[]>(() => {
    try {
      const raw = localStorage.getItem('web_khatmah_history');
      return raw ? JSON.parse(raw) : [];
    } catch {
      return [];
    }
  });
  const [khatmahMessage, setKhatmahMessage] = useState<string | null>(null);

  const dailyPages = Math.ceil(604 / Math.max(1, khatmahDays));
  const todayEndPage = Math.min(604, currentPage + dailyPages - 1);
  const progressPct = Math.round(((currentPage - 1) / 604) * 100);

  const updateDays = (nextDays: number) => {
    const clamped = Math.max(7, Math.min(365, nextDays));
    setKhatmahDays(clamped);
    localStorage.setItem('web_khatmah_days', String(clamped));
  };

  const updateReminder = (val: string) => {
    setReminderTime(val);
    localStorage.setItem('web_khatmah_time', val);
  };

  const completeTodayWird = () => {
    const nextStart = todayEndPage + 1;
    if (nextStart > 604) {
      const record: KhatmahHistoryRecord = {
        id: Date.now(),
        totalDays: khatmahDays,
        completedDate: new Date().toLocaleDateString('ar-EG'),
      };
      const updated = [record, ...history];
      setHistory(updated);
      localStorage.setItem('web_khatmah_history', JSON.stringify(updated));
      emitStatsUpdated();
      setCurrentPage(1);
      localStorage.setItem('web_khatmah_page', '1');
      setKhatmahMessage('تقبّل الله طاعتك! تم إتمام الختمة وحفظها في سجلك، وبدأت ختمة جديدة.');
    } else {
      setCurrentPage(nextStart);
      localStorage.setItem('web_khatmah_page', String(nextStart));
      setKhatmahMessage(`بارك الله فيك! وردك القادم يبدأ من صفحة ${toArabicDigits(nextStart)}.`);
    }
    setTimeout(() => setKhatmahMessage(null), 4000);
  };

  const removeHistoryItem = (id: number) => {
    const updated = history.filter((item) => item.id !== id);
    setHistory(updated);
    localStorage.setItem('web_khatmah_history', JSON.stringify(updated));
    emitStatsUpdated();
  };

  // Original Digital Tally Counter Tasbeeh
  const [phraseIdx, setPhraseIdx] = useState(0);
  const [finishIdx, setFinishIdx] = useState(0);
  const [isPressed, setIsPressed] = useState(false);
  const [soundEnabled, setSoundEnabled] = useState<boolean>(() => {
    const saved = localStorage.getItem('web_tasbeeh_sound');
    return saved === null ? true : saved === 'true';
  });
  const [tasbeehMap, setTasbeehMap] = useState<Record<string, number>>(() => {
    try {
      const raw = localStorage.getItem('web_tasbeeh_counts');
      return raw ? JSON.parse(raw) : {};
    } catch {
      return {};
    }
  });
  const [sessions, setSessions] = useState<TasbeehSessionRecord[]>(() => {
    try {
      const raw = localStorage.getItem('web_tasbeeh_sessions');
      return raw ? JSON.parse(raw) : [];
    } catch {
      return [];
    }
  });
  const [showSaveSession, setShowSaveSession] = useState(false);
  const [sessionNote, setSessionNote] = useState('');
  const [resetOnSave, setResetOnSave] = useState(false);
  const audioCtxRef = useRef<AudioContext | null>(null);

  // Adhkar state & real famous reciters MP3 audio player
  const [adhkarCat, setAdhkarCat] = useState<'morning' | 'evening' | 'prayer'>('morning');
  const [adhkarCounts, setAdhkarCounts] = useState<Record<string, number>>({});
  const [adhkarReciterId, setAdhkarReciterId] = useState<string>(
    () => localStorage.getItem('quran_adhkar_reciter') || ADHKAR_RECITERS[0].id
  );
  const [adhkarPlaying, setAdhkarPlaying] = useState(false);
  const [adhkarLoading, setAdhkarLoading] = useState(false);
  const [adhkarError, setAdhkarError] = useState<string | null>(null);
  const [adhkarProgress, setAdhkarProgress] = useState(0);
  const [adhkarDuration, setAdhkarDuration] = useState(0);
  const [adhkarDlProgress, setAdhkarDlProgress] = useState<AudioDownloadProgress>({
    status: 'idle',
    loadedBytes: 0,
    totalBytes: 0,
    percent: 0,
  });
  const [cachedAdhkarSizes, setCachedAdhkarSizes] = useState<Record<string, number>>({});
  const [currentAdhkarUrlKey, setCurrentAdhkarUrlKey] = useState<string>('');
  const [morningDone, setMorningDone] = useState<boolean>(() => loadUserStats().morningAdhkarToday);
  const [eveningDone, setEveningDone] = useState<boolean>(() => loadUserStats().eveningAdhkarToday);
  const adhkarAudioRef = useRef<HTMLAudioElement | null>(null);
  const adhkarAbortRef = useRef<AbortController | null>(null);

  const selectedAdhkarReciter =
    ADHKAR_RECITERS.find((r) => r.id === adhkarReciterId) || ADHKAR_RECITERS[0];

  const activeAdhkarUrl =
    adhkarCat === 'evening' ? selectedAdhkarReciter.eveningUrl : selectedAdhkarReciter.morningUrl;
  const activeAdhkarCachedSize = cachedAdhkarSizes[activeAdhkarUrl];
  const isActiveAdhkarCached = activeAdhkarCachedSize !== undefined;

  const refreshAdhkarCache = async () => {
    const meta = listCachedAudioUrls();
    const map: Record<string, number> = {};
    const urls = Array.from(
      new Set(ADHKAR_RECITERS.flatMap((r) => [r.morningUrl, r.eveningUrl]))
    );
    await Promise.all(
      urls.map(async (u) => {
        if (await isAudioCachedLocally(u)) {
          map[u] = meta[u]?.sizeBytes || 0;
        }
      })
    );
    setCachedAdhkarSizes(map);
  };

  useEffect(() => {
    refreshAdhkarCache();
    const onCache = () => refreshAdhkarCache();
    window.addEventListener('quran-audio-cache-updated', onCache);
    return () => {
      window.removeEventListener('quran-audio-cache-updated', onCache);
      adhkarAudioRef.current?.pause();
      adhkarAbortRef.current?.abort();
    };
  }, []);

  const formatAudioTime = (sec: number) => {
    if (!Number.isFinite(sec) || sec <= 0) return '0:00';
    const m = Math.floor(sec / 60);
    const s = Math.floor(sec % 60);
    return `${m}:${String(s).padStart(2, '0')}`;
  };

  const cancelAdhkarDownload = () => {
    adhkarAbortRef.current?.abort();
    adhkarAbortRef.current = null;
    setAdhkarLoading(false);
    setAdhkarDlProgress({ status: 'idle', loadedBytes: 0, totalBytes: 0, percent: 0 });
  };

  const stopAdhkarAudio = () => {
    cancelAdhkarDownload();
    if (adhkarAudioRef.current) {
      adhkarAudioRef.current.pause();
      adhkarAudioRef.current.currentTime = 0;
    }
    setAdhkarPlaying(false);
    setAdhkarLoading(false);
    setAdhkarProgress(0);
    setCurrentAdhkarUrlKey('');
  };

  const ensureAdhkarAudio = () => {
    if (!adhkarAudioRef.current) {
      const audio = new Audio();
      audio.addEventListener('timeupdate', () => setAdhkarProgress(audio.currentTime));
      audio.addEventListener('loadedmetadata', () => setAdhkarDuration(audio.duration || 0));
      audio.addEventListener('playing', () => {
        setAdhkarPlaying(true);
        setAdhkarLoading(false);
        setAdhkarError(null);
      });
      audio.addEventListener('pause', () => setAdhkarPlaying(false));
      audio.addEventListener('ended', () => {
        setAdhkarPlaying(false);
        setAdhkarProgress(0);
      });
      audio.addEventListener('error', () => {
        setAdhkarPlaying(false);
        setAdhkarLoading(false);
        setAdhkarError('تعذر تشغيل الملف الصوتي حالياً. جرّب شيخاً آخر أو تحقق من الاتصال.');
      });
      adhkarAudioRef.current = audio;
    }
    return adhkarAudioRef.current;
  };

  const downloadAdhkarOnly = async () => {
    if (adhkarAbortRef.current) return;
    const targetUrl = activeAdhkarUrl;
    const label = `${adhkarCat === 'evening' ? 'أذكار المساء' : 'أذكار الصباح'} (${selectedAdhkarReciter.nameAr})`;
    const ctrl = new AbortController();
    adhkarAbortRef.current = ctrl;
    setAdhkarError(null);
    try {
      const res = await downloadAndCacheAudio(targetUrl, {
        label,
        signal: ctrl.signal,
        onProgress: (p) => setAdhkarDlProgress(p),
      });
      adhkarAbortRef.current = null;
      if (res.cachedLocally) {
        setCachedAdhkarSizes((prev) => ({ ...prev, [targetUrl]: res.sizeBytes }));
      } else if (res.usedFallbackStream) {
        setAdhkarDlProgress({
          status: 'error',
          loadedBytes: 0,
          totalBytes: 0,
          percent: 0,
          errorMessage: 'الخادم لا يدعم الحفظ المباشر، يمكنك الضغط على «استماع الآن» للبث المباشر.',
        });
      }
    } catch {
      adhkarAbortRef.current = null;
    }
  };

  const deleteCachedAdhkar = async () => {
    if (currentAdhkarUrlKey === activeAdhkarUrl) {
      stopAdhkarAudio();
    }
    await removeCachedAudio(activeAdhkarUrl);
    setCachedAdhkarSizes((prev) => {
      const next = { ...prev };
      delete next[activeAdhkarUrl];
      return next;
    });
    setAdhkarDlProgress({ status: 'idle', loadedBytes: 0, totalBytes: 0, percent: 0 });
  };

  const playOrToggleAdhkarAudio = async () => {
    const targetUrl = activeAdhkarUrl;
    const audio = ensureAdhkarAudio();

    if (currentAdhkarUrlKey === targetUrl && !audio.paused) {
      audio.pause();
      return;
    }
    if (currentAdhkarUrlKey === targetUrl && audio.src) {
      setAdhkarError(null);
      audio.play().catch(() => {
        setAdhkarError('تعذر بدء التشغيل الصوتي حالياً.');
      });
      return;
    }

    if (adhkarLoading) {
      cancelAdhkarDownload();
      return;
    }

    setAdhkarError(null);
    setAdhkarLoading(true);
    setAdhkarProgress(0);
    setAdhkarDuration(0);

    const ctrl = new AbortController();
    adhkarAbortRef.current = ctrl;
    const label = `${adhkarCat === 'evening' ? 'أذكار المساء' : 'أذكار الصباح'} (${selectedAdhkarReciter.nameAr})`;

    try {
      const res = await downloadAndCacheAudio(targetUrl, {
        label,
        signal: ctrl.signal,
        onProgress: (p) => setAdhkarDlProgress(p),
      });
      adhkarAbortRef.current = null;
      if (res.cachedLocally) {
        setCachedAdhkarSizes((prev) => ({ ...prev, [targetUrl]: res.sizeBytes }));
      }
      audio.src = res.playableUrl;
      setCurrentAdhkarUrlKey(targetUrl);
      await audio.play();
      if (res.usedFallbackStream) {
        setAdhkarDlProgress({ status: 'idle', loadedBytes: 0, totalBytes: 0, percent: 0 });
      }
    } catch (err) {
      adhkarAbortRef.current = null;
      setAdhkarLoading(false);
      if (!(err instanceof DOMException && err.name === 'AbortError')) {
        setAdhkarError('تعذر بدء التشغيل الصوتي حالياً.');
      }
    }
  };

  const handleSelectAdhkarReciter = (id: string) => {
    setAdhkarReciterId(id);
    localStorage.setItem('quran_adhkar_reciter', id);
    stopAdhkarAudio();
    setAdhkarError(null);
    setAdhkarDlProgress({ status: 'idle', loadedBytes: 0, totalBytes: 0, percent: 0 });
  };

  const handleMarkAdhkarDone = (isMorning: boolean) => {
    markAdhkarCompleted(isMorning);
    if (isMorning) setMorningDone(true);
    else setEveningDone(true);
  };

  const finish = FINISHES[finishIdx];
  const currentPhrase = TASBEEH_PHRASES[phraseIdx];
  const currentTasbeehCount = tasbeehMap[currentPhrase] || 0;

  const playClickSound = () => {
    if (!soundEnabled || typeof window === 'undefined') return;
    try {
      const Ctx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      if (!Ctx) return;
      if (!audioCtxRef.current) audioCtxRef.current = new Ctx();
      const ctx = audioCtxRef.current;
      if (ctx.state === 'suspended') ctx.resume().catch(() => {});
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'triangle';
      osc.frequency.setValueAtTime(1050, ctx.currentTime);
      osc.frequency.exponentialRampToValueAtTime(420, ctx.currentTime + 0.032);
      gain.gain.setValueAtTime(0.08, ctx.currentTime);
      gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.036);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start();
      osc.stop(ctx.currentTime + 0.038);
    } catch {
      // ignore audio errors
    }
  };

  const toggleSound = () => {
    const next = !soundEnabled;
    setSoundEnabled(next);
    localStorage.setItem('web_tasbeeh_sound', String(next));
  };

  const incrementTasbeeh = () => {
    if (navigator.vibrate) navigator.vibrate(18);
    playClickSound();
    setIsPressed(true);
    setTimeout(() => setIsPressed(false), 110);
    const next = { ...tasbeehMap, [currentPhrase]: currentTasbeehCount + 1 };
    setTasbeehMap(next);
    localStorage.setItem('web_tasbeeh_counts', JSON.stringify(next));
    incrementTasbeehStat(1);
  };

  const resetTasbeeh = () => {
    if (navigator.vibrate) navigator.vibrate(30);
    const next = { ...tasbeehMap, [currentPhrase]: 0 };
    setTasbeehMap(next);
    localStorage.setItem('web_tasbeeh_counts', JSON.stringify(next));
  };

  const handleSaveSession = () => {
    if (currentTasbeehCount <= 0) return;
    const rec: TasbeehSessionRecord = {
      id: Date.now(),
      phrase: currentPhrase,
      count: currentTasbeehCount,
      note: sessionNote.trim(),
      savedAt: new Date().toLocaleString('ar-EG', { dateStyle: 'short', timeStyle: 'short' }),
    };
    const nextSessions = [rec, ...sessions];
    setSessions(nextSessions);
    localStorage.setItem('web_tasbeeh_sessions', JSON.stringify(nextSessions));
    if (resetOnSave) {
      resetTasbeeh();
    }
    setSessionNote('');
    setResetOnSave(false);
    setShowSaveSession(false);
  };

  const restoreSession = (s: TasbeehSessionRecord) => {
    const idx = TASBEEH_PHRASES.indexOf(s.phrase);
    if (idx !== -1) setPhraseIdx(idx);
    const next = { ...tasbeehMap, [s.phrase]: s.count };
    setTasbeehMap(next);
    localStorage.setItem('web_tasbeeh_counts', JSON.stringify(next));
  };

  const deleteSession = (id: number) => {
    const next = sessions.filter((s) => s.id !== id);
    setSessions(next);
    localStorage.setItem('web_tasbeeh_sessions', JSON.stringify(next));
  };

  const filteredAdhkar = ADHKAR_DATA.filter((item) => item.category === adhkarCat);

  return (
    <section id="tools" className="border-t border-[var(--hairline)] py-14">
      <div className="mx-auto max-w-6xl px-5">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-xs font-semibold text-[var(--accent-gold)]">الأذكار والعبادات اليومية</p>
            <h2 className="mt-1 text-2xl font-bold text-[var(--ink)] sm:text-3xl">
              الأذكار الصوتية والمسبحة الرقمية ومتابعة الختمة
            </h2>
          </div>

          <div className="inline-flex rounded-xl bg-[var(--surface-subtle)] p-1 self-start">
            {[
              { id: 'adhkar', label: 'الأذكار الصوتية' },
              { id: 'tasbeeh', label: 'المسبحة الرقمية' },
              { id: 'khatmah', label: 'متتبع الختمة' },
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
          {/* === KHATMAH TAB === */}
          {activeTab === 'khatmah' && (
            <div className="space-y-7">
              <div className="grid gap-8 lg:grid-cols-2">
                {/* Today's Daily Wird Card */}
                <div className="rounded-2xl border border-[var(--accent-gold)]/45 bg-[var(--surface-subtle)] p-6">
                  <div className="flex items-center justify-between">
                    <h3 className="text-lg font-bold text-[var(--accent)]">ورد اليوم</h3>
                    <span className="text-xs font-bold text-[var(--accent-gold)] tabular-nums">
                      {toArabicDigits(progressPct)}٪ مكتمل
                    </span>
                  </div>

                  <div className="mt-3 h-2.5 w-full overflow-hidden rounded-full bg-[var(--surface)]">
                    <div
                      className="h-full rounded-full bg-[var(--accent)] transition-all duration-300"
                      style={{ width: `${progressPct}%` }}
                    />
                  </div>

                  <div className="mt-5 grid grid-cols-2 divide-x divide-x-reverse divide-[var(--hairline)] rounded-xl border border-[var(--hairline)] bg-[var(--surface)] p-4">
                    <div className="pl-3">
                      <p className="text-xs text-[var(--ink-muted)]">تبدأ من</p>
                      <p className="mt-1 text-xl font-bold text-[var(--accent)] tabular-nums">
                        صفحة {toArabicDigits(currentPage)}
                      </p>
                      <p className="text-xs font-semibold text-[var(--ink)]">سورة {surahAtPage(currentPage)}</p>
                    </div>
                    <div className="pr-4">
                      <p className="text-xs text-[var(--ink-muted)]">إلى</p>
                      <p className="mt-1 text-xl font-bold text-[var(--accent-gold)] tabular-nums">
                        صفحة {toArabicDigits(todayEndPage)}
                      </p>
                      <p className="text-xs font-semibold text-[var(--ink)]">سورة {surahAtPage(todayEndPage)}</p>
                    </div>
                  </div>

                  <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
                    <p className="text-xs text-[var(--ink-muted)]">
                      المتبقي لإتمام الختمة: {toArabicDigits(605 - currentPage)} صفحة
                    </p>
                    <button
                      type="button"
                      onClick={completeTodayWird}
                      className="inline-flex items-center gap-2 rounded-xl bg-[var(--accent)] px-5 py-2.5 text-xs font-bold text-white transition-colors hover:bg-[var(--accent-hover)]"
                    >
                      <CheckCircle2 className="h-4 w-4" />
                      <span>تم إتمام ورد اليوم</span>
                    </button>
                  </div>

                  {khatmahMessage && (
                    <p className="mt-3 text-xs font-semibold text-[var(--accent)]">{khatmahMessage}</p>
                  )}
                </div>

                {/* Customize duration & reminder time */}
                <div className="flex flex-col justify-between gap-5">
                  <div>
                    <h3 className="text-base font-bold text-[var(--ink)]">تخصيص مدة الختمة</h3>
                    <div className="mt-3 grid grid-cols-4 gap-2">
                      {[15, 30, 60, 90].map((d) => (
                        <button
                          key={d}
                          type="button"
                          onClick={() => updateDays(d)}
                          className={`rounded-lg py-2 text-xs font-bold transition-colors ${
                            khatmahDays === d
                              ? 'bg-[var(--accent)] text-white'
                              : 'bg-[var(--surface-subtle)] text-[var(--ink)] hover:bg-[var(--accent-soft)]'
                          }`}
                        >
                          {toArabicDigits(d)} يوم
                        </button>
                      ))}
                    </div>

                    <div className="mt-5">
                      <div className="mb-2 flex items-center justify-between text-sm font-semibold">
                        <span>المدة المختارة: {toArabicDigits(khatmahDays)} يوماً</span>
                        <span className="tabular-nums text-[var(--accent)]">
                          {toArabicDigits(dailyPages)} صفحة يومياً
                        </span>
                      </div>
                      <input
                        type="range"
                        min={7}
                        max={365}
                        value={khatmahDays}
                        onChange={(e) => updateDays(Number(e.target.value))}
                        className="w-full accent-[var(--accent)]"
                      />
                    </div>
                  </div>

                  <div className="flex items-center justify-between rounded-xl border border-[var(--hairline)] bg-[var(--surface-subtle)] px-4 py-3">
                    <div className="flex items-center gap-2.5 text-sm font-semibold text-[var(--ink)]">
                      <Bell className="h-4 w-4 text-[var(--accent-gold)]" />
                      <span>موعد التذكير اليومي</span>
                    </div>
                    <input
                      type="time"
                      value={reminderTime}
                      onChange={(e) => updateReminder(e.target.value)}
                      className="rounded-lg border border-[var(--hairline)] bg-[var(--surface)] px-3 py-1.5 text-xs font-bold text-[var(--ink)] tabular-nums"
                    />
                  </div>
                </div>
              </div>

              {/* Completed Khatmah History */}
              <div className="border-t border-[var(--hairline)] pt-6">
                <div className="flex items-center gap-2">
                  <Trophy className="h-4 w-4 text-[var(--accent-gold)]" />
                  <h3 className="text-base font-bold text-[var(--ink)]">
                    سجل الختمات المكتملة ({toArabicDigits(history.length)})
                  </h3>
                </div>
                {history.length === 0 ? (
                  <p className="mt-2 text-xs text-[var(--ink-muted)]">
                    عند إتمام كل ختمة تُحفظ هنا تلقائياً لتبقى شاهدة على إنجازك المبارك.
                  </p>
                ) : (
                  <div className="mt-3 grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
                    {history.map((item) => (
                      <div
                        key={item.id}
                        className="flex items-center justify-between rounded-xl border border-[var(--accent-gold)]/35 bg-[var(--surface-subtle)] px-4 py-3"
                      >
                        <div>
                          <p className="text-sm font-bold text-[var(--accent)]">ختمة كاملة مباركة</p>
                          <p className="text-xs text-[var(--ink-muted)]">
                            {item.completedDate} · خطة {toArabicDigits(item.totalDays)} يوماً
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={() => removeHistoryItem(item.id)}
                          aria-label="حذف"
                          className="rounded-lg p-1.5 text-[var(--ink-muted)] hover:bg-[var(--surface)]"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}

          {/* === ORIGINAL DIGITAL TALLY COUNTER TASBEEH TAB === */}
          {activeTab === 'tasbeeh' && (
            <div className="flex flex-col items-center py-2 text-center">
              <p className="font-quran text-2xl text-[var(--accent)] sm:text-3xl">{currentPhrase}</p>

              {/* Color Finish Switcher + Sound / Mute Toggle */}
              <div className="mt-3 flex flex-wrap items-center justify-center gap-4">
                <div className="flex items-center gap-2.5">
                  {FINISHES.map((f, idx) => (
                    <button
                      key={f.id}
                      type="button"
                      onClick={() => setFinishIdx(idx)}
                      aria-label={f.label}
                      className={`rounded-full transition-transform ${
                        idx === finishIdx
                          ? 'h-7 w-7 scale-110 ring-2 ring-[var(--accent-gold)] ring-offset-2 ring-offset-[var(--surface)]'
                          : 'h-5 w-5 opacity-80 hover:opacity-100'
                      }`}
                      style={{ backgroundColor: f.swatch }}
                    />
                  ))}
                  <span className="text-xs text-[var(--ink-muted)]">{finish.label}</span>
                </div>

                <button
                  type="button"
                  onClick={toggleSound}
                  className={`inline-flex items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-bold transition-colors ${
                    soundEnabled
                      ? 'border-[var(--accent)]/40 bg-[var(--accent-soft)] text-[var(--accent)]'
                      : 'border-[var(--hairline)] bg-[var(--surface-subtle)] text-[var(--ink-muted)]'
                  }`}
                >
                  {soundEnabled ? <Volume2 className="h-3.5 w-3.5" /> : <VolumeX className="h-3.5 w-3.5" />}
                  <span>{soundEnabled ? 'بصوت' : 'مكتوم'}</span>
                </button>
              </div>

              {/* Ergonomic Contoured Digital Tally Counter */}
              <div className="relative mt-5 h-[310px] w-[240px] select-none">
                <svg
                  viewBox="0 0 240 310"
                  className="h-full w-full drop-shadow-xl"
                  aria-hidden="true"
                >
                  <defs>
                    <linearGradient id={`bodyGrad-${finish.id}`} x1="0%" y1="0%" x2="0%" y2="100%">
                      <stop offset="0%" stopColor={finish.bodyTop} />
                      <stop offset="100%" stopColor={finish.bodyBottom} />
                    </linearGradient>
                    <linearGradient id={`btnGrad-${finish.id}`} x1="0%" y1="0%" x2="0%" y2="100%">
                      <stop offset="0%" stopColor={finish.btnTop} />
                      <stop offset="100%" stopColor={finish.btnBottom} />
                    </linearGradient>
                    <linearGradient id={`bezelGrad-${finish.id}`} x1="0%" y1="0%" x2="0%" y2="100%">
                      <stop offset="0%" stopColor={finish.bezelOuter} />
                      <stop offset="100%" stopColor={finish.bezelInner} />
                    </linearGradient>
                  </defs>

                  {/* Contoured ergonomic shell */}
                  <path
                    d="M120 10 C200 10, 230 42, 222 104 C215 148, 202 172, 205 224 C208 276, 168 300, 120 300 C72 300, 32 276, 35 224 C38 172, 25 148, 18 104 C10 42, 40 10, 120 10 Z"
                    fill={`url(#bodyGrad-${finish.id})`}
                    stroke={finish.edge}
                    strokeWidth="2.5"
                  />

                  {/* Small subtle diamond ornament */}
                  <path
                    d="M120 20 L127 25 L120 30 L113 25 Z"
                    fill={finish.bezelInner}
                    opacity="0.85"
                  />

                  {/* Dark recessed LCD bezel */}
                  <rect
                    x="36"
                    y="40"
                    width="168"
                    height="90"
                    rx="28"
                    fill={finish.bezelOuter}
                    stroke={finish.bezelInner}
                    strokeWidth="2"
                  />

                  {/* Recessed LCD panel */}
                  <rect
                    x="48"
                    y="55"
                    width="144"
                    height="60"
                    rx="10"
                    fill={finish.lcdBg}
                    stroke="rgba(0,0,0,0.22)"
                    strokeWidth="1.5"
                  />

                  {/*LCD Readout */}
                  <text
                    x="180"
                    y="98"
                    textAnchor="end"
                    fontFamily="ui-monospace, SFMono-Regular, Menlo, monospace"
                    fontWeight="700"
                    fontSize="38"
                    letterSpacing="2"
                    fill={finish.lcdText}
                  >
                    {String(currentTasbeehCount).padStart(5, '0')}
                  </text>
                </svg>

                {/* Small side tactile Reset Button */}
                <button
                  type="button"
                  onClick={resetTasbeeh}
                  title="تصفير العداد"
                  aria-label="تصفير العداد"
                  className="absolute right-[38px] top-[146px] flex h-9 w-9 items-center justify-center rounded-full border-2 shadow-md transition-transform active:scale-90"
                  style={{
                    borderColor: finish.bezelInner,
                    background: 'linear-gradient(180deg, #f3f4f6 0%, #9ca3af 100%)',
                  }}
                >
                  <RotateCcw className="h-3.5 w-3.5 text-neutral-800" />
                </button>

                {/* Large Convex Main Press Button */}
                <button
                  type="button"
                  onClick={incrementTasbeeh}
                  aria-label="اضغط للتسبيح"
                  className="absolute bottom-[30px] left-1/2 flex h-[112px] w-[112px] -translate-x-1/2 items-center justify-center rounded-full p-[6px] shadow-lg transition-transform"
                  style={{
                    background: `linear-gradient(180deg, ${finish.bezelOuter} 0%, ${finish.bezelInner} 100%)`,
                  }}
                >
                  <span
                    className={`flex h-full w-full items-center justify-center rounded-full border border-white/40 text-base font-bold transition-transform duration-100 ${
                      isPressed ? 'scale-90' : 'scale-100'
                    }`}
                    style={{
                      background: `linear-gradient(180deg, ${finish.btnTop} 0%, ${finish.btnBottom} 100%)`,
                      color: finish.btnText,
                    }}
                  >
                    تسبيح
                  </span>
                </button>
              </div>

              <p className="mt-3 text-xs text-[var(--ink-muted)]">
                اضغط على الزر الكبير للتسبيح أو الزر الصغير للتصفير
              </p>

              <div className="mt-5 flex flex-wrap items-center justify-center gap-2.5">
                <button
                  type="button"
                  onClick={() => setShowSaveSession(true)}
                  disabled={currentTasbeehCount <= 0}
                  className="inline-flex items-center gap-1.5 rounded-lg bg-[var(--accent)] px-4 py-2 text-xs font-bold text-white transition-colors hover:bg-[var(--accent-hover)] disabled:opacity-40"
                >
                  <BookmarkPlus className="h-3.5 w-3.5" />
                  <span>حفظ الجلسة</span>
                </button>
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
                  className="rounded-lg bg-[var(--accent-gold)] px-4 py-2 text-xs font-bold text-white hover:opacity-90"
                >
                  الذكر التالي
                </button>
              </div>

              {/* Saved Tasbeeh Sessions */}
              <div className="mt-8 w-full max-w-2xl border-t border-[var(--hairline)] pt-5 text-right">
                <div className="flex items-center gap-2">
                  <History className="h-4 w-4 text-[var(--accent-gold)]" />
                  <h3 className="text-sm font-bold text-[var(--ink)]">
                    جلسات التسبيح المحفوظة ({toArabicDigits(sessions.length)})
                  </h3>
                </div>
                {sessions.length === 0 ? (
                  <p className="mt-2 text-xs text-[var(--ink-muted)]">
                    عند الوصول لرقم كبير يمكنك الضغط على «حفظ الجلسة» للاحتفاظ بالعدد والعودة إليه لاحقاً.
                  </p>
                ) : (
                  <div className="mt-3 grid gap-2.5 sm:grid-cols-2">
                    {sessions.map((s) => (
                      <div
                        key={s.id}
                        className="flex items-center justify-between gap-2 rounded-xl border border-[var(--accent-gold)]/35 bg-[var(--surface-subtle)] px-4 py-3"
                      >
                        <div>
                          <div className="flex items-center gap-2">
                            <span className="font-quran text-base font-bold text-[var(--accent)]">{s.phrase}</span>
                            <span className="font-mono text-sm font-bold text-[var(--accent-gold)]">{s.count}</span>
                          </div>
                          {s.note && <p className="text-xs text-[var(--ink)]">{s.note}</p>}
                          <p className="text-[11px] text-[var(--ink-muted)]">{s.savedAt}</p>
                        </div>
                        <div className="flex items-center gap-1">
                          <button
                            type="button"
                            onClick={() => restoreSession(s)}
                            title="استعادة العدد"
                            className="rounded-lg p-1.5 text-[var(--accent)] hover:bg-[var(--surface)]"
                          >
                            <RotateCcw className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            onClick={() => deleteSession(s.id)}
                            title="حذف الجلسة"
                            className="rounded-lg p-1.5 text-[var(--ink-muted)] hover:bg-[var(--surface)]"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Save Session Modal */}
              {showSaveSession && (
                <div
                  className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-4 backdrop-blur-[2px]"
                  onClick={() => setShowSaveSession(false)}
                >
                  <div
                    className="w-full max-w-md rounded-2xl border border-[var(--accent-gold)]/55 bg-[var(--surface)] p-6 text-right shadow-2xl"
                    onClick={(e) => e.stopPropagation()}
                  >
                    <h3 className="text-lg font-bold text-[var(--accent)]">حفظ جلسة التسبيح</h3>
                    <p className="mt-1 text-sm font-bold text-[var(--accent-gold)]">
                      {currentPhrase} · العدد: {currentTasbeehCount}
                    </p>
                    <div className="mt-4">
                      <label className="text-xs font-semibold text-[var(--ink-muted)]">
                        عنوان أو ملاحظة (اختياري)
                      </label>
                      <input
                        type="text"
                        value={sessionNote}
                        onChange={(e) => setSessionNote(e.target.value)}
                        placeholder="مثال: بعد صلاة الفجر"
                        className="mt-1 w-full rounded-lg border border-[var(--hairline)] bg-[var(--surface-subtle)] px-3 py-2 text-sm text-[var(--ink)]"
                      />
                    </div>
                    <label className="mt-3 flex cursor-pointer items-center gap-2 text-xs text-[var(--ink)]">
                      <input
                        type="checkbox"
                        checked={resetOnSave}
                        onChange={(e) => setResetOnSave(e.target.checked)}
                        className="accent-[var(--accent)]"
                      />
                      <span>تصفير العداد بعد الحفظ للبدء من جديد</span>
                    </label>
                    <div className="mt-5 flex items-center justify-end gap-2">
                      <button
                        type="button"
                        onClick={() => setShowSaveSession(false)}
                        className="rounded-lg px-4 py-2 text-xs font-semibold text-[var(--ink-muted)] hover:bg-[var(--surface-subtle)]"
                      >
                        إلغاء
                      </button>
                      <button
                        type="button"
                        onClick={handleSaveSession}
                        className="rounded-lg bg-[var(--accent)] px-5 py-2 text-xs font-bold text-white hover:bg-[var(--accent-hover)]"
                      >
                        حفظ الجلسة
                      </button>
                    </div>
                  </div>
                </div>
              )}
            </div>
          )}

          {/* === ADHKAR TAB WITH REAL FAMOUS RECITERS AUDIO === */}
          {activeTab === 'adhkar' && (
            <div className="space-y-6">
              {/* Real Famous Reciters MP3 Player */}
              {adhkarCat !== 'prayer' && (
                <div className="rounded-2xl border border-[var(--accent-gold)]/45 bg-[var(--surface-subtle)] p-5">
                  <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                    <div className="flex items-start gap-3">
                      <Headphones className="mt-0.5 h-5 w-5 shrink-0 text-[var(--accent-gold)]" />
                      <div>
                        <p className="text-sm font-bold text-[var(--ink)]">
                          سماع {adhkarCat === 'evening' ? 'أذكار المساء' : 'أذكار الصباح'} بصوت المشايخ
                        </p>
                        <p className="text-xs text-[var(--ink-muted)]">
                          {selectedAdhkarReciter.nameAr} · {selectedAdhkarReciter.subtitleAr}
                        </p>
                      </div>
                    </div>

                    <div className="flex flex-wrap items-center gap-2">
                      {!isActiveAdhkarCached ? (
                        <button
                          type="button"
                          onClick={downloadAdhkarOnly}
                          disabled={adhkarDlProgress.status === 'downloading'}
                          className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-xl border border-[var(--accent-gold)]/55 bg-[var(--surface)] px-3.5 py-2 text-xs font-bold text-[var(--ink)] transition-colors hover:bg-[var(--accent-soft)] disabled:opacity-55"
                        >
                          {adhkarDlProgress.status === 'downloading' ? (
                            <Loader2 className="h-3.5 w-3.5 animate-spin text-[var(--accent)]" />
                          ) : (
                            <Download className="h-3.5 w-3.5 text-[var(--accent-gold)]" />
                          )}
                          <span>تحميل وحفظ محلياً</span>
                        </button>
                      ) : (
                        <div className="flex items-center gap-1.5">
                          <span className="inline-flex items-center gap-1 rounded-lg bg-[var(--accent-soft)] px-2.5 py-1.5 text-[11px] font-bold text-[var(--accent)]">
                            <CheckCircle2 className="h-3.5 w-3.5" />
                            <span>
                              محفوظ {activeAdhkarCachedSize > 0 ? `(${formatBytesAr(activeAdhkarCachedSize)})` : 'محلياً'}
                            </span>
                          </span>
                          <button
                            type="button"
                            onClick={deleteCachedAdhkar}
                            title="حذف الملف المحفوظ"
                            aria-label="حذف الملف المحفوظ"
                            className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-[var(--hairline)] bg-[var(--surface)] text-[var(--ink-muted)] hover:text-[var(--ink)]"
                          >
                            <Trash2 className="h-3.5 w-3.5" />
                          </button>
                        </div>
                      )}

                      <button
                        type="button"
                        onClick={playOrToggleAdhkarAudio}
                        className="inline-flex items-center gap-2 whitespace-nowrap rounded-xl bg-[var(--accent)] px-4 py-2 text-xs font-bold text-white transition-colors hover:bg-[var(--accent-hover)]"
                      >
                        {adhkarLoading ? (
                          <Loader2 className="h-3.5 w-3.5 animate-spin" />
                        ) : adhkarPlaying ? (
                          <Pause className="h-3.5 w-3.5" />
                        ) : (
                          <Play className="h-3.5 w-3.5" />
                        )}
                        <span>
                          {adhkarLoading
                            ? 'جاري التحميل...'
                            : adhkarPlaying
                              ? 'إيقاف مؤقت'
                              : isActiveAdhkarCached
                                ? 'تشغيل فوري'
                                : 'استماع الآن'}
                        </span>
                      </button>

                      {(adhkarPlaying || adhkarProgress > 0) && (
                        <button
                          type="button"
                          onClick={stopAdhkarAudio}
                          aria-label="إيقاف"
                          className="inline-flex h-8 w-8 items-center justify-center rounded-xl border border-[var(--hairline)] bg-[var(--surface)] text-[var(--ink-muted)] hover:text-[var(--ink)]"
                        >
                          <Square className="h-3.5 w-3.5" />
                        </button>
                      )}
                    </div>
                  </div>

                  {/* Live Download & Caching Progress Bar */}
                  {adhkarDlProgress.status !== 'idle' && adhkarDlProgress.status !== 'cached' && (
                    <div className="mt-4">
                      <AudioDownloadBar
                        progress={adhkarDlProgress}
                        label={`${adhkarCat === 'evening' ? 'أذكار المساء' : 'أذكار الصباح'} — ${selectedAdhkarReciter.nameAr}`}
                        onCancel={cancelAdhkarDownload}
                      />
                    </div>
                  )}

                  {/* Reciter Picker */}
                  <div className="mt-4 flex flex-wrap gap-2">
                    {ADHKAR_RECITERS.map((r) => {
                      const reciterUrl = adhkarCat === 'evening' ? r.eveningUrl : r.morningUrl;
                      const isCached = cachedAdhkarSizes[reciterUrl] !== undefined;
                      return (
                        <button
                          key={r.id}
                          type="button"
                          onClick={() => handleSelectAdhkarReciter(r.id)}
                          className={`inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-semibold transition-colors ${
                            adhkarReciterId === r.id
                              ? 'bg-[var(--accent)] text-white'
                              : 'border border-[var(--hairline)] bg-[var(--surface)] text-[var(--ink)] hover:bg-[var(--accent-soft)]'
                          }`}
                        >
                          <span>{r.nameAr}</span>
                          {isCached && (
                            <CheckCircle2
                              className={`h-3.5 w-3.5 ${
                                adhkarReciterId === r.id ? 'text-white' : 'text-[var(--accent)]'
                              }`}
                            />
                          )}
                        </button>
                      );
                    })}
                  </div>

                  {/* Audio Scrubber */}
                  {(adhkarDuration > 0 || adhkarPlaying) && (
                    <div className="mt-4 flex items-center gap-3 text-xs font-mono tabular-nums text-[var(--ink-muted)]">
                      <span>{formatAudioTime(adhkarProgress)}</span>
                      <input
                        type="range"
                        min={0}
                        max={Math.max(1, adhkarDuration)}
                        value={adhkarProgress}
                        onChange={(e) => {
                          const val = Number(e.target.value);
                          if (adhkarAudioRef.current) adhkarAudioRef.current.currentTime = val;
                          setAdhkarProgress(val);
                        }}
                        className="flex-1 accent-[var(--accent)]"
                      />
                      <span>{formatAudioTime(adhkarDuration)}</span>
                    </div>
                  )}

                  {adhkarError && <p className="mt-3 text-xs text-[var(--accent-gold)]">{adhkarError}</p>}
                </div>
              )}

              {/* Category Switcher + Streak Completion Button */}
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex flex-wrap gap-2">
                  {[
                    { id: 'morning', label: 'أذكار الصباح' },
                    { id: 'evening', label: 'أذكار المساء' },
                    { id: 'prayer', label: 'أذكار ما بعد الصلاة' },
                  ].map((c) => (
                    <button
                      key={c.id}
                      type="button"
                      onClick={() => {
                        setAdhkarCat(c.id as 'morning' | 'evening' | 'prayer');
                        stopAdhkarAudio();
                      }}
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

                {(adhkarCat === 'morning' || adhkarCat === 'evening') && (
                  <button
                    type="button"
                    onClick={() => handleMarkAdhkarDone(adhkarCat === 'morning')}
                    disabled={adhkarCat === 'morning' ? morningDone : eveningDone}
                    className={`inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg px-3.5 py-1.5 text-xs font-bold transition-colors ${
                      (adhkarCat === 'morning' ? morningDone : eveningDone)
                        ? 'bg-[var(--accent-soft)] text-[var(--accent)]'
                        : 'border border-[var(--accent-gold)]/55 bg-[var(--surface)] text-[var(--ink)] hover:bg-[var(--accent-soft)]'
                    }`}
                  >
                    <CheckCircle2 className="h-3.5 w-3.5 text-[var(--accent)]" />
                    <span>
                      {adhkarCat === 'morning'
                        ? morningDone
                          ? 'تم إتمام أذكار الصباح اليوم'
                          : 'تسجيل إتمام أذكار الصباح'
                        : eveningDone
                          ? 'تم إتمام أذكار المساء اليوم'
                          : 'تسجيل إتمام أذكار المساء'}
                    </span>
                  </button>
                )}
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
                        <p className="font-quran text-lg leading-9 text-[var(--ink)]">{item.text}</p>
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
