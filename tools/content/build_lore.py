import sys, importlib.util, os, re
sys.path.insert(0, os.path.dirname(__file__))
import lorelib
L = 'src/main/resources/data/deutschquest/deutschquest/lore/'
def norm(x): return re.sub(r'[\W_]+',' ',x.lower()).strip()
def check(entries):
    bad=0
    for (trig,lvl,title,text,q,a,wrong,rde,ren) in entries:
        if norm(a) in norm(text): print('COPIED:',title,'->',a); bad+=1
        if len(text.split())<30: print('SHORT:',title); bad+=1
    if bad: raise SystemExit(1)
def run(modname, mod, header):
    spec = importlib.util.spec_from_file_location(modname, os.path.join(os.path.dirname(__file__), modname + '.py'))
    m = importlib.util.module_from_spec(spec); spec.loader.exec_module(m)
    check(m.E)
    lorelib.write(L + mod + '.tsv', header, m.E)
    print(mod, len(m.E))
if __name__ == '__main__':
    run('lore_cataclysm', 'cataclysm', ['# Cataclysm: story entries (German, B2/C1). Facts from the mod jar (advancement texts, structure biome tags, loot tables, item descriptions); built by tools/content/build_lore.py.',
        '# trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward'])

    run('lore_mowziesmobs', 'mowziesmobs', ['# Mowzie\'s Mobs: story entries (German, B2/C1). Facts: advancement texts from the jar, the mod page and loot tables; built by tools/content/build_lore.py.',
        '# trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward'])
    run('lore_alexscaves', 'alexscaves', ['# Alex\'s Caves: story entries (German, B2/C1). Facts: advancement titles from the jar, the wiki.gg mob and structure lists and loot tables; built by tools/content/build_lore.py.',
        '# trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward'])
    run('lore_terramity', 'terramity', ['# Terramity: story entries (German, B2/C1). Facts: the mod\'s own guidebook and advancements (jar 0.9.8) and loot tables; built by tools/content/build_lore.py.',
        '# trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward'])
    run('lore_born_in_chaos_v1', 'born_in_chaos_v1', ['# born_in_chaos_v1: story entries (German, B2/C1). Facts from the mod jar (advancements, gamerules, item descriptions, structures, loot tables); built by tools/content/build_lore.py.',
        '# trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward'])
    run('lore_call_of_yucutan', 'call_of_yucutan', ['# call_of_yucutan: story entries (German, B2/C1). Facts from the mod jar (advancements, gamerules, item descriptions, structures, loot tables); built by tools/content/build_lore.py.',
        '# trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward'])
    run('lore_irons_spellbooks', 'irons_spellbooks', ['# Iron\'s Spells n Spellbooks: story entries (German, B2/C1). Facts: the mod\'s guide book, advancements, structures and loot tables from the jar; built by tools/content/build_lore.py.',
        '# trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward'])
    run('lore_iss_magicfromtheeast', 'iss_magicfromtheeast', ['# Magic From The East: story entries (German, B2/C1). Facts: the mod\'s guide book, advancements, structures and loot tables from the jar; built by tools/content/build_lore.py.',
        '# trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward'])
    run('lore_netherman', 'netherman', ['# Cult of Azazel (netherman): story entries (German, B2/C1). Facts: advancements, language files, structure files, loot tables and item tooltips of the jar 1.1.4.12 and the Modrinth page; built by tools/content/build_lore.py.',
        '# trigger | level | title | text | question | answer | options (a/b/c/d) | rule DE | rule EN | reward'])
