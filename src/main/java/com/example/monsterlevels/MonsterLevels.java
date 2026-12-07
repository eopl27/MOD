package com.example.monsterlevels;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

@Mod(MonsterLevels.MODID)
public class MonsterLevels {
    public static final String MODID = "monsterlevels";

    // ---------- มอนสเตอร์ ----------
    private static final String TAG_MOB_LEVEL = "monsterlevels_level";
    private static final UUID MOB_HP_UUID = UUID.fromString("6f1c2a10-4b7e-4c39-9a51-1d2e3f405162");
    private static final UUID MOB_DMG_UUID = UUID.fromString("7a2d3b21-5c8f-4d4a-8b62-2e3f4a516273");
    private static final int MOB_MAX_LEVEL = 10;
    private static final double MOB_HP_PER_LEVEL = 0.10;
    private static final double MOB_DMG_PER_LEVEL = 0.05;
    private static final int MOB_XP_MULTIPLIER = 3;

    // ---------- ตัวละคร (ไม่มีเพดานเลเวล) ----------
    private static final String TAG_PLAYER_LEVEL = "pl_level";
    private static final String TAG_PLAYER_XP = "pl_xp";
    private static final UUID P_HP_UUID = UUID.fromString("a1b2c3d4-0001-4000-8000-000000000001");
    private static final UUID P_DMG_UUID = UUID.fromString("a1b2c3d4-0002-4000-8000-000000000002");
    private static final UUID P_ARMOR_UUID = UUID.fromString("a1b2c3d4-0003-4000-8000-000000000003");
    private static final UUID P_SPEED_UUID = UUID.fromString("a1b2c3d4-0004-4000-8000-000000000004");
    private static final double P_HP_PER_LEVEL = 1.0;
    private static final double P_DMG_PER_LEVEL = 0.5;
    private static final double P_ARMOR_PER_LEVEL = 0.2;
    private static final double P_SPEED_PER_LEVEL = 0.005;

    public MonsterLevels() {
        MinecraftForge.EVENT_BUS.register(this);
    }

    // ================= มอนสเตอร์ =================

    @SubscribeEvent
    public void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Monster monster)) {
            return;
        }
        CompoundTag data = monster.getPersistentData();
        if (data.contains(TAG_MOB_LEVEL)) {
            return;
        }
        int level = 1 + monster.getRandom().nextInt(MOB_MAX_LEVEL);
        data.putInt(TAG_MOB_LEVEL, level);
        applyMobLevel(monster, level);
    }

    @SubscribeEvent
    public void onExperienceDrop(LivingExperienceDropEvent event) {
        if (event.getEntity() instanceof Monster) {
            event.setDroppedExperience(event.getDroppedExperience() * MOB_XP_MULTIPLIER);
        }
    }

    private static void applyMobLevel(LivingEntity mob, int level) {
        AttributeInstance hp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) {
            hp.removeModifier(MOB_HP_UUID);
            hp.addPermanentModifier(new AttributeModifier(
                    MOB_HP_UUID, "monsterlevels hp", MOB_HP_PER_LEVEL * level,
                    AttributeModifier.Operation.MULTIPLY_BASE));
            mob.setHealth(mob.getMaxHealth());
        }
        AttributeInstance dmg = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmg != null) {
            dmg.removeModifier(MOB_DMG_UUID);
            dmg.addPermanentModifier(new AttributeModifier(
                    MOB_DMG_UUID, "monsterlevels damage", MOB_DMG_PER_LEVEL * level,
                    AttributeModifier.Operation.MULTIPLY_BASE));
        }
        mob.setCustomName(Component.literal("[Lv." + level + "] " + mob.getType().getDescription().getString()));
        mob.setCustomNameVisible(true);
    }

    // ================= ตัวละคร =================

    private static int getPlayerLevel(Player p) {
        CompoundTag d = p.getPersistentData();
        return d.contains(TAG_PLAYER_LEVEL) ? d.getInt(TAG_PLAYER_LEVEL) : 1;
    }

    // EXP ที่ต้องใช้เพื่อขึ้นจากเลเวล L ไปเลเวล L+1 (ไม่มีเพดาน)
    private static double xpNeeded(int level) {
        return 100.0 + 50.0 * level + (double) level * level;
    }

    private static void addPlayerXp(Player p, double amount) {
        CompoundTag d = p.getPersistentData();
        int level = getPlayerLevel(p);
        double xp = d.getDouble(TAG_PLAYER_XP) + amount;
        boolean leveled = false;
        while (xp >= xpNeeded(level)) {
            xp -= xpNeeded(level);
            level++;
            leveled = true;
        }
        d.putInt(TAG_PLAYER_LEVEL, level);
        d.putDouble(TAG_PLAYER_XP, xp);
        if (leveled) {
            applyPlayerStats(p);
            p.sendSystemMessage(Component.literal("เลเวลขึ้นเป็น " + level));
        }
    }

    private static void applyPlayerStats(Player p) {
        int level = getPlayerLevel(p);
        setMod(p, Attributes.MAX_HEALTH, P_HP_UUID, "playerlevels hp",
                level * P_HP_PER_LEVEL, AttributeModifier.Operation.ADDITION);
        setMod(p, Attributes.ATTACK_DAMAGE, P_DMG_UUID, "playerlevels damage",
                level * P_DMG_PER_LEVEL, AttributeModifier.Operation.ADDITION);
        setMod(p, Attributes.ARMOR, P_ARMOR_UUID, "playerlevels armor",
                level * P_ARMOR_PER_LEVEL, AttributeModifier.Operation.ADDITION);
        setMod(p, Attributes.MOVEMENT_SPEED, P_SPEED_UUID, "playerlevels speed",
                level * P_SPEED_PER_LEVEL, AttributeModifier.Operation.MULTIPLY_BASE);
    }

    private static void setMod(Player p, Attribute attr, UUID id, String name,
                               double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) {
            return;
        }
        inst.removeModifier(id);
        if (amount != 0) {
            inst.addPermanentModifier(new AttributeModifier(id, name, amount, op));
        }
    }

    // แสดงเลเวลและ EXP เหนือแถบไอเทม อัปเดตทุก 1 วินาที
    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        if (!(event.player instanceof ServerPlayer p)) {
            return;
        }
        if (p.tickCount % 20 != 0) {
            return;
        }
        int level = getPlayerLevel(p);
        int xp = (int) p.getPersistentData().getDouble(TAG_PLAYER_XP);
        int need = (int) xpNeeded(level);
        p.displayClientMessage(Component.literal("Lv." + level + "   EXP " + xp + "/" + need), true);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            applyPlayerStats(p);
        }
    }

    @SubscribeEvent
    public void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            applyPlayerStats(p);
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        CompoundTag old = event.getOriginal().getPersistentData();
        CompoundTag now = event.getEntity().getPersistentData();
        now.putInt(TAG_PLAYER_LEVEL, old.contains(TAG_PLAYER_LEVEL) ? old.getInt(TAG_PLAYER_LEVEL) : 1);
        now.putDouble(TAG_PLAYER_XP, old.getDouble(TAG_PLAYER_XP));
    }

    @SubscribeEvent
    public void onMobKilled(LivingDeathEvent event) {
        Entity source = event.getSource().getEntity();
        if (!(source instanceof ServerPlayer p)) {
            return;
        }
        if (event.getEntity() instanceof Monster m) {
            int mobLevel = m.getPersistentData().contains(TAG_MOB_LEVEL)
                    ? m.getPersistentData().getInt(TAG_MOB_LEVEL) : 1;
            double xp = (5.0 + m.getMaxHealth() * 2.0) * (1.0 + mobLevel * 0.1);
            addPlayerXp(p, xp);
        }
    }

    @SubscribeEvent
    public void onBlockBroken(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer p) {
            addPlayerXp(p, 1.0);
        }
    }

    @SubscribeEvent
    public void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            addPlayerXp(p, 2.0);
        }
    }
}
