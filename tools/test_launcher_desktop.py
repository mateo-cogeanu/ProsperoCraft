#!/usr/bin/env python3
"""Exercise actual launcher desktop commands and native HID packet policy."""
from pathlib import Path
from host_toolchain import java_home, launcher_classpath, executable
import subprocess,tempfile
R=Path(__file__).resolve().parents[1]
J=(java_home()/'bin')
java=r'''
import java.nio.file.*;import java.util.*;
public class DesktopCheck {
 static void ok(boolean b){if(!b)throw new AssertionError();}
 static void set(Object o,String key,Object v)throws Exception{var f=o.getClass().getDeclaredField(key);f.setAccessible(true);f.set(o,v);var c=o.getClass().getDeclaredField("cached");c.setAccessible(true);c.set(o,null);}
 static int click(int page,int kind,int row){return 0x10008000|page<<20|kind<<16|row;}
 public static class Audio {
  static int fail;
  static String calls;
  public static long alcGetCurrentContext(){return fail==1?7:0;}
  public static long alcOpenDevice(CharSequence name){ok(name==null);calls+="o";return fail==2?0:8;}
  public static long alcCreateContext(long d,java.nio.IntBuffer attrs){ok(d==8&&attrs==null);calls+="c";return fail==3?0:9;}
  public static boolean alcMakeContextCurrent(long c){ok(c==0||c==9);calls+=c==0?"u":"b";return fail!=4;}
  public static void alcDestroyContext(long c){ok(c==9);calls+="d";}
  public static boolean alcCloseDevice(long d){ok(d==8);calls+="x";return true;}
 }
 public static void main(String[] args)throws Exception{
  for(String v:List.of("1.21.1","1.21.11","1.21","1.21.10","1.21.2","26.3","26.4.1")){
   ok(ProsperoBindings.warmAudioFor(v,"fabric")==(v.equals("1.21.1")||v.equals("1.21.11")));
   ok(!ProsperoBindings.warmAudioFor(v,"vanilla"));
  }
  for(String calls:List.of("ocbudx","","o","ocx","ocbdx")){
   Audio.calls="";
   ProsperoBindings.warmAudio(Audio.class,x->{});
   ok(Audio.calls.equals(calls));Audio.fail++;
  }
  Audio.fail=0;Audio.calls="";
  Thread.currentThread().interrupt();
  try{ProsperoBindings.warmAudio(Audio.class,x->{});throw new AssertionError();}
  catch(InterruptedException expected){ok(Audio.calls.equals("ocbudx"));}
  for(String v:List.of("26.4","26.4.1")){
   ok(ProsperoVersions.catalog(v,"release",false)&&ProsperoLauncher.supported(v));
   for(String loader:List.of("vanilla","fabric")){
    ok(ProsperoLauncher.launchable(v,loader)&&ProsperoLauncher.experimental(v,loader)==loader.equals("fabric"));
    ok(!ProsperoGraphics.zink(v,loader)&&ProsperoGraphics.vulkan(v,"SDL"));
   }
   ok(!ProsperoLauncher.launchable(v,"neoforge")&&!ProsperoLauncher.launchable(v,"forge"));
  }
  ok(!ProsperoLauncher.supported("26.4.2")&&!ProsperoLauncher.supported("26.4-rc-1"));
  ok(ProsperoLauncher.residentJnaPath("lib/jna-5.19.1-mojang.jar"));
  ok(ProsperoLauncher.residentJnaPath("lib/jna-5.19.1.jar"));
  ok(!ProsperoLauncher.residentJnaPath("lib/jna-platform-5.19.1-mojang.jar"));
  ok(ProsperoLauncher.supported("26.2","fabric"));ok(!ProsperoLauncher.developmentTest("26.2","fabric"));ok(!ProsperoChannel.fabric262Test());ok(!ProsperoLauncher.supported("26.1","fabric"));
  var root=Files.createDirectories(Path.of(args[0])).toRealPath();var lib=new ProsperoLibrary(root);lib.settings().showIntro=false;lib.save();var item=lib.add("Preserved","26.2",1,"fabric");lib.ready(item,true);String saved=Files.readString(root.resolve("library.json"));
  var m=new ProsperoLauncher(new ProsperoAuth(),root,url->{throw new AssertionError("No network");});
  var icons=new ProsperoLauncher(new ProsperoAuth(),root,url->{throw new AssertionError("No network");});
  set(icons,"page",12);set(icons,"detail",item);set(icons,"contentInstalled",true);
  set(icons,"contentKind",ProsperoModrinth.Kind.MOD);
  var locals=new ArrayList<ProsperoModrinth.Local>();
  var hits=new ArrayList<ProsperoModrinth.Hit>();
  for(int n=0;n<34;n++){
   locals.add(new ProsperoModrinth.Local("Item "+n,n+".jar","id"+n,ProsperoModrinth.Kind.MOD));
   hits.add(new ProsperoModrinth.Hit("id"+n,"Item "+n,"",0));
  }
  set(icons,"allInstalled",locals);
  ok(icons.tick(click(12,3,2))[123].equals("GRID"));
  var dense=icons.tick(click(12,3,2));
  ok(dense[123].equals("ICONS")&&dense[93].equals("16")&&dense[47].equals("[I] Item 15"));
  ok(icons.tick(0x800)[84].equals("16"));
  ok(icons.tick(0x400)[84].equals("0"));
  ok(icons.tick(0x200)[84].equals("16"));
  ok(icons.tick(0x100)[84].equals("0"));
  for(int tile=0;tile<16;tile++){
   icons.tick(0x10000000|12<<20|3<<16|(4+tile));
   var info=icons.tick(0x1000);
   ok(info[11].equals("19")&&info[82].equals("Item "+tile)&&info[70].equals(tile+".jar"));
   ok(icons.tick(0x2000)[15].equals(""+(4+tile)));
  }
  ok(icons.tick(click(12,6,0))[11].equals("19"));
  ok(icons.tick(click(19,3,0))[11].equals("12"));
  ok(icons.tick(click(12,3,32))[85].equals("12.jar"));
  icons.tick(0x2000);
  var dialog=icons.tick(click(12,3,35));
  ok(dialog[11].equals("14")&&dialog[85].equals("15.jar"));
  icons.tick(0x2000);
  ok(icons.tick(click(12,3,2))[123].equals("LIST"));
  set(icons,"contentInstalled",false);set(icons,"contentHits",hits);set(icons,"row",4);
  ok(icons.tick(0x800)[84].equals("8"));
  ok(icons.tick(0x400)[84].equals("0"));
  var manyRoot=root.resolve("many");var manyLib=new ProsperoLibrary(manyRoot);manyLib.settings().showIntro=false;manyLib.save();for(int i=0;i<17;i++)manyLib.add("Card"+i,"26.2",1,"vanilla");
  var grid=new ProsperoLauncher(new ProsperoAuth(),manyRoot,url->{throw new AssertionError("No network");});
  for(int first:new int[]{0,8})for(int col=0;col<4;col++){set(grid,"page",0);set(grid,"selected",first+col);set(grid,"top",false);String[] down=grid.tick(0x40);ok(Integer.parseInt(down[9])==first+4+col);ok(Integer.parseInt(down[14])==first);grid.tick(0x40);ok(Integer.parseInt(grid.tick(0)[9])==first+4+col);grid.tick(0x10);ok(Integer.parseInt(grid.tick(0)[9])==first+col);}
  set(grid,"selected",11);grid.tick(0x4000);ok(grid.tick(0)[11].equals("4"));grid.tick(0x2000);ok(grid.tick(0)[11].equals("0")&&grid.tick(0)[9].equals("11")&&grid.tick(0)[14].equals("8"));
  set(grid,"selected",0);grid.tick(0x200);ok(grid.tick(0)[14].equals("8"));grid.tick(0x100);ok(grid.tick(0)[14].equals("0"));grid.tick(click(0,5,1));ok(grid.tick(0)[14].equals("8"));grid.tick(click(0,5,0));ok(grid.tick(0)[14].equals("0"));
  set(grid,"page",10);set(grid,"dropdownKind",7);set(grid,"row",7);set(grid,"listFirst",0);grid.tick(0x40);ok(grid.tick(0)[84].equals("1"));grid.tick(0x40);ok(grid.tick(0)[84].equals("2"));grid.tick(0x10);ok(grid.tick(0)[84].equals("2"));set(grid,"row",2);grid.tick(0x10);ok(grid.tick(0)[84].equals("1"));
  ok(m.tick(0)[35].isEmpty());m.tick(click(0,1,0));ok(m.tick(0)[11].equals("4"));ok(m.tick(0)[69].equals("SUPPORTED"));ok(!m.tick(0)[6].contains("DEV"));
  m.tick(click(0,3,1));ok(m.tick(0)[11].equals("4")); // stale click ignored
  m.tick(click(4,3,1));ok(m.tick(0)[11].equals("5"));m.tick(click(5,3,0));ok(m.tick(0)[11].equals("6"));
  set(m,"keyboard","");m.tick(0x30000000|'A');m.tick(0x30000000|'z');m.tick(0x30000000|' ');ok(m.tick(0)[29].equals("Az "));ok(m.tick(0)[105].equals("PHYSICAL"));
  String unfinished=m.tick(0)[29];for(int n=0;n<4;n++){m.tick(0x20);ok(m.tick(0)[105].equals("CONTROLLER"));ok(m.tick(0)[29].equals(unfinished));m.tick(0x40000001);ok(m.tick(0)[105].equals("PHYSICAL"));ok(m.tick(0)[29].equals(unfinished));}m.tick(0x40000002);ok(m.tick(0)[105].equals("CONTROLLER"));m.tick(0x40000001);m.tick(0x50000020);ok(m.tick(0)[105].equals("PHYSICAL"));m.tick(0x20000002);ok(m.tick(0)[29].equals("Az"));
  m.tick(0x2000);ok(m.tick(0)[11].equals("5"));ok(Files.readString(root.resolve("library.json")).equals(saved));
  m.tick(0x2000);ok(m.tick(0)[11].equals("4")&&m.tick(0)[16].equals("Preserved")&&m.tick(0)[15].equals("1"));m.tick(0x4000);ok(m.tick(0)[11].equals("5"));m.tick(click(5,4,3));ok(m.tick(0)[11].equals("4")&&m.tick(0)[16].equals("Preserved"));m.tick(0x4000);ok(m.tick(0)[11].equals("5"));
  m.tick(click(5,0,1));ok(m.tick(0)[11].equals("2"));m.tick(click(2,3,7));ok(m.tick(0)[11].equals("10"));m.tick(click(10,3,2));ok(m.tick(0)[11].equals("2"));ok(m.tick(0)[104].equals("2"));
  String beforeTheme=Files.readString(root.resolve("library.json"));m.tick(click(2,3,7));for(int preview=0;preview<6;preview++){m.tick(click(10,3,preview)&~0x8000);ok(m.tick(0)[104].equals(""+preview));ok(new ProsperoLibrary(root).settings().theme==2);ok(Files.readString(root.resolve("library.json")).equals(beforeTheme));}m.tick(click(10,3,31)&~0x8000);ok(m.tick(0)[104].equals("5"));m.tick(0x2000);ok(m.tick(0)[104].equals("2")&&Files.readString(root.resolve("library.json")).equals(beforeTheme));
  ok(m.tick(0)[1].equals("OFF"));m.tick(click(2,0,3));ok(m.tick(0)[11].equals("2"));
  m.tick(click(2,3,4));ok(m.tick(0)[1].equals("ON")&&new ProsperoLibrary(root).settings().serverBeta);
  // Visible order with hosting: Instances, Servers, Settings, Accounts.
  m.tick(0x800);ok(m.tick(0)[11].equals("3"));
  m.tick(0x400);ok(m.tick(0)[11].equals("2"));
  m.tick(0x400);ok(m.tick(0)[11].equals("16"));
  m.tick(0x400);ok(m.tick(0)[11].equals("0"));
  m.tick(0x800);ok(m.tick(0)[11].equals("16"));
  m.tick(0x800);ok(m.tick(0)[11].equals("2"));
  m.tick(click(2,0,3));ok(m.tick(0)[82].equals("26.3")&&m.tick(0)[85].equals("New world"));
  m.tick(click(16,3,80));ok(m.tick(0)[93].equals("11")&&Integer.parseInt(m.tick(0)[83])>=3);
  m.tick(0x40);m.tick(0x2000);ok(m.tick(0)[82].equals("26.3"));
  Path savedWorld=root.resolve("servers/26.2/world");Files.createDirectories(savedWorld);Files.createFile(savedWorld.resolve("level.dat"));
  m.tick(0x2000);m.tick(click(0,0,3));
  String[] servers=m.tick(0);
  int legacy=-1;for(int i=0;i<5;i++)if(servers[33+2*i].equals("Vanilla 26.2"))legacy=i;
  ok(legacy>=0);
  m.tick(click(16,3,legacy));ok(m.tick(0)[11].equals("16")&&m.tick(0)[82].equals("26.2")&&m.tick(0)[85].equals("Existing world"));
  m.tick(click(16,3,81));ok(m.tick(0)[83].equals("EULA"));m.tick(click(16,0,2));ok(m.tick(0)[11].equals("16"));
  m.tick(0x2000);ok(m.tick(0)[83].equals("SELECT"));m.tick(click(16,0,2));ok(m.tick(0)[11].equals("3"));
  m.tick(click(3,0,1));m.tick(click(2,3,4));ok(m.tick(0)[1].equals("OFF")&&!new ProsperoLibrary(root).settings().serverBeta);
  m.tick(0x800);ok(m.tick(0)[11].equals("3"));m.tick(0x400);ok(m.tick(0)[11].equals("2"));
  for(int step=0;step<10;step++)m.tick(0x50000040); // wheel input uses the same row scroll path
  ok(m.tick(0)[15].equals("10")&&m.tick(0)[84].equals("5"));
  m.tick(0x10);ok(m.tick(0)[15].equals("9")&&m.tick(0)[84].equals("5"));
  m.tick(0x1000);ok(m.tick(0)[79].equals("ON"));m.tick(0x4000);ok(m.tick(0)[79].equals("OFF")&&!new ProsperoLibrary(root).settings().vibration);
  m.tick(0x10);m.tick(0x8000);ok(m.tick(0)[11].equals("2"));m.tick(0x4000);ok(m.tick(0)[11].equals("10"));
  m.tick(0x2000);ok(m.tick(0)[15].equals("8")&&m.tick(0)[84].equals("5"));
  set(grid,"page",1);set(grid,"row",3);set(grid,"top",false);grid.tick(0x4000);ok(grid.tick(0)[93].equals("1")&&grid.tick(0)[83].equals("32"));int initialIcon=Integer.parseInt(grid.tick(0)[15]);grid.tick(0x40);ok(Integer.parseInt(grid.tick(0)[15])==initialIcon+8&&grid.tick(0)[84].equals("0"));grid.tick(click(10,3,31));ok(grid.tick(0)[24].equals("31")&&grid.tick(0)[11].equals("1"));
  set(m,"page",9);set(m,"row",0);set(m,"detail",item);m.tick(click(9,0,1));ok(m.tick(0)[11].equals("9"));m.tick(click(9,3,0));ok(m.tick(0)[11].equals("5")); // modal blocks tabs, explicit No
  set(m,"page",6);set(m,"keyboard","");m.tick(0x30000000|'x');m.tick(click(6,4,4)&~0x8000);ok(m.tick(0)[11].equals("6"));m.tick(0x20000001);ok(m.tick(0)[11].equals("5"));ok(m.tick(0)[16].equals("x"));
  set(m,"page",6);set(m,"keyboardReturn",12);set(m,"keyboard","query");m.tick(0x30000000|'x');ok(m.tick(0)[106].equals("Search content"));m.tick(0x20);ok(m.tick(0)[29].equals("queryx"));m.tick(0x2000);ok(m.tick(0)[11].equals("12"));
  set(m,"page",6);set(m,"keyboardReturn",1);set(m,"keyboard","x".repeat(40));m.tick(0x30000000|'A');ok(m.tick(0)[29].length()==40);m.tick(0x20000002);ok(m.tick(0)[29].length()==39);m.tick(0x20000001);ok(m.tick(0)[11].equals("1"));
  set(m,"page",6);set(m,"keyboardReturn",5);set(m,"keyboard","Saved by Done");set(m,"physicalEditing",false);set(m,"key",0);
  for(int n=0;n<4;n++)m.tick(0x40);ok(m.tick(0)[31].equals("40"));for(int n=0;n<4;n++)m.tick(0x20);ok(m.tick(0)[31].equals("44"));m.tick(0x4000);ok(m.tick(0)[11].equals("5")&&m.tick(0)[16].equals("Saved by Done"));
  set(m,"page",6);set(m,"keyboardReturn",5);set(m,"originalText","Saved by Done");set(m,"keyboard","Discard");set(m,"key",43);m.tick(0x4000);ok(m.tick(0)[11].equals("5")&&m.tick(0)[29].equals("Saved by Done"));
  set(m,"page",6);set(m,"keyboard","Ab");set(m,"key",40);m.tick(0x4000);ok(m.tick(0)[29].equals("A"));set(m,"key",41);m.tick(0x4000);ok(m.tick(0)[29].equals("A "));set(m,"key",42);String previous=m.tick(0)[66];m.tick(0x4000);ok(!m.tick(0)[66].equals(previous));
  set(m,"key",44);set(m,"keyboard","x".repeat(40));m.tick(0x4000);ok(m.tick(0)[11].equals("5"));
  var visited=new java.util.HashSet<Integer>();var queue=new java.util.ArrayDeque<Integer>();queue.add(0);while(!queue.isEmpty()){int at=queue.remove();if(!visited.add(at))continue;for(int direction:new int[]{-1,1,-10,10}){int next=ProsperoLauncher.keyboardMove(at,direction);ok(next>=0&&next<45);queue.add(next);}}ok(visited.size()==45);
  System.out.println("PASS all45launcher keyboard targets reachable;action-row Done/Cancel/Backspace/Space/Case and full-length commit; supported Fabric26.2; real model pointer/tab/dropdown/modal/stale click; typing/backspace/commit/cancel; library preservation");
 }
}
'''
cpp=r'''
#include "desktop_input.hpp"
#include "page_motion.hpp"
#include "cursor_shape.hpp"
#include <cmath>
#include <cassert>
#include <vector>
#include <cstring>
using namespace prospero_menu;
static std::vector<prospero_keyboard_packet> kp;static std::vector<prospero_mouse_packet> mp;static int closes=0;
extern "C" int prospero_hid_open(int mouse,int i){return i==0?mouse+10:-1;}
extern "C" void prospero_hid_close(int,int){closes++;}
extern "C" int prospero_hid_read(int mouse,int,void* out,int){if(mouse){int n=mp.size();if(n)memcpy(out,mp.data(),n*sizeof(prospero_mouse_packet));mp.clear();return n;}int n=kp.size();if(n)memcpy(out,kp.data(),n*sizeof(prospero_keyboard_packet));kp.clear();return n;}
int main(){
 Glide glide;glide.to(1,100);assert(glide.value(100)==0&&glide.moving(150));float mid=glide.value(190);assert(mid>0&&mid<1);glide.to(2,190);assert(glide.value(190)==mid);assert(glide.value(370)==2&&!glide.moving(370));glide.to(9,400,true);assert(glide.value(400)==9&&!glide.moving(400));
 for(int slot=0;slot<8;slot++){auto a=opening_card_rect(slot,0),b=opening_card_rect(slot,1),m=opening_card_rect(slot,0.5f);assert(a.x==70+slot%4*450&&a.y==342+slot/4*272&&a.w==420&&a.h==242);assert(b.x==0&&b.y==155&&b.w==1920&&b.h==850);assert(m.w>a.w&&m.w<b.w&&m.h>a.h&&m.h<b.h);}
 for(int count:{0,3,6,20}){auto menu=selection_menu(count,8,100,120);assert(menu.w==600&&menu.visible==std::min(count,8)&&menu.h==48+64*menu.visible);assert(selection_menu_hit(menu,0,0,0,count)==-1);if(count){assert(selection_menu_hit(menu,int(menu.x+24),int(menu.first_y()+10),0,count)==0);assert(selection_menu_hit(menu,int(menu.x+24),int(menu.first_y()+10),1,count)==(count>1?1:-1));}}
 assert(card_library_alpha(0)==1&&card_library_alpha(1)==0&&card_detail_alpha(0)==0&&card_detail_alpha(1)==1&&card_library_alpha(0.5f)<0.03f&&card_detail_alpha(0.5f)>0.85f);
 auto icons=icon_grid(32);assert(icons.w==1072&&icons.h==560);for(int i=0;i<32;i++)assert(icon_grid_hit(icons,int(icons.x)+24+(i%8)*128+64,int(icons.y)+24+(i/8)*128+64,32)==i);assert(icon_grid_hit(icons,0,0,32)==-1);
 PageTurn turn;turn.start(1,100,false);assert(turn.progress(100)==0&&turn.progress(240)>0&&turn.progress(240)<1&&turn.progress(380)==1);turn.start(-1,400,true);assert(turn.direction==-1&&!turn.moving(400));

 CursorShape shape;assert(shape.count>90&&shape.count<128);for(int i=0;i<shape.count;i++){int a=(i+shape.count-1)%shape.count,b=(i+1)%shape.count;float ax=shape.xy[i*2]-shape.xy[a*2],ay=shape.xy[i*2+1]-shape.xy[a*2+1],bx=shape.xy[b*2]-shape.xy[i*2],by=shape.xy[b*2+1]-shape.xy[i*2+1];float lengths=std::sqrt((ax*ax+ay*ay)*(bx*bx+by*by));assert(lengths>0&&(ax*bx+ay*by)/lengths>0.8f);}
 assert(desktop_hit(3,1200,480,0,0,0,false,false,false,true).target==1);
 assert(desktop_hit(3,1200,580,0,0,0,false,false,false,true).target==2);
 assert(desktop_hit(3,1200,480,0,0).kind==-1);
 assert(desktop_hit(0,70,342,0,2).target==0);assert(desktop_hit(0,69,342,0,2).kind==-1);assert(desktop_hit(0,520,342,0,2).target==1);assert(desktop_hit(0,491,342,0,2).kind==-1);
 assert(desktop_hit(5,110,805,0,0).kind==-1);assert(desktop_hit(5,800,760,0,0).target==8);assert(desktop_hit(5,1400,760,0,0).target==8);assert(desktop_hit(5,800,850,0,0).target==5);assert(desktop_hit(5,1400,850,0,0).target==6);assert(desktop_hit(6,900,70,0,0).kind==-1);assert(desktop_hit(10,300,285,8,20).target==8);assert(desktop_hit(5,1350,650,0,0).target==7);assert(content_hit(1600,370,1,true,false,true,false).target==20);
 for(int i=0;i<12;i++){
  int x=70+i%4*440+280,y=352+i/4*184+128;
  assert(desktop_hit(12,x,y,0,12,0,false,true,false,false,false,0,true,true,false,true,true).target==20+i);
  assert(desktop_hit(12,x,y,0,12,0,false,false,false,false,false,0,true,true,false,true,false).target==4+i);
 }
 for(int i=0;i<16;++i){
  int x=80+i%8*220,y=352+i/8*276;
  assert(content_hit(x,y+100,16,true,false,true,false,true).target==4+i);
  assert(content_hit(x,y+230,16,true,false,true,false,true).target==20+i);
 }
 assert(content_hit(1600,290,0,false,true,false,true).target==16);
 assert(content_hit(1240,290,0,false,true,false,true).target==3);
 for(bool local:{true,false}){
  assert(content_hit(730,200,16,local,false,true,false,local).target==40);
  assert(content_hit(1040,200,16,local,false,true,false,local).target==41);
  assert(content_hit(1620,931,16,local,false,true,false,local).kind==6);
 }
 assert(desktop_hit(19,520,750,0,0).target==0);
 assert(desktop_hit(19,1260,750,0,0).target==1);
 assert(desktop_hit(19,1100,70,0,0).kind==-1);
 assert(desktop_hit(5,800,550,0,0,0,false,false,false,false,false,0,true,true,true).target==3);
 assert(desktop_hit(5,800,550,0,0).target==2);
 assert(desktop_hit(2,1000,70,0,10,0,false,false,false,false,true).target==3);assert(desktop_hit(2,1400,70,0,10,0,false,false,false,false,true).target==1);
 assert(desktop_hit(2,1700,70,0,10,0,false,false,false,false,true).target==2);
 assert(desktop_hit(2,1700,70,0,10).target==2);
 static_assert(settings_x*2+settings_width==1920);
 assert(desktop_hit(2,settings_x,settings_top+5*settings_pitch,5,11,0,false,false,false,false,false,5*settings_pitch).target==10);
 assert(desktop_hit(18,136,807,0,0).target==0);
 assert(desktop_hit(18,958,807,0,0).target==1);
 assert(desktop_hit(18,950,807,0,0).kind==-1);
 static_assert(settings_height+settings_top<=server_bottom);
 static_assert(server_action_y+server_action_height<server_bottom);
 assert(desktop_hit(2,settings_x-1,settings_top,0,10).kind==-1);
 assert(desktop_hit(2,settings_x,settings_top,0,10).kind==3);
 assert(desktop_hit(2,settings_x+settings_width-1,settings_top,0,10).kind==3);
 assert(desktop_hit(2,settings_x,settings_top+settings_row_height,0,10).kind==-1);
 assert(desktop_hit(2,settings_x,settings_top,4,10,0,false,false,false,false,false,4*settings_pitch).target==4);
 assert(desktop_hit(2,settings_x,settings_top+6*settings_pitch,4,10,0,false,false,false,false,false,4*settings_pitch).kind==-1);
 assert(desktop_hit(16,server_list_x,server_item_y,4,9).target==4);
 assert(desktop_hit(16,server_list_x,server_item_y+server_item_pitch,4,5).kind==-1);
 assert(desktop_hit(16,server_list_x,server_item_y+server_item_height,4,9).kind==-1);
 assert(desktop_hit(16,server_create_x,server_create_y,0,0).target==server_new);
 assert(desktop_hit(16,server_settings_x,server_action_y,0,0).target==server_settings);
 assert(desktop_hit(16,server_create_x,server_create_y,0,0,0,false,false,false,false,true,0,false,true).kind==-1);
 assert(desktop_hit(server_settings_page,server_settings_panel_x(0)+server_settings_inset,server_settings_row_y,0,0).target==0);
 assert(desktop_hit(server_settings_page,server_settings_panel_x(1)+server_settings_inset,server_settings_row_y+4*server_settings_pitch,0,0).target==9);
 assert(desktop_hit(server_settings_page,server_settings_panel_x(1),server_settings_row_y,0,0).kind==-1);
 assert(desktop_hit(server_settings_page,server_settings_panel_x(0)+server_settings_inset,server_settings_row_y+server_settings_row_height,0,0).kind==-1);
 assert(desktop_hit(server_settings_page,1000,70,0,0,0,false,false,false,false,true).kind==-1);
 assert(desktop_hit(16,server_control_x,server_action_y,0,0).target==server_start);
 assert(desktop_hit(16,server_control_x+server_control_width-1,server_action_y+server_action_height-1,0,0).target==server_start);
 assert(desktop_hit(16,server_control_x,server_action_y+server_action_height,0,0).kind==-1);
 assert(desktop_hit(2,settings_x+settings_width-1,settings_top+5*settings_pitch+settings_row_height-1,4,10,0,false,false,false,false,false,4*settings_pitch).target==9);
 assert(desktop_hit(16,server_x,server_item_y,0,1).kind==-1);
 assert(desktop_hit(16,server_list_x,server_item_y,0,1,0,false,false,false,false,true,0,false,true).kind==-1);
 assert(desktop_hit(16,server_control_x,server_action_y,0,0,0,false,false,false,false,true,0,false,false).kind==-1);
for(int slot=0;slot<4;slot++){assert(tab_slot(slot_tab(slot,true),true)==slot);assert(desktop_hit(0,server_tab_x[slot]+5,60,0,0,0,false,false,false,false,true).target==slot_tab(slot,true));}
assert(slot_tab(1,true)==3&&slot_tab(2,true)==1&&slot_tab(3,true)==2&&slot_tab(1,false)==1&&tab_slot(2,false)==2);
 assert(desktop_char(4,false,false)=='a'&&desktop_char(4,true,false)=='A'&&desktop_char(4,true,true)=='a');
 DesktopInput d;std::vector<unsigned> events,modes;int clicks=0;auto emit=[&](unsigned x){if((x>>28)==4)modes.push_back(x);else events.push_back(x);};auto point=[&](int x,int y,bool c){assert(x>=0&&x<1920&&y>=0&&y<1080);clicks+=c;};
 prospero_keyboard_packet k{};k.connected=1;k.keys[0]=40;kp={k};d.poll(1,emit,point);assert(events.empty()); // held on entry
 k.keys[0]=0;kp={k};d.poll(2,emit,point);k.keys[0]=4;kp={k};d.poll(3,emit,point);assert(events.back()==(0x30000000|'a'));size_t n=events.size();d.poll(500,emit,point);assert(events.size()==n); // no stale repeat
 kp={k};d.poll(501,emit,point);assert(events.size()==n+1);k.intercepted=1;kp={k};d.poll(502,emit,point);k.intercepted=0;kp={k};d.poll(503,emit,point);assert(events.size()==n+1); // rearm after intercept
 prospero_mouse_packet m{};m.connected=1;m.buttons=1;mp={m};d.poll(504,emit,point);assert(clicks==0);m.buttons=0;mp={m};d.poll(505,emit,point);m.buttons=1;m.x=50000;m.y=-50000;mp={m};d.poll(506,emit,point);assert(clicks==1&&d.x==1919&&d.y==0&&d.cursor);mp={m};d.poll(507,emit,point);assert(clicks==1);size_t mode_count=modes.size();m.buttons=1;m.x=1;m.y=0;mp={m};d.poll(508,emit,point);assert(modes.size()==mode_count); // motion never steals the edit mode
 k.connected=0;kp={k};d.poll(509,emit,point);assert(modes.back()==0x40000002u); // last keyboard disconnect
 d.close();assert(closes==2&&!d.cursor);
}
'''
with tempfile.TemporaryDirectory() as td:
 w=Path(td);(w/'DesktopCheck.java').write_text(java);cp=launcher_classpath();out=w/'classes';out.mkdir()
 subprocess.run([str(J/'javac'),'--release','25','-cp',cp,'-d',str(out),*[str(p)for p in (R/'client/launcher/java').glob('*.java')],str(w/'DesktopCheck.java')],check=True)
 (out/'prosperocraft-channel.txt').write_text('temp_gametest\n')
 (out/'prosperocraft-build.properties').write_text('app_version=01.000.306\ntitle_id=PPSA99874\n')
 subprocess.run([str(J/'java'),'-cp',str(out)+':'+cp,'DesktopCheck',str(w/'data')],check=True)
 (w/'test.cpp').write_text(cpp)
 subprocess.run([executable('clang++', env='CXX'),'-std=c++20','-fsanitize=address,undefined','-I'+str(R/'client/launcher'),str(w/'test.cpp'),'-o',str(w/'test')],check=True)
 subprocess.run([str(w/'test')],check=True)

print('PASS native HID packet read/held-on-entry/repeat/intercept/clamp/single-click/close and layout hit boundaries under ASan/UBSan')
