package com.personal.stockmonitor;import android.webkit.CookieManager;
import android.app.*;import android.os.*;import android.content.*;import android.webkit.*;import android.widget.*;import android.view.*;import android.text.*;import java.util.*;import java.io.*;import java.net.*;import java.math.*;import java.time.*;
public class MainActivity extends Activity {
 static final String BASE="https://www.acekenvueindia.com", URL=BASE+"/reports/CurrentStockReport.csv";
 Handler handler=new Handler(); LinearLayout root,list; TextView status; EditText search; WebView web; boolean busy=false,login=false,active=false; int seq=1; String filter="All"; Map<String,Item> items=new TreeMap<>();
 static class Item {String name,code,mrp; BigDecimal qty=BigDecimal.ZERO;}
 Runnable tick=new Runnable(){public void run(){if(active&&!login)refresh();handler.postDelayed(this,300000);}};
 public void onCreate(Bundle b){super.onCreate(b); NotificationManager n=getSystemService(NotificationManager.class);n.createNotificationChannel(new NotificationChannel("stock","Stock updates",NotificationManager.IMPORTANCE_DEFAULT));if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);try{items=parse(new String(openFileInput("stock.csv").readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));}catch(Exception ignored){} dashboard();}
 protected void onResume(){super.onResume();active=true;handler.removeCallbacks(tick);handler.post(tick);} protected void onPause(){active=false;handler.removeCallbacks(tick);super.onPause();}
 LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);l.setPadding(20,20,20,20);return l;} Button button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setOnClickListener(v->r.run());return b;}
 void dashboard(){login=false;root=column();setContentView(root);TextView title=new TextView(this);title.setText("Kenvue Stock Monitor");title.setTextSize(25);root.addView(title);status=new TextView(this);status.setText("Cached stock • "+getPreferences(0).getString("updated","Never updated"));root.addView(status);root.addView(button("Company login",()->showLogin()));root.addView(button("Refresh now",()->refresh()));root.addView(button("Import CSV",()->{Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("*/*");i.addCategory(Intent.CATEGORY_OPENABLE);startActivityForResult(i,2);}));search=new EditText(this);search.setHint("Search item or code");root.addView(search);Spinner spinner=new Spinner(this);spinner.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"All","Available","Low","Out"}));root.addView(spinner);ScrollView sc=new ScrollView(this);list=column();sc.addView(list);root.addView(sc,new LinearLayout.LayoutParams(-1,0,1));search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int c,int f){}public void onTextChanged(CharSequence s,int a,int b,int c){render();}public void afterTextChanged(Editable e){}});spinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){public void onNothingSelected(AdapterView<?> a){}public void onItemSelected(AdapterView<?> a,View v,int p,long id){filter=a.getItemAtPosition(p).toString();render();}});render();}
 void showLogin() {
    login = true;
    LinearLayout l = column();
    setContentView(l);

    l.addView(button("Done — return to stock", () -> {
        CookieManager.getInstance().flush();
        dashboard();
        refresh();
    }));

    web = new WebView(this);

    WebSettings s = web.getSettings();
    s.setJavaScriptEnabled(true);
    s.setDomStorageEnabled(true);
    s.setUseWideViewPort(true);
    s.setLoadWithOverviewMode(true);
    s.setSupportZoom(true);
    s.setBuiltInZoomControls(true);
    s.setDisplayZoomControls(false);
    s.setSupportMultipleWindows(true);
    s.setJavaScriptCanOpenWindowsAutomatically(false);

    s.setUserAgentString("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36");

    WebViewClient client = new WebViewClient() {
        @Override
        public boolean shouldOverrideUrlLoading(
                WebView w, WebResourceRequest r) {
            return !"https".equals(r.getUrl().getScheme())
                || !Arrays.asList(
                    "www.acekenvueindia.com",
                    "acekenvueindia.com"
                ).contains(r.getUrl().getHost());
        }
    };

    web.setWebViewClient(client);

    web.setWebChromeClient(new WebChromeClient() {
        @Override
        public boolean onCreateWindow(
                WebView view, boolean isDialog,
                boolean isUserGesture, Message resultMsg) {

            if (!isUserGesture) return false;

            WebView popup = new WebView(MainActivity.this);
            popup.getSettings().setJavaScriptEnabled(true);
            popup.getSettings().setDomStorageEnabled(true);
            popup.getSettings().setUseWideViewPort(true);
            popup.getSettings().setLoadWithOverviewMode(true);
            popup.getSettings().setUserAgentString(
                web.getSettings().getUserAgentString());
            popup.setWebViewClient(client);

            Dialog dialog = new Dialog(MainActivity.this);
            dialog.setContentView(popup);
            dialog.setOnDismissListener(d -> popup.destroy());

            popup.setWebChromeClient(new WebChromeClient() {
                @Override
                public void onCloseWindow(WebView window) {
                    dialog.dismiss();
                }
            });

            dialog.show();
            dialog.getWindow().setLayout(-1, -1);

            WebView.WebViewTransport transport =
                (WebView.WebViewTransport) resultMsg.obj;

            transport.setWebView(popup);
            resultMsg.sendToTarget();
            return true;
        }
    });

    l.addView(web, new LinearLayout.LayoutParams(-1, 0, 1));
    web.loadUrl(BASE);
}
 void render(){if(login||list==null)return;list.removeAllViews();String q=search.getText().toString().toLowerCase(Locale.ROOT);for(Item i:items.values()){int sign=i.qty.signum();boolean low=sign>0&&i.qty.compareTo(BigDecimal.TEN)<=0;if(!(i.name.toLowerCase(Locale.ROOT).contains(q)||i.code.toLowerCase(Locale.ROOT).contains(q)))continue;if(filter.equals("Available")&&sign<=0||filter.equals("Low")&&!low||filter.equals("Out")&&sign>0)continue;TextView t=new TextView(this);t.setText(i.name+"\nCode: "+i.code+"   MRP: ₹"+i.mrp+"\nQuantity: "+i.qty.stripTrailingZeros().toPlainString()+"   "+(sign<=0?"OUT":low?"LOW":"AVAILABLE"));t.setTextSize(17);t.setPadding(0,16,0,16);list.addView(t);}}
 void refresh(){if(busy||login)return;busy=true;String cookie=CookieManager.getInstance().getCookie(URL);status.setText("Checking report…");new Thread(()->{try{HttpURLConnection c=(HttpURLConnection)new java.net.URL(URL).openConnection();c.setInstanceFollowRedirects(false);c.setConnectTimeout(20000);c.setReadTimeout(30000);c.setUseCaches(false);if(cookie!=null)c.setRequestProperty("Cookie",cookie);if(c.getResponseCode()!=200)throw new IOException("Login or report unavailable");String csv;try(InputStream in=c.getInputStream()){csv=new String(in.readNBytes(10000001),java.nio.charset.StandardCharsets.UTF_8);}finally{c.disconnect();}if(csv.length()>10000000)throw new IOException("Report too large");Map<String,Item> next=parse(csv);runOnUiThread(()->accept(csv,next,true));}catch(Exception e){runOnUiThread(()->{busy=false;if(!login)status.setText("Refresh failed — sign in again or import CSV. Cached data retained.");});}}).start();}
 void accept(String csv,Map<String,Item> next,boolean online){busy=false;try(FileOutputStream f=openFileOutput("stock.csv",MODE_PRIVATE)){f.write(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8));}catch(Exception e){status.setText("Unable to save report");return;}int restock=0,out=0,low=0;for(String k:next.keySet()){Item a=items.get(k),b=next.get(k);if(a==null)continue;if(a.qty.signum()<=0&&b.qty.signum()>0)restock++;if(a.qty.signum()>0&&b.qty.signum()<=0)out++;if(a.qty.compareTo(BigDecimal.TEN)>0&&b.qty.signum()>0&&b.qty.compareTo(BigDecimal.TEN)<=0)low++;}items=next;String now=ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).toString();getPreferences(0).edit().putString("updated",now).apply();if(!login){status.setText((online?"Downloaded":"Imported")+" • "+now);render();}if(restock+out+low>0)notifyUser("Stock changes",restock+" restocked, "+out+" out, "+low+" low");ZonedDateTime z=ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));String day=z.toLocalDate().toString();if(z.getHour()>=10&&!day.equals(getPreferences(0).getString("daily",""))){notifyUser("Daily stock report",items.size()+" product/MRP combinations in latest report");getPreferences(0).edit().putString("daily",day).apply();}}
 void notifyUser(String title,String msg){try{getSystemService(NotificationManager.class).notify(seq++,new Notification.Builder(this,"stock").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(msg).build());}catch(SecurityException ignored){}}
 protected void onActivityResult(int r,int c,Intent d){super.onActivityResult(r,c,d);if(r==2&&c==RESULT_OK&&d!=null){try(InputStream in=getContentResolver().openInputStream(d.getData())){String s=new String(in.readNBytes(10000001),java.nio.charset.StandardCharsets.UTF_8);if(s.length()>10000000)throw new IOException();accept(s,parse(s),false);}catch(Exception e){status.setText("Invalid CSV — existing stock retained");}}}
 static Map<String,Item> parse(String s)throws Exception{List<List<String>> rows=new ArrayList<>();List<String> row=new ArrayList<>();StringBuilder cell=new StringBuilder();boolean quote=false;for(int p=0;p<s.length();p++){char ch=s.charAt(p);if(ch=='"'){if(quote&&p+1<s.length()&&s.charAt(p+1)=='"'){cell.append('"');p++;}else quote=!quote;}else if(!quote&&(ch==','||ch=='\n'||ch=='\r')){row.add(cell.toString());cell.setLength(0);if(ch!=','){rows.add(row);row=new ArrayList<>();if(ch=='\r'&&p+1<s.length()&&s.charAt(p+1)=='\n')p++;}}else cell.append(ch);}if(quote)throw new IOException();if(cell.length()>0||!row.isEmpty()){row.add(cell.toString());rows.add(row);}if(rows.isEmpty())throw new IOException();List<String> h=rows.remove(0);for(int j=0;j<h.size();j++)h.set(j,h.get(j).replace("\uFEFF","").trim());int code=h.indexOf("Product Code"),name=h.indexOf("Product Description"),mrp=h.indexOf("MRP"),qty=h.indexOf("Saleable Stock"),god=h.indexOf("Godown Name");if(Math.min(Math.min(code,name),Math.min(mrp,Math.min(qty,god)))<0)throw new IOException("Wrong columns");Map<String,Item> map=new TreeMap<>();for(List<String> r:rows){if(r.size()==1&&r.get(0).trim().isEmpty())continue;if(r.size()!=h.size())throw new IOException("Invalid row");if(!r.get(god).trim().equalsIgnoreCase("Main Godown"))continue;String c=r.get(code).trim(),m=new BigDecimal(r.get(mrp).trim()).stripTrailingZeros().toPlainString();if(c.isEmpty())throw new IOException();String k=c+"|"+m;Item i=map.get(k);if(i==null){i=new Item();i.code=c;i.mrp=m;i.name=r.get(name);map.put(k,i);}i.qty=i.qty.add(new BigDecimal(r.get(qty).trim()));}if(map.isEmpty())throw new IOException("Empty report");return map;}
}
