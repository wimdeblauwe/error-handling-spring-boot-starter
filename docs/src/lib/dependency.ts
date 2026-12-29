// The dependency on the library, with the version these docs were built from. Used by DependencySnippet.astro and by
// the Markdown copies of the pages (markdown.ts).
export const version: string = import.meta.env.LIBRARY_VERSION;

export const maven = `<dependency>
    <groupId>io.github.wimdeblauwe</groupId>
    <artifactId>error-handling-spring-boot-starter</artifactId>
    <version>${version}</version>
</dependency>`;

export const gradle = `implementation 'io.github.wimdeblauwe:error-handling-spring-boot-starter:${version}'`;
