package pl.rmb;
import android.app.*;import android.os.*;import android.content.*;import android.provider.Settings;import android.widget.*;
public class Main extends Activity {
 public void onCreate(Bundle b){super.onCreate(b);
 SharedPreferences p=getSharedPreferences("cfg",0);
 ScrollView scroll=new ScrollView(this);LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(24,40,24,40);scroll.addView(l);setContentView(scroll);
 TextView t=new TextView(this);t.setText("Royal Match Bot 2.1\nUstawienia zapisują się automatycznie. Wróć do gry, aby wznowić działanie.");t.setTextSize(20);l.addView(t);
 Button a=new Button(this);a.setText("Ustawienia dostępności");l.addView(a);a.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
 for(String[] s:new String[][]{{"auto","Tryb automatyczny"},{"coins","Monety: maks. 1900 (zakup nadal zablokowany)"},{"next","Kolejne poziomy"},{"retry","Ponawianie (eksperymentalne)"},{"events","Wydarzenia (ręcznie)"}})check(l,p,s[0],s[1]);
 TextView header=new TextView(this);header.setText("Strategia rozgrywki");header.setTextSize(22);l.addView(header);
 SeekBar[] bars=new SeekBar[7];for(int i=0;i<7;i++){final int k=i;TextView label=new TextView(this);label.setText(Strategy.label(i,Strategy.get(p,i)));l.addView(label);SeekBar bar=new SeekBar(this);bars[i]=bar;bar.setMax(Strategy.MAX[i]-Strategy.MIN[i]);bar.setProgress(Strategy.get(p,i)-Strategy.MIN[i]);l.addView(bar);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar s,int v,boolean user){int n=v+Strategy.MIN[k];label.setText(Strategy.label(k,n));p.edit().putInt(Strategy.KEYS[k],n).apply();}public void onStartTrackingTouch(SeekBar s){}public void onStopTrackingTouch(SeekBar s){}});}
 CheckBox adaptive=check(l,p,"adaptive","Strategia adaptacyjna (liczba przeszkód)");CheckBox compare=check(l,p,"compare","Porównuj przewidywane trafienia ze zmianami obrazu");
 Button reset=new Button(this);reset.setText("Przywróć domyślną strategię");l.addView(reset);reset.setOnClickListener(v->{for(int i=0;i<7;i++)bars[i].setProgress(Strategy.DEFAULTS[i]-Strategy.MIN[i]);adaptive.setChecked(true);compare.setChecked(true);});
 CheckBox superBall=new CheckBox(this);superBall.setText("Superkula aktywna (ustaw ręcznie)");superBall.setChecked(p.getBoolean("superBall",false));l.addView(superBall);superBall.setOnCheckedChangeListener((v,x)->p.edit().putBoolean("superBall",x).apply());TextView diagnostics=new TextView(this);diagnostics.setText(p.getString("lastAnalysis","Brak analizy"));l.addView(diagnostics);TextView stats=new TextView(this);stats.setText(p.getString("lastComparison","Brak porównania ruchu"));l.addView(stats);
 }
 CheckBox check(LinearLayout l,SharedPreferences p,String key,String title){CheckBox c=new CheckBox(this);c.setText(title);c.setChecked(p.getBoolean(key,true));l.addView(c);c.setOnCheckedChangeListener((v,x)->p.edit().putBoolean(key,x).apply());return c;}
}
