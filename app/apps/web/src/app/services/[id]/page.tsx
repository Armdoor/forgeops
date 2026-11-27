"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useState } from "react";
import {
  ApiError,
  getService,
  type Service,
} from "@/lib/api/services";

export default function ServiceDetailPage() {
  const params = useParams<{ id: string }>();
  const [service, setService] = useState<Service | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    getService(params.id)
      .then(setService)
      .catch((cause: unknown) => {
        setError(
          cause instanceof ApiError
            ? cause.message
            : "Could not load service.",
        );
      })
      .finally(() => setLoading(false));
  }, [params.id]);

  return (
    <main className="mx-auto w-full max-w-3xl px-6 py-12">
      <Link href="/" className="text-sm font-medium underline">
        Back to services
      </Link>

      {loading && <p className="mt-8">Loading service...</p>}

      {error && (
        <div className="mt-8 rounded-md border border-red-200 bg-red-50 p-4 text-red-800">
          {error}
        </div>
      )}

      {!loading && !error && service && (
        <article className="mt-8 rounded-xl border border-zinc-200 p-6">
          <div className="flex items-start justify-between gap-4">
            <div>
              <p className="text-sm text-zinc-500">{service.slug}</p>
              <h1 className="mt-1 text-3xl font-semibold">
                {service.name}
              </h1>
            </div>
            <span className="rounded-full bg-zinc-100 px-3 py-1 text-sm">
              {service.status}
            </span>
          </div>

          <dl className="mt-8 grid gap-5 sm:grid-cols-2">
            <div>
              <dt className="text-sm text-zinc-500">Environment</dt>
              <dd className="font-medium">{service.environment}</dd>
            </div>
            <div>
              <dt className="text-sm text-zinc-500">ID</dt>
              <dd className="break-all font-mono text-sm">{service.id}</dd>
            </div>
            <div className="sm:col-span-2">
              <dt className="text-sm text-zinc-500">Description</dt>
              <dd>{service.description || "No description provided."}</dd>
            </div>
          </dl>
        </article>
      )}
    </main>
  );
}