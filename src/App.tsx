import { useCallback, useMemo, useState } from 'react';
import {
  Activity,
  Cpu,
  Database,
  Download,
  FolderGit2,
  Lock,
  MessageSquare,
  Radio,
  Shield,
  Volume2,
  Wifi,
} from 'lucide-react';
import { AndroidSimulator } from './components/AndroidSimulator';
import { SourceExplorer } from './components/SourceExplorer';
import { SoundEvent, webSoundEngine } from './audio/webSoundEngine';
import {
  ScreenId,
  SimMessage,
  SimPacketLog,
  SimPeer,
  SimRoom,
  SimSettings,
} from './types/simulator';
import { exportAndroidProjectZip, getAndroidProjectFiles } from './utils/androidProjectExporter';

type WorkspaceSection = 'simulator' | 'architecture' | 'source' | 'workflows';

const INITIAL_PEERS: SimPeer[] = [
  {
    id: 'peer-zara',
    name: 'Zara K.',
    avatar: '🦊',
    color: '#FF3B5C',
    about: 'On Hotspot · Redmi Note 13',
    online: true,
    muted: false,
    blocked: false,
  },
  {
    id: 'peer-tariq',
    name: 'Tariq M.',
    avatar: '🐺',
    color: '#38BDF8',
    about: 'Pixel 8 · Port 5000',
    online: true,
    muted: false,
    blocked: false,
  },
  {
    id: 'peer-ali',
    name: 'Ali R.',
    avatar: '⚡',
    color: '#34D399',
    about: 'Galaxy S24 · AES Ready',
    online: true,
    muted: false,
    blocked: false,
  },
];

const INITIAL_ROOMS: SimRoom[] = [
  {
    id: 'room-482910',
    name: 'Crimson War Room',
    code: '482910',
    hostIp: '192.168.43.1',
    port: 5000,
    passwordProtected: true,
    isHostedByMe: true,
    lastMessage: 'All nodes synced over Wi-Fi Hotspot without internet',
    lastTime: '14:22',
    unread: 0,
    pinned: true,
    archived: false,
    avatar: '🔥',
  },
  {
    id: 'room-193402',
    name: 'Campus Lab Mesh',
    code: '193402',
    hostIp: '192.168.1.44',
    port: 5000,
    passwordProtected: false,
    lastMessage: 'Tariq shared LAN_Specs_v2.pdf',
    lastTime: '12:05',
    unread: 2,
    pinned: false,
    archived: false,
    avatar: '📡',
  },
];

const INITIAL_MESSAGES: SimMessage[] = [
  {
    id: 'm1',
    roomId: 'room-482910',
    senderId: 'sys',
    senderName: 'System',
    senderColor: '#9A7F86',
    type: 'system',
    content: 'Zara K. joined via LAN (192.168.43.18)',
    time: '14:18',
    isMine: false,
    status: 3,
    reactions: {},
  },
  {
    id: 'm2',
    roomId: 'room-482910',
    senderId: 'peer-zara',
    senderName: 'Zara K.',
    senderColor: '#FF3B5C',
    type: 'message',
    content: 'Zero cellular signal here, yet ServerSocket on Port 5000 connected in 12ms.',
    time: '14:19',
    isMine: false,
    status: 3,
    pinned: true,
    reactions: { '🔥': ['You', 'Tariq M.'], '❤️': ['Ali R.'] },
  },
  {
    id: 'm3',
    roomId: 'room-482910',
    senderId: 'me',
    senderName: 'You',
    senderColor: '#FF3B5C',
    type: 'message',
    content: 'AES-256-GCM encryption is active with the room password. Try sending a voice note or sticker!',
    time: '14:21',
    isMine: true,
    status: 3,
    replyTo: {
      sender: 'Zara K.',
      text: 'Zero cellular signal here, yet ServerSocket on Port 5000 connected in 12ms.',
    },
    reactions: { '👍': ['Zara K.'] },
  },
  {
    id: 'm4',
    roomId: 'room-482910',
    senderId: 'peer-tariq',
    senderName: 'Tariq M.',
    senderColor: '#38BDF8',
    type: 'voice',
    content: 'Voice note (4s)',
    voiceDurationSec: 4,
    time: '14:22',
    isMine: false,
    status: 3,
    reactions: {},
  },
];

export default function App() {
  const [section, setSection] = useState<WorkspaceSection>('simulator');
  const [screen, setScreen] = useState<ScreenId>('chat');
  const [exporting, setExporting] = useState(false);

  const [settings, setSettings] = useState<SimSettings>({
    theme: 'dark',
    wallpaper: 0,
    fontSize: 15,
    soundEnabled: true,
    soundVolume: 0.85,
    soundPack: 'crimson',
    vibrationEnabled: true,
    readReceipts: true,
    appLockEnabled: false,
    appLockPin: '2026',
    disappearingLabel: 'Off',
  });

  const [rooms, setRooms] = useState<SimRoom[]>(INITIAL_ROOMS);
  const [activeRoomId, setActiveRoomId] = useState<string>('room-482910');
  const [messages, setMessages] = useState<SimMessage[]>(INITIAL_MESSAGES);
  const [peers, setPeers] = useState<SimPeer[]>(INITIAL_PEERS);
  const [typingPeer, setTypingPeer] = useState<string | null>(null);
  const [connectionState, setConnectionState] = useState<'Connected' | 'Waiting' | 'Reconnecting'>('Connected');
  const [isHosting, setIsHosting] = useState<boolean>(true);
  const [userProfile, setUserProfile] = useState({
    name: 'Dev Host',
    about: 'On LAN · Offline & Encrypted',
    avatar: '🦊',
    accent: '#E11D48',
  });

  const [packetLogs, setPacketLogs] = useState<SimPacketLog[]>([
    {
      id: 'p0',
      direction: 'IN',
      timestamp: '14:22:08',
      json: '{"type":"voice","sender":"Tariq M.","senderId":"peer-tariq","content":"voice_4s.m4a","time":1765884128,"messageId":"m4"}',
    },
  ]);

  const projectFiles = useMemo(() => getAndroidProjectFiles(), []);

  const playSound = useCallback(
    (ev: SoundEvent) => {
      webSoundEngine.play(ev, settings.soundPack, settings.soundVolume, settings.soundEnabled);
    },
    [settings.soundPack, settings.soundVolume, settings.soundEnabled]
  );

  const emitPacket = useCallback(
    (type: string, content: string, extra?: Record<string, string>) => {
      const pkt = {
        type,
        sender: userProfile.name,
        senderId: 'peer-local',
        content,
        time: Date.now(),
        messageId: extra?.messageId || 'msg-' + Date.now(),
        ...(extra?.replyTo ? { replyTo: extra.replyTo } : {}),
      };
      setPacketLogs((prev) => [
        {
          id: 'pkt-' + Date.now() + Math.random(),
          direction: 'OUT',
          timestamp: new Date().toLocaleTimeString(),
          json: JSON.stringify(pkt),
        },
        ...prev.slice(0, 14),
      ]);
    },
    [userProfile.name]
  );

  const simulateIncomingPeerMessage = (peerIdx: number) => {
    const peer = peers[peerIdx % peers.length];
    if (!peer || peer.blocked) return;
    const samples = [
      'Ping check: 8ms across local hotspot! 🔥',
      '@Dev Host did you push the latest APK workflow?',
      'Receiving encrypted packets cleanly on Room DB.',
    ];
    const body = samples[Math.floor(Math.random() * samples.length)];
    const msgId = 'in-' + Date.now();
    const newMsg: SimMessage = {
      id: msgId,
      roomId: activeRoomId,
      senderId: peer.id,
      senderName: peer.name,
      senderColor: peer.color,
      type: 'message',
      content: body,
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      isMine: false,
      status: 3,
      reactions: {},
    };
    setMessages((prev) => [...prev, newMsg]);
    setPacketLogs((prev) => [
      {
        id: 'pkt-' + Date.now(),
        direction: 'IN',
        timestamp: new Date().toLocaleTimeString(),
        json: JSON.stringify({
          type: 'message',
          sender: peer.name,
          senderId: peer.id,
          content: body,
          time: Date.now(),
          messageId: msgId,
        }),
      },
      ...prev.slice(0, 14),
    ]);
    playSound(screen === 'chat' ? 'received_chat' : 'received_notif');
  };

  const simulateTyping = () => {
    setTypingPeer('Zara K.');
    setPacketLogs((prev) => [
      {
        id: 'pkt-' + Date.now(),
        direction: 'IN',
        timestamp: new Date().toLocaleTimeString(),
        json: JSON.stringify({ type: 'typing', sender: 'Zara K.', senderId: 'peer-zara', content: '1', time: Date.now() }),
      },
      ...prev.slice(0, 14),
    ]);
    setTimeout(() => setTypingPeer(null), 2600);
  };

  const simulateDisconnectReconnect = () => {
    setConnectionState('Waiting');
    playSound('error');
    setTimeout(() => setConnectionState('Reconnecting'), 1200);
    setTimeout(() => {
      setConnectionState('Connected');
      playSound('join');
    }, 2600);
  };

  const handleExportZip = async () => {
    setExporting(true);
    try {
      await exportAndroidProjectZip();
    } finally {
      setExporting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#0B0709] text-[#F4DADF] flex flex-col">
      {/* 3-Zone Top Bar Contract */}
      <header className="sticky top-0 z-40 border-b border-[#2A1A1F] bg-[#0B0709]/90 backdrop-blur-md">
        <div className="max-w-7xl mx-auto px-6 h-16 flex items-center justify-between gap-8">
          <a
            href="#top"
            onClick={(e) => {
              e.preventDefault();
              setSection('simulator');
            }}
            className="font-sora font-bold text-lg tracking-tight text-white whitespace-nowrap shrink-0"
          >
            DEA Labs Land Chat
          </a>

          <nav className="hidden md:flex items-center gap-7 text-sm font-medium text-[#9A7F86]">
            {(
              [
                ['simulator', 'Simulator'],
                ['architecture', 'Architecture'],
                ['source', 'Source Explorer'],
                ['workflows', 'Workflows'],
              ] as Array<[WorkspaceSection, string]>
            ).map(([key, label]) => (
              <button
                key={key}
                onClick={() => setSection(key)}
                className={`whitespace-nowrap shrink-0 py-1 transition-colors border-b-2 ${
                  section === key
                    ? 'text-white border-[#E11D48]'
                    : 'border-transparent hover:text-white'
                }`}
              >
                {label}
              </button>
            ))}
          </nav>

          <button
            onClick={handleExportZip}
            disabled={exporting}
            className="px-4 py-2 rounded-full crimson-gradient crimson-glow text-xs font-sora font-semibold text-white flex items-center gap-2 whitespace-nowrap shrink-0 active:scale-95 transition-transform disabled:opacity-60"
          >
            <Download className="w-3.5 h-3.5" />
            {exporting ? 'Packaging…' : 'Export Android ZIP'}
          </button>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-6 py-8">
        {section === 'simulator' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
            {/* Dominant Anchor: Interactive Android Device Simulator */}
            <div className="lg:col-span-5 flex flex-col items-center">
              <AndroidSimulator
                screen={screen}
                setScreen={setScreen}
                settings={settings}
                setSettings={setSettings}
                rooms={rooms}
                setRooms={setRooms}
                activeRoomId={activeRoomId}
                setActiveRoomId={setActiveRoomId}
                messages={messages}
                setMessages={setMessages}
                peers={peers}
                setPeers={setPeers}
                typingPeer={typingPeer}
                connectionState={connectionState}
                isHosting={isHosting}
                setIsHosting={setIsHosting}
                userProfile={userProfile}
                setUserProfile={setUserProfile}
                onEmitPacket={emitPacket}
                onPlaySound={playSound}
              />
            </div>

            {/* Right Studio Console: Screen Switcher, Peer Event Triggers & Live LAN Packet Monitor */}
            <div className="lg:col-span-7 space-y-6">
              <div>
                <h1 className="font-sora font-bold text-3xl text-white tracking-tight text-balance">
                  Crimson Noir Android LAN Chat
                </h1>
                <p className="mt-2 text-sm text-[#9A7F86] max-w-2xl leading-relaxed">
                  Complete Java 17 + XML Material Components application (`com.dealabs.landchat`, Min SDK 24, Target SDK 34). Test all 9 screens, synthesized SoundPool audio packs, AES-256 LAN encryption, and live JSON socket frames below, or export the full Android Studio project.
                </p>
                <div className="mt-3 flex flex-wrap items-center gap-2 text-xs font-mono-jb text-[#9A7F86]">
                  <span>{projectFiles.length} Source Files</span>
                  <span aria-hidden="true">·</span>
                  <span>15 Custom WAV Sounds</span>
                  <span aria-hidden="true">·</span>
                  <span>ServerSocket :5000</span>
                  <span aria-hidden="true">·</span>
                  <span>Room Persistence</span>
                </div>
              </div>

              {/* Screen Navigator */}
              <div className="rounded-2xl bg-[#150D10] border border-[#2A1A1F] p-5 space-y-3">
                <div className="font-sora font-semibold text-sm text-white">Jump to Android Screen</div>
                <div className="flex flex-wrap gap-2">
                  {(
                    [
                      ['splash', '1. Splash'],
                      ['onboarding', '2. Onboarding'],
                      ['profile', '3. Profile Setup'],
                      ['home', '4. Home'],
                      ['host', '5. Host Room'],
                      ['join', '6. Join & Radar'],
                      ['chat', '7. Chat Showpiece'],
                      ['settings', '8. Settings'],
                      ['applock', '9. App Lock'],
                    ] as Array<[ScreenId, string]>
                  ).map(([id, label]) => (
                    <button
                      key={id}
                      onClick={() => setScreen(id)}
                      className={`px-3.5 py-2 rounded-xl text-xs font-medium transition-colors whitespace-nowrap shrink-0 ${
                        screen === id
                          ? 'crimson-gradient text-white crimson-glow'
                          : 'bg-[#1E1216] border border-[#2A1A1F] text-[#F4DADF] hover:border-[#E11D48]'
                      }`}
                    >
                      {label}
                    </button>
                  ))}
                </div>
              </div>

              {/* Live LAN Event Simulator */}
              <div className="rounded-2xl bg-[#150D10] border border-[#2A1A1F] p-5 space-y-4">
                <div className="flex items-center justify-between gap-4">
                  <div className="font-sora font-semibold text-sm text-white">Simulate LAN Peer Events</div>
                  <span className="font-mono-jb text-xs text-[#9A7F86]">
                    SoundPack: {settings.soundPack}
                  </span>
                </div>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                  <button
                    onClick={() => simulateIncomingPeerMessage(0)}
                    className="px-3.5 py-2.5 rounded-xl bg-[#1E1216] border border-[#2A1A1F] hover:border-[#E11D48] text-xs font-medium text-left flex items-center gap-2 transition-colors"
                  >
                    <MessageSquare className="w-4 h-4 text-[#FF3B5C] shrink-0" />
                    <span>Incoming Peer Msg</span>
                  </button>
                  <button
                    onClick={simulateTyping}
                    className="px-3.5 py-2.5 rounded-xl bg-[#1E1216] border border-[#2A1A1F] hover:border-[#E11D48] text-xs font-medium text-left flex items-center gap-2 transition-colors"
                  >
                    <Activity className="w-4 h-4 text-[#FF3B5C] shrink-0" />
                    <span>Trigger Typing…</span>
                  </button>
                  <button
                    onClick={() => {
                      playSound('join');
                      setMessages((prev) => [
                        ...prev,
                        {
                          id: 'sys-' + Date.now(),
                          roomId: activeRoomId,
                          senderId: 'sys',
                          senderName: 'System',
                          senderColor: '#9A7F86',
                          type: 'system',
                          content: 'Maya joined via Hotspot (192.168.43.29)',
                          time: 'Now',
                          isMine: false,
                          status: 3,
                          reactions: {},
                        },
                      ]);
                    }}
                    className="px-3.5 py-2.5 rounded-xl bg-[#1E1216] border border-[#2A1A1F] hover:border-[#E11D48] text-xs font-medium text-left flex items-center gap-2 transition-colors"
                  >
                    <Radio className="w-4 h-4 text-[#10B981] shrink-0" />
                    <span>Peer Joined</span>
                  </button>
                  <button
                    onClick={simulateDisconnectReconnect}
                    className="px-3.5 py-2.5 rounded-xl bg-[#1E1216] border border-[#2A1A1F] hover:border-[#E11D48] text-xs font-medium text-left flex items-center gap-2 transition-colors"
                  >
                    <Wifi className="w-4 h-4 text-[#F59E0B] shrink-0" />
                    <span>Test Auto-Reconnect</span>
                  </button>
                  <button
                    onClick={() =>
                      setSettings((s) => ({
                        ...s,
                        theme: s.theme === 'dark' ? 'amoled' : s.theme === 'amoled' ? 'light' : 'dark',
                      }))
                    }
                    className="px-3.5 py-2.5 rounded-xl bg-[#1E1216] border border-[#2A1A1F] hover:border-[#E11D48] text-xs font-medium text-left flex items-center gap-2 transition-colors"
                  >
                    <Shield className="w-4 h-4 text-[#FF3B5C] shrink-0" />
                    <span>Theme: {settings.theme}</span>
                  </button>
                  <button
                    onClick={() =>
                      setSettings((s) => ({ ...s, wallpaper: (s.wallpaper + 1) % 5 }))
                    }
                    className="px-3.5 py-2.5 rounded-xl bg-[#1E1216] border border-[#2A1A1F] hover:border-[#E11D48] text-xs font-medium text-left flex items-center gap-2 transition-colors"
                  >
                    <Volume2 className="w-4 h-4 text-[#FF3B5C] shrink-0" />
                    <span>Cycle Wallpaper ({settings.wallpaper + 1}/5)</span>
                  </button>
                </div>
              </div>

              {/* Live JSON LAN Protocol Inspector */}
              <div className="rounded-2xl bg-[#150D10] border border-[#2A1A1F] overflow-hidden">
                <div className="px-5 py-3.5 border-b border-[#2A1A1F] flex items-center justify-between">
                  <div className="font-sora font-semibold text-sm text-white">
                    Live LAN JSON Protocol Stream
                  </div>
                  <span className="font-mono-jb text-xs text-[#9A7F86]">Port 5000 · AES-256-GCM</span>
                </div>
                <div className="p-4 space-y-2 max-h-64 overflow-y-auto bg-[#0B0709] no-scrollbar">
                  {packetLogs.map((log) => (
                    <div key={log.id} className="text-[11px] font-mono-jb leading-relaxed border-b border-[#2A1A1F]/60 pb-2">
                      <span className={log.direction === 'OUT' ? 'text-[#FF3B5C]' : 'text-[#10B981]'}>
                        [{log.direction}]
                      </span>{' '}
                      <span className="text-[#9A7F86]">{log.timestamp}</span>{' '}
                      <span className="text-[#F4DADF] break-all">{log.json}</span>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        )}

        {section === 'architecture' && (
          <div className="space-y-8">
            <div className="max-w-2xl">
              <h1 className="font-sora font-bold text-3xl text-white">Android Architecture &amp; Design Tokens</h1>
              <p className="mt-2 text-sm text-[#9A7F86]">
                Every module is implemented in Java 17 and Android XML (Material Components 1.12.0) under package <span className="font-mono-jb text-[#F4DADF]">com.dealabs.landchat</span>.
              </p>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
              {[
                {
                  icon: Wifi,
                  title: 'TCP Socket & NSD Discovery',
                  body: 'LanHostServer binds ServerSocket(5000) with per-peer threads, group relay, private 1-on-1 routing, and Kick/Mute controls. NsdDiscoveryManager combines NSD (_dealabschat._tcp.) with UDP port 5001 beacons for Hotspot compatibility.',
                },
                {
                  icon: Lock,
                  title: 'PBKDF2 + AES-256-GCM',
                  body: 'CryptoUtils derives a 256-bit AES key from optional room passwords using 12,000 PBKDF2WithHmacSHA256 iterations and unique 12-byte GCM IVs per LAN packet.',
                },
                {
                  icon: Database,
                  title: 'Room Offline Persistence',
                  body: 'AppDatabase stores MessageEntity, ChatRoomEntity, and PeerEntity with full-text search, pinned banners, starred messages, reactions JSON, and disappearing expiry purging.',
                },
                {
                  icon: Volume2,
                  title: 'SoundPool Audio Engine',
                  body: '15 synthesized 16-bit PCM .wav files bundled in res/raw/ across Crimson, Minimal, and Retro sound packs with master toggle, volume slider, per-sound preview, and haptic feedback.',
                },
                {
                  icon: Cpu,
                  title: 'Foreground Service & Notifications',
                  body: 'LanForegroundService keeps hosting and client sockets alive in the background. NotificationUtils builds grouped notifications with RemoteInput inline reply.',
                },
                {
                  icon: FolderGit2,
                  title: 'Bundled Typography & Vectors',
                  body: 'Sora, Plus Jakarta Sans, and JetBrains Mono variable TTF fonts bundled directly in res/font/, paired with custom rounded-line vector drawables in res/drawable/.',
                },
              ].map((card) => {
                const Icon = card.icon;
                return (
                  <div key={card.title} className="rounded-2xl bg-[#150D10] border border-[#2A1A1F] p-6 space-y-3">
                    <div className="w-10 h-10 rounded-xl bg-[#E11D48]/15 flex items-center justify-center text-[#FF3B5C]">
                      <Icon className="w-5 h-5" />
                    </div>
                    <h3 className="font-sora font-semibold text-base text-white">{card.title}</h3>
                    <p className="text-sm text-[#9A7F86] leading-relaxed">{card.body}</p>
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {section === 'source' && (
          <div className="space-y-6">
            <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
              <div>
                <h1 className="font-sora font-bold text-3xl text-white">Android Source Explorer</h1>
                <p className="mt-1 text-sm text-[#9A7F86]">
                  Browse all {projectFiles.length} Java, XML, Gradle, and CI files generated in the workspace.
                </p>
              </div>
              <button
                onClick={handleExportZip}
                className="px-4 py-2 rounded-xl bg-[#1E1216] border border-[#2A1A1F] hover:border-[#E11D48] text-xs font-medium text-white flex items-center gap-2 self-start"
              >
                <Download className="w-3.5 h-3.5 text-[#FF3B5C]" />
                Download Full Project (.zip)
              </button>
            </div>
            <SourceExplorer />
          </div>
        )}

        {section === 'workflows' && (
          <div className="space-y-6">
            <div>
              <h1 className="font-sora font-bold text-3xl text-white">GitHub Actions CI/CD</h1>
              <p className="mt-1 text-sm text-[#9A7F86]">
                Configured in <span className="font-mono-jb text-[#F4DADF]">.github/workflows/build.yml</span> and <span className="font-mono-jb text-[#F4DADF]">release.yml</span> with JDK 17 Temurin and automatic APK uploads.
              </p>
            </div>

            <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
              {projectFiles
                .filter((f) => f.category === 'workflow')
                .map((wf) => (
                  <div key={wf.path} className="rounded-2xl bg-[#150D10] border border-[#2A1A1F] overflow-hidden flex flex-col">
                    <div className="px-5 py-3.5 border-b border-[#2A1A1F]">
                      <div className="font-sora font-semibold text-sm text-white">{wf.name}</div>
                      <div className="font-mono-jb text-xs text-[#9A7F86]">{wf.path}</div>
                    </div>
                    <pre className="p-5 text-xs font-mono-jb text-[#F4DADF] bg-[#0B0709] overflow-x-auto leading-relaxed">
                      <code>{wf.content}</code>
                    </pre>
                  </div>
                ))}
            </div>
          </div>
        )}
      </main>

      <footer className="border-t border-[#2A1A1F] py-6 px-6 text-center text-xs text-[#9A7F86]">
        DEA Labs Land Chat · Offline LAN Messenger (Java + XML) · Package com.dealabs.landchat
      </footer>
    </div>
  );
}
