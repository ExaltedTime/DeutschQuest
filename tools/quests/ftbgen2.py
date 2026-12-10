import os, sys, json, hashlib, re
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import quest_common as genq, vanilla, icons, chapters, build_progress
PICK=icons.Picker()
OUT=os.path.join(genq.ROOT,'src/main/resources/ftbquests/parts.json')
def hid(*a): return hashlib.sha1('|'.join(a).encode()).hexdigest()[:16].upper()
def q(s): return '"'+s.replace('\\','\\\\').replace('"','\\"').replace('\n','\\n')+'"'
ANCHOR={'alltag':'weizen','natur':'wald','abenteuer':'dorf','tiefe':'tiefe_kohle','himmel':'portal','werkstatt':'schreibtisch'}
CHICON={k:i for k,_,i in vanilla.CH}
def task(t, tid):
    k=t[0]
    if k=='item': return f'{{ id: "{tid}", type: "item", item: "{t[1]}", count: {t[2]}L'+(', consume_items: true' if t[3] else '')+' }'
    if k=='kill': return f'{{ id: "{tid}", type: "kill", entity: "{t[1]}", value: {t[2]}L }}'
    if k=='biome': return f'{{ id: "{tid}", type: "biome", biome: "{t[1]}" }}'
    if k=='struct': return f'{{ id: "{tid}", type: "structure", structure: "{t[1]}" }}'
    if k=='dim': return f'{{ id: "{tid}", type: "dimension", dimension: "{t[1]}" }}'
    if k=='adv': return f'{{ id: "{tid}", type: "advancement", advancement: "{t[1]}" }}'
    if k=='check': return f'{{ id: "{tid}", type: "checkmark", title: {q("Erledigt")} }}'
def reward(r, rid):
    if r[0]=='xp': return f'{{ id: "{rid}", type: "xp", xp: {r[1]} }}'
    return f'{{ id: "{rid}", type: "item", item: {{ id: "{r[1]}", Count: 1b }}, count: {r[2]} }}'
OVR={'lesehalle':'bookshelf','ratshaus':'bell','wortturm':'spyglass','wetterstation':'lightning_rod','bergstation':'packed_ice','karawanserei':'sandstone','brunnen':'water_bucket','kornspeicher':'hay_block','lagerhaus':'barrel','torhalle':'light_blue_banner','jagdhof':'egg',
     'f_konnektoren':'lectern','f_nominalstil':'filled_map','f_konjunktiv1':'ender_pearl','f_konjunktiv2':'sunflower','f_zeitformen':'clock','f_vermutungen':'compass','f_praepositionen':'bucket','f_passiv':'golden_hoe','f_satzbau':'book',
     's_konnektoren':'writable_book','s_nominalstil':'name_tag','s_konjunktiv1':'goat_horn','s_konjunktiv2':'oak_boat','s_zeitformen':'recovery_compass','s_vermutungen':'saddle','s_praepositionen':'flower_pot','s_passiv':'wheat_seeds','s_satzbau':'trapped_chest',
     'alle_schwerpunkte':'enchanted_book','erste_schrift':'feather','ratsprotokoll':'paper','rat_der_grenzstadt':'written_book','lagerbericht':'chest_minecart','nachbarn':'villager_spawn_egg','drei_szenarien':'ink_sac','alle_szenarien':'globe_banner_pattern','gefestigt':'experience_bottle','fuenf':'enchanted_golden_apple'}
assert len(set(OVR.values()))==len(OVR)
PICK.reserve(set(OVR.values()))
def icon_for(tasks, chap, key=None, fixed=None, pool=None):
    return PICK.pick(tasks, chap, fixed or OVR.get(key), pool)
def quest(qid, title, text, tasks, rewards, deps, chap, mod, key, marker='', fixed=None, pool=None):
    icon=icon_for(tasks, chap, key, fixed, pool)
    ts=', '.join(task(t, hid(mod,key,'t',str(i))) for i,t in enumerate(tasks))
    rs=', '.join(reward(r, hid(mod,key,'r',str(i))) for i,r in enumerate(rewards))
    desc=', '.join(q(x) for x in text.split('\n'))
    d=(f'dependencies: [{", ".join(q(x) for x in deps)}], ' if deps else '')
    return (marker+f'{{ id: "{qid}", title: {q(title)}, icon: "{icon}", x: @X@d, y: @Y@d, description: [{desc}], {d}tasks: [{ts}], rewards: [{rs}] }}')
def conv_obj(o):
    p=o.split(':'); k=p[0]
    if k in('deliver','have'): return ('item',f'{p[1]}:{p[2]}',int(p[3]),k=='deliver')
    if k=='build': return ('item',f'{p[1]}:{p[2]}',int(p[3]),False)
    if k=='kill': return ('kill',f'{p[1]}:{p[2]}',int(p[3]))
    if k=='visit': return {'biome':'biome','structure':'struct','dimension':'dim','advancement':'adv'}[p[1]],f'{p[2]}:{p[3]}'
    return ('check',)
def conv_rew(r):
    k=r.split(':')
    if k[0]=='xp': return ('xp',int(k[1]))
    if k[0]=='item': return ('item',f'{k[1]}:{k[2]}',int(k[3]) if len(k)>3 else 1)
    return None
MODID={'ati_structures':{'modid':'mr_ati_structuresfabricforge'},'mes':{'modid':'moogs_structures','jar':'MoogsEnd'},'mns':{'modid':'moogs_structures','jar':'MoogsNether'},'mss':{'modid':'moogs_structures','jar':'MoogsSoaring'}}
def main():
    groups=[]; total=0
    for chap,title,icon in vanilla.CH:
        qs=[]
        for (qid,t,text,tasks,rews,needs) in vanilla.V[chap]:
            # a needs entry is a quest id in any chapter
            deps=[hid('akademie',n[6:]) if n.startswith('visit_') else hid('minecraft',n) for n in needs]
            full=text+'\n\n— '+vanilla.SIGN[chap]
            qs.append(quest(hid('minecraft',qid),t,full,tasks,rews,deps,chap,'minecraft',qid))
        groups.append({'chapter':chap,'mod':'minecraft','quests':qs}); total+=len(qs)
    SIGNER={'alltag':'Die Küchenmeisterin der Akademie','natur':'Die Feldforscherin der Akademie','magie':'Die Archivarin der Akademie','technik':'Die Werkmeisterin der Akademie',
            'abenteuer':'Der Wachhauptmann der Akademie','welten':'Der Himmelskartograph der Akademie','bauwerke':'Die Kartografin der Akademie'}
    ANCH={'alltag':'weizen','natur':'wald','magie':'tiefe_kohle','technik':'schreibtisch','abenteuer':'dorf','welten':'portal','bauwerke':'dorf'}
    chlist=[{'key':k,'title':t,'icon':i,'group':chapters.GROUP_ID['akademie']} for k,t,i in vanilla.CH]
    for ch in chapters.CH:
        key,ctitle,cicon,grp,theme,pal,mods=ch
        sign=SIGNER[grp]; anchor=hid('minecraft',ANCH[grp])
        first_icon=None
        for mod in mods:
            qs=[]
            fn=f'{genq.SRC}/{mod}.tsv'
            if os.path.exists(fn):
                last=anchor; mark=f'@@tree:h_{mod}@@'
                for line in open(fn,encoding='utf-8'):
                    if line.startswith('#') or line.startswith('@') or not line.strip(): continue
                    f=line.rstrip('\n').split('|')
                    qid=hid(mod,f[0])
                    tasks=[conv_obj(o) for o in f[4].split(';')]
                    rews=[x for x in (conv_rew(r) for r in f[5].split(',')) if x]
                    text=f[3]
                    for a_,b_ in genq.REP: text=re.sub(a_,b_,text)
                    qs.append(quest(qid,f[2],text.rstrip()+'\n\n— '+sign,tasks,rews,[last],key,mod,f[0],mark))
                    last=qid
            for sec in build_progress.sections(mod):
                mark='@@%s:p_%s_%s@@'%(sec['kind'],mod,sec['name'])
                ids={q['id']:hid(mod,'p/'+q['id']) for q in sec['quests']}
                for q in sec['quests']:
                    deps=[ids[d] for d in q['deps'] if d in ids]
                    qs.append(quest(ids[q['id']],q['title'],q['text']+'\n\n— '+sign,q['tasks'],q['rewards'],deps,key,mod,'p/'+q['id'],mark,q.get('icon'),q.get('iconpool')))
            if qs:
                g={'chapter':key,'mod':mod,'quests':qs}
                if mod in MODID: g.update(MODID[mod])
                groups.append(g); total+=len(qs)
                if first_icon is None: first_icon=re.search(r'icon: "([^"]+)"',qs[0]).group(1)
        if any(g['chapter']==key for g in groups):
            chlist.append({'key':key,'title':ctitle,'icon':cicon or first_icon,'group':chapters.GROUP_ID[grp]})
    # Akademie structures: always present
    ex=[]
    for sid,t,d,xp in [('lesehalle','Die verlassene Lesehalle','Irgendwo in der Welt steht noch die alte Lesehalle der Akademie. Finden Sie sie und lesen Sie das Buch auf dem Lesepult: Hier üben Sie Konnektoren und Nebensätze.',40),
                       ('brunnen','Der Sprachbrunnen','Ein Brunnen mit einem Lesepult wartet draußen in der Welt. Suchen Sie ihn auf und lernen Sie hier Verben und Nomen mit ihrer festen Präposition.',40),
                       ('wortturm','Der Wortturm','Ein schmaler Turm birgt ein Buch über die indirekte Rede, den Konjunktiv I. Der Aufstieg lohnt sich; oben liegt eine Belohnung.',70),
                       ('ratshaus','Das Ratshaus','Ein Amtsgebäude voller Formulare wartet draußen in der Welt. Hier lernen Sie den Nominalstil und die Sprache der Behörden.',70),
                       ('wetterstation','Die Wetterstation','Auf einem Turm mit Blitzableiter misst jemand das Wetter. Hier üben Sie den Konjunktiv II: das Irreale und das Höfliche.',70),
                       ('bergstation','Die Bergstation','Eine Hütte in den Bergen dient Wanderern als Rastplatz. Hier üben Sie die Zeitformen: Präteritum, Perfekt, Plusquamperfekt und Futur.',70),
                       ('karawanserei','Die Karawanserei','Ein Rasthof mit Innenhof und Brunnen wartet in der Wüste. Hier üben Sie Vermutungen und Gerüchte mit Modalverben.',70),
                       ('kornspeicher','Der Kornspeicher','Ein Speicher auf Stelzen bewahrt das Korn vor Nässe. Hier üben Sie das Passiv und seine Ersatzformen.',70),
                       ('lagerhaus','Das Lagerhaus','Ein langes Lager mit Regalen und Kisten steht draußen in der Welt. Hier üben Sie Relativsätze und Partizipialattribute.',70),
                       ('torhalle','Die Torhalle','Ein Hof mit drei farbigen Torbögen steht draußen in der Welt. Der Torwärter dort spielt mit Ihnen Artikel-Tore: Lauf zum Tor mit dem richtigen Artikel, ganz ohne Hast.',50),
                       ('jagdhof','Der Jagdhof','Ein umzäunter Hof voller Hühner mit Wörtern am Hals. Die Hühnerhirtin dort startet die Wortjagd: Finden Sie das Huhn mit dem passenden Wort.',50)]:
        ex.append(quest(hid('akademie',sid),t,d+'\n\n— '+vanilla.SIGN['orte'],[('struct','deutschquest:'+sid)],[('xp',xp),('item','minecraft:emerald',3)],[hid('minecraft','werkbank')],'orte','akademie',sid))
    groups.append({'chapter':'orte','mod':'deutschquest','quests':ex}); total+=11
    for c in chlist:
        if c['key'] in ('sprache','orte'): c['group']=chapters.GROUP_ID['akademie']
    data={'chapters':chlist,'chapter_groups':[{'id':chapters.GROUP_ID[k],'title':t} for k,t in chapters.GROUPS],'groups':groups}
    os.makedirs(os.path.dirname(OUT),exist_ok=True)
    json.dump(data,open(OUT,'w',encoding='utf-8'),ensure_ascii=False,indent=0)
    print('quests',total,'groups',len(groups))
main()
