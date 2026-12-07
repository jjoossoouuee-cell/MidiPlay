package com.midiplay.app;

import android.Manifest;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.net.*;
import java.io.*;

public class MainActivity extends Activity {
 static Runnable nextAction,prevAction;
 static class OnlineTrack {String title,artist,audio;OnlineTrack(String t,String a,String u){title=t;artist=a;audio=u;}}
 static class Song {long id;String title,artist;Uri uri;Song(long i,String t,String a,Uri u){id=i;title=t;artist=a;uri=u;}}
 final ArrayList<Song> songs=new ArrayList<>(),queue=new ArrayList<>();
 final LinkedHashSet<Long> favorites=new LinkedHashSet<>();
 final LinkedHashMap<String,LinkedHashSet<Long>> playlists=new LinkedHashMap<>();
 final Handler handler=new Handler(Looper.getMainLooper());
 LinearLayout root,items;TextView heading,now;Button play,random,loop;SeekBar seek;
 MediaPlayer player;int position=-1;boolean shuffle=false,repeat=false,favs=false;String selected=null,search="";
 int background=0xff0a0d17,panel=0x99202a3d,orange=0xffb46aff;
 int sceneIndex; TextView sceneLabel; boolean explore=false; String streamUrl=null; final ArrayList<OnlineTrack> onlineTracks=new ArrayList<>(); boolean searchingOnline=false; String onlineMessage="";
 int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
 GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{color,0x33221a38});d.setCornerRadius(dp(16));d.setStroke(dp(1),0x55c3a2ff);return d;}
 TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);return t;}
 Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackground(bg(panel));return b;}
 @Override public void onCreate(Bundle state){super.onCreate(state);player=PlaybackService.player;load();layout();requestAudio();}
 void layout(){
  FrameLayout stage=new FrameLayout(this);
  stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff080817,0xff25143b,0xff0b0920}));
  sceneIndex=new java.security.SecureRandom().nextInt(5);
  stage.addView(new SceneView(this,sceneIndex),new FrameLayout.LayoutParams(-1,-1));
  View shade=new View(this);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xc9000613,0x850a071b,0xd9000613}));stage.addView(shade,new FrameLayout.LayoutParams(-1,-1));
  root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(12),dp(18),dp(12),dp(10));
  stage.addView(root,new FrameLayout.LayoutParams(-1,-1));setContentView(stage);
  LinearLayout brand=new LinearLayout(this);brand.setGravity(Gravity.CENTER_VERTICAL);root.addView(brand);
  TextView emblem=text("◉",30);emblem.setTextColor(0xffe2c6ff);emblem.setGravity(Gravity.CENTER);emblem.setBackground(glass(0x993c215c,0x99c694ff,18));brand.addView(emblem,new LinearLayout.LayoutParams(dp(55),dp(55)));
  LinearLayout brandWords=new LinearLayout(this);brandWords.setOrientation(1);LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(0,-2,1);bp.leftMargin=dp(12);brand.addView(brandWords,bp);
  TextView logo=text("MidiPlay",29);logo.setTypeface(null,Typeface.BOLD);logo.setTextColor(0xffebdcff);brandWords.addView(logo);
  TextView subtitle=text("SUA MÚSICA • SEU UNIVERSO",10);subtitle.setLetterSpacing(.11f);subtitle.setTextColor(0xffc6a5ed);brandWords.addView(subtitle);
  TextView scene=text("✦",23);scene.setGravity(Gravity.CENTER);scene.setBackground(glass(0x55392b56,0x77b68bff,16));brand.addView(scene,new LinearLayout.LayoutParams(dp(45),dp(45)));
  scene.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Cenários do MidiPlay").setMessage("O aplicativo escolhe um dos cinco cenários automaticamente a cada abertura.").setPositiveButton("Entendi",null).show());
  TextView welcome=text("✦  Descubra o som do seu mundo",13);welcome.setTextColor(0xffd4b9fa);LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(-1,dp(38));wp.topMargin=dp(13);root.addView(welcome,wp);welcome.setGravity(Gravity.CENTER_VERTICAL);
  EditText input=new EditText(this);input.setSingleLine();input.setHint("Buscar música ou artista");input.setHintTextColor(0xffaab2bf);input.setTextColor(Color.WHITE);input.setBackground(glass(0x99422a60,0x88bca1f5,18));input.setPadding(dp(12),0,dp(12),0);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(48));ip.topMargin=dp(12);root.addView(input,ip);
  input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){search=s.toString().toLowerCase(Locale.ROOT);if(explore){handler.removeCallbacks(searchTask);handler.postDelayed(searchTask,650);}else render();}public void afterTextChanged(Editable e){}});
  LinearLayout tabs=new LinearLayout(this);root.addView(tabs);Button all=button("Todas"),heart=button("♥ Favoritos"),lists=button("Playlists"),add=button("+");
  for(Button b:new Button[]{all,heart,lists,add}){LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(48),1);tp.setMargins(dp(2),dp(12),dp(2),dp(10));tabs.addView(b,tp);}all.setTextColor(orange);all.setBackground(glass(0xaa54327a,0xffcba9ff,18));
  all.setOnClickListener(v->{favs=false;selected=null;render();});heart.setOnClickListener(v->{favs=true;selected=null;render();});lists.setOnClickListener(v->choosePlaylist());add.setOnClickListener(v->createPlaylist());
  Button exploreButton=button("⌕  EXPLORAR MÚSICAS  •  YouTube / SoundCloud / Spotify");exploreButton.setTextColor(0xffe8c9ff);exploreButton.setBackground(glass(0xaa482a75,0xffa986ed,18));LinearLayout.LayoutParams ep=new LinearLayout.LayoutParams(-1,dp(46));ep.bottomMargin=dp(9);root.addView(exploreButton,ep);exploreButton.setOnClickListener(v->{explore=!explore;exploreButton.setText(explore?"← VOLTAR À BIBLIOTECA":"⌕  EXPLORAR MÚSICAS  •  YouTube / SoundCloud / Spotify");render();});
  heading=text("Biblioteca",20);heading.setTypeface(null,Typeface.BOLD);heading.setTextColor(0xfff0e5ff);root.addView(heading);
  ScrollView scroll=new ScrollView(this);items=new LinearLayout(this);items.setOrientation(1);scroll.addView(items);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout dock=new LinearLayout(this);dock.setOrientation(1);dock.setPadding(dp(10),dp(8),dp(10),dp(8));dock.setBackground(glass(0xe01b142f,0xff9f75d9,22));root.addView(dock);
  now=text("♫  Escolha uma música",15);now.setTypeface(null,Typeface.BOLD);now.setSingleLine(true);now.setEllipsize(TextUtils.TruncateAt.END);dock.addView(now);
  seek=new SeekBar(this);seek.setProgressTintList(android.content.res.ColorStateList.valueOf(orange));seek.setThumbTintList(android.content.res.ColorStateList.valueOf(0xffdfbaff));dock.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int p,boolean user){if(user&&player!=null)player.seekTo(p);}public void onStopTrackingTouch(SeekBar b){}});
  LinearLayout controls=new LinearLayout(this);dock.addView(controls);
  random=button("⇄");Button prev=button("⏮");play=button("▶");play.setTextColor(Color.WHITE);play.setBackground(glass(0xff7b3cc6,0xffe5c2ff,24));Button next=button("⏭");loop=button("↻");
  for(Button b:new Button[]{random,prev,play,next,loop})controls.addView(b,new LinearLayout.LayoutParams(0,dp(50),1));
  random.setOnClickListener(v->{shuffle=!shuffle;random.setTextColor(shuffle?orange:Color.WHITE);});
  loop.setOnClickListener(v->{repeat=!repeat;loop.setTextColor(repeat?orange:Color.WHITE);});
  prev.setOnClickListener(v->step(-1));next.setOnClickListener(v->step(1));play.setOnClickListener(v->toggle());nextAction=()->step(1);prevAction=()->step(-1);PlaybackService.onChange=()->runOnUiThread(()->{player=PlaybackService.player;play.setText(player!=null&&player.isPlaying()?"Ⅱ":"▶");if(player!=null)now.setText(PlaybackService.title);});if(player!=null){now.setText(PlaybackService.title);play.setText(player.isPlaying()?"Ⅱ":"▶");}
  handler.post(new Runnable(){public void run(){if(player!=null)try{seek.setMax(player.getDuration());seek.setProgress(player.getCurrentPosition());}catch(Exception ignored){}handler.postDelayed(this,600);}});
  render();
 }
 GradientDrawable glass(int fill,int stroke,int radius){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{fill,fill&0x00ffffff|0x44000000});d.setCornerRadius(dp(radius));d.setStroke(dp(1),stroke);return d;}
 class SceneView extends View {
  final int theme; final Paint p=new Paint(3); final java.util.Random stars=new java.util.Random(42);
  final int[][] palettes={{0xff08091f,0xff40206d,0xffd26ba6},{0xff050e24,0xff214576,0xffab5cc9},{0xff160a2b,0xff70306d,0xffec819e},{0xff071c2b,0xff145568,0xff9664d4},{0xff0b0b22,0xff353e87,0xffc45fb6}};
  SceneView(Context c,int t){super(c);theme=t;}
  @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);float w=getWidth(),h=getHeight();if(w==0||h==0)return;int[] colors=palettes[theme];
   p.setShader(new LinearGradient(0,0,w,h,colors,null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,p);p.setShader(null);
   p.setShader(new RadialGradient(w*(theme%2==0?.72f:.25f),h*.32f,w*.68f,new int[]{0x77e3a7ff,0x22ab7bff,0x00111122},null,Shader.TileMode.CLAMP));canvas.drawRect(0,0,w,h,p);p.setShader(null);
   stars.setSeed(91+theme);for(int i=0;i<90;i++){p.setColor(i%4==0?0x88ffffff:0x44d9b8ff);canvas.drawCircle(stars.nextFloat()*w,stars.nextFloat()*h,stars.nextFloat()*1.7f+0.4f,p);}
   float moonX=w*(theme%2==0?.73f:.24f),moonY=h*.23f,moonR=w*.16f;p.setShader(new RadialGradient(moonX,moonY,moonR*2.4f,new int[]{0x77f4caff,0x22d6a6ff,0x00ffffff},null,Shader.TileMode.CLAMP));canvas.drawCircle(moonX,moonY,moonR*2.4f,p);p.setShader(null);
   p.setColor(theme==3?0xff9bdbff:0xffedb5ff);canvas.drawCircle(moonX,moonY,moonR*.72f,p);
   for(int layer=0;layer<3;layer++){Path mountain=new Path();float y=h*(.56f+layer*.17f);mountain.moveTo(0,h);mountain.lineTo(0,y);for(int x=0;x<=8;x++){float xx=x*w/8f;float yy=y-(float)Math.sin(x*1.72+theme+layer)*h*(.04f+layer*.025f);mountain.lineTo(xx,yy);}mountain.lineTo(w,h);mountain.close();p.setColor(layer==0?0x99482b77:layer==1?0xcc23163f:0xee0a0a21);canvas.drawPath(mountain,p);}
   p.setShader(new LinearGradient(0,h*.55f,0,h,new int[]{0x00111122,0x6606081b,0xbb050614},null,Shader.TileMode.CLAMP));canvas.drawRect(0,h*.55f,w,h,p);p.setShader(null);
  }
 }
 void requestAudio(){String permission=Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_AUDIO:Manifest.permission.READ_EXTERNAL_STORAGE;if(checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED)scan();else requestPermissions(new String[]{permission},17);}
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==17&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)scan();else Toast.makeText(this,"Permita acesso aos arquivos de áudio",Toast.LENGTH_LONG).show();}
 void scan(){songs.clear();Uri base=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;String[] fields={MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST};
  try(Cursor cursor=getContentResolver().query(base,fields,null,null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC")){if(cursor!=null)while(cursor.moveToNext()){long id=cursor.getLong(0);songs.add(new Song(id,cursor.getString(1),cursor.getString(2),ContentUris.withAppendedId(base,id)));}}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}render();
 }
 boolean included(Song s){return (!favs||favorites.contains(s.id))&&(selected==null||playlists.containsKey(selected)&&playlists.get(selected).contains(s.id));}
 void render(){if(items==null)return;items.removeAllViews();if(explore){renderExplore();return;}heading.setText(favs?"♥ Favoritos":selected==null?"Todas as músicas · "+songs.size():selected);
  int count=0;for(Song s:songs){if(!included(s)||!(s.title+" "+s.artist).toLowerCase(Locale.ROOT).contains(search))continue;count++;
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(5),dp(5),dp(5));row.setBackground(glass(0x663a2858,0x77b995e6,18));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(72));rp.bottomMargin=dp(5);items.addView(row,rp);
   TextView note=text("♫",23);note.setTextColor(orange);note.setBackground(glass(0x99502d76,0xffb993f3,12));note.setGravity(Gravity.CENTER);row.addView(note,new LinearLayout.LayoutParams(dp(43),dp(43)));
   LinearLayout labels=new LinearLayout(this);labels.setOrientation(1);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(12);row.addView(labels,lp);
   TextView title=text(s.title,14);title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);labels.addView(title);
   TextView artist=text(s.artist==null?"Artista desconhecido":s.artist,11);artist.setTextColor(0xffaeb6c5);labels.addView(artist);
   Button favorite=button(favorites.contains(s.id)?"♥":"♡");favorite.setTextColor(orange);favorite.setBackground(glass(0x55372a52,0x66b894ed,14));row.addView(favorite,new LinearLayout.LayoutParams(dp(43),dp(48)));favorite.setOnClickListener(v->{if(!favorites.add(s.id))favorites.remove(s.id);save();render();});
   Button plus=button("+");plus.setBackground(glass(0x55372a52,0x66b894ed,14));row.addView(plus,new LinearLayout.LayoutParams(dp(37),dp(48)));plus.setOnClickListener(v->addToPlaylist(s));
   row.setOnClickListener(v->playSong(s));
  }
  if(count==0){TextView empty=text("Nenhum áudio encontrado. Verifique as permissões ou a lista.",14);empty.setPadding(0,dp(30),0,0);items.addView(empty);}
 }
 Runnable searchTask=()->searchOnline();
 void renderExplore(){
  heading.setText("Explorar • Buscar na internet");
  TextView intro=text("Pesquise artistas, remixes e músicas nas plataformas oficiais. A reprodução online segue as regras de cada serviço.",13);intro.setPadding(dp(10),dp(14),dp(10),dp(18));intro.setBackground(glass(0x77452c63,0x66c1a3f1,18));items.addView(intro,new LinearLayout.LayoutParams(-1,-2));
  Button go=button("⌕  PESQUISAR E REPRODUZIR");go.setTextColor(Color.WHITE);go.setBackground(glass(0xff6b38a6,0xffd8b4ff,18));LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,dp(50));gp.topMargin=dp(10);items.addView(go,gp);go.setOnClickListener(v->searchOnline());
  TextView status=text(searchingOnline?"Pesquisando músicas…":onlineMessage.isEmpty()?"Digite o nome da música no campo superior.":onlineMessage,13);status.setTextColor(0xffdbc6fa);status.setPadding(dp(8),dp(14),dp(8),dp(12));items.addView(status);
  for(OnlineTrack t:onlineTracks){
   LinearLayout tile=new LinearLayout(this);tile.setGravity(Gravity.CENTER_VERTICAL);tile.setPadding(dp(12),dp(8),dp(12),dp(8));tile.setBackground(glass(0x99402b5d,0x88b591f1,16));
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(78));lp.bottomMargin=dp(7);items.addView(tile,lp);
   TextView art=text("♫",24);art.setTextColor(0xffd8b0ff);art.setGravity(Gravity.CENTER);art.setBackground(glass(0x88542b80,0x88b591f1,12));tile.addView(art,new LinearLayout.LayoutParams(dp(48),dp(48)));
   LinearLayout meta=new LinearLayout(this);meta.setOrientation(1);LinearLayout.LayoutParams ml=new LinearLayout.LayoutParams(0,-2,1);ml.leftMargin=dp(10);tile.addView(meta,ml);
   TextView name=text(t.title,14);name.setSingleLine(true);name.setEllipsize(TextUtils.TruncateAt.END);name.setTypeface(null,Typeface.BOLD);meta.addView(name);
   TextView artist=text(t.artist+" • Jamendo",11);artist.setTextColor(0xffc7b4df);meta.addView(artist);
   Button start=button("▶");start.setBackground(glass(0xff6b38a6,0xffd8b4ff,20));tile.addView(start,new LinearLayout.LayoutParams(dp(50),dp(48)));
   tile.setOnClickListener(v->playOnline(t));start.setOnClickListener(v->playOnline(t));
  }
  TextView note=text("Catálogo Jamendo: músicas de artistas independentes, reprodução dentro do MidiPlay. Algumas músicas comerciais podem não estar disponíveis. Integração de demonstração.",12);
  note.setTextColor(0xffbfaed7);note.setPadding(dp(8),dp(18),dp(8),dp(8));items.addView(note);
 }
 void searchOnline(){
  String term=search.trim();if(term.isEmpty()){onlineMessage="Digite o nome de uma música ou artista.";render();return;}
  if(searchingOnline)return;searchingOnline=true;onlineMessage="";onlineTracks.clear();render();
  new Thread(()->{
   ArrayList<OnlineTrack> found=new ArrayList<>();String message="";
   HttpURLConnection conn=null;
   try{
    String url="https://api.jamendo.com/v3.0/tracks/?client_id=709fa152&format=json&limit=30&audioformat=mp32&search="+URLEncoder.encode(term,"UTF-8");
    conn=(HttpURLConnection)new URL(url).openConnection();conn.setConnectTimeout(12000);conn.setReadTimeout(12000);
    try(InputStream input=conn.getInputStream();ByteArrayOutputStream bytes=new ByteArrayOutputStream()){byte[] buffer=new byte[8192];int n;while((n=input.read(buffer))!=-1)bytes.write(buffer,0,n);
     org.json.JSONObject data=new org.json.JSONObject(bytes.toString("UTF-8"));org.json.JSONArray tracks=data.optJSONArray("results");
     if(tracks!=null)for(int i=0;i<tracks.length();i++){org.json.JSONObject track=tracks.getJSONObject(i);String audio=track.optString("audio");if(audio.startsWith("https://"))found.add(new OnlineTrack(track.optString("name"),track.optString("artist_name"),audio));}
    }
    message=found.isEmpty()?"Nenhuma faixa disponível neste catálogo para essa busca.":"Resultados encontrados: "+found.size();
   }catch(Exception e){message="Falha na pesquisa. Verifique a internet e tente novamente.";}
   finally{if(conn!=null)conn.disconnect();}
   final String msg=message;runOnUiThread(()->{searchingOnline=false;onlineTracks.clear();onlineTracks.addAll(found);onlineMessage=msg;if(explore)render();});
  }).start();
 }
 void playOnline(OnlineTrack t){onlineTitle=t.title+" — "+t.artist;playStream(t.audio);now.setText("Carregando: "+onlineTitle);}
 String onlineTitle="";
 void askStream(){
  EditText address=new EditText(this);address.setSingleLine();address.setHint("https://exemplo.com/audio.mp3");address.setInputType(android.text.InputType.TYPE_TEXT_VARIATION_URI);
  LinearLayout pad=new LinearLayout(this);pad.setPadding(dp(18),dp(8),dp(18),0);pad.addView(address,new LinearLayout.LayoutParams(-1,dp(52)));
  new AlertDialog.Builder(this).setTitle("Reproduzir áudio por URL").setMessage("Use um link direto de áudio ou stream autorizado. Links comuns do YouTube e Spotify não são fluxos de áudio.") .setView(pad)
  .setPositiveButton("Reproduzir",(d,w)->playStream(address.getText().toString().trim())).setNegativeButton("Cancelar",null).show();
 }
 void playStream(String url){
  Uri uri;try{uri=Uri.parse(url);}catch(Exception e){return;}
  if(!("https".equalsIgnoreCase(uri.getScheme())||"http".equalsIgnoreCase(uri.getScheme()))||uri.getHost()==null){Toast.makeText(this,"Informe um URL HTTP ou HTTPS válido",Toast.LENGTH_LONG).show();return;}
  String host=uri.getHost().toLowerCase(Locale.ROOT);
  if(host.equals("youtube.com")||host.endsWith(".youtube.com")||host.equals("youtu.be")||host.equals("spotify.com")||host.endsWith(".spotify.com")||host.equals("soundcloud.com")||host.endsWith(".soundcloud.com")){
   Toast.makeText(this,"Essa página não é um link direto de áudio",Toast.LENGTH_LONG).show();return;
  }
  try{if(player!=null){player.release();player=null;}PlaybackService.player=null;queue.clear();position=-1;streamUrl=url;
   MediaPlayer next=new MediaPlayer();player=next;next.setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build());
   next.setDataSource(this,uri);now.setText("Carregando áudio online…");play.setText("…");
   next.setOnPreparedListener(mp->{if(player!=mp)return;mp.start();now.setText(onlineTitle.isEmpty()?"♫  Áudio online":onlineTitle);play.setText("Ⅱ");PlaybackService.setPlayer(mp,now.getText().toString());java.util.ArrayList<String> urls=new java.util.ArrayList<>(),titles=new java.util.ArrayList<>();int selectedIndex=0;for(OnlineTrack t:onlineTracks){if(t.audio.equals(url))selectedIndex=urls.size();urls.add(t.audio);titles.add(t.title+" — "+t.artist);}if(urls.isEmpty()){urls.add(url);titles.add(now.getText().toString());}PlaybackService.setQueue(urls,titles,selectedIndex);startPlaybackService();});
   next.setOnErrorListener((mp,what,extra)->{if(player==mp){now.setText("Não foi possível reproduzir este link");play.setText("▶");}return true;});
   next.prepareAsync();
  }catch(Exception e){Toast.makeText(this,"Falha ao abrir o áudio: "+e.getMessage(),Toast.LENGTH_LONG).show();}
 }
 void playSong(Song s){queue.clear();for(Song song:songs)if(included(song))queue.add(song);position=queue.indexOf(s);if(position<0){queue.add(s);position=queue.size()-1;}start(s);}
 void start(Song s){try{if(player!=null)player.release();streamUrl=null;player=new MediaPlayer();player.setDataSource(this,s.uri);player.setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build());player.setOnCompletionListener(mp->{if(repeat)start(s);else step(1);});player.prepare();player.start();now.setText(s.title+" — "+s.artist);play.setText("Ⅱ");PlaybackService.setPlayer(player,now.getText().toString());java.util.ArrayList<String> urls=new java.util.ArrayList<>(),titles=new java.util.ArrayList<>();for(Song item:queue){urls.add(item.uri.toString());titles.add(item.title+" — "+item.artist);}PlaybackService.setQueue(urls,titles,position);startPlaybackService();}catch(Exception e){Toast.makeText(this,"Erro ao tocar: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
 void toggle(){if(player==null){if(!songs.isEmpty())playSong(songs.get(0));return;}PlaybackService.toggle();play.setText(player.isPlaying()?"Ⅱ":"▶");startPlaybackService();}
 void startPlaybackService(){Intent i=new Intent(this,PlaybackService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}
 void step(int delta){if(PlaybackService.queueUrls.isEmpty())return;PlaybackService.skip(delta);player=PlaybackService.player;}
 void createPlaylist(){EditText field=new EditText(this);new AlertDialog.Builder(this).setTitle("Nova playlist").setView(field).setPositiveButton("Criar",(d,w)->{String name=field.getText().toString().trim();if(!name.isEmpty()){playlists.putIfAbsent(name,new LinkedHashSet<>());selected=name;favs=false;save();render();}}).setNegativeButton("Cancelar",null).show();}
 void choosePlaylist(){if(playlists.isEmpty()){createPlaylist();return;}String[] names=playlists.keySet().toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Playlists").setItems(names,(d,i)->{selected=names[i];favs=false;render();}).setNeutralButton("Excluir lista",(d,i)->deletePlaylist()).setNegativeButton("Fechar",null).show();}
 void deletePlaylist(){if(selected==null){Toast.makeText(this,"Abra a playlist que deseja excluir",Toast.LENGTH_SHORT).show();return;}new AlertDialog.Builder(this).setTitle("Excluir "+selected+"?").setPositiveButton("Excluir",(d,w)->{playlists.remove(selected);selected=null;save();render();}).setNegativeButton("Cancelar",null).show();}
 void addToPlaylist(Song s){if(playlists.isEmpty()){createPlaylist();return;}String[] names=playlists.keySet().toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Adicionar à playlist").setItems(names,(d,i)->{playlists.get(names[i]).add(s.id);save();Toast.makeText(this,"Adicionado a "+names[i],Toast.LENGTH_SHORT).show();}).show();}
 void save(){org.json.JSONArray fav=new org.json.JSONArray();for(Long id:favorites)fav.put(id);org.json.JSONObject lists=new org.json.JSONObject();try{for(String name:playlists.keySet()){org.json.JSONArray ids=new org.json.JSONArray();for(Long id:playlists.get(name))ids.put(id);lists.put(name,ids);}}catch(Exception ignored){}getPreferences(0).edit().putString("fav",fav.toString()).putString("lists",lists.toString()).apply();}
 void load(){try{org.json.JSONArray fav=new org.json.JSONArray(getPreferences(0).getString("fav","[]"));for(int i=0;i<fav.length();i++)favorites.add(fav.getLong(i));org.json.JSONObject lists=new org.json.JSONObject(getPreferences(0).getString("lists","{}"));Iterator<String> keys=lists.keys();while(keys.hasNext()){String name=keys.next();org.json.JSONArray a=lists.getJSONArray(name);LinkedHashSet<Long> ids=new LinkedHashSet<>();for(int i=0;i<a.length();i++)ids.add(a.getLong(i));playlists.put(name,ids);}}catch(Exception ignored){}}
 @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);PlaybackService.onChange=null;nextAction=null;prevAction=null;super.onDestroy();}
}
