export interface CityPreset {
  id: string;
  nameAr: string;
  countryAr: string;
  lat: number;
  lon: number;
  method: number; // AlAdhan calculation method
}

export interface AdhanVoice {
  id: string;
  nameAr: string;
  subtitleAr: string;
  url: string;
}

export interface AdhkarReciter {
  id: string;
  nameAr: string;
  subtitleAr: string;
  morningUrl: string;
  eveningUrl: string;
  isCombined?: boolean;
}

export interface PrayerTimingsData {
  fajr: string;
  sunrise: string;
  dhuhr: string;
  asr: string;
  maghrib: string;
  isha: string;
  hijriDay: number;
  hijriMonthAr: string;
  hijriMonthNo: number;
  hijriYear: number;
  hijriFormatted: string;
  gregorianFormatted: string;
  timezone: string;
}

export interface HijriOccasion {
  id: string;
  title: string;
  subtitle: string;
  daysUntil: number;
  category: 'white_days' | 'mon_thu' | 'ramadan' | 'dhul_hijjah' | 'special';
  gregorianDate: string;
}

export interface OccasionAlertPrefs {
  whiteDays: boolean;
  monThu: boolean;
  ramadan: boolean;
  dhulHijjah: boolean;
  specialDays: boolean;
}

export interface UserStatsData {
  todayKey: string;
  pagesToday: number;
  totalPagesRead: number;
  readingStreakDays: number;
  lastReadDate: string;
  morningAdhkarToday: boolean;
  eveningAdhkarToday: boolean;
  morningAdhkarStreak: number;
  eveningAdhkarStreak: number;
  lastMorningDate: string;
  lastEveningDate: string;
  tasbeehToday: number;
  totalTasbeeh: number;
  lastSavedPage: number;
  lastSavedSurahName: string;
  lastSavedAt: string;
}

export interface AchievementBadge {
  id: string;
  title: string;
  subtitle: string;
  progress: number;
  target: number;
  unlocked: boolean;
}

// Verified free global cities with appropriate AlAdhan calculation methods
// 4 = Umm Al-Qura (Saudi), 5 = Egyptian General Authority, 3 = MWL, 2 = ISNA, 13 = Diyanet
export const CITY_PRESETS: CityPreset[] = [
  { id: 'makkah', nameAr: 'مكة المكرمة', countryAr: 'السعودية', lat: 21.3891, lon: 39.8579, method: 4 },
  { id: 'madinah', nameAr: 'المدينة المنورة', countryAr: 'السعودية', lat: 24.5247, lon: 39.5692, method: 4 },
  { id: 'riyadh', nameAr: 'الرياض', countryAr: 'السعودية', lat: 24.7136, lon: 46.6753, method: 4 },
  { id: 'jeddah', nameAr: 'جدة', countryAr: 'السعودية', lat: 21.4858, lon: 39.1925, method: 4 },
  { id: 'cairo', nameAr: 'القاهرة', countryAr: 'مصر', lat: 30.0444, lon: 31.2357, method: 5 },
  { id: 'alexandria', nameAr: 'الإسكندرية', countryAr: 'مصر', lat: 31.2001, lon: 29.9187, method: 5 },
  { id: 'amman', nameAr: 'عمّان', countryAr: 'الأردن', lat: 31.9454, lon: 35.9284, method: 3 },
  { id: 'jerusalem', nameAr: 'القدس', countryAr: 'فلسطين', lat: 31.7683, lon: 35.2137, method: 3 },
  { id: 'damascus', nameAr: 'دمشق', countryAr: 'سوريا', lat: 33.5138, lon: 36.2765, method: 3 },
  { id: 'baghdad', nameAr: 'بغداد', countryAr: 'العراق', lat: 33.3152, lon: 44.3661, method: 3 },
  { id: 'dubai', nameAr: 'دبي', countryAr: 'الإمارات', lat: 25.2048, lon: 55.2708, method: 16 },
  { id: 'doha', nameAr: 'الدوحة', countryAr: 'قطر', lat: 25.2854, lon: 51.531, method: 10 },
  { id: 'kuwait', nameAr: 'الكويت', countryAr: 'الكويت', lat: 29.3759, lon: 47.9774, method: 9 },
  { id: 'istanbul', nameAr: 'إسطنبول', countryAr: 'تركيا', lat: 41.0082, lon: 28.9784, method: 13 },
  { id: 'rabat', nameAr: 'الرباط', countryAr: 'المغرب', lat: 34.0209, lon: -6.8416, method: 21 },
  { id: 'algiers', nameAr: 'الجزائر', countryAr: 'الجزائر', lat: 36.7538, lon: 3.0588, method: 19 },
  { id: 'london', nameAr: 'لندن', countryAr: 'بريطانيا', lat: 51.5072, lon: -0.1276, method: 3 },
  { id: 'newyork', nameAr: 'نيويورك', countryAr: 'أمريكا', lat: 40.7128, lon: -74.006, method: 2 },
];

// Verified live MP3 Adhan voices (200 OK audio/mpeg)
export const ADHAN_VOICES: AdhanVoice[] = [
  {
    id: 'makkah',
    nameAr: 'أذان المسجد الحرام',
    subtitleAr: 'مكة المكرمة',
    url: 'https://archive.org/download/lawaih-alameen-azan/makkah-adhan-709b74ec.mp3',
  },
  {
    id: 'madinah',
    nameAr: 'أذان المسجد النبوي',
    subtitleAr: 'المدينة المنورة',
    url: 'https://archive.org/download/lawaih-alameen-azan/madinah-adhan-41c2d44d.mp3',
  },
  {
    id: 'aqsa',
    nameAr: 'أذان المسجد الأقصى',
    subtitleAr: 'القدس الشريف',
    url: 'https://archive.org/download/lawaih-alameen-azan/aqsa-adhan-faaa450f.mp3',
  },
  {
    id: 'alafasy',
    nameAr: 'مشاري راشد العفاسي',
    subtitleAr: 'الكويت',
    url: 'https://cdn.aladhan.com/audio/adhans/a4.mp3',
  },
  {
    id: 'nafees',
    nameAr: 'أحمد النفيس',
    subtitleAr: 'صوت خاشع هادئ',
    url: 'https://cdn.aladhan.com/audio/adhans/a1.mp3',
  },
  {
    id: 'zahrani',
    nameAr: 'منصور الزهراني',
    subtitleAr: 'نبرة حجازية عذبة',
    url: 'https://cdn.aladhan.com/audio/adhans/a11-mansour-al-zahrani.mp3',
  },
  {
    id: 'ozcan',
    nameAr: 'حافظ مصطفى أوزجان',
    subtitleAr: 'المقام العثماني',
    url: 'https://cdn.aladhan.com/audio/adhans/a2.mp3',
  },
];

// Verified live famous reciters' MP3 recordings for Adhkar (Archive.org, NO robotic TTS)
export const ADHKAR_RECITERS: AdhkarReciter[] = [
  {
    id: 'alafasy',
    nameAr: 'مشاري راشد العفاسي',
    subtitleAr: 'أذكار الصباح والمساء كاملة',
    morningUrl: 'https://archive.org/download/adkar_sabah_masae_safar/adkar_affassi_assaba7.mp3',
    eveningUrl: 'https://archive.org/download/adkar_sabah_masae_safar/adkar_affassi_lmasae.mp3',
  },
  {
    id: 'faris',
    nameAr: 'فارس عباد',
    subtitleAr: 'تلاوة خاشعة للأذكار',
    morningUrl:
      'https://archive.org/download/adhkar-alsabah-walmasa-faris-abaad/%D8%A3%D8%B0%D9%83%D8%A7%D8%B1%20%D8%A7%D9%84%D8%B5%D8%A8%D8%A7%D8%AD.mp3',
    eveningUrl:
      'https://archive.org/download/adhkar-alsabah-walmasa-faris-abaad/%D8%A3%D8%B0%D9%83%D8%A7%D8%B1%20%D8%A7%D9%84%D9%85%D8%B3%D8%A7%D8%A1.mp3',
  },
  {
    id: 'jibril',
    nameAr: 'محمد جبريل',
    subtitleAr: 'الأذكار بأسلوب هادئ ومؤثر',
    morningUrl:
      'https://archive.org/download/adhkar-alsabah-walmasa-muhamad-jibril/%D8%A3%D8%B0%D9%83%D8%A7%D8%B1%20%D8%A7%D9%84%D8%B5%D8%A8%D8%A7%D8%AD.mp3',
    eveningUrl:
      'https://archive.org/download/adhkar-alsabah-walmasa-muhamad-jibril/%D8%A3%D8%B0%D9%83%D8%A7%D8%B1%20%D8%A7%D9%84%D9%85%D8%B3%D8%A7%D8%A1.mp3',
  },
  {
    id: 'hani',
    nameAr: 'هاني الرفاعي',
    subtitleAr: 'الأذكار كاملة (تسجيل واحد)',
    morningUrl:
      'https://archive.org/download/AthkarHaniAlrefaei2472474272422/Athkar%20Hani%20Alrefaei.mp3',
    eveningUrl:
      'https://archive.org/download/AthkarHaniAlrefaei2472474272422/Athkar%20Hani%20Alrefaei.mp3',
    isCombined: true,
  },
];

export const KAABA_LAT = 21.422487;
export const KAABA_LON = 39.826206;

const HIJRI_MONTHS_AR = [
  '',
  'محرم',
  'صفر',
  'ربيع الأول',
  'ربيع الآخر',
  'جمادى الأولى',
  'جمادى الآخرة',
  'رجب',
  'شعبان',
  'رمضان',
  'شوال',
  'ذو القعدة',
  'ذو الحجة',
];

export function qiblaBearingDegrees(lat: number, lon: number): number {
  const phi1 = (lat * Math.PI) / 180;
  const phi2 = (KAABA_LAT * Math.PI) / 180;
  const deltaLambda = ((KAABA_LON - lon) * Math.PI) / 180;
  const y = Math.sin(deltaLambda);
  const x = Math.cos(phi1) * Math.tan(phi2) - Math.sin(phi1) * Math.cos(deltaLambda);
  const deg = (Math.atan2(y, x) * 180) / Math.PI;
  return (deg + 360) % 360;
}

export function distanceToKaabaKm(lat: number, lon: number): number {
  const R = 6371;
  const dLat = ((KAABA_LAT - lat) * Math.PI) / 180;
  const dLon = ((KAABA_LON - lon) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos((lat * Math.PI) / 180) *
      Math.cos((KAABA_LAT * Math.PI) / 180) *
      Math.sin(dLon / 2) *
      Math.sin(dLon / 2);
  return Math.round(R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)));
}

export function cardinalDirectionAr(bearing: number): string {
  const dirs = [
    'الشمال',
    'الشمال الشرقي',
    'الشرق',
    'الجنوب الشرقي',
    'الجنوب',
    'الجنوب الغربي',
    'الغرب',
    'الشمال الغربي',
  ];
  return dirs[Math.round(bearing / 45) % 8];
}

export function getHijriParts(date: Date): { day: number; month: number; year: number; monthAr: string } {
  try {
    const formatter = new Intl.DateTimeFormat('en-u-ca-islamic-umalqura', {
      day: 'numeric',
      month: 'numeric',
      year: 'numeric',
    });
    const parts = formatter.formatToParts(date);
    const day = Number(parts.find((p) => p.type === 'day')?.value || 1);
    const month = Number(parts.find((p) => p.type === 'month')?.value || 1);
    const year = Number(parts.find((p) => p.type === 'year')?.value || 1448);
    return { day, month, year, monthAr: HIJRI_MONTHS_AR[month] || '' };
  } catch {
    return { day: 1, month: 1, year: 1448, monthAr: 'محرم' };
  }
}

export function getUpcomingHijriOccasions(prefs: OccasionAlertPrefs): HijriOccasion[] {
  const results: HijriOccasion[] = [];
  const today = new Date();
  today.setHours(0, 0, 0, 0);

  let foundWhite = false;
  let foundMonThu = false;
  let foundRamadan = false;
  let foundDhulHijjah = false;
  let foundArafah = false;
  let foundAshura = false;

  for (let offset = 0; offset <= 360; offset++) {
    const d = new Date(today.getTime() + offset * 86400000);
    const h = getHijriParts(d);
    const dow = d.getDay(); // 1 = Mon, 4 = Thu
    const greg = d.toLocaleDateString('ar-EG', { weekday: 'long', day: 'numeric', month: 'long' });

    if (prefs.whiteDays && !foundWhite && (h.day === 13 || h.day === 14 || h.day === 15) && h.month !== 9) {
      foundWhite = true;
      results.push({
        id: 'white_days',
        title: h.day === 13 ? 'الأيام البيض (١٣، ١٤، ١٥)' : `اليوم ${h.day} من الأيام البيض`,
        subtitle: `${h.day} ${h.monthAr} ${h.year} هـ · صيام مستحب`,
        daysUntil: offset,
        category: 'white_days',
        gregorianDate: greg,
      });
    }

    if (prefs.monThu && !foundMonThu && (dow === 1 || dow === 4)) {
      foundMonThu = true;
      const dayLabel = dow === 1 ? 'الإثنين' : 'الخميس';
      results.push({
        id: 'mon_thu',
        title: `صيام يوم ${dayLabel}`,
        subtitle: 'سُنة نبوية تُعرض فيها الأعمال على الله',
        daysUntil: offset,
        category: 'mon_thu',
        gregorianDate: greg,
      });
    }

    if (prefs.ramadan && !foundRamadan && h.month === 9 && h.day === 1) {
      foundRamadan = true;
      results.push({
        id: 'ramadan',
        title: 'بداية شهر رمضان المبارك',
        subtitle: `١ رمضان ${h.year} هـ · شهر القرآن والبركة`,
        daysUntil: offset,
        category: 'ramadan',
        gregorianDate: greg,
      });
    }

    if (prefs.dhulHijjah && !foundDhulHijjah && h.month === 12 && h.day === 1) {
      foundDhulHijjah = true;
      results.push({
        id: 'dhul_hijjah',
        title: 'عشر ذي الحجة المباركة',
        subtitle: 'أفضل أيام الدنيا وأحب العمل الصالح فيها',
        daysUntil: offset,
        category: 'dhul_hijjah',
        gregorianDate: greg,
      });
    }

    if (prefs.specialDays && !foundArafah && h.month === 12 && h.day === 9) {
      foundArafah = true;
      results.push({
        id: 'arafah',
        title: 'يوم عرفة',
        subtitle: 'صيامه يكفّر السنة الماضية والباقية',
        daysUntil: offset,
        category: 'special',
        gregorianDate: greg,
      });
    }

    if (prefs.specialDays && !foundAshura && h.month === 1 && h.day === 10) {
      foundAshura = true;
      results.push({
        id: 'ashura',
        title: 'يوم عاشوراء',
        subtitle: 'صيامه يكفّر السنة الماضية',
        daysUntil: offset,
        category: 'special',
        gregorianDate: greg,
      });
    }

    if (foundWhite && foundMonThu && foundRamadan && foundDhulHijjah && foundArafah && foundAshura) {
      break;
    }
  }

  return results.sort((a, b) => a.daysUntil - b.daysUntil);
}

// Local-only free AlAdhan prayer times API
export async function fetchPrayerTimings(params: {
  lat: number;
  lon: number;
  method: number;
}): Promise<PrayerTimingsData> {
  const url = `https://api.aladhan.com/v1/timings?latitude=${params.lat}&longitude=${params.lon}&method=${params.method}`;
  const res = await fetch(url);
  if (!res.ok) throw new Error('تعذر جلب مواقيت الصلاة');
  const json = await res.json();
  const t = json?.data?.timings || {};
  const hijri = json?.data?.date?.hijri || {};
  const greg = json?.data?.date?.gregorian || {};
  const clean = (v: string) => (v || '').split(' ')[0].trim();

  const hijriDay = Number(hijri.day || 1);
  const hijriMonthNo = Number(hijri.month?.number || 1);
  const hijriYear = Number(hijri.year || 1448);
  const hijriMonthAr = hijri.month?.ar || HIJRI_MONTHS_AR[hijriMonthNo] || '';
  const weekdayAr = hijri.weekday?.ar || '';

  return {
    fajr: clean(t.Fajr),
    sunrise: clean(t.Sunrise),
    dhuhr: clean(t.Dhuhr),
    asr: clean(t.Asr),
    maghrib: clean(t.Maghrib),
    isha: clean(t.Isha),
    hijriDay,
    hijriMonthAr,
    hijriMonthNo,
    hijriYear,
    hijriFormatted: `${weekdayAr ? weekdayAr + '، ' : ''}${hijriDay} ${hijriMonthAr} ${hijriYear} هـ`,
    gregorianFormatted: greg.date || new Date().toLocaleDateString('ar-EG'),
    timezone: json?.data?.meta?.timezone || '',
  };
}

export function getNextPrayerInfo(timings: PrayerTimingsData): {
  key: string;
  nameAr: string;
  timeStr: string;
  remainingText: string;
  remainingMinutes: number;
} {
  const list = [
    { key: 'fajr', nameAr: 'الفجر', timeStr: timings.fajr },
    { key: 'dhuhr', nameAr: 'الظهر', timeStr: timings.dhuhr },
    { key: 'asr', nameAr: 'العصر', timeStr: timings.asr },
    { key: 'maghrib', nameAr: 'المغرب', timeStr: timings.maghrib },
    { key: 'isha', nameAr: 'العشاء', timeStr: timings.isha },
  ];

  const now = new Date();
  const nowMinutes = now.getHours() * 60 + now.getMinutes();

  for (const p of list) {
    const [hh, mm] = p.timeStr.split(':').map(Number);
    if (Number.isNaN(hh) || Number.isNaN(mm)) continue;
    const pMinutes = hh * 60 + mm;
    if (pMinutes > nowMinutes) {
      const diff = pMinutes - nowMinutes;
      const hrs = Math.floor(diff / 60);
      const mins = diff % 60;
      return {
        ...p,
        remainingMinutes: diff,
        remainingText: hrs > 0 ? `بعد ${hrs} س و ${mins} د` : `بعد ${mins} دقيقة`,
      };
    }
  }

  // Next is tomorrow's Fajr
  const [fH, fM] = timings.fajr.split(':').map(Number);
  const diff = 24 * 60 - nowMinutes + (Number.isNaN(fH) ? 0 : fH * 60 + (fM || 0));
  const hrs = Math.floor(diff / 60);
  const mins = diff % 60;
  return {
    key: 'fajr',
    nameAr: 'الفجر',
    timeStr: timings.fajr,
    remainingMinutes: diff,
    remainingText: `بعد ${hrs} س و ${mins} د`,
  };
}

// ===== Local User Progress & Achievements Store =====
const STATS_STORAGE_KEY = 'quran_user_stats_v1';
const OCCASION_PREFS_KEY = 'quran_occasion_prefs_v1';

export const DEFAULT_OCCASION_PREFS: OccasionAlertPrefs = {
  whiteDays: true,
  monThu: true,
  ramadan: true,
  dhulHijjah: true,
  specialDays: true,
};

export function loadOccasionPrefs(): OccasionAlertPrefs {
  try {
    const raw = localStorage.getItem(OCCASION_PREFS_KEY);
    if (!raw) return DEFAULT_OCCASION_PREFS;
    return { ...DEFAULT_OCCASION_PREFS, ...JSON.parse(raw) };
  } catch {
    return DEFAULT_OCCASION_PREFS;
  }
}

export function saveOccasionPrefs(prefs: OccasionAlertPrefs) {
  localStorage.setItem(OCCASION_PREFS_KEY, JSON.stringify(prefs));
}

export function getTodayKey(offsetDays = 0): string {
  const d = new Date();
  d.setDate(d.getDate() + offsetDays);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function emitStatsUpdated() {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new Event('quran-stats-updated'));
  }
}

export function loadUserStats(): UserStatsData {
  const today = getTodayKey();
  const fallback: UserStatsData = {
    todayKey: today,
    pagesToday: 0,
    totalPagesRead: 0,
    readingStreakDays: 0,
    lastReadDate: '',
    morningAdhkarToday: false,
    eveningAdhkarToday: false,
    morningAdhkarStreak: 0,
    eveningAdhkarStreak: 0,
    lastMorningDate: '',
    lastEveningDate: '',
    tasbeehToday: 0,
    totalTasbeeh: 0,
    lastSavedPage: 1,
    lastSavedSurahName: 'الفاتحة',
    lastSavedAt: '',
  };

  try {
    const raw = localStorage.getItem(STATS_STORAGE_KEY);
    if (!raw) return fallback;
    const parsed = { ...fallback, ...JSON.parse(raw) } as UserStatsData;
    const yesterday = getTodayKey(-1);

    if (parsed.todayKey !== today) {
      parsed.todayKey = today;
      parsed.pagesToday = 0;
      parsed.tasbeehToday = 0;
      parsed.morningAdhkarToday = parsed.lastMorningDate === today;
      parsed.eveningAdhkarToday = parsed.lastEveningDate === today;
      if (parsed.lastReadDate !== yesterday && parsed.lastReadDate !== today) {
        parsed.readingStreakDays = 0;
      }
      if (parsed.lastMorningDate !== yesterday && parsed.lastMorningDate !== today) {
        parsed.morningAdhkarStreak = 0;
      }
      if (parsed.lastEveningDate !== yesterday && parsed.lastEveningDate !== today) {
        parsed.eveningAdhkarStreak = 0;
      }
    }
    return parsed;
  } catch {
    return fallback;
  }
}

function saveUserStats(stats: UserStatsData) {
  localStorage.setItem(STATS_STORAGE_KEY, JSON.stringify(stats));
  emitStatsUpdated();
}

export function recordPageRead(pageNo: number, surahName: string) {
  const stats = loadUserStats();
  const today = getTodayKey();
  const yesterday = getTodayKey(-1);

  if (stats.lastReadDate !== today) {
    stats.readingStreakDays = stats.lastReadDate === yesterday ? stats.readingStreakDays + 1 : 1;
    stats.lastReadDate = today;
  }
  stats.pagesToday += 1;
  stats.totalPagesRead += 1;
  stats.lastSavedPage = pageNo;
  stats.lastSavedSurahName = surahName;
  stats.lastSavedAt = stats.lastSavedAt || new Date().toLocaleString('ar-EG', { dateStyle: 'short', timeStyle: 'short' });
  saveUserStats(stats);
}

export function saveReadingProgressPoint(pageNo: number, surahName: string) {
  const stats = loadUserStats();
  const today = getTodayKey();
  const yesterday = getTodayKey(-1);

  if (stats.lastReadDate !== today) {
    stats.readingStreakDays = stats.lastReadDate === yesterday ? stats.readingStreakDays + 1 : 1;
    stats.lastReadDate = today;
    if (stats.pagesToday === 0) {
      stats.pagesToday = 1;
      stats.totalPagesRead += 1;
    }
  }
  stats.lastSavedPage = pageNo;
  stats.lastSavedSurahName = surahName;
  stats.lastSavedAt = new Date().toLocaleString('ar-EG', { dateStyle: 'short', timeStyle: 'short' });
  localStorage.setItem('quran_last_page', String(pageNo));
  saveUserStats(stats);
}

export function markAdhkarCompleted(isMorning: boolean) {
  const stats = loadUserStats();
  const today = getTodayKey();
  const yesterday = getTodayKey(-1);

  if (isMorning) {
    if (!stats.morningAdhkarToday) {
      stats.morningAdhkarToday = true;
      stats.morningAdhkarStreak = stats.lastMorningDate === yesterday ? stats.morningAdhkarStreak + 1 : 1;
      stats.lastMorningDate = today;
      saveUserStats(stats);
    }
  } else {
    if (!stats.eveningAdhkarToday) {
      stats.eveningAdhkarToday = true;
      stats.eveningAdhkarStreak = stats.lastEveningDate === yesterday ? stats.eveningAdhkarStreak + 1 : 1;
      stats.lastEveningDate = today;
      saveUserStats(stats);
    }
  }
}

export function incrementTasbeehStat(delta = 1) {
  const stats = loadUserStats();
  stats.tasbeehToday += delta;
  stats.totalTasbeeh += delta;
  saveUserStats(stats);
}

export function computeAchievements(stats: UserStatsData, completedKhatmahs: number): AchievementBadge[] {
  return [
    {
      id: 'first_step',
      title: 'بداية مباركة',
      subtitle: 'اقرأ ٥ صفحات من القرآن الكريم',
      progress: Math.min(stats.totalPagesRead, 5),
      target: 5,
      unlocked: stats.totalPagesRead >= 5,
    },
    {
      id: 'consistent_reader',
      title: 'قارئ مواظب',
      subtitle: 'حافظ على القراءة لمدة ٧ أيام متتالية',
      progress: Math.min(stats.readingStreakDays, 7),
      target: 7,
      unlocked: stats.readingStreakDays >= 7,
    },
    {
      id: 'morning_guardian',
      title: 'حافظ أذكار الصباح',
      subtitle: 'أتم أذكار الصباح ٧ أيام متتالية',
      progress: Math.min(stats.morningAdhkarStreak, 7),
      target: 7,
      unlocked: stats.morningAdhkarStreak >= 7,
    },
    {
      id: 'evening_guardian',
      title: 'حافظ أذكار المساء',
      subtitle: 'أتم أذكار المساء ٧ أيام متتالية',
      progress: Math.min(stats.eveningAdhkarStreak, 7),
      target: 7,
      unlocked: stats.eveningAdhkarStreak >= 7,
    },
    {
      id: 'dhakir',
      title: 'الذاكر لله كثيراً',
      subtitle: 'أتم ١٬٠٠٠ تسبيحة في المسبحة',
      progress: Math.min(stats.totalTasbeeh, 1000),
      target: 1000,
      unlocked: stats.totalTasbeeh >= 1000,
    },
    {
      id: 'khatmah_master',
      title: 'أتممت ختمة كاملة',
      subtitle: 'سجّل ختمة كاملة واحدة على الأقل',
      progress: Math.min(completedKhatmahs, 1),
      target: 1,
      unlocked: completedKhatmahs >= 1,
    },
  ];
}
