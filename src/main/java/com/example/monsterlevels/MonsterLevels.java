package com.example.monsterlevels;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod(MonsterLevels.MODID)
public class MonsterLevels {
    public static final String MODID = "monsterlevels";

    private static final String TAG_LEVEL = "monsterlevels_level";
    private static final UUID HP_UUID = UUID.fromString("6f1c2a10-4b7e-4c39-9a51-1d2e3f405162");
    private static final UUID DMG_UUID = UUID.fromString("7a2d3b21-5c8f-4d4a-8b62-2e3f4a516273");

    // Levels 1..MAX_LEVEL. Each level adds 10% health and 5% damage.
    private static final int MAX_LEVEL = 10;
    private static final double HP_PER_LEVEL = 0.10;
    private static final double DMG_PER_LEVEL = 0.05;

    // How many times more XP orbs monsters drop.
    private static final int XP_MULTIPLIER = 3;

    public MonsterLevels() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Monster monster)) {
            return;
        }
        CompoundTag data = monster.getPersistentData();
        if (data.contains(TAG_LEVEL)) {
            return; // already leveled, keep the same level after reload
        }
        int level = 1 + monster.getRandom().nextInt(MAX_LEVEL);
        data.putInt(TAG_LEVEL, level);
        applyLevel(monster, level);
    }

    @SubscribeEvent
    public void onExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Monster) {
            event.setDroppedExperience(event.getDroppedExperience() * XP_MULTIPLIER);
        }
    }

    private static void applyLevel(LivingEntity mob, int level) {
        AttributeInstance hp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.removeModifier(HP_UUID);
            hp.addPermanentModifier(new AttributeModifier(
                    HP_UUID, "monsterlevels hp", HP_PER_LEVEL * level,
                    AttributeModifier.Operation.MULTIPLY_BASE));
            mob.setHealth(mob.getMaxHealth());
        }

        AttributeInstance dmg = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.removeModifier(DMG_UUID);
            dmg.addPermanentModifier(new AttributeModifier(
                    DMG_UUID, "monsterlevels damage", DMG_PER_LEVEL * level,
                    AttributeModifier.Operation.MULTIPLY_BASE));
        }

        mob.setCustomName(Component.literal("[Lv." + level + "] " + mob.getType().getDescription().getString()));
        mob.setCustomNameVisible(true);
    }
}
