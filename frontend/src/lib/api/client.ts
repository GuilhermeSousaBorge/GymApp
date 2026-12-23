
import { ApiError } from "./errors";

type ApiOptions = {
  method?: "GET" | "POST" | "PUT" | "PATCH" | "DELETE";
  body?: unknown;
};


const MUTATING_METHODS = new Set([
  "POST",
  "PUT",
  "PATCH",
  "DELETE",
]);

// Promessa compartilhada entre chamadas simultâneas.
let refreshPromise: Promise<boolean> | null = null;

function getCookie(name: string): string | undefined {
  if (typeof document === "undefined") return undefined;

  const cookie = document.cookie
    .split("; ")
    .find((item) => item.startsWith(`${name}=`));

  return cookie
    ? decodeURIComponent(cookie.substring(name.length + 1))
    : undefined;
}

async function ensureCsrf(): Promise<string> {
  let token = getCookie("XSRF-TOKEN");

  if (!token) {
    const response = await fetch(
      `/api/auth/csrf`,
      {
        method: "GET",
        credentials: "same-origin",
      },
    );

    if (!response.ok) {
      throw await ApiError.from(response);
    }

    token = getCookie("XSRF-TOKEN");
  }

  if (!token) {
    throw new Error("Cookie XSRF-TOKEN não encontrado.");
  }

  return token;
}

export async function refreshSession(): Promise<boolean> {
  if (!refreshPromise) {
    refreshPromise = (async () => {
      try {
        const response = await fetch(
          `/api/auth/refresh`,
          {
            method: "POST",
            credentials: "same-origin",
            headers: {
              "X-XSRF-TOKEN": await ensureCsrf(),
            },
          },
        );

        return response.ok;
      } catch {
        return false;
      } finally {
        refreshPromise = null;
      }
    })();
  }

  return refreshPromise;
}

async function execute<T>(
  path: string,
  options: ApiOptions,
  retried = false,
): Promise<T> {
  const method = options.method ?? "GET";

  const headers = new Headers({
    Accept: "application/json",
  });

  if (options.body !== undefined) {
    headers.set("Content-Type", "application/json");
  }

  if (MUTATING_METHODS.has(method)) {
    headers.set("X-XSRF-TOKEN", await ensureCsrf());
  }

  const response = await fetch(`${path}`, {
    method,
    credentials: "same-origin",
    headers,
    body:
      options.body !== undefined
        ? JSON.stringify(options.body)
        : undefined,
  });

  const isAuthRoute = path.startsWith("/api/auth/");

  if (
    response.status === 401 &&
    !retried &&
    !isAuthRoute
  ) {
    const refreshed = await refreshSession();

    if (refreshed) {
      return execute<T>(path, options, true);
    }
  }

  if (!response.ok) {
    throw await ApiError.from(response);
  }

  // 204 e 202 (ex.: "esqueci a senha") não têm corpo: não há JSON para ler
  const text = await response.text();
  return (text ? JSON.parse(text) : undefined) as T;
}

export async function api<T>(
  path: string,
  options: ApiOptions = {},
): Promise<T> {
  return execute<T>(path, options);
}
