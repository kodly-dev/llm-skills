#!/usr/bin/env node
// Adds the Redis connection and its test guard to a Kodly Spring Boot codebase.
// Usage: node add-spring.mjs <codebase folder> [--dry-run]
// Exit codes: 0 done, 1 refused with no change, 3 done but a step is left for you.
import { existsSync, lstatSync, mkdirSync, readFileSync, readdirSync, writeFileSync } from 'node:fs';
import { dirname, join, relative, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const TEMPLATE_PACKAGE = 'com.template.base';
const TEMPLATE_PATH = 'com/template/base';
const STARTER = "implementation 'org.springframework.boot:spring-boot-starter-data-redis'";
const MARKER = '// KODLY_RECIPE_DEPENDENCIES_MARKER';
const templates = resolve(dirname(fileURLToPath(import.meta.url)), '../templates/spring');

function refuse(message) {
  console.error(`Refused: ${message}\nNo file was changed.`);
  process.exit(1);
}

function files(directory) {
  if (!existsSync(directory)) return [];
  return readdirSync(directory, { withFileTypes: true }).flatMap(entry => {
    const path = join(directory, entry.name);
    return entry.isDirectory() ? files(path) : entry.isFile() ? [path] : [];
  });
}

const args = process.argv.slice(2);
const dryRun = args.includes('--dry-run');
const folders = args.filter(arg => arg !== '--dry-run');
if (folders.length !== 1 || folders[0].startsWith('-')) refuse('give exactly one codebase folder.');
const root = resolve(folders[0]);

// The skeleton's own class gives the package and the class prefix. Do not guess them from a name.
const found = files(join(root, 'src/test/java')).filter(path => path.endsWith('TestInfrastructure.java'));
if (found.length !== 1) refuse(`expected one *TestInfrastructure.java under src/test/java, found ${found.length}. `
  + 'This codebase does not have the Kodly Spring Boot skeleton (1.0.6 or later).');
const infrastructure = readFileSync(found[0], 'utf8');
const packageName = infrastructure.match(/^package\s+([\w.]+);/m)?.[1];
const prefix = found[0].split(/[\\/]/).pop().replace('TestInfrastructure.java', '');
if (!packageName || !prefix) refuse('cannot read the package and the class prefix of the skeleton.');
if (!infrastructure.includes('"RedisTestConfiguration"'))
  refuse(`${relative(root, found[0])} does not install RedisTestConfiguration, so the test guard would not run.`);

function rename(text) {
  return text.replaceAll(TEMPLATE_PACKAGE, packageName)
    .replace(/(?<![A-Za-z0-9])Base(?=[A-Z])/g, prefix);
}

const changes = [];
const left = [];

for (const source of files(templates)) {
  const path = relative(templates, source).split('\\').join('/')
    .replace(TEMPLATE_PATH, packageName.replaceAll('.', '/'));
  const target = join(root, path);
  const content = rename(readFileSync(source, 'utf8'));
  if (existsSync(target)) {
    if (readFileSync(target, 'utf8') === content) continue;
    refuse(`${path} exists with other content. Compare it with the template before you change it.`);
  }
  changes.push({ path, target, content });
}

const buildFile = join(root, 'build.gradle');
if (!existsSync(buildFile)) refuse('build.gradle is missing.');
const build = readFileSync(buildFile, 'utf8');
if (!build.includes('spring-boot-starter-data-redis')) {
  const marker = build.match(new RegExp(`^([ \\t]*)${MARKER}`, 'm'));
  if (marker) {
    const line = `${marker[1]}${STARTER}\n`;
    changes.push({ path: 'build.gradle', target: buildFile,
      content: build.slice(0, marker.index) + line + build.slice(marker.index) });
  } else left.push(`build.gradle: add to dependencies: ${STARTER}`);
}

// Insert text and keep the comments of the file. A YAML library would remove them.
const configuration = ['application.yaml', 'application.yml']
  .map(name => join(root, 'src/main/resources', name)).find(existsSync);
const setting = 'spring.data.redis.url: ${REDIS_URL:redis://localhost:6379/0}, spring.data.redis.timeout: 2s';
const yaml = configuration ? readFileSync(configuration, 'utf8') : '';
if (!/\$\{REDIS_URL[:}]/.test(yaml)) {
  const springs = [...yaml.matchAll(/^spring:[ \t]*\r?\n/gm)];
  const start = springs.length === 1 ? springs[0].index + springs[0][0].length : -1;
  const rest = start < 0 ? '' : yaml.slice(start);
  const end = rest.search(/^[^\s#]/m);
  const block = end < 0 ? rest : rest.slice(0, end);
  const indent = block.match(/^( +)[\w.-]+:/m)?.[1] ?? '  ';
  if (start < 0 || new RegExp(`^${indent}data[.:]`, 'm').test(block))
    left.push(`${configuration ? relative(root, configuration) : 'src/main/resources/application.yml'}: merge ${setting}`);
  else changes.push({ path: relative(root, configuration), target: configuration, content: yaml.slice(0, start)
    + `${indent}data:\n${indent.repeat(2)}redis:\n${indent.repeat(3)}url: \${REDIS_URL:redis://localhost:6379/0}\n`
    + `${indent.repeat(3)}timeout: 2s\n` + rest });
}

// Check every path before the first write. A link could lead outside the codebase.
for (const { target, path } of changes) {
  for (let current = target; current.length > root.length; current = dirname(current))
    if (lstatSync(current, { throwIfNoEntry: false })?.isSymbolicLink()) refuse(`${path} goes through a symbolic link.`);
}

for (const { target, content } of changes) {
  if (dryRun) continue;
  mkdirSync(dirname(target), { recursive: true });
  writeFileSync(target, content);
}

console.log(`${dryRun ? 'Would change' : 'Changed'} ${changes.length} file(s) in package ${packageName}, prefix ${prefix}.`);
for (const { path } of changes) console.log(`  ${path}`);
for (const step of left) console.log(`Do this by hand: ${step}`);
if (left.length) process.exitCode = 3;
