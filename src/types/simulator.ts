import { SoundPack } from '../audio/webSoundEngine';

export type ScreenId =
  | 'splash'
  | 'onboarding'
  | 'profile'
  | 'home'
  | 'host'
  | 'join'
  | 'chat'
  | 'settings'
  | 'applock';

export type ThemeMode = 'dark' | 'amoled' | 'light';

export interface SimPeer {
  id: string;
  name: string;
  avatar: string;
  color: string;
  about: string;
  online: boolean;
  muted: boolean;
  blocked: boolean;
}

export interface SimMessage {
  id: string;
  roomId: string;
  senderId: string;
  senderName: string;
  senderColor: string;
  type: 'message' | 'system' | 'voice' | 'image' | 'sticker' | 'gif' | 'file';
  content: string;
  time: string;
  isMine: boolean;
  status: 0 | 1 | 2 | 3; // 0=clock, 1=sent, 2=delivered, 3=seen
  replyTo?: { sender: string; text: string };
  reactions: Record<string, string[]>;
  edited?: boolean;
  deleted?: boolean;
  pinned?: boolean;
  starred?: boolean;
  voiceDurationSec?: number;
  imageCaption?: string;
  imageDataUrl?: string;
  fileName?: string;
  fileSize?: string;
  gifLabel?: string;
  linkPreview?: { title: string; domain: string };
}

export interface SimRoom {
  id: string;
  name: string;
  code: string;
  hostIp: string;
  port: number;
  passwordProtected: boolean;
  isHostedByMe?: boolean;
  isPrivate?: boolean;
  lastMessage: string;
  lastTime: string;
  unread: number;
  pinned: boolean;
  archived: boolean;
  avatar: string;
}

export interface SimPacketLog {
  id: string;
  direction: 'OUT' | 'IN';
  json: string;
  timestamp: string;
}

export interface SimSettings {
  theme: ThemeMode;
  wallpaper: number; // 0..4
  fontSize: number; // 13..18
  soundEnabled: boolean;
  soundVolume: number;
  soundPack: SoundPack;
  vibrationEnabled: boolean;
  readReceipts: boolean;
  appLockEnabled: boolean;
  appLockPin: string;
  disappearingLabel: 'Off' | '1 Hour' | '24 Hours';
}
