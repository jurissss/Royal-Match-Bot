package pl.rmb;
import android.accessibilityservice.*;import android.view.accessibility.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;import java.util.*;
public class Bot extends AccessibilityService {
 Handler h=new Handler(Looper.getMainLooper()); WindowManager wm; TextView panel; boolean run=false,busy=false; String pkg=""; int spent=0; String last=""; int stable=0; int unknown=0; int gridY=469,gridX=48,gridRows=11,gridCols=9; final Set<String> failed=new HashSet<>(); int[] pending=null; long sentAt=0; Grid before=null; int predicted=0; int stuck=0,recoveries=0; double gridPitch=74.4; boolean recalibrate=true; int frames=0; boolean deferredMove=false; int deferredCount=0; static final String GAME="com.dreamgames.royalmatch"; Map<String,Bitmap> templates=new HashMap<>();
 public void onServiceConnected(){spent=getSharedPreferences("state",0).getBoolean("paid",false)?1900:0;wm=getSystemService(WindowManager.class);try{for(String f:getAssets().list(""))if(f.endsWith(".png"))templates.put(f.replace(".png",""),BitmapFactory.decodeStream(getAssets().open(f)));}catch(Exception e){} h.post(loop);}
 String activePackage(){AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null)return "";try{return root.getPackageName()==null?"":root.getPackageName().toString();}finally{root.recycle();}}
 boolean inGame(){return GAME.equals(activePackage());}
 void syncWindow(){String current=activePackage();if(current.isEmpty()||current.equals(getPackageName()))return;if(!current.equals(pkg)){pkg=current;last="";stable=0;unknown=0;failed.clear();pending=null;before=null;deferredCount=0;}if(GAME.equals(pkg)){if(panel==null)show();}else if(panel!=null){wm.removeView(panel);panel=null;}}
 public void onAccessibilityEvent(AccessibilityEvent e){syncWindow();}
 void show(){panel=new TextView(this);panel.setText(run?"STOP • Wznowiono":"BOT START");panel.setTextColor(-1);panel.setBackgroundColor(0xff174b70);panel.setPadding(16,12,16,12);WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;p.y=5;wm.addView(panel,p);panel.setOnClickListener(v->{run=!run;stuck=0;recoveries=0;recalibrate=true;last="";stable=0;unknown=0;failed.clear();pending=null;before=null;deferredCount=0;panel.setText(run?"BOT STOP":"BOT START");});}
 boolean cfg(String k){return getSharedPreferences("cfg",0).getBoolean(k,true);}
 Runnable loop=new Runnable(){public void run(){syncWindow();if(run&&!busy&&inGame()){busy=true;takeScreenshot(0,getMainExecutor(),new TakeScreenshotCallback(){public void onSuccess(ScreenshotResult s){try{Bitmap b=Bitmap.wrapHardwareBuffer(s.getHardwareBuffer(),s.getColorSpace());if(b!=null){Bitmap copy=b.copy(Bitmap.Config.ARGB_8888,false);b.recycle();if(run&&inGame())process(copy);copy.recycle();}}catch(Exception e){status("Błąd obrazu: "+e.getClass().getSimpleName());}finally{s.getHardwareBuffer().close();busy=false;}}public void onFailure(int e){busy=false;status("Błąd zrzutu: "+e);}});}h.postDelayed(this,1400);}};
 void status(String msg){if(panel!=null)panel.setText((run?"STOP • ":"START • ")+msg);}
 void stop(String msg){run=false;if(panel!=null)panel.setText("START • "+msg);}
 Bitmap patch(Bitmap b,int x,int y,int w,int ht){Bitmap crop=Bitmap.createBitmap(b,x,y,w,ht);Bitmap scaled=Bitmap.createScaledBitmap(crop,32,32,true);if(crop!=scaled&&crop!=b)crop.recycle();return scaled;}
 double dist(Bitmap a,Bitmap b){if(b==null)return 999;double d=0;for(int y=0;y<32;y+=2)for(int x=0;x<32;x+=2){int u=a.getPixel(x,y),v=b.getPixel(x,y);d+=Math.abs(Color.red(u)-Color.red(v))+Math.abs(Color.green(u)-Color.green(v))+Math.abs(Color.blue(u)-Color.blue(v));}return d/768;}
 boolean match(Bitmap b,String key,int x,int y,int w,int ht){Bitmap p=patch(b,x,y,w,ht);try{return dist(p,templates.get(key))<19;}finally{p.recycle();}}
 void process(Bitmap src){if(Math.abs(src.getWidth()/(double)src.getHeight()-691.0/1536)>0.025){stop("Proporcje ekranu");return;}Bitmap b=Bitmap.createScaledBitmap(src,691,1536,true);try{if(match(b,"pay",120,770,450,150)){if(false && cfg("auto")&&cfg("coins")&&spent==0){spent=1900;getSharedPreferences("state",0).edit().putBoolean("paid",true).apply();tap(src,345,840,345,840);}else stop("Limit monet / decyzja");return;}if(match(b,"win",160,955,370,145)){if(cfg("auto")&&cfg("next")){spent=0;getSharedPreferences("state",0).edit().remove("paid").apply();tap(src,345,1030,345,1030);}else stop("Wygrana");return;}if(!hud(b)&&match(b,"play",160,970,370,130)){if(cfg("auto")&&cfg("next"))tap(src,345,1030,345,1030);else stop("Start poziomu");return;}if(!hud(b)&&(match(b,"home",210,1220,265,100)||homeButton(b))){if(cfg("auto")&&cfg("next"))tap(src,345,1270,345,1270);else stop("Menu");return;}if(match(b,"event",120,165,440,55)){stop("Wydarzenie — ręcznie");return;}if(!hud(b)){last="";stable=0;pending=null;failed.clear();recalibrate=true;if(++unknown>=20)stop("Nieznany ekran — wznow ręcznie");else status("Nieznany ekran "+unknown+"/20");return;} unknown=0;
 Grid grid=detect(b);if(grid==null){recalibrate=true;if(++stuck>=12)stop("Nie znaleziono siatki — wznow ręcznie");else status("Ponowna kalibracja "+stuck);return;}
 char[][] board=grid.cells;gridX=grid.x;gridY=grid.y;gridRows=board.length;gridCols=board[0].length;gridPitch=grid.pitch;
 String now=gridX+":"+gridY+":"+gridPitch+":"+gridRows+":"+gridCols+":"+Arrays.deepToString(board);
 if(last.isEmpty()||(!now.equals(last)&&!similar(lastGrid,grid))){if(pending!=null){stuck=0;recoveries=0;}if(pending!=null&&before!=null){if(cfg("compare"))compare(before,grid,predicted);deferredCount=deferredMove?deferredCount+1:0;}before=null;last=now;lastGrid=grid;stable=0;pending=null;failed.clear();status("Siatka "+gridCols+"x"+gridRows+" • pola "+grid.known);return;}
 last=now;lastGrid=grid;if(stable<1000)stable++;if(stable<1)return;
 if(pending!=null){if(SystemClock.elapsedRealtime()-sentAt<Strategy.get(getSharedPreferences("cfg",0),6)*1000L){status("Czekam na efekt");return;}failed.add(Arrays.toString(pending));pending=null;}
 android.content.SharedPreferences prefs=getSharedPreferences("cfg",0);
 Solver.superMode=prefs.getBoolean("superBall",false);Solver.damage=Strategy.get(prefs,0);Solver.combine=Strategy.get(prefs,1);Solver.createWeight=Strategy.get(prefs,2);Solver.forecast=Strategy.get(prefs,3);Solver.depth=Strategy.get(prefs,4);Solver.delayLimit=Strategy.get(prefs,5);Solver.deferred=deferredCount;Solver.adaptive=cfg("adaptive");
 HudReader.State hudState=HudReader.read(getRootInActiveWindow(),src.getWidth(),src.getHeight());
 Solver.goals=new HashMap<>(hudState.goals);
 int left=hudState.moves>0?hudState.moves:15;
 long start=SystemClock.elapsedRealtime();
 int[] m=Solver.best(board,left,failed);
 long elapsed=SystemClock.elapsedRealtime()-start;
 prefs.edit().putString("lastAnalysis","Ruchy: "+(hudState.moves>=0?hudState.moves:"nieodczytane")+" | cele: "+hudState.goals+" | kandydaci: "+Solver.candidates+" | "+elapsed+" ms | "+Solver.reason).apply();
 if(m==null){if(++stuck>=3){stuck=0;recalibrate=true;failed.clear();if(++recoveries>=3){stop("Brak ruchu po 3 kalibracjach");return;}status("Kalibracja "+recoveries+"/3");}else status("Brak ruchu • pola "+grid.known+" • odrzucone "+failed.size());return;} stuck=0;
 status(gridCols+"x"+gridRows+" • pola "+grid.known+" • poz. "+(hudState.moves>=0?hudState.moves:"?")+" • opcje "+Solver.candidates+" • "+Solver.reason);
 if(!cfg("auto")){panel.setText("STOP • R"+(m[0]+1)+" K"+(m[1]+1)+" → R"+(m[2]+1)+" K"+(m[3]+1));return;}
 before=grid;predicted=Solver.predictedTargets;deferredMove=Solver.hasCombo(board)&&!Solver.isCombo(board,m);pending=m;sentAt=SystemClock.elapsedRealtime();
 tap(src,(int)Math.round(gridX+gridPitch*m[1]),(int)Math.round(gridY+gridPitch*m[0]),(int)Math.round(gridX+gridPitch*m[3]),(int)Math.round(gridY+gridPitch*m[2]));
 }finally{if(b!=src)b.recycle();}}
 void compare(Grid prev,Grid next,int estimate){if(prev.pitch!=next.pitch||prev.x!=next.x||prev.y!=next.y||prev.cells.length!=next.cells.length||prev.cells[0].length!=next.cells[0].length)return;int changed=0,visible=0;for(int r=0;r<prev.cells.length;r++)for(int c=0;c<prev.cells[r].length;c++){char a=prev.cells[r][c],z=next.cells[r][c];if(Solver.obstacle(a)&&z!=a&&z!='?')changed++;if(a!='?'&&z!='?'&&a!=z)visible++;}getSharedPreferences("cfg",0).edit().putString("lastComparison","Ostatni ruch: przewidywane trafienia "+estimate+"; widoczne zmiany przeszkód "+changed+"; zmienione pola "+visible+" (szacunek)").apply();}
 static class Grid {int x,y,known,active;double quality,pitch=74.4;char[][] cells;Grid(int x,int y,int rows,int cols){this.x=x;this.y=y;cells=new char[rows][cols];}}
 Grid cachedGeometry,lastGrid;
 boolean similar(Grid a,Grid b){
  if(a==null||Math.abs(a.x-b.x)>4||Math.abs(a.y-b.y)>4||Math.abs(a.pitch-b.pitch)>1||a.cells.length!=b.cells.length||a.cells[0].length!=b.cells[0].length)return false;
  int diff=0;for(int r=0;r<a.cells.length;r++)for(int c=0;c<a.cells[r].length;c++)if(a.cells[r][c]!=b.cells[r][c]&&++diff>2)return false;return true;
 }
 // Search an extensible lattice: unknown cells remain holes, never compressed.
 // Fast sparse template comparison uses the same relative crop as full matching.
 double sparse(Bitmap b,int x,int y,double pitch,Bitmap t){
  if(t==null)return 999;double d=0;double scale=pitch*0.81/32;
  for(int j=4;j<32;j+=8)for(int i=4;i<32;i+=8){
   int u=b.getPixel((int)Math.round(x+(i-15.5)*scale),(int)Math.round(y+(j-15.5)*scale)),v=t.getPixel(i,j);
   d+=Math.abs(Color.red(u)-Color.red(v))+Math.abs(Color.green(u)-Color.green(v))+Math.abs(Color.blue(u)-Color.blue(v));
  }return d/48;
 }
 String[] tileKeys={"R","G","B","Y","L","S","P","T","H","V","X","X2","O","C","A"};
 Grid lattice(double pitch,double cx,double cy){
  while(cx-pitch>=pitch*.43+2)cx-=pitch;
  while(cy-pitch>=360+pitch*.43)cy-=pitch;
  int x=(int)Math.round(cx),y=(int)Math.round(cy);
  int cols=1+(int)Math.floor((689-pitch*.43-x)/pitch),rows=1+(int)Math.floor((1320-pitch*.43-y)/pitch);
  if(cols<1||rows<1)return null;Grid q=new Grid(x,y,rows,cols);q.pitch=pitch;return q;
 }
 double quick(Bitmap b,Grid q){
  double score=0;int active=0;
  for(int r=0;r<q.cells.length;r++)for(int c=0;c<q.cells[r].length;c++){
   int x=(int)Math.round(q.x+c*q.pitch),y=(int)Math.round(q.y+r*q.pitch);
   double best=999;for(String k:new String[]{"R","G","B","Y","P","H","V","T","L"})best=Math.min(best,sparse(b,x,y,q.pitch,templates.get(k)));
   if(best<22){score+=22-best;active++;}
  }return active<4?0:score*Math.sqrt(q.pitch/74.4);
 }
 Grid classify(Bitmap b,Grid g){
  Grid q=new Grid(g.x,g.y,g.cells.length,g.cells[0].length);q.pitch=g.pitch;
  int half=(int)Math.round(g.pitch*.403);
  for(int r=0;r<q.cells.length;r++)for(int c=0;c<q.cells[r].length;c++){
   int x=(int)Math.round(q.x+c*q.pitch),y=(int)Math.round(q.y+r*q.pitch);
   if(x-half<0||x+half>=691||y-half<350||y+half>1320){q.cells[r][c]='?';continue;}
   Bitmap p=patch(b,x-half,y-half,half*2,half*2);double min=999;String k="?";
   for(String t:tileKeys){double d=dist(p,templates.get(t));if(d<min){min=d;k=t;}}p.recycle();
   char ch=min<23?(k.equals("X2")?'2':k.charAt(0)):'?';
   if(ch=='T'&&q.pitch>=60&&chainHint(b,x,y))ch='Z';
   if(ch=='?'||ch=='Q'){if(frogHint(b,x,y,q.pitch))ch='A';}
   if(ch=='?')ch=colorHint(b,x,y,q.pitch);
   if(ch=='?'&&q.pitch>=55)ch=obstacleHint(b,x,y);
   if(ch=='?'&&holeHint(b,x,y,q.pitch))ch='#';
   q.cells[r][c]=ch;if(ch!='?'&&ch!='#')q.known++;if(Solver.movable(ch)){q.active++;q.quality+=35-min;}
  }return q;
 }
 Grid detect(Bitmap b){
  Grid best=null;
  if(cachedGeometry!=null&&!recalibrate&&++frames%16!=0){best=classify(b,cachedGeometry);if(best.active<4)best=null;}
  if(best==null){
   recalibrate=false;
   // Standard pitch first, then alternative sizes and phases.
   ArrayList<Grid> shortlist=new ArrayList<>();
   for(double pitch:new double[]{74.4,48,54,60,66,70,78,82,88,94,100,106,112}){
    for(int ix=0;ix<4;ix++)for(int iy=0;iy<4;iy++){
     Grid g=lattice(pitch,345.5+ix*pitch/4,841+iy*pitch/4);if(g==null)continue;g.quality=quick(b,g);
     shortlist.add(g);shortlist.sort((a,z)->Double.compare(z.quality,a.quality));if(shortlist.size()>6)shortlist.remove(6);
    }
   }
   for(Grid coarse:shortlist){
    for(int dp=-2;dp<=2;dp+=2)for(int dx=-4;dx<=4;dx+=4)for(int dy=-4;dy<=4;dy+=4){
     Grid g=lattice(coarse.pitch+dp,coarse.x+dx,coarse.y+dy);if(g==null)continue;g.quality=quick(b,g);
     if(best==null||g.quality>best.quality)best=g;
    }
   }
   Grid standard=lattice(74.4,345.5,841);
   if(standard!=null){standard.quality=quick(b,standard);if(best==null||standard.quality>=best.quality*.88)best=standard;}
   if(best==null)return null;cachedGeometry=best;best=classify(b,best);
  }
  if(best.active<3)return null;
  int top=best.cells.length,bottom=-1,left=best.cells[0].length,right=-1;
  for(int r=0;r<best.cells.length;r++)for(int c=0;c<best.cells[r].length;c++)if(best.cells[r][c]!='?'&&best.cells[r][c]!='#'){top=Math.min(top,r);bottom=Math.max(bottom,r);left=Math.min(left,c);right=Math.max(right,c);}
  if(bottom<top)return null;
  Grid out=new Grid((int)Math.round(best.x+best.pitch*left),(int)Math.round(best.y+best.pitch*top),bottom-top+1,right-left+1);out.pitch=best.pitch;
  for(int r=top;r<=bottom;r++)for(int c=left;c<=right;c++)out.cells[r-top][c-left]=best.cells[r][c];
  out.known=best.known;out.active=best.active;return out;
 }
 boolean frogHint(Bitmap b,int x,int y,double pitch){
  int purple=0,white=0,dark=0,n=0;
  int rad=(int)(pitch*.34),step=Math.max(2,rad/5);
  for(int dy=-rad;dy<=rad;dy+=step)for(int dx=-rad;dx<=rad;dx+=step){
   int p=b.getPixel(x+dx,y+dy),r=Color.red(p),g=Color.green(p),z=Color.blue(p);n++;
   if(z>r+15&&r>g+18&&z>100)purple++;
   if(dy<0&&r>195&&g>195&&z>195)white++;
   if(dy<0&&r<85&&g<85&&z<100)dark++;
  }return purple>n*.25&&white>n*.035&&dark>=1;
 }
 boolean holeHint(Bitmap b,int x,int y,double pitch){
  int n=0,background=0,radius=(int)(pitch*.28),step=Math.max(3,radius/3);
  for(int dy=-radius;dy<=radius;dy+=step)for(int dx=-radius;dx<=radius;dx+=step){
   int p=b.getPixel(x+dx,y+dy),r=Color.red(p),g=Color.green(p),z=Color.blue(p);n++;
   if(r>g&&g>z*1.4&&r>100&&z<120)background++;
  }return background>n*.80;
 }
 char colorHint(Bitmap b,int x,int y,double pitch){
  int[] count=new int[3];int n=0;
  int radius=(int)(pitch*.24),step=Math.max(2,radius/4);
  for(int dy=-radius;dy<=radius;dy+=step)for(int dx=-radius;dx<=radius;dx+=step){
   int p=b.getPixel(x+dx,y+dy),r=Color.red(p),g=Color.green(p),z=Color.blue(p);n++;
   if(r>150&&r>g*1.65&&r>z*1.65)count[0]++;
   else if(g>100&&g>r*1.5&&g>z*1.5)count[1]++;
   else if(z>145&&z>r*1.7&&z>g*1.25&&g<155)count[2]++;
  }
  int k=0;for(int i=1;i<3;i++)if(count[i]>count[k])k=i;
  return count[k]>=n*.72?"RGB".charAt(k):'?';
 }
 boolean chainHint(Bitmap b,int x,int y){int gold=0;for(int d=-22;d<=22;d+=4){for(int off=-4;off<=4;off+=4){int p=b.getPixel(x+d,y+d+off),r=Color.red(p),g=Color.green(p),bl=Color.blue(p);if(r>150&&g>95&&g<r&&bl<85)gold++;}}return gold>=21;}
 char obstacleHint(Bitmap b,int x,int y){int purple=0,green=0,ice=0,yellow=0,flowers=0,navy=0,stone=0,n=0;for(int dy=-24;dy<=24;dy+=6)for(int dx=-24;dx<=24;dx+=6){int p=b.getPixel(x+dx,y+dy),r=Color.red(p),g=Color.green(p),bl=Color.blue(p);n++;if(r>140&&g>95&&bl>65&&r>=g&&g>=bl&&r-bl<100)stone++;if(bl>r+18&&bl>g+8&&r<115&&g<145&&bl<190)navy++;if(bl>r+15&&r>g+18&&bl>100)purple++;if(g>r+15&&g>bl+5&&g<150)green++;if(bl>180&&g>145&&r<140)ice++;if(r>200&&g>120&&bl<100)yellow++;if(r>180&&g>145&&bl>130&&r-bl<80)flowers++;}if(stone>n*.83)return 'W';if(navy>n*.40)return 'J';if(green>n*.23&&flowers>n*.15)return 'M';if(purple>n*.60)return 'Q';if(ice>n*.60)return 'F';if(yellow>n*.80)return 'F';return '?';}
 boolean homeButton(Bitmap b){
  int green=0,purple=0,nav=0,n=0;
  for(int y=1215;y<=1320;y+=5)for(int x=205;x<=480;x+=5){
   int p=b.getPixel(x,y),r=Color.red(p),g=Color.green(p),z=Color.blue(p);n++;
   if(g>95&&g>r*1.35&&g>z*1.45)green++;
  }
  for(int y=1200;y<=1340;y+=5)for(int x=180;x<=510;x+=5){
   int p=b.getPixel(x,y);if(Color.blue(p)>Color.green(p)*1.3&&Color.red(p)>60&&Color.blue(p)>120)purple++;
  }
  for(int y=1440;y<=1520;y+=10)for(int x=20;x<670;x+=10){
   int p=b.getPixel(x,y);if(Color.blue(p)>135&&Color.blue(p)>Color.red(p)*1.45&&Color.green(p)>65)nav++;
  }
  return green>n*.32&&purple>65&&nav>100;
 }
 boolean hud(Bitmap b){int n=0,m=0;for(int y=145;y<255;y+=10)for(int x=35;x<195;x+=10){int q=b.getPixel(x,y);if(Color.red(q)>185&&Color.green(q)>165&&Color.blue(q)>105&&Color.red(q)-Color.blue(q)>12)n++;}for(int y=145;y<255;y+=10)for(int x=495;x<655;x+=10){int q=b.getPixel(x,y);if(Color.red(q)>185&&Color.green(q)>165&&Color.blue(q)>105&&Color.red(q)-Color.blue(q)>12)m++;}return n>55&&m>55;}
 void tap(Bitmap b,int x,int y,int x2,int y2){if(!run||!inGame())return;Path p=new Path();p.moveTo(x*b.getWidth()/691f,y*b.getHeight()/1536f);p.lineTo(x2*b.getWidth()/691f,y2*b.getHeight()/1536f);boolean accepted=dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,180)).build(),new GestureResultCallback(){@Override public void onCancelled(GestureDescription g){if(pending!=null){failed.add(Arrays.toString(pending));pending=null;before=null;recalibrate=true;}}},h);if(!accepted&&pending!=null){failed.add(Arrays.toString(pending));pending=null;before=null;recalibrate=true;}}
 public void onInterrupt(){stop("Przerwano");}public void onDestroy(){h.removeCallbacksAndMessages(null);if(panel!=null)wm.removeView(panel);super.onDestroy();}
}
