package com.sirena.stickers;

import android.annotation.SuppressLint;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.webkit.*;
import android.widget.*;
import org.json.JSONObject;
import java.io.File;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;

public final class BrowserActivity extends Activity {
    private WebView web;
    private EditText address;
    private TextView detected,loadStatus;
    private Button back,forward,importVideo,importMoment,pageButton;private LinearLayout mediaActions;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private boolean active,busy,checking,addressEditing,pageLoading,audioMode;
    private int generation;
    private String currentPage="", mediaPage="", mediaSrc="";
    private int moment,markedStart=-1; private String markedMedia=""; private Button markStart;
    private boolean playing,protectedMedia,detectedVideo;
    private AtomicBoolean cancel;
    private ProgressDialog progress;

    // Observe visible HTML video elements only. No JavaScript bridge, network interception,
    // cookies, player decryption, cross-origin frames or automatic downloading.
    private static final String PROBE="""
        (() => {
          const videos=Array.from(document.querySelectorAll('video')).filter(v=>{
            const r=v.getBoundingClientRect(),s=getComputedStyle(v);
            return r.width>30&&r.height>30&&r.bottom>0&&r.right>0&&r.top<innerHeight&&r.left<innerWidth
                &&s.visibility!=='hidden'&&s.display!=='none'&&v.readyState>=1
                &&(v.currentSrc||v.src||v.srcObject);
          });
          videos.sort((a,b)=>Number(a.paused)-Number(b.paused)||
            (b.getBoundingClientRect().width*b.getBoundingClientRect().height-
             a.getBoundingClientRect().width*a.getBoundingClientRect().height));
          const v=videos[0];
          if(!v)return {page:location.href,found:false};
          let link='';
          const article=v.closest('article');
          if(article){
            for(const a of article.querySelectorAll('a[href]')){
              try{
                const u=new URL(a.href,location.href);
                if(u.origin===location.origin&&/\\/(reels?|p|tv)\\/[A-Za-z0-9_-]+\\/?$/.test(u.pathname)){
                  link=u.href;break;
                }
              }catch(e){}
            }
          }
          return {page:location.href,found:true,src:v.currentSrc||v.src||'',link:link,
            time:Number.isFinite(v.currentTime)?v.currentTime:0,playing:!v.paused&&!v.ended,
            protectedMedia:!!(v.mediaKeys||v.webkitKeys||v.srcObject)};
        })()
        """;

    int dp(int n){return Brand.dp(this,n);}
    Button button(String title,int color,int ink,View.OnClickListener cb){
        Button b=new Button(this);b.setText(title);Brand.action(b,color,ink);b.setOnClickListener(cb);return b;
    }
    TextView text(String value,int size,int color){
        TextView t=new TextView(this);Brand.type(t,size,false);t.setTextColor(color);t.setText(value);return t;
    }
    void rowButton(LinearLayout row,Button b,int weight){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(42),weight);
        lp.setMargins(dp(2),0,dp(2),0);row.addView(b,lp);
    }
    void message(String msg){new BrandDialog(this).setMessage(msg).setPositiveButton("Cerrar",null).show();}
    @SuppressLint("SetJavaScriptEnabled")
    @Override public void onCreate(Bundle state){
        super.onCreate(state);audioMode=getIntent().getBooleanExtra("audio_mode",false);
        LinearLayout shell=new LinearLayout(this);shell.setOrientation(LinearLayout.VERTICAL);shell.setBackgroundColor(Brand.BG);
        LinearLayout bar=new LinearLayout(this);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(6),dp(6),dp(6),dp(5));
        Button close=button("‹",Brand.CARD,Brand.WHITE,v->finish());close.setContentDescription("Salir del navegador");close.setTextSize(24);LinearLayout.LayoutParams closeLp=new LinearLayout.LayoutParams(dp(44),dp(46));closeLp.setMarginEnd(dp(5));bar.addView(close,closeLp);
        address=new EditText(this);address.setSingleLine(true);address.setTextColor(Brand.WHITE);address.setHintTextColor(Brand.MUTED);address.setTextSize(14);
        address.setHint(audioMode?"Buscar audio o pegar enlace":"Buscar o pegar dirección");address.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_URI);
        address.setImeOptions(EditorInfo.IME_ACTION_GO);address.setSelectAllOnFocus(true);Brand.field(address);address.setTextSize(14);address.setPadding(dp(10),0,dp(8),0);
        bar.addView(address,new LinearLayout.LayoutParams(0,dp(46),1));Button go=button("Ir",Brand.CYAN,Brand.INK,v->navigate(address.getText().toString()));LinearLayout.LayoutParams goLp=new LinearLayout.LayoutParams(dp(50),dp(46));goLp.setMarginStart(dp(5));bar.addView(go,goLp);shell.addView(bar);
        address.setOnEditorActionListener((v,action,event)->{if(action==EditorInfo.IME_ACTION_GO||(event!=null&&event.getKeyCode()==KeyEvent.KEYCODE_ENTER&&event.getAction()==KeyEvent.ACTION_DOWN)){navigate(address.getText().toString());return true;}return false;});
        address.setOnFocusChangeListener((v,focused)->addressEditing=focused);
        LinearLayout nav=new LinearLayout(this);nav.setPadding(dp(4),0,dp(4),dp(4));
        back=button("‹",Brand.CARD,Brand.WHITE,v->{hideKeyboard();if(web.canGoBack())web.goBack();});back.setContentDescription("Página anterior");
        forward=button("›",Brand.CARD,Brand.WHITE,v->{hideKeyboard();if(web.canGoForward())web.goForward();});forward.setContentDescription("Página siguiente");
        Button refresh=button("↻",Brand.CARD,Brand.WHITE,v->{hideKeyboard();web.reload();});refresh.setContentDescription("Actualizar página");
        Button home=button("Inicio",Brand.CARD,Brand.WHITE,v->navigate(BrowserLinks.HOME));
        rowButton(nav,back,1);rowButton(nav,forward,1);rowButton(nav,refresh,1);rowButton(nav,home,2);shell.addView(nav);
        HorizontalScrollView shortcuts=new HorizontalScrollView(this);shortcuts.setHorizontalScrollBarEnabled(false);
        LinearLayout sites=new LinearLayout(this);sites.setPadding(dp(4),0,dp(4),dp(4));String[] names={"YouTube","Instagram","TikTok","Facebook","Google"},urls={"https://m.youtube.com/","https://www.instagram.com/","https://www.tiktok.com/","https://www.facebook.com/","https://www.google.com/"};
        for(int i=0;i<names.length;i++){final String url=urls[i];Button b=button(names[i],Brand.CARD,Brand.WHITE,v->navigate(url));b.setBackground(Brand.touch(this,Brand.CARD,0xff704a91,13));b.setTextSize(13);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(38));lp.setMargins(dp(3),0,dp(3),0);sites.addView(b,lp);}
        shortcuts.addView(sites);shell.addView(shortcuts);
        loadStatus=text("",11,Brand.MUTED);loadStatus.setPadding(dp(8),0,dp(8),0);loadStatus.setVisibility(View.GONE);shell.addView(loadStatus);
        web=new WebView(this);web.setBackgroundColor(Color.WHITE);shell.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(LinearLayout.VERTICAL);bottom.setPadding(dp(8),dp(6),dp(8),dp(6));bottom.setBackground(Brand.outline(this,Brand.CARD,0xff513768,15));
        detected=text("Reproducí un video o mantené presionada una imagen.",13,Brand.MUTED);detected.setPadding(dp(5),dp(5),dp(5),dp(7));bottom.addView(detected);
        LinearLayout actions=new LinearLayout(this);mediaActions=actions;actions.setVisibility(View.GONE);
        importVideo=button(audioMode?"Obtener audio":"Video completo",Brand.CYAN,Brand.INK,v->chooseVideo(false));importMoment=button("Hasta aquí",Brand.PINK,Brand.INK,v->chooseVideo(true));
        rowButton(actions,importVideo,1);markStart=button("Desde aquí",Brand.VIOLET,Brand.WHITE,v->markBeginning());rowButton(actions,markStart,1);rowButton(actions,importMoment,1);bottom.addView(actions);
        pageButton=button(audioMode?"Obtener audio del enlace":"Importar página / enlace",Brand.VIOLET,Brand.WHITE,v->choosePage());bottom.addView(pageButton,new LinearLayout.LayoutParams(-1,dp(44)));
        shell.addView(bottom);setContentView(Brand.fixed(this,shell));
        WebSettings settings=web.getSettings();settings.setJavaScriptEnabled(true);settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setJavaScriptCanOpenWindowsAutomatically(false);settings.setSupportMultipleWindows(false);
        settings.setGeolocationEnabled(false);settings.setSafeBrowsingEnabled(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web,false);
        web.setWebViewClient(new WebViewClient(){
            @Override public boolean shouldOverrideUrlLoading(WebView view,WebResourceRequest req){
                if(!req.isForMainFrame())return false;
                return !BrowserLinks.https(req.getUrl().toString());
            }
            @Override public void onPageStarted(WebView view,String url,android.graphics.Bitmap icon){
                pageLoading=true;pageChanged(url,true);loadStatus.setVisibility(View.VISIBLE);loadStatus.setText("Cargando…");
            }
            @Override public void onPageFinished(WebView view,String url){
                pageLoading=false;pageChanged(url,false);loadStatus.setText("");loadStatus.setVisibility(View.GONE);updateNavigation();
            }
            @Override public void doUpdateVisitedHistory(WebView view,String url,boolean reload){pageChanged(url,reload);updateNavigation();}
            @Override public void onReceivedError(WebView view,WebResourceRequest req,WebResourceError error){
                if(req.isForMainFrame()){pageLoading=false;loadStatus.setVisibility(View.VISIBLE);loadStatus.setText("No se pudo cargar la página. Probá actualizar.");}
            }
            @Override public boolean onRenderProcessGone(WebView view,RenderProcessGoneDetail detail){
                if(view.getParent() instanceof ViewGroup g)g.removeView(view);
                view.destroy();web=null;handler.removeCallbacks(poll);finish();return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient(){
            @Override public void onProgressChanged(WebView view,int value){if(pageLoading)loadStatus.setText(value<100?"Cargando · "+value+"%":"");}
            @Override public void onPermissionRequest(PermissionRequest request){request.deny();}
            @Override public void onGeolocationPermissionsShowPrompt(String origin,GeolocationPermissions.Callback callback){callback.invoke(origin,false,false);}
        });
        web.setDownloadListener((url,userAgent,disposition,mime,length)->{
            if(BrowserLinks.https(url)&&(mime==null||mime.startsWith("video/")||(!audioMode&&mime.startsWith("image/"))||(audioMode&&mime.startsWith("audio/"))||BrowserLinks.directVideo(url)||(audioMode&&BrowserLinks.directAudio(url)))){
                boolean vid=BrowserLinks.directVideo(url)||(mime!=null&&mime.startsWith("video/"));
                askImport(url,false,false,vid,0,currentPage);
            }else message("El navegador solo importa archivos multimedia compatibles.");
        });
        web.setOnLongClickListener(v->{
            if(audioMode)return false;WebView.HitTestResult hit=web.getHitTestResult();
            if(hit!=null&&(hit.getType()==WebView.HitTestResult.IMAGE_TYPE||hit.getType()==WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE)&&BrowserLinks.https(hit.getExtra())){
                String url=hit.getExtra();
                new BrandDialog(this).setTitle("Imagen encontrada").setMessage("¿Importar esta imagen para crear un sticker?").setNegativeButton("Cancelar",null)
                    .setPositiveButton("Importar",(d,w)->askImport(url,false,false,false,0,currentPage)).show();return true;
            }return false;
        });
        updateButtons();
        if(state==null||web.restoreState(state)==null){String initial=getIntent().getStringExtra("browser_url");navigate(BrowserLinks.https(initial)?initial:BrowserLinks.HOME);}
        else {pageChanged(web.getUrl(),true);}
        shell.setFocusableInTouchMode(true);shell.requestFocus();
        if(state==null&&audioMode&&getIntent().getBooleanExtra("audio_paste",false)){String url=getIntent().getStringExtra("browser_url");if(BrowserLinks.https(url))handler.post(()->{if(!isFinishing()&&!isDestroyed())askImport(url,AdvancedImport.supported(url),!BrowserLinks.directAudio(url)&&!BrowserLinks.directVideo(url),true,0,url);});}
    }
    void hideKeyboard(){
        if(address!=null){address.clearFocus();((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(address.getWindowToken(),0);}
        if(web!=null)web.requestFocus();
    }
    void navigate(String raw){
        if(web==null||busy)return;String url=BrowserLinks.address(raw);
        if(url==null){message("Usá una dirección HTTPS o escribí lo que querés buscar.");return;}
        hideKeyboard();pageChanged(url,true);web.loadUrl(url);
    }
    void updateNavigation(){if(web!=null){back.setEnabled(web.canGoBack()&&!busy);forward.setEnabled(web.canGoForward()&&!busy);}}
    void pageChanged(String url,boolean force){
        if(!BrowserLinks.https(url))return;
        if(force||!url.equals(currentPage)){generation++;checking=false;currentPage=url;markedStart=-1;markedMedia="";clearDetection();}
        if(!addressEditing)address.setText(url);
    }
    void clearDetection(){mediaPage="";mediaSrc="";moment=0;detectedVideo=false;playing=false;protectedMedia=false;updateButtons();}
    void updateButtons(){
        boolean usable=detectedVideo&&!protectedMedia&&(!mediaPage.isEmpty()||!mediaSrc.isEmpty());
        importVideo.setEnabled(usable&&!busy);markStart.setEnabled(usable&&!busy);importMoment.setEnabled(usable&&!busy&&moment>=(audioMode?100:200));markStart.setText(markedStart>=0?"Cambiar inicio":"Desde aquí");if(mediaActions!=null)mediaActions.setVisibility(usable?View.VISIBLE:View.GONE);if(markStart.isSelected()!=(markedStart>=0)){markStart.setSelected(markedStart>=0);Brand.action(markStart,markedStart>=0?Brand.YELLOW:Brand.VIOLET,markedStart>=0?Brand.INK:Brand.WHITE);markStart.setTextSize(13);}
        pageButton.setEnabled(!busy);
        if(!detectedVideo)detected.setText(audioMode?"Reproducí un video o audio para encontrar su sonido.":"Reproducí un video o mantené presionada una imagen.");
        else if(protectedMedia)detected.setText("Reproductor protegido: no disponible para importar.");
        else if(!usable)detected.setText("Video detectado · abrí el video individual para importarlo.");
        else detected.setText((playing?"▶ Video detectado":"Video detectado · pausa")+" · "+String.format(Locale.forLanguageTag("es-AR"),"%.1f s",moment/1000.0));
        if(markedStart>=0)detected.append(" · Inicio: "+timeLabel(markedStart));detected.setTextColor(usable?Brand.CYAN:Brand.MUTED);
        updateNavigation();
    }
    final Runnable poll=new Runnable(){@Override public void run(){
        if(!active||web==null)return;
        if(!busy&&!checking&&!pageLoading&&BrowserLinks.https(web.getUrl())){
            checking=true;int token=generation;
            web.evaluateJavascript(audioMode?PROBE.replace("querySelectorAll(\'video\')","querySelectorAll(\'video,audio\')").replace("return r.width>30","return (v.tagName===\'AUDIO\'&&!v.paused&&v.readyState>=1&&!!v.currentSrc)||r.width>30"):PROBE,raw->{
                if(token!=generation)return;checking=false;
                if(!active||busy||web==null)return;
                try{
                    JSONObject j=new JSONObject(raw);String url=j.optString("page","");
                    if(!BrowserLinks.https(url)||!url.equals(web.getUrl()))return;
                    if(!url.equals(currentPage))pageChanged(url,false);
                    if(!j.optBoolean("found")){clearDetection();return;}
                    detectedVideo=true;protectedMedia=j.optBoolean("protectedMedia");playing=j.optBoolean("playing");
                    String link=j.optString("link",""),src=j.optString("src","");
                    mediaPage=BrowserLinks.videoPage(url)?url:BrowserLinks.videoPage(link)?link:"";
                    mediaSrc=(BrowserLinks.directVideo(src)||(audioMode&&BrowserLinks.directAudio(src)))?src:"";
                    // On social feeds require an identifiable post, not a transient CDN address.
                    if(AdvancedImport.supported(url)&&mediaPage.isEmpty())mediaSrc="";
                    moment=BrowserLinks.startMs(j.optDouble("time",0));if(markedStart>=0&&!mediaKey().isEmpty()&&!markedMedia.equals(mediaKey())){markedStart=-1;markedMedia="";}updateButtons();
                }catch(Exception ignored){clearDetection();}
            });
        }
        handler.postDelayed(this,850);
    }};
    String mediaKey(){return !mediaPage.isEmpty()?mediaPage:mediaSrc;}
    String timeLabel(int ms){return String.format(Locale.ROOT,"%d:%04.1f",ms/60000,(ms%60000)/1000.0);}
    // Read the actual player position at the tap, not the previous periodic poll.
    void atMoment(java.util.function.IntConsumer action){
        if(busy||web==null||!detectedVideo||protectedMedia||mediaKey().isEmpty())return;
        final int token=generation;final String key=mediaKey();
        web.evaluateJavascript(audioMode?PROBE.replace("querySelectorAll('video')","querySelectorAll('video,audio')").replace("return r.width>30","return (v.tagName==='AUDIO'&&v.readyState>=1&&!!v.currentSrc)||r.width>30"):PROBE,raw->{
            if(web==null||!active||busy||token!=generation||!key.equals(mediaKey()))return;
            try{JSONObject q=new JSONObject(raw);if(!q.optBoolean("found")||q.optBoolean("protectedMedia")||!currentPage.equals(q.optString("page")))return;
                String page=q.optString("page"),link=q.optString("link"),src=q.optString("src");String actual=BrowserLinks.videoPage(page)?page:BrowserLinks.videoPage(link)?link:src;
                if(!key.equals(actual)){message("Cambió el reproductor. Volvé a marcar el inicio.");return;}
                moment=BrowserLinks.startMs(q.optDouble("time",0));action.accept(moment);
            }catch(Exception ignored){message("No se pudo leer el instante del reproductor.");}
        });
    }
    void markBeginning(){atMoment(ms->{markedStart=ms;markedMedia=mediaKey();updateButtons();Toast.makeText(this,"Inicio marcado: "+timeLabel(ms),Toast.LENGTH_SHORT).show();});}
    void chooseVideo(boolean untilMoment){
        if(busy||!detectedVideo||protectedMedia)return;String url=mediaKey();if(url.isEmpty())return;
        if(!untilMoment){askImport(url,!mediaPage.isEmpty(),false,true,0,currentPage);return;}
        atMoment(ms->{int first=markedStart>=0&&markedMedia.equals(mediaKey())?markedStart:0;
            if(ms-first<(audioMode?100:200)){message("El final debe estar después del inicio. Avanzá el video o marcá otro inicio.");return;}
            askRange(url,!mediaPage.isEmpty(),false,true,first,ms,currentPage);
        });
    }
    void choosePage(){
        if(web==null||busy)return;
        String url=web.getUrl();if(!BrowserLinks.https(url))return;
        if(protectedMedia){message("No se puede importar contenido protegido.");return;}
        boolean advanced=(BrowserLinks.videoPage(url)||audioMode&&AdvancedImport.supported(url))&&AdvancedImport.supported(url);
        askImport(url,advanced,!advanced&&!(audioMode&&(BrowserLinks.directAudio(url)||BrowserLinks.directVideo(url))),advanced,0,url);
    }
    void askImport(String url,boolean advanced,boolean allowPage,boolean videoOnly,int start,String referer){askRange(url,advanced,allowPage,videoOnly,0,start,referer);}
    void askRange(String url,boolean advanced,boolean allowPage,boolean videoOnly,int first,int start,String referer){
        if(busy||!BrowserLinks.https(url))return;
        BrandDialog builder=new BrandDialog(this);builder.setTitle(audioMode?"Obtener solo audio":"Importar al editor")
            .setMessage((start>0?"Tramo: "+timeLabel(first)+" – "+timeLabel(start)+".\n\n":"")+"Usá contenido propio o cuya descarga esté autorizada. No se importan cookies, cuentas ni contenido protegido."+(advanced&&!audioMode?"\n\nCalidad: "+DownloadQuality.label(this):""))
            .setNegativeButton("Cancelar",null).setPositiveButton("Importar",(d,w)->download(url,advanced,allowPage,videoOnly,first,start,referer));
        if(advanced&&!audioMode)builder.setNeutralButton("Calidad",(d,w)->DownloadQuality.choose(this,()->askRange(url,advanced,allowPage,videoOnly,first,start,referer)));builder.show();
    }
    void pauseWebMedia(){
        if(web!=null)web.evaluateJavascript("document.querySelectorAll('video,audio').forEach(m=>m.pause());",null);
    }
    void download(String url,boolean advanced,boolean allowPage,boolean videoOnly,int first,int start,String referer){
        if(busy)return;busy=true;updateButtons();pauseWebMedia();AtomicBoolean stop=new AtomicBoolean(false);cancel=stop;
        ProgressDialog dialog=new BrandDialog.Progress(this);progress=dialog;dialog.setMessage("Analizando contenido…");dialog.setCancelable(false);
        dialog.setButton(DialogInterface.BUTTON_NEGATIVE,"Cancelar",(d,w)->stop.set(true));dialog.show();final long began=android.os.SystemClock.elapsedRealtime();
        io.execute(()->{
            File file=null;LinkImport.Result result=null;String error=null;int low=first,high=start;boolean cropped=false;
            try{
                if(audioMode){
                    if(advanced||!allowPage||BrowserLinks.directAudio(url)||BrowserLinks.directVideo(url))file=AudioImport.get(this,url,advanced,referer,stop,t->showProgress(dialog,stop,t));
                    else{result=LinkImport.fetch(this,url,true,true,referer,stop,t->showProgress(dialog,stop,t));if(result.file()!=null){File video=result.file();try{File audio=new File(AudioImport.root(this),java.util.UUID.randomUUID().toString().replace("-","")+".audio");try{AudioImport.separate(video,audio,stop);file=audio;}catch(Exception ex){audio.delete();file=null;throw ex;}}finally{video.delete();}}}
                }else if(advanced)file=AdvancedImport.get(this,url,stop,t->showProgress(dialog,stop,t));
                else{result=LinkImport.fetch(this,url,allowPage,videoOnly,referer,stop,t->showProgress(dialog,stop,t));file=result.file();}
                if(file!=null&&start>first&&!audioMode){
                    showProgress(dialog,stop,"Preparando tramo seleccionado…");
                    try{RangeClip.Result cut=RangeClip.cut(file,first,start,stop);file.delete();file=cut.file();low=cut.start();high=cut.end();cropped=true;}
                    catch(Exception ex){AdvancedImport.canceled(stop);/* Keep full source, enforce exact range in editor. */}
                }
            }catch(Exception|LinkageError ex){if(file!=null){file.delete();file=null;}error=ex.getMessage()==null?ex.getClass().getSimpleName():ex.getMessage();}
            final File output=file;final LinkImport.Result found=result;final String failure=error;final int rangeStart=low,rangeEnd=high;final boolean trimmed=cropped;
            runOnUiThread(()->{
                if(isDestroyed()||isFinishing()){if(output!=null)output.delete();return;}
                dialog.dismiss();progress=null;cancel=null;busy=false;updateButtons();
                if(stop.get()){if(output!=null)output.delete();return;}
                if(output!=null){if(!audioMode&&!(rangeEnd>rangeStart&&!trimmed))Toast.makeText(this,"Importado en "+PerfTime.seconds(began),Toast.LENGTH_SHORT).show();if(!audioMode&&rangeEnd>rangeStart&&!trimmed)Toast.makeText(this,"La fuente completa se conserva; el editor solo muestra el tramo elegido.",Toast.LENGTH_LONG).show();markedStart=-1;markedMedia="";updateButtons();pauseWebMedia();if(audioMode){setResult(RESULT_OK,new Intent().putExtra("audio_id",output.getName()).putExtra("range_start_ms",rangeStart).putExtra("end_position_ms",rangeEnd));finish();}else startActivity(new Intent(this,EditorActivity.class).putExtra("download_id",output.getName()).putExtra("range_start_ms",rangeStart).putExtra("end_position_ms",rangeEnd).putExtra("range_cropped",trimmed));return;}
                if(found!=null&&!found.candidates().isEmpty()){
                    String[] items=new String[found.candidates().size()];for(int i=0;i<items.length;i++)items[i]=found.candidates().get(i).label();
                    new BrandDialog(this).setTitle("Archivos encontrados").setItems(items,(d,i)->{
                        LinkImport.Candidate c=found.candidates().get(i);askRange(c.url(),false,false,c.video(),first,start,found.pageUrl());
                    }).setNegativeButton("Cancelar",null).show();return;
                }
                String detail=failure==null?"No encontramos un archivo compatible en esta página.":failure.replaceAll("https?://[^\\s]+","[enlace]");
                if(detail.length()>1200)detail=detail.substring(0,1200);
                final String report=detail;
                AlertDialog.Builder err=new BrandDialog(this).setTitle("No se pudo importar").setMessage(report)
                    .setNegativeButton("Cerrar",null).setNeutralButton("Copiar error",(d,w)->{
                        android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                        if(cm!=null)cm.setPrimaryClip(ClipData.newPlainText("Error navegador",report));
                    });
                if(advanced)err.setPositiveButton("Capturador clásico",(d,w)->askRange(url,false,true,true,first,start,referer));
                err.show();
            });
        });
    }
    void showProgress(ProgressDialog dialog,AtomicBoolean stop,String value){runOnUiThread(()->{if(!isDestroyed()&&!stop.get()&&dialog.isShowing())dialog.setMessage(value);});}
    @Override protected void onResume(){super.onResume();active=true;if(web!=null)web.onResume();handler.removeCallbacks(poll);handler.post(poll);}
    @Override protected void onPause(){active=false;handler.removeCallbacks(poll);pauseWebMedia();if(web!=null)web.onPause();super.onPause();}
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);if(web!=null)web.saveState(state);}
    @Override public void onBackPressed(){if(busy){if(cancel!=null)cancel.set(true);return;}if(web!=null&&web.canGoBack())web.goBack();else super.onBackPressed();}
    @Override protected void onDestroy(){
        active=false;handler.removeCallbacksAndMessages(null);if(cancel!=null)cancel.set(true);if(progress!=null)progress.dismiss();io.shutdownNow();
        if(web!=null){web.stopLoading();if(web.getParent() instanceof ViewGroup g)g.removeView(web);web.destroy();web=null;}
        super.onDestroy();
    }
}
