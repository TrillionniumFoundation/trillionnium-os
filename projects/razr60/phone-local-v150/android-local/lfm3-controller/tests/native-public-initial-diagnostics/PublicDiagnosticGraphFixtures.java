package org.trillionnium.hepta.local;
/** Exact original diagnostic graph fixture member; synthetic observed values. */
final class PublicDiagnosticGraphFixtures {
 static DiagnosticGraphHost.Graph graph(String pkg,long start,long end,String text){
  DiagnosticGraphHost.Graph g=DiagnosticGraphHost.fullGraph(3);g.packageName=pkg;
  for(int i=0;i<3;i++)DiagnosticGraphHost.change(g,i,"package",pkg);
  g.profileWindow=new DiagnosticGraphHost.ProfileIdentity(DiagnosticGraphHost.profile(401,"11111111-2222-3333-4444-555555555555"));
  g.readStartedElapsedMs=start;g.readCompletedElapsedMs=end;DiagnosticGraphHost.change(g,2,"text",text);return g;
 }
}
