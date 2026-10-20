package cn.cnpcstealth.client;
import cn.cnpcstealth.config.DialogueSettings;

import net.minecraft.client.resources.language.I18n;
import noppes.npcs.shared.client.gui.components.*;
import noppes.npcs.shared.client.gui.listeners.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.GuiGraphics;
import noppes.npcs.client.gui.select.GuiSoundSelection;
/** Edits a local draft; the owning settings page performs one permission-checked commit. */
final class DialogueEditor extends RoundedPage implements ITextfieldListener {
 private DialogueSettings data;private final DialogueSettings.Action action;private final boolean editable;private int selected;
 DialogueEditor(DialogueSettings data,DialogueSettings.Action action,boolean editable){this.data=data;this.action=action;this.editable=editable;closeOnEsc=true;}
 DialogueSettings result(){capture();return data;}
 public void init(){capture();super.init();
 addLabel(new GuiLabel(90,fit(I18n.get("cnpcstealth.dialogue."+action.id()),imageWidth-24),guiLeft+12,guiTop+10));
 addLabel(new GuiLabel(91,"cnpcstealth.lines.columns",guiLeft+12,guiTop+28));
 beginGrid(44,imageHeight-34,360);
 for(int index=0;index<8;index++){final int slot=index;cell((x,y,width)->{
 int textWidth=(width-68)*3/5,soundWidth=width-68-textWidth;DialogueSettings.Entry line=data.get(action,slot);
 addLabel(new GuiLabel(100+slot,Integer.toString(slot+1),guiLeft+x,guiTop+y+6));
 GuiTextFieldNop text=new GuiTextFieldNop(slot,this,guiLeft+x+12,guiTop+y,textWidth,EditorGridLayout.CONTROL_HEIGHT,line.text);text.setMaxLength(256);text.setEditable(editable);addTextField(text);
 GuiTextFieldNop sound=new GuiTextFieldNop(slot+10,this,guiLeft+x+textWidth+18,guiTop+y,soundWidth,EditorGridLayout.CONTROL_HEIGHT,line.sound);sound.setMaxLength(128);sound.setEditable(editable);addTextField(sound);
 addButton(new GuiButtonNop(this, slot+20,guiLeft+x+width-44,guiTop+y,44,EditorGridLayout.CONTROL_HEIGHT,"mco.template.button.select"));getButton(slot+20).setEnabled(editable);
 });}finishGrid();
 addButton(new GuiButtonNop(this, 82,guiLeft+imageWidth-112,guiTop+imageHeight-30,100,20,"cnpcstealth.confirm"));}
 private void capture(){for(int i=0;i<8;i++)if(getTextField(i)!=null&&getTextField(i+10)!=null)data=data.with(action,i,getTextField(i).getValue(),getTextField(i+10).getValue());}
 public void unFocused(GuiTextFieldNop field){capture();}
 public void buttonEvent(GuiButtonNop button){capture();if(button.id==82){close();return;}if(button.id>=20&&button.id<28){selected=button.id-20;setSubGui(new GuiSoundSelection(data.get(action,selected).sound));}}
 public void subGuiClosed(Screen gui){capture();if(gui instanceof GuiSoundSelection){GuiSoundSelection sound=(GuiSoundSelection)gui;if(sound.selectedResource!=null){DialogueSettings.Entry old=data.get(action,selected);String id=sound.selectedResource.toString();data=data.with(action,selected,old.text,id);if(getTextField(selected+10)!=null)getTextField(selected+10).setValue(id);}}init();}
 public void save(){capture();}
}
