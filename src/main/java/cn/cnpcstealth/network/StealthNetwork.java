package cn.cnpcstealth.network;
import cn.cnpcstealth.StealthMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.*;
import net.minecraftforge.network.simple.SimpleChannel;
public final class StealthNetwork {
 public static final Facade CHANNEL=new Facade();
 public static void init(){CHANNEL.raw.messageBuilder(EditPacket.class,0,NetworkDirection.PLAY_TO_SERVER)
  .encoder(EditPacket::toBytes).decoder(b->{var p=new EditPacket();p.fromBytes(b);return p;}).consumerNetworkThread(EditPacket::handle).add();
  CHANNEL.raw.messageBuilder(StatePacket.class,1,NetworkDirection.PLAY_TO_CLIENT)
  .encoder(StatePacket::toBytes).decoder(b->{var p=new StatePacket();p.fromBytes(b);return p;}).consumerNetworkThread(StatePacket::handle).add();
  CHANNEL.raw.messageBuilder(RuntimePacket.class,2,NetworkDirection.PLAY_TO_CLIENT)
  .encoder(RuntimePacket::toBytes).decoder(b->{var p=new RuntimePacket();p.fromBytes(b);return p;}).consumerNetworkThread(RuntimePacket::handle).add();
 }
 public static final class Facade {
  public final SimpleChannel raw=NetworkRegistry.newSimpleChannel(new ResourceLocation(StealthMod.MODID,"main"),()->"1", "1"::equals,"1"::equals);
  public void sendToServer(Object packet){raw.sendToServer(packet);}
  public void sendTo(Object packet,ServerPlayer p){raw.send(PacketDistributor.PLAYER.with(()->p),packet);}
  public void sendToAllTracking(Object packet,Entity e){raw.send(PacketDistributor.TRACKING_ENTITY.with(()->e),packet);}
 }
}
