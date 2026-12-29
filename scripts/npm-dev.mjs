#!/usr/bin/env node
// RestGuard 启动包装（npm run dev）：
//   npm run dev                     后台启动（javaw，无控制台窗口，仅系统托盘图标）
//   npm run dev -- --interval=30    透传参数给 RestGuard（支持 --interval/--reminder/--all-screens/--no-sound）
//   npm run dev:fg                  前台运行（java，继承控制台输出，Ctrl+C 结束）
// 启动前会按需构建 target/restguard.jar：优先 Maven，不可用时回退 javac + jar。
import { spawn } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { buildJar } from './build.mjs';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const JAR_FILE = path.join(ROOT, 'target', 'restguard.jar');
const IS_WIN = process.platform === 'win32';

const rawArgs = process.argv.slice(2);
const passthrough = [];
let foreground = false;
let noBuild = false;

for (const arg of rawArgs) {
  if (arg === '--foreground' || arg === '-f') {
    foreground = true;
  } else if (arg === '--no-build') {
    noBuild = true;
  } else if (arg === '--wrapper-help') {
    printWrapperHelp();
    process.exit(0);
  } else {
    passthrough.push(arg);
  }
}

// 查询类参数直接前台运行，让输出显示在当前控制台
const infoOnly = passthrough.some((a) => a === '--help' || a === '-h' || a === '--version' || a === '-V');
if (infoOnly) {
  foreground = true;
}

if (!noBuild) {
  try {
    buildJar();
  } catch (err) {
    if (fs.existsSync(JAR_FILE)) {
      console.warn(`[RestGuard] 重新构建失败，继续使用已有 JAR：${err.message}`);
    } else {
      console.error(`[RestGuard] 构建失败，无法启动：${err.message}`);
      process.exit(1);
    }
  }
} else if (!fs.existsSync(JAR_FILE)) {
  console.error('[RestGuard] 未找到 target/restguard.jar，请先执行 npm run build 或去掉 --no-build。');
  process.exit(1);
}

function findJava(background) {
  const binDir = process.env.JAVA_HOME ? path.join(process.env.JAVA_HOME, 'bin') : null;
  if (background && IS_WIN) {
    if (binDir) {
      const p = path.join(binDir, 'javaw.exe');
      if (fs.existsSync(p)) {
        return p;
      }
    }
    return 'javaw.exe';
  }
  if (binDir) {
    const p = path.join(binDir, IS_WIN ? 'java.exe' : 'java');
    if (fs.existsSync(p)) {
      return p;
    }
  }
  return IS_WIN ? 'java.exe' : 'java';
}

function spawnFailed(err) {
  if (err.code === 'ENOENT') {
    console.error('[RestGuard] 未找到 Java 运行环境（java/javaw），请安装 JDK 17+ 并配置 JAVA_HOME 或 PATH。');
  } else {
    console.error(`[RestGuard] 启动失败：${err.message}`);
  }
  process.exit(1);
}

function argValue(name) {
  for (let i = 0; i < passthrough.length; i++) {
    const a = passthrough[i];
    if (a.startsWith(`${name}=`)) {
      return a.slice(name.length + 1);
    }
    if (a === name && i + 1 < passthrough.length && !passthrough[i + 1].startsWith('--')) {
      return passthrough[i + 1];
    }
  }
  return null;
}

function printSummary() {
  console.log('[RestGuard] 已在后台启动（无控制台窗口，仅显示系统托盘图标）。');
  const parts = [];
  const interval = argValue('--interval');
  const reminder = argValue('--reminder');
  if (interval) {
    parts.push(`每 ${interval} 分钟提醒一次`);
  }
  if (reminder) {
    parts.push(`每次显示 ${reminder} 秒`);
  }
  if (passthrough.includes('--all-screens')) {
    parts.push('在所有屏幕显示');
  }
  if (passthrough.includes('--no-sound')) {
    parts.push('静音');
  }
  if (parts.length > 0) {
    console.log(`[RestGuard] 本次参数：${parts.join('，')}`);
  }
  console.log('[RestGuard] 右键托盘图标可「立即休息 / 暂停提醒 / 退出」；若已有实例在运行，本次启动会自动退出（单实例保护）。');
  console.log(`[RestGuard] 配置文件：${path.join(homeDir(), '.restguard', 'config.properties')}`);
  console.log(`[RestGuard] 运行日志：${path.join(homeDir(), '.restguard', 'restguard.log')}`);
  console.log('[RestGuard] 自定义参数：npm run dev -- --interval=30 --reminder=15；前台调试：npm run dev:fg');
}

function homeDir() {
  return process.env.USERPROFILE || process.env.HOME || '~';
}

function printWrapperHelp() {
  console.log(`RestGuard 启动包装（npm run dev）

用法：
  npm run dev [-- RestGuard 参数]
  npm run dev:fg [-- RestGuard 参数]      前台运行并显示控制台日志
  npm run dev -- --foreground ...         同上

包装专用参数（不会传给 RestGuard）：
  --foreground, -f    前台运行
  --no-build          跳过按需构建，直接使用现有 JAR
  --wrapper-help      显示本帮助

RestGuard 参数（原样透传）：
  --interval=N        提醒间隔（分钟，默认 45）
  --reminder=N        单次提醒时长（秒，默认 20）
  --all-screens       所有屏幕显示
  --no-sound          关闭提示音
  --help, --version   显示 RestGuard 帮助 / 版本

示例：
  npm run dev
  npm run dev -- --interval=30 --reminder=15 --no-sound
  npm run dev:fg -- --interval=1 --reminder=10`);
}

const jarArgs = ['-jar', JAR_FILE, ...passthrough];

if (foreground) {
  const child = spawn(findJava(false), jarArgs, { cwd: ROOT, stdio: 'inherit' });
  child.on('error', spawnFailed);
  child.on('exit', (code, signal) => {
    process.exit(code != null ? code : signal ? 1 : 0);
  });
} else {
  // detached + stdio ignore：子进程脱离 npm/Node 进程组，父进程退出后继续常驻
  const child = spawn(findJava(true), jarArgs, {
    cwd: ROOT,
    detached: true,
    stdio: 'ignore',
    windowsHide: true,
  });
  child.on('error', spawnFailed);
  child.unref();
  // 短暂等待，确认没有立刻因找不到可执行文件而失败
  setTimeout(() => {
    printSummary();
    process.exit(0);
  }, 500);
}
