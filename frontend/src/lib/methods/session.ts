import { env } from '$env/dynamic/public';
const BASE_URL_BACKEND = env.PUBLIC_BASE_URL_BACKEND;

/** Even lang als de geldigheid van de JWT in de backend (JWT_EXPIRATION, standaard 8 uur). */
const SESSION_MAX_AGE = 60 * 60 * 8;

type Cookies = { get: (name: string) => string | undefined; set: any; delete: any };

const cookieOptions = () => ({
    path: '/',
    httpOnly: true,
    secure: process.env.NODE_ENV === 'production',
    sameSite: 'strict' as const,
    maxAge: SESSION_MAX_AGE
});

export function setSession(cookies: Cookies, username: string, bearer: string, role: string) {
    cookies.set('bearer', bearer, cookieOptions());
    cookies.set('username', username, cookieOptions());
    cookies.set('role', role, cookieOptions());
}

export function clearSession(cookies: { delete: any }) {
    cookies.delete('bearer', { path: '/' });
    cookies.delete('username', { path: '/' });
    cookies.delete('role', { path: '/' });
}

/** Trekt de token ook in de backend in, zodat een gestolen cookie na uitloggen niets meer waard is. */
export async function logout(cookies: Cookies) {
    const bearer = cookies.get('bearer');
    if (bearer) {
        try {
            await fetch(BASE_URL_BACKEND + '/users/logout', {
                method: 'POST',
                headers: { 'Authorization': `Bearer ${bearer}` }
            });
        } catch (error) {
            console.error('Backend logout failed:', error);
        }
    }
    clearSession(cookies);
}
