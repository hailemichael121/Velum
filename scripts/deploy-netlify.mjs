#!/usr/bin/env node
import { spawnSync } from 'node:child_process'
import { existsSync } from 'node:fs'
import { join } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = join(fileURLToPath(new URL('.', import.meta.url)), '..')
const site = process.env.NETLIFY_SITE_ID || '0f7b637f-cc7d-4782-8219-a15371e379ae'
const run = (command, args) => {
  const result = spawnSync(command, args, { cwd: root, stdio: 'inherit', shell: process.platform === 'win32' })
  if (result.status !== 0) process.exit(result.status ?? 1)
}
if (!existsSync(join(root, 'portfolio', 'index.html'))) throw new Error('portfolio/index.html is missing')
run('npx', ['--yes', 'netlify', 'deploy', '--dir', 'portfolio', '--prod', '--site', site, '--message', 'Deploy Velum portfolio and browser todo'])
