package com.nortecoders.banners;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.provider.MediaStore;
import android.view.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import com.google.android.gms.ads.*;
import com.google.android.gms.ads.interstitial.*;
import com.google.android.gms.ads.rewarded.*;
import org.json.*;
import java.io.*;
import java.net.*;
import java.util.*;

public class MainActivity extends Activity {
    static final int BG=0xFF0B0820, CARD=0xFF1B1440, ACCENT=0xFF00E5FF, GOLD=0xFFFFD54F, TXT=0xFFF5F3FF, MUT=0xFFB8B2D9;
    SharedPreferences prefs;
    BannerRenderer.Modelo modelo = BannerRenderer.MODELOS[0];
    BannerRenderer.Formato formato = BannerRenderer.Formato.STATUS;
    BannerRenderer.Marca marca = BannerRenderer.Marca.RODAPE;
    ImageView preview; TextView planoTxt; LinearLayout adBox, catalogBox;
    JSONArray catalogo; String catalogFiltro="Todos";
    Bitmap logoBmp, fundoBmp;
    // Cartaz/arte automática do banner (filme real, série ou tema): nunca fundo vazio.
    Bitmap arteBmp; String arteChave="";
    static final int PICK_LOGO=41, PICK_FUNDO=42;
    EditText edTitulo, edSub, edSinopse, edPreco, edNome, edWhats;
    CheckBox cbSinopseBanner;
    InterstitialAd interstitial; RewardedAd rewarded;
    long lastInterstitial = 0; boolean especialLiberado = false;
    boolean houseAds = Config.ADS_HOUSE_DEFAULT; int houseIdx = 0;
    static final String[][] HOUSE = {
        {"⭐ Tire os anúncios","Assine o Norte Banners por R$ 9,90/mês ou R$ 49,90/ano: sua marca d'água, todos os banners e zero anúncio. No anual, você ainda ganha 3 meses de Norte Gestor grátis — resgate pelo WhatsApp 93 99208-4808.","planos"},
        {"Norte Gestor","Organize suas cobranças e clientes num aplicativo só, com lembrete automático no WhatsApp. Chame e peça uma demonstração!","whats"},
        {"Norte Painel","Gerencie seus clientes e aplicativos num painel simples e profissional. Chame no WhatsApp e saiba mais!","whats"}};
    final Handler handler = new Handler(Looper.getMainLooper());

    boolean premium(){ return prefs.getLong("premiumUntil",0) > System.currentTimeMillis(); }
    String deviceId(){
        String id = prefs.getString("deviceId",null);
        if (id==null){ id = UUID.randomUUID().toString(); prefs.edit().putString("deviceId",id).apply(); }
        return id;
    }

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        prefs = getSharedPreferences("banners", MODE_PRIVATE);
        logoBmp=loadFoto("logo.png"); fundoBmp=loadFoto("fundo.png");
        arteBmp=loadCartaz(modelo.cartaz); arteChave=modelo.cartaz;
        deviceId();
        MobileAds.initialize(this, s -> {});
        buildUi();
        refresh();
        if (!premium()){ loadAds(); handler.postDelayed(() -> {
            if(!isFinishing() && !isDestroyed() && !premium()) showInterstitial(null);
        }, 1500); }
        checkUpdate(); fetchAdsConfig(); fetchCatalogo();
        checkPremiumBackend();
    }

    // ---------- interface ----------
    int dp(int v){ return (int)(v*getResources().getDisplayMetrics().density); }
    TextView label(String t,int size,int color,boolean bold){
        TextView v=new TextView(this); v.setText(t); v.setTextSize(size); v.setTextColor(color);
        if(bold) v.setTypeface(Typeface.DEFAULT,Typeface.BOLD); return v;
    }
    EditText field(String hint,String value){
        EditText e=new EditText(this); e.setHint(hint); e.setText(value);
        e.setTextColor(TXT); e.setHintTextColor(MUT); e.setTextSize(15);
        e.setBackground(round(CARD,14,0xFF342A6B)); e.setPadding(dp(14),dp(12),dp(14),dp(12));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(6),0,dp(6));
        e.setLayoutParams(lp);
        e.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int c,int d){}
            public void onTextChanged(CharSequence s,int a,int c,int d){ refreshPreview(); }
            public void afterTextChanged(android.text.Editable s){}
        });
        return e;
    }
    android.graphics.drawable.GradientDrawable round(int color,int radius,int stroke){
        android.graphics.drawable.GradientDrawable g=new android.graphics.drawable.GradientDrawable();
        g.setColor(color); g.setCornerRadius(dp(radius));
        if(stroke!=0) g.setStroke(dp(1),stroke);
        return g;
    }
    Button btn(String t,int bg,int fg){
        Button v=new Button(this); v.setText(t); v.setTextColor(fg); v.setTextSize(15);
        v.setTypeface(Typeface.DEFAULT,Typeface.BOLD); v.setAllCaps(false);
        v.setBackground(round(bg,16,0)); v.setPadding(dp(10),dp(13),dp(10),dp(13));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(6),0,dp(6));
        v.setLayoutParams(lp); return v;
    }
    LinearLayout rowBtns(String[] names, java.util.function.IntConsumer onPick){
        LinearLayout row=new LinearLayout(this); row.setOrientation(LinearLayout.HORIZONTAL);
        for(int i=0;i<names.length;i++){
            final int idx=i;
            Button bt=btn(names[i],CARD,TXT);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f); lp.setMargins(dp(3),dp(6),dp(3),dp(6));
            bt.setLayoutParams(lp); bt.setTextSize(13);
            bt.setOnClickListener(v->onPick.accept(idx));
            row.addView(bt);
        }
        return row;
    }

    void buildUi(){
        ScrollView scroll=new ScrollView(this); scroll.setBackgroundColor(BG);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(20),dp(18),dp(24));
        scroll.addView(root);

        root.addView(label("Norte Banners",28,TXT,true));
        root.addView(label("Banners de filmes e jogos para divulgar no WhatsApp",14,MUT,false));
        planoTxt=label("",14,GOLD,true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(10),0,dp(4));
        planoTxt.setLayoutParams(lp); root.addView(planoTxt);
        Button bPlano=btn("⭐ Assinar e tirar os anúncios",GOLD,0xFF111827);
        bPlano.setOnClickListener(v->showPlanos()); root.addView(bPlano);

        root.addView(label("1. Escolha o banner",17,TXT,true));
        String[] nomes=new String[BannerRenderer.MODELOS.length];
        for(int i=0;i<nomes.length;i++) nomes[i]=BannerRenderer.MODELOS[i].nome+(BannerRenderer.MODELOS[i].especial?" ⭐":"");
        // grade 2 por linha
        for(int i=0;i<nomes.length;i+=2){
            int n=Math.min(2,nomes.length-i); String[] par=Arrays.copyOfRange(nomes,i,i+n);
            final int base=i;
            root.addView(rowBtns(par,idx->pickModelo(base+idx)));
        }

        root.addView(label("Catálogo — toque no que achar interessante",15,TXT,true));
        catalogBox=new LinearLayout(this); catalogBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(catalogBox);
        buildCatalogo();

        preview=new ImageView(this); preview.setAdjustViewBounds(true);
        preview.setBackground(round(CARD,18,0xFF342A6B));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(430)); pp.setMargins(0,dp(10),0,dp(10));
        preview.setLayoutParams(pp); preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        root.addView(preview);

        root.addView(label("Formato",15,TXT,true));
        root.addView(rowBtns(new String[]{"Status","Feed","Quadrado"},i->{formato=BannerRenderer.Formato.values()[i];refreshPreview();}));

        root.addView(label("2. Edite os textos",17,TXT,true));
        edTitulo=field("Título",modelo.titulo); root.addView(edTitulo);
        edSub=field("Subtítulo",modelo.subtitulo); root.addView(edSub);
        edSinopse=field("Sinopse (vai no texto do WhatsApp)",modelo.sinopse);
        edSinopse.setMinLines(2); root.addView(edSinopse);
        cbSinopseBanner=new CheckBox(this);
        cbSinopseBanner.setText("Mostrar a sinopse também escrita no banner");
        cbSinopseBanner.setTextColor(TXT);
        cbSinopseBanner.setOnCheckedChangeListener((v,c)->refreshPreview());
        root.addView(cbSinopseBanner);
        edPreco=field("Preço (opcional)",modelo.preco); root.addView(edPreco);

        root.addView(label("3. Sua marca d'água",17,TXT,true));
        edNome=field("Seu nome ou nome da sua loja",prefs.getString("marcaNome",""));
        edWhats=field("Seu WhatsApp",prefs.getString("marcaWhats",""));
        root.addView(edNome); root.addView(edWhats);
        root.addView(rowBtns(new String[]{"Rodapé","Diagonal","Canto","Rodapé+diag."},
            i->{marca=BannerRenderer.Marca.values()[i];refreshPreview();}));
        Button bLogo=btn("🖼 Adicionar foto da minha logo (plano pago)",CARD,GOLD);
        bLogo.setOnClickListener(v->pickFoto(PICK_LOGO)); root.addView(bLogo);
        Button bFundo=btn("🌄 Foto de fundo do banner (plano pago)",CARD,GOLD);
        bFundo.setOnClickListener(v->pickFoto(PICK_FUNDO)); root.addView(bFundo);

        root.addView(label("4. Enviar",17,TXT,true));
        Button bShare=btn("📲 Compartilhar imagem + texto no WhatsApp",0xFF25D366,0xFF06281A);
        bShare.setOnClickListener(v->withInterstitial(this::shareWhats)); root.addView(bShare);
        Button bDown=btn("⬇ Baixar imagem PNG (para status)",ACCENT,0xFF062A33);
        bDown.setOnClickListener(v->withInterstitial(this::downloadPng)); root.addView(bDown);
        Button bCopy=btn("📋 Copiar legenda com sinopse",CARD,TXT);
        bCopy.setOnClickListener(v->copyLegenda()); root.addView(bCopy);

        // Faixa de propaganda FIXA embaixo, fora da área que rola:
        // na v1.0.2 ela ficava no fim do formulário e o dono não via.
        adBox=new LinearLayout(this); adBox.setOrientation(LinearLayout.VERTICAL);
        adBox.setGravity(Gravity.CENTER);
        adBox.setBackgroundColor(0xFF171038);
        adBox.setPadding(dp(12),dp(8),dp(12),dp(8));
        LinearLayout tela=new LinearLayout(this); tela.setOrientation(LinearLayout.VERTICAL);
        tela.setBackgroundColor(BG);
        tela.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        tela.addView(adBox,new LinearLayout.LayoutParams(-1,-2));
        setContentView(tela);
    }

    void pickModelo(int i){
        BannerRenderer.Modelo m=BannerRenderer.MODELOS[i];
        if (m.especial && !premium() && !especialLiberado){
            dialog("Banner especial ⭐",
                "Este banner é especial. Assista a um vídeo curto para liberar, ou assine o plano e libere tudo sem anúncios.",
                "Assistir vídeo", this::showRewarded, "Ver planos", this::showPlanos);
            return;
        }
        modelo=m;
        arteBmp=loadCartaz(m.cartaz); arteChave=m.cartaz;
        edSinopse.setHint(m.lista?"Lista do banner (um item por linha)":"Sinopse (vai no texto do WhatsApp)");
        edTitulo.setText(m.titulo); edSub.setText(m.subtitulo);
        edSinopse.setText(m.sinopse); edPreco.setText(m.preco);
        refreshPreview();
    }

    String marcaNome(){ return premium()? edNome.getText().toString().trim() : Config.MARCA_GRATIS; }
    String marcaWhats(){ return premium()? edWhats.getText().toString().trim() : Config.WHATSAPP_GRATIS; }

    Bitmap currentBitmap(){
        return BannerRenderer.render(modelo,formato,
            edTitulo.getText().toString(),edSub.getText().toString(),
            edSinopse.getText().toString(),edPreco.getText().toString(),
            cbSinopseBanner.isChecked(),marcaNome(),marcaWhats(),marca,
            premium()?logoBmp:null,premium()?fundoBmp:null,arteBmp);
    }
    void refreshPreview(){
        if(preview==null) return;
        preview.setImageBitmap(currentBitmap());
        preview.post(()->{
            int w=preview.getWidth(); if(w<=0) return;
            int h=Math.min(dp(620),(int)((float)w*formato.h/formato.w));
            LinearLayout.LayoutParams pp=(LinearLayout.LayoutParams)preview.getLayoutParams();
            if(pp.height!=h){ pp.height=h; preview.setLayoutParams(pp); }
        });
    }
    // Cartaz embutido (reserva offline) em assets/cartazes/<nome>.jpg
    Bitmap loadCartaz(String nome){
        if(nome==null||nome.isEmpty()) nome="arte-promo";
        try(InputStream in=getAssets().open("cartazes/"+nome+".jpg")){
            Bitmap b=BitmapFactory.decodeStream(in);
            if(b!=null) return b;
        }catch(Exception ignored){}
        try(InputStream in=getAssets().open("cartazes/arte-promo.jpg")){
            return BitmapFactory.decodeStream(in);
        }catch(Exception e){ return null; }
    }
    // Cartaz do catálogo: usa cache/reserva na hora e baixa a foto da URL
    // pública em segundo plano, guardando em cache para as próximas vezes.
    void aplicarArteCatalogo(JSONObject it){
        String reserva=it.optString("reserva"), url=it.optString("imagem");
        String chave=url.isEmpty()?reserva:url;
        arteChave=chave;
        File cache=new File(new File(getFilesDir(),"cartazes"),Math.abs(chave.hashCode())+".jpg");
        if(cache.exists()){
            Bitmap b=BitmapFactory.decodeFile(cache.getAbsolutePath());
            if(b!=null){ arteBmp=b; return; }
        }
        arteBmp=loadCartaz(reserva.isEmpty()?modelo.cartaz:reserva);
        if(url.isEmpty()) return;
        new Thread(()->{
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
                c.setConnectTimeout(8000); c.setReadTimeout(12000);
                c.setRequestProperty("User-Agent","Mozilla/5.0");
                byte[] dados;
                try(InputStream in=c.getInputStream()){
                    ByteArrayOutputStream bos=new ByteArrayOutputStream();
                    byte[] buf=new byte[16384]; int n;
                    while((n=in.read(buf))>0) bos.write(buf,0,n);
                    dados=bos.toByteArray();
                }
                Bitmap b=BitmapFactory.decodeByteArray(dados,0,dados.length);
                if(b==null) return;
                cache.getParentFile().mkdirs();
                try(FileOutputStream o=new FileOutputStream(cache)){ o.write(dados); }
                handler.post(()->{ if(chave.equals(arteChave)){ arteBmp=b; refreshPreview(); } });
            }catch(Exception ignored){ /* fica a reserva embutida */ }
        }).start();
    }
    void refresh(){
        boolean p=premium();
        if(p){
            java.text.SimpleDateFormat df=new java.text.SimpleDateFormat("dd/MM/yyyy",new Locale("pt","BR"));
            planoTxt.setText("⭐ Plano ativo até "+df.format(new Date(prefs.getLong("premiumUntil",0)))+" — sem anúncios, marca sua");
        } else planoTxt.setText("Versão grátis com anúncios • marca "+Config.MARCA_GRATIS);
        edNome.setEnabled(p); edWhats.setEnabled(p);
        if(!p){ edNome.setHint("Sua marca (só no plano pago)"); }
        refreshAd();
        refreshPreview();
    }
    // Faixa fixa de baixo: sempre visível no grátis, some no pago.
    void refreshAd(){
        if(adBox==null) return;
        adBox.removeAllViews();
        if(premium()){ adBox.setVisibility(View.GONE); return; }
        adBox.setVisibility(View.VISIBLE);
        if(houseAds){
            String[] h=HOUSE[houseIdx % HOUSE.length];
            TextView rotulo=label("Propaganda",10,MUT,true);
            TextView titulo=label(h[0],16,GOLD,true);
            TextView chamada=label("whats".equals(h[2])
                ? "Toque para chamar no WhatsApp 93 99208-4808"
                : "Toque para assinar e tirar os anúncios",13,TXT,false);
            adBox.addView(rotulo); adBox.addView(titulo); adBox.addView(chamada);
            adBox.setOnClickListener(v->{ if("whats".equals(h[2])) openWhats(); else showPlanos(); });
            handler.removeCallbacks(rodizio);
            handler.postDelayed(rodizio,15000);
        } else {
            adBox.setOnClickListener(null);
            AdView ad=new AdView(this); ad.setAdSize(AdSize.BANNER);
            ad.setAdUnitId(Config.ADMOB_BANNER_ID);
            ad.loadAd(new AdRequest.Builder().build()); adBox.addView(ad);
        }
    }
    final Runnable rodizio=()->{
        if(!premium() && houseAds){ houseIdx++; refreshAd(); }
    };

    String legenda(){
        StringBuilder s=new StringBuilder();
        s.append("🎬 *").append(edTitulo.getText().toString().trim()).append("*\n");
        if(!edSub.getText().toString().trim().isEmpty()) s.append(edSub.getText().toString().trim()).append("\n");
        if(!edSinopse.getText().toString().trim().isEmpty())
            s.append(modelo.lista?"\n📋 ":"\n*Sinopse:* ").append(edSinopse.getText().toString().trim()).append("\n");
        if(!edPreco.getText().toString().trim().isEmpty())
            s.append("\n💰 ").append(edPreco.getText().toString().trim()).append("\n");
        s.append("\n").append(marcaNome());
        if(!marcaWhats().isEmpty()) s.append("\n📲 WhatsApp: ").append(marcaWhats());
        return s.toString();
    }
    File saveCachePng() throws Exception {
        File dir=new File(getCacheDir(),"banners"); dir.mkdirs();
        File f=new File(dir,"banner-"+System.currentTimeMillis()+".png");
        try(FileOutputStream o=new FileOutputStream(f)){ currentBitmap().compress(Bitmap.CompressFormat.PNG,100,o); }
        prefs.edit().putString("marcaNome",edNome.getText().toString())
            .putString("marcaWhats",edWhats.getText().toString()).apply();
        return f;
    }
    void shareWhats(){ shareBitmap(currentBitmap(),legenda()); }
    void shareBitmap(Bitmap bmp,String texto){
        try{
            File dir=new File(getCacheDir(),"banners"); dir.mkdirs();
            File f=new File(dir,"banner-"+System.currentTimeMillis()+".png");
            try(FileOutputStream o=new FileOutputStream(f)){ bmp.compress(Bitmap.CompressFormat.PNG,100,o); }
            Uri uri=FileProvider.getUriForFile(this,"com.nortecoders.banners.fileprovider",f);
            Intent i=new Intent(Intent.ACTION_SEND);
            i.setType("image/png"); i.putExtra(Intent.EXTRA_STREAM,uri);
            i.putExtra(Intent.EXTRA_TEXT,texto);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try{ i.setPackage("com.whatsapp"); startActivity(i); }
            catch(Exception e){ i.setPackage(null); startActivity(Intent.createChooser(i,"Enviar banner")); }
        }catch(Exception e){ toast("Não consegui preparar a imagem. Tente de novo."); }
    }
    void downloadPng(){ downloadBitmap(currentBitmap()); }
    void downloadBitmap(Bitmap bmp){
        try{
            ContentValues v=new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME,"norte-banner-"+System.currentTimeMillis()+".png");
            v.put(MediaStore.Images.Media.MIME_TYPE,"image/png");
            v.put(MediaStore.Images.Media.RELATIVE_PATH,"Pictures/NorteBanners");
            Uri uri=getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI,v);
            try(OutputStream o=getContentResolver().openOutputStream(uri)){
                bmp.compress(Bitmap.CompressFormat.PNG,100,o);
            }
            toast("Imagem salva na galeria, pasta NorteBanners ✔");
        }catch(Exception e){ toast("Não consegui salvar a imagem. Tente de novo."); }
    }
    void copyLegenda(){ copyText(legenda()); }
    void copyText(String texto){
        ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(ClipData.newPlainText("legenda",texto));
        toast("Legenda copiada ✔");
    }

    // ---------- anúncios (grátis) ----------
    // Mediação Meta Audience Network + AppLovin: adicionar os adaptadores
    // oficiais no build.gradle e configurar no painel AdMob; as telas não mudam.
    void loadAds(){
        InterstitialAd.load(this,Config.ADMOB_INTERSTITIAL_ID,new AdRequest.Builder().build(),
            new InterstitialAdLoadCallback(){
                public void onAdLoaded(InterstitialAd ad){ interstitial=ad; }
                public void onAdFailedToLoad(LoadAdError e){ interstitial=null; }
            });
        RewardedAd.load(this,Config.ADMOB_REWARDED_ID,new AdRequest.Builder().build(),
            new RewardedAdLoadCallback(){
                public void onAdLoaded(RewardedAd ad){ rewarded=ad; }
                public void onAdFailedToLoad(LoadAdError e){ rewarded=null; }
            });
    }
    void withInterstitial(Runnable next){
        if (premium()){ next.run(); return; }
        if (houseAds){
            long now=System.currentTimeMillis();
            if (now-lastInterstitial < Config.HOUSE_MIN_INTERVAL_MS){ next.run(); return; }
            showHouseInterstitial(next); return;
        }
        if (interstitial==null){ next.run(); return; }
        long now=System.currentTimeMillis();
        if (now-lastInterstitial < Config.INTERSTITIAL_MIN_INTERVAL_MS){ next.run(); return; }
        showInterstitial(next);
    }
    void showHouseInterstitial(Runnable next){
        lastInterstitial=System.currentTimeMillis();
        String[] h=HOUSE[houseIdx++ % HOUSE.length];
        Dialog d=dialog(h[0],h[1],"whats".equals(h[2])?"📲 Chamar no WhatsApp 93 99208-4808":"⭐ Assinar agora",
            ()->{ if("whats".equals(h[2])) openWhats(); else showPlanos(); if(next!=null) next.run(); },
            "Continuar grátis",next);
        d.setCancelable(false);
        refreshAd();
    }
    void openWhats(){
        try{ startActivity(new Intent(Intent.ACTION_VIEW,
            Uri.parse("https://wa.me/5593992084808?text="+Uri.encode("Olá! Quero saber mais sobre os aplicativos da Norte Coders.")))); }
        catch(Exception e){ toast("WhatsApp: 93 99208-4808"); }
    }
    void fetchAdsConfig(){
        new Thread(()->{
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(Config.ADS_CONFIG_URL).openConnection();
                c.setConnectTimeout(6000); c.setReadTimeout(6000);
                StringBuilder sb=new StringBuilder();
                try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
                    String l; while((l=r.readLine())!=null) sb.append(l);
                }
                boolean house = !"admob".equals(new JSONObject(sb.toString()).optString("adsMode","house"));
                handler.post(()->{ if(house!=houseAds){ houseAds=house; if(!house) loadAds(); refresh(); } });
            }catch(Exception ignored){}
        }).start();
    }
    void showInterstitial(Runnable next){
        if (premium()){ if(next!=null) next.run(); return; }
        if (houseAds){ showHouseInterstitial(next); return; }
        if (interstitial==null){ if(next!=null) next.run(); return; }
        InterstitialAd ad=interstitial; interstitial=null; lastInterstitial=System.currentTimeMillis();
        ad.setFullScreenContentCallback(new FullScreenContentCallback(){
            public void onAdDismissedFullScreenContent(){ loadAds(); if(next!=null) next.run(); }
            public void onAdFailedToShowFullScreenContent(AdError e){ loadAds(); if(next!=null) next.run(); }
        });
        ad.show(this);
    }
    void showRewarded(){
        if (houseAds){
            String[] h=HOUSE[houseIdx++ % HOUSE.length];
            dialog(h[0],h[1],"Liberar banner especial",()->{
                especialLiberado=true; toast("Banner especial liberado ⭐");
                for(int i=0;i<BannerRenderer.MODELOS.length;i++) if(BannerRenderer.MODELOS[i].especial) pickModelo(i);
            },"Agora não",null);
            return;
        }
        if (rewarded==null){ toast("Vídeo ainda carregando. Tente em alguns segundos."); loadAds(); return; }
        RewardedAd ad=rewarded; rewarded=null;
        ad.setFullScreenContentCallback(new FullScreenContentCallback(){
            public void onAdDismissedFullScreenContent(){ loadAds(); }
        });
        ad.show(this,item->{
            especialLiberado=true;
            toast("Banner especial liberado ⭐");
            for(int i=0;i<BannerRenderer.MODELOS.length;i++) if(BannerRenderer.MODELOS[i].especial) pickModelo(i);
        });
    }


    // ---------- logo e foto de fundo (só plano pago) ----------
    void pickFoto(int req){
        if(!premium()){
            dialog("Recurso do plano pago ⭐",
                "No plano pago você coloca a foto da sua logo e foto de fundo nos banners, sem propaganda. No grátis, a marca é Norte Banners.",
                "Ver planos",this::showPlanos,"Continuar grátis",null);
            return;
        }
        Intent i=new Intent(Intent.ACTION_GET_CONTENT); i.setType("image/*");
        try{ startActivityForResult(Intent.createChooser(i,"Escolha a foto"),req); }
        catch(Exception e){ toast("Não consegui abrir a galeria."); }
    }
    @Override protected void onActivityResult(int req,int res,Intent data){
        super.onActivityResult(req,res,data);
        if(res!=RESULT_OK || data==null || data.getData()==null) return;
        try{
            Bitmap bmp;
            try(InputStream in=getContentResolver().openInputStream(data.getData())){
                bmp=BitmapFactory.decodeStream(in);
            }
            if(bmp==null){ toast("Não consegui ler essa foto."); return; }
            int max=1024;
            if(bmp.getWidth()>max || bmp.getHeight()>max){
                float esc=(float)max/Math.max(bmp.getWidth(),bmp.getHeight());
                bmp=Bitmap.createScaledBitmap(bmp,(int)(bmp.getWidth()*esc),(int)(bmp.getHeight()*esc),true);
            }
            String nome=req==PICK_LOGO?"logo.png":"fundo.png";
            try(FileOutputStream o=new FileOutputStream(new File(getFilesDir(),nome))){
                bmp.compress(Bitmap.CompressFormat.PNG,100,o);
            }
            if(req==PICK_LOGO) logoBmp=bmp; else fundoBmp=bmp;
            refreshPreview();
            toast(req==PICK_LOGO?"Logo adicionada ao banner ✔":"Foto de fundo adicionada ✔");
        }catch(Exception e){ toast("Não consegui usar essa foto. Tente outra."); }
    }
    Bitmap loadFoto(String nome){
        try{ File f=new File(getFilesDir(),nome);
            return f.exists()?BitmapFactory.decodeFile(f.getAbsolutePath()):null;
        }catch(Exception e){ return null; }
    }

    // ---------- catálogo (filmes/séries/jogos para compartilhar) ----------
    static final String CATALOGO_RESERVA =
        "{\"itens\":[{\"categoria\":\"Em alta\",\"titulo\":\"Vingadores: Doutor Destino\",\"sinopse\":\"Os heróis se unem contra o Doutor Destino na estreia que lotou os cinemas nesta semana.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://www.varmland.bio/wp-content/uploads/2026/09/Avangers-Doomsday-Poster-1200x1800.jpg\",\"reserva\":\"vingadores\"},{\"categoria\":\"Em alta\",\"titulo\":\"Duna: Parte Três\",\"sinopse\":\"Paul Atreides volta a Arrakis na conclusão épica da trilogia, já nos cinemas.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://cdn.district.in/movies-assets/images/cinema/dune3_Poster-24db1fe0-7b4b-11f1-aa84-7776ffb05935.jpg\",\"reserva\":\"duna\"},{\"categoria\":\"Em alta\",\"titulo\":\"Homem-Aranha: Brand New Day\",\"sinopse\":\"Peter Parker enfrenta novos vilões em Nova York em uma das estreias mais comentadas do ano.\",\"plataforma\":\"Em alta\",\"tipo\":\"filme\",\"imagem\":\"https://image.tmdb.org/t/p/w500/7steiEh64eOOVfe2O1lgpHafb84.jpg\",\"reserva\":\"homem-aranha\"},{\"categoria\":\"Em alta\",\"titulo\":\"Meu Malvado Favorito 4\",\"sinopse\":\"Gru, os Minions e a família em uma confusão atrás da outra para toda a família.\",\"plataforma\":\"Em alta\",\"tipo\":\"filme\",\"imagem\":\"https://m.media-amazon.com/images/M/MV5BODlhNjE1NjUtNjZiNi00MDBmLWJmYWEtNTEyZjEyYzg5MTcxXkEyXkFqcGc@._V1_FMjpg_UX1000_.jpg\",\"reserva\":\"malvado-favorito\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Orgulho e Preconceito\",\"sinopse\":\"Nova série da Netflix que estreou em 3 de dezembro: Elizabeth Bennet e o Sr. Darcy em um romance de época.\",\"plataforma\":\"Netflix\",\"tipo\":\"serie\",\"imagem\":\"https://media.thecherrypicks.com/images/CHERRYPICKS-PRIDE-AND-PREJUDICE-2026-POSTER.max-800x1200.jpg\",\"reserva\":\"orgulho\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Ray Gunn\",\"sinopse\":\"Animação de espionagem retrô que estreou hoje, 18 de dezembro, na Netflix.\",\"plataforma\":\"Netflix\",\"tipo\":\"filme\",\"imagem\":\"https://criticasfrikis.com/wp-content/uploads/2026/11/Ray-Gunn-Poster.webp\",\"reserva\":\"ray-gunn\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Emily em Paris — 6ª temporada\",\"sinopse\":\"Estreia 24 de dezembro na Netflix: Emily volta com novos romances e confusões em Paris.\",\"plataforma\":\"Netflix\",\"tipo\":\"serie\",\"imagem\":\"https://screenrealm.com/wp-content/uploads/2026/11/emily-in-paris-season-6-poster-netflix.webp\",\"reserva\":\"emily\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"As Novas Desventuras de Cliff Booth\",\"sinopse\":\"Brad Pitt volta como Cliff Booth no filme que estreia 23 de dezembro na Netflix.\",\"plataforma\":\"Netflix\",\"tipo\":\"filme\",\"imagem\":\"https://dx35vtwkllhj9.cloudfront.net/netflix-theatrical/the-further-mis-adventures-of-cliff-booth/images/regions/gb/onesheet.jpg\",\"reserva\":\"cliff-booth\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Patrulha Canina: O Filme\",\"sinopse\":\"Chegou à Netflix em 11 de dezembro: Ryder e os filhotes em uma grande missão.\",\"plataforma\":\"Netflix\",\"tipo\":\"filme\",\"imagem\":\"https://m.media-amazon.com/images/I/91NsI4pucIL.jpg\",\"reserva\":\"patrulha-canina\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Maxton Hall — 3ª temporada\",\"sinopse\":\"Temporada final que chegou ao Prime Video em 9 de dezembro: Ruby e James no desfecho da história.\",\"plataforma\":\"Prime Video\",\"tipo\":\"serie\",\"imagem\":\"https://tecnoduna.com/wp-content/uploads/2026/12/01-maxton-hall-destacada.jpg\",\"reserva\":\"maxton-hall\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Missão Resgate de Natal\",\"sinopse\":\"Arnold Schwarzenegger é o Papai Noel em uma comédia de assalto natalina do Prime Video.\",\"plataforma\":\"Prime Video\",\"tipo\":\"filme\",\"imagem\":\"https://m.media-amazon.com/images/S/pv-target-images/0b5f11c1952e07f675949ee940f22ba95ae6b663db2ae3990a5623983786a611.jpg\",\"reserva\":\"missao-natal\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Beast Games — 3ª temporada\",\"sinopse\":\"MrBeast volta com desafios gigantes e prêmio milionário, desde 16 de dezembro no Prime Video.\",\"plataforma\":\"Prime Video\",\"tipo\":\"serie\",\"imagem\":\"https://blog.desarrollotp.com/assets/images/blogs/beast-games-temporada-3-cover-2fe8b4e9.webp\",\"reserva\":\"beast-games\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"The Walking Dead: Dead City — 3ª temporada\",\"sinopse\":\"Maggie e Negan seguem lutando para sobreviver em Nova York tomada pelos mortos-vivos.\",\"plataforma\":\"Prime Video\",\"tipo\":\"serie\",\"imagem\":\"https://cdn.moviefone.com/admin-uploads/highlights/images/the-walking-dead-dead-city-season-3-official-poster_1781897225.webp\",\"reserva\":\"dead-city\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Only Murders in the Building — 6ª temporada\",\"sinopse\":\"O trio de detetives vai a Londres investigar um novo mistério, no Disney+.\",\"plataforma\":\"Disney+\",\"tipo\":\"serie\",\"imagem\":\"https://i.gazetepencere.com/2/800/1000/storage/files/images/2026/11/18/1795001064-disney-only-murders-in-y4jk.jpg\",\"reserva\":\"only-murders\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Bad Monkey — 2ª temporada\",\"sinopse\":\"Vince Vaughn volta como o detetive Andrew Yancy em novos casos na Flórida, no Disney+.\",\"plataforma\":\"Disney+\",\"tipo\":\"serie\",\"imagem\":\"https://image.tmdb.org/t/p/w1280/oVT1SXNikAcPnRsGN7H9HBCteGc.jpg\",\"reserva\":\"bad-monkey\"},{\"categoria\":\"Filmes no cinema\",\"titulo\":\"Jogos Vorazes: Amanhecer na Colheita\",\"sinopse\":\"A história de Haymitch nos 50º Jogos Vorazes, em cartaz nos cinemas.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://image.tmdb.org/t/p/w500/ehXvZFlTvNHXSrlrZA8b9hIJjMi.jpg\",\"reserva\":\"jogos-vorazes\"},{\"categoria\":\"Filmes no cinema\",\"titulo\":\"Enfeitiçadas: Bem-Vindos a Hexe\",\"sinopse\":\"Animação da Disney em cartaz: duas irmãs descobrem um mundo de magia.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://ingresso-a.akamaihd.net/prd/img/movie/enfeiticadas-bem-vindos-a-hexe/32420f84-f27f-486e-88f0-2f9ce20e2b56.webp\",\"reserva\":\"enfeiticadas\"},{\"categoria\":\"Filmes no cinema\",\"titulo\":\"O Grinch\",\"sinopse\":\"O clássico de Natal para assistir com a família: o Grinch quer roubar o Natal de Quemlândia.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://www.geekalerts.com/u/The-Grinch-2018-Movie-Poster.jpg\",\"reserva\":\"grinch\"},{\"categoria\":\"Jogos do dia\",\"titulo\":\"Jogos de hoje — sexta, 18/12\",\"sinopse\":\"14h00 — Kasımpaşa x Fenerbahçe\\n14h30 — Frosinone x Lazio\\n16h30 — Bayern de Munique x Werder Bremen\\n16h45 — Lecce x Inter de Milão\\n17h00 — West Bromwich x Sheffield United\\n23h00 — Vancouver Whitecaps x New England (final MLS)\",\"plataforma\":\"Futebol\",\"tipo\":\"jogo\",\"imagem\":\"\",\"reserva\":\"arte-futebol\"}]}";
    void buildCatalogo(){
        if(catalogBox==null) return;
        if(catalogo==null){
            try{ catalogo=new JSONObject(CATALOGO_RESERVA).getJSONArray("itens"); }
            catch(Exception e){ catalogo=new JSONArray(); }
        }
        catalogBox.removeAllViews();
        // filtros por categoria
        LinkedHashSet<String> cats=new LinkedHashSet<>(); cats.add("Todos");
        for(int i=0;i<catalogo.length();i++) cats.add(catalogo.optJSONObject(i).optString("categoria","Em alta"));
        HorizontalScrollView hs=new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false);
        LinearLayout chips=new LinearLayout(this); chips.setOrientation(LinearLayout.HORIZONTAL);
        for(String cat: cats){
            Button chip=btn(cat,cat.equals(catalogFiltro)?GOLD:CARD,cat.equals(catalogFiltro)?0xFF111827:TXT);
            chip.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));
            chip.setTextSize(12); chip.setPadding(dp(14),dp(8),dp(14),dp(8));
            chip.setOnClickListener(v->{ catalogFiltro=cat; buildCatalogo(); });
            chips.addView(chip);
        }
        hs.addView(chips); catalogBox.addView(hs);
        // Banners AUTOMÁTICOS prontos: foto real + nome + sinopse já montados,
        // com botões diretos. Editar é opcional (tocar na imagem abre no editor).
        for(int i=0;i<catalogo.length();i++){
            JSONObject it=catalogo.optJSONObject(i); if(it==null) continue;
            if(!"Todos".equals(catalogFiltro) && !catalogFiltro.equals(it.optString("categoria"))) continue;
            LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
            card.setBackground(round(0xFF241A52,18,0xFF342A6B));
            card.setPadding(dp(10),dp(10),dp(10),dp(10));
            LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,-2);
            clp.setMargins(0,dp(6),0,dp(6)); card.setLayoutParams(clp);
            ImageView img=new ImageView(this); img.setAdjustViewBounds(true);
            img.setScaleType(ImageView.ScaleType.FIT_CENTER);
            img.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(430)));
            img.setImageBitmap(previewDoItem(it));
            img.setOnClickListener(v->aplicarCatalogo(it));
            card.addView(img);
            TextView nome=label(it.optString("titulo")+"  •  "+it.optString("plataforma"),14,TXT,true);
            card.addView(nome);
            TextView sin=label(it.optString("sinopse"),12,MUT,false);
            card.addView(sin);
            LinearLayout botoes=new LinearLayout(this); botoes.setOrientation(LinearLayout.HORIZONTAL);
            Button bWhats=btn("📲 WhatsApp",0xFF25D366,0xFF06281A);
            Button bBaixar=btn("⬇ Baixar",ACCENT,0xFF062A33);
            Button bCopiar=btn("📋 Texto",CARD,TXT);
            for(Button b:new Button[]{bWhats,bBaixar,bCopiar}){
                b.setTextSize(12);
                LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(0,-2,1f);
                blp.setMargins(dp(3),dp(6),dp(3),dp(2)); b.setLayoutParams(blp);
                botoes.addView(b);
            }
            bWhats.setOnClickListener(v->withInterstitial(()->shareBitmap(bitmapDoItem(it),legendaDoItem(it))));
            bBaixar.setOnClickListener(v->withInterstitial(()->downloadBitmap(bitmapDoItem(it))));
            bCopiar.setOnClickListener(v->copyText(legendaDoItem(it)));
            card.addView(botoes);
            catalogBox.addView(card);
        }
    }
    BannerRenderer.Modelo modeloDoItem(JSONObject it){
        String tipo=it.optString("tipo","filme");
        String id=tipo.equals("serie")?"serielanc":tipo.equals("jogo")?"jogosdia":"filmelanc";
        for(BannerRenderer.Modelo m: BannerRenderer.MODELOS) if(m.id.equals(id)) return m;
        return modelo;
    }
    Bitmap arteDoItem(JSONObject it){
        String url=it.optString("imagem");
        if(!url.isEmpty()){
            File cache=new File(new File(getFilesDir(),"cartazes"),Math.abs(url.hashCode())+".jpg");
            if(cache.exists()){
                Bitmap b=BitmapFactory.decodeFile(cache.getAbsolutePath());
                if(b!=null) return b;
            }
        }
        String reserva=it.optString("reserva");
        return loadCartaz(reserva.isEmpty()?modeloDoItem(it).cartaz:reserva);
    }
    Bitmap bitmapDoItem(JSONObject it){
        String plat=it.optString("plataforma");
        String sub=plat.isEmpty()?it.optString("categoria"):it.optString("categoria")+" • "+plat;
        return BannerRenderer.render(modeloDoItem(it),BannerRenderer.Formato.STATUS,
            it.optString("titulo"),sub,it.optString("sinopse"),"",false,
            marcaNome(),marcaWhats(),marca,
            premium()?logoBmp:null,premium()?fundoBmp:null,arteDoItem(it));
    }
    final java.util.Map<String,Bitmap> previewCache=new java.util.HashMap<>();
    Bitmap previewDoItem(JSONObject it){
        String chave=it.optString("titulo")+"|"+premium();
        Bitmap b=previewCache.get(chave);
        if(b==null){
            Bitmap full=bitmapDoItem(it);
            b=Bitmap.createScaledBitmap(full,360,640,true);
            if(full!=b) full.recycle();
            previewCache.put(chave,b);
        }
        return b;
    }
    String legendaDoItem(JSONObject it){
        StringBuilder s=new StringBuilder();
        s.append("🎬 *").append(it.optString("titulo")).append("*\n");
        if(!it.optString("plataforma").isEmpty()) s.append(it.optString("categoria")).append(" • ").append(it.optString("plataforma")).append("\n");
        if(!it.optString("sinopse").isEmpty()) s.append("\n*Sinopse:* ").append(it.optString("sinopse")).append("\n");
        s.append("\n").append(marcaNome());
        if(!marcaWhats().isEmpty()) s.append("\n📲 WhatsApp: ").append(marcaWhats());
        return s.toString();
    }
    void aplicarCatalogo(JSONObject it){
        String tipo=it.optString("tipo","filme");
        String id=tipo.equals("serie")?"serielanc":tipo.equals("jogo")?"jogosdia":"filmelanc";
        for(BannerRenderer.Modelo m: BannerRenderer.MODELOS) if(m.id.equals(id)) modelo=m;
        edTitulo.setText(it.optString("titulo"));
        String plat=it.optString("plataforma");
        edSub.setText(plat.isEmpty()?it.optString("categoria"):it.optString("categoria")+" • "+plat);
        edSinopse.setText(it.optString("sinopse"));
        aplicarArteCatalogo(it);
        refreshPreview();
        toast("Banner pronto: confira abaixo e compartilhe 📲");
    }
    void fetchCatalogo(){
        new Thread(()->{
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(Config.CATALOGO_URL).openConnection();
                c.setConnectTimeout(6000); c.setReadTimeout(6000);
                StringBuilder sb=new StringBuilder();
                try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
                    String l; while((l=r.readLine())!=null) sb.append(l);
                }
                JSONArray itens=new JSONObject(sb.toString()).optJSONArray("itens");
                if(itens!=null && itens.length()>0)
                    handler.post(()->{ catalogo=itens; buildCatalogo(); });
            }catch(Exception ignored){}
        }).start();
    }

    // ---------- planos / ativação automática ----------
    void showPlanos(){
        String msg="Sem anúncios, sua marca d'água com seu nome e WhatsApp, sinopse e todos os banners liberados.\n\n"
            +"• Mensal: R$ "+fmt(Config.PRECO_MENSAL)+"\n"
            +"• Anual: R$ "+fmt(Config.PRECO_ANUAL)+" 🎁 + 3 meses de Norte Gestor GRÁTIS (resgate pelo WhatsApp 93 99208-4808)\n\n"
            +"Pagou no Pix, ativou sozinho. Venceu e não pagou, volta para o grátis sozinho.";
        dialog("⭐ Plano Norte Banners",msg,
            "Mensal R$ "+fmt(Config.PRECO_MENSAL),()->assinar("mensal"),
            "Anual R$ "+fmt(Config.PRECO_ANUAL),()->assinar("anual"));
    }
    String fmt(double v){ return String.format(new Locale("pt","BR"),"%.2f",v); }

    void assinar(String plano){
        if (Config.BACKEND_URL.isEmpty()){
            // Modo teste: backend ainda não publicado. Simula a confirmação
            // do Pix para o dono testar o fluxo completo no aparelho.
            dialog("Modo teste",
                "O pagamento automático ainda está em preparação. Toque em simular para testar como fica o plano ativo.",
                "Simular pagamento (teste)",()->ativar(plano.equals("anual")?365:30),
                "Voltar",null);
            return;
        }
        toast("Gerando Pix...");
        new Thread(()->{
            try{
                JSONObject r=postBackend(new JSONObject()
                    .put("action","create_pix").put("plano",plano).put("device_id",deviceId()));
                String copiaCola=r.optString("pix_copia_cola","");
                String paymentId=r.optString("payment_id","");
                handler.post(()->{
                    ClipboardManager cm=(ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                    cm.setPrimaryClip(ClipData.newPlainText("pix",copiaCola));
                    dialog("Pix gerado ✔",
                        "O código Pix foi copiado. Pague no seu banco e volte aqui: a ativação é automática.",
                        "Já paguei",()->checkPayment(paymentId),"Fechar",null);
                });
            }catch(Exception e){
                handler.post(()->toast("Não consegui gerar o Pix agora. Tente de novo em instantes."));
            }
        }).start();
    }
    void checkPayment(String paymentId){
        new Thread(()->{
            try{
                JSONObject r=postBackend(new JSONObject()
                    .put("action","check").put("payment_id",paymentId).put("device_id",deviceId()));
                handler.post(()->applyPremiumUntil(r.optLong("premium_until",0)));
            }catch(Exception e){
                handler.post(()->toast("Ainda não confirmei o pagamento. Aguarde um minuto e tente de novo."));
            }
        }).start();
    }
    void checkPremiumBackend(){
        if (Config.BACKEND_URL.isEmpty()) return;
        new Thread(()->{
            try{
                JSONObject r=postBackend(new JSONObject()
                    .put("action","status").put("device_id",deviceId()));
                handler.post(()->applyPremiumUntil(r.optLong("premium_until",0)));
            }catch(Exception ignored){}
        }).start();
    }
    void applyPremiumUntil(long untilMs){
        if (untilMs>System.currentTimeMillis()){
            prefs.edit().putLong("premiumUntil",untilMs).apply();
            toast("Plano ativado ⭐ Obrigado!"); refresh();
        } else if (premium()){
            // venceu e não pagou: volta pro grátis sozinho
            prefs.edit().putLong("premiumUntil",0).apply(); refresh(); loadAds();
        } else toast("Pagamento ainda não confirmado.");
    }
    void ativar(int dias){
        long base=Math.max(System.currentTimeMillis(),prefs.getLong("premiumUntil",0));
        prefs.edit().putLong("premiumUntil",base+dias*86400000L).apply();
        toast("Plano ativado ⭐"); handler.removeCallbacks(rodizio); refresh();
    }
    JSONObject postBackend(JSONObject body) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(Config.BACKEND_URL).openConnection();
        c.setRequestMethod("POST"); c.setDoOutput(true);
        c.setRequestProperty("Content-Type","application/json");
        if(!Config.BACKEND_ANON_KEY.isEmpty()){
            c.setRequestProperty("apikey",Config.BACKEND_ANON_KEY);
            c.setRequestProperty("Authorization","Bearer "+Config.BACKEND_ANON_KEY);
        }
        try(OutputStream o=c.getOutputStream()){ o.write(body.toString().getBytes("UTF-8")); }
        StringBuilder s=new StringBuilder();
        try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
            String l; while((l=r.readLine())!=null) s.append(l);
        }
        return new JSONObject(s.toString());
    }

    // ---------- atualização automática ----------
    void checkUpdate(){
        if (Config.UPDATE_JSON_URL.isEmpty()) return;
        new Thread(()->{
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(Config.UPDATE_JSON_URL).openConnection();
                StringBuilder s=new StringBuilder();
                try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
                    String l; while((l=r.readLine())!=null) s.append(l);
                }
                JSONObject j=new JSONObject(s.toString());
                int vc=j.optInt("versionCode",1);
                String apk=j.optString("apkUrl","");
                int instalada=1; try{ instalada=(int)getPackageManager().getPackageInfo(getPackageName(),0).getLongVersionCode(); }catch(Exception ignored){}
                if (vc>instalada && !apk.isEmpty()) handler.post(()->dialog("Atualização disponível",
                    j.optString("novidades","Nova versão do Norte Banners pronta para baixar."),
                    "Baixar agora",()->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(apk))),
                    "Depois",null));
            }catch(Exception ignored){}
        }).start();
    }

    // ---------- janelas no estilo do aplicativo ----------
    Dialog dialog(String titulo,String msg,String b1,Runnable a1,String b2,Runnable a2){
        Dialog d=new Dialog(this);
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22),dp(20),dp(22),dp(16));
        box.setBackground(round(CARD,22,0xFF4C3D99));
        box.addView(label(titulo,20,TXT,true));
        TextView m=label(msg,15,MUT,false);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(10),0,dp(12));
        m.setLayoutParams(lp); box.addView(m);
        Button btn1=btn(b1,GOLD,0xFF111827);
        btn1.setOnClickListener(v->{ d.dismiss(); if(a1!=null) a1.run(); });
        box.addView(btn1);
        if(b2!=null){
            Button btn2=btn(b2,0xFF2A2160,TXT);
            btn2.setOnClickListener(v->{ d.dismiss(); if(a2!=null) a2.run(); });
            box.addView(btn2);
        }
        d.setContentView(box);
        if(d.getWindow()!=null){
            d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            d.getWindow().setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.9),-2);
        }
        d.show();
        return d;
    }
    void toast(String t){ Toast.makeText(this,t,Toast.LENGTH_LONG).show(); }
}
