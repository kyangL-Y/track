import { build } from 'vite'
import configFactory from '../vite.config.mjs'

const mode = process.env.MODE || process.env.NODE_ENV || 'production'
const config =
  typeof configFactory === 'function'
    ? configFactory({ command: 'build', mode })
    : configFactory

const resolvedConfig = {
  ...config,
  configFile: false,
  mode,
}

build(resolvedConfig).catch(error => {
  console.error(error)
  process.exitCode = 1
})
