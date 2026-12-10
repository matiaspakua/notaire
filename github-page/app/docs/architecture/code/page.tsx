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
        lead="One LikeC4 model draws the whole system: the split repositories, the containers, the modules, and the flows."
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
        Edit the files in architecture/likec4. Run the preview, then validate and check drift before you push.
      </p>
      <p>
        The folder README, in Spanish, has the commands. A gap that the code did not confirm is tagged todo.
      </p>
    </>
  );
}
