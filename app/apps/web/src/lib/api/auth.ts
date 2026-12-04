export type LoginResponse = {
  token: string;
  userId: string;
  email: string;
  organizationId: string;
  organizationSlug: string;
  role: "OWNER" | "ADMIN" | "ENGINEER" | "VIEWER";
};

export type OrganizationMembership = {
  id: string;
  name: string;
  slug: string;
  role: "OWNER" | "ADMIN" | "ENGINEER" | "VIEWER";
};

const API_URL = process.env.NEXT_PUBLIC_API_URL;

if (!API_URL) {
  throw new Error("NEXT_PUBLIC_API_URL is not configured");
}

export async function login(email: string, organizationSlug: string) {
  const response = await fetch(`${API_URL}/api/auth/login`, {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      Accept: "application/json",
    },
    body: JSON.stringify({ email, organizationSlug }),
  });

  if (!response.ok) {
    throw new Error(response.status === 401
      ? "Invalid email or organization membership"
      : "Could not sign in");
  }

  const result = await response.json() as LoginResponse;

  localStorage.setItem("forgeops_token", result.token);
  localStorage.setItem("forgeops_user_email", result.email);
  localStorage.setItem("forgeops_organization_id", result.organizationId);
  localStorage.setItem("forgeops_organization_slug", result.organizationSlug);
  localStorage.setItem("forgeops_role", result.role);

  return result;
}

export function getOrganizations(): Promise<OrganizationMembership[]> {
  const token = localStorage.getItem("forgeops_token");

  return fetch(`${API_URL}/api/auth/organizations`, {
    headers: {
      Accept: "application/json",
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
  }).then(async (response) => {
    if (!response.ok) {
      throw new Error(response.status === 401
        ? "Sign in to view organizations"
        : "Could not load organizations");
    }

    return response.json() as Promise<OrganizationMembership[]>;
  });
}

export function signOut() {
  localStorage.removeItem("forgeops_token");
  localStorage.removeItem("forgeops_user_email");
  localStorage.removeItem("forgeops_organization_id");
  localStorage.removeItem("forgeops_organization_slug");
  localStorage.removeItem("forgeops_role");
}
