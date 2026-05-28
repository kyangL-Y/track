#!/usr/bin/env node

// Verify commit message follows conventional commits
const message = process.argv[2]

const conventionalCommitRegex = /^(build|chore|ci|docs|feat|fix|perf|refactor|revert|style|test)(\(.+\))?: .+/

if (!conventionalCommitRegex.test(message)) {
  console.error('\n❌ Invalid commit message format!')
  console.error('\nPlease use the following format:')
  console.error('  type(scope): description')
  console.error('\nTypes:')
  console.error('  feat:     new feature')
  console.error('  fix:      bug fix')
  console.error('  docs:     documentation changes')
  console.error('  style:    code style changes')
  console.error('  refactor: code refactoring')
  console.error('  test:     adding or updating tests')
  console.error('  chore:    maintenance tasks')
  console.error('  ci:       CI related changes')
  console.error('  build:    build system changes')
  console.error('  perf:     performance improvements')
  console.error('  revert:   revert previous commit')
  console.error('\nExample:')
  console.error('  feat(auth): add OAuth2 login support')
  console.error('\nRead more: https://www.conventionalcommits.org/\n')
  process.exit(1)
}

console.log('Commit message format is valid.')
