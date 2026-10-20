package cn.cnpcstealth.mixin;
import noppes.npcs.entity.data.DataAI;
import noppes.npcs.entity.EntityNPCInterface;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import cn.cnpcstealth.api.NpcStealth;
@Mixin(value=DataAI.class,remap=false)
public abstract class DataAIMixin implements cn.cnpcstealth.api.StealthAiAccess {
 @Shadow private EntityNPCInterface npc;
 public NpcStealth getStealth(){return cn.cnpcstealth.api.StealthAPI.get(npc);}
}
