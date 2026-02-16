// Sound effects from assets (use Vite import so they are bundled)
import clickUrl from '@/assets/sound/click.wav'
import moveUrl from '@/assets/sound/move.wav'
import checkUrl from '@/assets/sound/check.wav'
import winUrl from '@/assets/sound/win.wav'
// Checkmate uses check.wav; add checkmate.wav and import it here for a distinct checkmate sound
const checkmateUrl = checkUrl

class SoundManager {
  private clickSound: HTMLAudioElement | null = null
  private moveSound: HTMLAudioElement | null = null
  private checkSound: HTMLAudioElement | null = null
  private checkmateSound: HTMLAudioElement | null = null
  private winSound: HTMLAudioElement | null = null
  private enabled: boolean = true

  constructor() {
    if (typeof window !== 'undefined') {
      this.clickSound = new Audio(clickUrl)
      this.moveSound = new Audio(moveUrl)
      this.checkSound = new Audio(checkUrl)
      this.checkmateSound = new Audio(checkmateUrl)
      this.winSound = new Audio(winUrl)
    }
  }

  setEnabled(enabled: boolean) {
    this.enabled = enabled
  }

  playClick() {
    if (this.enabled && this.clickSound) {
      this.clickSound.currentTime = 0
      this.clickSound.play().catch(() => {})
    }
  }

  playMove() {
    if (this.enabled && this.moveSound) {
      this.moveSound.currentTime = 0
      this.moveSound.play().catch(() => {})
    }
  }

  playCheck() {
    if (this.enabled && this.checkSound) {
      this.checkSound.currentTime = 0
      this.checkSound.play().catch(() => {})
    }
  }

  playCheckmate() {
    if (this.enabled && this.checkmateSound) {
      this.checkmateSound.currentTime = 0
      this.checkmateSound.play().catch(() => {})
    }
  }

  playWin() {
    if (this.enabled && this.winSound) {
      this.winSound.currentTime = 0
      this.winSound.play().catch(() => {})
    }
  }
}

export const soundManager = new SoundManager()
