#!/usr/bin/env python3
"""Check restart guards offline against the supplied packaged launcher and Gson."""
import argparse
import os
from pathlib import Path
import subprocess
import tempfile

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("launcher", type=Path)
parser.add_argument("gson", type=Path)
args = parser.parse_args()
source = r"""import java.nio.file.*;
import java.lang.reflect.*;

class ServerRestart {
 static Class<?> c=ProsperoLauncher.class;
 static Field field(String n)throws Exception{var f=c.getDeclaredField(n);f.setAccessible(true);return f;}
 static void restart(ProsperoLauncher l,String id,boolean expected)throws Exception{
  var m=c.getDeclaredMethod("remoteServer",String.class,String.class,boolean.class);
  m.setAccessible(true);
  try{m.invoke(l,"restart",id,false);if(!expected)throw new AssertionError("Unexpected restart");}
  catch(InvocationTargetException e){if(expected||!(e.getCause() instanceof ProsperoWeb.Refused))throw e;}
 }
 public static void main(String[] args)throws Exception{
  var l=new ProsperoLauncher(null,Path.of(args[0]).toRealPath(),url->{throw new java.io.IOException("offline");});
  var library=(ProsperoLibrary)field("library").get(l);
  var profile=library.selectedServer();
  var home=ProsperoDedicatedServer.home(ProsperoDedicatedServer.base(library.root),profile);
  var session=new ProsperoDedicatedServer.Session(home,ProsperoDedicatedServer.release(profile.version()));
  field("page").set(l,16);
  field("hosted").set(l,session);
  session.status=ProsperoDedicatedServer.Session.Status.STOPPED;
  restart(l,profile.id(),false);
  Files.createDirectories(home);
  Files.writeString(home.resolve("eula.txt"),"eula=true\n");
  for(var s:ProsperoDedicatedServer.Session.Status.values()){
   session.status=s;
   if(s!=ProsperoDedicatedServer.Session.Status.STOPPED)restart(l,profile.id(),false);
  }
  session.status=ProsperoDedicatedServer.Session.Status.STOPPED;
  restart(l,"other",false);
  synchronized(l){
   restart(l,profile.id(),true);
   restart(l,profile.id(),false);
  }
  var html=ProsperoWebPage.HTML; Files.writeString(Path.of(args[1]),html.substring(html.indexOf("<script>")+8,html.indexOf("</script>")));
  System.out.println("PASS restart guards, EULA, instance identity, duplicate request");
 }
}
"""
with tempfile.TemporaryDirectory() as work:
    root = Path(work)
    test = root / "ServerRestart.java"
    test.write_text(source)
    cp = os.pathsep.join(map(str, (root, args.launcher, args.gson)))
    subprocess.run(["javac", "-cp", cp, "-d", work, str(test)], check=True)
    js = root / "manager.js"
    subprocess.run(["java", "-ea", "-cp", cp, "ServerRestart", work, str(js)],
                   check=True, timeout=30)
    subprocess.run(["node", "--check", str(js)], check=True)
