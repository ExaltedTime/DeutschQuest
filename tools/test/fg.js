const mineflayer = require('mineflayer')
const bot = mineflayer.createBot({ host: 'localhost', port: 25570, username: 'Tester2', version: '1.20.1', auth: 'offline' })
const msgs=[]; bot.on('message', m=>msgs.push(m.toString()))
bot.on('kicked', r => console.log('KICKED', r)); bot.on('error', e => console.log('ERROR', e.message))
const sleep = ms => new Promise(r => setTimeout(r, ms))
let pass=0, fail=0; const check=(n,c,x)=>{c?pass++:fail++;console.log(c?'  PASS':'  FAIL',n,c?'':'=> '+x)}
async function cmd(c,w=1200){const i=msgs.length;bot.chat(c);await sleep(w);return msgs.slice(i).join(' | ')}
bot.once('spawn', async()=>{
  await sleep(5000)
  const welcome = msgs.join(' | ')
  check('welcome shown', /DeutschQuest/.test(welcome) && /Wort des Tages/.test(welcome), welcome.slice(0,200))
  check('stamp given', bot.inventory.items().some(i=>i.name==='paper' && JSON.stringify(i.nbt||{}).includes('Aufgabenstempel')), JSON.stringify(bot.inventory.items().map(i=>i.name)))
  let out = await cmd('/deutsch quiz',1500)
  const m = out.match(/\[(\d)  ([^\]]+)\]/g)
  check('quiz offers options', !!m && m.length>=3, out.slice(0,200))
  // answer wrong deliberately: choose option "1" repeatedly until wrong verdict observed
  const before = Object.values(bot.entities).length
  out = await cmd('!',200)
  out = await cmd('1',1500) + await cmd('/deutsch quiz',1500)
  out = await cmd('2',2500)
  console.log('answers ->', out.slice(0,300))
  await sleep(3000)
  const hostile = Object.values(bot.entities).filter(e=>e.type==='hostile' || (e.name||'').match(/zombie|skeleton|spider|creeper/))
  console.log('hostile entities', hostile.map(e=>e.name).join(','))
  out = await cmd('/deutsch status',1200); console.log('status', out.slice(0,300))
  console.log('RESULT', pass, 'pass', fail, 'fail')
  process.exit(0)
})
