const mineflayer = require('mineflayer')
const bot = mineflayer.createBot({ host: 'localhost', port: 25570, username: 'Tester', version: '1.20.1', auth: 'offline' })
const msgs=[]; bot.on('message', m=>msgs.push(m.toString()))
const sleep = ms => new Promise(r => setTimeout(r, ms))
async function cmd(c,w=900){const i=msgs.length;bot.chat(c);await sleep(w);return msgs.slice(i).join(' | ').replace(/\n/g,' ')}
bot.once('spawn', async()=>{
  await sleep(3500); await cmd('/gamemode survival',500)
  for (let k=0;k<8;k++){ const r=await cmd('/deutsch quiz',900); const m=r.match(/\[\d  [^\]]+\]/g); console.log((m?m.length:0)+' opts |', r.replace(/.*(Wie sagt|Was bedeutet|Welcher Artikel)/,'$1').slice(0,260)); await cmd('/deutsch skip',400) }
  process.exit(0)
})
