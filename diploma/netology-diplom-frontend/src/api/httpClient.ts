import axios from "axios";
import cookies from 'browser-cookies';
import Logger from "@/utilities/logger";

const AUTH_TOKEN_KEY = 'auth-token';

const httpClient = axios.create({
    baseURL: process.env.VUE_APP_BASE_URL,
    headers: {
        "Content-Type": "application/json",
    },
    withCredentials: true
});

const getAuthToken = () => cookies.get(AUTH_TOKEN_KEY);

const authInterceptor = (config: any) => {
    if (getAuthToken() !== null) {
        config.headers[AUTH_TOKEN_KEY] = `Bearer ${getAuthToken()}`;
    }

    return config;
}

export function setupHttpInterceptors(store: any, router: any) {
    httpClient.interceptors.request.use(
        (config) => {
            Logger.debug(`HTTP ${config.method?.toUpperCase()} ${config.url}`, 'HTTP', {
                baseURL: config.baseURL,
                headers: config.headers,
                params: config.params,
                data: config.data
            });
            return authInterceptor(config);
        },
        (error) => {
            Logger.error('HTTP Request error', 'HTTP', {
                error: error.message,
                config: error.config
            });
            return Promise.reject(error);
        }
    );

    httpClient.interceptors.response.use(
        (response) => {
            Logger.debug(`HTTP ${response.config.method?.toUpperCase()} ${response.config.url} - ${response.status}`, 'HTTP', {
                status: response.status,
                headers: response.headers,
                data: response.data
            });
            return response;
        },
        function (error) {
            const status = error.response?.status;
            const url = error.response?.config?.url || error.config?.url;
            
            Logger.error(`HTTP ${error.config?.method?.toUpperCase()} ${url} - ${status}`, 'HTTP', {
                status: status,
                data: error.response?.data,
                headers: error.response?.headers,
                message: error.message
            });

            if (status === 401 && url !== '/logout') {
                store.dispatch('logout')
                    .then(() => {
                        router.push({
                            name: 'Login'
                        });
                    });

                Logger.warn('Получен 401 Unauthorized, пользователь разлогинен', 'HTTP');
            }
            return Promise.reject(error);
        }
    );
}

export default httpClient;

export {
    AUTH_TOKEN_KEY
};
