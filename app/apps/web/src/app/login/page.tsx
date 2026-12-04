"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { FormEvent, useState } from "react";
import { login } from "@/lib/api/auth";

export default function LoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState("dev@forgeops.local");
  const [organizationSlug, setOrganizationSlug] = useState("development");
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);

    try {
      await login(email, organizationSlug);
      router.push("/");
      router.refresh();
    } catch (cause: unknown) {
      setError(cause instanceof Error ? cause.message : "Could not sign in");
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <main className="mx-auto flex min-h-screen max-w-md items-center px-6">
      <form
        onSubmit={handleSubmit}
        className="w-full rounded-xl border border-zinc-200 bg-white p-6 shadow-sm"
      >
        <p className="text-sm font-medium uppercase tracking-wide text-zinc-500">
          ForgeOps
        </p>
        <h1 className="mt-2 text-3xl font-semibold">Sign in</h1>
        <p className="mt-2 text-sm text-zinc-600">
          Development login uses an existing user and organization membership.
        </p>

        <label className="mt-6 block">
          <span className="text-sm font-medium">Email</span>
          <input
            type="email"
            value={email}
            onChange={(event) => setEmail(event.target.value)}
            className="mt-1 w-full rounded-md border border-zinc-300 px-3 py-2"
            required
          />
        </label>

        <label className="mt-4 block">
          <span className="text-sm font-medium">Organization slug</span>
          <input
            value={organizationSlug}
            onChange={(event) => setOrganizationSlug(event.target.value)}
            className="mt-1 w-full rounded-md border border-zinc-300 px-3 py-2"
            required
          />
        </label>

        {error && (
          <p className="mt-4 rounded-md border border-red-200 bg-red-50 p-3 text-sm text-red-800">
            {error}
          </p>
        )}

        <button
          type="submit"
          disabled={submitting}
          className="mt-6 w-full rounded-md bg-black px-4 py-2 font-medium text-white disabled:opacity-50"
        >
          {submitting ? "Signing in..." : "Sign in"}
        </button>

        <Link href="/" className="mt-4 block text-center text-sm underline">
          Back to services
        </Link>
      </form>
    </main>
  );
}
