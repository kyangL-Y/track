#!/usr/bin/env node

const { execSync } = require('node:child_process')

function isGitRepo() {
  try {
    execSync('git rev-parse --is-inside-work-tree', { stdio: 'ignore' })
    return true
  } catch {
    return false
  }
}

if (!isGitRepo()) {
  console.log('[INFO] Not a git repository, skipping git hooks')
  process.exit(0)
}

execSync('npx --no-install simple-git-hooks', { stdio: 'inherit' })

