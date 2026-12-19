package ru.viktor.spektr;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.Toast;
import java.util.*;
import java.text.SimpleDateFormat;

public class Main extends Activity {
 Board board;
 final android.widget.ImageView[] panels=new android.widget.ImageView[2];
 final java.util.concurrent.ExecutorService reader=java.util.concurrent.Executors.newSingleThreadExecutor();
 final Handler ui=new Handler(Looper.getMainLooper());
 String[] slides=new String[0];
 int index=0,front=-1,generation=0;boolean active;
 final Runnable advance=new Runnable(){public void run(){
  if(!active||slides.length==0)return;
  final int token=generation;
  final String file=slides[index];
  reader.execute(new Runnable(){public void run(){
   Bitmap frame=null;
   try(java.io.InputStream stream=getAssets().open(file)){
    BitmapFactory.Options opts=new BitmapFactory.Options();
    opts.inSampleSize=1;opts.inJustDecodeBounds=true;
    try(java.io.InputStream header=getAssets().open(file)){BitmapFactory.decodeStream(header,null,opts);}
    opts.inJustDecodeBounds=false;
    while(Math.max(opts.outWidth,opts.outHeight)/opts.inSampleSize>2200)opts.inSampleSize*=2;
    frame=BitmapFactory.decodeStream(stream,null,opts);
    if(frame==null)android.util.Log.w("MelSlides","Unable to decode "+file);
   }catch(Exception error){android.util.Log.e("MelSlides",file,error);}
   final Bitmap image=frame;
   ui.post(new Runnable(){public void run(){
    if(!active||token!=generation)return;
    index=(index+1)%slides.length;
    if(image!=null){android.util.Log.i("MelSlides","Loaded "+file+" "+image.getWidth());
     if(front<0){panels[0].setImageBitmap(image);front=0;}
     else{
      final android.widget.ImageView top=panels[1];
      top.setAlpha(0f);top.setImageBitmap(image);
      top.animate().alpha(1f).setDuration(1250).withEndAction(new Runnable(){public void run(){
       panels[0].setImageBitmap(image);top.setImageDrawable(null);top.setAlpha(0f);
      }}).start();
     }
    }
    ui.postDelayed(advance,image==null?3000:12000);
   }});
  }});
 }};
 protected void onDestroy(){reader.shutdownNow();super.onDestroy();}
 public void onCreate(Bundle b){super.onCreate(b);android.widget.FrameLayout root=new android.widget.FrameLayout(this);
  root.setBackgroundColor(0xff263457);
  try{
   ArrayList<String> names=new ArrayList<>();
   for(String file:getAssets().list(""))if(file.toLowerCase(Locale.ROOT).matches(".*[.](jpg|jpeg|png|webp)"))names.add(file);
   Collections.sort(names);slides=names.toArray(new String[0]);
  }catch(java.io.IOException e){android.util.Log.w("MelSlides","Unable to list slides",e);}
  for(int j=0;j<2;j++){panels[j]=new android.widget.ImageView(this);panels[j].setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);root.addView(panels[j],-1,-1);}
  board=new Board();root.addView(board,-1,-1);setContentView(root);}
 public void onResume(){super.onResume();active=true;ui.postDelayed(advance,front<0?0:12000);board.refresh();immersive();if(board.spin.isPaused())board.spin.resume();else if(!board.spin.isStarted())board.spin.start();}
 public void onPause(){active=false;generation++;ui.removeCallbacks(advance);board.spin.pause();super.onPause();}
 void immersive(){getWindow().getDecorView().setSystemUiVisibility(5894);}
 public void onWindowFocusChanged(boolean has){super.onWindowFocusChanged(has);if(has)immersive();}
 protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);board.previous=0;board.home();}
 public void onBackPressed(){if(board.mode!=0)board.home();else if(!getIntent().hasCategory(Intent.CATEGORY_HOME))finish();}
 class Item {
  String id,name; Intent intent; Drawable icon;
  Item(ResolveInfo r,String cat){
   id=r.activityInfo.packageName;name=id.equals("mobi.zona")?"ZONA":r.loadLabel(getPackageManager()).toString();
   intent=new Intent(Intent.ACTION_MAIN).addCategory(cat).setClassName(id,r.activityInfo.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
   icon=r.loadIcon(getPackageManager());
  }
 }
 class Board extends android.widget.FrameLayout {
  final android.widget.ImageView blades=new android.widget.ImageView(Main.this);
  final Bitmap photo=optionalTile("kerch");
  final android.animation.ObjectAnimator spin=android.animation.ObjectAnimator.ofFloat(blades,"rotation",0,360);
  protected void onSizeChanged(int w,int h,int ow,int oh){
   super.onSizeChanged(w,h,ow,oh);float z=Math.min(w/1280f,h/720f);
   float size=81*z;blades.setScaleX(size/90);blades.setScaleY(size/90);
   blades.setTranslationX((w-1280*z)/2+112*z-45);blades.setTranslationY((h-720*z)/2+69*z-45);
  }
  final Drawable tower=getResources().getDrawable(getResources().getIdentifier("tower","drawable",getPackageName()),null);
  void brand(){
   tower.setBounds(71,28,153,128);tower.draw(c);
   txt("Melnikov UI TOOL",168,74,34,-1,true);p.setLetterSpacing(.045f);txt("for projector НА ШЭГЭЭС",170,104,20,0xffa4f6e5,true);p.setLetterSpacing(0);
  }
  Bitmap optionalTile(String name){
   int id=getResources().getIdentifier(name,"drawable",getPackageName());
   return id==0?null:BitmapFactory.decodeResource(getResources(),id);
  }
  void kerch(float x,float y,float w,float h){
   if(photo==null){
    if(w>500)art();
    return;
   }
   c.save();Path clip=new Path();clip.addRoundRect(new RectF(x,y,x+w,y+h),21,21,Path.Direction.CW);c.clipPath(clip);
   float width=Math.max(w*.76f,h*16/9),height=width*9/16,top=y+(h-height)/2;
   color(-1);c.drawBitmap(photo,null,new RectF(x+w-width,top,x+w,top+height),p);
   p.setShader(new LinearGradient(x,y,x+w,y,new int[]{0xff14253e,0xff14253e,0xda14253e,0x0014253e},new float[]{0,.242f,.302f,.47f},Shader.TileMode.CLAMP));c.drawRect(x,y,x+w,y+h,p);p.setShader(null);c.restore();
  }
  Paint p=new Paint(3);Typeface bold=Typeface.create("sans-serif-medium",0);
  ArrayList<Item> apps=new ArrayList<>(), fav=new ArrayList<>();
  ArrayList<String> ids=new ArrayList<>();
  HashMap<Integer,RectF> hits=new HashMap<>();
  SharedPreferences prefs=getSharedPreferences("quick",0);
  int mode=0,sel=0,previous=0;
  float zoom,ox,oy;Canvas c;
  Board(){super(Main.this);setWillNotDraw(false);
   blades.setImageResource(getResources().getIdentifier("rotor","drawable",getPackageName()));
   addView(blades,90,90);spin.setDuration(32000);spin.setRepeatCount(-1);spin.setInterpolator(new android.view.animation.LinearInterpolator());setFocusableInTouchMode(true);requestFocus();
   for(String id:prefs.getString("list","mobi.zona").split(","))if(!id.isEmpty())ids.add(id);}
  void refresh(){
   HashMap<String,Item> map=new HashMap<>();
   for(String cat:new String[]{Intent.CATEGORY_LAUNCHER,Intent.CATEGORY_LEANBACK_LAUNCHER})
    for(ResolveInfo r:getPackageManager().queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(cat),0))
     if(!getPackageName().equals(r.activityInfo.packageName)&&r.activityInfo.exported)map.put(r.activityInfo.packageName,new Item(r,cat));
   apps.clear();apps.addAll(map.values());Collections.sort(apps,new Comparator<Item>(){public int compare(Item a,Item b){return a.name.compareToIgnoreCase(b.name);}});
   fav.clear();for(String id:ids)if(map.containsKey(id))fav.add(map.get(id));
   sel=Math.max(0,Math.min(sel,count()-1));invalidate();
  }
  int count(){return mode==0?5+Math.max(0,fav.size()-1):apps.size();}
  void home(){mode=0;sel=Math.min(previous,count()-1);invalidate();}
  void list(int m){previous=sel;mode=m;sel=0;invalidate();}
  void start(Intent i){try{getContext().startActivity(i);}catch(Exception e){Toast.makeText(getContext(),"Не удалось открыть приложение",0).show();}}
  int action(int i){int extras=Math.max(0,fav.size()-1);return i<2?i:i<2+extras?i+3:i-extras;}
  int lastRow=2;
  void legacy(){
   Intent old=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
    .setClassName("com.zeasn.whale.saas","com.zeasn.whale.open.launcher.technical.ui.WelComeActivity")
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
   start(old);
  }
  void choose(){
   if(mode==0){
    if(sel==count()){legacy();return;}
    if(sel==0){if(fav.isEmpty())list(2);else start(fav.get(0).intent);}
    else if(sel==1)start(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS));
    else if(action(sel)==2)list(1);
    else if(action(sel)==3)list(2);
    else if(action(sel)==4)start(new Intent(Settings.ACTION_SETTINGS));
    else start(fav.get(action(sel)-4).intent);
   }else if(!apps.isEmpty()){
    Item a=apps.get(sel);
    if(mode==1)start(a.intent);
    else{
     if(!ids.remove(a.id))ids.add(a.id);
     prefs.edit().putString("list",android.text.TextUtils.join(",",ids)).apply();refresh();
    }
   }
  }
  public boolean onKeyDown(int k,KeyEvent e){
   int n=count(),old=sel;
   switch(k){
    case 23:case 66:case 160:case 96:if(e.getRepeatCount()==0)choose();return true;
    case 82:if(e.getRepeatCount()==0){if(mode==0)list(2);else home();}return true;
    case 21:if(mode==0&&sel==n)break;if(sel>0 && (mode!=0?sel%4!=0:sel!=2))sel--;break;
    case 22:if(sel+1<n && (mode!=0?sel%4!=3:sel!=1))sel++;break;
    case 19:if(mode==0&&sel==n){sel=lastRow;break;}if(mode!=0){if(sel>=4)sel-=4;}else if(sel>=2)sel=sel-Math.max(2,sel-3)<2?0:1;break;
    case 20:if(mode!=0){if((sel/4+1)*4<n)sel=Math.min(n-1,sel+4);}else if(sel<2)sel=sel==0?2:4;else if(sel<n){lastRow=sel;sel=n;}break;
    default:return super.onKeyDown(k,e);
   }
   if(old!=sel){playSoundEffect(SoundEffectConstants.CLICK);invalidate();}return true;
  }
  public boolean onTouchEvent(MotionEvent e){
   if(e.getAction()==1){float x=(e.getX()-ox)/zoom,y=(e.getY()-oy)/zoom;
    if(mode!=0&&y<125){home();return true;}
    for(Integer i:hits.keySet())if(hits.get(i).contains(x,y)){sel=i;invalidate();choose();break;}
   }return true;
  }
  void color(int a){p.setShader(null);p.setColor(a);p.setStyle(Paint.Style.FILL);}
  void txt(String s,float x,float y,float size,int col,boolean strong){
   color(col);p.setTypeface(strong?bold:Typeface.DEFAULT);p.setTextSize(size);c.drawText(s,x,y,p);
  }
  String fit(String s,int w,int size){p.setTextSize(size);p.setTypeface(bold);return p.measureText(s)<=w?s:s.substring(0,p.breakText(s,true,w-23,null))+"…";}
  void line(float x,float y,float a,float b,float w,int col){color(col);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeWidth(w);c.drawLine(x,y,a,b,p);}
  void circle(float x,float y,float r,int col){color(col);c.drawCircle(x,y,r,p);}
  void tri(float x,float y,float r,int col){Path t=new Path();t.moveTo(x-r*.55f,y-r);t.lineTo(x+r,y);t.lineTo(x-r*.55f,y+r);t.close();color(col);c.drawPath(t,p);}
  void tile(int i,float x,float y,float w,float h,int a,int b){
   RectF r=new RectF(x,y,x+w,y+h);hits.put(i,r);
   if(i==sel){color(0xfffcfbff);c.drawRoundRect(x-5,y-5,x+w+5,y+h+5,26,26,p);color(0xff121627);c.drawRoundRect(x-2,y-2,x+w+2,y+h+2,23,23,p);}
   color(-1);p.setShader(new LinearGradient(x,y,x+w,y+h,a,b,Shader.TileMode.CLAMP));c.drawRoundRect(r,21,21,p);p.setShader(null);
  }
  void icon(Item a,int x,int y,int size){a.icon.setBounds(x,y,x+size,y+size);a.icon.draw(c);}
  void art(){
   c.save();Path clip=new Path();clip.addRoundRect(new RectF(76,178,754,438),21,21,Path.Direction.CW);c.clipPath(clip);
   circle(585,299,152,0x0fffd89c);circle(585,299,115,0x14ffd89c);circle(585,299,78,0xffffd6a1);
   for(int j=0;j<3;j++){
    Path m=new Path();m.moveTo(76,450);
    for(int x=76;x<=764;x+=4){
     double y=317+j*43+26*Math.sin(x*.013+j*3)+9*Math.sin(x*.037+j)+3*Math.cos(.115*x)+5*Math.sin(.071*x)+17*Math.sin(.021*x+j);
     m.lineTo(x,(float)y);
    }m.lineTo(764,450);m.close();color(new int[]{0xffa2546a,0xff653e64,0xff362c51}[j]);c.drawPath(m,p);
   }
   color(-1);p.setShader(new LinearGradient(76,0,550,0,0xff392a50,0x00392348,Shader.TileMode.CLAMP));c.drawRect(76,178,754,438,p);p.setShader(null);c.restore();
  }
  void bt(float x,float y,float s,int col){
   line(x,y-s,x,y+s,s*.105f,col);line(x,y-s,x+s*.57f,y-s*.48f,s*.105f,col);line(x+s*.57f,y-s*.48f,x-s*.56f,y+s*.5f,s*.105f,col);
   line(x-s*.56f,y-s*.5f,x+s*.57f,y+s*.48f,s*.105f,col);line(x+s*.57f,y+s*.48f,x,y+s,s*.105f,col);
  }
  final Bitmap btPhoto=optionalTile("btphoto");
  void beginHero(int id,int x,int w){
   RectF r=new RectF(x,178,x+w,438);hits.put(id,r);
   c.save();Path clip=new Path();clip.addRoundRect(r,21,21,Path.Direction.CW);c.clipPath(clip);
   c.saveLayerAlpha(r,209);
  }
  void finishHero(int id){
   c.restore();c.restore();
   RectF r=new RectF(hits.get(id));
   color(0xff9caeca);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.6f);
   if(id==sel){
    color(0xff10192d);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawRoundRect(r,21,21,p);
    r.inset(-3.2f,-3.2f);p.setColor(0xffffffff);p.setStrokeWidth(3.6f);
   }
   c.drawRoundRect(r,id==sel?24:21,id==sel?24:21,p);color(-1);
  }
  void dashboard(){
   Item a=fav.isEmpty()?null:fav.get(0);
   boolean zona=a!=null&&a.id.equals("mobi.zona");
   beginHero(0,76,678);
   if(zona&&photo!=null)kerch(76,178,678,260);
   else{color(-1);p.setShader(new LinearGradient(76,178,754,438,0xff77476b,0xfffe9564,Shader.TileMode.CLAMP));c.drawRect(76,178,754,438,p);art();}
   finishHero(0);
   if(zona){
    circle(143,256,31,0xffff805b);tri(146,256,15,-1);
    txt("ZONA",111,356,50,-1,true);txt("Открыть",114,393,21,0xfff0f5ff,false);
   }else{
    if(a!=null)icon(a,115,226,66);else {circle(148,259,32,0xffff865c);tri(151,259,15,-1);}
    txt(a==null?"Выбрать":fit(a.name,530,55),113,361,55,-1,true);
    txt(a==null?"Добавить приложение":"Открыть приложение",116,399,20,0xfff6dce4,false);
   }
   beginHero(1,780,424);
   color(0xff143995);c.drawRect(780,178,1204,438,p);
   color(-1);if(btPhoto!=null)c.drawBitmap(btPhoto,new Rect(5,5,btPhoto.getWidth()-5,btPhoto.getHeight()-5),new RectF(946,178,1204,371),p);
   p.setShader(new LinearGradient(780,178,1204,178,new int[]{0xff122653,0xff173782,0x00173782},new float[]{0,.392f,.45f},Shader.TileMode.CLAMP));c.drawRect(780,178,1204,438,p);
   p.setShader(new LinearGradient(780,330,780,438,new int[]{0x0014234a,0xff112452,0xff0f1d40},new float[]{0,.38f,1},Shader.TileMode.CLAMP));c.drawRect(780,330,1204,438,p);
   finishHero(1);
   if(btPhoto==null){circle(1095,267,74,0x20ffffff);bt(1095,267,43,-1);}else{circle(853,252,44,0x25ffffff);bt(853,252,27,-1);}
   p.setShadowLayer(5,0,2,0xbb000000);
   txt("БЛУТУЗИК",810,383,36,-1,true);txt("ПАДКЛУЧИ КАЛОНКУ",812,416,20,0xffe6f4ff,true);p.clearShadowLayer();
   txt("Быстрый доступ",76,503,24,-1,true);
   int begin=Math.max(2,(sel==count()?lastRow:sel)-3);
   for(int i=begin;i<Math.min(count(),begin+4);i++){
    int step=count()==5?383:287; int x=76+(i-begin)*step; int act=action(i);
    RectF panel=new RectF(x,528,x+step-20,623);hits.put(i,panel);
    boolean zonaShortcut=act>=5&&fav.get(act-4).id.equals("mobi.zona");
    c.save();c.saveLayerAlpha(panel,166);
    color(-1);p.setShader(new LinearGradient(x,528,x+step-20,623,i==sel?0xff444c71:0xff282e48,0xff151b31,Shader.TileMode.CLAMP));
    c.drawRoundRect(panel,21,21,p);p.setShader(null);
    if(zonaShortcut)kerch(x,528,step-20,95);
    finishHero(i);
    String label;
    if(act==2){label="Все приложения";for(int j=0;j<4;j++){color(0xffa8cbff);int u=x+24+j%2*17,v=561+j/2*17;c.drawRoundRect(u,v,u+13,v+13,3,3,p);}}
    else if(act==3){label="Избранное";for(int j=0;j<5;j++){double q=j*2*Math.PI/5-Math.PI/2;line(x+40+(float)Math.cos(q)*16,576+(float)Math.sin(q)*16,x+40+(float)Math.cos(q+2.513)*16,576+(float)Math.sin(q+2.513)*16,3,0xffffbb7e);}}
    else if(act==4){label="Настройки";for(int j=0;j<3;j++){line(x+23,564+j*12,x+56,564+j*12,3,0xffb5c8ed);circle(x+(j==1?46:32),564+j*12,5,0xffb5c8ed);}}
    else{Item t=fav.get(act-4);if(zonaShortcut){txt("ZONA",x+15,583,21,-1,true);continue;}icon(t,x+17,551,48);label=t.name;}
    txt(fit(label,182,21),x+73,583,21,-1,true);
   }
   txt("OK  Открыть       •       Меню  Изменить избранное",76,674,17,0xffe6ebff,false);
   if(count()>6)txt((begin-1)+" – "+Math.min(count()-2,begin+2)+"  /  "+(count()-2),780,674,17,0xffbac6e2,false);
   RectF old=new RectF(877,642,1204,692);hits.put(count(),old);
   color(sel==count()?0xee394965:0xa61a233c);c.drawRoundRect(old,18,18,p);
   color(sel==count()?-1:0xff9caeca);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(sel==count()?3.6f:1.5f);c.drawRoundRect(old,18,18,p);
   line(900,666,911,656,2.4f,-1);line(911,656,922,666,2.4f,-1);
   line(903,665,903,676,2.4f,-1);line(919,665,919,676,2.4f,-1);line(903,676,919,676,2.4f,-1);
   txt("старый всратый интерфейс",934,674,19,-1,true);
  }
  void grid(){
   txt(mode==1?"Все приложения":"Избранное",76,157,36,-1,true);
   txt(mode==1?"OK  Открыть приложение":"OK  Добавить или убрать     •     Первое выбранное приложение займёт большую плитку",76,199,20,0xffbac6de,false);
   int first=(sel/12)*12;
   for(int i=first;i<Math.min(first+12,apps.size());i++){
    Item a=apps.get(i);int x=76+i%4*287,y=233+(i-first)/4*129;
    int pos=ids.indexOf(a.id);boolean on=mode==2&&pos>=0;
    tile(i,x,y,267,110,on?0xff326679:0xff303751,on?0xff244860:0xff242943);
    icon(a,x+19,y+28,54);txt(fit(a.name,on?131:164,20),x+86,y+62,20,-1,true);
    if(on){circle(x+237,y+28,17,0xffb4f3df);txt(""+(pos+1),x+231-(pos>=9?5:0),y+35,18,0xff173148,true);}
   }
   txt("Назад  "+(mode==1?"На главный экран":"Готово"),76,666,20,0xffc7d2ef,false);
   txt((first/12+1)+" / "+Math.max(1,(apps.size()+11)/12),1148,666,19,0xffc7d2ef,false);
  }
  final Runnable tick=new Runnable(){public void run(){invalidate();}};
  protected void onDraw(Canvas canvas){
   c=canvas;hits.clear();zoom=Math.min(getWidth()/1280f,getHeight()/720f);ox=(getWidth()-1280*zoom)/2;oy=(getHeight()-720*zoom)/2;
   c.save();c.translate(ox,oy);c.scale(zoom,zoom);
   color(-1);p.setShader(new LinearGradient(0,0,0,720,new int[]{0xc60a1024,0x51091026,0x38091026,0x99091026,0xc40a1022},new float[]{0,.24f,.53f,.7f,1},Shader.TileMode.CLAMP));c.drawRect(0,0,1280,720,p);
   if(mode!=0)c.drawColor(0x72081126);p.setShadowLayer(5,0,2,0xbb000000);brand();
   SimpleDateFormat day=new SimpleDateFormat("EEEE, d MMMM",new Locale("ru")),clock=new SimpleDateFormat("HH:mm",Locale.US);TimeZone tz=TimeZone.getTimeZone("Europe/Moscow");day.setTimeZone(tz);clock.setTimeZone(tz);Date now=new Date();String date=day.format(now);
   p.setTextAlign(Paint.Align.RIGHT);txt(date,1064,81,20,0xfff0f3ff,false);txt(clock.format(now),1204,86,40,-1,true);p.setTextAlign(Paint.Align.LEFT);
   p.clearShadowLayer();if(mode==0)dashboard();else grid();
   c.restore();removeCallbacks(tick);postDelayed(tick,60000-System.currentTimeMillis()%60000);
  }
 }
}
