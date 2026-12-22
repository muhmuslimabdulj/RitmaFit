/**
 * RitmaFit — Audio cue offline berbasis Web Audio API (tanpa file mp3 eksternal).
 * Menyediakan bunyi tick 3-2-1, mulai kerja, istirahat, ganti sisi kiri/kanan, dan selesai sesi.
 */

let audioCtx = null;

function ensureCtx() {
  if (typeof window === 'undefined') return null;
  const Ctx = window.AudioContext || window.webkitAudioContext;
  if (!Ctx) return null;
  if (!audioCtx) {
    try {
      audioCtx = new Ctx();
    } catch {
      return null;
    }
  }
  if (audioCtx.state === 'suspended') {
    audioCtx.resume().catch(() => {});
  }
  return audioCtx;
}

function playTone(freq, durationMs, type = 'sine', volume = 0.16, startDelayMs = 0) {
  const ctx = ensureCtx();
  if (!ctx) return;
  try {
    const start = ctx.currentTime + startDelayMs / 1000;
    const end = start + durationMs / 1000;
    const osc = ctx.createOscillator();
    const gain = ctx.createGain();
    osc.type = type;
    osc.frequency.setValueAtTime(freq, start);
    gain.gain.setValueAtTime(0.0001, start);
    gain.gain.exponentialRampToValueAtTime(volume, start + 0.015);
    gain.gain.exponentialRampToValueAtTime(0.0001, end);
    osc.connect(gain);
    gain.connect(ctx.destination);
    osc.start(start);
    osc.stop(end + 0.02);
  } catch {
    // Abaikan jika browser memblokir autoplay audio
  }
}

export function unlockAudio() {
  ensureCtx();
}

export function playCue(kind, enabled = true) {
  if (!enabled) return;
  switch (kind) {
    case 'tick':
      playTone(620, 75, 'sine', 0.12);
      break;
    case 'start_work':
      playTone(587.33, 120, 'triangle', 0.18, 0);
      playTone(880, 180, 'triangle', 0.2, 110);
      break;
    case 'rest':
      playTone(523.25, 130, 'sine', 0.15, 0);
      playTone(392, 220, 'sine', 0.14, 120);
      break;
    case 'switch_side':
      playTone(740, 100, 'triangle', 0.18, 0);
      playTone(740, 100, 'triangle', 0.18, 130);
      playTone(987.77, 170, 'triangle', 0.18, 260);
      break;
    case 'complete':
      playTone(523.25, 140, 'triangle', 0.18, 0);
      playTone(659.25, 140, 'triangle', 0.18, 130);
      playTone(783.99, 160, 'triangle', 0.18, 260);
      playTone(1046.5, 340, 'triangle', 0.22, 410);
      break;
    default:
      playTone(520, 80, 'sine', 0.1);
  }
}
