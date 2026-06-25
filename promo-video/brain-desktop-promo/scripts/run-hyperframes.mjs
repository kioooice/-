import { spawnSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(here, "..");
const ffmpegDir = path.join(root, "node_modules", "ffmpeg-static");
const ffprobeDir = path.join(root, "node_modules", "ffprobe-static", "bin", "win32", "x64");
const hyperframesBin = path.join(root, "node_modules", ".bin", process.platform === "win32" ? "hyperframes.cmd" : "hyperframes");
const preferredNodeDir = "D:\\05-SystemTools\\nvm\\v24.14.1";
const headlessShell = "C:\\Users\\Administrator\\.cache\\hyperframes\\chrome\\chrome-headless-shell\\win64-131.0.6778.85\\chrome-headless-shell-win64\\chrome-headless-shell.exe";
const localChrome = "C:\\Users\\Administrator\\.cache\\puppeteer\\chrome\\win64-115.0.5790.98\\chrome-win64\\chrome.exe";
const pathEntries = [ffmpegDir, ffprobeDir];

if (process.platform === "win32" && fs.existsSync(path.join(preferredNodeDir, "node.exe"))) {
  pathEntries.unshift(preferredNodeDir);
}

const env = {
  ...process.env,
  PATH: [...pathEntries, process.env.PATH].filter(Boolean).join(path.delimiter),
};

const browserPath = fs.existsSync(headlessShell) ? headlessShell : localChrome;

if (process.platform === "win32" && fs.existsSync(browserPath)) {
  env.HYPERFRAMES_BROWSER_PATH = process.env.HYPERFRAMES_BROWSER_PATH || browserPath;
  env.PRODUCER_HEADLESS_SHELL_PATH = process.env.PRODUCER_HEADLESS_SHELL_PATH || browserPath;
}

const result = spawnSync(hyperframesBin, process.argv.slice(2), {
  cwd: root,
  env,
  stdio: "inherit",
  shell: process.platform === "win32",
});

process.exit(result.status ?? 1);
