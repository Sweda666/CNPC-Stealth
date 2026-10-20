package cn.cnpcstealth;

import cn.cnpcstealth.ai.StealthController;
import cn.cnpcstealth.network.StealthNetwork;
import cn.cnpcstealth.config.GlobalConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

@Mod(modid = StealthMod.MODID, name = "CNPC Stealth Mode", version = "1.0.0",
     dependencies = "required-after:customnpcs", acceptedMinecraftVersions = "[1.12.2]",
     acceptableRemoteVersions = "[1.0.0]")
public final class StealthMod {
    public static final String MODID = "cnpcstealth";
    @SidedProxy(clientSide = "cn.cnpcstealth.client.ClientProxy", serverSide = "cn.cnpcstealth.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        GlobalConfig.load(event.getSuggestedConfigurationFile());
        StealthNetwork.init();
        MinecraftForge.EVENT_BUS.register(new StealthController());
        MinecraftForge.EVENT_BUS.register(new cn.cnpcstealth.hearing.HearingSystem());
        proxy.preInit();
    }
}
