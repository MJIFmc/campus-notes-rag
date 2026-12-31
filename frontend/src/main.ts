import { createApp } from 'vue'
import { createPinia } from 'pinia'
// Element Plus base stylesheet (the library's `:root` defaults). It must stay
// imported before `tokens.css`, otherwise the token mapping loses to the
// defaults that every component stylesheet pulls in.
import 'element-plus/theme-chalk/base.css'
// The library's own dark variables (`html.dark { ... }`, also sets
// `color-scheme: dark`). `tokens.css` must stay imported after it so its
// `html.dark` block wins over the same-named variables.
import 'element-plus/theme-chalk/dark/css-vars.css'
import '@/styles/tokens.css'
import '@/styles/app.css'

import App from './App.vue'
import router from './router'
import { setUnauthorizedHandler } from '@/api/http'
import { installAutoHideScrollbars } from '@/utils/autoHideScrollbars'
import { useAuthStore } from '@/stores/auth'
import { initTheme } from '@/state/theme'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)

const auth = useAuthStore(pinia)
setUnauthorizedHandler(() => {
  auth.logout()
  if (router.currentRoute.value.name !== 'login') {
    router.push({ name: 'login' })
  }
})

// Scrollbars are painted transparent by `styles/app.css`; this reveals them
// only while a container is scrolling.
installAutoHideScrollbars()

// The `dark` class has to be on `<html>` before the first render, otherwise the
// first frame paints with the light tokens and flashes white.
initTheme()

app.mount('#app')
