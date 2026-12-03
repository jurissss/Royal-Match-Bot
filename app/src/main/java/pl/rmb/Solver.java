package pl.rmb;
import java.util.*;
public class Solver {
 static final int[][] D={{1,0},{-1,0},{0,1},{0,-1}};
 static boolean color(char c){return "RGBY".indexOf(c)>=0;}
 static boolean power(char c){return "LSPTHV".indexOf(c)>=0;} static boolean ball(char c){return c=='L'||c=='S';} static boolean superMode=false; static Map<Character,Integer> goals=Collections.emptyMap();
 static boolean movable(char c){return color(c)||power(c);}
 static boolean obstacle(char c){return "X2OCQFJMWZ".indexOf(c)>=0;} static boolean falling(char c){return c=='A';} static boolean falls(char c){return movable(c)||falling(c);}
 static boolean inside(char[][] b,int r,int c){return r>=0&&r<b.length&&c>=0&&c<b[r].length;}
 static char[][] copy(char[][] b){char[][] n=new char[b.length][];for(int i=0;i<b.length;i++)n[i]=b[i].clone();return n;}
 static class Move {int r,c,y,x;double value;int destroyed,targets;boolean combination;char[][] next;Move(int r,int c,int y,int x){this.r=r;this.c=c;this.y=y;this.x=x;}}
 static String reason="";static int candidates=0; static int remaining=15; static double goalWeight=30; static int damage=90,combine=65,createWeight=25,forecast=30,depth=3,delayLimit=2,deferred=0;static boolean adaptive=true;static int predictedTargets=0;static long deadline;static double discount(){return forecast/100.0;}
 public static int[] best(char[][] b){return best(b,15);}
 public static int[] best(char[][] b,int movesLeft){return best(b,movesLeft,Collections.emptySet());}
 public static int[] best(char[][] b,int movesLeft,Set<String> excluded){remaining=movesLeft;deadline=System.nanoTime()+2000000000L;int obstacles=0;for(char[] row:b)for(char c:row)if(obstacle(c))obstacles++;goalWeight=5+damage*0.4;if(adaptive&&obstacles>0&&obstacles<=5)goalWeight*=1.35;if(adaptive&&remaining<=5)goalWeight*=1.3;
 List<Move> moves=generate(b);moves.removeIf(m->excluded.contains(Arrays.toString(new int[]{m.r,m.c,m.y,m.x})));candidates=moves.size();if(moves.isEmpty()){reason="brak ruchu";return null;}
 Move best=null,strong=null;double high=-1e9;for(Move m:moves)if(m.combination&&(strong==null||m.value>strong.value))strong=m;
 // Evaluate each first move and exactly one subsequent player move.
 for(Move m:moves){double v=m.value;if(remaining>1&&forecast>0)v+=discount()*future(m.next,1);if(v>high){high=v;best=m;}}
 if(strong!=null&&best!=null&&!best.combination&&deferred>=delayLimit&&strong.value>=high*.95)best=strong;
 if(best==null)return null;predictedTargets=best.targets;reason=(best.combination?"kombinacja":"ruch")+" zniszcz. "+best.destroyed+" • cele "+best.targets;return new int[]{best.r,best.c,best.y,best.x};}
 static double future(char[][] b,int d){if(d<=0)return 0;int old=remaining;remaining=Math.max(1,old-1);try{List<Move> ms=generate(b);double max=0;for(Move m:ms)max=Math.max(max,m.value);return max;}finally{remaining=old;}}
 static boolean isCombo(char[][] b,int[] m){return (m[0]!=m[2]||m[1]!=m[3])&&power(b[m[0]][m[1]])&&power(b[m[2]][m[3]]);}
 static boolean hasCombo(char[][] b){for(int r=0;r<b.length;r++)for(int c=0;c<b[r].length;c++)if(power(b[r][c])){if(inside(b,r+1,c)&&power(b[r+1][c]))return true;if(inside(b,r,c+1)&&power(b[r][c+1]))return true;}return false;}
 static List<Move> generate(char[][] b){List<Move> out=new ArrayList<>();for(int r=0;r<b.length;r++)for(int c=0;c<b[r].length;c++){char a=b[r][c];if(!movable(a))continue;if(power(a))add(b,out,new Move(r,c,r,c));for(int[] d:new int[][]{{0,1},{1,0}}){int y=r+d[0],x=c+d[1];if(inside(b,y,x)&&movable(b[y][x])&&(a!=b[y][x]||power(a)&&power(b[y][x]))){add(b,out,new Move(r,c,y,x));if(color(a)&&color(b[y][x])||power(a)&&power(b[y][x]))add(b,out,new Move(y,x,r,c));}}}out.sort((a,z)->Double.compare(z.value,a.value));return out;}
 static void add(char[][] b,List<Move> out,Move m){char a=b[m.r][m.c],z=b[m.y][m.x];boolean tap=m.r==m.y&&m.c==m.x;char[][] n=copy(b);boolean[][] hit=new boolean[b.length][b[0].length];double value=0;char create=0;
 if(power(a)&&power(z)&&!tap){mark(hit,m.r,m.c);mark(hit,m.y,m.x);combo(n,hit,m.y,m.x,a,z);n[m.r][m.c]='.';n[m.y][m.x]='.';m.combination=true;m.destroyed=2;value=2+combine*0.23;}
 else if(tap&&power(a)){if(ball(a))return;value=0;mark(hit,m.r,m.c);blast(n,hit,m.r,m.c,a,'?');n[m.r][m.c]='.';m.destroyed=1;value=2;}
 else if(!tap&&(power(a)||power(z))){char p=power(a)?a:z, other=power(a)?z:a;if(!color(other))return;int r=power(a)?m.y:m.r,c=power(a)?m.x:m.c;value=0;n[power(a)?m.r:m.y][power(a)?m.c:m.x]=other;n[r][c]='.';blast(n,hit,r,c,p,other);m.destroyed=1;value=2;}
 else if(!tap&&color(a)&&color(z)){n[m.r][m.c]=z;n[m.y][m.x]=a;char p=matches(n,hit,m.r,m.c),q=matches(n,hit,m.y,m.x);if(p==0&&q==0)return;create=rank(p)>=rank(q)?p:q;value=remaining<=1?0:creationValue(create);}
 else return;
 boolean[][] expanded=new boolean[b.length][b[0].length];for(int it=0;it<n.length*n[0].length;it++){boolean changed=false;for(int r=0;r<n.length;r++)for(int c=0;c<n[r].length;c++)if(hit[r][c]&&!expanded[r][c]&&power(n[r][c])){expanded[r][c]=true;blast(n,hit,r,c,n[r][c],ball(n[r][c])?mostColor(n):'?');changed=true;}if(!changed)break;}
 Set<Integer> goals=new HashSet<>();for(int r=0;r<n.length;r++)for(int c=0;c<n[r].length;c++)if(hit[r][c]){if(obstacle(n[r][c]))goals.add(r*b[0].length+c);if(movable(n[r][c])){m.destroyed++;value+=2;for(int[] d:D){int y=r+d[0],x=c+d[1];if(inside(n,y,x)&&obstacle(n[y][x])&&n[y][x]!='W'&&n[y][x]!='Z')goals.add(y*b[0].length+x);}n[r][c]='.';}}
 m.targets=goals.size();for(int id:goals)value+=targetWeight(n[id/b[0].length][id%b[0].length]);for(int id:goals){int r=id/b[0].length,c=id%b[0].length; n[r][c]=afterHit(n[r][c]);} if(power(create)){boolean destination=matchesCell(b,m,create);if(create=='L'&&superMode)create='S';int rr=destination?m.y:m.r,cc=destination?m.x:m.c;n[rr][cc]=create;}
 gravity(n);value+=cascade(n,m);frogTurn(b,n);value+=frogProgress(b,n);if(remaining>1)value+=0.18*discount()*(potential(n)-potential(b));m.value=value;m.next=n;out.add(m);}
 static double cascade(char[][] b,Move m){
  double value=0;int rows=b.length,cols=b[0].length;
  for(int round=0;round<12;round++){
   boolean[][] hit=new boolean[rows][cols];char[][] type=new char[rows][cols];boolean any=false;
   for(int r=0;r<rows;r++)for(int c=0;c<cols;c++)if(color(b[r][c])){type[r][c]=matches(b,hit,r,c);if(type[r][c]!=0)any=true;}
   if(!any)break;
   boolean[][] seen=new boolean[rows][cols];char[][] spawn=new char[rows][cols];
   for(int r=0;r<rows;r++)for(int c=0;c<cols;c++)if(hit[r][c]&&!seen[r][c]){
    ArrayDeque<int[]> queue=new ArrayDeque<>();queue.add(new int[]{r,c});seen[r][c]=true;int br=r,bc=c;char best=0;
    while(!queue.isEmpty()){int[] a=queue.remove();int y=a[0],x=a[1];if(rank(type[y][x])>rank(best)||(rank(type[y][x])==rank(best)&&y>br)){best=type[y][x];br=y;bc=x;}
     for(int[] d:D){int ny=y+d[0],nx=x+d[1];if(inside(b,ny,nx)&&hit[ny][nx]&&!seen[ny][nx]&&b[ny][nx]==b[y][x]){seen[ny][nx]=true;queue.add(new int[]{ny,nx});}}
    }
    if(power(best)){spawn[br][bc]=best;value+=creationValue(best)*.7;}
   }
   Set<Integer> goals=new HashSet<>();
   for(int r=0;r<rows;r++)for(int c=0;c<cols;c++)if(hit[r][c]){
    m.destroyed++;value+=2;for(int[] d:D){int y=r+d[0],x=c+d[1];if(inside(b,y,x)&&obstacle(b[y][x])&&b[y][x]!='W'&&b[y][x]!='Z')goals.add(y*cols+x);}b[r][c]='.';
   }
   for(int id:goals){int r=id/cols,c=id%cols;value+=targetWeight(b[r][c]);b[r][c]=afterHit(b[r][c]);}
   m.targets+=goals.size();
   for(int r=0;r<rows;r++)for(int c=0;c<cols;c++)if(power(spawn[r][c]))b[r][c]=spawn[r][c]=='L'&&superMode?'S':spawn[r][c];
   gravity(b);
  }return value;
 }
 static boolean matchesCell(char[][] b,Move m,char p){char[][] n=copy(b);char a=n[m.r][m.c];n[m.r][m.c]=n[m.y][m.x];n[m.y][m.x]=a;return matches(n,new boolean[n.length][n[0].length],m.y,m.x)==p;}
 static int creationValue(char p){return (p=='L'?80:p=='T'?40:p=='P'?24:p=='H'||p=='V'?16:0)*createWeight/100;}
 static boolean rocket(char p){return p=='H'||p=='V';}
 static char secondColor(char[][] b,char first){int best=-1;char out='?';for(char k:"RGBY".toCharArray())if(k!=first){int count=0;for(char[] row:b)for(char c:row)if(c==k)count++;if(count>best){best=count;out=k;}}return out;} static char mostColor(char[][] b){int[] counts=new int[4];String colors="RGBY";for(char[] row:b)for(char c:row){int i=colors.indexOf(c);if(i>=0)counts[i]++;}int best=0;for(int i=1;i<4;i++)if(counts[i]>counts[best])best=i;return colors.charAt(best);}
 static void area(boolean[][] hit,int r,int c,int radius){for(int y=r-radius;y<=r+radius;y++)for(int x=c-radius;x<=c+radius;x++)mark(hit,y,x);}
 static void cross(boolean[][] hit,int r,int c,int radius){for(int y=0;y<hit.length;y++)for(int x=0;x<hit[y].length;x++)if(Math.abs(y-r)<=radius||Math.abs(x-c)<=radius)hit[y][x]=true;}
 static void combo(char[][] b,boolean[][] hit,int r,int c,char a,char z){
  if(ball(a)&&ball(z)){for(int y=0;y<b.length;y++)for(int x=0;x<b[y].length;x++)if(movable(b[y][x])||obstacle(b[y][x]))mark(hit,y,x);return;}
  if(ball(a)||ball(z)){char p=ball(a)?z:a,k=mostColor(b);char second=(a=='S'||z=='S')?secondColor(b,k):'?';for(int y=0;y<b.length;y++)for(int x=0;x<b[y].length;x++)if(b[y][x]==k||b[y][x]==second){if(rocket(p))p=(x+y)%2==0?'H':'V';blast(b,hit,y,x,p,'?');}return;}
  if(a=='T'&&z=='T'){area(hit,r,c,4);return;}
  if((a=='T'&&rocket(z))||(z=='T'&&rocket(a))){cross(hit,r,c,1);return;}
  if(rocket(a)&&rocket(z)){cross(hit,r,c,0);return;}
  if(a=='P'||z=='P'){char p=a=='P'?z:a;area(hit,r,c,1);int count=p=='P'?3:1;for(int i=0;i<count;i++){int by=-1,bx=-1,best=999;for(int y=0;y<b.length;y++)for(int x=0;x<b[y].length;x++)if(obstacle(b[y][x])&&!hit[y][x]&&Math.abs(y-r)+Math.abs(x-c)<best){best=Math.abs(y-r)+Math.abs(x-c);by=y;bx=x;}if(by<0)break;if(p=='P')mark(hit,by,bx);else blast(b,hit,by,bx,p,'?');}return;}
  blast(b,hit,r,c,a,z);blast(b,hit,r,c,z,a);
 }
 static int rank(char p){return p=='L'?9:p=='T'?6:p=='P'?4:p=='H'||p=='V'?3:0;}
 static char matches(char[][] b,boolean[][] hit,int r,int c){char a=b[r][c];if(!color(a))return 0;int l=c,h=c,t=r,v=r;while(l>0&&b[r][l-1]==a)l--;while(h+1<b[r].length&&b[r][h+1]==a)h++;while(t>0&&b[t-1][c]==a)t--;while(v+1<b.length&&b[v+1][c]==a)v++;int w=h-l+1,k=v-t+1;char p=0;boolean any=false;if(w>=3){any=true;for(int x=l;x<=h;x++)hit[r][x]=true;}if(k>=3){any=true;for(int y=t;y<=v;y++)hit[y][c]=true;}if(w>=5||k>=5)p='L';else if(w>=3&&k>=3)p='T';else if(w==4)p='H';else if(k==4)p='V';for(int y=r-1;y<=r;y++)for(int x=c-1;x<=c;x++)if(inside(b,y,x)&&inside(b,y+1,x+1)&&b[y][x]==a&&b[y+1][x]==a&&b[y][x+1]==a&&b[y+1][x+1]==a){any=true;mark(hit,y,x);mark(hit,y+1,x);mark(hit,y,x+1);mark(hit,y+1,x+1);if(rank(p)<rank('P'))p='P';}return any?(p==0?'m':p):0;}
 static void mark(boolean[][] h,int r,int c){if(r>=0&&r<h.length&&c>=0&&c<h[r].length)h[r][c]=true;}
 static void blast(char[][] b,boolean[][] hit,int r,int c,char p,char other){mark(hit,r,c);for(int y=0;y<b.length;y++)for(int x=0;x<b[y].length;x++){boolean yes=p=='H'&&y==r||p=='V'&&x==c||p=='T'&&Math.abs(y-r)<=2&&Math.abs(x-c)<=2||p=='P'&&Math.abs(y-r)+Math.abs(x-c)<=1||ball(p)&&color(other)&&(b[y][x]==other||p=='S'&&b[y][x]==secondColor(b,other));if(yes)mark(hit,y,x);}if(p=='P'){int dist=999,by=-1,bx=-1;for(int y=0;y<b.length;y++)for(int x=0;x<b[y].length;x++)if(obstacle(b[y][x])&&!hit[y][x]&&Math.abs(y-r)+Math.abs(x-c)<dist){dist=Math.abs(y-r)+Math.abs(x-c);by=y;bx=x;}mark(hit,by,bx);}}
 static double targetWeight(char c){char k=c=='2'?'X':c;Integer count=goals.get(k);return goalWeight*(count==null?1:count==0?.25:1.6);}
 static char afterHit(char c){if(c=='Z')return 'T';if(c=='2')return 'X';if(c=='X'||c=='C'||c=='O'||c=='F')return '.';return '?';}
 static void frogTurn(char[][] before,char[][] after){
  for(int c=0;c<after[0].length;c++){
   int bottom=after.length-1;while(bottom>=0&&after[bottom][c]=='#')bottom--;
   if(bottom>=0&&after[bottom][c]=='A'){after[bottom][c]='.';gravity(after);}
   for(int r=1;r<after.length;r++)if(after[r][c]=='A'&&before[r][c]=='A'&&color(after[r-1][c])){after[r][c]=after[r-1][c];after[r-1][c]='A';}
  }
 }
 static double frogProgress(char[][] before,char[][] after){
  int count0=0,count1=0,sum0=0,sum1=0;
  for(int r=0;r<before.length;r++)for(int c=0;c<before[r].length;c++){if(falling(before[r][c])){count0++;sum0+=r;}if(falling(after[r][c])){count1++;sum1+=r;}}
  return (count0-count1)*targetWeight('A')+(sum1-sum0+(count0-count1)*before.length)*targetWeight('A')*.20;
 }
 static void gravity(char[][] b){for(int c=0;c<b[0].length;c++){int end=b.length-1;while(end>=0){if(!falls(b[end][c])&&b[end][c]!='.'){end--;continue;}int start=end;while(start>=0&&(falls(b[start][c])||b[start][c]=='.'))start--;int write=end;for(int r=end;r>start;r--)if(falls(b[r][c]))b[write--][c]=b[r][c];while(write>start)b[write--][c]='.';end=start;}}}
 static double potential(char[][] b){double total=0;for(int r=0;r<b.length;r++)for(int c=0;c<b[r].length;c++)if(ball(b[r][c])){double max=0;for(int y=0;y<b.length;y++)for(int x=0;x<b[y].length;x++)if(power(b[y][x])&&(y!=r||x!=c)){int d=Math.abs(y-r)+Math.abs(x-c);max=Math.max(max,(ball(b[y][x])?380:300)/(double)d);}total+=max+65;}return total;}
}
