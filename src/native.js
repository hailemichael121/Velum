import { Capacitor, registerPlugin } from '@capacitor/core'
import { App as NativeApp } from '@capacitor/app'
import { Haptics } from '@capacitor/haptics'
import { Directory, Encoding, Filesystem } from '@capacitor/filesystem'
import { Keyboard, KeyboardResize } from '@capacitor/keyboard'
import { Share } from '@capacitor/share'
import { SplashScreen } from '@capacitor/splash-screen'
import { StatusBar, Style } from '@capacitor/status-bar'

const isNative = Capacitor.isNativePlatform()
if (isNative) document.documentElement.dataset.velumNative = '1'
const VelumWidgets = registerPlugin('VelumWidgets')
const VelumSchedule = registerPlugin('VelumSchedule')

if (isNative) {
  window.VelumWidgets = {
    sync: (data) => VelumWidgets.sync(data),
    pin: (data) => VelumWidgets.pin(data),
  }
  window.VelumSchedule = {
    alarm: (data) => VelumSchedule.alarm(data),
    timer: (data) => VelumSchedule.timer(data),
    calendar: (data) => VelumSchedule.calendar(data),
  }
  window.VelumShare = {
    file: async ({ name, text, title }) => {
      const file = await Filesystem.writeFile({
        path: name,
        data: text,
        directory: Directory.Cache,
        encoding: Encoding.UTF8,
      })
      return Share.share({ title, text: 'Open this file in Velum to add it to your list.', files: [file.uri], dialogTitle: title })
    },
  }
  window.setTimeout(() => window.dispatchEvent(new Event('velum-native-ready')), 0)
}

const overlayOpen = () =>
  document.body.classList.contains('show') ||
  document.body.classList.contains('chat-on') ||
  document.body.classList.contains('cal-on') ||
  document.body.classList.contains('set-on') ||
  document.body.classList.contains('widgets-on') ||
  document.body.classList.contains('share-on') ||
  !!document.querySelector('.tour.on')

const closeTopLayer = () => {
  const active = document.activeElement
  if (active && /^(INPUT|TEXTAREA)$/.test(active.tagName)) {
    active.blur()
    return true
  }
  if (!overlayOpen()) return false
  document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape', bubbles: true }))
  return true
}

const patchShare = () => {
  if (navigator.share) return
  try {
    Object.defineProperty(navigator, 'share', {
      configurable: true,
      value: async (data = {}) => {
        await Share.share({
          title: data.title,
          text: data.text,
          url: data.url,
          dialogTitle: data.title,
        })
      },
    })
  } catch {
    /* Share stays unavailable; the app falls back to copy. */
  }
}

const feel = (target) => {
  if (!target || !target.closest) return
  if (target.closest('.chk, .plus, .send, #plus, #ai, #gear, #seg button')) {
    void Haptics.selectionChanged().catch(() => undefined)
  }
}

const boot = async () => {
  if (!isNative) return

  try {
    await StatusBar.setStyle({ style: Style.Light })
    await StatusBar.setBackgroundColor({ color: '#e9ebee' })
  } catch {
    /* Status bar is optional. */
  }

  try {
    await Keyboard.setResizeMode({ mode: KeyboardResize.Native })
  } catch {
    /* Keyboard resizing is optional. */
  }

  patchShare()

  void NativeApp.addListener('backButton', async () => {
    if (closeTopLayer()) return
    await NativeApp.minimizeApp().catch(() => undefined)
  })

  document.addEventListener('pointerdown', (event) => feel(event.target), true)

  const hideSplash = () => {
    void SplashScreen.hide({ fadeOutDuration: 220 }).catch(() => undefined)
  }
  window.setTimeout(hideSplash, 450)
  window.setTimeout(hideSplash, 2500)
}

if (document.readyState === 'loading') {
  document.addEventListener('DOMContentLoaded', boot, { once: true })
} else {
  void boot()
}
