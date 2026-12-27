import { useMemo, useState } from 'react';
import JSZip from 'jszip';
import { Copy, Check, Download, FileCode2, FolderGit2 } from 'lucide-react';

// Dynamically bundle the real Android project files directly from disk with zero duplication
const rawFiles = import.meta.glob(
  [
    '/settings.gradle.kts',
    '/build.gradle.kts',
    '/gradle.properties',
    '/gradlew',
    '/gradlew.bat',
    '/README_ANDROID.md',
    '/gradle/libs.versions.toml',
    '/gradle/wrapper/gradle-wrapper.properties',
    '/app/build.gradle.kts',
    '/app/proguard-rules.pro',
    '/app/google-services.json',
    '/app/src/main/AndroidManifest.xml',
    '/app/src/main/res/**/*.xml',
    '/app/src/main/java/**/*.kt',
    '/.github/workflows/*.yml',
    '/public/index.html',
  ],
  { query: '?raw', import: 'default', eager: true }
) as Record<string, string>;

export function AndroidProjectExplorer() {
  const filePaths = useMemo(
    () =>
      Object.keys(rawFiles)
        .map((p) => p.replace(/^\//, ''))
        .sort((a, b) => {
          const priority = (p: string) => {
            if (p.startsWith('.github')) return 0;
            if (p === 'public/index.html') return 1;
            if (p.endsWith('gradle.kts') || p.endsWith('.toml') || p.endsWith('Manifest.xml')) return 2;
            return 3;
          };
          return priority(a) - priority(b) || a.localeCompare(b);
        }),
    []
  );

  const [selectedPath, setSelectedPath] = useState<string>(
    () => filePaths.find((p) => p.includes('build-and-deploy.yml')) || filePaths[0] || ''
  );
  const [copied, setCopied] = useState(false);
  const [zipping, setZipping] = useState(false);
  const [search, setSearch] = useState('');

  const filteredPaths = useMemo(() => {
    const q = search.trim().toLowerCase();
    if (!q) return filePaths;
    return filePaths.filter((p) => p.toLowerCase().includes(q));
  }, [filePaths, search]);

  const activeContent = selectedPath ? rawFiles[`/${selectedPath}`] || '' : '';

  const handleCopyFile = async () => {
    if (!activeContent) return;
    try {
      await navigator.clipboard.writeText(activeContent);
      setCopied(true);
      setTimeout(() => setCopied(false), 1800);
    } catch {
      // ignore
    }
  };

  const handleDownloadZip = async () => {
    setZipping(true);
    try {
      const zip = new JSZip();
      for (const relPath of filePaths) {
        zip.file(relPath, rawFiles[`/${relPath}`]);
      }
      zip.file('public/downloads/.gitkeep', '# GitHub Actions places AlQuranAlKareem.apk here\n');
      const blob = await zip.generateAsync({ type: 'blob' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'AlQuranAlKareem-Android-Project.zip';
      a.click();
      URL.revokeObjectURL(url);
    } finally {
      setZipping(false);
    }
  };

  return (
    <section id="project-files" className="border-t border-[var(--hairline)] py-14">
      <div className="mx-auto max-w-6xl px-5">
        <div className="flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
          <div>
            <p className="text-xs font-semibold text-[var(--accent-gold)]">03. هيكل مشروع الأندرويد الكامل</p>
            <h2 className="mt-1 text-2xl font-bold text-[var(--ink)] sm:text-3xl">
              جاهز للتصدير والبناء التلقائي على GitHub
            </h2>
            <p className="mt-1.5 text-sm text-[var(--ink-muted)]">
              يحتوي المشروع على {filePaths.length} ملفاً فعلياً (Kotlin + Jetpack Compose + Room + Media3 + GitHub Actions + صفحة تحميل APK).
            </p>
          </div>

          <button
            type="button"
            onClick={handleDownloadZip}
            disabled={zipping}
            className="inline-flex items-center gap-2 self-start whitespace-nowrap rounded-xl bg-[var(--accent)] px-5 py-3 text-sm font-semibold text-white transition-colors hover:bg-[var(--accent-hover)] disabled:opacity-60 md:self-auto"
          >
            <Download className="h-4 w-4" />
            <span>{zipping ? 'جاري تجهيز الملف...' : 'تنزيل مشروع الأندرويد (ZIP)'}</span>
          </button>
        </div>

        <div className="mt-6 grid overflow-hidden rounded-2xl border border-[var(--hairline)] bg-[var(--surface)] lg:grid-cols-12">
          {/* File list */}
          <div className="border-b border-[var(--hairline)] lg:col-span-4 lg:border-b-0 lg:border-l">
            <div className="border-b border-[var(--hairline)] p-3">
              <div className="mb-2 flex items-center gap-2 text-xs font-semibold text-[var(--ink-muted)]">
                <FolderGit2 className="h-3.5 w-3.5 text-[var(--accent)]" />
                <span>ملفات المشروع ({filteredPaths.length})</span>
              </div>
              <input
                type="search"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder="ابحث باسم الملف..."
                className="w-full rounded-lg border border-[var(--hairline)] bg-[var(--surface-subtle)] px-3 py-1.5 text-xs text-[var(--ink)] outline-none focus:border-[var(--accent)]"
              />
            </div>

            <div className="max-h-[420px] overflow-y-auto p-2" dir="ltr">
              {filteredPaths.map((p) => {
                const isSelected = p === selectedPath;
                return (
                  <button
                    key={p}
                    type="button"
                    onClick={() => setSelectedPath(p)}
                    className={`flex w-full items-center gap-2 rounded-lg px-2.5 py-1.5 text-left text-xs font-mono-code transition-colors ${
                      isSelected
                        ? 'bg-[var(--accent-soft)] font-semibold text-[var(--accent)]'
                        : 'text-[var(--ink-muted)] hover:bg-[var(--surface-subtle)] hover:text-[var(--ink)]'
                    }`}
                  >
                    <FileCode2 className="h-3.5 w-3.5 shrink-0" />
                    <span className="truncate">{p}</span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Code preview */}
          <div className="flex flex-col lg:col-span-8">
            <div className="flex items-center justify-between gap-2 border-b border-[var(--hairline)] bg-[var(--surface-subtle)] px-4 py-2.5" dir="ltr">
              <span className="truncate text-xs font-mono-code font-semibold text-[var(--ink)]">
                {selectedPath}
              </span>
              <button
                type="button"
                onClick={handleCopyFile}
                className="inline-flex shrink-0 items-center gap-1.5 rounded-md border border-[var(--hairline)] bg-[var(--surface)] px-2.5 py-1 text-xs font-medium text-[var(--ink)] hover:bg-[var(--accent-soft)]"
              >
                {copied ? <Check className="h-3.5 w-3.5 text-[var(--accent)]" /> : <Copy className="h-3.5 w-3.5" />}
                <span>{copied ? 'Copied' : 'Copy'}</span>
              </button>
            </div>

            <pre
              dir="ltr"
              className="max-h-[430px] flex-1 overflow-auto bg-[#111512] p-4 text-[12px] leading-6 text-[#e8ece8] font-mono-code"
            >
              <code>{activeContent}</code>
            </pre>
          </div>
        </div>
      </div>
    </section>
  );
}
