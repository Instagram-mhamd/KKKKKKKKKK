import { useEffect, useMemo, useRef, useState } from 'react';
import {
  Bell,
  CalendarDays,
  CheckCircle2,
  Compass,
  Download,
  Loader2,
  LocateFixed,
  MapPin,
  Play,
  RefreshCw,
  Search,
  Square,
  Trash2,
  Volume2,
} from 'lucide-react';
import {
  ADHAN_VOICES,
  CITY_PRESETS,
  cardinalDirectionAr,
  distanceToKaabaKm,
  fetchPrayerTimings,
  formatTime12HourAr,
  getHijriParts,
  getNextPrayerInfo,
  getUpcomingHijriOccasions,
  loadOccasionPrefs,
  qiblaBearingDegrees,
  saveOccasionPrefs,
  type CityPreset,
  type GeocodedPlace,
  type OccasionAlertPrefs,
  type PrayerTimingsData,
} from '../data/islamicData';
import {
  downloadAndCacheAudio,
  formatBytesAr,
  isAudioCachedLocally,
  listCachedAudioUrls,
  removeCachedAudio,
  type AudioDownloadProgress,
} from '../data/audioCache';
import { toArabicDigits } from '../data/quranMeta';
import { ArabCityPickerModal } from './ArabCityPickerModal';
import { AudioDownloadBar } from './AudioDownloadBar';

const PRE_ADHAN_OPTIONS = [0, 5, 10, 15, 20, 30];

export function PrayerHubSection() {
  const [subTab, setSubTab] = useState<'timings' | 'qibla' | 'calendar'>('timings');

  const [cityPickerOpen, setCityPickerOpen] = useState(false);
  const [coords, setCoords] = useState<{ lat: number; lon: number; label: string; method: number }>(() => {
    const savedLat = Number(localStorage.getItem('quran_lat'));
    const savedLon = Number(localStorage.getItem('quran_lon'));
    const savedLabel = localStorage.getItem('quran_loc_label');
    const savedMethod = Number(localStorage.getItem('quran_method'));
    if (savedLat && savedLon && savedLabel) {
      return { lat: savedLat, lon: savedLon, label: savedLabel, method: savedMethod || 3 };
    }
    const def = CITY_PRESETS.find((c) => c.id === 'sy_damascus') || CITY_PRESETS[0];
    return { lat: def.lat, lon: def.lon, label: `${def.nameAr}، ${def.countryAr}`, method: def.method };
  });

  const [timings, setTimings] = useState<PrayerTimingsData | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [locating, setLocating] = useState(false);

  const [adhanEnabled, setAdhanEnabled] = useState<boolean>(() => {
    const raw = localStorage.getItem('quran_adhan_enabled');
    return raw === null ? true : raw === 'true';
  });
  const [preMinutes, setPreMinutes] = useState<number>(() => {
    const raw = Number(localStorage.getItem('quran_pre_adhan_min'));
    return PRE_ADHAN_OPTIONS.includes(raw) ? raw : 10;
  });
  const [voiceId, setVoiceId] = useState<string>(() => localStorage.getItem('quran_adhan_voice') || ADHAN_VOICES[0].id);

  // Audio playback, local caching & progress state per voice
  const [previewingId, setPreviewingId] = useState<string | null>(null);
  const [bufferingId, setBufferingId] = useState<string | null>(null);
  const [cachedSizes, setCachedSizes] = useState<Record<string, number>>({});
  const [progressByVoice, setProgressByVoice] = useState<Record<string, AudioDownloadProgress>>({});
  const [downloadingAll, setDownloadingAll] = useState(false);

  const audioRef = useRef<HTMLAudioElement | null>(null);
  const abortControllersRef = useRef<Record<string, AbortController>>({});

  const [deviceHeading, setDeviceHeading] = useState<number | null>(null);
  const [compassActive, setCompassActive] = useState(false);

  const [occasionPrefs, setOccasionPrefs] = useState<OccasionAlertPrefs>(() => loadOccasionPrefs());

  const refreshCacheStatus = async () => {
    const meta = listCachedAudioUrls();
    const map: Record<string, number> = {};
    await Promise.all(
      ADHAN_VOICES.map(async (v) => {
        const ok = await isAudioCachedLocally(v.url);
        if (ok) {
          map[v.id] = meta[v.url]?.sizeBytes || 0;
        }
      })
    );
    setCachedSizes(map);
  };

  useEffect(() => {
    refreshCacheStatus();
    const listener = () => {
      refreshCacheStatus();
    };
    window.addEventListener('quran-audio-cache-updated', listener);
    return () => {
      window.removeEventListener('quran-audio-cache-updated', listener);
    };
  }, []);

  const loadTimings = async (lat: number, lon: number, method: number) => {
    setLoading(true);
    setError(null);
    try {
      const data = await fetchPrayerTimings({ lat, lon, method });
      setTimings(data);
    } catch {
      setError('تعذر جلب مواقيت الصلاة حالياً. تحقق من الاتصال ثم أعد المحاولة.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadTimings(coords.lat, coords.lon, coords.method);
  }, [coords.lat, coords.lon, coords.method]);

  useEffect(() => {
    return () => {
      audioRef.current?.pause();
      Object.values(abortControllersRef.current).forEach((ctrl) => ctrl.abort());
    };
  }, []);

  const persistLocation = (cityId: string, lat: number, lon: number, label: string, method: number) => {
    localStorage.setItem('quran_city_id', cityId);
    localStorage.setItem('quran_lat', String(lat));
    localStorage.setItem('quran_lon', String(lon));
    localStorage.setItem('quran_loc_label', label);
    localStorage.setItem('quran_method', String(method));
    setCoords({ lat, lon, label, method });
  };

  const handleSelectPreset = (preset: CityPreset) => {
    const label = preset.regionAr && preset.regionAr !== preset.nameAr
      ? `${preset.nameAr} (${preset.regionAr})، ${preset.countryAr}`
      : `${preset.nameAr}، ${preset.countryAr}`;
    persistLocation(preset.id, preset.lat, preset.lon, label, preset.method);
  };

  const handleSelectCustomPlace = (place: GeocodedPlace) => {
    persistLocation('custom', place.lat, place.lon, place.label, place.method);
  };

  const handleUseGps = () => {
    if (!navigator.geolocation) {
      setError('تحديد الموقع غير مدعوم في هذا المتصفح، يمكنك البحث عن مدينتك أو قريتك.');
      return;
    }
    setLocating(true);
    setError(null);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const lat = Number(pos.coords.latitude.toFixed(4));
        const lon = Number(pos.coords.longitude.toFixed(4));
        persistLocation('gps', lat, lon, 'موقعك الحالي (GPS)', 3);
        setLocating(false);
      },
      () => {
        setLocating(false);
        setError('لم يتم منح إذن الموقع، يمكنك البحث عن مدينتك يدوياً من زر «تغيير المدينة».');
      },
      { enableHighAccuracy: false, timeout: 10000 }
    );
  };

  const ensureAudioElement = () => {
    if (!audioRef.current) {
      const audio = new Audio();
      audio.addEventListener('playing', () => {
        setBufferingId(null);
      });
      audio.addEventListener('waiting', () => {
        setBufferingId((curr) => curr);
      });
      audio.addEventListener('ended', () => {
        setPreviewingId(null);
        setBufferingId(null);
      });
      audio.addEventListener('error', () => {
        setPreviewingId(null);
        setBufferingId(null);
      });
      audioRef.current = audio;
    }
    return audioRef.current;
  };

  const cancelVoiceDownload = (id: string) => {
    abortControllersRef.current[id]?.abort();
    delete abortControllersRef.current[id];
    setProgressByVoice((prev) => {
      const next = { ...prev };
      delete next[id];
      return next;
    });
    if (bufferingId === id) setBufferingId(null);
  };

  const downloadVoiceOnly = async (id: string, url: string, nameAr: string) => {
    if (abortControllersRef.current[id]) return null;
    const controller = new AbortController();
    abortControllersRef.current[id] = controller;

    try {
      const res = await downloadAndCacheAudio(url, {
        label: nameAr,
        signal: controller.signal,
        onProgress: (p) => {
          setProgressByVoice((prev) => ({ ...prev, [id]: p }));
        },
      });
      delete abortControllersRef.current[id];
      if (res.cachedLocally) {
        setCachedSizes((prev) => ({ ...prev, [id]: res.sizeBytes }));
      }
      if (res.usedFallbackStream) {
        setProgressByVoice((prev) => ({
          ...prev,
          [id]: {
            status: 'error',
            loadedBytes: 0,
            totalBytes: 0,
            percent: 0,
            errorMessage: 'الخادم لا يسمح بالحفظ المباشر عبر المتصفح، لكن يمكنك الاستماع بالبث المباشر.',
          },
        }));
      }
      return res;
    } catch {
      delete abortControllersRef.current[id];
      return null;
    }
  };

  const toggleAdhanVoicePreview = async (id: string, url: string, nameAr: string) => {
    if (previewingId === id || bufferingId === id) {
      cancelVoiceDownload(id);
      audioRef.current?.pause();
      setPreviewingId(null);
      setBufferingId(null);
      return;
    }

    audioRef.current?.pause();
    setPreviewingId(null);
    setBufferingId(id);

    // Download/read from local cache with live progress bar before playing
    const controller = new AbortController();
    abortControllersRef.current[id] = controller;

    try {
      const res = await downloadAndCacheAudio(url, {
        label: nameAr,
        signal: controller.signal,
        onProgress: (p) => {
          setProgressByVoice((prev) => ({ ...prev, [id]: p }));
        },
      });
      delete abortControllersRef.current[id];

      if (res.cachedLocally) {
        setCachedSizes((prev) => ({ ...prev, [id]: res.sizeBytes }));
      }

      const audio = ensureAudioElement();
      audio.src = res.playableUrl;
      setPreviewingId(id);

      await audio.play();
      setBufferingId(null);
      if (res.usedFallbackStream) {
        setProgressByVoice((prev) => {
          const next = { ...prev };
          delete next[id];
          return next;
        });
      }
    } catch (err) {
      delete abortControllersRef.current[id];
      setPreviewingId(null);
      setBufferingId(null);
      if (!(err instanceof DOMException && err.name === 'AbortError')) {
        setProgressByVoice((prev) => ({
          ...prev,
          [id]: {
            status: 'error',
            loadedBytes: 0,
            totalBytes: 0,
            percent: 0,
            errorMessage: 'تعذر تشغيل صوت المؤذن حالياً. تحقق من الإنترنت وحاول مجدداً.',
          },
        }));
      }
    }
  };

  const handleDeleteCachedVoice = async (id: string, url: string) => {
    if (previewingId === id) {
      audioRef.current?.pause();
      setPreviewingId(null);
    }
    await removeCachedAudio(url);
    setCachedSizes((prev) => {
      const next = { ...prev };
      delete next[id];
      return next;
    });
    setProgressByVoice((prev) => {
      const next = { ...prev };
      delete next[id];
      return next;
    });
  };

  const handleDownloadAllVoices = async () => {
    if (downloadingAll) return;
    setDownloadingAll(true);
    for (const v of ADHAN_VOICES) {
      if (cachedSizes[v.id] === undefined) {
        await downloadVoiceOnly(v.id, v.url, v.nameAr);
      }
    }
    setDownloadingAll(false);
  };

  const selectVoice = (id: string) => {
    setVoiceId(id);
    localStorage.setItem('quran_adhan_voice', id);
  };

  const toggleOccasionPref = (key: keyof OccasionAlertPrefs) => {
    const next = { ...occasionPrefs, [key]: !occasionPrefs[key] };
    setOccasionPrefs(next);
    saveOccasionPrefs(next);
  };

  const enableCompass = async () => {
    if (typeof window === 'undefined') return;
    const handler = (e: DeviceOrientationEvent) => {
      const webkitHeading = (e as DeviceOrientationEvent & { webkitCompassHeading?: number }).webkitCompassHeading;
      if (typeof webkitHeading === 'number') {
        setDeviceHeading(webkitHeading);
      } else if (typeof e.alpha === 'number') {
        setDeviceHeading((360 - e.alpha) % 360);
      }
    };

    try {
      const DOE = DeviceOrientationEvent as unknown as {
        requestPermission?: () => Promise<'granted' | 'denied'>;
      };
      if (typeof DOE?.requestPermission === 'function') {
        const res = await DOE.requestPermission();
        if (res !== 'granted') return;
      }
      window.addEventListener('deviceorientation', handler, true);
      setCompassActive(true);
    } catch {
      setCompassActive(false);
    }
  };

  const nextPrayer = useMemo(() => (timings ? getNextPrayerInfo(timings) : null), [timings]);
  const qiblaDeg = useMemo(() => qiblaBearingDegrees(coords.lat, coords.lon), [coords.lat, coords.lon]);
  const kaabaKm = useMemo(() => distanceToKaabaKm(coords.lat, coords.lon), [coords.lat, coords.lon]);
  const needleRotation = deviceHeading !== null ? qiblaDeg - deviceHeading : qiblaDeg;
  const todayHijri = useMemo(() => getHijriParts(new Date()), []);
  const occasions = useMemo(() => getUpcomingHijriOccasions(occasionPrefs), [occasionPrefs]);

  const cachedVoiceCount = Object.keys(cachedSizes).length;
  const totalCachedBytes = Object.values(cachedSizes).reduce((sum, n) => sum + n, 0);

  const prayerRows = timings
    ? [
        { key: 'fajr', label: 'الفجر', time: timings.fajr },
        { key: 'sunrise', label: 'الشروق', time: timings.sunrise },
        { key: 'dhuhr', label: 'الظهر', time: timings.dhuhr },
        { key: 'asr', label: 'العصر', time: timings.asr },
        { key: 'maghrib', label: 'المغرب', time: timings.maghrib },
        { key: 'isha', label: 'العشاء', time: timings.isha },
      ]
    : [];

  return (
    <section id="prayer" className="border-t border-[var(--hairline)] py-14">
      <div className="mx-auto max-w-6xl px-5">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
          <div>
            <p className="text-xs font-semibold text-[var(--accent-gold)]">الصلاة والقبلة والتقويم</p>
            <h2 className="mt-1 text-2xl font-bold text-[var(--ink)] sm:text-3xl">
              مواقيت الصلاة لجميع المدن العربية وسوريا
            </h2>
          </div>

          <div className="inline-flex self-start rounded-xl bg-[var(--surface-subtle)] p-1">
            {[
              { id: 'timings', label: 'المواقيت' },
              { id: 'qibla', label: 'القبلة' },
              { id: 'calendar', label: 'التقويم الهجري' },
            ].map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => setSubTab(t.id as 'timings' | 'qibla' | 'calendar')}
                className={`whitespace-nowrap rounded-lg px-4 py-1.5 text-xs font-semibold transition-colors ${
                  subTab === t.id
                    ? 'bg-[var(--surface)] text-[var(--accent)] shadow-sm'
                    : 'text-[var(--ink-muted)] hover:text-[var(--ink)]'
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>
        </div>

        <div className="mt-6 rounded-2xl border border-[var(--hairline)] bg-[var(--surface)] p-6 sm:p-8">
          {/* Shared location bar */}
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-[var(--hairline)] pb-5">
            <div className="flex flex-wrap items-center gap-2 text-sm">
              <MapPin className="h-4 w-4 shrink-0 text-[var(--accent-gold)]" />
              <span className="font-bold text-[var(--ink)]">{coords.label}</span>
              {timings && (
                <>
                  <span className="text-[var(--ink-muted)]">·</span>
                  <span className="text-xs text-[var(--ink-muted)]">{timings.hijriFormatted}</span>
                </>
              )}
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={() => setCityPickerOpen(true)}
                className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg border border-[var(--accent-gold)]/55 bg-[var(--surface-subtle)] px-3.5 py-1.5 text-xs font-bold text-[var(--ink)] transition-colors hover:bg-[var(--accent-soft)]"
              >
                <Search className="h-3.5 w-3.5 text-[var(--accent-gold)]" />
                <span>تغيير المدينة أو القرية</span>
              </button>

              <button
                type="button"
                onClick={handleUseGps}
                disabled={locating}
                className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-lg border border-[var(--accent)]/40 bg-[var(--accent-soft)] px-3 py-1.5 text-xs font-bold text-[var(--accent)] transition-colors hover:bg-[var(--accent)] hover:text-white disabled:opacity-50"
              >
                <LocateFixed className="h-3.5 w-3.5" />
                <span>{locating ? 'جاري التحديد...' : 'موقعي التلقائي'}</span>
              </button>

              <button
                type="button"
                onClick={() => loadTimings(coords.lat, coords.lon, coords.method)}
                aria-label="تحديث المواقيت"
                className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-[var(--hairline)] text-[var(--ink-muted)] hover:text-[var(--ink)]"
              >
                <RefreshCw className={`h-3.5 w-3.5 ${loading ? 'animate-spin' : ''}`} />
              </button>
            </div>
          </div>

          {/* === TAB 1: PRAYER TIMINGS & ADHAN VOICES === */}
          {subTab === 'timings' && (
            <div className="mt-6 space-y-6">
              {error && (
                <p className="rounded-xl border border-[var(--accent-gold)]/40 bg-[var(--surface-subtle)] px-4 py-3 text-xs text-[var(--ink)]">
                  {error}
                </p>
              )}

              {loading && !timings ? (
                <div className="flex flex-col items-center justify-center gap-2 py-10 text-sm text-[var(--ink-muted)]">
                  <Loader2 className="h-5 w-5 animate-spin text-[var(--accent)]" />
                  <span>جاري جلب مواقيت الصلاة لمنطقتك...</span>
                </div>
              ) : (
                timings && (
                  <div className="grid gap-6 lg:grid-cols-12">
                    <div className="space-y-4 lg:col-span-5">
                      {nextPrayer && (
                        <div className="rounded-2xl border border-[var(--accent-gold)]/50 bg-[var(--surface-subtle)] p-5">
                          <div className="flex items-center justify-between gap-3">
                            <div>
                              <p className="text-xs font-semibold text-[var(--accent-gold)]">الصلاة القادمة</p>
                              <p className="mt-1 text-2xl font-bold text-[var(--accent)]">{nextPrayer.nameAr}</p>
                              <p className="mt-0.5 text-xs text-[var(--ink-muted)]">{nextPrayer.remainingText}</p>
                            </div>
                            <p className="font-mono text-2xl font-bold tabular-nums text-[var(--ink)] sm:text-3xl">
                              {formatTime12HourAr(nextPrayer.timeStr)}
                            </p>
                          </div>
                        </div>
                      )}

                      <div className="divide-y divide-[var(--hairline)] rounded-xl border border-[var(--hairline)] px-4">
                        {prayerRows.map((p) => {
                          const isNext = nextPrayer?.key === p.key;
                          return (
                            <div
                              key={p.key}
                              className={`flex items-center justify-between py-3 text-sm ${
                                isNext ? 'font-bold text-[var(--accent)]' : 'text-[var(--ink)]'
                              }`}
                            >
                              <span>{p.label}</span>
                              <span className="font-mono tabular-nums">{formatTime12HourAr(p.time)}</span>
                            </div>
                          );
                        })}
                      </div>

                      <p className="text-[11px] text-[var(--ink-muted)]">
                        لم تجد قريتك؟ اضغط «تغيير المدينة أو القرية» ثم ابحث عنها مباشرة على الخريطة.
                      </p>
                    </div>

                    {/* Adhan Reminder & Voices with Download Progress + Local Cache */}
                    <div className="space-y-4 lg:col-span-7">
                      <div className="flex items-center justify-between rounded-xl border border-[var(--hairline)] bg-[var(--surface-subtle)] px-4 py-3">
                        <div className="flex items-center gap-2.5 text-sm font-bold text-[var(--ink)]">
                          <Bell className="h-4 w-4 text-[var(--accent-gold)]" />
                          <span>تذكير الأذان</span>
                        </div>
                        <button
                          type="button"
                          onClick={() => {
                            const next = !adhanEnabled;
                            setAdhanEnabled(next);
                            localStorage.setItem('quran_adhan_enabled', String(next));
                          }}
                          className={`rounded-lg px-3 py-1 text-xs font-bold transition-colors ${
                            adhanEnabled
                              ? 'bg-[var(--accent)] text-white'
                              : 'border border-[var(--hairline)] bg-[var(--surface)] text-[var(--ink-muted)]'
                          }`}
                        >
                          {adhanEnabled ? 'مفعّل' : 'موقوف'}
                        </button>
                      </div>

                      <div>
                        <p className="text-xs font-semibold text-[var(--ink-muted)]">موعد التذكير</p>
                        <div className="mt-2 grid grid-cols-3 gap-2 sm:grid-cols-6">
                          {PRE_ADHAN_OPTIONS.map((mins) => (
                            <button
                              key={mins}
                              type="button"
                              onClick={() => {
                                setPreMinutes(mins);
                                localStorage.setItem('quran_pre_adhan_min', String(mins));
                              }}
                              className={`rounded-lg py-2 text-xs font-bold transition-colors ${
                                preMinutes === mins
                                  ? 'bg-[var(--accent)] text-white'
                                  : 'bg-[var(--surface-subtle)] text-[var(--ink)] hover:bg-[var(--accent-soft)]'
                              }`}
                            >
                              {mins === 0 ? 'عند الأذان' : `قبل ${toArabicDigits(mins)} د`}
                            </button>
                          ))}
                        </div>
                      </div>

                      <div>
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <div className="flex items-center gap-2 text-xs font-semibold text-[var(--ink-muted)]">
                            <Volume2 className="h-3.5 w-3.5 text-[var(--accent-gold)]" />
                            <span>أصوات المؤذنين (تُحفظ محلياً لتعمل فوراً)</span>
                          </div>

                          <div className="flex items-center gap-2">
                            {cachedVoiceCount > 0 && (
                              <span className="text-[11px] font-semibold text-[var(--accent)] tabular-nums">
                                محفوظ: {toArabicDigits(cachedVoiceCount)}/{toArabicDigits(ADHAN_VOICES.length)} ({formatBytesAr(totalCachedBytes)})
                              </span>
                            )}
                            {cachedVoiceCount < ADHAN_VOICES.length && (
                              <button
                                type="button"
                                onClick={handleDownloadAllVoices}
                                disabled={downloadingAll}
                                className="inline-flex items-center gap-1 rounded-lg border border-[var(--accent)]/40 bg-[var(--accent-soft)] px-2.5 py-1 text-[11px] font-bold text-[var(--accent)] transition-colors hover:bg-[var(--accent)] hover:text-white disabled:opacity-50"
                              >
                                {downloadingAll ? (
                                  <Loader2 className="h-3 w-3 animate-spin" />
                                ) : (
                                  <Download className="h-3 w-3" />
                                )}
                                <span>{downloadingAll ? 'جاري التحميل...' : 'تحميل الكل'}</span>
                              </button>
                            )}
                          </div>
                        </div>

                        <div className="mt-2 divide-y divide-[var(--hairline)] rounded-xl border border-[var(--hairline)]">
                          {ADHAN_VOICES.map((v) => {
                            const isSelected = voiceId === v.id;
                            const isPlaying = previewingId === v.id && bufferingId !== v.id;
                            const isBuffering = bufferingId === v.id;
                            const cachedSize = cachedSizes[v.id];
                            const isCached = cachedSize !== undefined;
                            const progress = progressByVoice[v.id];
                            const isDownloading = progress?.status === 'downloading';

                            return (
                              <div
                                key={v.id}
                                className={`px-4 py-3 transition-colors ${
                                  isSelected ? 'bg-[var(--accent-soft)]/50' : ''
                                }`}
                              >
                                <div className="flex items-center justify-between gap-3">
                                  <button
                                    type="button"
                                    onClick={() => selectVoice(v.id)}
                                    className="flex min-w-0 flex-1 flex-col text-right"
                                  >
                                    <span className="flex flex-wrap items-center gap-2 text-sm font-bold text-[var(--ink)]">
                                      <span>{v.nameAr}</span>
                                      {isSelected && (
                                        <span className="text-[11px] font-semibold text-[var(--accent)]">· مختار</span>
                                      )}
                                      {isCached && (
                                        <span className="inline-flex items-center gap-1 rounded-md bg-[var(--accent-soft)] px-1.5 py-0.5 text-[10px] font-bold text-[var(--accent)]">
                                          <CheckCircle2 className="h-3 w-3" />
                                          <span>محفوظ {cachedSize > 0 ? `(${formatBytesAr(cachedSize)})` : 'محلياً'}</span>
                                        </span>
                                      )}
                                    </span>
                                    <span className="text-xs text-[var(--ink-muted)]">{v.subtitleAr}</span>
                                  </button>

                                  <div className="flex shrink-0 items-center gap-1.5">
                                    {!isCached ? (
                                      <button
                                        type="button"
                                        onClick={() => downloadVoiceOnly(v.id, v.url, v.nameAr)}
                                        disabled={isDownloading}
                                        title="تحميل وحفظ محلياً"
                                        aria-label={`تحميل ${v.nameAr}`}
                                        className="inline-flex h-8 items-center gap-1 rounded-lg border border-[var(--accent-gold)]/50 bg-[var(--surface)] px-2.5 text-[11px] font-bold text-[var(--ink)] transition-colors hover:bg-[var(--accent-soft)] disabled:opacity-60"
                                      >
                                        {isDownloading ? (
                                          <Loader2 className="h-3.5 w-3.5 animate-spin text-[var(--accent)]" />
                                        ) : (
                                          <Download className="h-3.5 w-3.5 text-[var(--accent-gold)]" />
                                        )}
                                        <span className="hidden sm:inline">
                                          {isDownloading ? 'تحميل...' : 'حفظ'}
                                        </span>
                                      </button>
                                    ) : (
                                      <button
                                        type="button"
                                        onClick={() => handleDeleteCachedVoice(v.id, v.url)}
                                        title="حذف الملف المحفوظ"
                                        aria-label={`حذف ${v.nameAr} من الذاكرة`}
                                        className="inline-flex h-8 w-8 items-center justify-center rounded-lg border border-[var(--hairline)] bg-[var(--surface)] text-[var(--ink-muted)] transition-colors hover:text-[var(--ink)]"
                                      >
                                        <Trash2 className="h-3.5 w-3.5" />
                                      </button>
                                    )}

                                    <button
                                      type="button"
                                      onClick={() => toggleAdhanVoicePreview(v.id, v.url, v.nameAr)}
                                      aria-label={
                                        isPlaying
                                          ? 'إيقاف المعاينة'
                                          : isBuffering
                                            ? 'إلغاء التحميل'
                                            : 'سماع الأذان'
                                      }
                                      className={`inline-flex h-8 items-center justify-center gap-1 rounded-lg border px-2.5 text-[11px] font-bold transition-colors ${
                                        isPlaying
                                          ? 'border-[var(--accent)] bg-[var(--accent)] text-white'
                                          : isBuffering
                                            ? 'border-[var(--accent-gold)] bg-[var(--surface-subtle)] text-[var(--accent)]'
                                            : 'border-[var(--hairline)] bg-[var(--surface)] text-[var(--accent)] hover:bg-[var(--accent-soft)]'
                                      }`}
                                    >
                                      {isBuffering ? (
                                        <>
                                          <Loader2 className="h-3.5 w-3.5 animate-spin" />
                                          <span className="hidden sm:inline">جارٍ الفتح</span>
                                        </>
                                      ) : isPlaying ? (
                                        <>
                                          <Square className="h-3 w-3" />
                                          <span className="hidden sm:inline">إيقاف</span>
                                        </>
                                      ) : (
                                        <>
                                          <Play className="h-3.5 w-3.5" />
                                          <span className="hidden sm:inline">استماع</span>
                                        </>
                                      )}
                                    </button>
                                  </div>
                                </div>

                                {progress && progress.status !== 'idle' && progress.status !== 'cached' && (
                                  <div className="mt-2.5">
                                    <AudioDownloadBar
                                      progress={progress}
                                      label={v.nameAr}
                                      compact
                                      onCancel={() => cancelVoiceDownload(v.id)}
                                    />
                                  </div>
                                )}
                              </div>
                            );
                          })}
                        </div>
                      </div>
                    </div>
                  </div>
                )
              )}
            </div>
          )}

          {/* === TAB 2: QIBLA COMPASS === */}
          {subTab === 'qibla' && (
            <div className="mt-6 flex flex-col items-center text-center">
              <div className="relative flex h-64 w-64 items-center justify-center sm:h-72 sm:w-72">
                <svg viewBox="0 0 260 260" className="h-full w-full" aria-label="بوصلة اتجاه القبلة">
                  <circle
                    cx="130"
                    cy="130"
                    r="118"
                    fill="var(--surface-subtle)"
                    stroke="var(--accent-gold)"
                    strokeWidth="2.5"
                  />
                  <circle
                    cx="130"
                    cy="130"
                    r="102"
                    fill="var(--surface)"
                    stroke="var(--hairline)"
                    strokeWidth="1"
                  />
                  <text x="130" y="28" textAnchor="middle" fill="var(--accent)" fontSize="14" fontWeight="700">
                    ش
                  </text>
                  <text x="130" y="242" textAnchor="middle" fill="var(--ink-muted)" fontSize="13">
                    ج
                  </text>
                  <text x="240" y="135" textAnchor="middle" fill="var(--ink-muted)" fontSize="13">
                    ق
                  </text>
                  <text x="20" y="135" textAnchor="middle" fill="var(--ink-muted)" fontSize="13">
                    غ
                  </text>

                  <g
                    transform={`rotate(${needleRotation} 130 130)`}
                    style={{ transition: 'transform 0.25s ease-out' }}
                  >
                    <polygon points="130,36 119,130 141,130" fill="var(--accent)" />
                    <polygon points="130,224 123,130 137,130" fill="var(--accent-gold)" opacity="0.45" />
                    <rect x="122" y="42" width="16" height="16" rx="2" fill="#161A18" stroke="var(--accent-gold)" strokeWidth="1.5" />
                  </g>

                  <circle cx="130" cy="130" r="8" fill="var(--accent-gold)" />
                </svg>
              </div>

              <p className="mt-4 text-xl font-bold text-[var(--accent)] tabular-nums">
                {toArabicDigits(Math.round(qiblaDeg))}° نحو {cardinalDirectionAr(qiblaDeg)}
              </p>
              <p className="mt-1 text-sm text-[var(--ink-muted)] tabular-nums">
                المسافة إلى الكعبة المشرفة: {toArabicDigits(kaabaKm)} كم
              </p>

              <button
                type="button"
                onClick={enableCompass}
                className="mt-5 inline-flex items-center gap-2 rounded-xl border border-[var(--accent-gold)]/50 bg-[var(--surface-subtle)] px-5 py-2.5 text-xs font-bold text-[var(--ink)] transition-colors hover:bg-[var(--accent-soft)]"
              >
                <Compass className="h-4 w-4 text-[var(--accent-gold)]" />
                <span>{compassActive ? 'البوصلة الحية مفعّلة' : 'تفعيل دوران البوصلة مع حركة الهاتف'}</span>
              </button>
              <p className="mt-2 max-w-md text-xs text-[var(--ink-muted)]">
                توجّه بالهاتف بعيداً عن المعادن، أو استخدم زاوية القبلة من اتجاه الشمال الجغرافي في حال استخدام الحاسوب.
              </p>
            </div>
          )}

          {/* === TAB 3: HIJRI CALENDAR & OCCASIONS === */}
          {subTab === 'calendar' && (
            <div className="mt-6 grid gap-6 lg:grid-cols-12">
              <div className="space-y-4 lg:col-span-5">
                <div className="rounded-2xl border border-[var(--accent-gold)]/50 bg-[var(--surface-subtle)] p-6">
                  <div className="flex items-center gap-2 text-xs font-semibold text-[var(--accent-gold)]">
                    <CalendarDays className="h-4 w-4" />
                    <span>التاريخ الهجري اليوم</span>
                  </div>
                  <p className="mt-2 font-quran text-3xl font-bold text-[var(--accent)]">
                    {toArabicDigits(todayHijri.day)} {todayHijri.monthAr} {toArabicDigits(todayHijri.year)} هـ
                  </p>
                  <p className="mt-1 text-sm text-[var(--ink-muted)]">
                    {new Date().toLocaleDateString('ar-EG', {
                      weekday: 'long',
                      day: 'numeric',
                      month: 'long',
                      year: 'numeric',
                    })}
                  </p>
                </div>

                <div className="divide-y divide-[var(--hairline)] rounded-xl border border-[var(--hairline)] px-4">
                  {[
                    { key: 'whiteDays' as const, label: 'تنبيه الأيام البيض (١٣، ١٤، ١٥)' },
                    { key: 'monThu' as const, label: 'تنبيه صيام الإثنين والخميس' },
                    { key: 'ramadan' as const, label: 'تنبيه شهر رمضان المبارك' },
                    { key: 'dhulHijjah' as const, label: 'تنبيه عشر ذي الحجة' },
                    { key: 'specialDays' as const, label: 'يوم عرفة وعاشوراء' },
                  ].map((item) => (
                    <div key={item.key} className="flex items-center justify-between py-3 text-sm">
                      <span className="text-[var(--ink)]">{item.label}</span>
                      <button
                        type="button"
                        onClick={() => toggleOccasionPref(item.key)}
                        className={`rounded-lg px-3 py-1 text-xs font-bold transition-colors ${
                          occasionPrefs[item.key]
                            ? 'bg-[var(--accent)] text-white'
                            : 'border border-[var(--hairline)] text-[var(--ink-muted)]'
                        }`}
                      >
                        {occasionPrefs[item.key] ? 'مفعّل' : 'إيقاف'}
                      </button>
                    </div>
                  ))}
                </div>
              </div>

              <div className="lg:col-span-7">
                <h3 className="text-base font-bold text-[var(--ink)]">المناسبات وأيام الصيام القادمة</h3>
                {occasions.length === 0 ? (
                  <p className="mt-3 text-sm text-[var(--ink-muted)]">
                    فعّل أي تنبيه من القائمة الجانبية لعرض مواعيده القادمة هنا.
                  </p>
                ) : (
                  <div className="mt-3 divide-y divide-[var(--hairline)] rounded-xl border border-[var(--hairline)] px-4">
                    {occasions.map((occ) => (
                      <div key={occ.id} className="flex flex-wrap items-center justify-between gap-3 py-4">
                        <div>
                          <p className="text-sm font-bold text-[var(--ink)]">{occ.title}</p>
                          <p className="mt-0.5 text-xs text-[var(--ink-muted)]">
                            {occ.subtitle} · {occ.gregorianDate}
                          </p>
                        </div>
                        <span className="whitespace-nowrap text-xs font-bold tabular-nums text-[var(--accent-gold)]">
                          {occ.daysUntil === 0
                            ? 'اليوم'
                            : occ.daysUntil === 1
                              ? 'غداً'
                              : `بعد ${toArabicDigits(occ.daysUntil)} يوم`}
                        </span>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </div>
          )}
        </div>
      </div>

      <ArabCityPickerModal
        open={cityPickerOpen}
        currentLabel={coords.label}
        locating={locating}
        onClose={() => setCityPickerOpen(false)}
        onSelectPreset={handleSelectPreset}
        onSelectCustomPlace={handleSelectCustomPlace}
        onUseGps={handleUseGps}
      />
    </section>
  );
}
