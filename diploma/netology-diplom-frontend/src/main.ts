import { createApp } from 'vue'
import App from './App.vue'
import router from './router'

import store from "@/stores/index";
import {setupHttpInterceptors} from "@/api/httpClient";
import {LoggerUtils} from "@/utilities/logger";

// Инициализация логирования
LoggerUtils.initializeFromEnv();

// Создание приложения
const app = createApp(App)
    .use(store)
    .use(router);

// Настройка перехватчиков HTTP
setupHttpInterceptors(store, router)

// Монтирование приложения после готовности роутера
router.isReady().then(() => {
    app.mount('#app');
});
