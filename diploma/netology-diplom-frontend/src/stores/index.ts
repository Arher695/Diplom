import {createStore} from "vuex";
import cookies from 'browser-cookies';
import {AUTH_TOKEN_KEY} from "@/api/httpClient";
import {getFiles, login, logout} from "@/api/api";
import Logger from "@/utilities/logger";

export default createStore({
    state() {
        return {
            authToken: cookies.get(AUTH_TOKEN_KEY),
            files: [],
            notifications: [],
            notificationsCount: 0,
        }
    },
    mutations: {
        authToken(state: any, val: string) {
            state.authToken = val
        },
        files(state: any, val: string) {
            state.files = val
        },
        notifications(state: any, val: string) {
            state.notifications = val
        },
        notificationsCount(state: any, val: string) {
            state.notificationsCount = val
        }
    },
    getters: {
        isGuest(state: any) {
            return !state.authToken;
        }
    },
    actions: {
        setAuthToken({commit}: any, token: string) {
            commit('authToken', token);
            cookies.set(AUTH_TOKEN_KEY, token);
        },
        login({dispatch}: any, {email, password}) {
            Logger.info('Попытка входа', 'Auth', {email});
            return login(email, password)
                .then(res => {
                    Logger.info('Успешный вход', 'Auth', {email});
                    dispatch('setAuthToken', res.data['auth-token']);
                    return res;
                })
                .catch(error => {
                    Logger.error('Ошибка входа', 'Auth', {
                        email: email,
                        error: error.response?.data || error.message,
                        status: error.response?.status
                    });
                    if (error.response) {
                        throw error.response;
                    } else {
                        throw error;
                    }
                })
        },
        logout({dispatch}: any) {
            Logger.info('Выход из системы', 'Auth');
            return new Promise<void>((res) => {
                logout()
                    .then(() => {
                        Logger.info('Успешный выход', 'Auth');
                        dispatch('setAuthToken', '');
                        cookies.erase(AUTH_TOKEN_KEY);
                        res();
                    })
                    .catch((error) => {
                        Logger.warn('Ошибка при выходе', 'Auth', {error: error.message});
                        dispatch('setAuthToken', '');
                        cookies.erase(AUTH_TOKEN_KEY);
                        res();
                    })
            })
        },
        getFiles() {
            Logger.debug('Запрос списка файлов', 'Files');
            return getFiles(3)
                .then(res => {
                    Logger.debug(`Получено ${res.data.length} файлов`, 'Files');
                    return res;
                })
                .catch(error => {
                    Logger.error('Ошибка при получении файлов', 'Files', {
                        error: error.response?.data || error.message,
                        status: error.response?.status
                    });
                    if (error.response) {
                        throw error.response;
                    } else {
                        throw error;
                    }
                })
        },
        addNotification({state, commit}, notification) {
            commit('notificationsCount', state.notificationsCount + 1);

            notification.id = state.notificationsCount;

            state.notifications.push(notification);

            return state.notifications[notification.id - 1];
        },
    }
})


