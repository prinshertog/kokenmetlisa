import { redirect, fail, isRedirect } from "@sveltejs/kit";
import { logout, setSession } from '$lib/methods/session';
import type { Actions, PageServerLoad } from "./$types";
import { env } from '$env/dynamic/public';
const BASE_URL_BACKEND = env.PUBLIC_BASE_URL_BACKEND;

export const actions = {
    logout: async ({ cookies }) => {
        await logout(cookies);
        throw redirect(303, '/login');
    },
    login: async ({ cookies, request }) => {
        try {
            const data = await request.formData();
            const username = data.get('username');
            const password = data.get('password');
            const userData = {
                username: username,
                password: password
            }
            const response = await fetch(BASE_URL_BACKEND + '/login', {
                method: "POST",
                headers: { "Content-Type": "application/json"},
                body: JSON.stringify(userData)
            });

            if (response.status === 429) {
                return fail(429, { error: 'Too many failed login attempts, try again later.' });
            }
            if (!response.ok) {
                return fail(400, { error: 'Invalid username or password' });
            }

            const authData = await response.json();
            
            if (typeof username === 'string') {
                setSession(cookies, username, authData.bearerToken, authData.role);
            }

            throw redirect(303, "/dashboard");
        } catch (error) {
            if (isRedirect(error)) {
                throw error;
            }
            console.error('Login failed:', error);
            return fail(500, { error: 'Login failed. Please try again.' });
        }
    }
} satisfies Actions;

export const load: PageServerLoad = async ({ cookies }) => {
    const bearer = cookies.get('bearer');
    if (bearer) {
        throw redirect(303, '/dashboard');
    }
    return {};
};