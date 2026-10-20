package cn.cnpcstealth.client;
import net.minecraft.client.gui.GuiGraphics;
abstract class RoundedPage extends CompactPage {
 @Override public void init(){imageWidth=Math.max(200,width-16);imageHeight=Math.min(320,Math.max(140,height-8));super.init();}
 @Override public void render(GuiGraphics g,int x,int y,float partial){panel(g,0);super.render(g,x,y,partial);}
 protected String fit(String text,int width){return font.width(text)<=width?text:font.plainSubstrByWidth(text,Math.max(0,width-font.width("…")))+"…";}
}
