package pl.rmb;
import android.content.SharedPreferences;
final class Strategy {
 static final String[] KEYS={"damage","combo","create","future","depth","delay","wait"};
 static final String[] LABELS={"Niszczenie przeszkód","Łączenie wspomagaczy","Tworzenie wspomagaczy","Waga przewidywania","Głębokość analizy","Maks. odkładanie kombinacji","Oczekiwanie na efekt"};
 static final int[] DEFAULTS={90,65,25,75,2,2,6},MIN={0,0,0,0,2,0,3},MAX={100,100,100,100,2,5,15};
 static int get(SharedPreferences p,int i){return Math.max(MIN[i],Math.min(MAX[i],p.getInt(KEYS[i],DEFAULTS[i])));}
 static String label(int i,int v){return LABELS[i]+": "+v+(i<4?"%":i==6?" s":"");}
}
