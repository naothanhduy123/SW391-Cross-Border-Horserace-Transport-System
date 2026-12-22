import { useEffect, useRef } from 'react';

/** Client ID OAuth của Google, cấu hình qua VITE_GOOGLE_CLIENT_ID (frontend/.env). Trống → ẩn nút. */
export const GOOGLE_CLIENT_ID: string = (import.meta.env.VITE_GOOGLE_CLIENT_ID as string | undefined)?.trim() ?? '';

interface GoogleId {
  initialize: (cfg: { client_id: string; callback: (r: { credential?: string }) => void }) => void;
  renderButton: (el: HTMLElement, opts: Record<string, unknown>) => void;
}
type GoogleWindow = Window & { google?: { accounts?: { id?: GoogleId } } };

const SCRIPT_SRC = 'https://accounts.google.com/gsi/client';

function loadScript(): Promise<void> {
  return new Promise((resolve, reject) => {
    if ((window as GoogleWindow).google?.accounts?.id) return resolve();
    const existing = document.querySelector<HTMLScriptElement>(`script[src="${SCRIPT_SRC}"]`);
    const s = existing ?? document.createElement('script');
    s.addEventListener('load', () => resolve());
    s.addEventListener('error', () => reject(new Error('Không tải được Google Sign-In')));
    if (!existing) {
      s.src = SCRIPT_SRC;
      s.async = true;
      document.head.appendChild(s);
    }
  });
}

/** Nút "Đăng nhập bằng Google" (Google Identity Services). Trả ID token qua onCredential. */
export function GoogleSignInButton({ onCredential, onError }: { onCredential: (credential: string) => void; onError: (msg: string) => void }) {
  const ref = useRef<HTMLDivElement>(null);
  const cb = useRef(onCredential);
  cb.current = onCredential;

  useEffect(() => {
    if (!GOOGLE_CLIENT_ID) return;
    let cancelled = false;
    loadScript()
      .then(() => {
        const id = (window as GoogleWindow).google?.accounts?.id;
        if (cancelled || !id || !ref.current) return;
        id.initialize({ client_id: GOOGLE_CLIENT_ID, callback: (r) => r.credential && cb.current(r.credential) });
        id.renderButton(ref.current, { theme: 'outline', size: 'large', text: 'signin_with', shape: 'rectangular', width: ref.current.clientWidth || 320 });
      })
      .catch((e: Error) => onError(e.message));
    return () => {
      cancelled = true;
    };
  }, [onError]);

  if (!GOOGLE_CLIENT_ID) return null;
  return <div ref={ref} style={{ display: 'flex', justifyContent: 'center', minHeight: 44 }} />;
}
