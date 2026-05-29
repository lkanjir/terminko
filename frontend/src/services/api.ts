import axios from 'axios';
import { getAccessToken, loginFromCurrentPage } from '../auth/keycloakClient';

const api = axios.create({
    baseURL:"/api",
    timeout:10000
});

api.interceptors.request.use(async (config) => {
    let token: string | null = null;

    try {
        token = await getAccessToken();
    } catch (error) {
        await loginFromCurrentPage();
        return Promise.reject(error);
    }

    if (token) {
        config.headers.Authorization = `Bearer ${token}`;
    }

    return config;
});

api.interceptors.response.use(
    (response) => response,
    async (error) => {
        if (error.response?.status === 401) {
            await loginFromCurrentPage();
        }

        return Promise.reject(error);
    },
);

export default api;
