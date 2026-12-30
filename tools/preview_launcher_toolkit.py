#!/usr/bin/env python3
"""Exercise actual Vulkan draw + native mailbox/VideoOut fixtures on lavapipe.

Run preview_launcher.py first to generate the shared controller/JNI fixture.
The VideoOut functions are host doubles; the kit, driver, shaders, queue,
render pass, uploads, synchronization and readback are real Vulkan.
"""
import argparse, os, subprocess
from pathlib import Path
from build_launcher_toolkit import ROOT, KIT, LLVM, build

p=argparse.ArgumentParser(description=__doc__)
p.add_argument('--runtime-workspace',required=True,type=Path)
p.add_argument('--motion',action='store_true')
a=p.parse_args()
work=ROOT/'build/launcher-toolkit-preview';work.mkdir(parents=True,exist_ok=True)
objects=build(work)
runtime=a.runtime_workspace.resolve()
# The host is ARM64. Only the VideoOut fixture's x86 streaming copy is
# replaced with memcpy; the target continues to compile the original SSE path.
cpu=(runtime/'native/renderer/demo_renderer.cpp').read_text().replace('#include <emmintrin.h>','')
start=cpu.index('    auto *out = static_cast<__m128i *>')
end=cpu.index('    _mm_sfence();',start)+len('    _mm_sfence();')
cpu=cpu[:start]+'    std::memcpy(destination,source,frame_bytes);'+cpu[end:]
(work/'videoout_host.cpp').write_text(cpu)
source=(ROOT/'build/launcher-preview/preview.cpp').read_text()
source=source.replace(str(runtime/'native/renderer/demo_renderer.cpp'),str(work/'videoout_host.cpp'))
source=source.replace('#include "'+str(ROOT/'client/launcher/native_menu.hpp')+'"', '#define PROSPERO_TOOLKIT 1\n#define PROSPERO_TOOLKIT_FONT_DIR "'+str(KIT/'assets/fonts')+'"\n#include "'+str(ROOT/'client/launcher/native_menu.hpp')+'"\nnamespace prospero_menu {void initialize_toolkit_graphics(){}}')
source=source.replace('output=std::string(argv[1])+"/"+scene+".ppm";prospero_menu::focus={};', 'output=std::string(argv[1])+"/"+scene+".ppm";prospero_menu::focus={};for(int settle=0;settle<60;settle++){prospero_ui::surface->list.clear();prospero_ui::Canvas canvas;prospero_menu::compose(canvas);}')
source=source.replace('snprintf(prospero_menu::fields[at+3].data(),512,"READY");', 'snprintf(prospero_menu::fields[at+3].data(),512,"%s",i==4?"COMING SOON":i==3?"DEV TEST":"");')
source=source.replace('snprintf(prospero_menu::fields[13].data(),512,"6");', 'snprintf(prospero_menu::fields[13].data(),512,"6");snprintf(prospero_menu::fields[30].data(),512,"OFF");snprintf(prospero_menu::fields[73].data(),512,"TEMP GAMETEST");')
source=source.replace('int main', 'static void settle_preview(){for(int i=0;i<90;i++){prospero_ui::dt=1.0f/30;prospero_ui::surface->list.clear();prospero_ui::Canvas c;prospero_menu::compose(c);}}\nint main',1)
source=source.replace('prospero_menu::focus={};assert(ps5::demo::run_ui_until', 'prospero_menu::focus={};settle_preview();assert(ps5::demo::run_ui_until')
source=source.replace('int main(int argc,char**argv){assert(argc==2);','int main(int argc,char**argv){assert(argc==2);assert(prospero_ui::open(PROSPERO_TOOLKIT_FONT_DIR));')
if a.motion:
    motion=r'''
  auto set_field=[](int at,const char* value){snprintf(prospero_menu::fields[at].data(),512,"%s",value);};
  set_field(16,"Vanilla 26.3");set_field(17,"26.3");set_field(65,"26.3 native SDL gameplay");set_field(7,"L1 / R1  Top bar     D-PAD  Navigate     X  Select     CIRCLE  Library");
  set_field(13,"6");set_field(14,"0");set_field(69,"SUPPORTED");set_field(6,"PLAY DEMO");set_field(30,"OFF");set_field(73,"DEMO BRANCH");set_field(28,"CONTENT");set_field(15,"0");
  // Force a real entrance, then replay native focus/page/background changes.
  prospero_ui::effects->page=-1;
  for(int frame=0;frame<180;frame++){
   set_field(11,frame<60?"0":frame<100?"4":frame<140?"2":frame<160?"9":"0");
   set_field(75,frame<100?"2":frame<120?"5":"6");set_field(76,frame<100?"Aurora":frame<120?"Waves":"Bokeh");
   char index[8];snprintf(index,sizeof(index),"%d",frame<60?frame/20:0);set_field(9,index);
   set_field(64,frame>=60&&frame<100?"BUSY":"IDLE");char progress[16];snprintf(progress,sizeof(progress),"%d",std::clamp((frame-60)*25,0,1000));set_field(20,progress);set_field(2,frame>=60&&frame<100?"Downloading verified publisher files...":"");
   prospero_ui::dt=1.0f/24;prospero_ui::surface->list.clear();prospero_ui::Canvas canvas;prospero_menu::compose(canvas);assert(prospero_ui::surface->render());
   auto* px=static_cast<const unsigned char*>(prospero_ui::surface->pixels);char name[64];snprintf(name,sizeof(name),"/motion-%03d.ppm",frame);
   std::ofstream f(std::string(argv[1])+name,std::ios::binary);f<<"P6\n1920 1080\n255\n";
   for(int pixel=0;pixel<1920*1080;pixel++)f.write(reinterpret_cast<const char*>(px+pixel*4),3);
  }
  set_field(11,"5");set_field(15,"2");settle_preview();
  set_field(15,"7");prospero_ui::surface->list.clear();{prospero_ui::Canvas c;prospero_menu::compose(c);}
  assert(prospero_menu::focus.x>760&&prospero_menu::focus.x<1320);
  settle_preview();assert(std::abs(prospero_menu::focus.x-1320)<1);
  prospero_menu::pressed_at=prospero_menu::now_ms();prospero_ui::surface->list.clear();{prospero_ui::Canvas c;prospero_menu::compose(c);}
  assert((*prospero_ui::buttons)[5].press.value>0);assert(prospero_ui::surface->render());
  settle_preview();assert((*prospero_ui::buttons)[5].press.value<0.001f);
  set_field(30,"ON");set_field(15,"2");prospero_ui::surface->list.clear();{prospero_ui::Canvas c;prospero_menu::compose(c);}
  assert(prospero_menu::focus.x==760&&(*prospero_ui::buttons)[2].focus.value==1&&(*prospero_ui::buttons)[5].press.value==0);
  puts("PASS instance 2x2 focus travels and settles, action press animates and settles, Reduced Motion snaps immediately");
  set_field(11,"0");set_field(9,"0");set_field(30,"ON");set_field(75,"2");settle_preview();
  assert(prospero_ui::surface->render());std::vector<unsigned char> frozen(1920*1080*4);memcpy(frozen.data(),prospero_ui::surface->pixels,frozen.size());
  for(int frame=0;frame<4;frame++){prospero_ui::surface->list.clear();prospero_ui::Canvas canvas;prospero_menu::compose(canvas);assert(prospero_ui::surface->render());assert(memcmp(frozen.data(),prospero_ui::surface->pixels,frozen.size())==0);}
  puts("PASS actual rendered Reduced Motion frames remain pixel-identical; native180frame motion tour captured through Vulkan");
  set_field(30,"OFF");
  const char* backgrounds[]={"Gradient","Aurora","Grid","Stars","Waves","Bokeh","Phosphor","Paper","Dots","Vista"};
  for(int mode=1;mode<=10;mode++){
   char value[8];snprintf(value,sizeof(value),"%d",mode);set_field(75,value);set_field(76,backgrounds[mode-1]);settle_preview();
   assert(int(prospero_ui::surface->backdrop.mode)==mode);assert(prospero_ui::surface->render());
   auto* px=static_cast<const unsigned char*>(prospero_ui::surface->pixels);std::ofstream f(std::string(argv[1])+"/background-"+backgrounds[mode-1]+".ppm",std::ios::binary);f<<"P6\n1920 1080\n255\n";
   for(int pixel=0;pixel<1920*1080;pixel++)f.write(reinterpret_cast<const char*>(px+pixel*4),3);
  }
  puts("PASS all10actual toolkit backdrop modes rendered with glass on the real single-slot Vulkan surface");

  set_field(30,"OFF");
'''
    source=source.replace(' for(failure=1;failure<=3;failure++)',motion+'\n for(failure=1;failure<=3;failure++)')
# Render each actual color palette through the production Settings paint path.
theme_preview=r'''
  snprintf(prospero_menu::fields[11].data(),512,"2");snprintf(prospero_menu::fields[15].data(),512,"0");snprintf(prospero_menu::fields[30].data(),512,"ON");
  for(int theme=0;theme<6;theme++){
   snprintf(prospero_menu::fields[104].data(),512,"%d",theme);settle_preview();assert(prospero_ui::surface->render());
   using namespace prospero_menu;
   for(int row=0;row<settings_rows_visible;row++){
    const auto& b=(*prospero_ui::buttons)[row];
    assert(b.x==settings_x&&b.y==settings_top+settings_pitch*row);
    assert(b.w==settings_width&&b.h==settings_row_height);
   }
   auto* px=static_cast<const unsigned char*>(prospero_ui::surface->pixels);std::ofstream f(std::string(argv[1])+"/theme-"+std::to_string(theme)+".ppm",std::ios::binary);f<<"P6\n1920 1080\n255\n";
   for(int pixel=0;pixel<1920*1080;pixel++)f.write(reinterpret_cast<const char*>(px+pixel*4),3);
  }
  puts("PASS all six palettes rendered through actual Vulkan Settings controls and backdrop");
  snprintf(prospero_menu::fields[104].data(),512,"0");
'''
source=source.replace(' for(failure=1;failure<=3;failure++)',theme_preview+'\n for(failure=1;failure<=3;failure++)')
cursor_preview=r'''
  prospero_menu::desktop.cursor=true;prospero_menu::desktop.x=1120;prospero_menu::desktop.y=465;
  for(int theme=0;theme<6;theme++){
   snprintf(prospero_menu::fields[104].data(),512,"%d",theme);settle_preview();prospero_menu::draw_cursor();assert(prospero_ui::surface->render());
   auto* px=static_cast<const unsigned char*>(prospero_ui::surface->pixels);std::ofstream f(std::string(argv[1])+"/cursor-"+std::to_string(theme)+".ppm",std::ios::binary);f<<"P6\n1920 1080\n255\n";
   for(int pixel=0;pixel<1920*1080;pixel++)f.write(reinterpret_cast<const char*>(px+pixel*4),3);
  }
  prospero_menu::desktop.cursor=false;
  puts("PASS themed vector cursor rendered through production Vulkan draw in all six palettes");
'''
source=source.replace(' for(failure=1;failure<=3;failure++)',cursor_preview+'\n for(failure=1;failure<=3;failure++)')

source=source.replace('static void animation_check(ps5::demo::Canvas& c) noexcept {','static void animation_check(ps5::demo::Canvas&) noexcept {prospero_ui::Canvas c;')
# The legacy discrete interpolation assertion has its own fixture. Here dt
# and the toolkit spring are exercised by the rendered controller transitions.
source=source.replace(' assert(ps5::demo::run_ui_until(animation_check,update,stop,""));','')
page_preview=r'''
  auto save_scene=[&](const char* name){assert(prospero_ui::surface->render());auto* px=static_cast<const unsigned char*>(prospero_ui::surface->pixels);std::ofstream f(std::string(argv[1])+"/"+name+".ppm",std::ios::binary);f<<"P6\n1920 1080\n255\n";for(int i=0;i<1920*1080;i++)f.write(reinterpret_cast<const char*>(px+i*4),3);};
  auto field=[&](int n,const char* value){snprintf(prospero_menu::fields[n].data(),prospero_menu::fields[n].size(),"%s",value);};
  field(104,"0");field(107,"Survival  /  26.3  /  Fabric");field(11,"12");field(15,"6");field(82,"Mods");field(83,"31");field(84,"0");
  field(103,"INSTALLED");field(124,"All mods");field(92,"Search installed…");field(2,"Installed in this instance.");
  const char* installed_names[]={"Sodium","Fabric API","Controlify","Lithium","Mod Menu","Iris","Vitrail","Cobblemon","Cloth Config","YACL","FerriteCore","Entity Culling"};
  for(int n=0;n<12;n++)field(111+n,((n==3?"[D] ":"[I] ")+std::string(installed_names[n])).c_str());
  field(93,"8");field(123,"LIST");settle_preview();save_scene("installed-list");
  field(93,"12");field(123,"GRID");settle_preview();save_scene("installed-grid");
  field(103,"BROWSE");field(124,"");field(91,"2");field(92,"Search Modrinth…");field(2,"");field(7,"D-PAD  Navigate     X  Select     SQUARE  Details     L1/R1 or L2/R2  Jump     CIRCLE  Back");
  for(int n=0;n<12;n++){field(111+n,((n==1?"[I] ":n==2||n==4?"[X] ":"[ ] ")+std::string(installed_names[n])).c_str());field(32+n,"12,345,678 downloads");}
  settle_preview();save_scene("search-grid");
  field(123,"LIST");field(93,"8");field(82,"Shaders");field(95,"SHADOWS: 100%");settle_preview();save_scene("search-list");
  field(11,"19");field(7,"CIRCLE  Back to Mods");field(15,"0");field(82,"Controlify");field(85,"Enabled   /   Controlify 2.0");field(86,"Disable mod");field(70,"controlify.jar    Requires Fabric API");settle_preview();save_scene("mod-details");
  field(11,"5");field(7,"D-PAD  Navigate     X  Select     CIRCLE  Back");field(103,"VANILLA");field(16,"Vanilla 26.3");field(15,"3");settle_preview();save_scene("vanilla-settings");
  field(103,"");field(123,"");field(124,"");field(11,"0");
  field(11,"18");field(12,"1");field(7,"D-PAD  Navigate     X  Select     CIRCLE  Back");field(15,"1");field(82,"READY");field(83,"5.3 GiB");field(84,"230.1 MiB");field(2,"");
  const char* usage[]={"240 MiB","2.4 GiB","160 MiB","880 MiB","1.2 GiB","20 MiB","110 MiB","360 MiB"};
  const char* bars[]={"98","1000","65","358","500","8","45","147"};
  for(int n=0;n<8;n++){field(85+n,usage[n]);field(111+n,bars[n]);}
  settle_preview();save_scene("storage-overview");
  field(11,"4");field(12,"0");field(69,"SUPPORTED");field(15,"0");field(16,"Fabric 26.3");field(17,"26.3 / Fabric");field(6,"PLAY");
  field(107,"Vitrail and Sodium may conflict");field(108,"Check both versions in Installed mods. Try disabling Vitrail before launching again.");
  settle_preview();save_scene("failure-advice");field(107,"");field(108,"");field(11,"0");
  field(8,"PREPARING");field(2,"Scanning your library");field(7,"CIRCLE  Pause and use original library");
  field(21,"");field(30,"ON");settle_preview();save_scene("library-scanning");
  field(2,"Moving your library");field(20,"630");field(21,"MEASURED");field(104,"1");
  settle_preview();assert(prospero_menu::library_bar.value(prospero_menu::now_ms())==630);save_scene("library-moving");
  field(2,"Verifying your library");field(20,"280");settle_preview();save_scene("library-verifying");
  field(8,"");field(20,"0");field(21,"");field(7,"");
  field(11,"0");field(13,"18");field(14,"0");field(9,"0");field(30,"OFF");field(28,"CONTENT");field(104,"0");
  for(int i=0;i<8;i++){char text[40];snprintf(text,sizeof(text),"Instance %d",i+1);field(32+i*4,text);field(33+i*4,"1.21.10 / Vanilla");field(34+i*4,"1");field(35+i*4,i==0?"DEV TEST":"");}
  settle_preview();prospero_menu::outgoing_fields=prospero_menu::fields;field(14,"8");field(9,"8");
  for(int i=0;i<8;i++){char text[40];snprintf(text,sizeof(text),"Instance %d",i+9);field(32+i*4,text);}
  for(int ms:{70,140,280}){prospero_menu::page_turn.start(1,prospero_menu::now_ms()-ms,false);prospero_ui::surface->list.clear();prospero_ui::Canvas c;prospero_menu::compose(c);char name[40];snprintf(name,sizeof(name),"page-turn-%d",ms);save_scene(name);}
  for(int theme=0;theme<6;theme++){char t[8],name[40];snprintf(t,sizeof(t),"%d",theme);field(104,t);settle_preview();snprintf(name,sizeof(name),"page-arrows-theme-%d",theme);save_scene(name);}
  prospero_menu::outgoing_fields=prospero_menu::fields;field(11,"2");field(12,"1");field(15,"0");prospero_menu::page_turn.start(1,prospero_menu::now_ms()-140,false);prospero_ui::surface->list.clear();{prospero_ui::Canvas c;prospero_menu::compose(c);}save_scene("tab-turn-right-midpoint");
  prospero_menu::outgoing_fields=prospero_menu::fields;field(11,"0");field(12,"0");prospero_menu::page_turn.start(-1,prospero_menu::now_ms()-140,false);prospero_ui::surface->list.clear();{prospero_ui::Canvas c;prospero_menu::compose(c);}save_scene("tab-turn-left-midpoint");prospero_menu::page_turn.enabled=false;
  field(11,"10");field(82,"Choose version");field(83,"20");field(84,"0");field(15,"7");field(93,"0");prospero_menu::list_page=-1;
  for(int i=0;i<8;i++){char text[40];snprintf(text,sizeof(text),"Version option %d",i+1);field(85+i,text);}field(108,"Version option 9");prospero_menu::cache_scroll_rows();field(84,"2");field(15,"9");field(107,"Version option 2");field(108,"Version option 11");
  for(int i=0;i<8;i++){char text[40];snprintf(text,sizeof(text),"Version option %d",i+3);field(85+i,text);}prospero_menu::cache_scroll_rows();prospero_menu::list_scroll.from=0;prospero_menu::list_scroll.target=2;prospero_menu::list_scroll.began=prospero_menu::now_ms()-60;
  prospero_ui::surface->list.clear();{prospero_ui::Canvas c;prospero_menu::compose(c);}save_scene("dropdown-scroll-midpoint");
  assert(prospero_menu::list_scroll.value(prospero_menu::now_ms())>0&&prospero_menu::list_scroll.value(prospero_menu::now_ms())<=2);
  field(11,"0");field(12,"0");field(9,"3");field(14,"0");for(int i=0;i<8;i++){char n[40];snprintf(n,sizeof(n),"Instance %d",i+1);field(32+i*4,n);}prospero_menu::outgoing_fields=prospero_menu::fields;field(69,"SUPPORTED");field(6,"PLAY");field(65,"1.21.10 Vanilla");field(11,"4");field(16,"Instance 4");field(17,"1.21.10 / Vanilla");field(18,"1");field(15,"0");prospero_menu::opening_slot=3;prospero_menu::page_turn.enabled=false;
  for(int ms:{0,140,280}){prospero_menu::card_open.start(1,prospero_menu::now_ms()-ms,false);prospero_ui::surface->list.clear();{prospero_ui::Canvas c;prospero_menu::compose(c);}char name[40];snprintf(name,sizeof(name),"instance-open-%d",ms);save_scene(name);}prospero_menu::card_open.enabled=false;
  prospero_menu::swap_page_fields();prospero_menu::card_reverse=true;
  for(int ms:{0,140,280}){prospero_menu::card_open.start(1,prospero_menu::now_ms()-ms,false);prospero_ui::surface->list.clear();{prospero_ui::Canvas c;prospero_menu::compose(c);}char name[40];snprintf(name,sizeof(name),"instance-close-%d",ms);save_scene(name);}prospero_menu::card_open.enabled=false;prospero_menu::card_reverse=false;
  field(11,"7");field(15,"1");field(104,"0");prospero_menu::page_turn.start(1,prospero_menu::now_ms()-140,false);prospero_ui::surface->list.clear();{prospero_ui::Canvas c;prospero_menu::compose(c);}save_scene("startup-notice-untranslated");
  field(11,"2");field(12,"1");field(15,"6");prospero_menu::page_turn.enabled=false;settle_preview();save_scene("settings-bottom-restored");
  field(11,"6");field(15,"0");field(31,"44");settle_preview();save_scene("keyboard-bottom-restored");
  field(11,"10");field(83,"20");field(84,"2");field(15,"9");
  for(int options:{3,5,6}){field(11,"10");field(84,"0");field(15,"0");field(93,"8");field(82,options==6?"Color theme":options==5?"Game resolution":"Choose loader");char count[8];snprintf(count,sizeof(count),"%d",options);field(83,count);for(int i=0;i<8;i++)field(85+i,"");const char* themes[]={"Forest","Ember","Glacier","Violet","Rose","Monochrome"};const char* resolutions[]={"1280 x 720","1600 x 900","1920 x 1080","2560 x 1440","3840 x 2160"};const char* loaders[]={"Vanilla","Fabric","NeoForge [Coming soon]"};for(int i=0;i<options;i++)field(85+i,options==6?themes[i]:options==5?resolutions[i]:loaders[i]);field(109,options==6?"Monochrome":options==5?"3840 x 2160":"NeoForge [Coming soon]");prospero_menu::list_page=-1;settle_preview();char name[40];snprintf(name,sizeof(name),"compact-menu-%d",options);save_scene(name);}
  field(83,"20");field(84,"0");
  field(11,"2");field(12,"1");field(15,"0");field(104,"0");prospero_menu::selector_base.text=prospero_menu::fields.text;prospero_menu::selector_depth=1;prospero_menu::selector_reveal.snap(1);
  field(11,"10");field(93,"3");field(82,"Game resolution");field(83,"5");field(84,"0");field(15,"2");field(109,"3840 x 2160");const char* modes[]={"1280 x 720","1600 x 900","1920 x 1080","2560 x 1440","3840 x 2160"};for(int i=0;i<8;i++)field(85+i,i<5?modes[i]:"");prospero_menu::list_page=-1;prospero_menu::focus={};settle_preview();save_scene("selector-overlay-resolution");
  field(93,"8");field(82,"Color theme");field(83,"6");field(109,"Monochrome");const char* candidates[]={"Forest","Ember","Glacier","Violet","Rose","Monochrome"};for(int i=0;i<8;i++)field(85+i,i<6?candidates[i]:"");
  for(int theme=0;theme<6;theme++){char value[8],name[40];snprintf(value,sizeof(value),"%d",theme);field(104,value);field(15,value);prospero_menu::list_page=-1;prospero_menu::focus={};settle_preview();snprintf(name,sizeof(name),"selector-live-theme-%d",theme);save_scene(name);}
  field(11,"1");field(104,"0");field(15,"3");field(22,"Vanilla 1.21.10");field(23,"1.21.10");field(24,"1");field(82,"Vanilla");field(70,"Vanilla 1.21.10");prospero_menu::selector_base.text=prospero_menu::fields.text;field(11,"10");field(93,"1");field(82,"Choose instance icon");field(83,"32");field(84,"0");field(15,"19");prospero_menu::focus={};settle_preview();save_scene("selector-all-icons-grid");
  for(int i=0;i<32;i++){auto grid=prospero_menu::icon_grid(32);prospero_menu::pointer_kind=-1;auto before=prospero_menu::event_write;prospero_menu::pointer_input(int(grid.x)+24+i%8*128+64,int(grid.y)+24+i/8*128+64,false);assert(prospero_menu::event_write==before+1);assert((prospero_menu::events[before%64]&0x7fff)==unsigned(i));prospero_menu::event_read=prospero_menu::event_write;}
  field(93,"3");field(83,"5");field(15,"0");field(109,"3840 x 2160");for(int i=0;i<8;i++)field(85+i,i<5?modes[i]:"");prospero_menu::list_page=-1;prospero_menu::list_scroll.snap(0);
  auto before_click=prospero_menu::event_write;prospero_menu::page_turn.start(1,prospero_menu::now_ms(),false);prospero_menu::pointer_input(int(prospero_menu::menu_layout().x+24),int(prospero_menu::menu_layout().first_y()+10),true);assert(prospero_menu::event_write==before_click);prospero_menu::page_turn.enabled=false;prospero_menu::pointer_input(int(prospero_menu::menu_layout().x+24),int(prospero_menu::menu_layout().first_y()+10),true);assert(prospero_menu::event_write==before_click+1);prospero_menu::event_read=prospero_menu::event_write;
  field(1,"ON");field(2,"");field(11,"2");field(12,"1");field(15,"4");field(30,"OFF");field(64,"IDLE");field(104,"0");
  field(7,"L1 / R1  Tabs     X  Select     CIRCLE  Back     OPTIONS  Controls");field(75,"5");
  prospero_menu::tabs_ready=false;
  field(25,"1920 x 1080");field(26,"5");field(27,"OFF");field(67,"Data and downloads: /data/ProsperoCraft/library");
  field(68,"ON");field(76,"Waves");field(79,"ON");field(83,"10");field(84,"0");field(107,"ON");
  prospero_menu::settings_scroll.snap(0);settle_preview();save_scene("settings-top");
  field(15,"9");field(84,"4");prospero_menu::settings_scroll.snap(4*prospero_menu::settings_pitch);
  settle_preview();save_scene("settings-bottom");
  field(11,"16");field(12,"3");field(15,"0");field(82,"26.3");field(83,"SELECT");
  field(90,"Survival with friends");field(91,"0");field(92,"3");field(93,"0");
  field(32,"Survival with friends");field(33,"Vanilla 26.3");
  field(34,"Creative builds");field(35,"Vanilla 26.2");
  field(36,"Weekend world");field(37,"Vanilla 26.3");
  field(84,"");field(85,"New world");field(86,"59 MB download");field(87,"");field(107,"Ready");field(108,"192.0.2.24:8092/s");field(109,"A2E-34E");field(102,"33:000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000011111110010011100011111110000000010000010001011010010000010000000010111010110010011010111010000000010111010110111011010111010000000010111010101111100010111010000000010000010100100010010000010000000011111110101010101011111110000000000000000100000000000000000000000010111110010101011011111000000000010000001110010100100000100000000010111110000110010011010110000000010100001011010001000100010000000010010011101101000011101110000000011111000001011100000010100000000010101110100000010101010110000000010100001110010100000010010000000010010011111011011111101000000000000000000111000101000111000000000011111110011111001010111110000000010000010110100011000110010000000010111010110111011111111000000000010111010110011011011101110000000010111010111001101100001010000000010000010010110111011110010000000011111110110001110011111110000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000");
  field(7,"L1 / R1  Tabs     D-PAD  Navigate     X  Select     CIRCLE  Instances");
  prospero_menu::tabs_ready=false;
  settle_preview();save_scene("servers-setup");
  field(83,"EULA");field(15,"81");field(7,"X  Accept     CIRCLE  Back");settle_preview();save_scene("servers-eula");
  field(83,"PREPARING");field(7,"CIRCLE  Cancel download");field(20,"450");field(21,"27 / 59 MB");field(87,"Downloading Vanilla 26.3");
  settle_preview();save_scene("servers-download");
  field(83,"RUNNING");field(7,"Hold X  Save and stop");field(84,"192.0.2.24:25565");field(85,"Existing world");field(88,"Online  ·  2 / 8 players  ·  up 1h 12m");field(89,"Alex, Steve");settle_preview();save_scene("servers-online");prospero_menu::hold_start=prospero_menu::now_ms()-500;settle_preview();save_scene("servers-hold-stop");prospero_menu::hold_start=0;std::snprintf(prospero_menu::toast_text,sizeof(prospero_menu::toast_text),"%s","Could not reach Modrinth. Check the network and try again.");prospero_menu::toast_error=true;prospero_menu::toast_start=prospero_menu::now_ms()-1000;prospero_menu::toast_until=prospero_menu::now_ms()+600000;settle_preview();save_scene("servers-toast-error");prospero_menu::toast_until=0;
  field(83,"STOPPING");field(7,"");settle_preview();save_scene("servers-saving");
  field(83,"FAILED");field(7,"X  Select");settle_preview();save_scene("servers-failed");
  field(11,"17");field(15,"3");field(7,"D-PAD  Navigate     X  Edit     CIRCLE  Servers");
  const char* serverLabels[]={"Instance name","Server list name","World seed","Game mode","Difficulty","Max players","Whitelist only","PvP","View distance","Simulation distance"};
  const char* serverValues[]={"Survival with friends","ProsperoCraft Vanilla Server","Set by the existing world","Survival","Easy","8","Off","On","6","4"};
  for(int i=0;i<10;i++){field(32+i,serverLabels[i]);field(42+i,serverValues[i]);field(52+i,"");}
  field(54,"LOCKED");field(58,"TOGGLE");field(59,"TOGGLE");
  settle_preview();save_scene("server-settings");
  puts("PASS actual pointer callback rejects moving dropdown clicks and accepts settled visual row");
  puts("PASS actual Vulkan horizontal outgoing/incoming page frames, both side chevrons across six themes and fractional clipped dropdown scrolling with thumb");
'''
source=source.replace(' for(failure=1;failure<=3;failure++)',page_preview+'\n for(failure=1;failure<=3;failure++)')
(work/'preview.cpp').write_text(source)
jdk=Path('/Library/Java/JavaVirtualMachines/openjdk-25.jdk/Contents/Home')
runtime=a.runtime_workspace.resolve()
subprocess.run([str(LLVM/'clang++'),'-std=c++20','-O1','-Wno-unused-function','-I'+str(KIT/'src'),'-I'+str(work),'-I'+str(ROOT/'.tools/PS5_Mesa/include'),'-I'+str(runtime/'native/renderer'),'-I'+str(runtime/'build/native'),'-I'+str(runtime/'src'),'-I'+str(jdk/'include'),'-I'+str(jdk/'include/darwin'),str(work/'preview.cpp'),*map(str,objects),'/opt/homebrew/lib/libvulkan_lvp.dylib','-o',str(work/'preview')],check=True)
subprocess.run([str(work/'preview'),str(work)],check=True,timeout=180)
from PIL import Image
for path in work.glob('*.ppm'):
    if path.name.startswith('motion-'):continue
    with Image.open(path) as picture: picture.save(path.with_suffix('.png'))
print(work/'home.png')

if a.motion:
    frames=[]
    for path in sorted(work.glob('motion-*.ppm')):
        with Image.open(path) as picture:frames.append(picture.resize((960,540)).copy())
    frames[0].save(work/'motion.webp',save_all=True,append_images=frames[1:],duration=42,loop=0,quality=78,method=4)
    print(work/'motion.webp')
