const mineflayer = require('mineflayer')
const bot = mineflayer.createBot({ host: 'localhost', port: 25570, username: 'Tester', version: '1.20.1', auth: 'offline' })
const msgs=[]; bot.on('message', m=>msgs.push(m.toString()))
const sleep = ms => new Promise(r => setTimeout(r, ms))
bot.once('spawn', async()=>{
  await sleep(3500)
  bot.chat('/gamemode creative'); await sleep(500)
  bot.chat('/locate structure deutschquest:lesehalle'); await sleep(4000)
  const m = msgs.join(' ').match(/\[(-?\d+), ~, (-?\d+)\]/); console.log('located', m && m[0])
  const x=+m[1], z=+m[2]
  bot.chat(`/tp @s ${x} 200 ${z}`); await sleep(4000)
  for (const [dx,dz] of [[0,0],[4,4],[8,0],[12,0],[16,0],[20,0],[30,0],[45,0],[70,0]]) {
    bot.chat(`/tp @s ${x+dx} 90 ${z+dz}`); await sleep(2200)
    bot.chat('/dqbox lesehalle'); await sleep(1000)
  }
  process.exit(0)
})
