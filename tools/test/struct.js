const mineflayer = require('mineflayer')
const bot = mineflayer.createBot({ host: 'localhost', port: 25570, username: 'Tester', version: '1.20.1', auth: 'offline' })
const msgs=[]; bot.on('message', m=>msgs.push(m.toString()))
bot.on('kicked', r => console.log('KICKED', r)); bot.on('error', e => console.log('ERROR', e.message))
const sleep = ms => new Promise(r => setTimeout(r, ms))
async function cmd(c,w=1500){const i=msgs.length;bot.chat(c);await sleep(w);console.log('>',c,'\n  ',msgs.slice(i).join(' | ').slice(0,500))}
bot.once('spawn', async()=>{
  await sleep(3000)
  await cmd('/gamemode creative')
  for (const s of ['lesehalle','wortturm','brunnen']) {
    await cmd(`/tp @s ${s==='lesehalle'?100:s==='wortturm'?200:300} 100 100`,1500)
    await sleep(4000)
    await cmd(`/place structure deutschquest:${s} ~ ~ ~`,3000)
    await cmd(`/locate structure deutschquest:${s}`,3000)
  }
  await cmd('/deutsch quiz',2500); await cmd('/deutsch hilfe',1500)
  await cmd('/forceload query',500)
  process.exit(0)
})
