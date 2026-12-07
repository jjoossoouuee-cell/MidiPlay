package com.midiplay.app;

import android.Manifest;
import android.app.*;
import android.os.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.provider.MediaStore;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends Activity {
 static class Song {long id;String title,artist;Uri uri;Song(long i,String t,String a,Uri u){id=i;title=t;artist=a;uri=u;}}
 final ArrayList<Song> songs=new ArrayList<>(),queue=new ArrayList<>();
 final LinkedHashSet<Long> favorites=new LinkedHashSet<>();
 final LinkedHashMap<String,LinkedHashSet<Long>> playlists=new LinkedHashMap<>();
 final Handler handler=new Handler(Looper.getMainLooper());
 LinearLayout root,items;TextView heading,now;Button play,random,loop;SeekBar seek;
 MediaPlayer player;int position=-1;boolean shuffle=false,repeat=false,favs=false;String selected=null,search="";
 int background=0xff0a0d17,panel=0x99202a3d,orange=0xffb46aff;
 ImageView wallpaper; final int WALLPAPER_REQUEST=84;
 int dp(int x){return (int)(x*getResources().getDisplayMetrics().density+.5f);}
 GradientDrawable bg(int color){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{color,0x5532254c});d.setCornerRadius(dp(17));d.setStroke(dp(1),0x88b46aff);return d;}
 TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);return t;}
 Button button(String s){Button b=new Button(this);b.setText(s);b.setAllCaps(false);b.setTextColor(Color.WHITE);b.setBackground(bg(panel));return b;}
 @Override public void onCreate(Bundle state){super.onCreate(state);load();layout();requestAudio();}
 void layout(){
  FrameLayout stage=new FrameLayout(this);
  stage.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff080817,0xff25143b,0xff0b0920}));
  wallpaper=new ImageView(this);wallpaper.setScaleType(ImageView.ScaleType.CENTER_CROP);
  stage.addView(wallpaper,new FrameLayout.LayoutParams(-1,-1));restoreWallpaper();
  View shade=new View(this);shade.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xc9000613,0x850a071b,0xd9000613}));stage.addView(shade,new FrameLayout.LayoutParams(-1,-1));
  root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(12),dp(18),dp(12),dp(10));
  stage.addView(root,new FrameLayout.LayoutParams(-1,-1));setContentView(stage);
  TextView logo=text("♫ MidiPlay",30);logo.setTypeface(null,Typeface.BOLD);logo.setTextColor(0xffcf9cff);root.addView(logo);
  TextView subtitle=text("SUA MÚSICA. SEU UNIVERSO.",11);subtitle.setTextColor(orange);root.addView(subtitle);
  Button wall=button("▧  Papel de parede");wall.setTextColor(orange);root.addView(wall,new LinearLayout.LayoutParams(-1,dp(42)));wall.setOnClickListener(v->wallpaperOptions());
  EditText input=new EditText(this);input.setSingleLine();input.setHint("Buscar música ou artista");input.setHintTextColor(0xffaab2bf);input.setTextColor(Color.WHITE);input.setBackground(bg(0x88312749));input.setPadding(dp(12),0,dp(12),0);LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,dp(48));ip.topMargin=dp(12);root.addView(input,ip);
  input.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int count){search=s.toString().toLowerCase(Locale.ROOT);render();}public void afterTextChanged(Editable e){}});
  LinearLayout tabs=new LinearLayout(this);root.addView(tabs);Button all=button("Todas"),heart=button("♥ Favoritos"),lists=button("Playlists"),add=button("+");
  for(Button b:new Button[]{all,heart,lists,add}){LinearLayout.LayoutParams tp=new LinearLayout.LayoutParams(0,dp(48),1);tp.setMargins(dp(2),dp(12),dp(2),dp(10));tabs.addView(b,tp);}all.setTextColor(orange);
  all.setOnClickListener(v->{favs=false;selected=null;render();});heart.setOnClickListener(v->{favs=true;selected=null;render();});lists.setOnClickListener(v->choosePlaylist());add.setOnClickListener(v->createPlaylist());
  heading=text("Biblioteca",19);heading.setTypeface(null,Typeface.BOLD);root.addView(heading);
  ScrollView scroll=new ScrollView(this);items=new LinearLayout(this);items.setOrientation(1);scroll.addView(items);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  LinearLayout dock=new LinearLayout(this);dock.setOrientation(1);dock.setPadding(dp(10),dp(8),dp(10),dp(8));dock.setBackground(bg(0xb21a112c));root.addView(dock);
  now=text("♫  Escolha uma música",15);now.setSingleLine(true);now.setEllipsize(TextUtils.TruncateAt.END);dock.addView(now);
  seek=new SeekBar(this);dock.addView(seek);seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onStartTrackingTouch(SeekBar b){}public void onProgressChanged(SeekBar b,int p,boolean user){if(user&&player!=null)player.seekTo(p);}public void onStopTrackingTouch(SeekBar b){}});
  LinearLayout controls=new LinearLayout(this);dock.addView(controls);
  random=button("⇄");Button prev=button("⏮");play=button("▶");play.setTextColor(orange);Button next=button("⏭");loop=button("↻");
  for(Button b:new Button[]{random,prev,play,next,loop})controls.addView(b,new LinearLayout.LayoutParams(0,dp(50),1));
  random.setOnClickListener(v->{shuffle=!shuffle;random.setTextColor(shuffle?orange:Color.WHITE);});
  loop.setOnClickListener(v->{repeat=!repeat;loop.setTextColor(repeat?orange:Color.WHITE);});
  prev.setOnClickListener(v->step(-1));next.setOnClickListener(v->step(1));play.setOnClickListener(v->toggle());
  handler.post(new Runnable(){public void run(){if(player!=null)try{seek.setMax(player.getDuration());seek.setProgress(player.getCurrentPosition());}catch(Exception ignored){}handler.postDelayed(this,600);}});
  render();
 }
 void wallpaperOptions(){
  new AlertDialog.Builder(this).setTitle("Papel de parede").setItems(new String[]{"Escolher foto da galeria","Remover papel de parede"},(dialog,choice)->{
   if(choice==0){Intent intent=new Intent(Intent.ACTION_OPEN_DOCUMENT);intent.addCategory(Intent.CATEGORY_OPENABLE);intent.setType("image/*");intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);startActivityForResult(intent,WALLPAPER_REQUEST);}
   else {getPreferences(0).edit().remove("wallpaper").apply();wallpaper.setImageDrawable(null);}
  }).show();
 }
 void restoreWallpaper(){
  String saved=getPreferences(0).getString("wallpaper",null);
  if(saved!=null)try{wallpaper.setImageURI(Uri.parse(saved));}catch(Exception ignored){getPreferences(0).edit().remove("wallpaper").apply();}
 }
 @Override protected void onActivityResult(int request,int result,Intent data){
  super.onActivityResult(request,result,data);
  if(request==WALLPAPER_REQUEST&&result==RESULT_OK&&data!=null&&data.getData()!=null){
   Uri uri=data.getData();
   try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);wallpaper.setImageURI(uri);getPreferences(0).edit().putString("wallpaper",uri.toString()).apply();}
   catch(Exception e){Toast.makeText(this,"Não foi possível abrir a imagem: "+e.getMessage(),Toast.LENGTH_LONG).show();}
  }
 }
 void requestAudio(){String permission=Build.VERSION.SDK_INT>=33?Manifest.permission.READ_MEDIA_AUDIO:Manifest.permission.READ_EXTERNAL_STORAGE;if(checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED)scan();else requestPermissions(new String[]{permission},17);}
 @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] results){super.onRequestPermissionsResult(request,permissions,results);if(request==17&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED)scan();else Toast.makeText(this,"Permita acesso aos arquivos de áudio",Toast.LENGTH_LONG).show();}
 void scan(){songs.clear();Uri base=MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;String[] fields={MediaStore.Audio.Media._ID,MediaStore.Audio.Media.TITLE,MediaStore.Audio.Media.ARTIST};
  try(Cursor cursor=getContentResolver().query(base,fields,null,null,MediaStore.Audio.Media.TITLE+" COLLATE NOCASE ASC")){if(cursor!=null)while(cursor.moveToNext()){long id=cursor.getLong(0);songs.add(new Song(id,cursor.getString(1),cursor.getString(2),ContentUris.withAppendedId(base,id)));}}catch(Exception e){Toast.makeText(this,e.getMessage(),Toast.LENGTH_LONG).show();}render();
 }
 boolean included(Song s){return (!favs||favorites.contains(s.id))&&(selected==null||playlists.containsKey(selected)&&playlists.get(selected).contains(s.id));}
 void render(){if(items==null)return;items.removeAllViews();heading.setText(favs?"♥ Favoritos":selected==null?"Todas as músicas · "+songs.size():selected);
  int count=0;for(Song s:songs){if(!included(s)||!(s.title+" "+s.artist).toLowerCase(Locale.ROOT).contains(search))continue;count++;
   LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(8),dp(5),dp(5),dp(5));row.setBackground(bg(0x663e2a55));LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,dp(72));rp.bottomMargin=dp(5);items.addView(row,rp);
   TextView note=text("♫",23);note.setTextColor(orange);note.setBackground(bg(0x55472a69));note.setGravity(Gravity.CENTER);row.addView(note,new LinearLayout.LayoutParams(dp(43),dp(43)));
   LinearLayout labels=new LinearLayout(this);labels.setOrientation(1);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.leftMargin=dp(12);row.addView(labels,lp);
   TextView title=text(s.title,14);title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);labels.addView(title);
   TextView artist=text(s.artist==null?"Artista desconhecido":s.artist,11);artist.setTextColor(0xffaeb6c5);labels.addView(artist);
   Button favorite=button(favorites.contains(s.id)?"♥":"♡");favorite.setTextColor(orange);row.addView(favorite,new LinearLayout.LayoutParams(dp(43),dp(48)));favorite.setOnClickListener(v->{if(!favorites.add(s.id))favorites.remove(s.id);save();render();});
   Button plus=button("+");row.addView(plus,new LinearLayout.LayoutParams(dp(37),dp(48)));plus.setOnClickListener(v->addToPlaylist(s));
   row.setOnClickListener(v->playSong(s));
  }
  if(count==0){TextView empty=text("Nenhum áudio encontrado. Verifique as permissões ou a lista.",14);empty.setPadding(0,dp(30),0,0);items.addView(empty);}
 }
 void playSong(Song s){queue.clear();for(Song song:songs)if(included(song))queue.add(song);position=queue.indexOf(s);if(position<0){queue.add(s);position=queue.size()-1;}start(s);}
 void start(Song s){try{if(player!=null)player.release();player=new MediaPlayer();player.setDataSource(this,s.uri);player.setAudioAttributes(new android.media.AudioAttributes.Builder().setUsage(android.media.AudioAttributes.USAGE_MEDIA).setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC).build());player.setOnCompletionListener(mp->{if(repeat)start(s);else step(1);});player.prepare();player.start();now.setText(s.title+" — "+s.artist);play.setText("Ⅱ");}catch(Exception e){Toast.makeText(this,"Erro ao tocar: "+e.getMessage(),Toast.LENGTH_LONG).show();}}
 void toggle(){if(player==null){if(!songs.isEmpty())playSong(songs.get(0));return;}if(player.isPlaying()){player.pause();play.setText("▶");}else{player.start();play.setText("Ⅱ");}}
 void step(int delta){if(queue.isEmpty())return;position=shuffle?new Random().nextInt(queue.size()):(position+delta+queue.size())%queue.size();start(queue.get(position));}
 void createPlaylist(){EditText field=new EditText(this);new AlertDialog.Builder(this).setTitle("Nova playlist").setView(field).setPositiveButton("Criar",(d,w)->{String name=field.getText().toString().trim();if(!name.isEmpty()){playlists.putIfAbsent(name,new LinkedHashSet<>());selected=name;favs=false;save();render();}}).setNegativeButton("Cancelar",null).show();}
 void choosePlaylist(){if(playlists.isEmpty()){createPlaylist();return;}String[] names=playlists.keySet().toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Playlists").setItems(names,(d,i)->{selected=names[i];favs=false;render();}).setNeutralButton("Excluir lista",(d,i)->deletePlaylist()).setNegativeButton("Fechar",null).show();}
 void deletePlaylist(){if(selected==null){Toast.makeText(this,"Abra a playlist que deseja excluir",Toast.LENGTH_SHORT).show();return;}new AlertDialog.Builder(this).setTitle("Excluir "+selected+"?").setPositiveButton("Excluir",(d,w)->{playlists.remove(selected);selected=null;save();render();}).setNegativeButton("Cancelar",null).show();}
 void addToPlaylist(Song s){if(playlists.isEmpty()){createPlaylist();return;}String[] names=playlists.keySet().toArray(new String[0]);new AlertDialog.Builder(this).setTitle("Adicionar à playlist").setItems(names,(d,i)->{playlists.get(names[i]).add(s.id);save();Toast.makeText(this,"Adicionado a "+names[i],Toast.LENGTH_SHORT).show();}).show();}
 void save(){org.json.JSONArray fav=new org.json.JSONArray();for(Long id:favorites)fav.put(id);org.json.JSONObject lists=new org.json.JSONObject();try{for(String name:playlists.keySet()){org.json.JSONArray ids=new org.json.JSONArray();for(Long id:playlists.get(name))ids.put(id);lists.put(name,ids);}}catch(Exception ignored){}getPreferences(0).edit().putString("fav",fav.toString()).putString("lists",lists.toString()).apply();}
 void load(){try{org.json.JSONArray fav=new org.json.JSONArray(getPreferences(0).getString("fav","[]"));for(int i=0;i<fav.length();i++)favorites.add(fav.getLong(i));org.json.JSONObject lists=new org.json.JSONObject(getPreferences(0).getString("lists","{}"));Iterator<String> keys=lists.keys();while(keys.hasNext()){String name=keys.next();org.json.JSONArray a=lists.getJSONArray(name);LinkedHashSet<Long> ids=new LinkedHashSet<>();for(int i=0;i<a.length();i++)ids.add(a.getLong(i));playlists.put(name,ids);}}catch(Exception ignored){}}
 @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);if(player!=null)player.release();super.onDestroy();}
}
