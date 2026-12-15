'use strict';
// Connect and stay online for N seconds; optionally run a command list.
const mineflayer = require('mineflayer');

const username = process.argv[2] || 'HeiTester';
const seconds = parseInt(process.argv[3] || '150', 10);
const cmds = process.argv.slice(4);

function log(...args) {
  console.log('[' + new Date().toISOString().slice(11, 19) + ']', ...args);
}

const bot = mineflayer.createBot({
  host: '127.0.0.1',
  port: 25565,
  username,
  auth: 'offline',
  version: '1.20.1',
  hideErrors: false,
  checkTimeoutInterval: 60000,
});

bot.on('login', () => log('login ok'));
bot.on('spawn', async () => {
  log('spawn at', bot.entity.position.toString(), 'dim=' + bot.game.dimension);
  for (const c of cmds) {
    await new Promise((r) => setTimeout(r, 700));
    log('> ' + c);
    bot.chat(c);
  }
  setTimeout(() => {
    log('quitting');
    bot.quit();
  }, seconds * 1000);
});
bot.on('message', (json) => {
  try {
    log('chat:', json.toString());
  } catch (e) {
    log('chat(raw)', JSON.stringify(json));
  }
});
bot.on('kicked', (reason) => log('KICKED', typeof reason === 'string' ? reason : JSON.stringify(reason)));
bot.on('error', (err) => log('ERROR', err && err.stack ? err.stack : err));
bot.on('end', (reason) => log('END', reason));
