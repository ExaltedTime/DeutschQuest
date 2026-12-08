"""Picks a distinct, fitting vanilla icon for every quest: from its task (item, mob, biome, structure, dimension, advancement), else from a pool per chapter."""
import os
HERE = os.path.dirname(os.path.abspath(__file__))

EGGS = set('bat bee blaze cat cave_spider chicken cod cow creeper dolphin donkey drowned elder_guardian enderman endermite evoker fox frog ghast glow_squid goat guardian hoglin horse husk iron_golem llama magma_cube mooshroom mule ocelot panda parrot phantom pig piglin piglin_brute pillager polar_bear pufferfish rabbit ravager salmon sheep shulker silverfish skeleton skeleton_horse slime spider squid stray strider tadpole trader_llama tropical_fish turtle vex villager vindicator wandering_trader warden witch wither_skeleton wolf zoglin zombie zombie_horse zombie_villager zombified_piglin axolotl allay sniffer camel'.split())
SPECIAL_MOB = {'ender_dragon': 'dragon_head', 'wither': 'nether_star', 'giant': 'zombie_head'}
# keyword (in the id path) -> item; the first match wins
KEYWORDS = [
    ('village', 'bell'), ('outpost', 'crossbow'), ('mansion', 'totem_of_undying'), ('monument', 'prismarine_bricks'), ('shipwreck', 'oak_boat'), ('pirate', 'oak_boat'),
    ('ship', 'oak_boat'), ('stronghold', 'end_portal_frame'), ('ancient_city', 'sculk_shrieker'), ('mineshaft', 'rail'), ('pyramid', 'sandstone'), ('treasure', 'heart_of_the_sea'),
    ('tower', 'spyglass'), ('citadel', 'gilded_blackstone'), ('fort', 'iron_bars'), ('dungeon', 'spawner'), ('tomb', 'bone_block'), ('shack', 'cauldron'), ('cabin', 'spruce_log'),
    ('ruins', 'mossy_stone_bricks'), ('shrine', 'pink_dye'), ('chapel', 'candle'), ('campsite', 'campfire'), ('fossil', 'bone'), ('grove', 'jungle_sapling'), ('caravan', 'saddle'),
    ('lunarian', 'bell'), ('nether_city', 'crimson_nylium'), ('bastion', 'gilded_blackstone'), ('fortress', 'nether_bricks'), ('end_city', 'purpur_block'),
    ('desert', 'sand'), ('badlands', 'terracotta'), ('savanna', 'acacia_log'), ('baobab', 'acacia_log'), ('jungle', 'jungle_log'), ('rainforest', 'vine'), ('swamp', 'lily_pad'), ('mushroom', 'red_mushroom'),
    ('snowy', 'snow_block'), ('tundra', 'powder_snow_bucket'), ('ice', 'blue_ice'), ('taiga', 'spruce_sapling'), ('redwood', 'spruce_log'), ('birch', 'birch_log'), ('cherry', 'cherry_log'),
    ('meadow', 'azure_bluet'), ('lavender', 'lilac'), ('moor', 'fern'), ('steppe', 'short_grass'), ('volcano', 'magma_block'), ('saguaro', 'cactus'), ('deep_ocean', 'prismarine_shard'),
    ('dripstone', 'pointed_dripstone'), ('lush', 'glow_berries'), ('deep_dark', 'sculk'), ('echoing', 'echo_shard'), ('chorus', 'chorus_flower'), ('crimson', 'crimson_stem'),
    ('nether_jungle', 'warped_wart_block'), ('swampland', 'soul_sand'),
    ('the_nether', 'netherrack'), ('the_end', 'end_stone'), ('the_aether', 'cloud'), ('mars', 'red_sand'), ('moon', 'end_stone'), ('venus', 'blackstone'), ('otherside', 'sculk_catalyst'),
    ('kill_dragon', 'dragon_head'), ('find_end_city', 'shulker_shell'), ('enchant', 'enchanting_table'), ('diamond', 'diamond'), ('armor', 'iron_chestplate'), ('arrow', 'bow'),
    ('sleep', 'red_bed'), ('trade', 'emerald'), ('breed', 'wheat'), ('tame', 'bone'), ('fishy', 'fishing_rod'), ('honey', 'honey_bottle'), ('plant_seed', 'wheat_seeds'),
    ('brew', 'potion'), ('ancient_debris', 'ancient_debris'), ('fall', 'feather'), ('portal', 'obsidian'), ('lexicon', 'book'), ('coffee', 'cocoa_beans'), ('letter', 'paper'),
    ('cooking_pot', 'cauldron'), ('astronaut', 'glass'), ('anvil', 'anvil'), ('way_sign', 'oak_sign'), ('bait', 'string'), ('noble_drop', 'sweet_berries'), ('shooting_star', 'amethyst_shard'),
    ('guidebook', 'book'), ('bronze', 'copper_ingot'), ('mythril', 'iron_ingot'), ('pioneer', 'compass'), ('archaeolog', 'brush'),
]
MOBS = [('wither', 'wither_skeleton_skull'), ('golem', 'iron_block'), ('naga', 'kelp'), ('necromancer', 'wither_rose'), ('orc', 'iron_axe'), ('maw', 'prismarine_shard'),
        ('mimic', 'chest'), ('ignis', 'blaze_rod'), ('leviathan', 'nautilus_shell'), ('sludge', 'slime_block'), ('stalker', 'sculk_sensor'), ('mauler', 'iron_sword'),
        ('alchemist', 'brewing_stand'), ('basher', 'shield'), ('firecaller', 'fire_charge'), ('marauder', 'iron_axe'), ('pyromancer', 'blaze_powder'),
        ('buzzcutter', 'iron_axe'), ('grenadier', 'tnt'), ('inquisitor', 'golden_sword'), ('shieldbearer', 'shield'), ('archer', 'bow'), ('wroughtnaut', 'anvil')]

POOL = {
 'ankommen': 'oak_sign chest barrel bell campfire lantern shield leather_boots wooden_axe stone_pickaxe bucket oak_door ladder flower_pot painting item_frame bookshelf clock spyglass name_tag stone_sword oak_boat'.split(),
 'alltag': 'apple golden_carrot melon_slice sweet_berries glow_berries cookie pumpkin_pie beetroot_soup rabbit_stew cooked_salmon cooked_porkchop hay_block composter smoker cauldron honeycomb beehive sugar_cane cocoa_beans egg fishing_rod lead saddle wheat_seeds poppy dandelion'.split(),
 'natur': 'birch_sapling spruce_sapling jungle_sapling acacia_sapling dark_oak_sapling cherry_sapling mangrove_propagule azalea moss_block lily_pad kelp sea_pickle cactus red_sand grass_block mycelium podzol snow_block packed_ice clay_ball vine fern sunflower lilac peony rose_bush bamboo brown_mushroom tropical_fish pufferfish turtle_egg nautilus_shell seagrass spore_blossom big_dripleaf'.split(),
 'abenteuer': 'diamond_sword bow crossbow trident iron_helmet chainmail_chestplate tnt flint_and_steel totem_of_undying white_banner goat_horn arrow spectral_arrow fire_charge string cobweb rotten_flesh bone gunpowder spider_eye ender_pearl slime_ball iron_axe golden_sword netherite_sword'.split(),
 'tiefe': 'amethyst_cluster raw_copper raw_iron raw_gold coal lapis_lazuli redstone diamond emerald deepslate sculk sculk_sensor glow_ink_sac glow_lichen pointed_dripstone calcite tuff echo_shard recovery_compass copper_ingot tinted_glass lightning_rod candle minecart tnt_minecart moss_carpet'.split(),
 'himmel': 'ender_pearl blaze_rod blaze_powder nether_star nether_wart soul_sand soul_torch netherrack glowstone magma_cream ghast_tear quartz crying_obsidian end_stone chorus_fruit elytra shulker_shell dragon_egg end_crystal firework_rocket gold_ingot netherite_ingot crimson_stem warped_stem shroomlight basalt respawn_anchor beacon'.split(),
 'werkstatt': 'grindstone smithing_table enchanting_table blast_furnace loom cartography_table fletching_table stonecutter piston sticky_piston observer comparator repeater hopper dropper dispenser redstone_lamp daylight_detector note_block jukebox shears flint experience_bottle enchanted_book'.split(),
 'sprache': 'book paper ink_sac feather name_tag filled_map written_book goat_horn jukebox music_disc_cat music_disc_13 music_disc_blocks music_disc_chirp music_disc_far music_disc_mall music_disc_mellohi music_disc_stal music_disc_strad music_disc_ward music_disc_wait music_disc_11 flower_banner_pattern globe_banner_pattern creeper_banner_pattern skull_banner_pattern chiseled_bookshelf candle lantern'.split(),
 'orte': 'filled_map compass clock spyglass lightning_rod water_bucket hay_block barrel sandstone packed_ice bookshelf name_tag'.split(),
}
EVERYTHING = [i for p in POOL.values() for i in p]
UGLY = set(['air', 'debug_stick', 'command_block', 'chain_command_block', 'repeating_command_block', 'command_block_minecart', 'barrier', 'light', 'structure_void', 'structure_block', 'jigsaw', 'bedrock', 'knowledge_book', 'spawner', 'reinforced_deepslate', 'petrified_oak_slab', 'frogspawn', 'budding_amethyst', 'dragon_egg', 'farmland', 'dirt_path', 'end_portal_frame', 'infested_stone'])


def load_valid():
    fn = os.path.join(HERE, 'vanilla_items.txt')
    return set(open(fn).read().split()) if os.path.exists(fn) else None


def candidates(kind, ident):
    ns, _, path = ident.partition(':')
    out = []
    if kind == 'kill':
        name = path
        if ns == 'minecraft':
            if name in SPECIAL_MOB: out.append(SPECIAL_MOB[name])
            if name in EGGS: out.append(name + '_spawn_egg')
        for k, v in MOBS:
            if k in name: out.append(v); break
        return out
    for k, v in KEYWORDS:
        if k in path or k in ns and kind == 'dimension':
            out.append(v)
    return out


class Picker:
    def __init__(self):
        self.used = {}
        self.valid = load_valid()
        self.reserved = set()

    def reserve(self, items):
        self.reserved = {'minecraft:' + i if ':' not in i else i for i in items}

    def ok(self, i):
        return self.valid is None or i.split(':',1)[1] in self.valid or i.split(':')[0] != 'minecraft'

    def pick(self, tasks, chap, fixed=None, pool=None):
        """tasks: list of tuples (kind, id, ...). Returns 'ns:item'. Icons are distinct within a chapter."""
        cands = []
        if fixed: cands.append(fixed)
        for t in tasks:
            if t[0] == 'item': cands.append(t[1].split(':', 1)[1] if t[1].startswith('minecraft:') else t[1])
        for t in tasks:
            kind = {'struct': 'struct', 'biome': 'biome', 'dim': 'dimension', 'adv': 'adv', 'kill': 'kill'}.get(t[0])
            if kind: cands += candidates(kind, t[1])
        # an item from a mod keeps its full id; vanilla ids are bare here
        extra = sorted(self.valid - UGLY) if self.valid else []
        for c in cands + (pool or []) + POOL.get(chap, []) + EVERYTHING + extra:
            full = c if ':' in c else 'minecraft:' + c
            if (chap, full) in self.used or not self.ok(full): continue
            if full in self.reserved and not (fixed and (full == fixed or full == 'minecraft:' + fixed)): continue
            self.used[(chap, full)] = 1
            return full
        return 'minecraft:paper'
