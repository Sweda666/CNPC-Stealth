package cn.cnpcstealth.client;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
abstract class RoundedPage extends CompactPage {
 public void initGui(){xSize=Math.max(200,width-16);ySize=Math.min(320,Math.max(140,height-8));super.initGui();}
 public void drawScreen(int mouseX,int mouseY,float partial){drawPanel();super.drawScreen(mouseX,mouseY,partial);}
 private void drawPanel(){int[] x={guiLeft,guiLeft+8,guiLeft+xSize-8,guiLeft+xSize},y={guiTop,guiTop+8,guiTop+ySize-8,guiTop+ySize},u={0,8,248,256},v={0,8,209,217};mc.getTextureManager().bindTexture(getResource("menubg.png"));GlStateManager.color(1,1,1,1);BufferBuilder b=Tessellator.getInstance().getBuffer();b.begin(7,DefaultVertexFormats.POSITION_TEX);for(int r=0;r<3;r++)for(int c=0;c<3;c++){b.pos(x[c],y[r+1],0).tex(u[c]/256.,v[r+1]/256.).endVertex();b.pos(x[c+1],y[r+1],0).tex(u[c+1]/256.,v[r+1]/256.).endVertex();b.pos(x[c+1],y[r],0).tex(u[c+1]/256.,v[r]/256.).endVertex();b.pos(x[c],y[r],0).tex(u[c]/256.,v[r]/256.).endVertex();}Tessellator.getInstance().draw();}
 protected String fit(String text,int width){return fontRenderer.getStringWidth(text)<=width?text:fontRenderer.trimStringToWidth(text,Math.max(0,width-fontRenderer.getStringWidth("…")))+"…";}
}
