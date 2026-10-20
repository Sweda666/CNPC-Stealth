package cn.cnpcstealth.compat;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import noppes.npcs.entity.EntityNPCInterface;
import cn.cnpcstealth.api.FakeAlive;

/** Only CNPC names use reflection; Minecraft calls remain reobfuscated by ForgeGradle. */
public final class CnpcBridge {
    public static boolean isCorpseEvidence(Entity entity) {
        if (!(entity instanceof EntityNPCInterface)) return false;
        EntityNPCInterface npc = (EntityNPCInterface) entity;
        if (npc.isDead || npc.isInvisible()) return false;
        if (npc.isKilled()) return npc.stats != null && !npc.stats.hideKilledBody
            && npc.stats.spawnCycle >= 0 && npc.stats.spawnCycle <= 2;
        return npc.isEntityAlive() && !FakeAlive.isFakeAlive(npc);
    }
    private static Class<?> npcClass;
    public static boolean isNpc(Object entity) {
        if (!(entity instanceof Entity)) return false;
        if (npcClass == null) {
            try { npcClass = Class.forName("noppes.npcs.entity.EntityNPCInterface"); }
            catch (ClassNotFoundException e) { throw new IllegalStateException("CustomNPCs is required", e); }
        }
        return npcClass.isInstance(entity);
    }
    public static Object field(Object object, String name) {
        try { return object.getClass().getField(name).get(object); }
        catch (ReflectiveOperationException e) { throw new IllegalStateException("Unsupported CNPC field: " + name, e); }
    }
    public static boolean hostile(Entity npc, EntityPlayer player) {
        return factionRelation(npc, player, "isAggressiveToPlayer");
    }
    /** CNPC evaluates the player's current reputation with this NPC's faction. */
    public static boolean filtersPlayer(Entity npc, EntityPlayer player, boolean friendly, boolean neutral) {
        return friendly && factionRelation(npc, player, "isFriendlyToPlayer")
            || neutral && factionRelation(npc, player, "isNeutralToPlayer");
    }
    private static boolean factionRelation(Entity npc, EntityPlayer player, String method) {
        Object faction = field(npc, "faction");
        if (faction == null) return false;
        try {
            return (Boolean) faction.getClass().getMethod(method, EntityPlayer.class).invoke(faction, player);
        } catch (ReflectiveOperationException e) { throw new IllegalStateException("Unsupported CNPC faction API", e); }
    }
    public static boolean sameFaction(Entity first, Entity second) {
        Object a = field(first, "faction"), b = field(second, "faction");
        return a != null && b != null && field(a, "id").equals(field(b, "id"));
    }
    public static boolean mayEdit(EntityPlayerMP player, Entity npc) {
        if (player.getDistanceSq(npc) > 64 * 64) return false;
        boolean wand = isWand(player.getHeldItemMainhand()) || isWand(player.getHeldItemOffhand());
        // Match the CNPC editor session, rather than allowing arbitrary client entity ids.
        try {
            Class<?> controller = Class.forName("noppes.npcs.controllers.data.PlayerData");
            Object data = controller.getMethod("get", EntityPlayer.class).invoke(null, player);
            Object editing = field(data, "editingNpc");
            return wand && editing == npc && (player.capabilities.isCreativeMode || player.canUseCommand(2, "noppes"));
        } catch (ReflectiveOperationException e) { return false; }
    }
    private static boolean isWand(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem().getRegistryName() != null
            && "customnpcs:npcwand".equals(stack.getItem().getRegistryName().toString());
    }
}
