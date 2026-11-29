const mineflayer = require('mineflayer')
const bot = mineflayer.createBot({ host: 'localhost', port: 25570, username: 'Tester', version: '1.20.1', auth: 'offline' })
const msgs=[]; bot.on('message', m=>msgs.push(m.toString()))
bot.on('kicked', r => console.log('KICKED', r)); bot.on('error', e => console.log('ERROR', e.message))
const sleep = ms => new Promise(r => setTimeout(r, ms))
async function cmd(c,w=1200){const i=msgs.length;bot.chat(c);await sleep(w);return msgs.slice(i).join(' | ').replace(/\n/g,' ')}
bot.once('spawn', async()=>{
  await sleep(4000)
  await cmd('/gamemode survival',600)
  for (let k=0;k<3;k++){
    const r1 = await cmd('/deutsch runde text',1500)
    console.log('1) ', r1.slice(0,420))
    const r2 = await cmd('/deutsch pick 1',1500)
    console.log('2) ', r2.slice(0,420))
    await cmd('/deutsch skip',800)
  }
  console.log('VOCAB', (await cmd('/deutsch quiz wort',1500)).slice(0,400))
  process.exit(0)
})
