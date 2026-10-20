package cn.cnpcstealth.mixin;
import noppes.npcs.api.wrapper.NPCWrapper;
import org.spongepowered.asm.mixin.Mixin;
@Mixin(value=NPCWrapper.class,remap=false)
public abstract class NPCWrapperMixin implements cn.cnpcstealth.api.FakeAliveAccess {
 public boolean isFakeAlive(){return cn.cnpcstealth.api.FakeAlive.isFakeAlive(((NPCWrapper)(Object)this).getMCEntity());}
 public void setFakeAlive(boolean value){cn.cnpcstealth.api.FakeAlive.setFakeAlive(((NPCWrapper)(Object)this).getMCEntity(),value);}
}
