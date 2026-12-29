// @ts-check
import {defineConfig} from 'astro/config';
import starlight from '@astrojs/starlight';
import {readFileSync} from 'node:fs';
import {sidebar} from './src/sidebar.mjs';

// The docs are published into per-version directories of the gh-pages branch (/current/, /5.3.0/), served by GitHub
// Pages under https://wimdeblauwe.github.io/error-handling-spring-boot-starter/. So `base` is that whole path, set
// through DOCS_BASE (e.g. /error-handling-spring-boot-starter/current). Local dev and preview use /.
// Every internal link must be relative or go through import.meta.env.BASE_URL, never start with a hard-coded "/".
const site = process.env.DOCS_BASE ? 'https://wimdeblauwe.github.io' : 'http://localhost:4321';
const base = process.env.DOCS_BASE ?? '/';

// The library's version, shown in the dependency snippets: the first <version> after the project's own artifactId.
const pom = readFileSync(new URL('../pom.xml', import.meta.url), 'utf8');
const version = pom.match(/<artifactId>error-handling-spring-boot-starter<\/artifactId>\s*<version>([^<]+)<\/version>/)?.[1];
if (!version) {
  throw new Error('Could not read the version of error-handling-spring-boot-starter from ../pom.xml');
}

export default defineConfig({
  site,
  base,
  vite: {define: {'import.meta.env.LIBRARY_VERSION': JSON.stringify(version)}},
  integrations: [
    starlight({
      title: 'Error Handling Spring Boot Starter',
      description: 'Consistent, configurable error responses for Spring Boot REST APIs.',
      customCss: ['./src/styles/docs.css'],
      // Links each page's Markdown copy (src/pages/[...slug].md.ts), so an agent that fetched the HTML finds it.
      routeMiddleware: './src/routeData.ts',
      social: [{icon: 'github', label: 'GitHub', href: 'https://github.com/wimdeblauwe/error-handling-spring-boot-starter'}],
      editLink: {baseUrl: 'https://github.com/wimdeblauwe/error-handling-spring-boot-starter/edit/main/docs/'},
      sidebar,
    }),
  ],
});
