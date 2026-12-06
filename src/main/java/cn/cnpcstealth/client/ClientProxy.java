package cn.cnpcstealth.client;

import cn.cnpcstealth.CommonProxy;
import cn.cnpcstealth.compat.CnpcBridge;
import cn.cnpcstealth.network.StatePacket;
import cn.cnpcstealth.network.RuntimePacket;
import cn.cnpcstealth.config.StealthSettings;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.FMLNetworkEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import noppes.npcs.client.gui.mainmenu.GuiNpcAI;
import noppes.npcs.client.gui.util.GuiNPCInterface;
import noppes.npcs.client.gui.util.GuiNpcButton;

public final class ClientProxy extends CommonProxy {
    static final Map<UUID, StatePacket> STATES = new HashMap<>();
    private static final int BUTTON = 7801;
    private int cleanupTicks;
    private final AwarenessIconRenderer icons = new AwarenessIconRenderer();
    @Override public void preInit() {
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new VisionRenderer());
        MinecraftForge.EVENT_BUS.register(new HearingDebugRenderer());
        MinecraftForge.EVENT_BUS.register(icons);
    }
    @Override public void receiveState(StatePacket packet) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world == null || mc.world.provider.getDimension() != packet.dimension) return;
            Entity entity = mc.world.getEntityByID(packet.id);
            if (entity == null || entity.getUniqueID().equals(packet.uuid)) STATES.put(packet.uuid, packet);
            if (entity != null && entity.getUniqueID().equals(packet.uuid)) {
                StealthSettings next=packet.settings();
                if (!packet.editor) {
                    next=next.withDialoguesFrom(StealthSettings.cached(entity));
                }
                next.write(entity);
            }
            if (mc.currentScreen instanceof GuiNPCInterface) {
                GuiNPCInterface gui = (GuiNPCInterface) mc.currentScreen;
                if (gui.getSubGui() instanceof StealthEditor) ((StealthEditor) gui.getSubGui()).receive(packet);
            }
        });
    }
    @Override public void receiveRuntime(RuntimePacket packet) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc.world == null || mc.world.provider.getDimension() != packet.dimension) return;
            Entity entity = mc.world.getEntityByID(packet.id);
            StatePacket previous = STATES.get(packet.uuid);
            if (entity == null || !entity.getUniqueID().equals(packet.uuid) || previous == null
                || previous.id != packet.id || previous.dimension != packet.dimension) return;
            packet.applyTo(previous);
            previous.editor = false;
            previous.editable = false;
        });
    }
    @SubscribeEvent public void disconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent event) {
        Minecraft.getMinecraft().addScheduledTask(() -> { STATES.clear(); icons.clear(); });
    }
    @SubscribeEvent public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ++cleanupTicks % 200 != 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null) { STATES.clear(); icons.clear(); return; }
        STATES.entrySet().removeIf(entry -> {
            Entity entity = mc.world.getEntityByID(entry.getValue().id);
            return entry.getValue().dimension != mc.world.provider.getDimension()
                || entity == null || !entity.getUniqueID().equals(entry.getKey());
        });
    }
    @SubscribeEvent public void init(GuiScreenEvent.InitGuiEvent.Post event) { inject(event.getGui()); }
    @SubscribeEvent public void draw(GuiScreenEvent.DrawScreenEvent.Pre event) { inject(event.getGui()); }
    private void inject(net.minecraft.client.gui.GuiScreen screen) {
        if (!(screen instanceof GuiNpcAI)) return;
        GuiNpcAI gui = (GuiNpcAI) screen;
        if (!gui.hasSubGui() && gui.getButton(BUTTON) == null) {
            gui.addButton(new GuiNpcButton(BUTTON, gui.guiLeft + 230, gui.guiTop + 160, 90, 20, "cnpcstealth.title"));
        }
    }
    @SubscribeEvent public void action(GuiScreenEvent.ActionPerformedEvent.Pre event) {
        if (!(event.getGui() instanceof GuiNpcAI) || event.getButton().id != BUTTON) return;
        GuiNpcAI gui = (GuiNpcAI) event.getGui();
        if (gui.hasSubGui()) return;
        event.setCanceled(true);
        gui.setSubGui(new StealthEditor(gui.npc));
    }
}
