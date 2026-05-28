module.exports = {
  'pre-commit': 'lint-staged',
  'commit-msg': 'node scripts/verify-commit.js',
}
