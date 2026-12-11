#!/usr/bin/env node
import { copyFileSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { createHash } from 'node:crypto'
import { dirname, join } from 'node:path'
import { fileURLToPath } from 'node:url'
import { spawnSync } from 'node:child_process'

const root = join(dirname(fileURLToPath(import.meta.url)), '..')
const releaseDir = join(root, 'release')
const pkg = JSON.parse(readFileSync(join(root, 'package.json'), 'utf8'))
const apkSource = join(root, 'android/app/build/outputs/apk/release/app-release.apk')
const apkName = `Velum-${pkg.version}-release.apk`
const apkTarget = join(releaseDir, apkName)

mkdirSync(releaseDir, { recursive: true })
const result = spawnSync('npm', ['run', 'android:release'], { cwd: root, stdio: 'inherit', shell: process.platform === 'win32' })
if (result.status !== 0) process.exit(result.status ?? 1)

copyFileSync(apkSource, apkTarget)
const digest = createHash('sha256').update(readFileSync(apkTarget)).digest('hex')
writeFileSync(join(releaseDir, 'SHA256SUMS'), `${digest}  ${apkName}\n`)
writeFileSync(join(releaseDir, 'release.json'), JSON.stringify({
  name: 'Velum',
  version: pkg.version,
  apk: apkName,
  sha256: digest,
  builtAt: new Date().toISOString()
}, null, 2) + '\n')
writeFileSync(join(releaseDir, 'README.md'), '# Velum ' + pkg.version + '\n\nRelease APK: ' + apkName + '\n\nVerify it with:\n\n```sh\nsha256sum -c SHA256SUMS\n```\n')
console.log(`Release prepared in ${releaseDir}`)
console.log(`APK: ${apkTarget}`)
