package cn.cnpcstealth;
import cn.cnpcstealth.ai.StealthController;
import cn.cnpcstealth.network.StealthNetwork;
import cn.cnpcstealth.config.GlobalConfig;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.loading.FMLPaths;
@Mod(StealthMod.MODID)
public final class StealthMod {
 public static final String MODID="cnpcstealth";
 public static CommonProxy proxy=new CommonProxy();
 public StealthMod(){
  GlobalConfig.load(FMLPaths.CONFIGDIR.get().resolve("cnpcstealth.toml").toFile());
  StealthNetwork.init();
  net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext.get().getModEventBus().addListener(
   (net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event)->event.enqueueWork(()->
    noppes.npcs.api.NpcAPI.Instance().events().register(new cn.cnpcstealth.compat.CnpcTargetGuard())));

  MinecraftForge.EVENT_BUS.register(new StealthController());
  MinecraftForge.EVENT_BUS.register(new cn.cnpcstealth.hearing.HearingSystem());
  DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,()->()->{
   proxy=new cn.cnpcstealth.client.ClientProxy(); proxy.preInit();
  });
 }
}
