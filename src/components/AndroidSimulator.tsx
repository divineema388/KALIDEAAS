import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowLeft,
  Camera,
  Check,
  CheckCheck,
  ChevronRight,
  Copy,
  Edit3,
  FileText,
  Image as ImageIcon,
  Lock,
  Mic,
  MoreVertical,
  Paperclip,
  Pin,
  Play,
  Pause,
  QrCode,
  Radio,
  Reply,
  Search,
  Send,
  Settings as SettingsIcon,
  Share2,
  ShieldCheck,
  Smile,
  Star,
  Trash2,
  Unlock,
  Users,
  Volume2,
  Wifi,
  X,
} from 'lucide-react';
import {
  ScreenId,
  SimMessage,
  SimPeer,
  SimRoom,
  SimSettings,
} from '../types/simulator';
import { SoundEvent, SoundPack } from '../audio/webSoundEngine';

interface AndroidSimulatorProps {
  screen: ScreenId;
  setScreen: (s: ScreenId) => void;
  settings: SimSettings;
  setSettings: React.Dispatch<React.SetStateAction<SimSettings>>;
  rooms: SimRoom[];
  setRooms: React.Dispatch<React.SetStateAction<SimRoom[]>>;
  activeRoomId: string;
  setActiveRoomId: (id: string) => void;
  messages: SimMessage[];
  setMessages: React.Dispatch<React.SetStateAction<SimMessage[]>>;
  peers: SimPeer[];
  setPeers: React.Dispatch<React.SetStateAction<SimPeer[]>>;
  typingPeer: string | null;
  connectionState: 'Connected' | 'Waiting' | 'Reconnecting';
  isHosting: boolean;
  setIsHosting: (v: boolean) => void;
  userProfile: { name: string; about: string; avatar: string; accent: string };
  setUserProfile: React.Dispatch<React.SetStateAction<{ name: string; about: string; avatar: string; accent: string }>>;
  onEmitPacket: (type: string, content: string, extra?: Record<string, string>) => void;
  onPlaySound: (ev: SoundEvent) => void;
}

const REACTION_EMOJIS = ['❤️', '😂', '😮', '😢', '😡', '👍', '🔥'];
const CRIMSON_STICKERS = [
  { id: 'stk-fire', label: 'Crimson Flame', glyph: '🔥' },
  { id: 'stk-bolt', label: 'LAN Bolt', glyph: '⚡' },
  { id: 'stk-shield', label: 'AES Shield', glyph: '🛡️' },
  { id: 'stk-radar', label: 'Radar Ping', glyph: '📡' },
  { id: 'stk-crown', label: 'Host Crown', glyph: '👑' },
  { id: 'stk-heart', label: 'Noir Heart', glyph: '❤️‍🔥' },
];
const CRIMSON_GIFS = [
  { id: 'gif-pulse', label: 'Crimson Pulse', emoji: '❤️‍🔥', sub: 'NOIR ENERGY', gradient: 'from-[#FF3B5C] via-[#9F1239] to-[#1E1216]' },
  { id: 'gif-warp', label: 'LAN Warp', emoji: '⚡', sub: 'PORT 5000', gradient: 'from-[#E11D48] via-[#7F1020] to-[#0B0709]' },
  { id: 'gif-radar', label: 'Radar Lock', emoji: '📡', sub: 'SCANNING...', gradient: 'from-[#38BDF8]/40 via-[#9F1239] to-[#150D10]' },
  { id: 'gif-shield', label: 'AES-256', emoji: '🛡️', sub: 'ENCRYPTED', gradient: 'from-[#10B981]/35 via-[#7F1020] to-[#150D10]' },
  { id: 'gif-fire', label: 'On Fire', emoji: '🔥', sub: 'ZERO LAG', gradient: 'from-[#F59E0B]/40 via-[#E11D48] to-[#1E1216]' },
  { id: 'gif-gg', label: 'GG Host', emoji: '👑', sub: 'LIVE ROOM', gradient: 'from-[#FF3B5C] via-[#4C0519] to-[#0B0709]' },
];
const SAMPLE_CAMERA_SVG =
  'data:image/svg+xml;utf8,' +
  encodeURIComponent(
    `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 400 280"><defs><linearGradient id="g" x1="0" y1="0" x2="1" y2="1"><stop offset="0%" stop-color="#FF3B5C"/><stop offset="50%" stop-color="#9F1239"/><stop offset="100%" stop-color="#0B0709"/></linearGradient></defs><rect width="400" height="280" fill="url(#g)"/><circle cx="200" cy="120" r="54" fill="none" stroke="#FFE4EA" stroke-opacity="0.45" stroke-width="3"/><circle cx="200" cy="120" r="24" fill="#FFE4EA" fill-opacity="0.25"/><text x="200" y="218" text-anchor="middle" fill="#FFFFFF" font-family="sans-serif" font-size="18" font-weight="bold">DEA LABS · LAN CAPTURE</text><text x="200" y="242" text-anchor="middle" fill="#F4DADF" font-family="monospace" font-size="12">192.168.43.1 · PORT 5000</text></svg>`
  );
const WALLPAPER_NAMES = [
  'Crimson Doodle (6%)',
  'AMOLED Pitch Black',
  'Crimson Deep Gradient',
  'Obsidian Geometric Grid',
  'Velvet Noir Mesh',
];
const AVATARS = ['🦊', '🐺', '🦁', '🐉', '⚡', '🔥', '🛡️', '🐼', '🦅', '🎧'];

export function AndroidSimulator({
  screen,
  setScreen,
  settings,
  setSettings,
  rooms,
  setRooms,
  activeRoomId,
  setActiveRoomId,
  messages,
  setMessages,
  peers,
  setPeers,
  typingPeer,
  connectionState,
  isHosting,
  setIsHosting,
  userProfile,
  setUserProfile,
  onEmitPacket,
  onPlaySound,
}: AndroidSimulatorProps) {
  const [onboardStep, setOnboardStep] = useState(0);
  const [inputText, setInputText] = useState('');
  const [replyingTo, setReplyingTo] = useState<SimMessage | null>(null);
  const [editingMsg, setEditingMsg] = useState<SimMessage | null>(null);
  const [actionMsg, setActionMsg] = useState<SimMessage | null>(null);
  const [reactionDetailMsg, setReactionDetailMsg] = useState<SimMessage | null>(null);
  const [showEmojiTray, setShowEmojiTray] = useState(false);
  const [trayTab, setTrayTab] = useState<'emoji' | 'gifs' | 'stickers'>('emoji');
  const [showAttachMenu, setShowAttachMenu] = useState<'photo' | 'file' | null>(null);
  const [pendingImagePreview, setPendingImagePreview] = useState<{
    url: string;
    name: string;
    sizeLabel: string;
  } | null>(null);
  const [imageCaptionInput, setImageCaptionInput] = useState('');
  const [confirmDeleteRoom, setConfirmDeleteRoom] = useState<SimRoom | null>(null);
  const [showMembersSheet, setShowMembersSheet] = useState(false);
  const [showChatMenu, setShowChatMenu] = useState(false);
  const [showSearchBar, setShowSearchBar] = useState(false);
  const [chatSearchQuery, setChatSearchQuery] = useState('');
  const [recordingVoice, setRecordingVoice] = useState(false);
  const [recordingLocked, setRecordingLocked] = useState(false);
  const [recordingSeconds, setRecordingSeconds] = useState(0);
  const [playingVoiceId, setPlayingVoiceId] = useState<string | null>(null);
  const [voiceElapsedSec, setVoiceElapsedSec] = useState(0);
  const [voiceSpeed, setVoiceSpeed] = useState<1 | 1.5 | 2>(1);
  const [lightboxImage, setLightboxImage] = useState<{ caption: string; url?: string } | null>(null);
  const [showQrScanner, setShowQrScanner] = useState(false);
  const [showScrollBottom, setShowScrollBottom] = useState(false);

  // Host form state
  const [hostRoomName, setHostRoomName] = useState('Crimson War Room');
  const [hostPassword, setHostPassword] = useState('noir2026');
  const [roomCode] = useState('482910');

  // Join manual state
  const [joinIp, setJoinIp] = useState('192.168.43.1');
  const [joinPort, setJoinPort] = useState('5000');
  const [joinPass, setJoinPass] = useState('');
  const [pinEntry, setPinEntry] = useState('');
  const [pinError, setPinError] = useState(false);
  const [toastText, setToastText] = useState<string | null>(null);

  const msgListRef = useRef<HTMLDivElement>(null);
  const imageInputRef = useRef<HTMLInputElement>(null);
  const fileInputRef = useRef<HTMLInputElement>(null);
  const micDragStartRef = useRef<{ x: number; y: number } | null>(null);

  const showToast = (text: string) => {
    setToastText(text);
    setTimeout(() => setToastText(null), 2200);
  };

  // Auto-advance splash after 2s
  useEffect(() => {
    if (screen === 'splash') {
      const t = setTimeout(() => {
        setScreen(settings.appLockEnabled ? 'applock' : 'home');
      }, 2000);
      return () => clearTimeout(t);
    }
  }, [screen, settings.appLockEnabled, setScreen]);

  // Voice recording timer
  useEffect(() => {
    if (!recordingVoice) return;
    const id = setInterval(() => setRecordingSeconds((s) => s + 1), 1000);
    return () => clearInterval(id);
  }, [recordingVoice]);

  const activeRoom = useMemo(
    () => rooms.find((r) => r.id === activeRoomId) || rooms[0] || null,
    [rooms, activeRoomId]
  );

  // Voice playback timer for active voice note
  useEffect(() => {
    if (!playingVoiceId) {
      setVoiceElapsedSec(0);
      return;
    }
    const target = messages.find((m) => m.id === playingVoiceId);
    const total = Math.max(1, target?.voiceDurationSec || 4);
    const intervalMs = Math.max(250, Math.round(1000 / voiceSpeed));
    const timer = setInterval(() => {
      setVoiceElapsedSec((prev) => {
        if (prev + 1 >= total) {
          setPlayingVoiceId(null);
          return 0;
        }
        return prev + 1;
      });
    }, intervalMs);
    return () => clearInterval(timer);
  }, [playingVoiceId, voiceSpeed, messages]);

  const roomMessages = useMemo(
    () => (activeRoom ? messages.filter((m) => m.roomId === activeRoom.id) : []),
    [messages, activeRoom]
  );

  const pinnedMsg = useMemo(
    () => roomMessages.find((m) => m.pinned && !m.deleted),
    [roomMessages]
  );

  useEffect(() => {
    if (screen === 'chat' && msgListRef.current) {
      msgListRef.current.scrollTop = msgListRef.current.scrollHeight;
    }
  }, [roomMessages.length, screen]);

  // Theme tokens inside the phone
  const isLight = settings.theme === 'light';
  const isAmoled = settings.theme === 'amoled';
  const phoneBg = isLight ? 'bg-[#FFF5F6] text-[#1A0B0F]' : isAmoled ? 'bg-black text-[#F4DADF]' : 'bg-[#0B0709] text-[#F4DADF]';
  const surfaceBg = isLight ? 'bg-white border-[#F3D2D9]' : isAmoled ? 'bg-[#090507] border-[#2A1A1F]' : 'bg-[#150D10] border-[#2A1A1F]';
  const cardBg = isLight ? 'bg-[#FFE8EC] border-[#F3D2D9]' : isAmoled ? 'bg-[#120A0D] border-[#2A1A1F]' : 'bg-[#1E1216] border-[#2A1A1F]';
  const mutedText = isLight ? 'text-[#7C5A63]' : 'text-[#9A7F86]';

  const wallpaperClass = (() => {
    switch (settings.wallpaper) {
      case 0:
        return 'bg-crimson-doodle';
      case 1:
        return 'bg-black';
      case 2:
        return 'bg-gradient-to-b from-[#1E0910] via-[#0B0709] to-[#1A080E]';
      case 3:
        return 'bg-obsidian-grid';
      default:
        return 'bg-[radial-gradient(ellipse_at_top,_rgba(225,29,72,0.14),_transparent_65%)]';
    }
  })();

  const openRoom = (room: SimRoom) => {
    setActiveRoomId(room.id);
    setRooms((prev) => prev.map((r) => (r.id === room.id ? { ...r, unread: 0 } : r)));
    setScreen('chat');
  };

  const handleSendMessage = () => {
    if (!activeRoom) return;
    const trimmed = inputText.trim();
    if (!trimmed) return;

    if (editingMsg) {
      setMessages((prev) =>
        prev.map((m) => (m.id === editingMsg.id ? { ...m, content: trimmed, edited: true } : m))
      );
      onEmitPacket('edit', trimmed, { messageId: editingMsg.id });
      setEditingMsg(null);
      setInputText('');
      onPlaySound('sent');
      return;
    }

    const newMsg: SimMessage = {
      id: 'msg-' + Date.now(),
      roomId: activeRoom.id,
      senderId: 'me',
      senderName: userProfile.name,
      senderColor: '#FF3B5C',
      type: 'message',
      content: trimmed,
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      isMine: true,
      status: settings.readReceipts ? 3 : 2,
      replyTo: replyingTo ? { sender: replyingTo.senderName, text: replyingTo.content } : undefined,
      reactions: {},
      linkPreview: trimmed.includes('http')
        ? { title: 'LAN Shared Link Preview', domain: 'local.lan' }
        : undefined,
    };

    setMessages((prev) => [...prev, newMsg]);
    setRooms((prev) =>
      prev.map((r) =>
        r.id === activeRoom.id ? { ...r, lastMessage: trimmed, lastTime: newMsg.time } : r
      )
    );
    onEmitPacket('message', trimmed, {
      messageId: newMsg.id,
      replyTo: replyingTo?.id || '',
    });
    setInputText('');
    setReplyingTo(null);
    setShowEmojiTray(false);
    onPlaySound('sent');
  };

  const startVoiceRecording = () => {
    setRecordingSeconds(0);
    setRecordingLocked(false);
    setRecordingVoice(true);
    setShowAttachMenu(null);
    setShowEmojiTray(false);
    onPlaySound('rec_start');
  };

  const cancelVoiceRecording = () => {
    setRecordingVoice(false);
    setRecordingLocked(false);
    setRecordingSeconds(0);
    onPlaySound('rec_stop');
    showToast('Voice recording discarded');
  };

  const sendVoiceRecording = () => {
    if (!activeRoom || !recordingVoice) return;
    const dur = Math.max(1, recordingSeconds);
    setRecordingVoice(false);
    setRecordingLocked(false);
    setRecordingSeconds(0);
    onPlaySound('rec_stop');
    const vMsg: SimMessage = {
      id: 'voice-' + Date.now(),
      roomId: activeRoom.id,
      senderId: 'me',
      senderName: userProfile.name,
      senderColor: '#FF3B5C',
      type: 'voice',
      content: `Voice note (${dur}s)`,
      voiceDurationSec: dur,
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      isMine: true,
      status: 3,
      reactions: {},
    };
    setMessages((prev) => [...prev, vMsg]);
    setRooms((prev) =>
      prev.map((r) =>
        r.id === activeRoom.id ? { ...r, lastMessage: `🎤 Voice message (0:${String(dur).padStart(2, '0')})`, lastTime: vMsg.time } : r
      )
    );
    onEmitPacket('voice', `voice_${dur}s.m4a`, { messageId: vMsg.id });
    onPlaySound('sent');
  };

  const handleSendSticker = (glyph: string, label: string) => {
    if (!activeRoom) return;
    const sMsg: SimMessage = {
      id: 'stk-' + Date.now(),
      roomId: activeRoom.id,
      senderId: 'me',
      senderName: userProfile.name,
      senderColor: '#FF3B5C',
      type: 'sticker',
      content: glyph,
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      isMine: true,
      status: 3,
      reactions: {},
    };
    setMessages((prev) => [...prev, sMsg]);
    onEmitPacket('message', `[Sticker: ${label}]`, { messageId: sMsg.id });
    setShowEmojiTray(false);
    onPlaySound('sent');
  };

  const handleSendGif = (gif: (typeof CRIMSON_GIFS)[number]) => {
    if (!activeRoom) return;
    const gMsg: SimMessage = {
      id: 'gif-' + Date.now(),
      roomId: activeRoom.id,
      senderId: 'me',
      senderName: userProfile.name,
      senderColor: '#FF3B5C',
      type: 'gif',
      content: gif.emoji,
      gifLabel: gif.label,
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      isMine: true,
      status: 3,
      reactions: {},
    };
    setMessages((prev) => [...prev, gMsg]);
    setRooms((prev) =>
      prev.map((r) =>
        r.id === activeRoom.id ? { ...r, lastMessage: `[GIF] ${gif.label}`, lastTime: gMsg.time } : r
      )
    );
    onEmitPacket('message', `[GIF:${gif.id}] ${gif.label}`, { messageId: gMsg.id });
    setShowEmojiTray(false);
    onPlaySound('sent');
  };

  const handleConfirmSendImage = () => {
    if (!activeRoom || !pendingImagePreview) return;
    const caption = imageCaptionInput.trim();
    const imgMsg: SimMessage = {
      id: 'img-' + Date.now(),
      roomId: activeRoom.id,
      senderId: 'me',
      senderName: userProfile.name,
      senderColor: '#FF3B5C',
      type: 'image',
      content: pendingImagePreview.name,
      imageDataUrl: pendingImagePreview.url,
      imageCaption: caption || `${pendingImagePreview.name} · ${pendingImagePreview.sizeLabel}`,
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      isMine: true,
      status: 3,
      reactions: {},
    };
    setMessages((prev) => [...prev, imgMsg]);
    setRooms((prev) =>
      prev.map((r) =>
        r.id === activeRoom.id ? { ...r, lastMessage: caption ? `📷 ${caption}` : '📷 Photo', lastTime: imgMsg.time } : r
      )
    );
    onEmitPacket('image', imgMsg.content, { messageId: imgMsg.id });
    setPendingImagePreview(null);
    setImageCaptionInput('');
    onPlaySound('sent');
  };

  const handleSendFileAttachment = (fileName: string, fileSize: string) => {
    if (!activeRoom) return;
    const fMsg: SimMessage = {
      id: 'file-' + Date.now(),
      roomId: activeRoom.id,
      senderId: 'me',
      senderName: userProfile.name,
      senderColor: '#FF3B5C',
      type: 'file',
      content: `${fileName} (${fileSize})`,
      fileName,
      fileSize,
      time: new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }),
      isMine: true,
      status: 3,
      reactions: {},
    };
    setMessages((prev) => [...prev, fMsg]);
    setRooms((prev) =>
      prev.map((r) =>
        r.id === activeRoom.id ? { ...r, lastMessage: `📄 ${fileName}`, lastTime: fMsg.time } : r
      )
    );
    onEmitPacket('file', `${fileName} (${fileSize})`, { messageId: fMsg.id });
    setShowAttachMenu(null);
    onPlaySound('sent');
  };

  const handleDeleteRoom = (room: SimRoom) => {
    const remaining = rooms.filter((r) => r.id !== room.id);
    setRooms(remaining);
    setMessages((prev) => prev.filter((m) => m.roomId !== room.id));
    if (room.isHostedByMe) {
      setIsHosting(false);
      onEmitPacket('leave', `Host closed room ${room.name}`);
    }
    if (activeRoomId === room.id && remaining.length > 0) {
      setActiveRoomId(remaining[0].id);
    }
    setConfirmDeleteRoom(null);
    onPlaySound('leave');
    showToast(`Deleted "${room.name}"`);
  };

  const toggleReaction = (msg: SimMessage, emoji: string) => {
    setMessages((prev) =>
      prev.map((m) => {
        if (m.id !== msg.id) return m;
        const current = m.reactions[emoji] || [];
        const hasMine = current.includes(userProfile.name);
        const nextList = hasMine
          ? current.filter((n) => n !== userProfile.name)
          : [...current, userProfile.name];
        const nextMap = { ...m.reactions };
        if (nextList.length === 0) delete nextMap[emoji];
        else nextMap[emoji] = nextList;
        return { ...m, reactions: nextMap };
      })
    );
    onEmitPacket('reaction', emoji, { messageId: msg.id });
    onPlaySound('reaction');
    setActionMsg(null);
  };

  const startPrivateChat = (peer: SimPeer) => {
    const existing = rooms.find((r) => r.isPrivate && r.name === peer.name);
    if (existing) {
      setShowMembersSheet(false);
      openRoom(existing);
      return;
    }
    const privRoom: SimRoom = {
      id: 'priv-' + peer.id,
      name: peer.name,
      code: '1-ON-1',
      hostIp: '192.168.43.1',
      port: 5000,
      passwordProtected: true,
      isPrivate: true,
      lastMessage: 'Private LAN channel ready',
      lastTime: 'Now',
      unread: 0,
      pinned: false,
      archived: false,
      avatar: peer.avatar,
    };
    setRooms((prev) => [privRoom, ...prev]);
    setMessages((prev) => [
      ...prev,
      {
        id: 'sys-' + Date.now(),
        roomId: privRoom.id,
        senderId: 'sys',
        senderName: 'System',
        senderColor: '#9A7F86',
        type: 'system',
        content: `Private 1-on-1 LAN chat with ${peer.name} · Routed directly`,
        time: 'Now',
        isMine: false,
        status: 3,
        reactions: {},
      },
    ]);
    setShowMembersSheet(false);
    openRoom(privRoom);
  };

  return (
    <div className="relative mx-auto w-[372px] h-[760px] rounded-[46px] p-[11px] bg-gradient-to-b from-[#2A1A1F] via-[#150D10] to-[#0B0709] shadow-[0_30px_80px_-15px_rgba(225,29,72,0.35),0_0_0_1px_rgba(255,59,92,0.2)] select-none">
      {/* Screen Container */}
      <div className={`relative w-full h-full rounded-[36px] overflow-hidden flex flex-col ${phoneBg}`}>
        {/* Android Status Bar */}
        <div className="h-8 px-6 flex items-center justify-between text-[11px] font-mono-jb shrink-0 z-30">
          <span>14:24</span>
          <div className="w-20 h-4 rounded-full bg-black/70 border border-white/10" />
          <div className="flex items-center gap-1.5">
            <Wifi className="w-3 h-3 text-[#10B981]" />
            <span>LAN</span>
          </div>
        </div>

        {/* Toast overlay */}
        {toastText && (
          <div className="absolute top-12 left-1/2 -translate-x-1/2 z-50 px-3.5 py-1.5 rounded-full bg-[#1E1216] border border-[#E11D48]/60 text-[11px] font-medium text-white shadow-lg whitespace-nowrap">
            {toastText}
          </div>
        )}

        {/* SCREEN 1: SPLASH */}
        {screen === 'splash' && (
          <div className="flex-1 flex flex-col items-center justify-between py-16 px-6 bg-[#0B0709]">
            <div />
            <div className="flex flex-col items-center text-center">
              <div className="relative w-28 h-28 flex items-center justify-center">
                <div className="absolute inset-0 rounded-full crimson-gradient opacity-35 blur-2xl animate-pulse" />
                <div className="relative w-20 h-20 rounded-3xl crimson-gradient crimson-glow flex items-center justify-center">
                  <Radio className="w-10 h-10 text-white" />
                </div>
              </div>
              <div className="mt-6 font-sora font-bold text-2xl tracking-[0.28em] text-white">
                DEA LABS
              </div>
              <div className="mt-1 font-sora font-semibold text-xs tracking-[0.34em] text-[#FF3B5C]">
                LAND CHAT
              </div>
            </div>
            <div className="text-center space-y-3">
              <p className="text-xs text-[#9A7F86]">Chat without limits. No internet needed.</p>
              <button
                onClick={() => setScreen('onboarding')}
                className="text-[11px] font-mono-jb text-[#FF3B5C] hover:underline"
              >
                Skip to Onboarding →
              </button>
            </div>
          </div>
        )}

        {/* SCREEN 2: ONBOARDING */}
        {screen === 'onboarding' && (
          <div className="flex-1 flex flex-col justify-between p-6">
            <div className="flex justify-end">
              <button
                onClick={() => setScreen('profile')}
                className={`text-xs font-medium px-3 py-1.5 rounded-lg ${mutedText} hover:text-[#FF3B5C]`}
              >
                Skip
              </button>
            </div>

            <div className="text-center px-2 animate-bubble-spring" key={onboardStep}>
              <div className="w-24 h-24 mx-auto rounded-3xl bg-[#1E1216] border border-[#E11D48]/60 flex items-center justify-center text-5xl crimson-glow">
                {onboardStep === 0 ? '📡' : onboardStep === 1 ? '⚡' : '🛡️'}
              </div>
              <h2 className="mt-7 font-sora font-bold text-xl">
                {onboardStep === 0
                  ? 'Offline LAN Chat'
                  : onboardStep === 1
                  ? 'Host or Join in Seconds'
                  : 'Private & AES Encrypted'}
              </h2>
              <p className={`mt-3 text-sm leading-relaxed ${mutedText}`}>
                {onboardStep === 0
                  ? 'No internet, no SIM, no cloud servers. Phones on the same Wi-Fi or hotspot talk directly.'
                  : onboardStep === 1
                  ? 'One phone hosts via ServerSocket on Port 5000. Others auto-discover on radar or scan QR.'
                  : 'Optional room passwords derive AES-256-GCM keys locally. Room DB keeps history offline.'}
              </p>
            </div>

            <div className="space-y-4">
              <div className="flex justify-center gap-2">
                {[0, 1, 2].map((idx) => (
                  <button
                    key={idx}
                    onClick={() => setOnboardStep(idx)}
                    className={`h-2 rounded-full transition-all ${
                      onboardStep === idx ? 'w-7 bg-[#E11D48]' : 'w-2 bg-[#2A1A1F]'
                    }`}
                  />
                ))}
              </div>
              <button
                onClick={() => {
                  onPlaySound('sent');
                  if (onboardStep < 2) setOnboardStep((s) => s + 1);
                  else setScreen('profile');
                }}
                className="w-full py-3.5 rounded-full crimson-gradient crimson-glow text-white font-sora font-semibold text-sm active:scale-[0.96] transition-transform"
              >
                {onboardStep < 2 ? 'Continue' : 'Set Up Profile'}
              </button>
            </div>
          </div>
        )}

        {/* SCREEN 3: PROFILE SETUP */}
        {screen === 'profile' && (
          <div className="flex-1 overflow-y-auto p-6 space-y-5 no-scrollbar">
            <div>
              <h2 className="font-sora font-bold text-2xl">Your LAN Identity</h2>
              <p className={`text-xs mt-1 ${mutedText}`}>
                Stored locally in Room &amp; Prefs. Visible to nearby peers.
              </p>
            </div>

            <div className="flex justify-center pt-2">
              <div className="w-24 h-24 rounded-full p-1 crimson-gradient crimson-glow">
                <div className={`w-full h-full rounded-full flex items-center justify-center text-4xl ${isLight ? 'bg-white' : 'bg-[#150D10]'}`}>
                  {userProfile.avatar}
                </div>
              </div>
            </div>

            <div>
              <div className="text-xs font-sora font-semibold mb-2">Pick Avatar</div>
              <div className="flex gap-2 overflow-x-auto pb-1 no-scrollbar">
                {AVATARS.map((av) => (
                  <button
                    key={av}
                    onClick={() => {
                      setUserProfile((p) => ({ ...p, avatar: av }));
                      onPlaySound('reaction');
                    }}
                    className={`w-11 h-11 rounded-2xl border shrink-0 flex items-center justify-center text-xl transition-transform active:scale-90 ${
                      userProfile.avatar === av
                        ? 'border-[#FF3B5C] bg-[#E11D48]/20'
                        : `${cardBg}`
                    }`}
                  >
                    {av}
                  </button>
                ))}
              </div>
            </div>

            <div className="space-y-3">
              <div>
                <label className={`text-[11px] font-mono-jb ${mutedText}`}>Display Name</label>
                <input
                  value={userProfile.name}
                  onChange={(e) => setUserProfile((p) => ({ ...p, name: e.target.value }))}
                  className={`mt-1 w-full px-4 py-2.5 rounded-2xl border text-sm focus:outline-none focus:border-[#E11D48] ${cardBg}`}
                />
              </div>
              <div>
                <label className={`text-[11px] font-mono-jb ${mutedText}`}>About / Status</label>
                <input
                  value={userProfile.about}
                  onChange={(e) => setUserProfile((p) => ({ ...p, about: e.target.value }))}
                  className={`mt-1 w-full px-4 py-2.5 rounded-2xl border text-sm focus:outline-none focus:border-[#E11D48] ${cardBg}`}
                />
              </div>
            </div>

            <button
              onClick={() => {
                onPlaySound('sent');
                setScreen('home');
              }}
              className="w-full py-3.5 rounded-full crimson-gradient crimson-glow text-white font-sora font-semibold text-sm active:scale-[0.96] transition-transform"
            >
              Save &amp; Enter Land Chat
            </button>
          </div>
        )}

        {/* SCREEN 4: HOME */}
        {screen === 'home' && (
          <>
            <div className="flex-1 overflow-y-auto px-4 pt-3 pb-24 space-y-5 no-scrollbar">
              {/* Big Sora Header */}
              <div className="flex items-center justify-between">
                <div>
                  <h1 className="font-sora font-bold text-2xl tracking-tight">DEA Labs</h1>
                  <div className="font-mono-jb text-[11px] text-[#FF3B5C]">
                    LAN READY · 192.168.43.1:5000
                  </div>
                </div>
                <button
                  onClick={() => setScreen('profile')}
                  className="w-11 h-11 rounded-full p-0.5 crimson-gradient"
                  title="Edit Profile"
                >
                  <div className={`w-full h-full rounded-full flex items-center justify-center text-lg ${isLight ? 'bg-white' : 'bg-[#150D10]'}`}>
                    {userProfile.avatar}
                  </div>
                </button>
              </div>

              {/* Two Large Glowing Action Cards */}
              <div className="grid grid-cols-2 gap-3">
                <button
                  onClick={() => setScreen('host')}
                  className="h-32 rounded-3xl crimson-gradient crimson-glow p-4 text-left flex flex-col justify-between active:scale-[0.96] transition-transform"
                >
                  <div className="w-9 h-9 rounded-2xl bg-white/15 flex items-center justify-center">
                    <Radio className="w-5 h-5 text-white" />
                  </div>
                  <div>
                    <div className="font-sora font-bold text-sm text-white">HOST A ROOM</div>
                    <div className="text-[11px] text-white/80 mt-0.5">Port 5000 · QR</div>
                  </div>
                </button>

                <button
                  onClick={() => setScreen('join')}
                  className={`h-32 rounded-3xl border p-4 text-left flex flex-col justify-between active:scale-[0.96] transition-transform ${cardBg}`}
                >
                  <div className="w-9 h-9 rounded-2xl bg-[#E11D48]/15 flex items-center justify-center">
                    <QrCode className="w-5 h-5 text-[#FF3B5C]" />
                  </div>
                  <div>
                    <div className="font-sora font-bold text-sm">JOIN A ROOM</div>
                    <div className={`text-[11px] mt-0.5 ${mutedText}`}>Radar or IP</div>
                  </div>
                </button>
              </div>

              {/* Recent Chats */}
              <div>
                <div className="flex items-center justify-between mb-2.5">
                  <h2 className="font-sora font-semibold text-sm">Recent Chats</h2>
                  <span className={`font-mono-jb text-[11px] ${mutedText}`}>
                    {rooms.filter((r) => !r.archived).length} active
                  </span>
                </div>
                <div className="space-y-2">
                  {rooms
                    .filter((r) => !r.archived)
                    .sort((a, b) => Number(b.pinned) - Number(a.pinned))
                    .map((room) => (
                      <div
                        key={room.id}
                        className={`group rounded-2xl border p-3 flex items-center gap-3 transition-colors ${cardBg}`}
                      >
                        <button
                          onClick={() => openRoom(room)}
                          className="flex-1 flex items-center gap-3 text-left min-w-0"
                        >
                          <div className="w-11 h-11 rounded-full p-0.5 crimson-gradient shrink-0">
                            <div className={`w-full h-full rounded-full flex items-center justify-center text-lg ${isLight ? 'bg-white' : 'bg-[#150D10]'}`}>
                              {room.avatar}
                            </div>
                          </div>
                          <div className="min-w-0 flex-1">
                            <div className="flex items-center gap-1.5">
                              {room.pinned && <Pin className="w-3 h-3 text-[#FF3B5C] shrink-0" />}
                              <span className="font-sora font-semibold text-xs truncate">
                                {room.name}
                              </span>
                              {room.isHostedByMe && (
                                <span className="px-1.5 py-0.2 rounded bg-[#E11D48]/20 border border-[#FF3B5C]/40 font-mono-jb text-[9px] text-[#FF3B5C] shrink-0">
                                  HOST
                                </span>
                              )}
                            </div>
                            <p className={`text-[11px] truncate mt-0.5 ${mutedText}`}>
                              {room.lastMessage}
                            </p>
                          </div>
                        </button>

                        <div className="flex flex-col items-end gap-1 shrink-0">
                          <span className={`font-mono-jb text-[10px] ${mutedText}`}>
                            {room.lastTime}
                          </span>
                          <div className="flex items-center gap-1">
                            {room.unread > 0 && (
                              <span className="px-1.5 py-0.5 rounded-full crimson-gradient text-[10px] font-mono-jb text-white">
                                {room.unread}
                              </span>
                            )}
                            <button
                              onClick={() =>
                                setRooms((prev) =>
                                  prev.map((r) =>
                                    r.id === room.id ? { ...r, pinned: !r.pinned } : r
                                  )
                                )
                              }
                              title="Pin chat"
                              className="opacity-70 hover:opacity-100 p-1 text-[#9A7F86] hover:text-[#FF3B5C]"
                            >
                              <Pin className="w-3 h-3" />
                            </button>
                            {room.isHostedByMe ? (
                              <button
                                onClick={() => setConfirmDeleteRoom(room)}
                                title="Delete hosted room"
                                className="p-1 rounded-lg bg-[#E11D48]/15 text-[#FF3B5C] hover:bg-[#E11D48]/30"
                              >
                                <Trash2 className="w-3 h-3" />
                              </button>
                            ) : (
                              <button
                                onClick={() => {
                                  setRooms((prev) =>
                                    prev.map((r) =>
                                      r.id === room.id ? { ...r, archived: true } : r
                                    )
                                  );
                                  showToast('Chat archived');
                                }}
                                title="Archive chat"
                                className="opacity-70 hover:opacity-100 p-1 text-[#9A7F86] hover:text-[#FF3B5C]"
                              >
                                <Trash2 className="w-3 h-3" />
                              </button>
                            )}
                          </div>
                        </div>
                      </div>
                    ))}
                  {rooms.filter((r) => !r.archived).length === 0 && (
                    <div className={`rounded-2xl border p-5 text-center text-xs ${cardBg} ${mutedText}`}>
                      No active rooms. Tap HOST A ROOM or JOIN A ROOM above.
                    </div>
                  )}
                </div>
              </div>
            </div>

            {confirmDeleteRoom && (
              <div className="absolute inset-0 z-50 bg-black/75 flex items-center justify-center p-5">
                <div className={`w-full rounded-3xl border p-5 space-y-3 ${surfaceBg}`}>
                  <div className="font-sora font-bold text-sm text-white">
                    Delete Hosted Room?
                  </div>
                  <p className={`text-xs leading-relaxed ${mutedText}`}>
                    Closing <span className="text-white font-semibold">{confirmDeleteRoom.name}</span> disconnects peers and removes local room history.
                  </p>
                  <div className="flex gap-2 pt-1">
                    <button
                      onClick={() => setConfirmDeleteRoom(null)}
                      className={`flex-1 py-2.5 rounded-full border text-xs font-semibold ${cardBg}`}
                    >
                      Cancel
                    </button>
                    <button
                      onClick={() => handleDeleteRoom(confirmDeleteRoom)}
                      className="flex-1 py-2.5 rounded-full crimson-gradient text-xs font-semibold text-white"
                    >
                      Delete Room
                    </button>
                  </div>
                </div>
              </div>
            )}

            {/* Floating Radar FAB */}
            <button
              onClick={() => setScreen('join')}
              className="absolute bottom-20 right-4 z-20 px-4 py-2.5 rounded-full crimson-gradient crimson-glow text-white font-sora font-semibold text-xs flex items-center gap-2 active:scale-95 transition-transform"
            >
              <Radio className="w-4 h-4 animate-pulse" />
              Discover nearby
            </button>

            {/* Bottom Nav with Floating Red Pill */}
            <div className={`h-[68px] border-t px-2 grid grid-cols-4 items-center shrink-0 ${surfaceBg}`}>
              {[
                { id: 'home' as ScreenId, label: 'Chats', icon: Radio },
                { id: 'host' as ScreenId, label: 'Rooms', icon: Users },
                { id: 'join' as ScreenId, label: 'Discover', icon: Wifi },
                { id: 'settings' as ScreenId, label: 'Settings', icon: SettingsIcon },
              ].map((tab) => {
                const Icon = tab.icon;
                const active = tab.id === 'home';
                return (
                  <button
                    key={tab.label}
                    onClick={() => setScreen(tab.id)}
                    className="flex flex-col items-center justify-center gap-1 py-1"
                  >
                    <div
                      className={`px-4 py-1 rounded-full transition-colors ${
                        active ? 'bg-[#E11D48]/20 text-[#FF3B5C]' : mutedText
                      }`}
                    >
                      <Icon className="w-4 h-4" />
                    </div>
                    <span className={`text-[10px] font-medium ${active ? 'text-[#FF3B5C]' : mutedText}`}>
                      {tab.label}
                    </span>
                  </button>
                );
              })}
            </div>
          </>
        )}

        {/* SCREEN 5: HOST SCREEN */}
        {screen === 'host' && (
          <div className="flex-1 overflow-y-auto p-4 space-y-4 no-scrollbar">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <button onClick={() => setScreen('home')} className="p-2 rounded-full hover:bg-white/5">
                  <ArrowLeft className="w-5 h-5" />
                </button>
                <h2 className="font-sora font-bold text-lg">Host LAN Room</h2>
              </div>
              {isHosting && (
                <div className="flex items-center gap-1.5 font-mono-jb text-xs text-[#FF3B5C]">
                  <span className="w-2.5 h-2.5 rounded-full bg-[#FF3B5C] animate-ping" />
                  LIVE
                </div>
              )}
            </div>

            <div className="space-y-2.5">
              <input
                value={hostRoomName}
                onChange={(e) => setHostRoomName(e.target.value)}
                placeholder="Room Name"
                className={`w-full px-3.5 py-2.5 rounded-2xl border text-sm focus:outline-none focus:border-[#E11D48] ${cardBg}`}
              />
              <div className="relative">
                <input
                  value={hostPassword}
                  onChange={(e) => setHostPassword(e.target.value)}
                  placeholder="Optional Room Password (AES-256)"
                  className={`w-full px-3.5 py-2.5 rounded-2xl border text-sm pr-24 focus:outline-none focus:border-[#E11D48] ${cardBg}`}
                />
                {hostPassword && (
                  <span className="absolute right-3 top-1/2 -translate-y-1/2 text-[10px] font-mono-jb text-[#10B981] flex items-center gap-1">
                    <ShieldCheck className="w-3 h-3" /> AES-256
                  </span>
                )}
              </div>
            </div>

            {/* Red-bordered QR Card */}
            <div className={`rounded-3xl border border-[#E11D48] p-4 flex flex-col items-center ${surfaceBg}`}>
              {/* Crisp deterministic QR pattern */}
              <svg viewBox="0 0 100 100" className="w-32 h-32 rounded-xl bg-[#0B0709] p-2">
                <rect x="6" y="6" width="24" height="24" rx="4" fill="none" stroke="#FF3B5C" strokeWidth="5" />
                <rect x="13" y="13" width="10" height="10" fill="#FF3B5C" />
                <rect x="70" y="6" width="24" height="24" rx="4" fill="none" stroke="#FF3B5C" strokeWidth="5" />
                <rect x="77" y="13" width="10" height="10" fill="#FF3B5C" />
                <rect x="6" y="70" width="24" height="24" rx="4" fill="none" stroke="#FF3B5C" strokeWidth="5" />
                <rect x="13" y="77" width="10" height="10" fill="#FF3B5C" />
                {[38, 46, 54, 62, 42, 50, 58, 74, 82, 46, 60, 72].map((x, idx) => (
                  <rect
                    key={idx}
                    x={x}
                    y={((idx * 17) % 52) + 34}
                    width="6"
                    height="6"
                    rx="1"
                    fill="#F4DADF"
                  />
                ))}
              </svg>
              <div className="mt-3 font-mono-jb text-xs">192.168.43.1 : 5000</div>
              <div className="font-mono-jb text-xs text-[#FF3B5C]">ROOM CODE: {roomCode}</div>
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              <button
                onClick={() => {
                  if (!isHosting) {
                    setIsHosting(true);
                    const existingHost = rooms.find((r) => r.isHostedByMe);
                    if (!existingHost) {
                      const created: SimRoom = {
                        id: 'room-' + Date.now(),
                        name: hostRoomName.trim() || 'Crimson War Room',
                        code: roomCode,
                        hostIp: '192.168.43.1',
                        port: 5000,
                        passwordProtected: Boolean(hostPassword.trim()),
                        isHostedByMe: true,
                        lastMessage: 'ServerSocket(5000) listening on LAN',
                        lastTime: 'Now',
                        unread: 0,
                        pinned: true,
                        archived: false,
                        avatar: '🔥',
                      };
                      setRooms((prev) => [created, ...prev]);
                      setActiveRoomId(created.id);
                    }
                    onPlaySound('join');
                    onEmitPacket('status', `ServerSocket(5000) listening for ${hostRoomName}`);
                    showToast('Hosting started on Port 5000');
                  } else {
                    setScreen('chat');
                  }
                }}
                className="py-3 rounded-full crimson-gradient crimson-glow text-white font-sora font-semibold text-xs active:scale-95 transition-transform"
              >
                {isHosting ? 'Open Room Chat' : 'Start Hosting'}
              </button>
              <button
                onClick={() => {
                  navigator.clipboard?.writeText(`192.168.43.1:5000 · Code ${roomCode}`);
                  showToast('Room invite copied');
                }}
                className={`py-3 rounded-full border border-[#E11D48] font-sora font-semibold text-xs flex items-center justify-center gap-1.5 ${cardBg}`}
              >
                <Share2 className="w-3.5 h-3.5" /> Share Room
              </button>
            </div>

            {rooms.some((r) => r.isHostedByMe) && (
              <button
                onClick={() => {
                  const hosted = rooms.find((r) => r.isHostedByMe);
                  if (hosted) {
                    handleDeleteRoom(hosted);
                    setScreen('home');
                  }
                }}
                className="w-full py-2.5 rounded-full border border-[#FF3B5C]/50 bg-[#E11D48]/10 text-[#FF3B5C] font-sora font-semibold text-xs flex items-center justify-center gap-1.5 hover:bg-[#E11D48]/20 transition-colors"
              >
                <Trash2 className="w-3.5 h-3.5" /> Delete &amp; Close Hosted Room
              </button>
            )}

            {/* Hotspot Helper Stepper */}
            <div className={`rounded-2xl border p-3.5 space-y-1.5 ${cardBg}`}>
              <div className="font-sora font-semibold text-xs text-[#FF3B5C]">Hotspot Helper</div>
              <p className={`text-[11px] ${mutedText}`}>1. Enable Android Portable Wi-Fi Hotspot (no mobile data needed).</p>
              <p className={`text-[11px] ${mutedText}`}>2. Have peers join your Hotspot Wi-Fi network.</p>
              <p className={`text-[11px] ${mutedText}`}>3. Tap Start Hosting &amp; share QR or Code {roomCode}.</p>
            </div>

            {/* Connected Devices */}
            <div className="space-y-2 pb-4">
              <div className="font-sora font-semibold text-xs">
                Connected Devices ({peers.filter((p) => p.online).length})
              </div>
              {peers.map((peer) => (
                <div key={peer.id} className={`rounded-2xl border p-2.5 flex items-center gap-2.5 ${cardBg}`}>
                  <span className="text-xl">{peer.avatar}</span>
                  <div className="flex-1 min-w-0">
                    <div className="text-xs font-semibold truncate">{peer.name}</div>
                    <div className={`text-[10px] font-mono-jb ${peer.muted ? 'text-[#F59E0B]' : 'text-[#10B981]'}`}>
                      {peer.muted ? 'Muted by Host' : peer.online ? '● Online · LAN' : 'Offline'}
                    </div>
                  </div>
                  <button
                    onClick={() =>
                      setPeers((prev) =>
                        prev.map((p) => (p.id === peer.id ? { ...p, muted: !p.muted } : p))
                      )
                    }
                    className="px-2 py-1 rounded-lg text-[10px] bg-white/5 hover:bg-white/10"
                  >
                    {peer.muted ? 'Unmute' : 'Mute'}
                  </button>
                  <button
                    onClick={() => {
                      setPeers((prev) => prev.filter((p) => p.id !== peer.id));
                      onPlaySound('leave');
                      onEmitPacket('kick', `${peer.name} removed by host`);
                      showToast(`Kicked ${peer.name}`);
                    }}
                    className="px-2 py-1 rounded-lg text-[10px] text-[#FF3B5C] bg-[#E11D48]/15"
                  >
                    Kick
                  </button>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* SCREEN 6: JOIN SCREEN */}
        {screen === 'join' && (
          <div className="flex-1 overflow-y-auto p-4 space-y-4 no-scrollbar">
            <div className="flex items-center justify-between">
              <div className="flex items-center gap-2">
                <button onClick={() => setScreen('home')} className="p-2 rounded-full hover:bg-white/5">
                  <ArrowLeft className="w-5 h-5" />
                </button>
                <h2 className="font-sora font-bold text-lg">Join LAN Room</h2>
              </div>
              <button
                onClick={() => setShowQrScanner(true)}
                className="w-10 h-10 rounded-full crimson-gradient crimson-glow flex items-center justify-center text-white"
                title="Scan Host QR"
              >
                <QrCode className="w-5 h-5" />
              </button>
            </div>

            {/* Radar Auto-Scan */}
            <div className={`rounded-3xl border p-4 flex items-center gap-4 ${cardBg}`}>
              <div className="relative w-12 h-12 rounded-full border border-[#E11D48]/50 flex items-center justify-center shrink-0">
                <div className="absolute inset-0 rounded-full border-t-2 border-[#FF3B5C] animate-radar-spin" />
                <Radio className="w-5 h-5 text-[#FF3B5C]" />
              </div>
              <div>
                <div className="font-sora font-semibold text-xs">Scanning Wi-Fi &amp; Hotspot</div>
                <div className={`font-mono-jb text-[10px] mt-0.5 ${mutedText}`}>
                  NSD _dealabschat._tcp · UDP :5001
                </div>
              </div>
            </div>

            {/* Discovered Hosts */}
            <div className="space-y-2">
              {rooms
                .filter((r) => !r.isPrivate)
                .map((room) => (
                  <div key={room.id} className={`rounded-2xl border p-3 flex items-center justify-between ${cardBg}`}>
                    <div className="min-w-0">
                      <div className="font-sora font-semibold text-xs flex items-center gap-1.5">
                        {room.passwordProtected && <Lock className="w-3 h-3 text-[#FF3B5C]" />}
                        {room.name}
                      </div>
                      <div className="font-mono-jb text-[10px] text-[#FF3B5C] mt-0.5">
                        {room.hostIp}:{room.port} · CODE {room.code}
                      </div>
                    </div>
                    <button
                      onClick={() => {
                        onPlaySound('join');
                        openRoom(room);
                      }}
                      className="px-4 py-1.5 rounded-full crimson-gradient text-white font-sora font-semibold text-xs"
                    >
                      Join
                    </button>
                  </div>
                ))}
            </div>

            {/* Manual Entry */}
            <div className="space-y-2.5 pt-2">
              <div className="font-sora font-semibold text-xs">Manual IP Connection</div>
              <div className="grid grid-cols-3 gap-2">
                <input
                  value={joinIp}
                  onChange={(e) => setJoinIp(e.target.value)}
                  placeholder="Host IP"
                  className={`col-span-2 px-3 py-2.5 rounded-2xl border font-mono-jb text-xs focus:outline-none focus:border-[#E11D48] ${cardBg}`}
                />
                <input
                  value={joinPort}
                  onChange={(e) => setJoinPort(e.target.value)}
                  placeholder="Port"
                  className={`px-3 py-2.5 rounded-2xl border font-mono-jb text-xs focus:outline-none focus:border-[#E11D48] ${cardBg}`}
                />
              </div>
              <input
                value={joinPass}
                onChange={(e) => setJoinPass(e.target.value)}
                type="password"
                placeholder="Room Password (if AES encrypted)"
                className={`w-full px-3.5 py-2.5 rounded-2xl border text-xs focus:outline-none focus:border-[#E11D48] ${cardBg}`}
              />
              <button
                onClick={() => {
                  onPlaySound('join');
                  openRoom(rooms[0]);
                }}
                className="w-full py-3 rounded-full crimson-gradient crimson-glow text-white font-sora font-semibold text-xs"
              >
                Connect via Socket
              </button>
            </div>

            {showQrScanner && (
              <div className="absolute inset-0 z-50 bg-black/95 flex flex-col items-center justify-center p-6 text-center">
                <div className="w-52 h-52 rounded-3xl border-2 border-[#FF3B5C] flex items-center justify-center relative">
                  <div className="absolute inset-x-4 h-0.5 bg-[#FF3B5C] animate-bounce" />
                  <QrCode className="w-16 h-16 text-white/30" />
                </div>
                <p className="mt-5 font-sora text-sm text-white">CameraX + ML Kit Barcode Scanner</p>
                <p className="mt-1 text-xs text-[#9A7F86]">Simulating QR decode for Crimson War Room...</p>
                <div className="mt-6 flex gap-3">
                  <button
                    onClick={() => {
                      setShowQrScanner(false);
                      onPlaySound('join');
                      openRoom(rooms[0]);
                    }}
                    className="px-5 py-2 rounded-full crimson-gradient text-xs font-semibold text-white"
                  >
                    Simulate Scan Match
                  </button>
                  <button
                    onClick={() => setShowQrScanner(false)}
                    className="px-4 py-2 rounded-full bg-white/10 text-xs text-white"
                  >
                    Cancel
                  </button>
                </div>
              </div>
            )}
          </div>
        )}

        {/* SCREEN 7: CHAT SCREEN (THE SHOWPIECE) */}
        {screen === 'chat' && activeRoom && (
          <div className={`relative flex-1 flex flex-col overflow-hidden ${wallpaperClass}`}>
            {/* Glass Top Bar */}
            <div className={`px-2.5 py-2.5 border-b backdrop-blur-md flex items-center gap-2 z-20 ${isLight ? 'bg-white/85 border-[#F3D2D9]' : 'bg-[#150D10]/85 border-[#2A1A1F]'}`}>
              <button onClick={() => setScreen('home')} className="p-1.5 rounded-full hover:bg-white/5">
                <ArrowLeft className="w-5 h-5" />
              </button>
              <div className="w-9 h-9 rounded-full p-0.5 crimson-gradient shrink-0">
                <div className={`w-full h-full rounded-full flex items-center justify-center text-sm ${isLight ? 'bg-white' : 'bg-[#150D10]'}`}>
                  {activeRoom.avatar}
                </div>
              </div>
              <div className="min-w-0 flex-1">
                <div className="font-sora font-semibold text-xs truncate flex items-center gap-1">
                  {activeRoom.name}
                  {activeRoom.passwordProtected && <Lock className="w-3 h-3 text-[#FF3B5C] shrink-0" />}
                </div>
                <div className="font-mono-jb text-[10px] flex items-center gap-1.5 truncate">
                  {typingPeer ? (
                    <span className="text-[#FF3B5C]">{typingPeer} is typing…</span>
                  ) : connectionState === 'Connected' ? (
                    <span className="text-[#10B981]">
                      ● {peers.filter((p) => p.online).length + 1} online · {settings.disappearingLabel !== 'Off' ? `⏱ ${settings.disappearingLabel}` : 'LAN'}
                    </span>
                  ) : (
                    <span className="text-[#F59E0B]">{connectionState}…</span>
                  )}
                </div>
              </div>
              <button onClick={() => setShowSearchBar((s) => !s)} className="p-1.5 rounded-full hover:bg-white/5">
                <Search className="w-4 h-4" />
              </button>
              <button onClick={() => setShowMembersSheet(true)} className="p-1.5 rounded-full hover:bg-white/5">
                <Users className="w-4 h-4" />
              </button>
              <button onClick={() => setShowChatMenu((s) => !s)} className="p-1.5 rounded-full hover:bg-white/5">
                <MoreVertical className="w-4 h-4" />
              </button>
            </div>

            {/* Inline Search Bar */}
            {showSearchBar && (
              <div className={`px-3 py-2 border-b flex items-center gap-2 z-20 ${surfaceBg}`}>
                <Search className="w-3.5 h-3.5 text-[#FF3B5C]" />
                <input
                  value={chatSearchQuery}
                  onChange={(e) => setChatSearchQuery(e.target.value)}
                  placeholder="Search messages in room..."
                  className="flex-1 bg-transparent text-xs focus:outline-none"
                />
                <button onClick={() => { setShowSearchBar(false); setChatSearchQuery(''); }}>
                  <X className="w-3.5 h-3.5" />
                </button>
              </div>
            )}

            {/* Chat Menu Dropdown */}
            {showChatMenu && (
              <div className={`absolute top-14 right-3 z-40 w-48 rounded-2xl border p-1.5 shadow-2xl ${surfaceBg}`}>
                <div className="px-3 py-1.5 text-[10px] font-mono-jb text-[#FF3B5C]">Disappearing Messages</div>
                {(['Off', '1 Hour', '24 Hours'] as const).map((opt) => (
                  <button
                    key={opt}
                    onClick={() => {
                      setSettings((s) => ({ ...s, disappearingLabel: opt }));
                      setShowChatMenu(false);
                      showToast(`Disappearing timer: ${opt}`);
                    }}
                    className="w-full text-left px-3 py-1.5 rounded-xl text-xs hover:bg-[#E11D48]/15 flex items-center justify-between"
                  >
                    <span>{opt}</span>
                    {settings.disappearingLabel === opt && <Check className="w-3 h-3 text-[#FF3B5C]" />}
                  </button>
                ))}
              </div>
            )}

            {/* Pinned Message Banner */}
            {pinnedMsg && (
              <div className={`px-3 py-1.5 border-b flex items-center justify-between gap-2 z-10 ${surfaceBg}`}>
                <div className="flex items-center gap-2 min-w-0">
                  <Pin className="w-3.5 h-3.5 text-[#FF3B5C] shrink-0" />
                  <span className="text-[11px] truncate">
                    <strong>{pinnedMsg.senderName}:</strong> {pinnedMsg.content}
                  </span>
                </div>
                <button
                  onClick={() =>
                    setMessages((prev) =>
                      prev.map((m) => (m.id === pinnedMsg.id ? { ...m, pinned: false } : m))
                    )
                  }
                  className="text-[10px] text-[#9A7F86]"
                >
                  Unpin
                </button>
              </div>
            )}

            {/* Message Feed */}
            <div
              ref={msgListRef}
              onScroll={(e) => {
                const el = e.currentTarget;
                setShowScrollBottom(el.scrollHeight - el.scrollTop - el.clientHeight > 120);
              }}
              className="flex-1 overflow-y-auto px-3 py-3 space-y-2 no-scrollbar"
            >
              {/* Floating Date Chip */}
              <div className="flex justify-center my-1">
                <span className={`px-3 py-1 rounded-full border text-[10px] font-mono-jb ${surfaceBg} ${mutedText}`}>
                  Today
                </span>
              </div>

              {roomMessages.map((msg, i) => {
                const prev = roomMessages[i - 1];
                const grouped = prev && prev.senderId === msg.senderId && prev.type !== 'system' && msg.type !== 'system';
                const matchesSearch =
                  chatSearchQuery.trim() &&
                  msg.content.toLowerCase().includes(chatSearchQuery.toLowerCase());

                if (msg.type === 'system') {
                  return (
                    <div key={msg.id} className="flex justify-center my-1.5">
                      <span className={`px-3 py-1 rounded-full border text-[10px] font-mono-jb ${surfaceBg} ${mutedText}`}>
                        {msg.content}
                      </span>
                    </div>
                  );
                }

                const reactionEntries = Object.entries(msg.reactions || {}).filter(([, users]) => users.length > 0);

                return (
                  <div
                    key={msg.id}
                    className={`flex flex-col ${msg.isMine ? 'items-end' : 'items-start'} ${
                      grouped ? 'mt-0.5' : 'mt-2'
                    } animate-bubble-spring`}
                  >
                    {msg.type === 'sticker' ? (
                      <div
                        onClick={() => setActionMsg(msg)}
                        className="text-5xl cursor-pointer py-1 px-2 hover:scale-105 transition-transform"
                      >
                        {msg.content}
                      </div>
                    ) : msg.type === 'gif' ? (
                      <div
                        onClick={() => setActionMsg(actionMsg?.id === msg.id ? null : msg)}
                        className={`w-44 rounded-2xl overflow-hidden border border-[#FF3B5C]/40 bg-gradient-to-br from-[#FF3B5C]/35 via-[#150D10] to-[#9F1239]/50 p-3 cursor-pointer shadow-lg`}
                      >
                        <div className="flex items-center justify-between text-[9px] font-mono-jb text-[#FF3B5C] mb-1">
                          <span>GIF</span>
                          <span>LOOPING</span>
                        </div>
                        <div className="h-20 flex flex-col items-center justify-center">
                          <span className="text-4xl animate-bounce">{msg.content}</span>
                          <span className="mt-1 font-sora font-bold text-[11px] text-white">
                            {msg.gifLabel || 'Crimson GIF'}
                          </span>
                        </div>
                        <div className="text-right text-[9px] font-mono-jb text-white/75">{msg.time}</div>
                      </div>
                    ) : (
                      <div
                        onClick={() => setActionMsg(actionMsg?.id === msg.id ? null : msg)}
                        style={{ fontSize: `${settings.fontSize - 1}px` }}
                        className={`relative max-w-[82%] px-3.5 py-2 cursor-pointer transition-all ${
                          msg.isMine
                            ? 'crimson-gradient text-white rounded-[20px] rounded-br-[4px] shadow-[0_6px_18px_-4px_rgba(225,29,72,0.45)]'
                            : `${cardBg} border rounded-[20px] rounded-bl-[4px]`
                        } ${matchesSearch ? 'ring-2 ring-[#FF3B5C]' : ''}`}
                      >
                        {!msg.isMine && !grouped && !activeRoom.isPrivate && (
                          <div
                            className="font-sora font-semibold text-[11px] mb-0.5"
                            style={{ color: msg.senderColor }}
                          >
                            {msg.senderName}
                          </div>
                        )}

                        {msg.replyTo && (
                          <div className="mb-1.5 px-2.5 py-1 rounded-xl bg-black/20 border-l-2 border-[#FF3B5C] text-[11px]">
                            <div className="font-semibold opacity-90">{msg.replyTo.sender}</div>
                            <div className="truncate opacity-75">{msg.replyTo.text}</div>
                          </div>
                        )}

                        {msg.type === 'image' ? (
                          <div
                            onClick={(e) => {
                              e.stopPropagation();
                              setLightboxImage({
                                caption: msg.imageCaption || 'LAN Shared Image',
                                url: msg.imageDataUrl,
                              });
                            }}
                            className="space-y-1.5"
                          >
                            {msg.imageDataUrl ? (
                              <img
                                src={msg.imageDataUrl}
                                alt={msg.imageCaption || 'Shared image'}
                                className="w-52 h-32 object-cover rounded-xl border border-white/15"
                              />
                            ) : (
                              <div className="w-48 h-28 rounded-xl bg-gradient-to-br from-[#FF3B5C]/40 via-[#150D10] to-[#9F1239]/50 border border-white/10 flex flex-col items-center justify-center text-xs">
                                <Camera className="w-6 h-6 text-white/80 mb-1" />
                                <span className="font-mono-jb text-[10px]">Tap for Pinch-Zoom</span>
                              </div>
                            )}
                            {msg.imageCaption && <div className="text-xs">{msg.imageCaption}</div>}
                          </div>
                        ) : msg.type === 'file' ? (
                          <div className="flex items-center gap-2.5 py-0.5 min-w-[180px]">
                            <div className="w-9 h-9 rounded-xl bg-black/25 flex items-center justify-center shrink-0">
                              <FileText className="w-4 h-4 text-white" />
                            </div>
                            <div className="min-w-0 flex-1">
                              <div className="text-xs font-semibold truncate">
                                {msg.fileName || msg.content}
                              </div>
                              <div className="text-[10px] font-mono-jb opacity-75">
                                {msg.fileSize || 'LAN File'} · Tap to save
                              </div>
                            </div>
                          </div>
                        ) : msg.type === 'voice' ? (
                          (() => {
                            const totalSec = Math.max(1, msg.voiceDurationSec || 4);
                            const isPlaying = playingVoiceId === msg.id;
                            const progressRatio = isPlaying ? Math.min(1, voiceElapsedSec / totalSec) : 0;
                            const shownSec = isPlaying ? voiceElapsedSec : totalSec;
                            const bars = [40, 75, 55, 95, 65, 85, 45, 70, 90, 50, 75, 60];
                            return (
                              <div className="flex items-center gap-2.5 py-0.5 min-w-[200px]">
                                <button
                                  onClick={(e) => {
                                    e.stopPropagation();
                                    if (isPlaying) {
                                      setPlayingVoiceId(null);
                                    } else {
                                      setVoiceElapsedSec(0);
                                      setPlayingVoiceId(msg.id);
                                      onPlaySound('reaction');
                                    }
                                  }}
                                  className="w-8 h-8 rounded-full bg-white/20 hover:bg-white/30 flex items-center justify-center shrink-0 transition-colors"
                                  title={isPlaying ? 'Pause Voice Note' : 'Play Voice Note'}
                                >
                                  {isPlaying ? (
                                    <Pause className="w-3.5 h-3.5" />
                                  ) : (
                                    <Play className="w-3.5 h-3.5 ml-0.5" />
                                  )}
                                </button>
                                <div className="flex-1 space-y-1">
                                  <div className="flex items-end gap-[2px] h-5">
                                    {bars.map((h, idx) => {
                                      const filled = isPlaying && idx / bars.length <= progressRatio;
                                      return (
                                        <div
                                          key={idx}
                                          style={{ height: `${h}%` }}
                                          className={`w-1 rounded-full transition-colors ${
                                            filled
                                              ? 'bg-white'
                                              : isPlaying
                                              ? 'bg-white/40 animate-pulse'
                                              : 'bg-white/55'
                                          }`}
                                        />
                                      );
                                    })}
                                  </div>
                                  <div className="flex items-center justify-between text-[9px] font-mono-jb opacity-80">
                                    <span>0:{String(shownSec).padStart(2, '0')}</span>
                                    <span>{isPlaying ? 'Playing' : 'Voice Note'}</span>
                                  </div>
                                </div>
                                <button
                                  onClick={(e) => {
                                    e.stopPropagation();
                                    setVoiceSpeed((s) => (s === 1 ? 1.5 : s === 1.5 ? 2 : 1));
                                  }}
                                  className="px-1.5 py-0.5 rounded bg-black/25 font-mono-jb text-[9px]"
                                >
                                  {voiceSpeed}x
                                </button>
                              </div>
                            );
                          })()
                        ) : (
                          <div className={`leading-snug break-words ${msg.deleted ? 'italic opacity-65' : ''}`}>
                            {msg.content.split(/(@\w+)/g).map((part, idx) =>
                              part.startsWith('@') ? (
                                <span key={idx} className="font-semibold underline decoration-[#FF3B5C]">
                                  {part}
                                </span>
                              ) : (
                                <span key={idx}>{part}</span>
                              )
                            )}
                          </div>
                        )}

                        {msg.linkPreview && (
                          <div className="mt-1.5 p-2 rounded-xl bg-black/25 text-[10px]">
                            <div className="font-semibold">{msg.linkPreview.title}</div>
                            <div className="font-mono-jb opacity-70">{msg.linkPreview.domain}</div>
                          </div>
                        )}

                        <div className="mt-1 flex items-center justify-end gap-1.5 text-[9px] font-mono-jb opacity-85">
                          {msg.starred && <Star className="w-2.5 h-2.5 fill-current" />}
                          {msg.edited && <span>edited</span>}
                          <span>{msg.time}</span>
                          {msg.isMine &&
                            (msg.status >= 2 ? (
                              <CheckCheck
                                className={`w-3 h-3 ${
                                  msg.status === 3 ? 'text-[#FFE4EA]' : 'text-white/60'
                                }`}
                              />
                            ) : (
                              <Check className="w-3 h-3 text-white/60" />
                            ))}
                        </div>
                      </div>
                    )}

                    {/* Reaction Chips */}
                    {reactionEntries.length > 0 && (
                      <button
                        onClick={() => setReactionDetailMsg(msg)}
                        className={`mt-1 px-2 py-0.5 rounded-full border text-[11px] flex items-center gap-1.5 ${surfaceBg}`}
                      >
                        {reactionEntries.map(([em, users]) => (
                          <span key={em}>
                            {em} <span className="font-mono-jb text-[10px]">{users.length}</span>
                          </span>
                        ))}
                      </button>
                    )}
                  </div>
                );
              })}
            </div>

            {/* Scroll to Bottom Button */}
            {showScrollBottom && (
              <button
                onClick={() => {
                  if (msgListRef.current) {
                    msgListRef.current.scrollTop = msgListRef.current.scrollHeight;
                  }
                }}
                className={`absolute bottom-20 right-4 z-20 w-9 h-9 rounded-full border flex items-center justify-center shadow-lg ${surfaceBg} text-[#FF3B5C]`}
              >
                <ArrowDown className="w-4 h-4" />
              </button>
            )}

            {/* Floating Reaction Picker + Action Menu */}
            {actionMsg && (
              <div className="px-3 pb-2 z-30 animate-pop-reaction">
                <div className={`rounded-2xl border p-2 shadow-2xl space-y-2 ${surfaceBg}`}>
                  <div className="flex items-center justify-between px-1">
                    {REACTION_EMOJIS.map((em) => (
                      <button
                        key={em}
                        onClick={() => toggleReaction(actionMsg, em)}
                        className="text-lg hover:scale-125 transition-transform"
                      >
                        {em}
                      </button>
                    ))}
                  </div>
                  <div className="flex flex-wrap gap-1.5 pt-1 border-t border-[#2A1A1F]">
                    <button
                      onClick={() => {
                        setReplyingTo(actionMsg);
                        setActionMsg(null);
                      }}
                      className="px-2.5 py-1 rounded-lg bg-white/5 text-[11px] flex items-center gap-1"
                    >
                      <Reply className="w-3 h-3" /> Reply
                    </button>
                    {actionMsg.isMine && !actionMsg.deleted && (
                      <button
                        onClick={() => {
                          setEditingMsg(actionMsg);
                          setInputText(actionMsg.content);
                          setActionMsg(null);
                        }}
                        className="px-2.5 py-1 rounded-lg bg-white/5 text-[11px] flex items-center gap-1"
                      >
                        <Edit3 className="w-3 h-3" /> Edit
                      </button>
                    )}
                    <button
                      onClick={() => {
                        setMessages((prev) =>
                          prev.map((m) => (m.id === actionMsg.id ? { ...m, pinned: !m.pinned } : m))
                        );
                        setActionMsg(null);
                      }}
                      className="px-2.5 py-1 rounded-lg bg-white/5 text-[11px] flex items-center gap-1"
                    >
                      <Pin className="w-3 h-3" /> Pin
                    </button>
                    <button
                      onClick={() => {
                        setMessages((prev) =>
                          prev.map((m) => (m.id === actionMsg.id ? { ...m, starred: !m.starred } : m))
                        );
                        setActionMsg(null);
                      }}
                      className="px-2.5 py-1 rounded-lg bg-white/5 text-[11px] flex items-center gap-1"
                    >
                      <Star className="w-3 h-3" /> Star
                    </button>
                    <button
                      onClick={() => {
                        navigator.clipboard?.writeText(actionMsg.content);
                        showToast('Copied');
                        setActionMsg(null);
                      }}
                      className="px-2.5 py-1 rounded-lg bg-white/5 text-[11px] flex items-center gap-1"
                    >
                      <Copy className="w-3 h-3" /> Copy
                    </button>
                    <button
                      onClick={() => {
                        setMessages((prev) =>
                          prev.map((m) =>
                            m.id === actionMsg.id
                              ? { ...m, deleted: true, content: 'Message deleted' }
                              : m
                          )
                        );
                        onEmitPacket('delete', actionMsg.id);
                        setActionMsg(null);
                      }}
                      className="px-2.5 py-1 rounded-lg bg-[#E11D48]/15 text-[#FF3B5C] text-[11px] flex items-center gap-1"
                    >
                      <Trash2 className="w-3 h-3" /> Delete
                    </button>
                  </div>
                </div>
              </div>
            )}

            {/* Reply / Edit Preview Bar */}
            {(replyingTo || editingMsg) && (
              <div className={`mx-3 mb-1.5 px-3 py-2 rounded-2xl border flex items-center justify-between gap-2 ${surfaceBg}`}>
                <div className="border-l-2 border-[#FF3B5C] pl-2 min-w-0">
                  <div className="text-[10px] font-semibold text-[#FF3B5C]">
                    {editingMsg ? 'Editing message' : `Replying to ${replyingTo?.senderName}`}
                  </div>
                  <div className="text-[11px] truncate opacity-80">
                    {editingMsg ? editingMsg.content : replyingTo?.content}
                  </div>
                </div>
                <button
                  onClick={() => {
                    setReplyingTo(null);
                    setEditingMsg(null);
                    setInputText('');
                  }}
                >
                  <X className="w-4 h-4" />
                </button>
              </div>
            )}

            {/* Hidden File & Image Pickers */}
            <input
              ref={imageInputRef}
              type="file"
              accept="image/*"
              className="hidden"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (!file) return;
                const reader = new FileReader();
                reader.onload = () => {
                  setPendingImagePreview({
                    url: String(reader.result || ''),
                    name: file.name,
                    sizeLabel: `${Math.max(1, Math.round(file.size / 1024))} KB`,
                  });
                  setImageCaptionInput('');
                  setShowAttachMenu(null);
                };
                reader.readAsDataURL(file);
                e.target.value = '';
              }}
            />
            <input
              ref={fileInputRef}
              type="file"
              className="hidden"
              onChange={(e) => {
                const file = e.target.files?.[0];
                if (!file) return;
                handleSendFileAttachment(
                  file.name,
                  `${Math.max(1, Math.round(file.size / 1024))} KB`
                );
                e.target.value = '';
              }}
            />

            {/* Quick Photo / File Attachment Chooser */}
            {showAttachMenu && (
              <div className={`mx-3 mb-2 p-2.5 rounded-2xl border flex items-center gap-2 z-30 ${surfaceBg}`}>
                {showAttachMenu === 'photo' ? (
                  <>
                    <button
                      onClick={() => imageInputRef.current?.click()}
                      className="flex-1 py-2 px-3 rounded-xl bg-[#E11D48]/15 border border-[#FF3B5C]/40 text-xs font-medium text-white flex items-center justify-center gap-1.5"
                    >
                      <ImageIcon className="w-3.5 h-3.5 text-[#FF3B5C]" /> Pick Gallery Photo
                    </button>
                    <button
                      onClick={() => {
                        setPendingImagePreview({
                          url: SAMPLE_CAMERA_SVG,
                          name: 'Crimson_Camera_Shot.jpg',
                          sizeLabel: '184 KB',
                        });
                        setImageCaptionInput('');
                        setShowAttachMenu(null);
                      }}
                      className="flex-1 py-2 px-3 rounded-xl bg-white/5 border border-white/10 text-xs font-medium flex items-center justify-center gap-1.5"
                    >
                      <Camera className="w-3.5 h-3.5 text-[#FF3B5C]" /> Sample Shot
                    </button>
                  </>
                ) : (
                  <>
                    <button
                      onClick={() => fileInputRef.current?.click()}
                      className="flex-1 py-2 px-3 rounded-xl bg-[#E11D48]/15 border border-[#FF3B5C]/40 text-xs font-medium text-white flex items-center justify-center gap-1.5"
                    >
                      <Paperclip className="w-3.5 h-3.5 text-[#FF3B5C]" /> Choose Local File
                    </button>
                    <button
                      onClick={() => handleSendFileAttachment('LAN_Specs_v2.pdf', '420 KB')}
                      className="flex-1 py-2 px-3 rounded-xl bg-white/5 border border-white/10 text-xs font-medium flex items-center justify-center gap-1.5"
                    >
                      <FileText className="w-3.5 h-3.5 text-[#FF3B5C]" /> Sample PDF
                    </button>
                  </>
                )}
                <button onClick={() => setShowAttachMenu(null)} className="p-1.5 text-[#9A7F86]">
                  <X className="w-4 h-4" />
                </button>
              </div>
            )}

            {/* 3-Tab Emoji / GIFs / Crimson Sticker Tray */}
            {showEmojiTray && (
              <div className={`mx-3 mb-2 p-3 rounded-2xl border space-y-2.5 ${surfaceBg}`}>
                <div className="flex items-center gap-1.5 border-b border-[#2A1A1F] pb-2">
                  {(
                    [
                      ['emoji', 'Emoji'],
                      ['gifs', 'GIFs'],
                      ['stickers', 'Stickers'],
                    ] as const
                  ).map(([tabId, label]) => (
                    <button
                      key={tabId}
                      onClick={() => setTrayTab(tabId)}
                      className={`px-3 py-1 rounded-full text-[11px] font-sora font-semibold transition-colors ${
                        trayTab === tabId
                          ? 'crimson-gradient text-white'
                          : `${mutedText} hover:text-white`
                      }`}
                    >
                      {label}
                    </button>
                  ))}
                  <button
                    onClick={() => setShowEmojiTray(false)}
                    className="ml-auto p-1 text-[#9A7F86] hover:text-white"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>

                {trayTab === 'emoji' && (
                  <div className="grid grid-cols-8 gap-1.5 py-1">
                    {['🔥', '❤️', '😂', '⚡', '🛡️', '👀', '🎉', '💯', '😎', '🙏', '🚀', '📡', '💬', '👍', '✨', '👑'].map((em) => (
                      <button
                        key={em}
                        onClick={() => setInputText((t) => t + em)}
                        className="text-lg hover:scale-125 transition-transform py-0.5"
                      >
                        {em}
                      </button>
                    ))}
                  </div>
                )}

                {trayTab === 'gifs' && (
                  <div className="grid grid-cols-3 gap-2">
                    {CRIMSON_GIFS.map((gif) => (
                      <button
                        key={gif.id}
                        onClick={() => handleSendGif(gif)}
                        className={`rounded-xl border border-[#FF3B5C]/30 bg-gradient-to-br ${gif.gradient} p-2 text-center hover:scale-[1.03] transition-transform`}
                      >
                        <div className="text-2xl animate-pulse">{gif.emoji}</div>
                        <div className="text-[10px] font-sora font-semibold text-white mt-0.5 truncate">
                          {gif.label}
                        </div>
                        <div className="text-[8px] font-mono-jb text-[#FFE4EA]/80">{gif.sub}</div>
                      </button>
                    ))}
                  </div>
                )}

                {trayTab === 'stickers' && (
                  <div>
                    <div className="text-[10px] font-mono-jb text-[#FF3B5C] mb-1.5">Crimson Sticker Pack</div>
                    <div className="grid grid-cols-6 gap-1.5">
                      {CRIMSON_STICKERS.map((s) => (
                        <button
                          key={s.id}
                          onClick={() => handleSendSticker(s.glyph, s.label)}
                          className="p-1.5 rounded-xl bg-[#E11D48]/10 hover:bg-[#E11D48]/25 text-2xl flex items-center justify-center"
                          title={s.label}
                        >
                          {s.glyph}
                        </button>
                      ))}
                    </div>
                  </div>
                )}
              </div>
            )}

            {/* Floating Glass Input Pill (WhatsApp-style Recording Bar when active) */}
            <div className="px-2.5 pb-2.5">
              {recordingVoice ? (
                <div
                  onPointerMove={(e) => {
                    if (!recordingLocked && micDragStartRef.current) {
                      const dx = e.clientX - micDragStartRef.current.x;
                      const dy = e.clientY - micDragStartRef.current.y;
                      if (dx < -60) {
                        micDragStartRef.current = null;
                        cancelVoiceRecording();
                      } else if (dy < -40) {
                        micDragStartRef.current = null;
                        setRecordingLocked(true);
                      }
                    }
                  }}
                  onPointerUp={() => {
                    micDragStartRef.current = null;
                  }}
                  className={`rounded-full border border-[#FF3B5C]/60 px-3 py-1.5 flex items-center justify-between gap-2 ${cardBg}`}
                >
                  {recordingLocked ? (
                    <>
                      <button
                        onClick={cancelVoiceRecording}
                        className="p-2 rounded-full bg-[#E11D48]/15 text-[#FF3B5C] hover:bg-[#E11D48]/30"
                        title="Discard Recording"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                      <div className="flex items-center gap-2">
                        <span className="w-2.5 h-2.5 rounded-full bg-[#FF3B5C] animate-ping" />
                        <span className="font-mono-jb text-xs text-white">
                          0:{String(recordingSeconds).padStart(2, '0')}
                        </span>
                        <span className="text-[10px] font-mono-jb text-[#FF3B5C]">LOCKED</span>
                      </div>
                      <button
                        onClick={sendVoiceRecording}
                        className="w-9 h-9 rounded-full crimson-gradient crimson-glow text-white flex items-center justify-center shrink-0"
                        title="Send Voice Note"
                      >
                        <Send className="w-4 h-4" />
                      </button>
                    </>
                  ) : (
                    <>
                      <div className="flex items-center gap-2 min-w-0">
                        <span className="w-2.5 h-2.5 rounded-full bg-[#FF3B5C] animate-ping shrink-0" />
                        <span className="font-mono-jb text-xs text-white shrink-0">
                          0:{String(recordingSeconds).padStart(2, '0')}
                        </span>
                        <button
                          onClick={cancelVoiceRecording}
                          className="text-[11px] text-[#9A7F86] hover:text-[#FF3B5C] truncate"
                        >
                          ◀ Slide / Cancel
                        </button>
                      </div>
                      <div className="flex items-center gap-1.5 shrink-0">
                        <button
                          onClick={() => setRecordingLocked(true)}
                          className="p-2 rounded-full bg-white/10 text-[#FF3B5C] hover:bg-white/20"
                          title="Lock Hands-Free"
                        >
                          <Unlock className="w-3.5 h-3.5" />
                        </button>
                        <button
                          onClick={sendVoiceRecording}
                          className="w-9 h-9 rounded-full crimson-gradient crimson-glow text-white flex items-center justify-center"
                          title="Send Voice Note"
                        >
                          <Send className="w-4 h-4" />
                        </button>
                      </div>
                    </>
                  )}
                </div>
              ) : (
                <div className={`rounded-full border px-2 py-1.5 flex items-center gap-1 backdrop-blur-md ${cardBg}`}>
                  <button
                    onClick={() => {
                      setShowAttachMenu(null);
                      setShowEmojiTray((v) => !v);
                    }}
                    className={`p-2 rounded-full ${showEmojiTray ? 'text-[#FF3B5C]' : mutedText} hover:text-[#FF3B5C]`}
                    title="Emoji, GIFs & Stickers"
                  >
                    <Smile className="w-4 h-4" />
                  </button>
                  <input
                    value={inputText}
                    onChange={(e) => setInputText(e.target.value)}
                    onKeyDown={(e) => e.key === 'Enter' && handleSendMessage()}
                    placeholder="Message on LAN…"
                    className="flex-1 min-w-0 bg-transparent text-xs px-1 focus:outline-none"
                  />
                  <button
                    onClick={() => {
                      setShowEmojiTray(false);
                      setShowAttachMenu((m) => (m === 'file' ? null : 'file'));
                    }}
                    className={`p-1.5 rounded-full shrink-0 ${showAttachMenu === 'file' ? 'text-[#FF3B5C]' : mutedText} hover:text-[#FF3B5C]`}
                    title="Attach File"
                  >
                    <Paperclip className="w-4 h-4" />
                  </button>
                  <button
                    onClick={() => {
                      setShowEmojiTray(false);
                      setShowAttachMenu((m) => (m === 'photo' ? null : 'photo'));
                    }}
                    className={`p-1.5 rounded-full shrink-0 ${showAttachMenu === 'photo' ? 'text-[#FF3B5C]' : mutedText} hover:text-[#FF3B5C]`}
                    title="Send Photo with Preview"
                  >
                    <Camera className="w-4 h-4" />
                  </button>
                  {inputText.trim() ? (
                    <button
                      onClick={handleSendMessage}
                      className="w-9 h-9 rounded-full crimson-gradient crimson-glow text-white flex items-center justify-center active:scale-90 transition-transform shrink-0"
                      title="Send Message"
                    >
                      <Send className="w-4 h-4" />
                    </button>
                  ) : (
                    <button
                      onPointerDown={(e) => {
                        micDragStartRef.current = { x: e.clientX, y: e.clientY };
                      }}
                      onClick={startVoiceRecording}
                      className="w-9 h-9 rounded-full crimson-gradient crimson-glow text-white flex items-center justify-center active:scale-90 transition-transform shrink-0"
                      title="Record Voice Note (WhatsApp Style)"
                    >
                      <Mic className="w-4 h-4" />
                    </button>
                  )}
                </div>
              )}
            </div>

            {/* Online Members Bottom Sheet */}
            {showMembersSheet && (
              <div className="absolute inset-0 z-50 bg-black/70 flex flex-col justify-end">
                <div className={`rounded-t-3xl border-t p-4 space-y-3 max-h-[75%] overflow-y-auto ${surfaceBg}`}>
                  <div className="flex items-center justify-between">
                    <div className="font-sora font-bold text-sm">Online Members ({peers.length})</div>
                    <button onClick={() => setShowMembersSheet(false)}>
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                  <p className={`text-[11px] ${mutedText}`}>Tap any member to start a private 1-on-1 LAN chat.</p>
                  {peers.map((peer) => (
                    <div key={peer.id} className={`rounded-2xl border p-2.5 flex items-center gap-3 ${cardBg}`}>
                      <span className="text-2xl">{peer.avatar}</span>
                      <div className="flex-1 min-w-0">
                        <div className="text-xs font-semibold">{peer.name}</div>
                        <div className={`text-[10px] truncate ${mutedText}`}>{peer.about}</div>
                      </div>
                      <button
                        onClick={() => startPrivateChat(peer)}
                        className="px-2.5 py-1 rounded-full crimson-gradient text-[10px] font-semibold text-white"
                      >
                        1-on-1
                      </button>
                      <button
                        onClick={() =>
                          setPeers((prev) =>
                            prev.map((p) => (p.id === peer.id ? { ...p, blocked: !p.blocked } : p))
                          )
                        }
                        className="px-2 py-1 rounded-lg bg-white/5 text-[10px]"
                      >
                        {peer.blocked ? 'Unblock' : 'Block'}
                      </button>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* Reaction Who-Reacted Sheet */}
            {reactionDetailMsg && (
              <div className="absolute inset-0 z-50 bg-black/70 flex items-center justify-center p-5">
                <div className={`w-full rounded-3xl border p-4 space-y-2.5 ${surfaceBg}`}>
                  <div className="flex items-center justify-between">
                    <span className="font-sora font-bold text-sm">Reactions</span>
                    <button onClick={() => setReactionDetailMsg(null)}>
                      <X className="w-4 h-4" />
                    </button>
                  </div>
                  {Object.entries(reactionDetailMsg.reactions).map(([em, users]) => (
                    <div key={em} className="flex items-center justify-between text-xs py-1">
                      <span>{em}</span>
                      <span className={mutedText}>{users.join(', ')}</span>
                    </div>
                  ))}
                </div>
              </div>
            )}

            {/* Photo Preview Before Send Modal */}
            {pendingImagePreview && (
              <div className="absolute inset-0 z-50 bg-[#0B0709] flex flex-col justify-between p-4">
                <div className="flex items-center justify-between">
                  <button
                    onClick={() => {
                      setPendingImagePreview(null);
                      setImageCaptionInput('');
                    }}
                    className="p-2 rounded-full bg-white/10 text-white"
                  >
                    <X className="w-4 h-4" />
                  </button>
                  <div className="text-center">
                    <div className="font-sora font-semibold text-xs text-white">Preview Photo</div>
                    <div className="font-mono-jb text-[10px] text-[#9A7F86]">
                      {pendingImagePreview.name} · {pendingImagePreview.sizeLabel}
                    </div>
                  </div>
                  <div className="w-8" />
                </div>

                <div className="flex-1 flex items-center justify-center py-4 overflow-hidden">
                  <img
                    src={pendingImagePreview.url}
                    alt="Preview before send"
                    className="max-h-full max-w-full rounded-2xl border border-[#FF3B5C]/40 object-contain"
                  />
                </div>

                <div className="flex items-center gap-2 pb-2">
                  <input
                    value={imageCaptionInput}
                    onChange={(e) => setImageCaptionInput(e.target.value)}
                    onKeyDown={(e) => e.key === 'Enter' && handleConfirmSendImage()}
                    placeholder="Add a caption before sending…"
                    className="flex-1 px-4 py-2.5 rounded-full bg-[#1E1216] border border-[#2A1A1F] text-xs text-white focus:outline-none focus:border-[#E11D48]"
                  />
                  <button
                    onClick={handleConfirmSendImage}
                    className="w-10 h-10 rounded-full crimson-gradient crimson-glow text-white flex items-center justify-center shrink-0"
                    title="Send Photo"
                  >
                    <Send className="w-4 h-4" />
                  </button>
                </div>
              </div>
            )}

            {/* Full-screen Image Pinch-Zoom Lightbox */}
            {lightboxImage && (
              <div className="absolute inset-0 z-50 bg-black flex flex-col justify-between p-4">
                <div className="flex justify-between items-center">
                  <span className="font-mono-jb text-xs text-white/70">Pinch-Zoom Viewer</span>
                  <button onClick={() => setLightboxImage(null)} className="p-2 rounded-full bg-white/10 text-white">
                    <X className="w-4 h-4" />
                  </button>
                </div>
                {lightboxImage.url ? (
                  <img
                    src={lightboxImage.url}
                    alt={lightboxImage.caption}
                    className="max-h-80 w-full rounded-2xl border border-white/10 object-contain"
                  />
                ) : (
                  <div className="rounded-2xl bg-gradient-to-br from-[#FF3B5C]/40 via-[#150D10] to-[#9F1239]/50 border border-white/10 h-72 flex flex-col items-center justify-center">
                    <Camera className="w-12 h-12 text-white/80 mb-2" />
                    <span className="font-sora text-sm text-white">LAN Image Asset</span>
                  </div>
                )}
                <p className="text-xs text-center text-white/80 pb-4">{lightboxImage.caption}</p>
              </div>
            )}
          </div>
        )}

        {/* SCREEN 8: SETTINGS */}
        {screen === 'settings' && (
          <div className="flex-1 overflow-y-auto p-4 space-y-4 no-scrollbar">
            <div className="flex items-center gap-2">
              <button onClick={() => setScreen('home')} className="p-2 rounded-full hover:bg-white/5">
                <ArrowLeft className="w-5 h-5" />
              </button>
              <h2 className="font-sora font-bold text-lg">Settings</h2>
            </div>

            {/* Appearance */}
            <div className={`rounded-3xl border p-4 space-y-3 ${cardBg}`}>
              <div className="font-sora font-semibold text-xs text-[#FF3B5C]">Appearance</div>
              <div className="grid grid-cols-3 gap-1.5">
                {(['dark', 'amoled', 'light'] as const).map((t) => (
                  <button
                    key={t}
                    onClick={() => setSettings((s) => ({ ...s, theme: t }))}
                    className={`py-2 rounded-xl text-xs font-medium capitalize border ${
                      settings.theme === t
                        ? 'crimson-gradient text-white border-transparent'
                        : `${surfaceBg}`
                    }`}
                  >
                    {t}
                  </button>
                ))}
              </div>
              <div>
                <div className={`text-[11px] mb-1.5 ${mutedText}`}>Chat Wallpaper</div>
                <div className="flex flex-wrap gap-1.5">
                  {WALLPAPER_NAMES.map((wp, idx) => (
                    <button
                      key={wp}
                      onClick={() => setSettings((s) => ({ ...s, wallpaper: idx }))}
                      className={`px-2.5 py-1 rounded-lg text-[10px] border ${
                        settings.wallpaper === idx
                          ? 'border-[#FF3B5C] bg-[#E11D48]/20 text-white'
                          : `${surfaceBg} ${mutedText}`
                      }`}
                    >
                      {wp}
                    </button>
                  ))}
                </div>
              </div>
            </div>

            {/* SoundPool & Haptics */}
            <div className={`rounded-3xl border p-4 space-y-3 ${cardBg}`}>
              <div className="font-sora font-semibold text-xs text-[#FF3B5C]">SoundPool &amp; Haptics</div>
              <label className="flex items-center justify-between text-xs">
                <span>Master Sound Effects</span>
                <input
                  type="checkbox"
                  checked={settings.soundEnabled}
                  onChange={(e) => setSettings((s) => ({ ...s, soundEnabled: e.target.checked }))}
                  className="accent-[#E11D48] w-4 h-4"
                />
              </label>
              <div>
                <div className="flex justify-between text-[11px] mb-1">
                  <span className={mutedText}>Volume</span>
                  <span className="font-mono-jb">{Math.round(settings.soundVolume * 100)}%</span>
                </div>
                <input
                  type="range"
                  min={0}
                  max={1}
                  step={0.05}
                  value={settings.soundVolume}
                  onChange={(e) => setSettings((s) => ({ ...s, soundVolume: Number(e.target.value) }))}
                  className="w-full accent-[#E11D48]"
                />
              </div>
              <div className="grid grid-cols-3 gap-1.5">
                {(['crimson', 'minimal', 'retro'] as SoundPack[]).map((pk) => (
                  <button
                    key={pk}
                    onClick={() => {
                      setSettings((s) => ({ ...s, soundPack: pk }));
                      onPlaySound('received_chat');
                    }}
                    className={`py-1.5 rounded-xl text-xs capitalize border ${
                      settings.soundPack === pk
                        ? 'crimson-gradient text-white border-transparent'
                        : `${surfaceBg}`
                    }`}
                  >
                    {pk}
                  </button>
                ))}
              </div>
              <div className="flex flex-wrap gap-1.5 pt-1">
                {(
                  [
                    ['sent', 'Sent'],
                    ['received_chat', 'Recv'],
                    ['received_notif', 'Notif'],
                    ['join', 'Join'],
                    ['leave', 'Leave'],
                    ['reaction', 'React'],
                    ['error', 'Error'],
                  ] as Array<[SoundEvent, string]>
                ).map(([ev, label]) => (
                  <button
                    key={ev}
                    onClick={() => onPlaySound(ev)}
                    className={`px-2.5 py-1 rounded-lg text-[10px] border flex items-center gap-1 ${surfaceBg}`}
                  >
                    <Volume2 className="w-2.5 h-2.5 text-[#FF3B5C]" /> {label}
                  </button>
                ))}
              </div>
            </div>

            {/* Privacy & App Lock */}
            <div className={`rounded-3xl border p-4 space-y-2.5 ${cardBg}`}>
              <div className="font-sora font-semibold text-xs text-[#FF3B5C]">Privacy &amp; Security</div>
              <label className="flex items-center justify-between text-xs">
                <span>Read Receipts (Crimson ✓✓)</span>
                <input
                  type="checkbox"
                  checked={settings.readReceipts}
                  onChange={(e) => setSettings((s) => ({ ...s, readReceipts: e.target.checked }))}
                  className="accent-[#E11D48] w-4 h-4"
                />
              </label>
              <label className="flex items-center justify-between text-xs">
                <span>App Lock (PIN: {settings.appLockPin})</span>
                <input
                  type="checkbox"
                  checked={settings.appLockEnabled}
                  onChange={(e) => setSettings((s) => ({ ...s, appLockEnabled: e.target.checked }))}
                  className="accent-[#E11D48] w-4 h-4"
                />
              </label>
              <button
                onClick={() => setScreen('applock')}
                className="w-full py-2 rounded-xl bg-white/5 text-xs text-[#FF3B5C] flex items-center justify-between px-3"
              >
                <span>Test App Lock Screen</span>
                <ChevronRight className="w-3.5 h-3.5" />
              </button>
            </div>

            <div className={`text-center font-mono-jb text-[10px] pb-4 ${mutedText}`}>
              DEA Labs Land Chat · Developer: DEA Labs
            </div>
          </div>
        )}

        {/* SCREEN 9: APP LOCK */}
        {screen === 'applock' && (
          <div className="flex-1 flex flex-col items-center justify-center p-6 text-center space-y-5">
            <div className="w-16 h-16 rounded-3xl bg-[#1E1216] border border-[#E11D48] flex items-center justify-center text-[#FF3B5C]">
              <Lock className="w-8 h-8" />
            </div>
            <div>
              <h2 className="font-sora font-bold text-xl">Land Chat Locked</h2>
              <p className={`text-xs mt-1 ${mutedText}`}>Enter PIN (default 2026) or use Biometric</p>
            </div>
            <input
              type="password"
              value={pinEntry}
              onChange={(e) => {
                setPinEntry(e.target.value);
                setPinError(false);
              }}
              placeholder="••••"
              maxLength={4}
              className={`w-40 text-center py-3 rounded-2xl border font-mono-jb text-lg tracking-[0.5em] ${cardBg}`}
            />
            {pinError && <div className="text-xs text-[#FF3B5C]">Incorrect PIN (hint: 2026)</div>}
            <button
              onClick={() => {
                if (pinEntry === settings.appLockPin) {
                  setPinEntry('');
                  setScreen('home');
                } else {
                  setPinError(true);
                  onPlaySound('error');
                }
              }}
              className="w-44 py-3 rounded-full crimson-gradient crimson-glow text-white font-sora font-semibold text-sm"
            >
              Unlock
            </button>
            <button
              onClick={() => setScreen('home')}
              className="text-xs text-[#FF3B5C] font-medium"
            >
              Simulate Fingerprint Unlock
            </button>
          </div>
        )}

        {/* Android Gesture Pill */}
        <div className="h-5 flex items-center justify-center shrink-0">
          <div className="w-28 h-1 rounded-full bg-white/25" />
        </div>
      </div>
    </div>
  );
}
