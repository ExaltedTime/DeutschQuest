const mineflayer = require('mineflayer')
const bot = mineflayer.createBot({ host: 'localhost', port: 25570, username: 'Tester', version: '1.20.1', auth: 'offline' })
const msgs=[]; bot.on('message', m=>msgs.push(m.toString()))
const sleep = ms => new Promise(r => setTimeout(r, ms))
async function cmd(c,w=900){const i=msgs.length;bot.chat(c);await sleep(w);return msgs.slice(i).join(' | ').replace(/\n/g,' ')}
bot.once('spawn', async()=>{
  await sleep(3500)
  await cmd('/gamemode survival',500); await cmd('/difficulty normal',500); await cmd('/effect give @s minecraft:resistance 999 4 true',500)
  await cmd('/tp @s 0 100 0',3000)
  for (let k=0;k<12;k++){
    let r=await cmd('/deutsch quiz',900)
    if (/Tippe|Schreibe|Ergänze/.test(r) && !/\[1  /.test(r)) { r = await cmd('zzzz-wrong',1200) } else { r = await cmd('/deutsch pick '+(1+Math.floor(Math.random()*4)),1200) }
    console.log(k+1, (r.match(/(Falsch|Leider falsch|✔|Richtig)[^|]*(\|[^|]*Nachhilfe[^|]*)?/)||[''])[0].slice(0,160), '|| monster msg:', /Nachhilfe-Monster/.test(r), '| weak:', /geschwächt/.test(r))
    const tagged = Object.values(bot.entities).filter(e=>JSON.stringify(e.metadata||[]).includes('Nachhilfe')).length
    console.log('  nachhilfe entities visible:', tagged)
    await sleep(1500)
  }
  process.exit(0)
})
