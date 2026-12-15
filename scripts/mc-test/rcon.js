'use strict';
// Minimal Source RCON client: node rcon.js <command> [command...]
const net = require('net');

const HOST = process.env.RCON_HOST || '127.0.0.1';
const PORT = parseInt(process.env.RCON_PORT || '25575', 10);
const PASS = process.env.RCON_PASS || 'heircon';

function pack(id, type, body) {
  const b = Buffer.from(body, 'utf8');
  const len = 4 + 4 + b.length + 2;
  const buf = Buffer.allocUnsafe(4 + len);
  buf.writeInt32LE(len, 0);
  buf.writeInt32LE(id, 4);
  buf.writeInt32LE(type, 8);
  b.copy(buf, 12);
  buf.writeUInt8(0, 12 + b.length);
  buf.writeUInt8(0, 13 + b.length);
  return buf;
}

const pending = process.argv.slice(2);
const sock = net.connect(PORT, HOST);
let stage = 0;
let data = Buffer.alloc(0);

sock.on('connect', () => sock.write(pack(1, 3, PASS)));

sock.on('data', (chunk) => {
  data = Buffer.concat([data, chunk]);
  while (data.length >= 4) {
    const len = data.readInt32LE(0);
    if (data.length < 4 + len) break;
    const id = data.readInt32LE(4);
    const type = data.readInt32LE(8);
    const body = data.slice(12, 4 + len - 2).toString('utf8');
    data = data.slice(4 + len);
    if (stage === 0 && id === 1) {
      stage = 1;
      if (type === 2 && !body) {
        // auth successful (some servers send an empty response packet first)
      }
      if (!pending.length) { sock.end(); return; }
      const c = pending.shift();
      console.log('> ' + c);
      sock.write(pack(2, 2, c));
    } else if (stage === 1 && id >= 2) {
      if (body) console.log(body);
      if (!pending.length) { sock.end(); return; }
      const c = pending.shift();
      console.log('> ' + c);
      sock.write(pack(id + 1, 2, c));
    }
  }
});

sock.on('error', (e) => {
  console.error('RCON error: ' + e.message);
  process.exit(1);
});
sock.on('close', () => process.exit(0));
