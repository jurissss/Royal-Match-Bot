package pl.rmb;
import java.util.*;
public class Solver {
 static boolean color(char c){return "RGBY".indexOf(c)>=0;} static boolean power(char c){return "LPTHV".indexOf(c)>=0;}
 public static int[] best(char[][] b){int[] best=null;int max=0;for(int r=0;r<b.length;r++)for(int c=0;c<b[r].length;c++){char a=b[r][c];if(power(a)){int s=40+near(b,r,c)*30;if(s>max){max=s;best=new int[]{r,c,r,c};}}for(int[] d:new int[][]{{0,1},{1,0}}){int y=r+d[0],x=c+d[1];if(y>=b.length||x>=b[r].length)continue;char z=b[y][x];int s=0;if(power(a)&&power(z))s=(a=='L'||z=='L'?900:650);else if((a=='L'&&color(z))||(z=='L'&&color(a)))s=300;else if(color(a)&&color(z)&&a!=z){b[r][c]=z;b[y][x]=a;s=score(b,r,c)+score(b,y,x);b[r][c]=a;b[y][x]=z;}if(s>max){max=s;best=new int[]{r,c,y,x};}}}return best;}
 static int near(char[][] b,int r,int c){int n=0;for(int[] d:new int[][]{{1,0},{-1,0},{0,1},{0,-1}}){int y=r+d[0],x=c+d[1];if(y>=0&&y<b.length&&x>=0&&x<b[y].length&&"XOC".indexOf(b[y][x])>=0)n++;}return n;}
 static int score(char[][] b,int r,int c){char a=b[r][c];int h=1,v=1;for(int k=c-1;k>=0&&b[r][k]==a;k--)h++;for(int k=c+1;k<b[r].length&&b[r][k]==a;k++)h++;for(int k=r-1;k>=0&&b[k][c]==a;k--)v++;for(int k=r+1;k<b.length&&b[k][c]==a;k++)v++;int s=Math.max(h,v)>=5?500:h>=3&&v>=3?350:Math.max(h,v)==4?200:Math.max(h,v)==3?30:0;for(int y=r-1;y<=r;y++)for(int x=c-1;x<=c;x++)if(y>=0&&x>=0&&y+1<b.length&&x+1<b[r].length&&b[y][x]==a&&b[y+1][x]==a&&b[y][x+1]==a&&b[y+1][x+1]==a)s=Math.max(s,250);return s==0?0:s+near(b,r,c)*150+r;}
}
