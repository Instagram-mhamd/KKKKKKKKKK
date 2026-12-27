import { useMemo, useState } from 'react';
import { Globe, Loader2, LocateFixed, MapPin, Search, X } from 'lucide-react';
import {
  ARAB_CITY_PRESETS,
  ARAB_COUNTRIES,
  SYRIA_GOVERNORATES,
  normalizeArabicQuery,
  searchRemotePlace,
  type CityPreset,
  type GeocodedPlace,
} from '../data/arabCities';
import { toArabicDigits } from '../data/quranMeta';

interface ArabCityPickerModalProps {
  open: boolean;
  currentLabel: string;
  locating: boolean;
  onClose: () => void;
  onSelectPreset: (preset: CityPreset) => void;
  onSelectCustomPlace: (place: GeocodedPlace) => void;
  onUseGps: () => void;
}

export function ArabCityPickerModal({
  open,
  currentLabel,
  locating,
  onClose,
  onSelectPreset,
  onSelectCustomPlace,
  onUseGps,
}: ArabCityPickerModalProps) {
  const [selectedCountry, setSelectedCountry] = useState<string>('SY');
  const [selectedGov, setSelectedGov] = useState<string>('الكل');
  const [query, setQuery] = useState('');
  const [remoteResults, setRemoteResults] = useState<GeocodedPlace[]>([]);
  const [remoteSearching, setRemoteSearching] = useState(false);
  const [remoteError, setRemoteError] = useState<string | null>(null);
  const [hasSearchedRemote, setHasSearchedRemote] = useState(false);

  const normalizedQ = useMemo(() => normalizeArabicQuery(query), [query]);

  const filteredCities = useMemo(() => {
    if (normalizedQ.length > 0) {
      // Search across ALL Arab cities & towns regardless of selected country pill
      return ARAB_CITY_PRESETS.filter((c) => {
        const hay = normalizeArabicQuery(`${c.nameAr} ${c.regionAr || ''} ${c.countryAr}`);
        return hay.includes(normalizedQ);
      });
    }
    return ARAB_CITY_PRESETS.filter((c) => {
      if (c.countryCode !== selectedCountry) return false;
      if (selectedCountry === 'SY' && selectedGov !== 'الكل') {
        return c.regionAr === selectedGov;
      }
      return true;
    });
  }, [normalizedQ, selectedCountry, selectedGov]);

  const handleRemoteSearch = async () => {
    const clean = query.trim();
    if (clean.length < 2) return;
    setRemoteSearching(true);
    setRemoteError(null);
    setHasSearchedRemote(true);
    try {
      const results = await searchRemotePlace(clean);
      setRemoteResults(results);
      if (results.length === 0) {
        setRemoteError('لم نجد نتائج مطابقة. جرّب كتابة اسم القرية مع اسم المحافظة أو الدولة (مثال: داريا سوريا).');
      }
    } catch {
      setRemoteError('تعذر الاتصال بخدمة البحث عن المواقع. تحقق من الإنترنت أو اختر من القائمة.');
    } finally {
      setRemoteSearching(false);
    }
  };

  if (!open) return null;

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/55 p-3 sm:p-5 backdrop-blur-[2px]"
      onClick={onClose}
    >
      <div
        className="flex max-h-[88vh] w-full max-w-3xl flex-col overflow-hidden rounded-2xl border border-[var(--accent-gold)]/55 bg-[var(--surface)] shadow-2xl"
        onClick={(e) => e.stopPropagation()}
      >
        {/* Header */}
        <div className="flex items-start justify-between gap-3 border-b border-[var(--hairline)] bg-[var(--surface-subtle)] px-5 py-4">
          <div>
            <h3 className="text-lg font-bold text-[var(--accent)]">اختر المدينة أو القرية لمواقيت الأذان</h3>
            <p className="mt-0.5 text-xs text-[var(--ink-muted)]">
              يشمل جميع المحافظات والمدن والنواحي في سوريا وكافة الدول العربية ({toArabicDigits(ARAB_CITY_PRESETS.length)} منطقة جاهزة + بحث عالمي لأي قرية)
            </p>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="إغلاق"
            className="rounded-lg p-1.5 text-[var(--ink-muted)] hover:bg-[var(--surface)] hover:text-[var(--ink)]"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* Search + GPS */}
        <div className="space-y-3 border-b border-[var(--hairline)] px-5 py-4">
          <div className="flex flex-col gap-2 sm:flex-row">
            <div className="relative flex-1">
              <Search className="pointer-events-none absolute right-3 top-1/2 h-4 w-4 -translate-y-1/2 text-[var(--ink-muted)]" />
              <input
                type="text"
                value={query}
                onChange={(e) => {
                  setQuery(e.target.value);
                  setHasSearchedRemote(false);
                  setRemoteError(null);
                }}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') handleRemoteSearch();
                }}
                placeholder="ابحث عن مدينة أو بلدة أو قرية (مثال: إدلب، دوما، القامشلي، جدة، الإسكندرية)..."
                className="w-full rounded-xl border border-[var(--hairline)] bg-[var(--surface-subtle)] py-2.5 pl-3 pr-10 text-sm text-[var(--ink)] outline-none focus:border-[var(--accent)]"
              />
            </div>

            <button
              type="button"
              onClick={handleRemoteSearch}
              disabled={remoteSearching || query.trim().length < 2}
              className="inline-flex items-center justify-center gap-1.5 whitespace-nowrap rounded-xl border border-[var(--accent)]/40 bg-[var(--accent-soft)] px-4 py-2.5 text-xs font-bold text-[var(--accent)] transition-colors hover:bg-[var(--accent)] hover:text-white disabled:opacity-45"
            >
              {remoteSearching ? <Loader2 className="h-4 w-4 animate-spin" /> : <Globe className="h-4 w-4" />}
              <span>بحث عن أي قرية</span>
            </button>

            <button
              type="button"
              onClick={() => {
                onUseGps();
                onClose();
              }}
              disabled={locating}
              className="inline-flex items-center justify-center gap-1.5 whitespace-nowrap rounded-xl bg-[var(--accent)] px-4 py-2.5 text-xs font-bold text-white transition-colors hover:bg-[var(--accent-hover)] disabled:opacity-50"
            >
              <LocateFixed className="h-4 w-4" />
              <span>{locating ? 'جاري...' : 'موقعي التلقائي'}</span>
            </button>
          </div>

          {/* Country Pills (hidden when searching) */}
          {!normalizedQ && (
            <div className="flex gap-1.5 overflow-x-auto pb-1">
              {ARAB_COUNTRIES.map((country) => {
                const active = selectedCountry === country.code;
                return (
                  <button
                    key={country.code}
                    type="button"
                    onClick={() => {
                      setSelectedCountry(country.code);
                      setSelectedGov('الكل');
                    }}
                    className={`shrink-0 whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-bold transition-colors ${
                      active
                        ? 'bg-[var(--accent)] text-white'
                        : 'bg-[var(--surface-subtle)] text-[var(--ink)] hover:bg-[var(--accent-soft)]'
                    }`}
                  >
                    {country.nameAr}
                  </button>
                );
              })}
            </div>
          )}

          {/* Syria Governorates Filter */}
          {!normalizedQ && selectedCountry === 'SY' && (
            <div className="flex flex-wrap gap-1.5 pt-1">
              {['الكل', ...SYRIA_GOVERNORATES].map((gov) => {
                const active = selectedGov === gov;
                return (
                  <button
                    key={gov}
                    type="button"
                    onClick={() => setSelectedGov(gov)}
                    className={`rounded-md border px-2.5 py-1 text-[11px] font-semibold transition-colors ${
                      active
                        ? 'border-[var(--accent-gold)] bg-[var(--accent-gold)] text-white'
                        : 'border-[var(--hairline)] bg-[var(--surface)] text-[var(--ink-muted)] hover:border-[var(--accent-gold)]/50 hover:text-[var(--ink)]'
                    }`}
                  >
                    {gov}
                  </button>
                );
              })}
            </div>
          )}
        </div>

        {/* Results */}
        <div className="flex-1 overflow-y-auto px-5 py-4 space-y-5">
          {/* Remote Geocoding Results */}
          {hasSearchedRemote && (
            <div className="space-y-2">
              <p className="text-xs font-bold text-[var(--accent-gold)]">نتائج البحث المباشر على الخريطة</p>
              {remoteError && (
                <p className="rounded-xl border border-[var(--accent-gold)]/40 bg-[var(--surface-subtle)] px-3 py-2 text-xs text-[var(--ink)]">
                  {remoteError}
                </p>
              )}
              {remoteResults.length > 0 && (
                <div className="grid gap-2 sm:grid-cols-2">
                  {remoteResults.map((place, idx) => (
                    <button
                      key={`${place.lat}-${place.lon}-${idx}`}
                      type="button"
                      onClick={() => {
                        onSelectCustomPlace(place);
                        onClose();
                      }}
                      className="flex items-start gap-2 rounded-xl border border-[var(--accent-gold)]/45 bg-[var(--surface-subtle)] px-3.5 py-2.5 text-right transition-colors hover:bg-[var(--accent-soft)]"
                    >
                      <MapPin className="mt-0.5 h-4 w-4 shrink-0 text-[var(--accent-gold)]" />
                      <div className="min-w-0">
                        <p className="truncate text-sm font-bold text-[var(--ink)]">{place.label}</p>
                        <p className="font-mono text-[10px] text-[var(--ink-muted)]">
                          {place.lat}, {place.lon}
                        </p>
                      </div>
                    </button>
                  ))}
                </div>
              )}
            </div>
          )}

          {/* Local Preset Cities */}
          <div>
            <div className="mb-2 flex items-center justify-between text-xs text-[var(--ink-muted)]">
              <span className="font-bold">
                {normalizedQ
                  ? `النتائج المطابقة (${toArabicDigits(filteredCities.length)})`
                  : `${ARAB_COUNTRIES.find((c) => c.code === selectedCountry)?.nameAr || ''}${selectedCountry === 'SY' && selectedGov !== 'الكل' ? ` — ${selectedGov}` : ''} (${toArabicDigits(filteredCities.length)})`}
              </span>
              {normalizedQ && filteredCities.length === 0 && (
                <span className="text-[var(--accent-gold)]">اضغط «بحث عن أي قرية» بالأعلى للعثور عليها</span>
              )}
            </div>

            {filteredCities.length === 0 ? (
              <div className="rounded-xl border border-[var(--hairline)] bg-[var(--surface-subtle)] p-6 text-center">
                <p className="text-sm text-[var(--ink-muted)]">
                  لم تظهر «{query}» في القائمة السريعة. يمكنك جلب إحداثياتها ومواقيت الأذان الدقيقة لها مباشرة!
                </p>
                <button
                  type="button"
                  onClick={handleRemoteSearch}
                  disabled={remoteSearching || query.trim().length < 2}
                  className="mt-3 inline-flex items-center gap-2 rounded-xl bg-[var(--accent)] px-4 py-2 text-xs font-bold text-white hover:bg-[var(--accent-hover)] disabled:opacity-50"
                >
                  {remoteSearching ? <Loader2 className="h-4 w-4 animate-spin" /> : <Globe className="h-4 w-4" />}
                  <span>ابحث عن «{query}» على الخريطة</span>
                </button>
              </div>
            ) : (
              <div className="grid grid-cols-2 gap-2 sm:grid-cols-3">
                {filteredCities.map((city) => {
                  const label = city.regionAr && city.regionAr !== city.nameAr
                    ? `${city.nameAr} (${city.regionAr})`
                    : city.nameAr;
                  const isCurrent = currentLabel.startsWith(city.nameAr) && currentLabel.includes(city.countryAr);
                  return (
                    <button
                      key={city.id}
                      type="button"
                      onClick={() => {
                        onSelectPreset(city);
                        onClose();
                      }}
                      className={`rounded-xl border px-3 py-2.5 text-right transition-colors ${
                        isCurrent
                          ? 'border-[var(--accent)] bg-[var(--accent-soft)] text-[var(--accent)]'
                          : 'border-[var(--hairline)] bg-[var(--surface)] text-[var(--ink)] hover:border-[var(--accent)]/45 hover:bg-[var(--surface-subtle)]'
                      }`}
                    >
                      <p className="truncate text-sm font-bold">{city.nameAr}</p>
                      <p className="truncate text-[11px] text-[var(--ink-muted)]">
                        {normalizedQ
                          ? `${city.regionAr ? `${city.regionAr} · ` : ''}${city.countryAr}`
                          : city.regionAr || label}
                      </p>
                    </button>
                  );
                })}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
