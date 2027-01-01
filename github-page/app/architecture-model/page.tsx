import type { Metadata } from "next";
import Link from "next/link";

import { ModelRedirect } from "@/components/docs/ModelRedirect";
import { modelViewHref } from "@/lib/architecture-model";

export const metadata: Metadata = { title: "Architecture model", robots: { index: false } };

/** The address the model had before #2626; links to it are in documents and issues. */
export default function MovedArchitectureModelPage() {
  return (
    <div className="mx-auto max-w-3xl px-6 py-24">
      <ModelRedirect />
      <h1 className="text-2xl font-semibold">Architecture model</h1>
      <p className="mt-4">
        <Link href={modelViewHref("index")} prefetch={false} className="font-semibold text-brand-700 underline">
          Open the interactive model
        </Link>
      </p>
    </div>
  );
}
