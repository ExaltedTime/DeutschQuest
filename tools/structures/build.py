from sg import *
BOOKS = {
 'lesehalle': ('Fundstück: Konnektoren', ['Wer die Halle liest, wird klüger.\n\nKonnektoren verbinden Gedanken:\nweil, obwohl, damit, sodass, falls','Nach dem Nebensatz steht das Verb am Ende; der Hauptsatz beginnt dann mit dem Verb.']),
 'wortturm': ('Fundstück: Konjunktiv I', ['Der Turm der Wörter.\n\nIndirekte Rede:\nEr sagte, er sei müde.\nSie meinte, man habe alles gesehen.','Der Konjunktiv I gibt wieder, ohne zu bestätigen.']),
 'brunnen': ('Fundstück: Präpositionen', ['Aus dem Brunnen wird Wasser geschöpft.\n\nwarten auf + Akk.\nAngst haben vor + Dat.','Verben und Nomen verlangen eine feste Präposition. Lernen Sie sie als Block.']),
}
def ruin():
    t=T(11,7,11,'lesehalle')
    t.fill(0,0,0,10,0,10,'stone_bricks')
    for x in range(11):
        for z in range(11):
            if (x*7+z*3)%5==0: t.set(x,0,z,'mossy_stone_bricks')
    t.hollow(1,0,1,9,5,9,'stone_bricks')
    t.fill(2,1,2,8,4,8,'air'); t.fill(1,1,1,9,4,9,'air') if False else None
    for y in range(1,5):
        for x in range(1,10):
            for z in range(1,10):
                if x in(1,9) or z in(1,9):
                    t.set(x,y,z,'cracked_stone_bricks' if (x+y+z)%4==0 else 'stone_bricks' if y<4 else 'air')
    for x in range(2,9):
        for z in range(2,9): t.set(x,1,z,'air')
    t.fill(5,1,1,5,2,1,'air')  # door
    for x in range(3,8):
        t.set(x,3,1,'air')
    t.set(2,4,2,'air'); t.set(8,4,8,'air')
    for z in (3,5,7):
        for x in (2,3): t.set(x,1,z,'bookshelf'); t.set(x,2,z,'bookshelf')
        for x in (7,8): t.set(x,1,z,'bookshelf'); t.set(x,2,z,'bookshelf')
    t.set(5,1,5,'lectern',{'facing':'south','has_book':'true'},lectern_nbt(book_nbt(*[BOOKS['lesehalle'][0],'Akademie']+[BOOKS['lesehalle'][1]])))
    t.set(5,1,8,'chest',{'facing':'north'},chest_nbt('deutschquest:chests/lesehalle'))
    t.set(5,2,0,'oak_wall_sign' ,{'facing':'north'},sign_nbt(['Lesehalle','der Akademie'])) if False else None
    t.set(4,1,1,'air');t.set(6,1,1,'air')
    t.set(0,1,5,'oak_sign',{'rotation':'4'},sign_nbt(['Lesehalle','Bitte leise!']))
    t.save()
def tower():
    t=T(7,14,7,'wortturm')
    t.fill(0,0,0,6,0,6,'cobblestone')
    for y in range(1,13):
        for x in range(7):
            for z in range(7):
                if (x in(0,6) or z in(0,6)) and not((x in(0,6))and(z in(0,6)) and False):
                    t.set(x,y,z,'stone_bricks' if y%4 else 'chiseled_stone_bricks')
    for y in range(1,13): t.fill(1,y,1,5,y,5,'air')
    t.fill(3,1,0,3,2,0,'air')
    for y in (4,8,12): t.fill(1,y,1,5,y,5,'spruce_planks')
    for y in (4,8): t.fill(2,y,2,3,y,3,'air')
    for y in (2,6,10):
        t.set(0,y+1,3,'glass_pane'); t.set(6,y+1,3,'glass_pane')
    for y in (1,5,9):
        t.set(1,y,3,'ladder',{'facing':'east'}) if False else None
    for y in range(1,12): t.set(5,y,5,'ladder',{'facing':'west'}) if False else None
    for y in range(1,12): t.set(1,y,1,'ladder',{'facing':'south'})
    for (x,y,z,l) in [(2,1,4,'Wortturm'),]:
        pass
    t.set(5,1,5,'chest',{'facing':'west'},chest_nbt('deutschquest:chests/wortturm'))
    t.set(3,5,3,'lectern',{'facing':'south','has_book':'true'},lectern_nbt(book_nbt(BOOKS['wortturm'][0],'Akademie',BOOKS['wortturm'][1])))
    t.set(2,9,5,'bookshelf'); t.set(3,9,5,'bookshelf'); t.set(4,9,5,'bookshelf')
    t.fill(0,13,0,6,13,6,'stone_brick_slab')
    for x in range(7):
        for z in range(7):
            if (x in(0,6) or z in(0,6)) and (x+z)%2==0: t.set(x,13,z,'stone_brick_wall')
    t.fill(1,13,1,5,13,5,'air')
    t.set(3,1,2,'torch') if False else None
    t.set(3,13,3,'lantern',{'hanging':'false'})
    t.save()
def fountain():
    t=T(9,5,9,'brunnen')
    t.fill(0,0,0,8,0,8,'stone_bricks')
    t.fill(2,1,2,6,1,6,'stone_brick_slab')
    t.hollow(2,1,2,6,2,6,'stone_bricks'); t.fill(3,2,3,5,2,5,'water'); t.fill(3,1,3,5,1,5,'water')
    t.fill(2,2,2,6,2,2,'stone_brick_slab',{'type':'bottom'})
    for x,z in((2,2),(6,2),(2,6),(6,6)):
        t.fill(x,3,z,x,4,z,'stone_brick_wall')
    t.fill(2,5-1,2,6,4,6,'air') if False else None
    for x,z in((2,2),(6,2),(2,6),(6,6)): t.set(x,3,z,'stone_brick_wall'); t.set(x,4,z,'stone_brick_wall')
    t.set(4,3,4,'stone_brick_wall'); t.set(4,2,4,'stone_bricks')
    t.set(4,3,4,'water') if False else None
    t.set(4,2,6,'lectern',{'facing':'north','has_book':'true'},lectern_nbt(book_nbt(BOOKS['brunnen'][0],'Akademie',BOOKS['brunnen'][1])))
    t.set(4,1,0,'oak_sign',{'rotation':'8'},sign_nbt(['Sprachbrunnen','Trink und lerne']))
    t.save()
ruin(); tower(); fountain()
