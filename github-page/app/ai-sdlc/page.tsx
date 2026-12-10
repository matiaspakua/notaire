import { FactoryHomeView } from "@/components/factory/FactoryHomeView";
import { LESSONS } from "@/lib/ai-sdlc-content";
import { loadFactoryFacts } from "@/lib/ai-sdlc-facts";
import { factoryFlow } from "@/lib/diagram-flows";
import { pageMetadata } from "@/lib/site";

export const metadata = pageMetadata("/ai-sdlc/");

const PROBLEM_TITLES = [
  "Light green is not mergeable",
  "An invented Issue number passed Gate 1",
  "Models report success they have not earned",
  "Too much always-loaded context",
];

export default function FactoryHome() {
  const f = loadFactoryFacts();
  const problems = PROBLEM_TITLES.map((title) => LESSONS.find((lesson) => lesson.title === title)).filter((lesson) => lesson !== undefined);
  return (
    <FactoryHomeView
      stats={[
        { key: "skills", value: f.skills },
        { key: "agents", value: f.agents },
        { key: "workflows", value: f.workflows },
        { key: "archived", value: f.archivedChanges },
        { key: "specs", value: f.livingSpecs },
        { key: "scripts", value: f.sdlcScripts },
        { key: "e2e", value: f.e2eSuites },
        { key: "adrs", value: f.adrs },
      ]}
      problems={problems.map((lesson) => ({ title: lesson.title, happened: lesson.happened, rule: lesson.rule }))}
      flow={factoryFlow()}
    />
  );
}
