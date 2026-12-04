"use client";

import Link from "next/link";
import { FormEvent, useEffect, useState } from "react";
import { signOut } from "@/lib/api/auth";
import {
  ApiError,
  createService,
  getServices,
  type CreateServiceInput,
  type Service,
} from "@/lib/api/services";

const initialForm: CreateServiceInput = {
  name: "",
  slug: "",
  description: "",
  environment: "development",
  status: "active",
};

export default function Home() {
  const [services, setServices] = useState<Service[]>([]);
  const [form, setForm] = useState(initialForm);
  const [loading, setLoading] = useState(true);
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [validationError, setValidationError] = useState<string | null>(null);
  const [isAuthenticated, setIsAuthenticated] = useState(() =>
    typeof window !== "undefined" && Boolean(window.localStorage.getItem("forgeops_token")),
  );
  const [organizationSlug] = useState<string | null>(() =>
    typeof window !== "undefined"
      ? window.localStorage.getItem("forgeops_organization_slug")
      : null,
  );
  const [role] = useState<string | null>(() =>
    typeof window !== "undefined"
      ? window.localStorage.getItem("forgeops_role")
      : null,
  );

  async function loadServices() {
    setLoading(true);
    setError(null);

    try {
      setServices(await getServices());
    } catch (cause: unknown) {
      setError(
        cause instanceof ApiError
          ? cause.message
          : "Could not load services.",
      );
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    const token = window.localStorage.getItem("forgeops_token");

    if (token) {
      void Promise.resolve().then(() => loadServices());
    }
  }, []);

  function updateForm(
    field: keyof CreateServiceInput,
    value: string,
  ) {
    setForm((current) => ({
      ...current,
      [field]: value,
    }));
  }

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setValidationError(null);
    setError(null);

    if (!form.name?.trim()) {
      setValidationError("Name is required.");
      return;
    }

    if (!form.slug?.trim()) {
      setValidationError("Slug is required.");
      return;
    }

    setCreating(true);

    try {
      await createService({
        ...form,
        name: form.name.trim(),
        slug: form.slug.trim(),
      });

      setForm(initialForm);
      await loadServices();
    } catch (cause: unknown) {
      setError(
        cause instanceof ApiError
          ? cause.message
          : "Could not create service.",
      );
    } finally {
      setCreating(false);
    }
  }

  if (!isAuthenticated) {
    return (
      <main className="mx-auto flex min-h-screen max-w-lg items-center px-6">
        <div className="w-full rounded-xl border border-zinc-200 p-8 text-center">
          <h1 className="text-3xl font-semibold">Sign in required</h1>
          <p className="mt-3 text-zinc-600">
            Sign in with a ForgeOps user and organization membership.
          </p>
          <Link
            href="/login"
            className="mt-6 inline-block rounded-md bg-black px-5 py-2 font-medium text-white"
          >
            Sign in
          </Link>
        </div>
      </main>
    );
  }

  return (
    <main className="mx-auto w-full max-w-5xl px-6 py-12">
      <header className="mb-10">
        <p className="text-sm font-medium uppercase tracking-wide text-zinc-500">
          ForgeOps
        </p>
        <h1 className="mt-2 text-4xl font-semibold tracking-tight">
          Services
        </h1>
        <p className="mt-2 text-zinc-600">
          Register and inspect the services monitored by ForgeOps.
        </p>
        <p className="mt-3 text-sm text-zinc-500">
          Organization: {organizationSlug} · Role: {role}
          {" "}
          <button
            type="button"
            onClick={() => {
              signOut();
              setIsAuthenticated(false);
            }}
            className="underline"
          >
            Sign out
          </button>
        </p>
      </header>

      <section className="grid gap-8 lg:grid-cols-[minmax(0,1fr)_minmax(0,1.4fr)]">
        <form
          onSubmit={handleSubmit}
          className="rounded-xl border border-zinc-200 bg-white p-6 shadow-sm"
        >
          <h2 className="text-xl font-semibold">Create service</h2>

          <div className="mt-6 space-y-4">
            <label className="block">
              <span className="text-sm font-medium">Name</span>
              <input
                value={form.name}
                onChange={(event) => updateForm("name", event.target.value)}
                className="mt-1 w-full rounded-md border border-zinc-300 px-3 py-2"
                placeholder="Payments API"
              />
            </label>

            <label className="block">
              <span className="text-sm font-medium">Slug</span>
              <input
                value={form.slug}
                onChange={(event) => updateForm("slug", event.target.value)}
                className="mt-1 w-full rounded-md border border-zinc-300 px-3 py-2"
                placeholder="payments-api"
              />
            </label>

            <label className="block">
              <span className="text-sm font-medium">Description</span>
              <textarea
                value={form.description}
                onChange={(event) =>
                  updateForm("description", event.target.value)
                }
                className="mt-1 min-h-24 w-full rounded-md border border-zinc-300 px-3 py-2"
                placeholder="Handles payment operations"
              />
            </label>

            <label className="block">
              <span className="text-sm font-medium">Environment</span>
              <select
                value={form.environment}
                onChange={(event) =>
                  updateForm("environment", event.target.value)
                }
                className="mt-1 w-full rounded-md border border-zinc-300 px-3 py-2"
              >
                <option value="development">Development</option>
                <option value="staging">Staging</option>
                <option value="production">Production</option>
              </select>
            </label>

            <label className="block">
              <span className="text-sm font-medium">Status</span>
              <select
                value={form.status}
                onChange={(event) => updateForm("status", event.target.value)}
                className="mt-1 w-full rounded-md border border-zinc-300 px-3 py-2"
              >
                <option value="active">Active</option>
                <option value="inactive">Inactive</option>
                <option value="archived">Archived</option>
              </select>
            </label>

            {validationError && (
              <p className="text-sm text-red-700">{validationError}</p>
            )}

            <button
              type="submit"
              disabled={creating || role === "VIEWER"}
              className="w-full rounded-md bg-black px-4 py-2 font-medium text-white disabled:cursor-not-allowed disabled:opacity-50"
            >
              {role === "VIEWER"
                ? "Viewer cannot create services"
                : creating
                  ? "Creating..."
                  : "Create service"}
            </button>
          </div>
        </form>

        <section>
          <div className="flex items-center justify-between">
            <h2 className="text-xl font-semibold">Registered services</h2>
            <button
              type="button"
              onClick={() => void loadServices()}
              className="text-sm font-medium underline"
            >
              Refresh
            </button>
          </div>

          {error && (
            <div className="mt-4 rounded-md border border-red-200 bg-red-50 p-4 text-red-800">
              <p>{error}</p>
              <button
                type="button"
                onClick={() => void loadServices()}
                className="mt-2 text-sm font-medium underline"
              >
                Try again
              </button>
            </div>
          )}

          {loading && (
            <p className="mt-6 text-zinc-500">Loading services...</p>
          )}

          {!loading && !error && services.length === 0 && (
            <p className="mt-6 rounded-md border border-dashed border-zinc-300 p-8 text-center text-zinc-500">
              No services have been registered yet.
            </p>
          )}

          {!loading && !error && services.length > 0 && (
            <ul className="mt-4 space-y-3">
              {services.map((service) => (
                <li
                  key={service.id}
                  className="rounded-lg border border-zinc-200 p-4"
                >
                  <Link
                    href={`/services/${service.id}`}
                    className="block hover:underline"
                  >
                    <div className="flex items-center justify-between gap-4">
                      <h3 className="font-semibold">{service.name}</h3>
                      <span className="text-sm text-zinc-500">
                        {service.status}
                      </span>
                    </div>
                    <p className="mt-1 text-sm text-zinc-500">
                      {service.slug} · {service.environment}
                    </p>
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </section>
      </section>
    </main>
  );
}