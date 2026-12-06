package cn.cnpcstealth.network;

import cn.cnpcstealth.StealthMod;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

public final class StealthNetwork {
    public static final SimpleNetworkWrapper CHANNEL = NetworkRegistry.INSTANCE.newSimpleChannel(StealthMod.MODID);
    public static void init() {
        CHANNEL.registerMessage(EditPacket.Handler.class, EditPacket.class, 0, Side.SERVER);
        CHANNEL.registerMessage(StatePacket.Handler.class, StatePacket.class, 1, Side.CLIENT);
        CHANNEL.registerMessage(RuntimePacket.Handler.class, RuntimePacket.class, 2, Side.CLIENT);
    }
}
