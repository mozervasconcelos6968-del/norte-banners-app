package com.nortecoders.banners;

import android.graphics.*;
import java.util.*;

/** Desenha o banner em alta resolução (PNG) a partir dos textos editáveis. */
public final class BannerRenderer {
    public static final class Modelo {
        public final String id, nome, selo, titulo, subtitulo, sinopse, preco;
        public final int cor1, cor2, destaque; public final boolean especial; public final boolean lista;
        /** Cartaz/arte embutida em assets/cartazes/<cartaz>.jpg: o banner já
         *  nasce com a foto do filme/série/jogo, sem fundo vazio. */
        public final String cartaz;
        Modelo(String id,String nome,String selo,String t,String s,String sin,String p,int c1,int c2,int d,boolean esp){
            this(id,nome,selo,t,s,sin,p,c1,c2,d,esp,false);}
        Modelo(String id,String nome,String selo,String t,String s,String sin,String p,int c1,int c2,int d,boolean esp,boolean lista){
            this.id=id;this.nome=nome;this.selo=selo;titulo=t;subtitulo=s;sinopse=sin;preco=p;cor1=c1;cor2=c2;destaque=d;especial=esp;this.lista=lista;
            this.cartaz=CARTAZES.getOrDefault(id,"arte-promo");}
    }
    static final java.util.Map<String,String> CARTAZES = new java.util.HashMap<>();
    static {
        CARTAZES.put("filme","vingadores"); CARTAZES.put("jogo","arte-futebol");
        CARTAZES.put("series","emily"); CARTAZES.put("familia","patrulha-canina");
        CARTAZES.put("promo","arte-promo"); CARTAZES.put("lancamento","duna");
        CARTAZES.put("top10","vingadores"); CARTAZES.put("top5","duna");
        CARTAZES.put("jogosdia","arte-futebol"); CARTAZES.put("seriestop","only-murders");
        CARTAZES.put("serielanc","only-murders"); CARTAZES.put("filmelanc","ray-gunn");
        CARTAZES.put("game","arte-gta-vi");
    }
    public static final Modelo[] MODELOS = {
        new Modelo("filme","Filme mais assistido","MAIS ASSISTIDO","Vingadores: Doutor Destino","O filme mais assistido da semana",
            "Os heróis se unem contra o Doutor Destino na estreia que lotou os cinemas. Prepare a pipoca e aperte o play!","",
            0xFF1A0533,0xFF6A00F4,0xFFFFD54F,false),
        new Modelo("jogo","Dia de jogo","DIA DE JOGO","Bayern de Munique x Werder Bremen","Hoje, 16h30 — Bundesliga",
            "Reúna a torcida, vista a camisa e acompanhe cada lance em alta qualidade.","",
            0xFF022C22,0xFF059669,0xFFFDE68A,false),
        new Modelo("series","Maratona de séries","MARATONA","Emily em Paris — 6ª temporada","Estreia 24 de dezembro na Netflix",
            "Emily volta com novos romances, moda e confusões em Paris. Maratone todos os episódios!","",
            0xFF0F172A,0xFF2563EB,0xFF7DD3FC,false),
        new Modelo("familia","Família e kids","PARA A FAMÍLIA","Patrulha Canina: O Filme","Diversão para as crianças",
            "Ryder e os filhotes em uma missão cheia de aventura para a criançada se divertir.","",
            0xFF831843,0xFFEC4899,0xFFFDE68A,false),
        new Modelo("promo","Promoção","PROMOÇÃO","Oferta especial","Só esta semana",
            "Aproveite o preço especial e garanta já o seu plano completo.","R$ 25/mês",
            0xFF7F1D1D,0xFFDC2626,0xFFFFD54F,false),
        new Modelo("lancamento","Lançamento especial","LANÇAMENTO","Duna: Parte Três","A conclusão épica — já nos cinemas",
            "Paul Atreides volta a Arrakis na conclusão da trilogia. O lançamento mais esperado do ano!","",
            0xFF111827,0xFFB45309,0xFFFFE082,true),
        new Modelo("top10","Top 10 Filmes","TOP 10","Top 10 filmes da semana","Os mais assistidos",
            "1. Vingadores: Doutor Destino\n2. Duna: Parte Três\n3. Homem-Aranha: Brand New Day\n4. Jogos Vorazes: Amanhecer na Colheita\n5. Enfeitiçadas: Bem-Vindos a Hexe\n6. Ray Gunn\n7. Missão Resgate de Natal\n8. Meu Malvado Favorito 4\n9. Patrulha Canina: O Filme\n10. O Grinch","",
            0xFF1E1B4B,0xFF7C3AED,0xFFFFD54F,false,true),
        new Modelo("top5","Top 5 Filmes","TOP 5","Top 5 filmes da semana","Só os melhores",
            "1. Vingadores: Doutor Destino\n2. Duna: Parte Três\n3. Homem-Aranha: Brand New Day\n4. Ray Gunn\n5. Missão Resgate de Natal","",
            0xFF082F49,0xFF0284C7,0xFFFDE68A,false,true),
        new Modelo("jogosdia","Jogos do Dia","JOGOS DO DIA","Jogos de hoje","Confira os horários",
            "14h00 — Kasımpaşa x Fenerbahçe\n14h30 — Frosinone x Lazio\n16h30 — Bayern de Munique x Werder Bremen\n16h45 — Lecce x Inter de Milão\n17h00 — West Bromwich x Sheffield United\n23h00 — Vancouver Whitecaps x New England (final MLS)","",
            0xFF052E16,0xFF16A34A,0xFFFDE68A,false,true),
        new Modelo("seriestop","Séries Mais Assistidas","MAIS ASSISTIDAS","Séries mais assistidas","Todo mundo maratonando",
            "1. Emily em Paris — 6ª temporada\n2. Only Murders in the Building — 6ª temporada\n3. Maxton Hall — 3ª temporada\n4. Orgulho e Preconceito\n5. The Walking Dead: Dead City — 3ª temporada","",
            0xFF111827,0xFFDB2777,0xFF7DD3FC,false,true),
        new Modelo("serielanc","Lançamento de Série","NOVA SÉRIE","Only Murders in the Building — 6ª temporada","Nova temporada no Disney+",
            "O trio de detetives vai a Londres investigar um novo mistério. Comece hoje mesmo!","",
            0xFF312E81,0xFF9333EA,0xFFFFE082,false),
        new Modelo("filmelanc","Lançamento de Filme","NOVO FILME","Ray Gunn","Acabou de estrear na Netflix",
            "Animação de espionagem retrô dos criadores de Os Incríveis. Prepare a pipoca!","",
            0xFF450A0A,0xFFEA580C,0xFFFFE082,false),
        new Modelo("game","Games em alta","GAME EM ALTA","GTA VI","Games • PS5 e Xbox Series X|S",
            "O jogo mais aguardado chegou! Arte de divulgação, não é arte oficial.","",
            0xFF2A0A4A,0xFFDB2777,0xFF7DD3FC,false),
    };

    public enum Formato { STATUS(1080,1920,"Status"), FEED(1080,1350,"Feed"), QUADRADO(1080,1080,"Quadrado");
        public final int w,h; public final String nome;
        Formato(int w,int h,String n){this.w=w;this.h=h;nome=n;} }
    public enum Marca { RODAPE, DIAGONAL, CANTO, RODAPE_DIAGONAL }

    public static Bitmap render(Modelo m, Formato f, String titulo, String subtitulo,
            String sinopse, String preco, boolean sinopseNoBanner,
            String marcaNome, String marcaWhats, Marca marca) {
        return render(m,f,titulo,subtitulo,sinopse,preco,sinopseNoBanner,marcaNome,marcaWhats,marca,null,null,null);
    }
    public static Bitmap render(Modelo m, Formato f, String titulo, String subtitulo,
            String sinopse, String preco, boolean sinopseNoBanner,
            String marcaNome, String marcaWhats, Marca marca, Bitmap logo, Bitmap fundo) {
        return render(m,f,titulo,subtitulo,sinopse,preco,sinopseNoBanner,marcaNome,marcaWhats,marca,logo,fundo,null);
    }
    public static Bitmap render(Modelo m, Formato f, String titulo, String subtitulo,
            String sinopse, String preco, boolean sinopseNoBanner,
            String marcaNome, String marcaWhats, Marca marca, Bitmap logo, Bitmap fundo, Bitmap arte,
            int tituloPct, int escurecerPct) {
        return renderInterno(m,f,titulo,subtitulo,sinopse,preco,sinopseNoBanner,marcaNome,marcaWhats,marca,logo,fundo,arte,tituloPct,escurecerPct);
    }
    /** arte = cartaz do filme/série ou arte do tema (automática, embutida ou
     *  baixada do catálogo). Foto de fundo do plano pago substitui a arte. */
    public static Bitmap render(Modelo m, Formato f, String titulo, String subtitulo,
            String sinopse, String preco, boolean sinopseNoBanner,
            String marcaNome, String marcaWhats, Marca marca, Bitmap logo, Bitmap fundo, Bitmap arte) {
        return renderInterno(m,f,titulo,subtitulo,sinopse,preco,sinopseNoBanner,marcaNome,marcaWhats,marca,logo,fundo,arte,100,0);
    }
    private static Bitmap renderInterno(Modelo m, Formato f, String titulo, String subtitulo,
            String sinopse, String preco, boolean sinopseNoBanner,
            String marcaNome, String marcaWhats, Marca marca, Bitmap logo, Bitmap fundo, Bitmap arte,
            int tituloPct, int escurecerPct) {
        Bitmap bmp = Bitmap.createBitmap(f.w, f.h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0,0,f.w,f.h,m.cor1,m.cor2,Shader.TileMode.CLAMP));
        c.drawRect(0,0,f.w,f.h,p); p.setShader(null);
        // Fundo com foto: foto do plano pago ou cartaz/arte automática do tema.
        Bitmap foto = fundo!=null ? fundo : arte;
        if (foto!=null) {
            float escala=Math.max((float)f.w/foto.getWidth(),(float)f.h/foto.getHeight());
            float dw=foto.getWidth()*escala, dh=foto.getHeight()*escala;
            // cartaz ancorado no topo: o rosto/título do cartaz fica visível
            float topo = fundo!=null ? (f.h-dh)/2 : Math.min(0,(f.h-dh)*0.25f);
            c.drawBitmap(foto,null,new RectF((f.w-dw)/2,topo,(f.w+dw)/2,topo+dh),p);
            // véu para leitura sem esconder a foto: escurece topo e base
            p.setColor(fundo!=null?0x99000000:0x38000000); c.drawRect(0,0,f.w,f.h,p);
            p.setShader(new LinearGradient(0,0,0,f.h*0.52f,0xB3000000,0x00000000,Shader.TileMode.CLAMP));
            c.drawRect(0,0,f.w,f.h,p);
            p.setShader(new LinearGradient(0,f.h*0.45f,0,f.h,0x00000000,0xD9000000,Shader.TileMode.CLAMP));
            c.drawRect(0,0,f.w,f.h,p); p.setShader(null);
        }
        if (escurecerPct>0){ p.setColor(Color.argb(Math.min(200,escurecerPct*2),0,0,0)); c.drawRect(0,0,f.w,f.h,p); }
        // brilhos decorativos
        p.setColor(0x22FFFFFF);
        c.drawCircle(f.w*0.88f,f.h*0.10f,f.w*0.34f,p);
        c.drawCircle(f.w*0.05f,f.h*0.78f,f.w*0.26f,p);
        p.setColor(m.destaque); p.setAlpha(46);
        c.drawCircle(f.w*0.82f,f.h*0.62f,f.w*0.18f,p); p.setAlpha(255);
        float pad = f.w*0.08f, y = f.h*0.10f;
        // selo
        p.setColor(m.destaque);
        String selo = "★ " + m.selo + " ★";
        p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD)); p.setTextSize(f.w*0.042f);
        float seloW = p.measureText(selo)+f.w*0.08f;
        c.drawRoundRect(new RectF(pad,y,pad+seloW,y+f.w*0.085f),f.w*0.045f,f.w*0.045f,p);
        p.setColor(0xFF111827); p.setTextAlign(Paint.Align.CENTER);
        c.drawText(selo,pad+seloW/2,y+f.w*0.062f,p); p.setTextAlign(Paint.Align.LEFT);
        y += f.h*0.11f;
        // título
        p.setColor(Color.WHITE); p.setTextSize(f.w*0.105f*Math.max(60,Math.min(140,tituloPct))/100f);
        p.setShadowLayer(14,0,4,0xCC000000);
        y = drawWrapped(c,p,titulo,pad,y,f.w-pad*2,f.w*0.125f*Math.max(60,Math.min(140,tituloPct))/100f,3);
        // subtítulo
        p.setColor(m.destaque); p.setTextSize(f.w*0.055f);
        p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD_ITALIC));
        y += f.w*0.02f;
        y = drawWrapped(c,p,subtitulo,pad,y,f.w-pad*2,f.w*0.07f,2);
        p.clearShadowLayer();
        // lista (top 10, top 5, jogos do dia, séries): sempre no banner
        if (m.lista && sinopse!=null && !sinopse.trim().isEmpty()) {
            y += f.w*0.05f;
            String[] linhas = sinopse.trim().split("\n");
            float fs = linhas.length>7 ? f.w*0.042f : f.w*0.052f;
            float lh = fs*1.45f, boxH = lh*linhas.length + f.w*0.07f;
            p.setColor(0x55000000);
            c.drawRoundRect(new RectF(pad,y,f.w-pad,y+boxH),28,28,p);
            p.setColor(Color.WHITE); p.setTextSize(fs);
            p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
            float ly=y+f.w*0.035f;
            for (String linha: linhas){ ly+=lh; c.drawText(linha.trim(),pad+f.w*0.05f,ly,p); }
            y += boxH;
        }
        // sinopse no banner
        if (!m.lista && sinopseNoBanner && sinopse!=null && !sinopse.trim().isEmpty()) {
            y += f.w*0.05f;
            p.setColor(0x33000000);
            float boxH = f.w*0.30f;
            c.drawRoundRect(new RectF(pad,y,f.w-pad,y+boxH),28,28,p);
            p.setColor(0xFFF3F4F6); p.setTextSize(f.w*0.040f);
            p.setTypeface(Typeface.DEFAULT);
            drawWrapped(c,p,sinopse.trim(),pad+f.w*0.04f,y+f.w*0.075f,f.w-pad*2-f.w*0.08f,f.w*0.055f,4);
            y += boxH;
        }
        // preço
        if (preco!=null && !preco.trim().isEmpty()) {
            y += f.w*0.06f;
            p.setColor(m.destaque); p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
            p.setTextSize(f.w*0.075f);
            float w = p.measureText(preco.trim())+f.w*0.09f;
            c.drawRoundRect(new RectF(pad,y,pad+w,y+f.w*0.115f),f.w*0.06f,f.w*0.06f,p);
            p.setColor(0xFF111827); p.setTextAlign(Paint.Align.CENTER);
            c.drawText(preco.trim(),pad+w/2,y+f.w*0.082f,p); p.setTextAlign(Paint.Align.LEFT);
        }
        // logo do revendedor (só plano pago): canto superior direito
        if (logo!=null) drawLogo(c,p,f,logo);
        drawMarca(c,f,marcaNome,marcaWhats,marca,m.destaque);
        return bmp;
    }


    /** Banner profissional de Jogos do Dia: estádio ao fundo, cartões de
     *  vidro escuro com horário em selo dourado, times e campeonato.
     *  jogos: cada linha {horario, mandante, visitante, campeonato, canal onde passa}. */
    public static Bitmap renderJogos(Formato f, String titulo, String dataTxt,
            java.util.List<String[]> jogos, String marcaNome, String marcaWhats,
            Marca marca, Bitmap logo, Bitmap fundo, Bitmap estadio) {
        return renderJogos(f,titulo,dataTxt,jogos,marcaNome,marcaWhats,marca,logo,fundo,estadio,100,0);
    }
    public static Bitmap renderJogos(Formato f, String titulo, String dataTxt,
            java.util.List<String[]> jogos, String marcaNome, String marcaWhats,
            Marca marca, Bitmap logo, Bitmap fundo, Bitmap estadio, int tituloPct, int escurecerPct) {
        Bitmap bmp = Bitmap.createBitmap(f.w, f.h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0,0,0,f.h,0xFF04101F,0xFF06351F,Shader.TileMode.CLAMP));
        c.drawRect(0,0,f.w,f.h,p); p.setShader(null);
        Bitmap foto = fundo!=null ? fundo : estadio;
        if (foto!=null) {
            float escala=Math.max((float)f.w/foto.getWidth(),(float)f.h/foto.getHeight());
            float dw=foto.getWidth()*escala, dh=foto.getHeight()*escala;
            c.drawBitmap(foto,null,new RectF((f.w-dw)/2,(f.h-dh)/2,(f.w+dw)/2,(f.h+dh)/2),p);
        }
        // véu cinematográfico: topo e base escuros, meio respirando
        p.setShader(new LinearGradient(0,0,0,f.h,new int[]{0xE604101F,0x5904101F,0xB304101F},
            new float[]{0f,0.45f,1f},Shader.TileMode.CLAMP));
        c.drawRect(0,0,f.w,f.h,p); p.setShader(null);
        if (escurecerPct>0){ p.setColor(Color.argb(Math.min(200,escurecerPct*2),0,0,0)); c.drawRect(0,0,f.w,f.h,p); }
        float pad=f.w*0.07f;
        // selo
        float y=f.h*0.055f;
        p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
        p.setTextSize(f.w*0.040f);
        String selo="⚽  JOGOS DO DIA";
        float seloW=p.measureText(selo)+f.w*0.09f;
        p.setColor(0xFFFFD54F);
        c.drawRoundRect(new RectF(pad,y,pad+seloW,y+f.w*0.088f),f.w*0.044f,f.w*0.044f,p);
        p.setColor(0xFF0B1F14); p.setTextAlign(Paint.Align.CENTER);
        c.drawText(selo,pad+seloW/2,y+f.w*0.062f,p); p.setTextAlign(Paint.Align.LEFT);
        y+=f.w*0.13f;
        p.setColor(Color.WHITE); p.setTextSize(f.w*0.088f*Math.max(60,Math.min(140,tituloPct))/100f);
        p.setShadowLayer(16,0,4,0xCC000000);
        y=drawWrapped(c,p,titulo,pad,y,f.w-pad*2,f.w*0.105f,2);
        p.clearShadowLayer();
        if(dataTxt!=null && !dataTxt.trim().isEmpty()){
            p.setColor(0xFF7CFC9B); p.setTextSize(f.w*0.048f);
            p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD_ITALIC));
            y+=f.w*0.065f; c.drawText(dataTxt.trim(),pad,y,p);
        }
        y+=f.w*0.055f;
        int max=Math.min(jogos==null?0:jogos.size(), f==Formato.STATUS?7:5);
        float area=f.h*0.90f-y;
        float cardH=max>0?Math.min(f.w*0.185f, area/max - f.w*0.022f):0;
        for(int i=0;i<max;i++){
            String[] j=jogos.get(i);
            String hora=j.length>0?j[0]:"", casa=j.length>1?j[1]:"", fora=j.length>2?j[2]:"", camp=j.length>3?j[3]:"",
                canal=j.length>4&&!j[4].trim().isEmpty()?j[4].trim():"canal a confirmar";
            // cartão de vidro
            p.setColor(0xB30A1A2E);
            c.drawRoundRect(new RectF(pad,y,f.w-pad,y+cardH),f.w*0.035f,f.w*0.035f,p);
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2.5f); p.setColor(0x55FFD54F);
            c.drawRoundRect(new RectF(pad,y,f.w-pad,y+cardH),f.w*0.035f,f.w*0.035f,p);
            p.setStyle(Paint.Style.FILL);
            // selo do horário
            float hx=pad+f.w*0.035f, hy=y+cardH*0.20f, hw=f.w*0.155f, hh=cardH*0.60f;
            p.setColor(0xFFFFD54F);
            c.drawRoundRect(new RectF(hx,hy,hx+hw,hy+hh),hh/2,hh/2,p);
            p.setColor(0xFF0B1F14); p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
            p.setTextSize(Math.min(f.w*0.045f,hh*0.52f));
            c.drawText(hora,hx+hw/2,hy+hh*0.68f,p); p.setTextAlign(Paint.Align.LEFT);
            // times
            float tx=hx+hw+f.w*0.04f;
            p.setColor(Color.WHITE);
            float fs=f.w*0.052f; p.setTextSize(fs);
            String linha=casa+"  x  "+fora;
            while(p.measureText(linha)>f.w-pad-tx-f.w*0.03f && fs>20){ fs-=2; p.setTextSize(fs); }
            c.drawText(linha,tx,y+cardH*0.40f,p);
            p.setColor(0xFF9BE7B0); p.setTextSize(f.w*0.034f);
            p.setTypeface(Typeface.DEFAULT);
            if(!camp.trim().isEmpty()) c.drawText(camp.trim(),tx,y+cardH*0.65f,p);
            p.setColor(0xFFFFD54F); p.setTextSize(f.w*0.036f);
            p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
            String linhaCanal="📺 "+canal;
            float fsC=f.w*0.036f;
            while(p.measureText(linhaCanal)>f.w-pad-tx-f.w*0.03f && fsC>18){ fsC-=2; p.setTextSize(fsC); }
            c.drawText(linhaCanal,tx,y+cardH*0.88f,p);
            y+=cardH+f.w*0.022f;
        }
        if(logo!=null) drawLogo(c,p,f,logo);
        drawMarca(c,f,marcaNome,marcaWhats,marca,0xFFFFD54F);
        return bmp;
    }

    /** Logo no canto superior direito, inteira (sem cortar logo larga),
     *  sobre cartao branco arredondado. */
    private static void drawLogo(Canvas c, Paint p, Formato f, Bitmap logo){
        float boxW=f.w*0.31f, boxH=f.w*0.17f;
        float x=f.w-boxW-f.w*0.05f, yLogo=f.h*0.030f;
        p.setColor(0xFFFFFFFF);
        c.drawRoundRect(new RectF(x,yLogo,x+boxW,yLogo+boxH),36,36,p);
        float esc=Math.min((boxW-16)/logo.getWidth(),(boxH-16)/logo.getHeight());
        float dw=logo.getWidth()*esc, dh=logo.getHeight()*esc;
        c.save(); Path clip=new Path();
        clip.addRoundRect(new RectF(x,yLogo,x+boxW,yLogo+boxH),36,36,Path.Direction.CW);
        c.clipPath(clip);
        c.drawBitmap(logo,null,new RectF(x+(boxW-dw)/2,yLogo+(boxH-dh)/2,x+(boxW+dw)/2,yLogo+(boxH+dh)/2),p);
        c.restore();
    }

    private static void drawMarca(Canvas c, Formato f, String nome, String whats, Marca marca, int destaque){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        String linha = nome + (whats!=null && !whats.trim().isEmpty() ? "  •  WhatsApp " + whats.trim() : "");
        if (marca==Marca.DIAGONAL || marca==Marca.RODAPE_DIAGONAL) {
            c.save(); c.rotate(-24,f.w/2f,f.h/2f);
            p.setColor(Color.WHITE); p.setAlpha(52);
            p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD)); p.setTextSize(f.w*0.085f);
            p.setTextAlign(Paint.Align.CENTER);
            for (int i=-1;i<=1;i++) c.drawText(nome,f.w/2f,f.h/2f+i*f.h*0.28f,p);
            c.restore(); p.setAlpha(255);
        }
        if (marca==Marca.CANTO) {
            p.setColor(0xAA000000);
            p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD)); p.setTextSize(f.w*0.038f);
            float w=p.measureText(linha)+f.w*0.06f, h=f.w*0.075f;
            c.drawRoundRect(new RectF(f.w-w-f.w*0.03f,f.h-h-f.w*0.03f,f.w-f.w*0.03f,f.h-f.w*0.03f),20,20,p);
            p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER);
            c.drawText(linha,f.w-w/2f-f.w*0.03f,f.h-f.w*0.03f-f.w*0.024f,p);
        } else if (marca==Marca.RODAPE || marca==Marca.RODAPE_DIAGONAL) {
            float h=f.h*0.085f;
            p.setColor(0xCC000000); c.drawRect(0,f.h-h,f.w,f.h,p);
            p.setColor(destaque); c.drawRect(0,f.h-h,f.w,f.h-h+6,p);
            p.setColor(Color.WHITE); p.setTextAlign(Paint.Align.CENTER);
            p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD));
            p.setTextSize(f.w*0.046f);
            while (p.measureText(linha) > f.w*0.92f && p.getTextSize()>18) p.setTextSize(p.getTextSize()-2);
            c.drawText(linha,f.w/2f,f.h-h/2f+p.getTextSize()*0.36f,p);
        }
    }

    private static float drawWrapped(Canvas c, Paint p, String text, float x, float y, float maxW, float lineH, int maxLines){
        if (text==null) return y;
        List<String> lines=new ArrayList<>(); StringBuilder cur=new StringBuilder();
        for (String word: text.trim().split("\\s+")) {
            String test = cur.length()==0?word:cur+" "+word;
            if (p.measureText(test)>maxW && cur.length()>0){ lines.add(cur.toString()); cur=new StringBuilder(word); }
            else cur=new StringBuilder(test);
        }
        if (cur.length()>0) lines.add(cur.toString());
        int n=Math.min(lines.size(),maxLines);
        for (int i=0;i<n;i++){ y+=lineH; c.drawText(lines.get(i),x,y,p); }
        return y;
    }
}
