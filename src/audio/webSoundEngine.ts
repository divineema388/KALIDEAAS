export type SoundPack = 'crimson' | 'minimal' | 'retro';
export type SoundEvent =
  | 'sent'
  | 'received_chat'
  | 'received_notif'
  | 'join'
  | 'leave'
  | 'reaction'
  | 'rec_start'
  | 'rec_stop'
  | 'error';

class WebSoundEngine {
  private ctx: AudioContext | null = null;

  private getCtx(): AudioContext | null {
    if (typeof window === 'undefined') return null;
    if (!this.ctx) {
      const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
      if (AudioCtx) {
        this.ctx = new AudioCtx();
      }
    }
    if (this.ctx && this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => {});
    }
    return this.ctx;
  }

  play(event: SoundEvent, pack: SoundPack = 'crimson', volume = 0.8, enabled = true) {
    if (!enabled) return;
    const ctx = this.getCtx();
    if (!ctx) return;

    const now = ctx.currentTime;
    const master = ctx.createGain();
    master.gain.setValueAtTime(Math.max(0.01, Math.min(1, volume)) * 0.28, now);
    master.connect(ctx.destination);

    const tone = (
      freqStart: number,
      freqEnd: number,
      duration: number,
      delay = 0,
      type: OscillatorType = 'sine',
      gainVal = 1
    ) => {
      const osc = ctx.createOscillator();
      const g = ctx.createGain();
      osc.type = type;
      osc.frequency.setValueAtTime(freqStart, now + delay);
      if (freqEnd !== freqStart) {
        osc.frequency.exponentialRampToValueAtTime(Math.max(40, freqEnd), now + delay + duration);
      }
      g.gain.setValueAtTime(0.001, now + delay);
      g.gain.linearRampToValueAtTime(gainVal, now + delay + 0.008);
      g.gain.exponentialRampToValueAtTime(0.001, now + delay + duration);
      osc.connect(g);
      g.connect(master);
      osc.start(now + delay);
      osc.stop(now + delay + duration + 0.02);
    };

    if (pack === 'retro') {
      switch (event) {
        case 'sent':
          tone(440, 660, 0.09, 0, 'square', 0.6);
          break;
        case 'received_chat':
          tone(587, 880, 0.11, 0, 'square', 0.6);
          break;
        case 'received_notif':
          tone(523, 523, 0.07, 0, 'square', 0.55);
          tone(659, 659, 0.07, 0.08, 'square', 0.55);
          tone(1046, 1046, 0.1, 0.16, 'square', 0.55);
          break;
        case 'join':
          tone(523, 784, 0.14, 0, 'square', 0.55);
          break;
        case 'leave':
          tone(587, 392, 0.14, 0, 'square', 0.5);
          break;
        case 'reaction':
          tone(980, 1320, 0.06, 0, 'square', 0.5);
          break;
        case 'rec_start':
          tone(660, 880, 0.07, 0, 'square', 0.5);
          break;
        case 'rec_stop':
          tone(880, 520, 0.08, 0, 'square', 0.5);
          break;
        case 'error':
          tone(220, 180, 0.14, 0, 'sawtooth', 0.7);
          tone(180, 140, 0.16, 0.16, 'sawtooth', 0.7);
          break;
      }
      return;
    }

    if (pack === 'minimal') {
      switch (event) {
        case 'sent':
          tone(620, 740, 0.07, 0, 'sine', 0.75);
          break;
        case 'received_chat':
          tone(988, 988, 0.09, 0, 'sine', 0.75);
          break;
        case 'received_notif':
          tone(1174, 1174, 0.14, 0, 'sine', 0.8);
          break;
        case 'join':
          tone(587, 784, 0.12, 0, 'sine', 0.7);
          break;
        case 'leave':
          tone(587, 440, 0.12, 0, 'sine', 0.6);
          break;
        case 'reaction':
          tone(1100, 1400, 0.05, 0, 'sine', 0.7);
          break;
        case 'rec_start':
          tone(700, 920, 0.07, 0, 'sine', 0.65);
          break;
        case 'rec_stop':
          tone(920, 620, 0.07, 0, 'sine', 0.65);
          break;
        case 'error':
          tone(240, 210, 0.12, 0, 'triangle', 0.8);
          tone(200, 180, 0.14, 0.14, 'triangle', 0.8);
          break;
      }
      return;
    }

    // Crimson (Default)
    switch (event) {
      case 'sent':
        tone(420, 920, 0.11, 0, 'sine', 0.85);
        break;
      case 'received_chat':
        tone(880, 880, 0.12, 0, 'sine', 0.8);
        tone(1320, 1320, 0.12, 0.02, 'triangle', 0.45);
        break;
      case 'received_notif':
        tone(784, 784, 0.11, 0, 'sine', 0.85);
        tone(1046.5, 1046.5, 0.2, 0.11, 'sine', 0.9);
        break;
      case 'join':
        tone(523.25, 523.25, 0.1, 0, 'sine', 0.75);
        tone(659.25, 659.25, 0.1, 0.09, 'sine', 0.75);
        tone(783.99, 783.99, 0.16, 0.18, 'sine', 0.85);
        break;
      case 'leave':
        tone(587.33, 587.33, 0.11, 0, 'sine', 0.7);
        tone(440, 440, 0.18, 0.11, 'sine', 0.65);
        break;
      case 'reaction':
        tone(960, 1480, 0.065, 0, 'sine', 0.8);
        break;
      case 'rec_start':
        tone(660, 1100, 0.085, 0, 'triangle', 0.75);
        break;
      case 'rec_stop':
        tone(880, 500, 0.095, 0, 'triangle', 0.75);
        break;
      case 'error':
        tone(220, 195, 0.13, 0, 'sawtooth', 0.6);
        tone(195, 165, 0.16, 0.14, 'sawtooth', 0.6);
        break;
    }
  }
}

export const webSoundEngine = new WebSoundEngine();
