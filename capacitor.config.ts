import type { CapacitorConfig } from '@capacitor/cli'

const config: CapacitorConfig = {
  appId: 'com.velum.app',
  appName: 'Velum',
  webDir: 'dist',
  android: {
    backgroundColor: '#E9EBEE',
    // Local AI providers such as Ollama are often served over plain HTTP.
    allowMixedContent: true,
  },
  plugins: {
    SplashScreen: {
      launchAutoHide: false,
      launchShowDuration: 900,
      launchFadeOutDuration: 220,
      backgroundColor: '#E9EBEE',
      androidScaleType: 'CENTER_INSIDE',
      showSpinner: false,
      splashFullScreen: true,
      splashImmersive: true,
    },
    StatusBar: {
      style: 'LIGHT',
      backgroundColor: '#E9EBEE',
      overlaysWebView: false,
    },
    Keyboard: {
      resize: 'native',
      style: 'LIGHT',
      resizeOnFullScreen: true,
    },
  },
}

export default config
