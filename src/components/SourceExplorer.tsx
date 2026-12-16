import { useMemo, useState } from 'react';
import { Check, Copy, FileCode2, Search } from 'lucide-react';
import { AndroidFileEntry, getAndroidProjectFiles } from '../utils/androidProjectExporter';

export function SourceExplorer() {
  const files = useMemo(() => getAndroidProjectFiles(), []);
  const [filter, setFilter] = useState<'all' | AndroidFileEntry['category']>('all');
  const [query, setQuery] = useState('');
  const [selectedPath, setSelectedPath] = useState<string>(
    () => files.find((f) => f.path.endsWith('ChatActivity.java'))?.path || files[0]?.path || ''
  );
  const [copied, setCopied] = useState(false);

  const filtered = useMemo(() => {
    return files.filter((f) => {
      if (filter !== 'all' && f.category !== filter) return false;
      if (query.trim() && !f.path.toLowerCase().includes(query.toLowerCase())) return false;
      return true;
    });
  }, [files, filter, query]);

  const activeFile = files.find((f) => f.path === selectedPath) || filtered[0];

  const handleCopy = () => {
    if (!activeFile) return;
    navigator.clipboard.writeText(activeFile.content).catch(() => {});
    setCopied(true);
    setTimeout(() => setCopied(false), 1600);
  };

  return (
    <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
      {/* File Tree Sidebar */}
      <div className="lg:col-span-4 rounded-2xl bg-[#150D10] border border-[#2A1A1F] flex flex-col overflow-hidden max-h-[680px]">
        <div className="p-4 border-b border-[#2A1A1F] space-y-3">
          <div className="relative">
            <Search className="w-4 h-4 text-[#9A7F86] absolute left-3 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={query}
              onChange={(e) => setQuery(e.target.value)}
              placeholder="Filter Java, XML, Gradle, YAML..."
              className="w-full bg-[#0B0709] border border-[#2A1A1F] rounded-xl pl-9 pr-3 py-2 text-sm text-[#F4DADF] placeholder:text-[#9A7F86] focus:outline-none focus:border-[#E11D48]"
            />
          </div>
          <div className="flex flex-wrap gap-1.5">
            {(['all', 'java', 'xml', 'gradle', 'workflow'] as const).map((cat) => (
              <button
                key={cat}
                onClick={() => setFilter(cat)}
                className={`px-3 py-1 rounded-lg text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                  filter === cat
                    ? 'bg-[#E11D48] text-white'
                    : 'bg-[#1E1216] text-[#9A7F86] hover:text-white'
                }`}
              >
                {cat === 'all' ? `All (${files.length})` : cat.toUpperCase()}
              </button>
            ))}
          </div>
        </div>

        <div className="flex-1 overflow-y-auto p-2 space-y-0.5 no-scrollbar">
          {filtered.map((file) => {
            const active = activeFile?.path === file.path;
            return (
              <button
                key={file.path}
                onClick={() => setSelectedPath(file.path)}
                className={`w-full text-left px-3 py-2 rounded-xl transition-colors flex items-center gap-2.5 ${
                  active
                    ? 'bg-[#E11D48]/15 text-white border border-[#E11D48]/40'
                    : 'text-[#F4DADF]/80 hover:bg-[#1E1216]'
                }`}
              >
                <FileCode2 className={`w-4 h-4 shrink-0 ${active ? 'text-[#FF3B5C]' : 'text-[#9A7F86]'}`} />
                <div className="min-w-0 flex-1">
                  <div className="text-xs font-medium truncate">{file.name}</div>
                  <div className="text-[11px] font-mono-jb text-[#9A7F86] truncate">{file.path}</div>
                </div>
              </button>
            );
          })}
        </div>
      </div>

      {/* Code Viewer */}
      <div className="lg:col-span-8 rounded-2xl bg-[#150D10] border border-[#2A1A1F] flex flex-col overflow-hidden max-h-[680px]">
        {activeFile ? (
          <>
            <div className="px-5 py-3.5 border-b border-[#2A1A1F] flex items-center justify-between gap-4">
              <div className="min-w-0">
                <div className="font-sora text-sm font-semibold text-white truncate">{activeFile.name}</div>
                <div className="font-mono-jb text-xs text-[#9A7F86] truncate">{activeFile.path}</div>
              </div>
              <button
                onClick={handleCopy}
                className="px-3.5 py-1.5 rounded-lg bg-[#1E1216] border border-[#2A1A1F] hover:border-[#E11D48] text-xs font-medium text-[#F4DADF] flex items-center gap-1.5 transition-colors whitespace-nowrap shrink-0"
              >
                {copied ? <Check className="w-3.5 h-3.5 text-[#10B981]" /> : <Copy className="w-3.5 h-3.5" />}
                {copied ? 'Copied' : 'Copy File'}
              </button>
            </div>
            <pre className="flex-1 overflow-auto p-5 text-xs leading-relaxed font-mono-jb text-[#F4DADF] bg-[#0B0709] no-scrollbar">
              <code>{activeFile.content}</code>
            </pre>
          </>
        ) : (
          <div className="p-8 text-sm text-[#9A7F86]">No matching files found.</div>
        )}
      </div>
    </div>
  );
}
