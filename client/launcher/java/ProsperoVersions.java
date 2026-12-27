/** Bounded publisher/instance id validation; release acceptance is a separate gate. */
final class ProsperoVersions {
 static boolean legacy26(String id){return id!=null&&id.matches("26\\.[0-9][A-Za-z0-9._-]{0,70}");}
 static boolean release121(String id){return id!=null&&id.matches("1\\.21(?:\\.\\d{1,2})?");}
 static boolean java17(String id){return id!=null&&id.matches("1[.](18([.][12])?|(19|20)([.][1-4])?)");}
 static boolean valid(String id){return legacy26(id)||release121(id)||java17(id);}
 static boolean catalog(String id,String type,boolean snapshots){return (release121(id)||java17(id)&&("01.000.319".equals(ProsperoBuild.VERSION)||"01.000.320".equals(ProsperoBuild.VERSION)||"01.000.321".equals(ProsperoBuild.VERSION)||"01.000.322".equals(ProsperoBuild.VERSION)||"01.000.323".equals(ProsperoBuild.VERSION)||"01.000.324".equals(ProsperoBuild.VERSION)||"01.000.325".equals(ProsperoBuild.VERSION)||"01.000.326".equals(ProsperoBuild.VERSION)||"01.000.327".equals(ProsperoBuild.VERSION)||"01.000.328".equals(ProsperoBuild.VERSION)||"01.000.329".equals(ProsperoBuild.VERSION)||"01.000.330".equals(ProsperoBuild.VERSION)||"01.000.331".equals(ProsperoBuild.VERSION)||"01.000.332".equals(ProsperoBuild.VERSION)||"01.000.333".equals(ProsperoBuild.VERSION)||"01.000.334".equals(ProsperoBuild.VERSION)||"01.000.335".equals(ProsperoBuild.VERSION)||"01.000.336".equals(ProsperoBuild.VERSION)||"01.000.337".equals(ProsperoBuild.VERSION)||"01.000.338".equals(ProsperoBuild.VERSION)))?"release".equals(type):legacy26(id)&&("release".equals(type)||snapshots);}
}
