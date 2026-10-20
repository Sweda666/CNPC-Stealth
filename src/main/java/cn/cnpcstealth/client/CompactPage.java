package cn.cnpcstealth.client;
import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import noppes.npcs.shared.client.gui.components.*;
abstract class CompactPage extends GuiBasic {
 private final List<Entry> entries=new ArrayList<>();
 private final Map<Integer,Integer> offsets=new HashMap<>();
 private EditorGridLayout layout;
 private int contentTop,contentBottom,contentWidth,minimumWidth;
 private boolean dragging;
 protected interface Cell {void draw(int x,int y,int width);}
 protected int scrollKey(){return 0;}
 @Override public void init(){drawDefaultBackground=false;super.init();}
 protected void beginGrid(int top,int bottom,int minimumColumnWidth){entries.clear();contentTop=top;contentBottom=bottom;contentWidth=imageWidth-32;minimumWidth=minimumColumnWidth;}
 protected void section(String title){entries.add(new Entry(title,null));}
 protected void cell(Cell cell){entries.add(new Entry(null,cell));}
 protected void finishGrid(){
  layout=new EditorGridLayout(contentWidth,contentBottom-contentTop,minimumWidth);
  for(int i=0;i<entries.size();i++)layout.add(i,entries.get(i).title!=null,contentWidth);
  int offset=layout.clamp(offsets.getOrDefault(scrollKey(),0));offsets.put(scrollKey(),offset);
  for(EditorGridLayout.Slot slot:layout.slots){if(slot.row<offset||slot.row>=offset+layout.visibleRows)continue;Entry e=entries.get(slot.index);int y=contentTop+(slot.row-offset)*EditorGridLayout.ROW_HEIGHT;
   if(e.title!=null)addLabel(new GuiLabel(9000+slot.index,e.title,guiLeft+12,guiTop+y+4));else e.cell.draw(12+slot.x,y,slot.width);}
 }
 @Override public void render(GuiGraphics g,int x,int y,float partial){super.render(g,x,y,partial);if(!hasSubGui()&&layout!=null&&layout.maximumScroll()>0){int left=guiLeft+imageWidth-13,top=guiTop+contentTop,height=layout.visibleRows*EditorGridLayout.ROW_HEIGHT,thumb=thumbHeight(height);int at=top+(height-thumb)*offset()/layout.maximumScroll();g.fill(left,top,left+4,top+height,0x55444444);g.fill(left,at,left+4,at+thumb,0xff737373);}}
 protected boolean acceptScroll(){return true;}
 @Override public boolean mouseScrolled(double x,double y,double delta){if(!hasSubGui()&&acceptScroll()&&layout!=null&&inside(x,y)){scrollTo(offset()+(delta>0?-2:2));return true;}return super.mouseScrolled(x,y,delta);}
 @Override public boolean mouseClicked(double x,double y,int button){if(button==0&&!hasSubGui()&&layout!=null&&layout.maximumScroll()>0&&x>=guiLeft+imageWidth-16&&inside(x,y)){dragging=true;dragTo(y);return true;}return super.mouseClicked(x,y,button);}
 @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy){if(dragging){dragTo(y);return true;}return super.mouseDragged(x,y,button,dx,dy);}
 @Override public boolean mouseReleased(double x,double y,int button){dragging=false;return super.mouseReleased(x,y,button);}
 private boolean inside(double x,double y){return x>=guiLeft+8&&x<guiLeft+imageWidth-6&&y>=guiTop+contentTop&&y<guiTop+contentBottom;}
 private int offset(){return offsets.getOrDefault(scrollKey(),0);}
 private int thumbHeight(int height){return Math.max(12,height*layout.visibleRows/layout.rows());}
 private void dragTo(double y){int height=layout.visibleRows*EditorGridLayout.ROW_HEIGHT,thumb=thumbHeight(height);scrollTo((int)Math.round((y-guiTop-contentTop-thumb/2.0)*layout.maximumScroll()/Math.max(1,height-thumb)));}
 private void scrollTo(int value){value=layout.clamp(value);if(value!=offset()){offsets.put(scrollKey(),value);init();}}
 protected void tooltip(GuiGraphics g,List<String> lines,int x,int y){g.renderComponentTooltip(font,lines.stream().map(Component::literal).map(c->(Component)c).toList(),x,y);}
 protected void panel(GuiGraphics g,int top){
  int[] xx={guiLeft,guiLeft+8,guiLeft+imageWidth-8,guiLeft+imageWidth},yy={guiTop+top,guiTop+top+8,guiTop+imageHeight-8,guiTop+imageHeight},u={0,8,248,256},v={0,8,209,217};
  for(int r=0;r<3;r++)for(int c=0;c<3;c++)g.blit(getResource("menubg.png"),xx[c],yy[r],xx[c+1]-xx[c],yy[r+1]-yy[r],u[c],v[r],u[c+1]-u[c],v[r+1]-v[r],256,256);
 }
 private record Entry(String title,Cell cell){}
}
