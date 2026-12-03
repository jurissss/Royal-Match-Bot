package pl.rmb;
import android.accessibilityservice.*;import android.view.accessibility.*;import android.graphics.*;import android.os.*;import android.view.*;import android.widget.*;import java.util.*;
public class Bot extends AccessibilityService {
 Handler h=new Handler(Looper.getMainLooper()); WindowManager wm; TextView panel; boolean run=false,busy=false; String pkg=""; int spent=0; String last=""; int stable=0; int unknown=0; int gridY=469,gridX=48,gridRows=11,gridCols=9; final Set<String> failed=new HashSet<>(); int[] pending=null; long sentAt=0; Grid before=null; int predicted=0; boolean deferredMove=false; int deferredCount=0; static final String GAME="com.dreamgames.royalmatch"; Map<String,Bitmap> templates=new HashMap<>();
 public void onServiceConnected(){spent=getSharedPreferences("state",0).getBoolean("paid",false)?1900:0;wm=getSystemService(WindowManager.class);try{for(String f:getAssets().list(""))if(f.endsWith(".png"))templates.put(f.replace(".png",""),BitmapFactory.decodeStream(getAssets().open(f)));}catch(Exception e){} h.post(loop);}
 String activePackage(){AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null)return "";try{return root.getPackageName()==null?"":root.getPackageName().toString();}finally{root.recycle();}}
 boolean inGame(){return GAME.equals(activePackage());}
 void syncWindow(){String current=activePackage();if(current.isEmpty()||current.equals(getPackageName()))return;if(!current.equals(pkg)){pkg=current;last="";stable=0;unknown=0;failed.clear();pending=null;before=null;deferredCount=0;}if(GAME.equals(pkg)){if(panel==null)show();}else if(panel!=null){wm.removeView(panel);panel=null;}}
 public void onAccessibilityEvent(AccessibilityEvent e){syncWindow();}
 void show(){panel=new TextView(this);panel.setText(run?"STOP • Wznowiono":"BOT START");panel.setTextColor(-1);panel.setBackgroundColor(0xff174b70);panel.setPadding(16,12,16,12);WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;p.y=5;wm.addView(panel,p);panel.setOnClickListener(v->{run=!run;last="";stable=0;unknown=0;failed.clear();pending=null;before=null;deferredCount=0;panel.setText(run?"BOT STOP":"BOT START");});}
 boolean cfg(String k){return getSharedPreferences("cfg",0).getBoolean(k,true);}
 Runnable loop=new Runnable(){public void run(){syncWindow();if(run&&!busy&&inGame()){busy=true;takeScreenshot(0,getMainExecutor(),new TakeScreenshotCallback(){public void onSuccess(ScreenshotResult s){try{Bitmap b=Bitmap.wrapHardwareBuffer(s.getHardwareBuffer(),s.getColorSpace());if(b!=null){Bitmap copy=b.copy(Bitmap.Config.ARGB_8888,false);b.recycle();if(run&&inGame())process(copy);copy.recycle();}}catch(Exception e){status("Błąd obrazu: "+e.getClass().getSimpleName());}finally{s.getHardwareBuffer().close();busy=false;}}public void onFailure(int e){busy=false;status("Błąd zrzutu: "+e);}});}h.postDelayed(this,1400);}};
 void status(String msg){if(panel!=null)panel.setText((run?"STOP • ":"START • ")+msg);}
 void stop(String msg){run=false;if(panel!=null)panel.setText("START • "+msg);}
 Bitmap patch(Bitmap b,int x,int y,int w,int ht){Bitmap crop=Bitmap.createBitmap(b,x,y,w,ht);Bitmap scaled=Bitmap.createScaledBitmap(crop,32,32,true);if(crop!=scaled&&crop!=b)crop.recycle();return scaled;}
 double dist(Bitmap a,Bitmap b){if(b==null)return 999;double d=0;for(int y=0;y<32;y+=2)for(int x=0;x<32;x+=2){int u=a.getPixel(x,y),v=b.getPixel(x,y);d+=Math.abs(Color.red(u)-Color.red(v))+Math.abs(Color.green(u)-Color.green(v))+Math.abs(Color.blue(u)-Color.blue(v));}return d/768;}
 boolean match(Bitmap b,String key,int x,int y,int w,int ht){Bitmap p=patch(b,x,y,w,ht);try{return dist(p,templates.get(key))<19;}finally{p.recycle();}}
 void process(Bitmap src){if(Math.abs(src.getWidth()/(double)src.getHeight()-691.0/1536)>0.025){stop("Proporcje ekranu");return;}Bitmap b=Bitmap.createScaledBitmap(src,691,1536,true);try{if(match(b,"pay",120,770,450,150)){if(false && cfg("auto")&&cfg("coins")&&spent==0){spent=1900;getSharedPreferences("state",0).edit().putBoolean("paid",true).apply();tap(src,345,840,345,840);}else stop("Limit monet / decyzja");return;}if(match(b,"win",160,955,370,145)){if(cfg("auto")&&cfg("next")){spent=0;getSharedPreferences("state",0).edit().remove("paid").apply();tap(src,345,1030,345,1030);}else stop("Wygrana");return;}if(match(b,"play",160,970,370,130)){if(cfg("auto")&&cfg("next"))tap(src,345,1030,345,1030);else stop("Start poziomu");return;}if(match(b,"home",210,1220,265,100)){if(cfg("auto")&&cfg("next"))tap(src,345,1270,345,1270);else stop("Menu");return;}if(match(b,"event",120,165,440,55)){stop("Wydarzenie — ręcznie");return;}if(!hud(b)){last="";stable=0;pending=null;failed.clear();status("Szukam planszy");return;}
 Grid grid=detect(b);if(grid==null){status("Nie znaleziono siatki");return;}
 char[][] board=grid.cells;gridX=grid.x;gridY=grid.y;gridRows=board.length;gridCols=board[0].length;
 String now=gridX+":"+gridY+":"+gridRows+":"+gridCols+":"+Arrays.deepToString(board);
 if(!now.equals(last)){if(pending!=null&&before!=null){if(cfg("compare"))compare(before,grid,predicted);deferredCount=deferredMove?deferredCount+1:0;}before=null;last=now;stable=0;pending=null;failed.clear();status("Siatka "+gridCols+"x"+gridRows+" • pola "+grid.known);return;}
 if(stable<1000)stable++;if(stable<1)return;
 if(pending!=null){if(SystemClock.elapsedRealtime()-sentAt<Strategy.get(getSharedPreferences("cfg",0),6)*1000L){status("Czekam na efekt");return;}failed.add(Arrays.toString(pending));pending=null;}
 android.content.SharedPreferences prefs=getSharedPreferences("cfg",0);
 Solver.damage=Strategy.get(prefs,0);Solver.combine=Strategy.get(prefs,1);Solver.createWeight=Strategy.get(prefs,2);Solver.forecast=Strategy.get(prefs,3);Solver.depth=Strategy.get(prefs,4);Solver.delayLimit=Strategy.get(prefs,5);Solver.deferred=deferredCount;Solver.adaptive=cfg("adaptive");
 int[] m=Solver.best(board,15,failed);
 if(m==null){status("Brak pewnego ruchu • "+grid.known+" • pominięte "+failed.size());return;}
 status(gridCols+"x"+gridRows+" • pola "+grid.known+" • "+Solver.reason);
 if(!cfg("auto")){panel.setText("STOP • R"+(m[0]+1)+" K"+(m[1]+1)+" → R"+(m[2]+1)+" K"+(m[3]+1));return;}
 before=grid;predicted=Solver.predictedTargets;deferredMove=Solver.hasCombo(board)&&!Solver.isCombo(board,m);pending=m;sentAt=SystemClock.elapsedRealtime();
 tap(src,(int)Math.round(gridX+74.4*m[1]),(int)Math.round(gridY+74.4*m[0]),(int)Math.round(gridX+74.4*m[3]),(int)Math.round(gridY+74.4*m[2]));
 }finally{if(b!=src)b.recycle();}}
 void compare(Grid prev,Grid next,int estimate){if(prev.x!=next.x||prev.y!=next.y||prev.cells.length!=next.cells.length||prev.cells[0].length!=next.cells[0].length)return;int changed=0,visible=0;for(int r=0;r<prev.cells.length;r++)for(int c=0;c<prev.cells[r].length;c++){char a=prev.cells[r][c],z=next.cells[r][c];if(Solver.obstacle(a)&&z!=a&&z!='?')changed++;if(a!='?'&&z!='?'&&a!=z)visible++;}getSharedPreferences("cfg",0).edit().putString("lastComparison","Ostatni ruch: przewidywane trafienia "+estimate+"; widoczne zmiany przeszkód "+changed+"; zmienione pola "+visible+" (szacunek)").apply();}
 static class Grid {int x,y,known,active;double quality;char[][] cells;Grid(int x,int y,int rows,int cols){this.x=x;this.y=y;cells=new char[rows][cols];}}
 Grid detect(Bitmap b){
  Grid best=null;
  // Known tile pitch; search centered layouts with different row and column counts.
  for(int parityY=0;parityY<2;parityY++)for(int parityX=0;parityX<2;parityX++){
   int rows=parityY==0?11:12,cols=parityX==0?9:8;
   int x0=(int)Math.round(345.5-(cols-1)*74.4/2),y0=(int)Math.round(841-(rows-1)*74.4/2);
   Grid q=new Grid(x0,y0,rows,cols);
   for(int r=0;r<rows;r++)for(int c=0;c<cols;c++){
    int x=(int)Math.round(x0+74.4*c),y=(int)Math.round(y0+74.4*r);
    if(x<30||x+30>=691||y<360||y+30>1320){q.cells[r][c]='?';continue;}
    Bitmap p=patch(b,x-30,y-30,60,60);double min=999;String k="?";
    for(String t:new String[]{"R","G","B","Y","L","P","T","H","V","X","X2","O","C"}){double d=dist(p,templates.get(t));if(d<min){min=d;k=t;}}
    p.recycle();char ch=min<23?k.charAt(0):'?';
    char hint=obstacleHint(b,x,y);
    if(ch=='T'&&chainHint(b,x,y))ch='Z';
    if(ch=='?')ch=hint;
    q.cells[r][c]=ch;if(ch!='?')q.known++;if(Solver.movable(ch)){q.active++;q.quality+=35-min;}
   }
   if(q.active>0&&(best==null||q.quality>best.quality))best=q;
  }
  if(best==null)return null;
  int top=best.cells.length,bottom=-1,left=best.cells[0].length,right=-1;
  for(int r=0;r<best.cells.length;r++)for(int c=0;c<best.cells[r].length;c++)if(best.cells[r][c]!='?'){top=Math.min(top,r);bottom=Math.max(bottom,r);left=Math.min(left,c);right=Math.max(right,c);}
  if(bottom<top)return null;
  Grid out=new Grid((int)Math.round(best.x+74.4*left),(int)Math.round(best.y+74.4*top),bottom-top+1,right-left+1);
  for(int r=top;r<=bottom;r++)for(int c=left;c<=right;c++)out.cells[r-top][c-left]=best.cells[r][c];
  out.known=best.known;out.active=best.active;return out;
 }
 boolean chainHint(Bitmap b,int x,int y){int gold=0;for(int d=-22;d<=22;d+=4){for(int off=-4;off<=4;off+=4){int p=b.getPixel(x+d,y+d+off),r=Color.red(p),g=Color.green(p),bl=Color.blue(p);if(r>150&&g>95&&g<r&&bl<85)gold++;}}return gold>=21;}
 char obstacleHint(Bitmap b,int x,int y){int purple=0,green=0,ice=0,yellow=0,flowers=0,navy=0,stone=0,n=0;for(int dy=-24;dy<=24;dy+=6)for(int dx=-24;dx<=24;dx+=6){int p=b.getPixel(x+dx,y+dy),r=Color.red(p),g=Color.green(p),bl=Color.blue(p);n++;if(r>140&&g>95&&bl>65&&r>=g&&g>=bl&&r-bl<100)stone++;if(bl>r+18&&bl>g+8&&r<115&&g<145&&bl<190)navy++;if(bl>r+15&&r>g+18&&bl>100)purple++;if(g>r+15&&g>bl+5&&g<150)green++;if(bl>180&&g>145&&r<140)ice++;if(r>200&&g>120&&bl<100)yellow++;if(r>180&&g>145&&bl>130&&r-bl<80)flowers++;}if(stone>n*.83)return 'W';if(navy>n*.40)return 'J';if(green>n*.23&&flowers>n*.15)return 'M';if(purple>n*.60)return 'Q';if(ice>n*.60)return 'F';if(yellow>n*.80)return 'F';return '?';}
 boolean hud(Bitmap b){int n=0,m=0;for(int y=145;y<255;y+=10)for(int x=35;x<195;x+=10){int q=b.getPixel(x,y);if(Color.red(q)>185&&Color.green(q)>165&&Color.blue(q)>105&&Color.red(q)-Color.blue(q)>12)n++;}for(int y=145;y<255;y+=10)for(int x=495;x<655;x+=10){int q=b.getPixel(x,y);if(Color.red(q)>185&&Color.green(q)>165&&Color.blue(q)>105&&Color.red(q)-Color.blue(q)>12)m++;}return n>55&&m>55;}
 void tap(Bitmap b,int x,int y,int x2,int y2){if(!run||!inGame())return;Path p=new Path();p.moveTo(x*b.getWidth()/691f,y*b.getHeight()/1536f);p.lineTo(x2*b.getWidth()/691f,y2*b.getHeight()/1536f);dispatchGesture(new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(p,0,180)).build(),null,null);}
 public void onInterrupt(){stop("Przerwano");}public void onDestroy(){h.removeCallbacksAndMessages(null);if(panel!=null)wm.removeView(panel);super.onDestroy();}
}
