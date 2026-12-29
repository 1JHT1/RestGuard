#!/usr/bin/env node
// RestGuard 构建脚本：优先使用 Maven；找不到 Maven 或构建失败时，
// 自动回退到 JDK 自带的 javac + jar 直接编译打包（零第三方依赖）。
import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const SRC_DIR = path.join(ROOT, 'src', 'main', 'java');
const CLASSES_DIR = path.join(ROOT, 'target', 'classes');
const JAR_FILE = path.join(ROOT, 'target', 'restguard.jar');
const POM_FILE = path.join(ROOT, 'pom.xml');
const MAIN_CLASS = 'com.restguard.Main';
const IS_WIN = process.platform === 'win32';

function walkJavaFiles(dir, out = []) {
  if (!fs.existsSync(dir)) {
    return out;
  }
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      walkJavaFiles(full, out);
    } else if (entry.name.endsWith('.java')) {
      out.push(full);
    }
  }
  return out;
}

function mtime(file) {
  try {
    return fs.statSync(file).mtimeMs;
  } catch {
    return 0;
  }
}

/** jar 不存在，或 pom.xml / 任意源文件比 jar 新时需要重新构建。 */
export function needsBuild() {
  if (!fs.existsSync(JAR_FILE)) {
    return true;
  }
  const jarTime = mtime(JAR_FILE);
  if (mtime(POM_FILE) > jarTime) {
    return true;
  }
  return walkJavaFiles(SRC_DIR).some((file) => mtime(file) > jarTime);
}

function findOnPath(name) {
  if (!IS_WIN) {
    return null;
  }
  const result = spawnSync('where.exe', [name], { encoding: 'utf8' });
  if (result.status !== 0 || !result.stdout) {
    return null;
  }
  return result.stdout.split(/\r?\n/).map((s) => s.trim()).find(Boolean) || null;
}

function findMaven() {
  const wrapper = path.join(ROOT, IS_WIN ? 'mvnw.cmd' : 'mvnw');
  if (fs.existsSync(wrapper)) {
    return wrapper;
  }
  if (process.env.MAVEN_HOME) {
    const candidate = path.join(process.env.MAVEN_HOME, 'bin', IS_WIN ? 'mvn.cmd' : 'mvn');
    if (fs.existsSync(candidate)) {
      return candidate;
    }
  }
  if (IS_WIN) {
    return findOnPath('mvn.cmd');
  }
  const probe = spawnSync('mvn', ['-v'], { cwd: ROOT, stdio: 'ignore' });
  return probe.status === 0 ? 'mvn' : null;
}

/** 调用 Maven：Windows 下 .cmd 批处理通过 cmd.exe 执行，避免 shell:true 的参数拼接问题。 */
function runMaven(mvn, quiet) {
  const args = ['-q', '-B', '-DskipTests', 'package'];
  const options = { cwd: ROOT, stdio: quiet ? 'pipe' : 'inherit', encoding: 'utf8' };
  if (IS_WIN && /\.(cmd|bat)$/i.test(mvn)) {
    const line = `"${mvn}" ${args.join(' ')}`;
    return spawnSync(process.env.ComSpec || 'cmd.exe', ['/d', '/s', '/c', `"${line}"`], options);
  }
  return spawnSync(mvn, args, options);
}

function jdkTool(name) {
  const exe = IS_WIN ? `${name}.exe` : name;
  if (process.env.JAVA_HOME) {
    const candidate = path.join(process.env.JAVA_HOME, 'bin', exe);
    if (fs.existsSync(candidate)) {
      return candidate;
    }
  }
  return exe;
}

function compileWithJavac(quiet) {
  const sources = walkJavaFiles(SRC_DIR);
  if (sources.length === 0) {
    throw new Error(`未找到 Java 源文件：${SRC_DIR}`);
  }

  fs.rmSync(CLASSES_DIR, { recursive: true, force: true });
  fs.mkdirSync(CLASSES_DIR, { recursive: true });

  const javac = jdkTool('javac');
  const compile = spawnSync(
    javac,
    ['--release', '17', '-encoding', 'UTF-8', '-d', CLASSES_DIR, ...sources],
    { cwd: ROOT, stdio: quiet ? 'pipe' : 'inherit', encoding: 'utf8' },
  );
  if (compile.error) {
    if (compile.error.code === 'ENOENT') {
      throw new Error('未找到 javac，请安装 JDK 17+ 并配置 JAVA_HOME 或 PATH。');
    }
    throw new Error(`调用 javac 失败：${compile.error.message}`);
  }
  if (compile.status !== 0) {
    if (quiet && compile.stderr) {
      process.stderr.write(compile.stderr);
    }
    throw new Error(`javac 编译失败（退出码 ${compile.status}）`);
  }

  const jar = jdkTool('jar');
  const pack = spawnSync(
    jar,
    ['cfe', JAR_FILE, MAIN_CLASS, '-C', CLASSES_DIR, '.'],
    { cwd: ROOT, stdio: quiet ? 'pipe' : 'inherit', encoding: 'utf8' },
  );
  if (pack.error) {
    if (pack.error.code === 'ENOENT') {
      throw new Error('未找到 jar 工具，请安装完整 JDK 17+ 并配置 JAVA_HOME 或 PATH。');
    }
    throw new Error(`调用 jar 失败：${pack.error.message}`);
  }
  if (pack.status !== 0) {
    if (quiet && pack.stderr) {
      process.stderr.write(pack.stderr);
    }
    throw new Error(`jar 打包失败（退出码 ${pack.status}）`);
  }
}

/**
 * 按需构建 restguard.jar。
 * @param {{ force?: boolean, quiet?: boolean }} options
 * @returns {{ built: boolean, jar: string, tool?: string }}
 */
export function buildJar({ force = false, quiet = false } = {}) {
  if (!force && !needsBuild()) {
    return { built: false, jar: JAR_FILE };
  }

  if (!quiet) {
    console.log('[RestGuard] 正在构建 target/restguard.jar ...');
  }

  const mvn = findMaven();
  if (mvn) {
    if (!quiet) {
      console.log(`[RestGuard] 使用 Maven 构建：${mvn}`);
    }
    const result = runMaven(mvn, quiet);
    if (result.status === 0 && fs.existsSync(JAR_FILE)) {
      return { built: true, jar: JAR_FILE, tool: 'maven' };
    }
    if (!quiet) {
      console.warn('[RestGuard] Maven 构建未成功，回退到 javac + jar 直接编译。');
    }
  } else if (!quiet) {
    console.log('[RestGuard] 未检测到 Maven，使用 javac + jar 直接编译（仅需 JDK 17+）。');
  }

  compileWithJavac(quiet);
  if (!fs.existsSync(JAR_FILE)) {
    throw new Error('构建结束但未生成 target/restguard.jar');
  }
  return { built: true, jar: JAR_FILE, tool: 'javac' };
}

function isDirectRun() {
  const entry = process.argv[1];
  if (!entry) {
    return false;
  }
  const a = path.resolve(entry);
  const b = fileURLToPath(import.meta.url);
  return IS_WIN ? a.toLowerCase() === b.toLowerCase() : a === b;
}

if (isDirectRun()) {
  const force = process.argv.includes('--force') || process.argv.includes('-f');
  try {
    const result = buildJar({ force });
    const rel = path.relative(ROOT, result.jar);
    console.log(
      result.built
        ? `[RestGuard] 构建完成：${rel}`
        : `[RestGuard] 构建产物已是最新：${rel}（使用 --force 可强制重建）`,
    );
  } catch (err) {
    console.error(`[RestGuard] 构建失败：${err.message}`);
    process.exit(1);
  }
}
