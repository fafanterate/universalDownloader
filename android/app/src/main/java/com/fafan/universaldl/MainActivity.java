package com.fafan.universaldl;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import org.json.*;
import java.net.*;
import java.io.*;

public class MainActivity extends Activity {
    EditText urlInput;
    Spinner platform;
    TextView status, results;
    LinearLayout list;
    final String[] names = {"Threads","Instagram / Facebook","TikTok","Twitter / X","YouTube","Reddit","Pinterest","Spotify"};
    final String[] endpoints = {"threads","meta","tiktok","twitter","youtube","reddit","pinterest","spotify"};

    public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(1); root.setPadding(24,32,24,24);
        root.setBackgroundColor(0xFF10131A);
        TextView title = new TextView(this); title.setText("UNIVERSAL DOWNLOADER");
        title.setTextSize(22); title.setTextColor(0xFFFFFFFF); title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1,-2));
        TextView hint = new TextView(this); hint.setText("Tempel tautan media untuk mengunduh");
        hint.setTextColor(0xFFB8C0CC); hint.setPadding(0,12,0,18); root.addView(hint);
        platform = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, names);
        platform.setAdapter(ad); root.addView(platform);
        urlInput = new EditText(this); urlInput.setSingleLine(true); urlInput.setHint("https://...");
        urlInput.setTextColor(0xFFFFFFFF); urlInput.setHintTextColor(0xFF8892A0);
        root.addView(urlInput);
        Button go = new Button(this); go.setText("CARI MEDIA");
        root.addView(go);
        status = new TextView(this); status.setTextColor(0xFFFFD166); status.setPadding(0,16,0,8); root.addView(status);
        ScrollView scroll = new ScrollView(this); list = new LinearLayout(this); list.setOrientation(1);
        scroll.addView(list); root.addView(scroll, new LinearLayout.LayoutParams(-1,0,1));
        setContentView(root);
        go.setOnClickListener(v -> search());
    }

    void search() {
        String link = urlInput.getText().toString().trim();
        if (!link.startsWith("http")) { status.setText("Masukkan tautan yang benar."); return; }
        status.setText("Memproses..."); list.removeAllViews();
        final String endpoint = endpoints[platform.getSelectedItemPosition()];
        new Thread(() -> {
            try {
                URL u = new URL("http://127.0.0.1:3000/api/" + endpoint + "/download?url=" + URLEncoder.encode(link,"UTF-8"));
                HttpURLConnection c = (HttpURLConnection)u.openConnection();
                c.setConnectTimeout(20000); c.setReadTimeout(60000);
                InputStream in = c.getInputStream();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192]; int n;
                while ((n=in.read(buf))!=-1) out.write(buf,0,n);
                JSONObject json = new JSONObject(out.toString("UTF-8"));
                runOnUiThread(() -> showResults(json));
            } catch(Exception e) {
                runOnUiThread(() -> status.setText("Gagal. Pastikan server Termux berjalan di port 3000. " + e.getMessage()));
            }
        }).start();
    }

    void showResults(JSONObject json) {
        list.removeAllViews();
        if (!json.optBoolean("success", false)) { status.setText("Media tidak ditemukan."); return; }
        JSONArray urls = new JSONArray(); collect(json.opt("data"), urls);
        if (urls.length()==0) { status.setText("Tidak ada tautan unduhan pada hasil."); return; }
        status.setText(urls.length()+" tautan ditemukan.");
        for (int i=0;i<urls.length();i++) {
            String link = urls.optString(i);
            Button b = new Button(this); b.setText("UNDUH FILE "+(i+1));
            list.addView(b);
            b.setOnClickListener(v -> download(link));
        }
    }

    void collect(Object value, JSONArray found) {
        if (value instanceof JSONObject) {
            JSONObject o=(JSONObject)value;
            for (java.util.Iterator<String> it=o.keys();it.hasNext();) {
                String k=it.next(); Object v=o.opt(k);
                if (v instanceof String && ((String)v).startsWith("http") &&
                    (k.equalsIgnoreCase("url") || k.toLowerCase().contains("download"))) {
                    String s=(String)v; boolean exists=false;
                    for(int i=0;i<found.length();i++) if(s.equals(found.optString(i))) exists=true;
                    if(!exists) found.put(s);
                } else collect(v,found);
            }
        } else if(value instanceof JSONArray) {
            JSONArray a=(JSONArray)value; for(int i=0;i<a.length();i++) collect(a.opt(i),found);
        }
    }

    void download(String link) {
        try {
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(link));
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "UniversalDL_"+System.currentTimeMillis());
            ((DownloadManager)getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(r);
            status.setText("Unduhan dimulai. Cek folder Download.");
        } catch(Exception e) { status.setText("Gagal mengunduh: "+e.getMessage()); }
    }
}
