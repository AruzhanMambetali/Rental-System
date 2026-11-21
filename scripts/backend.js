// Запуск Java-бэкенда (Spring Boot) из npm-скриптов — одинаково на Windows, macOS и Linux.
//   node scripts/backend.js build                 собрать backend/build/libs/kyz-uzatu.jar
//   node scripts/backend.js dev                   запустить сервер для разработки (gradlew bootRun)
//   node scripts/backend.js start                 собрать и запустить jar (сайт + API на :4000)
//   node scripts/backend.js user <email> <пароль> [роль] [имя]
//   node scripts/backend.js reset                 вернуть базу к начальным данным
import {spawn, spawnSync} from 'node:child_process'
import fs from 'node:fs'
import path from 'node:path'
import {fileURLToPath} from 'node:url'

const root = path.join(path.dirname(fileURLToPath(import.meta.url)), '..')
const dir = path.join(root, 'backend')
const win = process.platform === 'win32'
const jar = path.join(dir, 'build', 'libs', 'kyz-uzatu.jar')
const java = process.env.JAVA_HOME ? path.join(process.env.JAVA_HOME, 'bin', win ? 'java.exe' : 'java') : 'java'

function checkJava() {
  const r = spawnSync(java, ['-version'], {encoding: 'utf8'})
  if (r.error || r.status !== 0) {
    console.error('\n  Не найдена Java. Установите JDK 21 и откройте НОВОЕ окно терминала:')
    console.error('    winget install -e --id Microsoft.OpenJDK.21\n')
    process.exit(1)
  }
  const m = /version "(\d+)/.exec(r.stderr || r.stdout || '')
  if (m && Number(m[1]) < 17) {
    console.error(`\n  Нужна Java 17 или новее (сейчас ${m[1]}). Установите: winget install -e --id Microsoft.OpenJDK.21\n`)
    process.exit(1)
  }
}

// Переменные SPRING_DATASOURCE_* от других Spring-проектов на этом компьютере перебили бы наши настройки БД —
// убираем их для нашего сервера. Свою базу задавайте через DB_URL / DB_USER / DB_PASSWORD.
const env = {...process.env}
for (const k of Object.keys(env)) {
  if (/^SPRING_DATASOURCE_/i.test(k)) {
    console.log(`  (переменная ${k} от другого проекта не используется)`)
    delete env[k]
  }
}

function run(cmd, args, opts = {}) {
  return new Promise(resolve => {
    const p = spawn(cmd, args, {cwd: dir, stdio: 'inherit', env, ...opts})
    p.on('error', e => { console.error(e.message); resolve(1) })
    p.on('exit', code => resolve(code ?? 1))
    const stop = () => p.kill('SIGINT')
    process.once('SIGINT', stop)
    process.once('SIGTERM', stop)
  })
}

// gradlew.bat на Windows запускается через cmd, ./gradlew — через sh
const gradle = args => win ? run(['gradlew.bat', ...args].join(' '), [], {shell: true}) : run('sh', ['gradlew', ...args])
const runJar = (args, file = jar) => run(java, ['-Dfile.encoding=UTF-8', '-jar', file, ...args])
// Сервер запускаем из копии jar: Windows блокирует запущенный файл, а так npm run user
// во втором окне сможет пересобрать backend, пока сайт работает
const runCopy = () => {
  const copy = path.join(dir, 'build', 'run', 'kyz-uzatu.jar')
  fs.mkdirSync(path.dirname(copy), {recursive: true})
  fs.copyFileSync(jar, copy)
  return runJar([], copy)
}

const [cmd, ...rest] = process.argv.slice(2)
checkJava()
let code = 0
switch (cmd) {
  case 'build':
    code = await gradle(['bootJar'])
    break
  case 'dev':
    code = await gradle(['bootRun'])
    break
  case 'start':
    code = await gradle(['bootJar'])
    if (code === 0) code = await runCopy()
    break
  case 'user':
  case 'reset':
    code = await gradle(['bootJar', '-q']) // пересобрать, если менялись настройки или код
    if (code === 0) code = await runJar([cmd, ...rest])
    break
  default:
    console.log('Команды: build | dev | start | user <email> <пароль> [роль] [имя] | reset')
    code = 1
}
process.exit(code)
