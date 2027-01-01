"use client";

import { useEffect } from "react";

import { redirectFromOldAddress } from "@/lib/architecture-model";
import { ASSET_BASE } from "@/lib/site";

/** The interactive model is not a Next.js page, so this leaves the app instead of using the router (#2626). */
export function ModelRedirect() {
  useEffect(() => {
    const go = () => window.location.replace(`${ASSET_BASE}${redirectFromOldAddress(window.location.hash)}`);
    go();
    window.addEventListener("hashchange", go);
    return () => window.removeEventListener("hashchange", go);
  }, []);
  return null;
}
