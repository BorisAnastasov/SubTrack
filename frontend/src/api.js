const API_BASE_URL = import.meta.env.VITE_API_BASE_URL?.replace(/\/+$/, "") || "";
export const AUTH_STORAGE_KEY = "subtrack-auth";

let refreshPromise;

export class ApiUnavailableError extends Error {
  constructor(message) {
    super(message);
    this.name = "ApiUnavailableError";b
  }
}

export async function fetchApi(path, options) {
  try {
    const response = await fetch(`${API_BASE_URL}${path}`, {
      ...options,
      credentials: options?.credentials ?? "include",
    });
    if (response.status >= 500) {
      window.dispatchEvent(new CustomEvent("subtrack-api-error", {
        detail: response.status === 503 ? 503 : 500,
      }));
    }
    return response;
  } catch (error) {
    if (error instanceof TypeError) {
      window.dispatchEvent(new CustomEvent("subtrack-api-error", { detail: 503 }));
      throw new ApiUnavailableError("Unable to reach the API. Check that the backend is running and that VITE_API_BASE_URL is configured correctly.");
    }
    throw error;
  }
}

function withAccessToken(options, accessToken) {
  return {
    ...options,
    headers: {
      ...options.headers,
      Authorization: `Bearer ${accessToken}`,
    },
  };
}

async function refreshAuth(notifyOnFailure = true) {
  if (!refreshPromise) {
    refreshPromise = (async () => {
      const currentAuth = readStoredAuth();
      const response = await fetchApi("/api/auth/refresh", {
        method: "POST",
      });

      if (!response.ok) {
        sessionStorage.removeItem(AUTH_STORAGE_KEY);
        if (notifyOnFailure) {
          window.dispatchEvent(new Event("subtrack-session-expired"));
          throw new Error("Your session expired. Please sign in again.");
        }
        return null;
      }

      const nextAuth = { ...currentAuth, ...(await response.json()) };
      sessionStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(nextAuth));
      window.dispatchEvent(new CustomEvent("subtrack-auth-refreshed", { detail: nextAuth }));
      return nextAuth;
    })().finally(() => {
      refreshPromise = null;
    });
  }

  return refreshPromise;
}

export async function restoreAuth() {
  return refreshAuth(false);
}

async function fetchAuthenticated(path, accessToken, options) {
  const storedAuth = readStoredAuth();
  const currentToken = storedAuth?.accessToken || accessToken;
  const response = await fetchApi(path, withAccessToken(options, currentToken));
  if (response.status !== 401 && response.status !== 403) {
    return response;
  }

  const latestAuth = readStoredAuth();
  if (latestAuth?.accessToken && latestAuth.accessToken !== currentToken) {
    const retryResponse = await fetchApi(path, withAccessToken(options, latestAuth.accessToken));
    if (retryResponse.status === 403) {
      window.dispatchEvent(new Event("subtrack-access-denied"));
    }
    return retryResponse;
  }

  const refreshedAuth = await refreshAuth();
  const retryResponse = refreshedAuth
    ? await fetchApi(path, withAccessToken(options, refreshedAuth.accessToken))
    : response;
  if (retryResponse.status === 403) {
    window.dispatchEvent(new Event("subtrack-access-denied"));
  }
  return retryResponse;
}

async function readResponse(response) {
  const responseText = await response.text();
  try {
    return responseText ? JSON.parse(responseText) : null;
  } catch {
    return responseText;
  }
}

function throwResponseError(response, responseBody) {
  const message =
    responseBody?.message ||
    responseBody?.detail ||
    (typeof responseBody === "string" && responseBody) ||
    `Request failed (${response.status})`;
  throw new Error(message);
}

export function readStoredAuth() {
  try {
    const auth = JSON.parse(sessionStorage.getItem(AUTH_STORAGE_KEY));
    if (!auth?.accessToken) {
      return null;
    }
    if (Object.hasOwn(auth, "refreshToken")) {
      delete auth.refreshToken;
      sessionStorage.setItem(AUTH_STORAGE_KEY, JSON.stringify(auth));
    }
    return auth;
  } catch {
    return null;
  }
}

export async function postAuth(path, payload, accessToken) {
  const options = {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    ...(payload ? { body: JSON.stringify(payload) } : {}),
  };
  const response = accessToken
    ? await fetchAuthenticated(`/api/auth/${path}`, accessToken, options)
    : await fetchApi(`/api/auth/${path}`, options);

  const responseBody = await readResponse(response);
  if (!response.ok) {
    throwResponseError(response, responseBody);
  }
  return responseBody;
}

export async function logoutAuth(accessToken) {
  const response = await fetchApi("/api/auth/logout", {
    method: "POST",
    headers: {
      Authorization: `Bearer ${accessToken}`,
    },
  });
  const responseBody = await readResponse(response);
  if (!response.ok) {
    throwResponseError(response, responseBody);
  }
  return responseBody;
}

export async function authRequest(path, accessToken, options = {}) {
  const response = await fetchAuthenticated(path, accessToken, {
    ...options,
    headers: {
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...options.headers,
    },
  });
  const responseBody = await readResponse(response);
  if (!response.ok) {
    throwResponseError(response, responseBody);
  }
  return responseBody;
}

export async function subscriptionRequest(path, accessToken, options = {}) {
  const requestOptions = {
    ...options,
    headers: {
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...options.headers,
    },
  };
  const response = await fetchAuthenticated(
    `/api/subscriptions${path}`,
    accessToken,
    requestOptions,
  );
  const responseBody = await readResponse(response);
  if (!response.ok) {
    throwResponseError(response, responseBody);
  }
  return responseBody;
}

export async function apiRequest(path, accessToken, options = {}) {
  const { responseType, ...fetchOptions } = options;
  const requestOptions = {
    ...fetchOptions,
    headers: {
      ...(fetchOptions.body ? { "Content-Type": "application/json" } : {}),
      ...fetchOptions.headers,
    },
  };
  const response = await fetchAuthenticated(`/api${path}`, accessToken, requestOptions);
  if (responseType === "blob" && response.ok) {
    return response.blob();
  }

  const responseBody = await readResponse(response);
  if (!response.ok) {
    throwResponseError(response, responseBody);
  }
  return responseBody;
}

export function categoryRequest(path, accessToken, options) {
  return apiRequest(`/categories${path}`, accessToken, options);
}

export function currencyRequest(path, accessToken, options) {
  return apiRequest(`/currencies${path}`, accessToken, options);
}
