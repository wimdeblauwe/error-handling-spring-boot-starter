// The llms.txt index (https://llmstxt.org): every page with its description, linking the Markdown copies, plus
// llms-full.txt with the whole docs.
import type {APIRoute} from 'astro';
import {version} from '../lib/dependency';
import {markdownUrl, sections, siteRoot} from '../lib/markdown';

export const GET: APIRoute = async () => {
  const lists = (await sections()).map(section => `## ${section.title}\n\n` + section.entries
      .map(entry => `- [${entry.data.title}](${markdownUrl(entry)})${entry.data.description ? ': ' + entry.data.description : ''}`)
      .join('\n'));
  const text = `# Error Handling Spring Boot Starter

> Spring Boot starter that gives REST APIs consistent, configurable JSON error responses. Works with Spring MVC and
> Spring WebFlux.

These docs describe version ${version}. The docs of other versions live next to this one, at /<version>/.

Adding the dependency is enough to activate the library. Prefer the \`error.handling.*\` properties and the
\`@ResponseErrorCode\` and \`@ResponseErrorProperty\` annotations over writing a
\`TypedApiExceptionHandler\`.

Most property names and the API for customizers and handlers changed in version 6. Examples for version 5 don't work: see
[Migrate from 5.x to 6.0](${markdownUrl({id: 'migrate-to-6'})}).

${lists.join('\n\n')}

## Optional

- [All docs in one file](${new URL('llms-full.txt', siteRoot()).href}): every page above, in this order.
`;
  return new Response(text, {headers: {'Content-Type': 'text/plain; charset=utf-8'}});
};
