import JSZip from 'jszip';

const rawTextModules = import.meta.glob(
  [
    '/android/**/*.{java,xml,kts,properties,pro,md,txt}',
    '/android/gradlew',
    '/.github/workflows/*.yml',
  ],
  { query: '?raw', import: 'default', eager: true }
) as Record<string, string>;

const fontAssetModules = import.meta.glob('/android/app/src/main/res/font/*.ttf', {
  query: '?url',
  import: 'default',
  eager: true,
}) as Record<string, string>;

export interface AndroidFileEntry {
  path: string;
  name: string;
  category: 'java' | 'xml' | 'gradle' | 'workflow' | 'docs';
  content: string;
}

export function getAndroidProjectFiles(): AndroidFileEntry[] {
  return Object.entries(rawTextModules)
    .map(([fullPath, content]) => {
      const cleanPath = fullPath.replace(/^\//, '');
      const name = cleanPath.split('/').pop() || cleanPath;
      let category: AndroidFileEntry['category'] = 'docs';
      if (cleanPath.endsWith('.java')) category = 'java';
      else if (cleanPath.endsWith('.xml')) category = 'xml';
      else if (cleanPath.endsWith('.kts') || cleanPath.endsWith('.properties') || cleanPath.endsWith('.pro') || name === 'gradlew') category = 'gradle';
      else if (cleanPath.includes('.github/workflows')) category = 'workflow';

      return {
        path: cleanPath,
        name,
        category,
        content: typeof content === 'string' ? content : String(content),
      };
    })
    .sort((a, b) => a.path.localeCompare(b.path));
}

function buildWavBuffer(samples: Float32Array, sampleRate = 22050): Uint8Array {
  const numSamples = samples.length;
  const buf = new ArrayBuffer(44 + numSamples * 2);
  const view = new DataView(buf);
  const writeStr = (offset: number, s: string) => {
    for (let i = 0; i < s.length; i++) view.setUint8(offset + i, s.charCodeAt(i));
  };
  writeStr(0, 'RIFF');
  view.setUint32(4, 36 + numSamples * 2, true);
  writeStr(8, 'WAVE');
  writeStr(12, 'fmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true);
  view.setUint16(22, 1, true);
  view.setUint32(24, sampleRate, true);
  view.setUint32(28, sampleRate * 2, true);
  view.setUint16(32, 2, true);
  view.setUint16(34, 16, true);
  writeStr(36, 'data');
  view.setUint32(40, numSamples * 2, true);
  for (let i = 0; i < numSamples; i++) {
    const s = Math.max(-1, Math.min(1, samples[i]));
    view.setInt16(44 + i * 2, Math.round(s * 32767), true);
  }
  return new Uint8Array(buf);
}

function synthSamples(dur: number, fn: (t: number) => number, sr = 22050): Float32Array {
  const n = Math.floor(dur * sr);
  const out = new Float32Array(n);
  for (let i = 0; i < n; i++) out[i] = fn(i / sr);
  return out;
}

const env = (t: number, a: number, d: number) => (t < a ? t / a : Math.exp(-(t - a) * d));

export async function exportAndroidProjectZip(): Promise<void> {
  const zip = new JSZip();
  const files = getAndroidProjectFiles();

  for (const file of files) {
    zip.file(file.path, file.content);
  }

  // Add synthesized WAV files in res/raw/
  const rawBase = 'android/app/src/main/res/raw/';
  const wavDefs: Array<[string, Float32Array]> = [
    ['crimson_sent.wav', synthSamples(0.14, (t) => Math.sin(2 * Math.PI * (420 + 600 * t) * t) * 0.55 * env(t, 0.005, 22))],
    ['crimson_received_chat.wav', synthSamples(0.18, (t) => (Math.sin(2 * Math.PI * 880 * t) * 0.5 + Math.sin(2 * Math.PI * 1320 * t) * 0.25) * env(t, 0.006, 18))],
    ['crimson_received_notif.wav', synthSamples(0.32, (t) => Math.sin(2 * Math.PI * (t < 0.11 ? 784 : 1046.5) * t) * 0.55 * env(t < 0.11 ? t : t - 0.11, 0.006, 14))],
    ['crimson_join.wav', synthSamples(0.36, (t) => Math.sin(2 * Math.PI * (t < 0.12 ? 523.25 : t < 0.24 ? 659.25 : 783.99) * t) * 0.55 * env(t % 0.12, 0.005, 14))],
    ['crimson_leave.wav', synthSamples(0.3, (t) => Math.sin(2 * Math.PI * (t < 0.14 ? 587.33 : 440) * t) * 0.45 * env(t < 0.14 ? t : t - 0.14, 0.008, 13))],
    ['crimson_reaction.wav', synthSamples(0.08, (t) => Math.sin(2 * Math.PI * (950 + 500 * t) * t) * 0.55 * env(t, 0.002, 40))],
    ['crimson_rec_start.wav', synthSamples(0.1, (t) => Math.sin(2 * Math.PI * (660 + 440 * t) * t) * 0.5 * env(t, 0.003, 28))],
    ['crimson_rec_stop.wav', synthSamples(0.1, (t) => Math.sin(2 * Math.PI * (880 - 380 * t) * t) * 0.5 * env(t, 0.003, 28))],
    ['crimson_error.wav', synthSamples(0.32, (t) => Math.sin(2 * Math.PI * 220 * t) * 0.45 * env(t < 0.15 ? t : t - 0.15, 0.005, 16))],
    ['minimal_sent.wav', synthSamples(0.08, (t) => Math.sin(2 * Math.PI * 620 * t) * 0.4 * env(t, 0.003, 38))],
    ['minimal_received_chat.wav', synthSamples(0.1, (t) => Math.sin(2 * Math.PI * 988 * t) * 0.4 * env(t, 0.004, 30))],
    ['minimal_received_notif.wav', synthSamples(0.18, (t) => Math.sin(2 * Math.PI * 1174 * t) * 0.45 * env(t, 0.005, 18))],
    ['retro_sent.wav', synthSamples(0.11, (t) => (Math.sin(2 * Math.PI * (t < 0.05 ? 440 : 660) * t) >= 0 ? 0.35 : -0.35) * env(t, 0.002, 22))],
    ['retro_received_chat.wav', synthSamples(0.14, (t) => (Math.sin(2 * Math.PI * (t < 0.07 ? 587 : 880) * t) >= 0 ? 0.35 : -0.35) * env(t, 0.002, 18))],
    ['retro_received_notif.wav', synthSamples(0.24, (t) => (Math.sin(2 * Math.PI * (t < 0.08 ? 523 : t < 0.16 ? 659 : 1046) * t) >= 0 ? 0.35 : -0.35) * env(t % 0.08, 0.002, 16))],
  ];

  for (const [name, samples] of wavDefs) {
    zip.file(rawBase + name, buildWavBuffer(samples));
  }

  for (const [fontPath, assetUrl] of Object.entries(fontAssetModules)) {
    try {
      const resp = await fetch(assetUrl);
      if (resp.ok) {
        const buf = await resp.arrayBuffer();
        zip.file(fontPath.replace(/^\//, ''), buf);
      }
    } catch {
      // Ignore if offline font fetch fails
    }
  }

  const blob = await zip.generateAsync({ type: 'blob' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = 'DEA-Labs-Land-Chat-Android.zip';
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}
