package pl.rmb;
import android.view.accessibility.AccessibilityNodeInfo;
import android.graphics.Rect;
import java.util.*;
import java.util.regex.*;
final class HudReader {
 static final class State {int moves=-1; final Map<Character,Integer> goals=new HashMap<>();}
 static final Pattern MOVES=Pattern.compile("(?iu)(?:ruchy|ruchów|moves(?: left)?)\\s*[: ]*([0-9]{1,3})");
 static final Pattern GOAL=Pattern.compile("(?iu)(żab[ay]?|frogs?|skrzyni[ae]|crates?|kamieni[ae]|stones?)\\s*[: ]*([0-9]{1,3})");
 static State read(AccessibilityNodeInfo root,int width,int height){
  State out=new State();if(root==null)return out;
  ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();q.add(root);
  int seen=0;while(!q.isEmpty()&&seen++<500){
   AccessibilityNodeInfo node=q.remove();try{
    Rect r=new Rect();node.getBoundsInScreen(r);
    String t=(node.getText()==null?"":node.getText().toString())+" "+(node.getContentDescription()==null?"":node.getContentDescription().toString());
    if(r.top<height*.22){Matcher m=MOVES.matcher(t);if(m.find()){int v=Integer.parseInt(m.group(1));if(v<=100)out.moves=v;}
     if(out.moves<0&&r.centerX()>width*.72&&r.centerY()>height*.08&&r.centerY()<height*.17&&t.trim().matches("[0-9]{1,2}"))out.moves=Integer.parseInt(t.trim());
     Matcher a=GOAL.matcher(t);while(a.find()){String k=a.group(1).toLowerCase(Locale.ROOT);char ch=k.startsWith("ż")||k.startsWith("frog")?'A':k.startsWith("sk")||k.startsWith("crate")?'X':'W';out.goals.put(ch,Integer.parseInt(a.group(2)));}
    }
    for(int i=0;i<node.getChildCount();i++){AccessibilityNodeInfo c=node.getChild(i);if(c!=null)q.add(c);}
   }finally{node.recycle();}
  }while(!q.isEmpty())q.remove().recycle();return out;
 }
}
