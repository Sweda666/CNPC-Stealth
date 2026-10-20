package cn.cnpcstealth.client;
import cn.cnpcstealth.config.DialogueSettings;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;
import noppes.npcs.client.gui.util.*;
import noppes.npcs.client.gui.select.GuiSoundSelection;
/** Edits a local draft; the owning settings page performs one permission-checked commit. */
final class DialogueEditor extends RoundedPage implements ITextfieldListener,ISubGuiListener {
 private DialogueSettings data;private final DialogueSettings.Action action;private final boolean editable;private int selected;
 DialogueEditor(DialogueSettings data,DialogueSettings.Action action,boolean editable){this.data=data;this.action=action;this.editable=editable;closeOnEsc=true;}
 DialogueSettings result(){capture();return data;}
 public void initGui(){capture();super.initGui();
 addLabel(new GuiNpcLabel(90,fit(I18n.format("cnpcstealth.dialogue."+action.id()),xSize-24),guiLeft+12,guiTop+10));
 addLabel(new GuiNpcLabel(91,"cnpcstealth.lines.columns",guiLeft+12,guiTop+28));
 beginGrid(44,ySize-34,360);
 for(int index=0;index<8;index++){final int slot=index;cell((x,y,width)->{
 int textWidth=(width-68)*3/5,soundWidth=width-68-textWidth;DialogueSettings.Entry line=data.get(action,slot);
 addLabel(new GuiNpcLabel(100+slot,Integer.toString(slot+1),guiLeft+x,guiTop+y+6));
 GuiNpcTextField text=new GuiNpcTextField(slot,this,fontRenderer,guiLeft+x+12,guiTop+y,textWidth,EditorGridLayout.CONTROL_HEIGHT,line.text);text.setMaxStringLength(256);text.setEnabled(editable);addTextField(text);
 GuiNpcTextField sound=new GuiNpcTextField(slot+10,this,fontRenderer,guiLeft+x+textWidth+18,guiTop+y,soundWidth,EditorGridLayout.CONTROL_HEIGHT,line.sound);sound.setMaxStringLength(128);sound.setEnabled(editable);addTextField(sound);
 addButton(new GuiNpcButton(slot+20,guiLeft+x+width-44,guiTop+y,44,EditorGridLayout.CONTROL_HEIGHT,"mco.template.button.select"));getButton(slot+20).enabled=editable;
 });}finishGrid();
 addButton(new GuiNpcButton(82,guiLeft+xSize-112,guiTop+ySize-30,100,20,"cnpcstealth.confirm"));}
 private void capture(){for(int i=0;i<8;i++)if(getTextField(i)!=null&&getTextField(i+10)!=null)data=data.with(action,i,getTextField(i).getText(),getTextField(i+10).getText());}
 public void unFocused(GuiNpcTextField field){capture();}
 protected void actionPerformed(GuiButton button){capture();if(button.id==82){close();return;}if(button.id>=20&&button.id<28){selected=button.id-20;setSubGui(new GuiSoundSelection(data.get(action,selected).sound));}}
 public void subGuiClosed(SubGuiInterface gui){capture();if(gui instanceof GuiSoundSelection){GuiSoundSelection sound=(GuiSoundSelection)gui;if(sound.selectedResource!=null){DialogueSettings.Entry old=data.get(action,selected);String id=sound.selectedResource.toString();data=data.with(action,selected,old.text,id);if(getTextField(selected+10)!=null)getTextField(selected+10).setText(id);}}initGui();}
 public void save(){capture();}
}
