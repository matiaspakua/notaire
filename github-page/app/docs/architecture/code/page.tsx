import Link from "next/link";

import { PageHeader, SectionTitle } from "@/components/FactoryUI";
import { pageMetadata } from "@/lib/site";

export const metadata = pageMetadata("/docs/architecture/code/");

export default function ArchitectureCodePage() {
  return (
    <>
      <PageHeader
        eyebrow="Architecture"
        title="Architecture as code"
        lead="How to change the one LikeC4 model that draws the whole system."
      />
      <p>
        <Link
          href="/architecture/"
          prefetch={false}
          className="font-semibold text-brand-700 underline decoration-brand-700/30 underline-offset-2 hover:decoration-current"
        >
          Open the interactive architecture
        </Link>
      </p>
      <SectionTitle id="edit">How to change a diagram</SectionTitle>
      <p>
        Edit the files in architecture/likec4. Run the preview, generate the copies, then run the check before you push.
      </p>
      <p>
        The folder README has the commands. A gap that the code did not confirm is tagged todo.
      </p>
    </>
  );
}
