// Conventional Commits, see DECISIONS.md (D-001).
export default {
  extends: ['@commitlint/config-conventional'],
  rules: {
    'header-max-length': [2, 'always', 72],
    'scope-enum': [
      1,
      'always',
      ['backend', 'frontend', 'gtfs', 'data', 'realtime', 'live', 'punctuality', 'alerts', 'api', 'e2e', 'infra', 'ci', 'deps', 'docs', 'github'],
    ],
  },
};
