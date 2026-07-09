import httpClient from "@/api/httpClient";
import cookies from 'browser-cookies';
import { AUTH_TOKEN_KEY } from "@/api/httpClient";

/**
 * Вход
 * @param email
 * @param password
 */
const login = (email: string, password: string) => {
    return httpClient.post(
        '/login',
        {
            login: email,
            password
        }
    );
}

/**
 * Выход
 */
const logout = () => {
    return httpClient.post(
        '/logout'
    );
}

/**
 * Получаем список файлов
 * @param limit
 */
const getFiles = (limit: number) => {
    return httpClient.get(
        `/list?limit=${limit}`,
    );
}

/**
 * Добавляем файл
 */
const uploadFile = (file: any, filename: string) => {
    const formData = new FormData();
    formData.append('file', file);

    // Получаем токен из cookies и добавляем его в заголовок
    const authToken = cookies.get(AUTH_TOKEN_KEY);
    const headers: Record<string, string> = {
        'Content-Type': 'multipart/form-data'
    };
    if (authToken) {
        headers[AUTH_TOKEN_KEY] = `Bearer ${authToken}`;
    }

    return httpClient.post(
        `/file?filename=${filename}`,
        formData,
        {
            headers: headers
        }
    );
}

/**
 * Скачиваем файл
 */
const downloadFile = (filename: string) => {
    return httpClient.get(
        `/file?filename=${filename}`,
        {
            responseType: 'blob'
        }
    );
}

/**
 * Изменяем файл
 */
const updateFile = (filename: string, fileData: any) => {
    return httpClient.put(
        `/file?filename=${filename}`,
        {
            ...fileData,
        }
    );
}

/**
 * Удаляем файл
 */
const deleteFile = (filename: string) => {
    return httpClient.delete(
        `/file?filename=${filename}`,
    );
}

export {
    login,
    logout,
    getFiles,
    uploadFile,
    downloadFile,
    updateFile,
    deleteFile
}
