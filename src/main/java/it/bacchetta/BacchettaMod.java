package it.bacchetta;

import it.bacchetta.entity.SpellProjectileEntity;
import it.bacchetta.item.WandItem;
import it.bacchetta.spell.Spell;
import it.bacchetta.spell.Zones;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class BacchettaMod implements ModInitializer {
    public static final String MOD_ID = "bacchetta";
    public static final Identifier SPELL_PACKET = new Identifier(MOD_ID, "spell_select");

    public static Item WAND;
    public static EntityType<SpellProjectileEntity> SPELL;

    @Override
    public void onInitialize() {
        WAND = Registry.register(Registries.ITEM, new Identifier(MOD_ID, "wand"),
                new WandItem(new Item.Settings().maxCount(1)));

        SPELL = Registry.register(Registries.ENTITY_TYPE, new Identifier(MOD_ID, "spell"),
                FabricEntityTypeBuilder.<SpellProjectileEntity>create(
                                net.minecraft.entity.SpawnGroup.MISC, SpellProjectileEntity::new)
                        .dimensions(EntityDimensions.fixed(0.3f, 0.3f))
                        .trackRangeBlocks(64)
                        .trackedUpdateRate(5)
                        .build());

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(WAND));

        ServerPlayNetworking.registerGlobalReceiver(SPELL_PACKET, (server, player, handler, buf, sender) -> {
            int idx = buf.readInt();
            server.execute(() -> {
                ItemStack wand = WandItem.findWand(player);
                if (wand != null) {
                    Spell s = Spell.byIndex(idx);
                    WandItem.setSpell(wand, s);
                    player.sendMessage(WandItem.selectedMessage(s), true);
                }
            });
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> Zones.tick());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Zones.clear());
    }
}
