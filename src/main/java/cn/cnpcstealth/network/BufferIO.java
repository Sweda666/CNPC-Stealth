package cn.cnpcstealth.network;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.nbt.CompoundTag;
public final class BufferIO {
 public static String readUTF8String(FriendlyByteBuf b){return b.readUtf(32767);}
 public static void writeUTF8String(FriendlyByteBuf b,String s){b.writeUtf(s,32767);}
 public static CompoundTag readTag(FriendlyByteBuf b){return b.readNbt();}
 public static void writeTag(FriendlyByteBuf b,CompoundTag n){b.writeNbt(n);}
}
