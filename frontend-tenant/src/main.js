import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/dist/locale/zh-cn.mjs'
import * as Icons from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'
// 顺序要求：tokens.css 提供变量，必须在 element.css 之前；
// 三者都在 element-plus/dist/index.css 之后，以便覆盖其默认主题。
import './styles/tokens.css'
import './styles/tailwind.css'
import './styles/element.css'

const app = createApp(App)
for (const [k, c] of Object.entries(Icons)) app.component(k, c)
app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')
