// The sidebar, and with it the order of the pages in llms.txt (src/lib/markdown.ts). Every page must be listed here:
// scripts/check.mjs fails on one that is not.
export const sidebar = [
  {label: 'Start here', items: ['index', 'getting-started', 'testing', 'migrate-to-6']},
  {
    label: 'Configuration',
    items: [
      'configuration/http-status',
      'configuration/error-codes',
      'configuration/error-messages',
      'configuration/super-class-hierarchy',
      'configuration/extra-properties',
      'configuration/json-field-names',
      'configuration/logging',
    ],
  },
  {
    label: 'Exception handling',
    items: [
      'exception-handling/validation',
      'exception-handling/built-in-handlers',
      'exception-handling/spring-security',
      'exception-handling/non-rest-controllers',
      'exception-handling/filters',
      'exception-handling/custom-handlers',
      'exception-handling/reporting',
    ],
  },
  {label: 'Guides', items: ['guides/calling-other-services', 'guides/problem-detail', 'guides/openapi']},
  {label: 'Reference', items: ['reference/properties']},
];
