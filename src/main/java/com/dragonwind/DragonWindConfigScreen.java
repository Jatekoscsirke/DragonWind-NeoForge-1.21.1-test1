package com.dragonwind;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.fml.ModContainer;





public class DragonWindConfigScreen extends Screen {
 private final Screen parent;
 private int page=0, offset=0;
 private static final String[] TABS={"Volume", "Braking", "Stereo", "Effects", "Debug"};
 private int y;
 public DragonWindConfigScreen(Screen parent) { super(Component.literal("Dragon Wind Settings")); this.parent=parent; }
 public static void register(ModContainer container) {
  container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new DragonWindConfigScreen(parent));
 }
 @Override protected void init() {
  int w=Math.min(width-20, 320), x=(width-w)/2;
  for(int i=0;i<TABS.length;i++){ final int n=i; addRenderableWidget(Button.builder(Component.literal(TABS[i]), b->{page=n;offset=0;rebuildWidgets();}).bounds(x+i*w/5,30,w/5-2,20).build()); }
  y=56;
  int capacity=Math.max(1,(height-100)/24);
  int count=switch(page){case 0->14;case 1->3;case 2->2;case 3->8;default->3;};
  offset=Math.min(offset,Math.max(0,count-capacity));
  int index=0;
  if(page==0) {
   if(index>=offset && index<offset+capacity) slider("Master volume",DragonWindConfig.MASTER_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Gentle wind",DragonWindConfig.GENTLE_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Cruise wind",DragonWindConfig.CRUISE_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("High-speed wind",DragonWindConfig.HIGH_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Extreme wind",DragonWindConfig.EXTREME_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Dive wind",DragonWindConfig.DIVE_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Gusts",DragonWindConfig.GUST_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Acceleration",DragonWindConfig.WHOOSH_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Dive recovery",DragonWindConfig.PULLOUT_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Ground landing",DragonWindConfig.GROUND_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Water landing",DragonWindConfig.WATER_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Ground crash",DragonWindConfig.GROUND_CRASH_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Water crash",DragonWindConfig.WATER_CRASH_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Dodge wind",DragonWindConfig.DODGE_VOLUME,1.0,x,w); index++;
  }
  if(page==1) {
   if(index>=offset && index<offset+capacity) slider("Gentle braking",DragonWindConfig.GENTLE_BRAKE_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Medium braking",DragonWindConfig.MEDIUM_BRAKE_VOLUME,1.0,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Heavy braking",DragonWindConfig.HEAVY_BRAKE_VOLUME,1.0,x,w); index++;
  }
  if(page==2) {
   if(index>=offset && index<offset+capacity) toggle("Directional audio",DragonWindConfig.STEREO,x,w); index++;
   if(index>=offset && index<offset+capacity) slider("Stereo strength",DragonWindConfig.STRENGTH,4.0,x,w); index++;
  }
  if(page==3) {
   if(index>=offset && index<offset+capacity) toggle("Continuous wind",DragonWindConfig.CONTINUOUS,x,w); index++;
   if(index>=offset && index<offset+capacity) toggle("Gusts",DragonWindConfig.GUST,x,w); index++;
   if(index>=offset && index<offset+capacity) toggle("Acceleration",DragonWindConfig.WHOOSH,x,w); index++;
   if(index>=offset && index<offset+capacity) toggle("Braking",DragonWindConfig.BRAKE,x,w); index++;
   if(index>=offset && index<offset+capacity) toggle("Dive recovery",DragonWindConfig.PULLOUT,x,w); index++;
   if(index>=offset && index<offset+capacity) toggle("Landing",DragonWindConfig.LANDING,x,w); index++;
   if(index>=offset && index<offset+capacity) toggle("Crash sounds",DragonWindConfig.CRASH,x,w); index++;
   if(index>=offset && index<offset+capacity) toggle("Dodge wind",DragonWindConfig.DODGE,x,w); index++;
  }
  if(page==4) {
   if(index>=offset && index<offset+capacity) toggle("Flight debug HUD",DragonWindConfig.FLIGHT_HUD,x,w); index++;
   if(index>=offset && index<offset+capacity) toggle("Stereo debug HUD",DragonWindConfig.STEREO_HUD,x,w); index++;
   if(index>=offset && index<offset+capacity) toggle("Diagnostic logging",DragonWindConfig.LOGGING,x,w); index++;
  }
  addRenderableWidget(Button.builder(Component.literal("Up"), b->{offset=Math.max(0,offset-capacity);rebuildWidgets();}).bounds(x,height-44,48,20).build()).active=offset>0;
  addRenderableWidget(Button.builder(Component.literal("Down"), b->{offset+=capacity;rebuildWidgets();}).bounds(x+50,height-44,48,20).build()).active=offset+capacity<count;
  addRenderableWidget(Button.builder(Component.literal("Reset defaults"), b->{resetDefaults();rebuildWidgets();}).bounds(x+100,height-44,w-100,20).build());
  addRenderableWidget(Button.builder(Component.literal("Done"), b->onClose()).bounds(x,height-22,w,20).build());
 }
 private void toggle(String label, ModConfigSpec.BooleanValue v,int x,int w){
  addRenderableWidget(Button.builder(Component.literal(label+": "+(v.get()?"ON":"OFF")), b->{v.set(!v.get());b.setMessage(Component.literal(label+": "+(v.get()?"ON":"OFF")));DragonWindConfig.SPEC.save();}).bounds(x,y,w,20).build());y+=24;
 }
 private void slider(String label, ModConfigSpec.DoubleValue v,double max,int x,int w){
  addRenderableWidget(new AbstractSliderButton(x,y,w,20,Component.empty(),v.get()/max){
   {updateMessage();}
   @Override protected void updateMessage(){setMessage(Component.literal(label+": "+(max==1.0?Math.round(value*100)+"%":String.format(java.util.Locale.ROOT,"%.1fx",value*max))));}
   @Override protected void applyValue(){double step=max==1.0?100:10;v.set(Math.round(value*max*step)/step);DragonWindConfig.SPEC.save();}
  });y+=24;
 }
 private void resetDefaults(){
  DragonWindConfig.DODGE_VOLUME.set(0.75);
  DragonWindConfig.DODGE.set(true);
  DragonWindConfig.MASTER_VOLUME.set(0.85);
  DragonWindConfig.GENTLE_VOLUME.set(0.3);
  DragonWindConfig.CRUISE_VOLUME.set(0.75);
  DragonWindConfig.HIGH_VOLUME.set(0.85);
  DragonWindConfig.EXTREME_VOLUME.set(0.2);
  DragonWindConfig.DIVE_VOLUME.set(1.0);
  DragonWindConfig.GUST_VOLUME.set(0.65);
  DragonWindConfig.WHOOSH_VOLUME.set(1.0);
  DragonWindConfig.GENTLE_BRAKE_VOLUME.set(0.4);
  DragonWindConfig.MEDIUM_BRAKE_VOLUME.set(0.48);
  DragonWindConfig.HEAVY_BRAKE_VOLUME.set(0.55);
  DragonWindConfig.PULLOUT_VOLUME.set(0.5);
  DragonWindConfig.GROUND_VOLUME.set(0.85);
  DragonWindConfig.WATER_VOLUME.set(0.9);
  DragonWindConfig.GROUND_CRASH_VOLUME.set(1.0);
  DragonWindConfig.WATER_CRASH_VOLUME.set(1.0);
  DragonWindConfig.STEREO.set(true);
  DragonWindConfig.CONTINUOUS.set(true);
  DragonWindConfig.GUST.set(true);
  DragonWindConfig.WHOOSH.set(true);
  DragonWindConfig.BRAKE.set(true);
  DragonWindConfig.PULLOUT.set(true);
  DragonWindConfig.LANDING.set(true);
  DragonWindConfig.CRASH.set(true);
  DragonWindConfig.FLIGHT_HUD.set(false);
  DragonWindConfig.STEREO_HUD.set(false);
  DragonWindConfig.LOGGING.set(false);
  DragonWindConfig.STRENGTH.set(2.2);DragonWindConfig.SPEC.save();
 }
 @Override public void onClose(){DragonWindConfig.SPEC.save();minecraft.setScreen(parent);}
 @Override public void render(GuiGraphics gui,int mx,int my,float delta){renderBackground(gui,mx,my,delta);super.render(gui,mx,my,delta);gui.drawCenteredString(font,title,width/2,12,0xffffff);}
}
