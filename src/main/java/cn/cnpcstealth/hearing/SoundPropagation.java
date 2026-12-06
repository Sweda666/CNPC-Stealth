package cn.cnpcstealth.hearing;
import cn.cnpcstealth.config.HearingRules;
import net.minecraft.world.World;
import net.minecraft.util.math.*;
public final class SoundPropagation {
 private SoundPropagation(){}
 public static double radius(double volume,double rangeMultiplier,double maximum){return Math.min(maximum,16*Math.max(1,volume)*rangeMultiplier);}
 public static double intensity(double distance,double volume,double rangeMultiplier,double maximum,double transmission){double radius=radius(volume,rangeMultiplier,maximum);return radius<=0||distance>=radius?0:Math.max(0,volume)*(1-distance/radius)*transmission;}
 /** Visit grid cells once; never load chunks. Endpoint cells belong to source/listener. */
 public static double transmission(World w,Vec3d from,Vec3d to,HearingRules rules){
 if(rules.ignoresOcclusion())return 1;
 double dx=to.x-from.x,dy=to.y-from.y,dz=to.z-from.z;int x=MathHelper.floor(from.x),y=MathHelper.floor(from.y),z=MathHelper.floor(from.z),ex=MathHelper.floor(to.x),ey=MathHelper.floor(to.y),ez=MathHelper.floor(to.z);
 int sx=Double.compare(dx,0),sy=Double.compare(dy,0),sz=Double.compare(dz,0);double tx=dx==0?Double.POSITIVE_INFINITY:((dx>0?x+1.0:x)-from.x)/dx,ty=dy==0?Double.POSITIVE_INFINITY:((dy>0?y+1.0:y)-from.y)/dy,tz=dz==0?Double.POSITIVE_INFINITY:((dz>0?z+1.0:z)-from.z)/dz;
 double ix=dx==0?Double.POSITIVE_INFINITY:Math.abs(1/dx),iy=dy==0?Double.POSITIVE_INFINITY:Math.abs(1/dy),iz=dz==0?Double.POSITIVE_INFINITY:Math.abs(1/dz),v=1;BlockPos.MutableBlockPos p=new BlockPos.MutableBlockPos();
 for(int i=0;i<512;i++){if(x==ex&&y==ey&&z==ez)return rules.attenuate(v);p.setPos(x,y,z);if(!w.isBlockLoaded(p,false))return 0;if(i>0)v*=rules.transmission(w.getBlockState(p));if(v<.0001)return 0;double next=Math.min(tx,Math.min(ty,tz));if(tx==next){x+=sx;tx+=ix;}if(ty==next){y+=sy;ty+=iy;}if(tz==next){z+=sz;tz+=iz;}}return 0;
 }
}
