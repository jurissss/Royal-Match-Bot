package pl.rmb;
import java.util.*;
public class Solver {
 static final int[][] D={{1,0},{-1,0},{0,1},{0,-1}};
 static boolean color(char c){return "RGBY".indexOf(c)>=0;}
 static boolean power(char c){return "LPTHV".indexOf(c)>=0;}
 static boolean movable(char c){return color(c)||power(c);}
 static boolean obstacle(char c){return "XOCQF".indexOf(c)>=0;}
 static boolean inside(char[][] b,int r,int c){return r>=0&&r<b.length&&c>=0&&c<b[r].length;}
 static char[][] copy(char[][] b){char[][] n=new char[b.length][];for(int i=0;i<b.length;i++)n[i]=b[i].clone();return n;}
 static class Move {int r,c,y,x;double value;char[][] next;Move(int r,int c,int y,int x){this.r=r;this.c=c;this.y=y;this.x=x;}}
 static String reason="";static int candidates=0;
 public static int[] best(char[][] b){List<Move> moves=generate(b);candidates=moves.size();if(moves.isEmpty()){reason="brak ruchu";return null;}Move best=null;double high=-1e9;for(Move m:moves.subList(0,Math.min(14,moves.size()))){double v=m.value+0.78*future(m.next,2);if(v>high){high=v;best=m;}}reason=(best.r==best.y&&best.c==best.x?"aktywacja":power(b[best.r][best.c])&&power(b[best.y][best.x])?"kombinacja":"plan 3 ruchów")+" "+Math.round(high);return new int[]{best.r,best.c,best.y,best.x};}
 static double future(char[][] b,int depth){if(depth==0)return 0;List<Move> ms=generate(b);double max=0;for(Move m:ms.subList(0,Math.min(5,ms.size())))max=Math.max(max,m.value+(depth>1?0.65*future(m.next,depth-1):0));return max;}
 static List<Move> generate(char[][] b){List<Move> out=new ArrayList<>();for(int r=0;r<b.length;r++)for(int c=0;c<b[r].length;c++){char a=b[r][c];if(!movable(a))continue;if(power(a))add(b,out,new Move(r,c,r,c));for(int[] d:new int[][]{{0,1},{1,0}}){int y=r+d[0],x=c+d[1];if(inside(b,y,x)&&movable(b[y][x])&&a!=b[y][x]||inside(b,y,x)&&power(a)&&power(b[y][x]))add(b,out,new Move(r,c,y,x));}}out.sort((a,z)->Double.compare(z.value,a.value));return out;}
 static void add(char[][] b,List<Move> out,Move m){char a=b[m.r][m.c],z=b[m.y][m.x];boolean tap=m.r==m.y&&m.c==m.x;char[][] n=copy(b);boolean[][] hit=new boolean[b.length][b[0].length];double value=0;char create=0;
 if(power(a)&&power(z)&&!tap){value=a=='L'&&z=='L'?1400:a=='L'||z=='L'?1050:550;blast(n,hit,m.r,m.c,a,z);blast(n,hit,m.y,m.x,z,a);if(a=='L'||z=='L'){for(int r=0;r<n.length;r++)for(int c=0;c<n[r].length;c++)if(movable(n[r][c])||obstacle(n[r][c]))hit[r][c]=true;}}
 else if(tap&&power(a)){if(a=='L')return;value=45;blast(n,hit,m.r,m.c,a,'?');}
 else if(!tap&&(power(a)||power(z))){char p=power(a)?a:z, other=power(a)?z:a;if(!color(other))return;int r=power(a)?m.y:m.r,c=power(a)?m.x:m.c;value=p=='L'?75:45;mark(hit,m.r,m.c);mark(hit,m.y,m.x);blast(n,hit,r,c,p,other);}
 else if(!tap&&color(a)&&color(z)){n[m.r][m.c]=z;n[m.y][m.x]=a;char p=matches(n,hit,m.r,m.c),q=matches(n,hit,m.y,m.x);if(p==0&&q==0)return;create=rank(p)>=rank(q)?p:q;value=30+rank(create)*45;}
 else return;
 boolean[][] expanded=new boolean[b.length][b[0].length];for(int it=0;it<4;it++){boolean changed=false;for(int r=0;r<n.length;r++)for(int c=0;c<n[r].length;c++)if(hit[r][c]&&!expanded[r][c]&&power(n[r][c])&&n[r][c]!='L'){expanded[r][c]=true;blast(n,hit,r,c,n[r][c],'?');changed=true;}if(!changed)break;}
 Set<Integer> goals=new HashSet<>();for(int r=0;r<n.length;r++)for(int c=0;c<n[r].length;c++)if(hit[r][c]){if(obstacle(n[r][c]))goals.add(r*100+c);if(movable(n[r][c])){value+=5;for(int[] d:D){int y=r+d[0],x=c+d[1];if(inside(n,y,x)&&obstacle(n[y][x]))goals.add(y*100+x);}n[r][c]='.';}}
 value+=goals.size()*30; if(power(create))n[m.y][m.x]=create;
 gravity(n);value+=potential(n)-potential(b);m.value=value;m.next=n;out.add(m);}
 static int rank(char p){return p=='L'?9:p=='T'?6:p=='P'?4:p=='H'||p=='V'?3:0;}
 static char matches(char[][] b,boolean[][] hit,int r,int c){char a=b[r][c];if(!color(a))return 0;int l=c,h=c,t=r,v=r;while(l>0&&b[r][l-1]==a)l--;while(h+1<b[r].length&&b[r][h+1]==a)h++;while(t>0&&b[t-1][c]==a)t--;while(v+1<b.length&&b[v+1][c]==a)v++;int w=h-l+1,k=v-t+1;char p=0;boolean any=false;if(w>=3){any=true;for(int x=l;x<=h;x++)hit[r][x]=true;}if(k>=3){any=true;for(int y=t;y<=v;y++)hit[y][c]=true;}if(w>=5||k>=5)p='L';else if(w>=3&&k>=3)p='T';else if(w==4)p='H';else if(k==4)p='V';for(int y=r-1;y<=r;y++)for(int x=c-1;x<=c;x++)if(inside(b,y,x)&&inside(b,y+1,x+1)&&b[y][x]==a&&b[y+1][x]==a&&b[y][x+1]==a&&b[y+1][x+1]==a){any=true;mark(hit,y,x);mark(hit,y+1,x);mark(hit,y,x+1);mark(hit,y+1,x+1);if(rank(p)<rank('P'))p='P';}return any?(p==0?'m':p):0;}
 static void mark(boolean[][] h,int r,int c){if(r>=0&&r<h.length&&c>=0&&c<h[r].length)h[r][c]=true;}
 static void blast(char[][] b,boolean[][] hit,int r,int c,char p,char other){mark(hit,r,c);for(int y=0;y<b.length;y++)for(int x=0;x<b[y].length;x++){boolean yes=p=='H'&&y==r||p=='V'&&x==c||p=='T'&&Math.abs(y-r)<=2&&Math.abs(x-c)<=2||p=='P'&&Math.abs(y-r)+Math.abs(x-c)<=1||p=='L'&&color(other)&&b[y][x]==other;if(yes)mark(hit,y,x);}if(p=='P'){int dist=999,by=-1,bx=-1;for(int y=0;y<b.length;y++)for(int x=0;x<b[y].length;x++)if(obstacle(b[y][x])&&!hit[y][x]&&Math.abs(y-r)+Math.abs(x-c)<dist){dist=Math.abs(y-r)+Math.abs(x-c);by=y;bx=x;}mark(hit,by,bx);}}
 static void gravity(char[][] b){for(int c=0;c<b[0].length;c++){int end=b.length-1;while(end>=0){if(!movable(b[end][c])&&b[end][c]!='.'){end--;continue;}int start=end;while(start>=0&&(movable(b[start][c])||b[start][c]=='.'))start--;int write=end;for(int r=end;r>start;r--)if(movable(b[r][c]))b[write--][c]=b[r][c];while(write>start)b[write--][c]='.';end=start;}}}
 static double potential(char[][] b){double total=0;for(int r=0;r<b.length;r++)for(int c=0;c<b[r].length;c++)if(b[r][c]=='L'){double max=0;for(int y=0;y<b.length;y++)for(int x=0;x<b[y].length;x++)if(power(b[y][x])&&(y!=r||x!=c)){int d=Math.abs(y-r)+Math.abs(x-c);max=Math.max(max,(b[y][x]=='L'?380:300)/(double)d);}total+=max+65;}return total;}
}
