export type Service = {
    id: string;
    name: string;
    slug: string;
    description: string | null;
    environment: string;
    status: string;
    createdAt: string;
    updatedAt: string;
};
type ApiErrorBody = {
  title?: string;
  detail?: string;
  message?: string;
};

export class ApiError extends Error {
  constructor(
    message: string,
    public readonly status: number,
  ) {
    super(message);
    this.name = "ApiError";
  }
}

const API_URL = process.env.NEXT_PUBLIC_API_URL;

if (!API_URL) {
  throw new Error("NEXT_PUBLIC_API_URL is not configured");
}

async function request<T>(
  path: string,
  options: RequestInit = {},
): Promise<T> {
  const token = typeof window === "undefined"
    ? null
    : window.localStorage.getItem("forgeops_token");

  const response = await fetch(`${API_URL}${path}`, {
    ...options,
    headers: {
      Accept: "application/json",
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
      ...options.headers,
    },
  });

  if (!response.ok) {
    let message = `Request failed with status ${response.status}`;

    try {
      const body = (await response.json()) as ApiErrorBody;
      message = body.detail ?? body.message ?? body.title ?? message;
    } catch {
      // The response was not JSON.
    }

    throw new ApiError(message, response.status);
  }

  return response.json() as Promise<T>;
}

export type CreateServiceInput = {
  name: string;
  slug: string;
  description?: string;
  environment?: string;
  status?: string;
};

export function getServices(): Promise<Service[]> {
  return request<Service[]>("/api/services");
}

export function getService(id: string): Promise<Service> {
  return request<Service>(`/api/services/${id}`);
}

export function createService(
  input: CreateServiceInput,
): Promise<Service> {
  return request<Service>("/api/services", {
    method: "POST",
    body: JSON.stringify(input),
  });
}