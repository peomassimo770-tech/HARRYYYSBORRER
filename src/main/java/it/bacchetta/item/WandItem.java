package it.bacchetta.item;

import it.bacchetta.BacchettaMod;
import it.bacchetta.entity.SpellProjectileEntity;
import it.bacchetta.spell.Spell;
import it.bacchetta.spell.SpellEffects;
import it.bacchetta.spell.SpellFx;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class WandItem extends Item {
    public static final String NBT_SPELL = "Spell";

    public WandItem(Settings settings) {
        super(settings);
    }

    public static Spell getSpell(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        int i = nbt != null && nbt.contains(NBT_SPELL) ? nbt.getInt(NBT_SPELL) : 0;
        return Spell.byIndex(i);
    }

    public static void setSpell(ItemStack stack, Spell spell) {
        stack.getOrCreateNbt().putInt(NBT_SPELL, spell.ordinal());
    }

    public static ItemStack findWand(PlayerEntity player) {
        if (player.getMainHandStack().getItem() instanceof WandItem) return player.getMainHandStack();
        if (player.getOffHandStack().getItem() instanceof WandItem) return player.getOffHandStack();
        return null;
    }

    public static Text selectedMessage(Spell s) {
        return Text.literal("✦ ").formatted(Formatting.GRAY)
                .append(Text.literal(s.displayName).formatted(s.color, Formatting.BOLD))
                .append(Text.literal("  " + s.description).formatted(Formatting.GRAY));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);
        if (world.isClient || !(player instanceof ServerPlayerEntity sp)) {
            return TypedActionResult.success(stack, world.isClient());
        }
        ServerWorld sw = (ServerWorld) world;
        Spell spell = getSpell(stack);

        if (player.isSneaking()) {
            Spell next = Spell.byIndex(spell.ordinal() + 1);
            setSpell(stack, next);
            player.sendMessage(selectedMessage(next), true);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.PLAYERS, 0.8f, 1.6f);
            return TypedActionResult.success(stack, false);
        }

        if (player.getItemCooldownManager().isCoolingDown(this)) {
            return TypedActionResult.fail(stack);
        }

        Vec3d look = player.getRotationVec(1.0f).normalize();
        Vec3d tip = player.getEyePos().add(look.multiply(0.9)).add(0, -0.18, 0);

        if (spell.kind == Spell.Kind.SELF) {
            if (!SpellEffects.castSelf(spell, sw, sp)) return TypedActionResult.fail(stack);
        } else {
            SpellProjectileEntity e = new SpellProjectileEntity(BacchettaMod.SPELL, sw);
            e.setOwner(player);
            e.setSpell(spell);
            e.setPosition(tip);
            e.setVelocity(look.multiply(spell.speed()));
            sw.spawnEntity(e);
            // scintille sulla punta
            SpellFx.p(sw, SpellFx.trans(spell.c1, spell.c2, 1.6f), tip, 14, 0.12, 0.0);
            SpellFx.p(sw, ParticleTypes.END_ROD, tip, 4, 0.06, 0.03);
            sw.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.ENTITY_EVOKER_CAST_SPELL, SoundCategory.PLAYERS, 0.8f, 1.3f);
        }

        player.getItemCooldownManager().set(this, spell.cooldown);
        player.sendMessage(Text.literal(spell.displayName + "!").formatted(spell.color, Formatting.BOLD), true);
        return TypedActionResult.success(stack, false);
    }
}
