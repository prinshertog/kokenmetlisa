import { clearSession } from './session';
import { redirect } from '@sveltejs/kit';
import { env } from '$env/dynamic/public';
const BASE_URL_BACKEND = env.PUBLIC_BASE_URL_BACKEND;
export async function checkLogin( cookies: { get: any, delete: any }) {
    const bearer = cookies.get('bearer');
    if (!bearer) {
        throw redirect(303, '/login');
    }

    try {
        const response = await fetch(BASE_URL_BACKEND + "/login", {
            headers: {
                'Authorization': `Bearer ${bearer}`
            }
        });
        
        if (!response.ok) {
            clearSession(cookies);
            throw redirect(303, '/login');
        }

        const isLoggedIn = await response.json();
        if (!isLoggedIn.success) { 
            clearSession(cookies);
            throw redirect(303, '/login');
        }
    } catch (error) {
        clearSession(cookies);
        throw redirect(303, '/login');
    }
}
