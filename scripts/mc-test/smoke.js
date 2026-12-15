'use strict';
/**
 * 无头冒烟测试：mineflayer 模拟客户端连 Forge 服务端，跑一遍主要服务端逻辑。
 *
 * 前置条件（见 scripts/mc-test/README.md）：
 *   - 服务端以 -Dhei.acceptVanillaClients=true 启动（允许无本模组的客户端连入）
 *   - server.properties: online-mode=false、enable-rcon=true
 *   - 玩家需是 OP（要跑 /hei radius、/hei mastery）且已进入过游戏（拿到灵数据）
 *
 * 用法：node smoke.js [用户名]
 * 默认用户名 HeiSmoke。
 */
const mineflayer = require('mineflayer');

const username = process.argv[2] || 'HeiSmoke';
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));

function log(...args) {
  console.log('[' + new Date().toISOString().slice(11, 19) + ']', ...args);
}

const bot = mineflayer.createBot({
  host: process.env.MC_HOST || '127.0.0.1',
  port: parseInt(process.env.MC_PORT || '25565', 10),
  username,
  auth: 'offline',
  version: process.env.MC_VERSION || '1.20.1',
  hideErrors: false,
  checkTimeoutInterval: 60000,
});

// ---- 断言工具 ----
const pending = [];
let passCount = 0;
let failCount = 0;

bot.on('message', (json) => {
  let text;
  try {
    text = json.toString();
  } catch (e) {
    text = JSON.stringify(json);
  }
  log('chat:', text);
  for (let i = pending.length - 1; i >= 0; i--) {
    const w = pending[i];
    if (text.includes(w.text)) {
      pending.splice(i, 1);
      clearTimeout(w.timer);
      w.resolve(text);
    }
  }
});

function expect(text, label = text, timeout = 5000) {
  return new Promise((resolve) => {
    const timer = setTimeout(() => {
      const idx = pending.findIndex((p) => p.timer === timer);
      if (idx >= 0) pending.splice(idx, 1);
      failCount++;
      console.log('  [FAIL] 等不到: ' + label + ' (需要包含 ' + JSON.stringify(text) + ')');
      resolve(null);
    }, timeout);
    pending.push({ text, label, timer, resolve });
  });
}

async function check(promise, label) {
  const r = await promise;
  if (r !== null) {
    passCount++;
    console.log('  [PASS] ' + label);
  }
  return r;
}

function varint(value) {
  const out = [];
  let v = value >>> 0;
  do {
    let b = v & 0x7f;
    v >>>= 7;
    if (v) b |= 0x80;
    out.push(b);
  } while (v);
  return Buffer.from(out);
}

function stringBuf(s) {
  const b = Buffer.from(s, 'utf8');
  return Buffer.concat([varint(b.length), b]);
}

/** 发一个 hei:main 自定义包：首字节是 Forge SimpleChannel 的 discriminator。 */
function sendHei(id, payload) {
  const data = Buffer.concat([Buffer.from([id]), payload || Buffer.alloc(0)]);
  bot._client.write('custom_payload', { channel: 'hei:main', data });
  log('sent hei:main id=' + id + ' data=' + data.toString('hex'));
}

async function cmd(c, wait = 700) {
  log('> ' + c);
  bot.chat(c);
  await sleep(wait);
}

bot.on('kicked', (reason) => log('KICKED', typeof reason === 'string' ? reason : JSON.stringify(reason)));
bot.on('error', (err) => log('ERROR', err && err.stack ? err.stack : err));
bot.on('end', (reason) => log('END', reason));

let started = false;
bot.on('spawn', () => {
  log('spawn at', bot.entity.position.toString(), 'dim=' + bot.game.dimension);
  if (!started) {
    started = true;
    run().catch((e) => {
      failCount++;
      console.log('  [FAIL] RUN ERROR', e && e.stack ? e.stack : e);
    });
  }
});

/** Forge SimpleChannel 的包序号（按 HeiNetwork 注册顺序）。 */
const PACKET = {
  CAST_WORK: 0,
  PERCEPTION_PULSE: 4,
  PORTAL_ACTION: 6,
  METAL_MODE: 7,
  SPACE_RULE_REQUEST: 8,
  SPACE_RULE_SET: 9,
};

async function run() {
  await sleep(1500);

  // ---- 1. 命令 ----
  await cmd('/hei ling');
  await cmd('/hei works');
  log('-- 基础命令');
  let p = expect('已注册做功');
  await cmd('/hei works');
  await check(p, '/hei works 返回做功列表');

  log('-- 管理员命令');
  p = expect('空间半径设为');
  await cmd('/hei radius 30');
  await check(p, '/hei radius 30');

  p = expect('熟练度 hei:metal_control = 100.0');
  await cmd('/hei mastery metal_control 100');
  await check(p, '/hei mastery metal_control 100');

  // ---- 2. 选择做功 + 施法失败反馈 ----
  log('-- select / work / 施法失败反馈');
  p = expect('当前做功：hei:lift');
  await cmd('/hei select hei:lift');
  await check(p, '/hei select 带命名空间 id');

  p = expect('work.hei.fail');
  await cmd('/hei work hei:lift');
  await check(p, '/hei work 失败有提示');

  // 直接发 CastWork 包（lift 无目标时也应回来一条失败消息）
  const cast = expect('work.hei.fail');
  sendHei(PACKET.CAST_WORK, stringBuf('hei:lift'));
  await check(cast, 'CastWorkPacket 失败有反馈');

  // 主属性不符时不能施放对应分支的做功（cut 是金系，先把主属性改成木）
  p = expect('work.hei.fail.affinity');
  await cmd('/hei element wood');
  sendHei(PACKET.CAST_WORK, stringBuf('hei:cut'));
  await check(p, '主属性不符时拒绝施放（cut/金）');
  await cmd('/hei element metal');

  // ---- 3. 进入空间 ----
  log('-- 灵质空间');
  p = expect('space.hei.entered');
  await cmd('/hei space enter', 2500);
  await check(p, '/hei space enter');
  if (!bot.game.dimension.startsWith('hei:lingzhi_space')) {
    failCount++;
    console.log('  [FAIL] 没有进入 hei:lingzhi_space: ' + bot.game.dimension);
    bot.quit();
    return;
  }
  passCount++;
  console.log('  [PASS] 维度 = ' + bot.game.dimension);

  // ---- 4. 空间规则面板 ----
  log('-- 规则面板（包）');
  p = expect('space.hei.rule.applied');
  sendHei(PACKET.SPACE_RULE_SET, Buffer.concat([varint(1), varint(1)])); // LOW + UP
  await check(p, 'SpaceRuleSet LOW + UP');
  await sleep(1200);
  sendHei(PACKET.SPACE_RULE_SET, Buffer.concat([varint(0), varint(0)])); // NORMAL + DOWN
  await sleep(1200);

  // ---- 5. 传送门：释放起点 → 转身 → 释放终点 → 关闭 ----
  log('-- 传送门（包）');
  await cmd('/hei space leave', 1500);
  await cmd('/hei space enter', 2000);
  p = expect('portal.hei.start_placed');
  sendHei(PACKET.PORTAL_ACTION, Buffer.concat([varint(3), varint(0)]));
  await check(p, '传送门起点（Z 朝向）');
  await sleep(500);
  await bot.look(bot.entity.yaw + Math.PI, 0, true);
  await sleep(600);
  p = expect('portal.hei.pair_placed');
  sendHei(PACKET.PORTAL_ACTION, Buffer.concat([varint(3), varint(0)]));
  await check(p, '传送门终点（成对）');
  await sleep(500);
  p = expect('portal.hei.closed');
  sendHei(PACKET.PORTAL_ACTION, Buffer.concat([varint(4), varint(0)]));
  await check(p, '关闭传送门');

  // ---- 6. 金系 ----
  log('-- 金系（包）');
  p = expect('metal.hei.no_shard');
  sendHei(PACKET.METAL_MODE, Buffer.concat([varint(0), Buffer.from([1])]));
  await check(p, '没有金属片时 LAUNCH 有提示');

  await cmd('/give @s hei:metal_shard 4', 900);
  bot.setQuickBarSlot(0);
  await sleep(400);
  bot.activateItem(); // 右键收一片
  await sleep(1000);

  p = expect('metal.hei.morph_dart');
  sendHei(PACKET.METAL_MODE, Buffer.concat([varint(4), Buffer.from([1])])); // MORPH
  await check(p, '金系变形 → 镖');

  p = expect('metal.hei.formation_on');
  sendHei(PACKET.METAL_MODE, Buffer.concat([varint(3), Buffer.from([1])])); // FORMATION
  await check(p, '金系编阵开');

  p = expect('metal.hei.guide_on');
  sendHei(PACKET.METAL_MODE, Buffer.concat([varint(2), Buffer.from([1])])); // GUIDE down
  await check(p, '金系引导按下');
  p = expect('metal.hei.guide_off');
  sendHei(PACKET.METAL_MODE, Buffer.concat([varint(2), Buffer.from([0])])); // GUIDE up
  await check(p, '金系引导松开');

  p = expect('metal.hei.no_target');
  sendHei(PACKET.METAL_MODE, Buffer.concat([varint(5), Buffer.from([1])])); // TRACK
  await check(p, '金系追踪无目标提示');

  // 召回没有回执消息：等一小会儿即可（避免给这里挂一个等不到的 expect）
  await sleep(300);
  sendHei(PACKET.METAL_MODE, Buffer.concat([varint(1), Buffer.from([1])])); // RECALL
  await sleep(700);

  // ---- 7. 离开 ----
  log('-- 离开');
  p = expect('space.hei.left');
  await cmd('/hei space leave', 1800);
  await check(p, '/hei space leave');

  console.log('');
  console.log('==== 结果：PASS=' + passCount + ' FAIL=' + failCount + ' ====');
  await sleep(400);
  bot.quit();
  process.exitCode = failCount === 0 ? 0 : 1;
}
