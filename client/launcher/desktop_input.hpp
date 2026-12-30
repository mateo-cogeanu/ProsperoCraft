/* SPDX-License-Identifier: GPL-3.0-or-later */
#pragma once
#include <array>
#include <algorithm>
#include <cstdint>
#include "../ports/sdl/ps5_hid.h"
namespace prospero_menu {
inline constexpr int standard_tab_x[]={865,1245,1555};
inline constexpr int standard_tab_width[]={350,280,280};
inline constexpr int server_tab_x[]={593,920,1227,1560};
inline constexpr int server_tab_width[]={307,287,313,275};
// Logical IDs stay stable in the Java model and the input mailbox.
// Logical 0 Instances, 1 Settings, 2 Accounts, 3 Servers; visible: Instances, Servers, Settings, Accounts.
inline constexpr int server_slot_of_tab[]={0,2,3,1},server_tab_of_slot[]={0,3,1,2};
inline constexpr int tab_slot(int tab,bool servers){return servers&&tab>=0&&tab<4?server_slot_of_tab[tab]:tab;}
inline constexpr int slot_tab(int slot,bool servers){return servers&&slot>=0&&slot<4?server_tab_of_slot[slot]:slot;}
inline constexpr int settings_x=104,settings_width=1712,settings_top=306;
inline constexpr int settings_pitch=103,settings_row_height=93,settings_rows_visible=6;
inline constexpr int settings_height=settings_pitch*settings_rows_visible;
inline constexpr int server_x=settings_x,server_top=302,server_bottom=924;
inline constexpr int server_list_width=594,server_gap=28,server_inset=32;
inline constexpr int server_detail_x=server_x+server_list_width+server_gap;
inline constexpr int server_control_x=server_detail_x+42,server_detail_width=settings_x+settings_width-server_control_x-42;
inline constexpr int server_list_x=server_x+server_inset,server_item_width=server_list_width-2*server_inset-14;
inline constexpr int server_rows=5,server_item_y=385,server_item_pitch=79,server_item_height=72;
inline constexpr int server_create_x=server_x+356,server_create_y=311,server_create_width=206,server_create_height=58;
inline constexpr int server_action_y=570,server_action_height=72,server_control_width=422;
inline constexpr int server_settings_x=server_control_x+server_control_width+20,server_settings_width=248;
inline constexpr int server_new=80,server_start=81,server_settings=82;
inline constexpr int server_settings_page=17,server_settings_column=5;
inline constexpr int server_settings_gap=24,server_settings_panel_width=(settings_width-server_settings_gap)/2;
inline constexpr int server_settings_inset=24,server_settings_row_width=server_settings_panel_width-2*server_settings_inset;
inline constexpr int server_settings_row_y=378,server_settings_pitch=102,server_settings_row_height=88;
inline constexpr int server_settings_panel_x(int column){return settings_x+column*(server_settings_panel_width+server_settings_gap);}
// Commands share the bounded UI mailbox. Expected page prevents stale clicks
// from activating a different screen after an asynchronous transition.
inline unsigned pointer_command(int page,int kind,int target,bool click){return 0x10000000u|(unsigned(page)<<20)|(unsigned(kind)<<16)|(click?0x8000:0)|unsigned(target);}
struct DesktopHit {int kind=-1,target=0;};
struct SearchButton {int row,x,width;};
// Adapted from MCVR's tab and toolbar layout. Reserve 4..35 for 341 tiles.
inline constexpr SearchButton content_tabs[]={{40,630,290},{41,940,290}};
inline std::array<SearchButton,4> content_tools(bool local,bool mods,bool shader){
 if(local)return {{{0,70,mods?990:1390},{1,1080,mods?380:0},{2,1480,360},{-1,0,0}}};
 return {{{0,70,shader?620:990},{1,shader?710:1080,380},{3,shader?1110:1480,shader?300:360},{16,1430,shader?410:0}}};
}
inline DesktopHit content_hit(int x,int y,int count,bool local,bool grid,bool mods,bool shader,bool icons=false){
 if(y>=173&&y<241)for(auto item:content_tabs)
  if(x>=item.x&&x<item.x+item.width)return {3,item.row};
 if(y>=258&&y<334)for(auto item:content_tools(local,mods,shader))
  if(item.width&&x>=item.x&&x<item.x+item.width)return {3,item.row};
 if(y>=908&&y<960&&x>=1510&&x<1840)return {6,0};
 for(int i=0;i<count;++i){
  if(icons){
   int dx=x-70-i%8*220,dy=y-352-i/8*276;
   if(dx>=0&&dx<204&&dy>=0&&dy<260)return {3,(dy>=204?20:4)+i};
   continue;
  }
  int dx=x-70-(grid?i%4*440:0),dy=y-352-(grid?i/4*184:i*69),w=grid?424:1744;
  if(dx<0||dx>=w||dy<0||dy>=(grid?168:61))continue;
  int ry=dy-(grid?106:7);
  return {3,(local&&dx>=w-272&&dx<w-12&&ry>=0&&ry<46?20:4)+i};
 }
 return {};
}
inline DesktopHit desktop_hit(int page,int x,int y,int first,int count,int slide=0,bool offline=false,bool installed=false,bool shader=false,bool local_profiles=false,bool servers=false,int settings_offset=0,bool server_select=true,bool server_action=true,bool vanilla=false,bool grid=false,bool mods=false,bool icons=false){
 auto box=[&](int a,int b,int w,int h){return x>=a&&x<a+w&&y>=b&&y<b+h;};
 if(page==18){
  if(box(136,807,790,76))return {3,0};
  if(box(958,807,822,76))return {3,1};
  return {};
 }
 if(page==19){if(box(480,717,450,76))return {3,0};if(box(950,717,490,76))return {3,1};return {};}
 bool modal=page==server_settings_page||page==6||(page>=7&&page<=11)||page==14||page==15;
 const int* tx=servers?server_tab_x:standard_tab_x;
 const int* widths=servers?server_tab_width:standard_tab_width;
 if(!modal)for(int i=0;i<(servers?4:3);i++)if(box(tx[i],52,widths[i],68))return {0,slot_tab(i,servers)};
 if(page==12)return content_hit(x,y,count,installed,grid,mods,shader,icons);
 if(page==16){
  if(server_select){
   for(int i=0;i<server_rows&&first+i<count;i++)
    if(box(server_list_x,server_item_y+i*server_item_pitch,server_item_width,server_item_height))return {3,first+i};
   if(box(server_create_x,server_create_y,server_create_width,server_create_height))return {3,server_new};
   if(box(server_settings_x,server_action_y,server_settings_width,server_action_height))return {3,server_settings};
  }
  if(server_action&&box(server_control_x,server_action_y,server_control_width,server_action_height))return {3,server_start};
  return {};
 }
 if(page==server_settings_page){
  for(int column=0;column<2;column++)for(int i=0;i<server_settings_column;i++)
   if(box(server_settings_panel_x(column)+server_settings_inset,server_settings_row_y+i*server_settings_pitch,
          server_settings_row_width,server_settings_row_height))return {3,column*server_settings_column+i};
  return {};
 }
 if(page==0){for(int i=0;i<8&&first+i<count;i++)if(box(70+i%4*450,342+i/4*272+slide,420,242))return {1,first+i};}
 if(page==6){for(int i=0;i<40;i++)if(box(80+i%10*176,465+i/10*91,152,73))return {2,i};for(int i=0;i<5;i++)if(box(70+i*360,855,330,76))return {4,i};return {};}
 if(page==10){for(int i=0;i<8&&first+i<count;i++)if(box(265,285+i*72,1390,66))return {3,first+i};return {};}
 if(page==13){for(int i=0;i<7&&first+i<23;i++)if(box(70,340+i*78,1770,76))return {3,first+i};return {};}
 if(page>=1&&page<=5)y-=slide;
 if(page==1){for(int i=0;i<4;i++)if(box(760,320+i*110,1080,96))return {3,i};if(box(760,774,1080,76))return {3,4};}
 if(page==8){if(box(78,825,700,76))return {4,5};if(box(1050,825,700,76))return {4,6};}
 if(page==2){
  if(!box(settings_x,settings_top,settings_width,settings_height))return {};
  const int local=y-settings_top+settings_offset;
  if(local>=0&&local/settings_pitch<count&&local%settings_pitch<settings_row_height)return {3,local/settings_pitch};
  return {};
 }
 if(page==3){for(int i=0;i<(local_profiles?3:1);i++)if(box(1140,366+i*100,700,76))return {3,i};}
 if(page==4){for(int i=0;i<(offline?4:3);i++)if(box(760,505+i*100,1080,76))return {3,i};}
 if(page==5){if(box(760,310,1080,96))return {3,0};if(box(760,420,1080,96))return {3,1};if(vanilla&&box(760,535,1080,76))return {3,3};int rows[]={2,3,4,7};for(int i=0;i<4;i++)if(box(760+i%2*560,535+i/2*95,520,76))return {3,rows[i]};if(box(760,725,1080,76))return {3,8};if(box(760,820,520,76))return {3,5};if(box(1320,820,520,76))return {3,6};}
 if(page==7){if(box(240,773,330,76))return {3,1};if(box(680,773,430,76))return {3,0};}
 if(page==11){if(box(78,850,330,76))return {3,1};if(box(470,850,610,76))return {3,0};}
 if(page==14){if(box(760,740,520,76))return {3,0};if(box(1320,740,520,76))return {3,1};}
 return {};
}
inline char desktop_char(unsigned k,bool shift,bool caps){
 if(k>=4&&k<=29)return char((shift!=caps?'A':'a')+k-4);
 if(k>=30&&k<=39)return (shift?"!@#$%^&*()":"1234567890")[k-30];
 if(k>=89&&k<=97)return char('1'+k-89);if(k==98)return '0';if(k==99)return '.';
 const unsigned keys[]={44,45,46,47,48,49,51,52,53,54,55,56};const char normal[]=" -=[]\\;'`,./",upper[]=" _+{}|:\"~<>?";
 for(unsigned i=0;i<12;i++)if(k==keys[i])return shift?upper[i]:normal[i];return 0;
}
struct DesktopInput {
 struct Keyboard {int handle=-1;bool connected=false,primed=false,held[256]{},blocked[256]{};int repeat=0;std::uint64_t at=0;};
 struct Mouse {int handle=-1;bool primed=false;unsigned held=0,blocked=0;};
 Keyboard keys[4];Mouse mice[4];float x=960,y=540;bool cursor=false;std::uint64_t retry=0;bool keyboard_available=false;
 void close(){for(auto& k:keys){if(k.handle>=0)prospero_hid_close(0,k.handle);k=Keyboard{};}for(auto& m:mice){if(m.handle>=0)prospero_hid_close(1,m.handle);m=Mouse{};}cursor=false;}
 template<class Emit,class Point>bool poll(std::uint64_t now,Emit emit,Point point){
  bool changed=false;
  if(now>=retry){retry=now+2000;for(int i=0;i<4;i++){if(keys[i].handle<0)keys[i].handle=prospero_hid_open(0,i);if(mice[i].handle<0)mice[i].handle=prospero_hid_open(1,i);}}
  for(auto& k:keys){if(k.handle<0)continue;prospero_keyboard_packet packets[16]{};int n=prospero_hid_read(0,k.handle,packets,16);if(n<0||n>16){prospero_hid_close(0,k.handle);k=Keyboard{};continue;}
   auto key=[&](int code,unsigned mods,unsigned leds){unsigned b=code==82?0x10:code==81?0x40:code==80?0x80:code==79?0x20:code==41?0x2000:code==58?8:0;if(b)emit(0x50000000u|b);else if(code==40||code==88)emit(0x20000000u|1);else if(code==42||code==76)emit(0x20000000u|2);else if(code==43)emit(0x20000000u|((mods&0x22)?4:3));else if(!(mods&0xdd)){char c=desktop_char(code,mods&0x22,leds&2);if(c)emit(0x30000000u|unsigned(c));}};
   unsigned mods=0,leds=0;
   for(int i=0;i<n;i++){auto& p=packets[i];k.connected=p.connected&&!p.intercepted;bool held[256]{};mods=p.modifiers;leds=p.leds;if(p.connected&&!p.intercepted)for(auto code:p.keys)if(code>=4&&code<224)held[code]=true;
    if(!k.primed){for(int j=0;j<256;j++)k.blocked[j]=held[j];k.primed=true;}
    for(int j=4;j<224;j++){k.blocked[j]&=held[j];held[j]&=!k.blocked[j];if(held[j]&&!k.held[j]){key(j,mods,leds);k.repeat=j;k.at=now+450;changed=true;}k.held[j]=held[j];}
    if(!p.connected||p.intercepted){k.primed=false;k.repeat=0;}
   }
   // Repeat only on a fresh packet: no stale held action after read loss.
   if(n&&k.repeat&&k.held[k.repeat]&&now>=k.at){int c=k.repeat;if(c!=40&&c!=88&&c!=41&&c!=58&&c!=43){key(c,mods,leds);changed=true;}k.at=now+55;}
  }
  bool available=false;for(auto& k:keys)available|=k.connected;if(keyboard_available&&!available)emit(0x40000002u);keyboard_available=available;
  for(auto& m:mice){if(m.handle<0)continue;prospero_mouse_packet packets[16]{};int n=prospero_hid_read(1,m.handle,packets,16);if(n<0||n>16){prospero_hid_close(1,m.handle);m=Mouse{};continue;}
   for(int i=0;i<n;i++){auto& p=packets[i];if(!p.connected){m.primed=false;m.held=0;continue;}unsigned b=p.buttons&3;if(!m.primed){m.blocked=b;m.primed=true;}m.blocked&=b;b&=~m.blocked;
    if(p.x||p.y||b!=m.held||p.wheel){x=std::clamp(x+p.x,0.f,1919.f);y=std::clamp(y+p.y,0.f,1079.f);cursor=true;changed=true;if(b!=m.held||p.wheel)emit(0x40000001u);if(p.x||p.y||b!=m.held)point(int(x),int(y),(b&1)&&!(m.held&1));if((b&2)&&!(m.held&2))emit(0x50002000u);if(p.wheel)emit(0x50000000u|(p.wheel>0?0x10:0x40));}m.held=b;
   }
  }return changed;
 }
};
}
