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
    static final int BG=0xFF050B18, CARD=0xFF0D1B33, ACCENT=0xFF2196F3, GOLD=0xFFFFD54F, TXT=0xFFF2F7FF, MUT=0xFF9FB6D8;
    SharedPreferences prefs;
    BannerRenderer.Modelo modelo = BannerRenderer.MODELOS[0];
    BannerRenderer.Formato formato = BannerRenderer.Formato.STATUS;
    BannerRenderer.Marca marca = BannerRenderer.Marca.RODAPE;
    ImageView preview; TextView planoTxt, dataTxt, legendaTxt, legendaCount, tituloPctTxt, escurecerTxt;
    int tituloPct=100, escurecerPct=15, etapaAtual=0;
    LinearLayout[] etapas=new LinearLayout[5]; Button[] etapaBtns=new Button[5]; Button proximoBtn; Button updateBar; LinearLayout adBox, contentBox, detailBox, editorBox, chipsBox;
    JSONArray catalogo; JSONArray jogosJson; String catalogData="";
    String categoriaAtual="Em alta"; boolean detalheAberto=false, jogoMode=false;
    java.util.List<String[]> jogosBanner=new ArrayList<>(); String jogosTitulo="Jogos de hoje", jogosData="";
    Bitmap logoBmp, fundoBmp, logoPadraoBmp;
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

    boolean dono(){ return prefs.getBoolean("modoDono",false); }
    boolean premium(){ return dono() || prefs.getLong("premiumUntil",0) > System.currentTimeMillis(); }
    // Codigo de dono: guardado so o resumo (hash), nunca o codigo no repo.
    static final String DONO_HASH="93c627587e68a6e8c13860868b72a23b4a6b571b10cdef7eccc2f84822939a49";
    String sha256(String t){
        try{
            byte[] d=java.security.MessageDigest.getInstance("SHA-256").digest(t.trim().toUpperCase().getBytes("UTF-8"));
            StringBuilder sb=new StringBuilder();
            for(byte b:d) sb.append(String.format("%02x",b));
            return sb.toString();
        }catch(Exception e){ return ""; }
    }
    int toquesTitulo=0;
    void pedirCodigoDono(){
        if(dono()){ toast("Modo dono já está ativo neste aparelho 👑"); return; }
        Dialog d=new Dialog(this);
        LinearLayout box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22),dp(20),dp(22),dp(16));
        box.setBackground(round(CARD,22,0xFF4C3D99));
        box.addView(label("👑 Modo dono",20,TXT,true));
        box.addView(label("Digite o código de dono para liberar tudo neste aparelho: sem propaganda, plano pago e sua logo já na marca d'água.",14,MUT,false));
        EditText campo=field("Código de dono",""); box.addView(campo);
        Button ok=btn("Liberar tudo",GOLD,0xFF111827);
        ok.setOnClickListener(v->{
            if(DONO_HASH.equals(sha256(campo.getText().toString()))){
                prefs.edit().putBoolean("modoDono",true).apply();
                refreshPreview();
                d.dismiss(); handler.removeCallbacks(rodizio); refresh(); renderConteudo();
                toast("Modo dono ativado 👑 Tudo liberado!");
            } else toast("Código errado. Confira e tente de novo.");
        });
        box.addView(ok);
        Button cancelar=btn("Cancelar",0xFF2A2160,TXT);
        cancelar.setOnClickListener(v->d.dismiss()); box.addView(cancelar);
        d.setContentView(box);
        if(d.getWindow()!=null){
            d.getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            d.getWindow().setLayout((int)(getResources().getDisplayMetrics().widthPixels*0.9),-2);
        }
        d.show();
    }
    Bitmap loadLogoDono(){
        try(InputStream in=getAssets().open("logo-dono.jpg")){
            return BitmapFactory.decodeStream(in);
        }catch(Exception e){ return null; }
    }
    // Logo Norte Coders ja aplicada por padrao em todo banner,
    // sem ativar nada nem adicionar foto. No plano pago, a foto da logo
    // do revendedor substitui a padrao; pago sem logo propria fica sem
    // a logo do dono (a marca e a dele, nome/WhatsApp editaveis).
    Bitmap logoEfetiva(){
        if(logoBmp!=null) return logoBmp;
        if(premium() && !dono()) return null;
        return logoPadraoBmp;
    }
    String deviceId(){
        String id = prefs.getString("deviceId",null);
        if (id==null){ id = UUID.randomUUID().toString(); prefs.edit().putString("deviceId",id).apply(); }
        return id;
    }

    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        prefs = getSharedPreferences("banners", MODE_PRIVATE);
        logoBmp=loadFoto("logo.png"); logoPadraoBmp=loadLogoDono(); fundoBmp=loadFoto("fundo.png");
        arteBmp=loadCartaz(modelo.cartaz); arteChave=modelo.cartaz;
        deviceId();
        MobileAds.initialize(this, s -> {});
        carregarCatalogoCache();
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

    static final String[] CATEGORIAS={"🔥 Em alta","🏆 Top 10","⭐ Top 5","⚽ Jogos do Dia","🎮 Games",
        "📺 Séries","🚀 Lançamentos","🍿 Netflix","🎬 Prime Video","✨ Disney+","🎥 Cinema","🎁 Promoção"};

    void buildUi(){
        LinearLayout tela=new LinearLayout(this); tela.setOrientation(LinearLayout.VERTICAL);
        tela.setBackgroundColor(BG);

        // topo limpo: nome + plano + assinar
        LinearLayout topo=new LinearLayout(this); topo.setOrientation(LinearLayout.VERTICAL);
        topo.setPadding(dp(18),dp(16),dp(18),dp(4));
        TextView tituloApp=label("Norte Banners",26,TXT,true);
        tituloApp.setOnClickListener(v->{ if(++toquesTitulo>=5){ toquesTitulo=0; pedirCodigoDono(); } });
        topo.addView(tituloApp);
        topo.addView(label("Toque numa categoria e escolha o cartaz",13,MUT,false));
        planoTxt=label("",13,GOLD,true);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2); lp.setMargins(0,dp(6),0,0);
        planoTxt.setLayoutParams(lp); topo.addView(planoTxt);
        Button bPlano=btn("⭐ Assinar e tirar os anúncios",GOLD,0xFF111827);
        bPlano.setOnClickListener(v->showPlanos()); topo.addView(bPlano);
        updateBar=btn("",0xFF25D366,0xFF06281A); updateBar.setVisibility(View.GONE);
        topo.addView(updateBar);
        tela.addView(topo);

        // categorias fixas no topo (abas que rolam de lado)
        HorizontalScrollView hs=new HorizontalScrollView(this); hs.setHorizontalScrollBarEnabled(false);
        chipsBox=new LinearLayout(this); chipsBox.setOrientation(LinearLayout.HORIZONTAL);
        chipsBox.setPadding(dp(12),dp(2),dp(12),dp(6));
        hs.addView(chipsBox); tela.addView(hs);
        buildChips();

        dataTxt=label("",11,MUT,false);
        dataTxt.setPadding(dp(18),0,dp(18),dp(2));
        tela.addView(dataTxt);

        // conteudo: grade da categoria OU detalhe do banner
        ScrollView scroll=new ScrollView(this); scroll.setBackgroundColor(BG);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14),dp(4),dp(14),dp(24));
        scroll.addView(root);
        contentBox=new LinearLayout(this); contentBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(contentBox);

        detailBox=new LinearLayout(this); detailBox.setOrientation(LinearLayout.VERTICAL);
        detailBox.setVisibility(View.GONE);
        Button bVoltar=btn("← Voltar para as categorias",CARD,TXT);
        bVoltar.setOnClickListener(v->voltar()); detailBox.addView(bVoltar);
        // Previa ao vivo em moldura (fica visivel enquanto edita nas etapas)
        preview=new ImageView(this); preview.setAdjustViewBounds(true);
        preview.setBackground(round(0xFF000000,22,ACCENT));
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,dp(380)); pp.setMargins(dp(6),dp(8),dp(6),dp(8));
        preview.setLayoutParams(pp); preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
        detailBox.addView(preview);
        // Barra de acoes: Baixar / Legenda / WhatsApp
        LinearLayout barra=new LinearLayout(this); barra.setOrientation(LinearLayout.HORIZONTAL);
        Button bDown=btn("⬇ Baixar",ACCENT,0xFFFFFFFF);
        bDown.setOnClickListener(v->withInterstitial(this::downloadPng));
        Button bCopy=btn("📋 Legenda",CARD,TXT);
        bCopy.setOnClickListener(v->copyLegenda());
        Button bShare=btn("📲 WhatsApp",0xFF25D366,0xFF06281A);
        bShare.setOnClickListener(v->withInterstitial(this::shareWhats));
        for(Button b:new Button[]{bDown,bCopy,bShare}){
            LinearLayout.LayoutParams blp=new LinearLayout.LayoutParams(0,-2,1f);
            blp.setMargins(dp(3),dp(6),dp(3),dp(6)); b.setLayoutParams(blp); barra.addView(b);
        }
        detailBox.addView(barra);
        // Editor em 5 etapas (modelo aprovado): Modelo, Textos, Marca, Estilo, Legenda
        editorBox=new LinearLayout(this); editorBox.setOrientation(LinearLayout.VERTICAL);
        HorizontalScrollView hsEtapas=new HorizontalScrollView(this); hsEtapas.setHorizontalScrollBarEnabled(false);
        LinearLayout abas=new LinearLayout(this); abas.setOrientation(LinearLayout.HORIZONTAL);
        String[] nomesEtapas={"1 Modelo","2 Textos","3 Marca","4 Estilo","5 Legenda"};
        for(int i=0;i<5;i++){
            final int idx=i;
            etapaBtns[i]=btn(nomesEtapas[i],CARD,TXT);
            LinearLayout.LayoutParams alp=new LinearLayout.LayoutParams(-2,-2);
            alp.setMargins(dp(3),dp(6),dp(3),dp(6)); etapaBtns[i].setLayoutParams(alp);
            etapaBtns[i].setTextSize(13); etapaBtns[i].setPadding(dp(14),dp(10),dp(14),dp(10));
            etapaBtns[i].setOnClickListener(v->mostrarEtapa(idx));
            abas.addView(etapaBtns[i]);
        }
        hsEtapas.addView(abas); editorBox.addView(hsEtapas);
        for(int i=0;i<5;i++){ etapas[i]=new LinearLayout(this); etapas[i].setOrientation(LinearLayout.VERTICAL); editorBox.addView(etapas[i]); }
        // 1 Modelo: grade com selo de selecionado
        etapas[0].addView(label("Escolha o modelo do banner",15,TXT,true));
        for(int i=0;i<BannerRenderer.MODELOS.length;i+=2){
            LinearLayout linhaM=new LinearLayout(this); linhaM.setOrientation(LinearLayout.HORIZONTAL);
            for(int k=0;k<2;k++){
                int idx=i+k; if(idx>=BannerRenderer.MODELOS.length) break;
                BannerRenderer.Modelo mm=BannerRenderer.MODELOS[idx];
                Button bm=btn((mm==modelo?"✓ ":"")+mm.nome+(mm.especial?" ⭐":""),mm==modelo?ACCENT:CARD,0xFFFFFFFF);
                LinearLayout.LayoutParams mlp=new LinearLayout.LayoutParams(0,-2,1f);
                mlp.setMargins(dp(3),dp(4),dp(3),dp(4)); bm.setLayoutParams(mlp); bm.setTextSize(12);
                final int fi=idx; bm.setOnClickListener(v->pickModelo(fi));
                linhaM.addView(bm);
            }
            etapas[0].addView(linhaM);
        }
        // 2 Textos
        edTitulo=field("Título",modelo.titulo); etapas[1].addView(edTitulo);
        edSub=field("Subtítulo",modelo.subtitulo); etapas[1].addView(edSub);
        edSinopse=field("Sinopse (vai no texto do WhatsApp)",modelo.sinopse);
        edSinopse.setMinLines(2); etapas[1].addView(edSinopse);
        cbSinopseBanner=new CheckBox(this);
        cbSinopseBanner.setText("Mostrar a sinopse também escrita no banner");
        cbSinopseBanner.setTextColor(TXT);
        cbSinopseBanner.setOnCheckedChangeListener((v,c)->refreshPreview());
        etapas[1].addView(cbSinopseBanner);
        edPreco=field("Preço (opcional)",modelo.preco); etapas[1].addView(edPreco);
        // 3 Marca
        etapas[2].addView(label("Sua marca d'água",15,TXT,true));
        edNome=field("Seu nome ou nome da sua loja",prefs.getString("marcaNome",""));
        edWhats=field("Seu WhatsApp",prefs.getString("marcaWhats",""));
        etapas[2].addView(edNome); etapas[2].addView(edWhats);
        etapas[2].addView(rowBtns(new String[]{"Rodapé","Diagonal","Canto","Rodapé+diag."},
            i->{marca=BannerRenderer.Marca.values()[i];refreshPreview();}));
        Button bLogo=btn("🖼 Adicionar foto da minha logo (plano pago)",CARD,GOLD);
        bLogo.setOnClickListener(v->pickFoto(PICK_LOGO)); etapas[2].addView(bLogo);
        Button bFundo=btn("🌄 Foto de fundo do banner (plano pago)",CARD,GOLD);
        bFundo.setOnClickListener(v->pickFoto(PICK_FUNDO)); etapas[2].addView(bFundo);
        // 4 Estilo: formato com proporcao + sliders
        etapas[3].addView(label("Formato",15,TXT,true));
        etapas[3].addView(rowBtns(new String[]{"▯ Status 9:16","▭ Feed 4:5","▢ Quadrado 1:1"},
            i->{formato=BannerRenderer.Formato.values()[i];refreshPreview();}));
        tituloPctTxt=label("Tamanho do título: 100%",14,TXT,true); etapas[3].addView(tituloPctTxt);
        SeekBar sbTitulo=new SeekBar(this); sbTitulo.setMax(80); sbTitulo.setProgress(40);
        sbTitulo.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int prog,boolean user){ tituloPct=60+prog; tituloPctTxt.setText("Tamanho do título: "+tituloPct+"%"); refreshPreview(); }
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        }); etapas[3].addView(sbTitulo);
        escurecerTxt=label("Escurecer fundo: 15%",14,TXT,true); etapas[3].addView(escurecerTxt);
        SeekBar sbEsc=new SeekBar(this); sbEsc.setMax(80); sbEsc.setProgress(15);
        sbEsc.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onProgressChanged(SeekBar b,int prog,boolean user){ escurecerPct=prog; escurecerTxt.setText("Escurecer fundo: "+escurecerPct+"%"); refreshPreview(); }
            public void onStartTrackingTouch(SeekBar b){} public void onStopTrackingTouch(SeekBar b){}
        }); etapas[3].addView(sbEsc);
        // 5 Legenda pronta + contador
        etapas[4].addView(label("Legenda pronta para o WhatsApp",15,TXT,true));
        legendaTxt=label("",14,TXT,false);
        legendaTxt.setBackground(round(CARD,14,0xFF1E3A5F)); legendaTxt.setPadding(dp(14),dp(12),dp(14),dp(12));
        etapas[4].addView(legendaTxt);
        legendaCount=label("",12,MUT,false); etapas[4].addView(legendaCount);
        Button bCopy2=btn("📋 Copiar legenda",ACCENT,0xFFFFFFFF);
        bCopy2.setOnClickListener(v->copyLegenda()); etapas[4].addView(bCopy2);
        proximoBtn=btn("Próximo →",ACCENT,0xFFFFFFFF);
        proximoBtn.setOnClickListener(v->mostrarEtapa(Math.min(4,etapaAtual+1)));
        editorBox.addView(proximoBtn);
        detailBox.addView(editorBox);
        mostrarEtapa(1);
        root.addView(detailBox);

        // Faixa de propaganda FIXA embaixo, sempre visivel no gratis.
        adBox=new LinearLayout(this); adBox.setOrientation(LinearLayout.VERTICAL);
        adBox.setGravity(Gravity.CENTER);
        adBox.setBackgroundColor(0xFF171038);
        adBox.setPadding(dp(12),dp(8),dp(12),dp(8));
        tela.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        tela.addView(adBox,new LinearLayout.LayoutParams(-1,-2));
        setContentView(tela);
        renderConteudo();
    }

    void buildChips(){
        if(chipsBox==null) return;
        chipsBox.removeAllViews();
        for(String cat: CATEGORIAS){
            String nome=cat.substring(cat.indexOf(' ')+1);
            boolean ativa=nome.equals(categoriaAtual);
            Button chip=btn(cat,ativa?GOLD:CARD,ativa?0xFF111827:TXT);
            LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-2,-2);
            clp.setMargins(dp(3),dp(4),dp(3),dp(4)); chip.setLayoutParams(clp);
            chip.setTextSize(13); chip.setPadding(dp(16),dp(10),dp(16),dp(10));
            chip.setOnClickListener(v->{ categoriaAtual=nome; detalheAberto=false;
                detailBox.setVisibility(View.GONE); contentBox.setVisibility(View.VISIBLE);
                buildChips(); renderConteudo(); });
            chipsBox.addView(chip);
        }
    }
    void voltar(){
        detalheAberto=false;
        detailBox.setVisibility(View.GONE); contentBox.setVisibility(View.VISIBLE);
        renderConteudo();
    }
    @Override public void onBackPressed(){
        if(detalheAberto) voltar(); else super.onBackPressed();
    }
    void mostrarEtapa(int idx){
        etapaAtual=idx;
        for(int i=0;i<5;i++){
            if(etapas[i]!=null) etapas[i].setVisibility(i==idx?View.VISIBLE:View.GONE);
            if(etapaBtns[i]!=null){ etapaBtns[i].setBackground(round(i==idx?ACCENT:CARD,16,0)); etapaBtns[i].setTextColor(0xFFFFFFFF); }
        }
        if(proximoBtn!=null) proximoBtn.setVisibility(idx>=4?View.GONE:View.VISIBLE);
        refreshPreview();
    }
    void mostrarDetalhe(){
        detalheAberto=true;
        contentBox.setVisibility(View.GONE); detailBox.setVisibility(View.VISIBLE);
        editorBox.setVisibility(View.VISIBLE);
        mostrarEtapa(1);
        refreshPreview();
    }

    // Itens da categoria: Top 10/5 e Series sao os cartazes em ordem,
    // com selo de posicao sobre a capa (nada de lista de texto).
    java.util.List<JSONObject> itensDaCategoria(String cat){
        java.util.List<JSONObject> out=new ArrayList<>();
        if(catalogo==null) return out;
        for(int i=0;i<catalogo.length();i++){
            JSONObject it=catalogo.optJSONObject(i); if(it==null) continue;
            String tipo=it.optString("tipo"), plat=it.optString("plataforma"), c=it.optString("categoria");
            boolean entra=false;
            switch(cat){
                case "Em alta": entra=c.equals("Em alta"); break;
                case "Top 10": case "Top 5": entra=tipo.equals("filme"); break;
                case "Séries": entra=tipo.equals("serie"); break;
                case "Games": entra=tipo.equals("game")||c.equals("Games"); break;
                case "Lançamentos": entra=c.equals("Filmes no cinema")||c.equals("Chegou essa semana"); break;
                case "Netflix": entra=plat.equals("Netflix"); break;
                case "Prime Video": entra=plat.equals("Prime Video"); break;
                case "Disney+": entra=plat.equals("Disney+"); break;
                case "Cinema": entra=plat.equals("Cinema"); break;
                default: entra=false;
            }
            if(entra) out.add(it);
        }
        if(cat.equals("Top 10") && out.size()>10) out=out.subList(0,10);
        if(cat.equals("Top 5") && out.size()>5) out=out.subList(0,5);
        return out;
    }
    boolean categoriaComRanking(String cat){
        return cat.equals("Top 10")||cat.equals("Top 5")||cat.equals("Séries")||cat.equals("Em alta");
    }

    void renderConteudo(){
        if(contentBox==null) return;
        if(catalogo==null){
            try{ JSONObject r=new JSONObject(CATALOGO_RESERVA);
                catalogo=r.getJSONArray("itens"); jogosJson=r.optJSONArray("jogos");
                catalogData=r.optString("atualizadoEm","");
            }catch(Exception e){ catalogo=new JSONArray(); }
        }
        if(dataTxt!=null) dataTxt.setText(catalogData.isEmpty()?""
            :"Catálogo e jogos atualizados em "+dataBonita(catalogData)+" • toque no cartaz para montar o banner");
        contentBox.removeAllViews();
        if(categoriaAtual.equals("Jogos do Dia")){ renderJogosGrade(); return; }
        if(categoriaAtual.equals("Promoção")){ renderPromo(); return; }
        java.util.List<JSONObject> itens=itensDaCategoria(categoriaAtual);
        if(itens.isEmpty()){
            contentBox.addView(label("Nada nesta categoria hoje. Volte amanhã que atualiza sozinho ✔",14,MUT,false));
            return;
        }
        boolean ranking=categoriaComRanking(categoriaAtual);
        for(int i=0;i<itens.size();i+=3){
            LinearLayout linha=new LinearLayout(this); linha.setOrientation(LinearLayout.HORIZONTAL);
            for(int k=0;k<3;k++){
                int idx=i+k;
                if(idx<itens.size()) linha.addView(cartazCard(itens.get(idx),ranking?idx+1:0));
                else {
                    View vazio=new View(this);
                    vazio.setLayoutParams(new LinearLayout.LayoutParams(0,1,1f));
                    linha.addView(vazio);
                }
            }
            contentBox.addView(linha);
        }
    }
    String dataBonita(String iso){
        try{
            String[] p=iso.split("-");
            return p[2]+"/"+p[1]+"/"+p[0];
        }catch(Exception e){ return iso; }
    }
    View cartazCard(JSONObject it,int posicao){
        LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(0,-2,1f);
        clp.setMargins(dp(4),dp(4),dp(4),dp(8)); card.setLayoutParams(clp);
        FrameLayout moldura=new FrameLayout(this);
        ImageView img=new ImageView(this);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        img.setBackground(round(CARD,14,0xFF342A6B));
        img.setLayoutParams(new FrameLayout.LayoutParams(-1,dp(168)));
        carregarCartaz(img,it);
        moldura.addView(img);
        if(posicao>0){
            TextView selo=label(String.valueOf(posicao),15,0xFF111827,true);
            selo.setGravity(Gravity.CENTER);
            selo.setBackground(round(GOLD,20,0));
            FrameLayout.LayoutParams slp=new FrameLayout.LayoutParams(dp(34),dp(34));
            slp.setMargins(dp(6),dp(6),0,0); selo.setLayoutParams(slp);
            moldura.addView(selo);
        }
        card.addView(moldura);
        TextView nome=label(it.optString("titulo"),12,TXT,true);
        nome.setMaxLines(2); nome.setEllipsize(android.text.TextUtils.TruncateAt.END);
        card.addView(nome);
        card.addView(label(it.optString("plataforma"),11,MUT,false));
        card.setOnClickListener(v->abrirItem(it));
        return card;
    }
    // Cartaz na grade: reserva/cache na hora, foto da URL em segundo plano.
    void carregarCartaz(ImageView img,JSONObject it){
        img.setImageBitmap(arteDoItem(it));
        String url=it.optString("imagem");
        if(url.isEmpty()) return;
        File cache=new File(new File(getFilesDir(),"cartazes"),Math.abs(url.hashCode())+".jpg");
        if(cache.exists()) return;
        img.setTag(url);
        new Thread(()->{
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
                c.setConnectTimeout(8000); c.setReadTimeout(12000);
                c.setRequestProperty("User-Agent","Mozilla/5.0");
                ByteArrayOutputStream bos=new ByteArrayOutputStream();
                try(InputStream in=c.getInputStream()){
                    byte[] buf=new byte[16384]; int n;
                    while((n=in.read(buf))>0) bos.write(buf,0,n);
                }
                byte[] dados=bos.toByteArray();
                Bitmap b=BitmapFactory.decodeByteArray(dados,0,dados.length);
                if(b==null) return;
                cache.getParentFile().mkdirs();
                try(FileOutputStream o=new FileOutputStream(cache)){ o.write(dados); }
                handler.post(()->{ if(url.equals(img.getTag())) img.setImageBitmap(b); });
            }catch(Exception ignored){}
        }).start();
    }
    void abrirItem(JSONObject it){
        jogoMode=false;
        String tipo=it.optString("tipo","filme");
        String id=tipo.equals("serie")?"serielanc":tipo.equals("game")?"game":"filmelanc";
        for(BannerRenderer.Modelo m: BannerRenderer.MODELOS) if(m.id.equals(id)) modelo=m;
        edTitulo.setText(it.optString("titulo"));
        String plat=it.optString("plataforma");
        edSub.setText(plat.isEmpty()?it.optString("categoria"):it.optString("categoria")+" • "+plat);
        edSinopse.setHint(tipo.equals("game")?"Texto do jogo (vai no WhatsApp)":"Sinopse (vai no texto do WhatsApp)");
        edSinopse.setText(it.optString("sinopse"));
        edPreco.setText("");
        aplicarArteCatalogo(it);
        mostrarDetalhe();
    }

    // ---------- Jogos do Dia ----------
    java.util.List<String[]> listaJogos(){
        java.util.List<String[]> out=new ArrayList<>();
        if(jogosJson!=null){
            for(int i=0;i<jogosJson.length();i++){
                JSONObject j=jogosJson.optJSONObject(i); if(j==null) continue;
                String canal=j.optString("canal").trim();
                out.add(new String[]{j.optString("horario"),j.optString("mandante"),
                    j.optString("visitante"),j.optString("campeonato"),
                    canal.isEmpty()?"canal a confirmar":canal});
            }
        }
        if(out.isEmpty() && catalogo!=null){
            for(int i=0;i<catalogo.length();i++){
                JSONObject it=catalogo.optJSONObject(i);
                if(it!=null && it.optString("tipo").equals("jogo")){
                    for(String linha: it.optString("sinopse").split("\n")){
                        String[] p=linha.split("—",2);
                        if(p.length==2){
                            String[] times=p[1].trim().split(" x ",2);
                            if(times.length==2) out.add(new String[]{p[0].trim(),times[0].trim(),times[1].trim(),"Futebol","canal a confirmar"});
                        }
                    }
                }
            }
        }
        return out;
    }
    void renderJogosGrade(){
        java.util.List<String[]> jogos=listaJogos();
        // banner de todos os jogos, bonito, tocavel
        ImageView capa=new ImageView(this); capa.setAdjustViewBounds(true);
        capa.setScaleType(ImageView.ScaleType.FIT_CENTER);
        capa.setBackground(round(CARD,18,0xFF342A6B));
        capa.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(430)));
        Bitmap full=BannerRenderer.renderJogos(BannerRenderer.Formato.STATUS,
            "Jogos de hoje",catalogData.isEmpty()?"":dataBonita(catalogData),jogos,
            marcaNome(),marcaWhats(),marca,logoEfetiva(),premium()?fundoBmp:null,
            loadCartaz("arte-futebol"));
        capa.setImageBitmap(Bitmap.createScaledBitmap(full,360,640,true));
        capa.setOnClickListener(v->abrirJogos(jogos,"Jogos de hoje"));
        contentBox.addView(capa);
        Button bTodos=btn("📲 Compartilhar todos os jogos no WhatsApp",0xFF25D366,0xFF06281A);
        bTodos.setOnClickListener(v->abrirJogos(jogos,"Jogos de hoje"));
        contentBox.addView(bTodos);
        contentBox.addView(label("Ou toque num jogo para o banner só dele:",13,MUT,false));
        for(String[] j: jogos){
            LinearLayout card=new LinearLayout(this); card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setBackground(round(0xFF0A1A2E,16,0xFF8A6D1F));
            card.setPadding(dp(12),dp(12),dp(12),dp(12));
            LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,-2);
            clp.setMargins(0,dp(4),0,dp(4)); card.setLayoutParams(clp);
            TextView hora=label(j[0],14,0xFF111827,true);
            hora.setGravity(Gravity.CENTER); hora.setBackground(round(GOLD,20,0));
            hora.setPadding(dp(12),dp(7),dp(12),dp(7));
            card.addView(hora);
            LinearLayout textos=new LinearLayout(this); textos.setOrientation(LinearLayout.VERTICAL);
            textos.setPadding(dp(12),0,0,0);
            textos.addView(label(j[1]+"  x  "+j[2],15,TXT,true));
            if(j.length>3 && !j[3].isEmpty()) textos.addView(label(j[3],12,0xFF9BE7B0,false));
            textos.addView(label("📺 "+(j.length>4 && !j[4].isEmpty()?j[4]:"canal a confirmar"),12,GOLD,true));
            card.addView(textos);
            final String[] jogo=j;
            card.setOnClickListener(v->abrirJogos(
                new ArrayList<>(java.util.Collections.singletonList(jogo)),"Dia de jogo"));
            contentBox.addView(card);
        }
    }
    void abrirJogos(java.util.List<String[]> jogos,String titulo){
        jogoMode=true; jogosBanner=jogos; jogosTitulo=titulo;
        jogosData=catalogData.isEmpty()?"":dataBonita(catalogData);
        for(BannerRenderer.Modelo m: BannerRenderer.MODELOS) if(m.id.equals("jogosdia")) modelo=m;
        arteBmp=loadCartaz("arte-futebol"); arteChave="arte-futebol";
        mostrarDetalhe();
    }
    void renderPromo(){
        for(BannerRenderer.Modelo m: BannerRenderer.MODELOS){
            if(!m.id.equals("promo") && !m.especial) continue;
            ImageView capa=new ImageView(this); capa.setAdjustViewBounds(true);
            capa.setScaleType(ImageView.ScaleType.FIT_CENTER);
            capa.setBackground(round(CARD,18,0xFF342A6B));
            LinearLayout.LayoutParams clp=new LinearLayout.LayoutParams(-1,dp(430));
            clp.setMargins(0,dp(6),0,dp(6)); capa.setLayoutParams(clp);
            Bitmap full=BannerRenderer.render(m,BannerRenderer.Formato.STATUS,
                m.titulo,m.subtitulo,m.sinopse,m.preco,false,marcaNome(),marcaWhats(),marca,
                logoEfetiva(),premium()?fundoBmp:null,loadCartaz(m.cartaz));
            capa.setImageBitmap(Bitmap.createScaledBitmap(full,360,640,true));
            final BannerRenderer.Modelo mm=m;
            capa.setOnClickListener(v->{
                jogoMode=false;
                for(int i=0;i<BannerRenderer.MODELOS.length;i++)
                    if(BannerRenderer.MODELOS[i]==mm) pickModelo(i);
            });
            contentBox.addView(label(m.nome+(m.especial?" ⭐":""),15,TXT,true));
            contentBox.addView(capa);
        }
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
        jogoMode=false;
        edTitulo.setText(m.titulo); edSub.setText(m.subtitulo);
        edSinopse.setText(m.sinopse); edPreco.setText(m.preco);
        mostrarDetalhe();
    }

    String marcaNome(){
        if(!premium()) return "Norte Coders";
        String n=edNome.getText().toString().trim();
        return dono() && (n.isEmpty() || n.equals("Norte TV")) ? "Norte Coders" : n;
    }
    String marcaWhats(){
        if(!premium()) return "nortecoders.com.br";
        String w=edWhats.getText().toString().trim();
        return dono() && (w.isEmpty() || w.contains("99208")) ? "nortecoders.com.br" : w;
    }

    Bitmap currentBitmap(){
        if(jogoMode) return BannerRenderer.renderJogos(formato,
            edTitulo.getText().toString().trim().isEmpty()?jogosTitulo:edTitulo.getText().toString(),
            jogosData,jogosBanner,marcaNome(),marcaWhats(),marca,
            logoEfetiva(),premium()?fundoBmp:null,loadCartaz("arte-futebol"),tituloPct,escurecerPct);
        return BannerRenderer.render(modelo,formato,
            edTitulo.getText().toString(),edSub.getText().toString(),
            edSinopse.getText().toString(),edPreco.getText().toString(),
            cbSinopseBanner.isChecked(),marcaNome(),marcaWhats(),marca,
            logoEfetiva(),premium()?fundoBmp:null,arteBmp,tituloPct,escurecerPct);
    }
    void refreshPreview(){
        if(preview==null || edTitulo==null) return;
        if(legendaTxt!=null){ String lg=legenda(); legendaTxt.setText(lg);
            if(legendaCount!=null) legendaCount.setText(lg.length()+" caracteres"); }
        preview.setImageBitmap(currentBitmap());
        preview.post(()->{
            int w=preview.getWidth(); if(w<=0) return;
            int h=Math.min(dp(460),(int)((float)w*formato.h/formato.w));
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
        if(dono()){
            planoTxt.setText("👑 Modo dono — tudo liberado, sem propaganda");
        } else if(p){
            java.text.SimpleDateFormat df=new java.text.SimpleDateFormat("dd/MM/yyyy",new Locale("pt","BR"));
            planoTxt.setText("⭐ Plano ativo até "+df.format(new Date(prefs.getLong("premiumUntil",0)))+" — sem anúncios, marca sua");
        } else planoTxt.setText("Versão grátis com anúncios • logo Norte Coders já aplicada");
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
        if(jogoMode){
            StringBuilder s=new StringBuilder();
            s.append("⚽ *").append(jogosTitulo).append("*");
            if(!jogosData.isEmpty()) s.append(" — ").append(jogosData);
            s.append("\n");
            for(String[] j: jogosBanner){
                s.append("\n🕐 ").append(j[0]).append(" — ").append(j[1]).append(" x ").append(j[2]);
                if(j.length>3 && !j[3].isEmpty()) s.append(" (").append(j[3]).append(")");
                s.append("\n📺 Onde passa: ").append(j.length>4 && !j[4].isEmpty()?j[4]:"canal a confirmar");
            }
            s.append("\n\n").append(marcaNome());
            if(!marcaWhats().isEmpty()) s.append(marcaWhats().contains(".com")?"\n🌐 ":"\n📲 WhatsApp: ").append(marcaWhats());
            return s.toString();
        }
        StringBuilder s=new StringBuilder();
        boolean ehGame=modelo.id.equals("game");
        s.append(ehGame?"🎮 *":"🎬 *").append(edTitulo.getText().toString().trim()).append("*\n");
        if(!edSub.getText().toString().trim().isEmpty()) s.append(edSub.getText().toString().trim()).append("\n");
        if(!edSinopse.getText().toString().trim().isEmpty())
            s.append(modelo.lista?"\n📋 ":ehGame?"\n":"\n*Sinopse:* ").append(edSinopse.getText().toString().trim()).append("\n");
        if(!edPreco.getText().toString().trim().isEmpty())
            s.append("\n💰 ").append(edPreco.getText().toString().trim()).append("\n");
        s.append("\n").append(marcaNome());
        if(!marcaWhats().isEmpty()) s.append(marcaWhats().contains(".com")?"\n🌐 ":"\n📲 WhatsApp: ").append(marcaWhats());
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
                "No plano pago você coloca a foto da sua logo e foto de fundo nos banners, sem propaganda. No grátis, vai a logo Norte Coders.",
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
        "{\"atualizadoEm\":\"2026-12-18\",\"jogos\":[{\"horario\":\"14h00\",\"mandante\":\"Kasımpaşa\",\"visitante\":\"Fenerbahçe\",\"campeonato\":\"Campeonato Turco\",\"canal\":\"Disney+ Premium\"},{\"horario\":\"14h30\",\"mandante\":\"Frosinone\",\"visitante\":\"Lazio\",\"campeonato\":\"Serie A\",\"canal\":\"ESPN e Disney+ Premium\"},{\"horario\":\"16h30\",\"mandante\":\"Bayern de Munique\",\"visitante\":\"Werder Bremen\",\"campeonato\":\"Bundesliga\",\"canal\":\"SporTV, Xsports e CazéTV (YouTube)\"},{\"horario\":\"16h45\",\"mandante\":\"Lecce\",\"visitante\":\"Inter de Milão\",\"campeonato\":\"Serie A\",\"canal\":\"ESPN e Disney+ Premium\"},{\"horario\":\"17h00\",\"mandante\":\"West Bromwich\",\"visitante\":\"Sheffield United\",\"campeonato\":\"Championship\",\"canal\":\"ESPN 4 e Disney+ Premium\"},{\"horario\":\"23h00\",\"mandante\":\"Vancouver Whitecaps\",\"visitante\":\"New England\",\"campeonato\":\"Final MLS\",\"canal\":\"Apple TV\"}],\"itens\":[{\"categoria\":\"Em alta\",\"titulo\":\"Vingadores: Doutor Destino\",\"sinopse\":\"Os heróis se unem contra o Doutor Destino na estreia que lotou os cinemas nesta semana.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://www.varmland.bio/wp-content/uploads/2026/09/Avangers-Doomsday-Poster-1200x1800.jpg\",\"reserva\":\"vingadores\"},{\"categoria\":\"Em alta\",\"titulo\":\"Duna: Parte Três\",\"sinopse\":\"Paul Atreides volta a Arrakis na conclusão épica da trilogia, já nos cinemas.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://cdn.district.in/movies-assets/images/cinema/dune3_Poster-24db1fe0-7b4b-11f1-aa84-7776ffb05935.jpg\",\"reserva\":\"duna\"},{\"categoria\":\"Em alta\",\"titulo\":\"Homem-Aranha: Brand New Day\",\"sinopse\":\"Peter Parker enfrenta novos vilões em Nova York em uma das estreias mais comentadas do ano.\",\"plataforma\":\"Em alta\",\"tipo\":\"filme\",\"imagem\":\"https://image.tmdb.org/t/p/w500/7steiEh64eOOVfe2O1lgpHafb84.jpg\",\"reserva\":\"homem-aranha\"},{\"categoria\":\"Em alta\",\"titulo\":\"Meu Malvado Favorito 4\",\"sinopse\":\"Gru, os Minions e a família em uma confusão atrás da outra para toda a família.\",\"plataforma\":\"Em alta\",\"tipo\":\"filme\",\"imagem\":\"https://m.media-amazon.com/images/M/MV5BODlhNjE1NjUtNjZiNi00MDBmLWJmYWEtNTEyZjEyYzg5MTcxXkEyXkFqcGc@._V1_FMjpg_UX1000_.jpg\",\"reserva\":\"malvado-favorito\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Orgulho e Preconceito\",\"sinopse\":\"Nova série da Netflix que estreou em 3 de dezembro: Elizabeth Bennet e o Sr. Darcy em um romance de época.\",\"plataforma\":\"Netflix\",\"tipo\":\"serie\",\"imagem\":\"https://media.thecherrypicks.com/images/CHERRYPICKS-PRIDE-AND-PREJUDICE-2026-POSTER.max-800x1200.jpg\",\"reserva\":\"orgulho\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Ray Gunn\",\"sinopse\":\"Animação de espionagem retrô que estreou hoje, 18 de dezembro, na Netflix.\",\"plataforma\":\"Netflix\",\"tipo\":\"filme\",\"imagem\":\"https://criticasfrikis.com/wp-content/uploads/2026/11/Ray-Gunn-Poster.webp\",\"reserva\":\"ray-gunn\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Emily em Paris — 6ª temporada\",\"sinopse\":\"Estreia 24 de dezembro na Netflix: Emily volta com novos romances e confusões em Paris.\",\"plataforma\":\"Netflix\",\"tipo\":\"serie\",\"imagem\":\"https://screenrealm.com/wp-content/uploads/2026/11/emily-in-paris-season-6-poster-netflix.webp\",\"reserva\":\"emily\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"As Novas Desventuras de Cliff Booth\",\"sinopse\":\"Brad Pitt volta como Cliff Booth no filme que estreia 23 de dezembro na Netflix.\",\"plataforma\":\"Netflix\",\"tipo\":\"filme\",\"imagem\":\"https://dx35vtwkllhj9.cloudfront.net/netflix-theatrical/the-further-mis-adventures-of-cliff-booth/images/regions/gb/onesheet.jpg\",\"reserva\":\"cliff-booth\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Patrulha Canina: O Filme\",\"sinopse\":\"Chegou à Netflix em 11 de dezembro: Ryder e os filhotes em uma grande missão.\",\"plataforma\":\"Netflix\",\"tipo\":\"filme\",\"imagem\":\"https://m.media-amazon.com/images/I/91NsI4pucIL.jpg\",\"reserva\":\"patrulha-canina\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Maxton Hall — 3ª temporada\",\"sinopse\":\"Temporada final que chegou ao Prime Video em 9 de dezembro: Ruby e James no desfecho da história.\",\"plataforma\":\"Prime Video\",\"tipo\":\"serie\",\"imagem\":\"https://tecnoduna.com/wp-content/uploads/2026/12/01-maxton-hall-destacada.jpg\",\"reserva\":\"maxton-hall\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Missão Resgate de Natal\",\"sinopse\":\"Arnold Schwarzenegger é o Papai Noel em uma comédia de assalto natalina do Prime Video.\",\"plataforma\":\"Prime Video\",\"tipo\":\"filme\",\"imagem\":\"https://m.media-amazon.com/images/S/pv-target-images/0b5f11c1952e07f675949ee940f22ba95ae6b663db2ae3990a5623983786a611.jpg\",\"reserva\":\"missao-natal\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Beast Games — 3ª temporada\",\"sinopse\":\"MrBeast volta com desafios gigantes e prêmio milionário, desde 16 de dezembro no Prime Video.\",\"plataforma\":\"Prime Video\",\"tipo\":\"serie\",\"imagem\":\"https://blog.desarrollotp.com/assets/images/blogs/beast-games-temporada-3-cover-2fe8b4e9.webp\",\"reserva\":\"beast-games\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"The Walking Dead: Dead City — 3ª temporada\",\"sinopse\":\"Maggie e Negan seguem lutando para sobreviver em Nova York tomada pelos mortos-vivos.\",\"plataforma\":\"Prime Video\",\"tipo\":\"serie\",\"imagem\":\"https://cdn.moviefone.com/admin-uploads/highlights/images/the-walking-dead-dead-city-season-3-official-poster_1781897225.webp\",\"reserva\":\"dead-city\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Only Murders in the Building — 6ª temporada\",\"sinopse\":\"O trio de detetives vai a Londres investigar um novo mistério, no Disney+.\",\"plataforma\":\"Disney+\",\"tipo\":\"serie\",\"imagem\":\"https://i.gazetepencere.com/2/800/1000/storage/files/images/2026/11/18/1795001064-disney-only-murders-in-y4jk.jpg\",\"reserva\":\"only-murders\"},{\"categoria\":\"Chegou essa semana\",\"titulo\":\"Bad Monkey — 2ª temporada\",\"sinopse\":\"Vince Vaughn volta como o detetive Andrew Yancy em novos casos na Flórida, no Disney+.\",\"plataforma\":\"Disney+\",\"tipo\":\"serie\",\"imagem\":\"https://image.tmdb.org/t/p/w1280/oVT1SXNikAcPnRsGN7H9HBCteGc.jpg\",\"reserva\":\"bad-monkey\"},{\"categoria\":\"Filmes no cinema\",\"titulo\":\"Jogos Vorazes: Amanhecer na Colheita\",\"sinopse\":\"A história de Haymitch nos 50º Jogos Vorazes, em cartaz nos cinemas.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://image.tmdb.org/t/p/w500/ehXvZFlTvNHXSrlrZA8b9hIJjMi.jpg\",\"reserva\":\"jogos-vorazes\"},{\"categoria\":\"Filmes no cinema\",\"titulo\":\"Enfeitiçadas: Bem-Vindos a Hexe\",\"sinopse\":\"Animação da Disney em cartaz: duas irmãs descobrem um mundo de magia.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://ingresso-a.akamaihd.net/prd/img/movie/enfeiticadas-bem-vindos-a-hexe/32420f84-f27f-486e-88f0-2f9ce20e2b56.webp\",\"reserva\":\"enfeiticadas\"},{\"categoria\":\"Filmes no cinema\",\"titulo\":\"O Grinch\",\"sinopse\":\"O clássico de Natal para assistir com a família: o Grinch quer roubar o Natal de Quemlândia.\",\"plataforma\":\"Cinema\",\"tipo\":\"filme\",\"imagem\":\"https://www.geekalerts.com/u/The-Grinch-2018-Movie-Poster.jpg\",\"reserva\":\"grinch\"},{\"categoria\":\"Jogos do dia\",\"titulo\":\"Jogos de hoje — sexta, 18/12\",\"sinopse\":\"14h00 — Kasımpaşa x Fenerbahçe • 📺 Disney+ Premium\\n14h30 — Frosinone x Lazio • 📺 ESPN e Disney+ Premium\\n16h30 — Bayern de Munique x Werder Bremen • 📺 SporTV, Xsports e CazéTV (YouTube)\\n16h45 — Lecce x Inter de Milão • 📺 ESPN e Disney+ Premium\\n17h00 — West Bromwich x Sheffield United • 📺 ESPN 4 e Disney+ Premium\\n23h00 — Vancouver Whitecaps x New England • 📺 Apple TV\",\"plataforma\":\"Futebol\",\"tipo\":\"jogo\",\"imagem\":\"\",\"reserva\":\"arte-futebol\"},{\"categoria\":\"Games\",\"titulo\":\"GTA VI\",\"sinopse\":\"O jogo mais aguardado dos últimos anos, lançado em 19 de novembro de 2026 para PS5 e Xbox Series X|S: volte a Vice City, em Leonida, com Lucia e Jason. Arte de divulgação, não é arte oficial.\",\"plataforma\":\"PS5 e Xbox Series X|S\",\"tipo\":\"game\",\"imagem\":\"\",\"reserva\":\"arte-gta-vi\"},{\"categoria\":\"Games\",\"titulo\":\"GTA V e GTA Online\",\"sinopse\":\"Los Santos continua bombando: modo história e GTA Online com a galera, golpes, carros e muita resenha. Arte de divulgação, não é arte oficial.\",\"plataforma\":\"PS5, Xbox e PC\",\"tipo\":\"game\",\"imagem\":\"\",\"reserva\":\"arte-gta-v\"},{\"categoria\":\"Games\",\"titulo\":\"EA Sports FC\",\"sinopse\":\"Futebol no videogame para jogar com os amigos: monte seu time, entre em campo e decida no controle. Arte de divulgação, não é arte oficial.\",\"plataforma\":\"PS5, Xbox e PC\",\"tipo\":\"game\",\"imagem\":\"\",\"reserva\":\"arte-fc\"},{\"categoria\":\"Games\",\"titulo\":\"Minecraft\",\"sinopse\":\"Construa, explore e sobreviva num mundo de blocos sem fim, sozinho ou com a galera. Arte de divulgação, não é arte oficial.\",\"plataforma\":\"Celular, PS5, Xbox e PC\",\"tipo\":\"game\",\"imagem\":\"\",\"reserva\":\"arte-minecraft\"}]}";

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
        return loadCartaz(reserva.isEmpty()?"arte-promo":reserva);
    }
    void carregarCatalogoCache(){
        String raw=prefs.getString("catalogoCache","");
        if(raw.isEmpty()) return;
        try{
            JSONObject j=new JSONObject(raw);
            JSONArray itens=j.optJSONArray("itens");
            if(itens!=null && itens.length()>0){
                catalogo=itens; jogosJson=j.optJSONArray("jogos");
                catalogData=j.optString("atualizadoEm","");
            }
        }catch(Exception ignored){}
    }
    // Catalogo remoto: a rotina diaria atualiza config/catalogo.json no
    // repositorio (jogos reais do dia + chegadas). Se falhar, fica o ultimo
    // catalogo valido guardado no aparelho, com a data dele.
    void fetchCatalogo(){
        new Thread(()->{
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(Config.CATALOGO_URL).openConnection();
                c.setConnectTimeout(6000); c.setReadTimeout(6000);
                StringBuilder sb=new StringBuilder();
                try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){
                    String l; while((l=r.readLine())!=null) sb.append(l);
                }
                JSONObject j=new JSONObject(sb.toString());
                JSONArray itens=j.optJSONArray("itens");
                if(itens!=null && itens.length()>0){
                    prefs.edit().putString("catalogoCache",sb.toString()).apply();
                    handler.post(()->{ catalogo=itens; jogosJson=j.optJSONArray("jogos");
                        catalogData=j.optString("atualizadoEm","");
                        if(!detalheAberto) renderConteudo(); });
                }
            }catch(Exception ignored){ /* fica o ultimo catalogo valido */ }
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
                String nome=j.optString("versionName","");
                int instalada=1; try{ instalada=(int)getPackageManager().getPackageInfo(getPackageName(),0).getLongVersionCode(); }catch(Exception ignored){}
                if (vc>instalada && !apk.isEmpty()) handler.post(()->{
                    if(updateBar!=null){
                        updateBar.setText("⬆ Nova versão "+nome+" disponível — tocar para atualizar");
                        updateBar.setVisibility(View.VISIBLE);
                        updateBar.setOnClickListener(v->baixarEInstalar(apk));
                    }
                    dialog("Atualização disponível",
                        j.optString("novidades","Nova versão do Norte Banners pronta.")+"\n\nAtualiza aqui mesmo, sem caçar link, e mantém seus dados.",
                        "Atualizar agora",()->baixarEInstalar(apk),"Depois",null);
                });
            }catch(Exception ignored){}
        }).start();
    }
    void baixarEInstalar(String apkUrl){
        toast("Baixando a atualização... aguarde ✔");
        new Thread(()->{
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(apkUrl).openConnection();
                c.setInstanceFollowRedirects(true);
                File dirUpd=new File(getCacheDir(),"banners"); dirUpd.mkdirs();
                File f=new File(dirUpd,"norte-banners-atualizacao.apk");
                try(InputStream in=c.getInputStream(); FileOutputStream o=new FileOutputStream(f)){
                    byte[] buf=new byte[32768]; int n;
                    while((n=in.read(buf))>0) o.write(buf,0,n);
                }
                Uri uri=FileProvider.getUriForFile(this,"com.nortecoders.banners.fileprovider",f);
                Intent i=new Intent(Intent.ACTION_VIEW);
                i.setDataAndType(uri,"application/vnd.android.package-archive");
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_ACTIVITY_NEW_TASK);
                handler.post(()->{
                    try{ startActivity(i); }
                    catch(Exception e){
                        try{ startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(apkUrl))); }
                        catch(Exception e2){ toast("Não consegui abrir a instalação. Tente de novo."); }
                    }
                });
            }catch(Exception e){
                handler.post(()->toast("Não consegui baixar a atualização. Confira a internet e tente de novo."));
            }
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
