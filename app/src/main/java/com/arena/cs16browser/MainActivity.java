package com.arena.cs16browser;

import android.app.*;
import android.os.*;
import android.content.*;
import android.net.Uri;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends Activity {
    private static final int BG=Color.rgb(16,21,29), PANEL=Color.rgb(24,33,44), TEXT=Color.rgb(232,238,245), MUTED=Color.rgb(152,168,184), ORANGE=Color.rgb(255,155,53);
    private final ExecutorService pool=Executors.newFixedThreadPool(4);
    private LinearLayout list;
    private TextView status;
    private final Map<String,TextView> rowViews=new LinkedHashMap<>();
    private final Map<String,String> results=new ConcurrentHashMap<>();
    private ArrayList<String> addresses=new ArrayList<>();

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);
        addresses=new ArrayList<>(getPreferences(0).getStringSet("servers", new HashSet<>()));
        buildUi(); render(); refreshAll();
    }

    private void buildUi() {
        ScrollView scroll=new ScrollView(this); scroll.setBackgroundColor(BG);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setPadding(dp(20),dp(18),dp(20),dp(20)); scroll.addView(root);
        TextView title=text("CS 1.6 SERVER BROWSER",20,TEXT,true); root.addView(title);
        TextView sub=text("Favorites · Server status · Player counts",13,MUTED,false); LinearLayout.LayoutParams sp=params(-1,-2); sp.bottomMargin=dp(18); root.addView(sub,sp);
        LinearLayout actions=new LinearLayout(this); actions.setOrientation(LinearLayout.HORIZONTAL);
        Button add=button("＋  Add server",true); add.setOnClickListener(v->addDialog()); actions.addView(add,new LinearLayout.LayoutParams(0,dp(48),1));
        Button refresh=button("↻  Refresh",false); LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,dp(48),1); rp.leftMargin=dp(8); refresh.setOnClickListener(v->refreshAll()); actions.addView(refresh,rp); root.addView(actions);
        status=text("Add a server as IP:port (port defaults to 27015).",12,MUTED,false); LinearLayout.LayoutParams stp=params(-1,-2); stp.topMargin=dp(12); stp.bottomMargin=dp(12); root.addView(status,stp);
        list=new LinearLayout(this); list.setOrientation(LinearLayout.VERTICAL); root.addView(list);
        TextView note=text("Server must allow UDP queries. Player names may not be available on every server.",12,MUTED,false); LinearLayout.LayoutParams np=params(-1,-2); np.topMargin=dp(16); root.addView(note,np);
        setContentView(scroll);
    }

    private void render() {
        list.removeAllViews(); rowViews.clear();
        if(addresses.isEmpty()){ TextView empty=text("No favorites yet. Tap Add server to get started.",14,MUTED,false); empty.setPadding(dp(4),dp(18),dp(4),dp(18)); list.addView(empty); return; }
        for(String addr:addresses) {
            LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(dp(14),dp(12),dp(14),dp(12));
            GradientDrawable bg=new GradientDrawable(); bg.setColor(PANEL); bg.setCornerRadius(dp(12)); card.setBackground(bg);
            LinearLayout.LayoutParams cp=params(-1,-2); cp.bottomMargin=dp(10); list.addView(card,cp);
            TextView tv=text(addr+"\n"+results.getOrDefault(addr,"Checking…"),14,TEXT,true); rowViews.put(addr,tv); card.addView(tv,new LinearLayout.LayoutParams(-1,-2));
            LinearLayout controls=new LinearLayout(this); controls.setGravity(Gravity.RIGHT); Button connect=button("Connect",true); connect.setOnClickListener(v->connect(addr)); controls.addView(connect);
            Button remove=button("Remove",false); LinearLayout.LayoutParams rm=params(-2,dp(40)); rm.leftMargin=dp(8); remove.setOnClickListener(v->{addresses.remove(addr); results.remove(addr); save(); render();}); controls.addView(remove,rm);
            LinearLayout.LayoutParams bp=params(-1,-2); bp.topMargin=dp(8); card.addView(controls,bp);
        }
    }

    private void addDialog(){
        EditText input=new EditText(this); input.setSingleLine(true); input.setHint("example: 1.2.3.4:27015"); input.setTextColor(TEXT); input.setHintTextColor(MUTED); input.setPadding(dp(12),dp(6),dp(12),dp(6));
        new AlertDialog.Builder(this).setTitle("Add CS 1.6 server").setView(input).setNegativeButton("Cancel",null).setPositiveButton("Add",(d,w)->{
            try { String addr=normalize(input.getText().toString()); if(!addresses.contains(addr)){addresses.add(addr);save();render();query(addr);} }
            catch(Exception e){new AlertDialog.Builder(this).setMessage("Enter a valid hostname or IP and optional port. Example: 1.2.3.4:27015").setPositiveButton("OK",null).show();}
        }).show();
    }

    private String normalize(String s)throws Exception { s=s.trim(); if(s.isEmpty())throw new Exception(); String host=s; int port=27015; int i=s.lastIndexOf(':'); if(i>0){host=s.substring(0,i);port=Integer.parseInt(s.substring(i+1));} if(host.isEmpty()||port<1||port>65535)throw new Exception(); return host+":"+port; }
    private void save(){ getPreferences(0).edit().putStringSet("servers",new HashSet<>(addresses)).apply(); }
    private void refreshAll(){ if(addresses.isEmpty()){status.setText("No favorites yet. Add a server address above.");return;} for(String a:new ArrayList<>(addresses))query(a); }

    private void query(String address){
        results.put(address,"Checking server…"); updateRow(address);
        pool.execute(()->{String info; try{info=queryInfo(address);}catch(Exception e){info="Offline / no query reply";} results.put(address,info); runOnUiThread(()->updateRow(address));});
    }
    private void updateRow(String addr){ TextView tv=rowViews.get(addr); if(tv!=null)tv.setText(addr+"\n"+results.getOrDefault(addr,"Checking…")); status.setText("Updated: "+addr); }

    private String queryInfo(String address)throws Exception {
        int cut=address.lastIndexOf(':'); String host=address.substring(0,cut); int port=Integer.parseInt(address.substring(cut+1));
        InetAddress ip=InetAddress.getByName(host); byte[] request=new byte[]{-1,-1,-1,-1,'T','S','o','u','r','c','e',' ','E','n','g','i','n','e',' ','Q','u','e','r','y',0};
        long start=System.nanoTime(); byte[] packet;
        try(DatagramSocket socket=new DatagramSocket()){
            socket.setSoTimeout(2500); socket.send(new DatagramPacket(request,request.length,ip,port));
            byte[] buf=new byte[4096]; DatagramPacket response=new DatagramPacket(buf,buf.length); socket.receive(response); packet=Arrays.copyOf(buf,response.getLength());
            if(packet.length>5&&packet[4]=='A'){
                byte[] challenge=Arrays.copyOfRange(packet,5,packet.length); byte[] retry=Arrays.copyOf(request,request.length+challenge.length); System.arraycopy(challenge,0,retry,request.length,challenge.length);
                socket.send(new DatagramPacket(retry,retry.length,ip,port)); response=new DatagramPacket(buf,buf.length); socket.receive(response); packet=Arrays.copyOf(buf,response.getLength());
            }
        }
        int ping=(int)((System.nanoTime()-start)/1_000_000L);
        return parseInfo(packet,ping);
    }

    private String parseInfo(byte[] p,int ping)throws Exception {
        if(p.length<6||p[0]!=-1||p[1]!=-1||p[2]!=-1||p[3]!=-1)throw new IOException("Invalid response");
        int type=p[4]&255, pos=5; String name,map; int players,max;
        if(type=='m') { // GoldSrc/CS 1.6 info response
            pos=skipString(p,pos); name=readString(p,pos); pos=skipString(p,pos); // name then map
            map=readString(p,pos); pos=skipString(p,pos); pos=skipString(p,pos); // folder, game
            if(pos+2>p.length)throw new IOException("Short GoldSrc response"); players=p[pos++]&255; max=p[pos++]&255;
        } else if(type=='I') { // Source-style info response, if provided by a server
            if(pos>=p.length)throw new IOException("Short response"); pos++; // protocol
            name=readString(p,pos); pos=skipString(p,pos); map=readString(p,pos); pos=skipString(p,pos); pos=skipString(p,pos);
            if(pos+2>p.length)throw new IOException("Short response"); pos++; pos++; players=p[pos++]&255; max=p[pos++]&255;
        } else throw new IOException("Unsupported server response");
        return name+"\nMap: "+map+"   Players: "+players+"/"+max+"   Ping: "+ping+" ms";
    }
    private int skipString(byte[] p,int start)throws Exception { while(start<p.length&&p[start]!=0)start++; if(start>=p.length)throw new IOException("Malformed response"); return start+1; }
    private String readString(byte[] p,int start)throws Exception { int end=start; while(end<p.length&&p[end]!=0)end++; if(end>=p.length)throw new IOException("Malformed response"); return new String(p,start,end-start,StandardCharsets.ISO_8859_1); }

    private void connect(String addr){try{Intent i=new Intent(Intent.ACTION_VIEW,Uri.parse("steam://connect/"+addr));startActivity(i);}catch(Exception e){new AlertDialog.Builder(this).setMessage("No Steam handler found. Install Steam and CS 1.6, then try again.").setPositiveButton("OK",null).show();}}
    private TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(this);v.setText(s);v.setTextSize(size);v.setTextColor(color);if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return v;}
    private Button button(String s,boolean primary){Button b=new Button(this);b.setText(s);b.setTextSize(12);b.setAllCaps(false);b.setTextColor(primary?Color.rgb(25,25,25):TEXT);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(primary?ORANGE:Color.rgb(38,52,66)));return b;}
    private LinearLayout.LayoutParams params(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    @Override protected void onDestroy(){super.onDestroy();pool.shutdownNow();}
}
