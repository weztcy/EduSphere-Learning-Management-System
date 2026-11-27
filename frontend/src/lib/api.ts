import { reactive } from "vue";
export type Row = Record<string, any>;
export const session = reactive<{ user: Row | null; ready: boolean }>({
  user: null,
  ready: false,
});
export const alerts = reactive<
  { id: number; message: string; error: boolean }[]
>([]);
export function toast(message: string, error = false) {
  const id = Date.now() + Math.random();
  alerts.push({ id, message, error });
  setTimeout(() => {
    const i = alerts.findIndex((x) => x.id === id);
    if (i >= 0) alerts.splice(i, 1);
  }, 6000);
}
export async function api<T = any>(
  path: string,
  method = "GET",
  body?: unknown,
  silent = false,
): Promise<T> {
  try {
    const form = body instanceof FormData;
    const response = await fetch("/api" + path, {
      method,
      credentials: "same-origin",
      headers: {
        "X-EduSphere": "1",
        ...(body && !form ? { "Content-Type": "application/json" } : {}),
      },
      body: body ? (form ? body : JSON.stringify(body)) : undefined,
    });
    if (!response.ok) {
      let message = "Permintaan gagal (" + response.status + ").";
      try {
        message = (await response.json()).message || message;
      } catch {}
      throw new Error(message);
    }
    return (await response.json()) as T;
  } catch (e) {
    if (!silent)
      toast(e instanceof Error ? e.message : "Koneksi ke server gagal.", true);
    throw e;
  }
}
export async function apiAllPages<T>(path: string): Promise<T[]> {
  const separator = path.includes("?") ? "&" : "?";
  const load = (page: number) =>
    api<{ items: T[]; total: number; size: number }>(
      path + separator + "page=" + page,
    );
  const first = await load(1);
  const items = [...first.items];
  for (let page = 2; page <= Math.ceil(first.total / first.size); page++) {
    items.push(...(await load(page)).items);
  }
  return items;
}
export async function perform(fn: () => Promise<unknown>, message?: string) {
  try {
    await fn();
    if (message) toast(message);
  } catch {}
}
export async function refreshUser() {
  try {
    session.user = await api("/users/me", "GET", undefined, true);
  } catch {
    session.user = null;
  }
  session.ready = true;
}
export const date = (value?: string) =>
  value
    ? new Intl.DateTimeFormat("id-ID", {
        dateStyle: "medium",
        timeStyle: "short",
      }).format(new Date(value))
    : "Tanpa tenggat";
export const rupiah = (value: number) =>
  value
    ? new Intl.NumberFormat("id-ID", {
        style: "currency",
        currency: "IDR",
        maximumFractionDigits: 0,
      }).format(value)
    : "Gratis";
export function iso(value: string) {
  return value ? new Date(value).toISOString() : null;
}
export function localDate(value?: string) {
  if (!value) return "";
  const d = new Date(value);
  return new Date(d.getTime() - d.getTimezoneOffset() * 60000)
    .toISOString()
    .slice(0, 16);
}
export function upload(
  course: string,
  file: File,
  onProgress?: (n: number) => void,
): Promise<Row> {
  return new Promise((resolve, reject) => {
    const xhr = new XMLHttpRequest();
    xhr.open("POST", "/api/files");
    xhr.setRequestHeader("X-EduSphere", "1");
    xhr.upload.onprogress = (e) => {
      if (e.lengthComputable)
        onProgress?.(Math.round((e.loaded / e.total) * 100));
    };
    xhr.onload = () => {
      let body: Row = {};
      try {
        body = JSON.parse(xhr.responseText);
      } catch {}
      if (xhr.status >= 200 && xhr.status < 300) resolve(body);
      else {
        const error = new Error(body.message || "Unggahan gagal");
        toast(error.message, true);
        reject(error);
      }
    };
    xhr.onerror = () => {
      toast("Koneksi unggahan terputus.", true);
      reject(new Error("Upload failed"));
    };
    const form = new FormData();
    form.append("course_id", course);
    form.append("file", file);
    xhr.send(form);
  });
}
