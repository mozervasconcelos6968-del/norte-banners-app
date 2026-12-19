package com.nortecoders.banners;

import android.graphics.*;
import java.util.*;

/** Desenha o banner em alta resolução (PNG) a partir dos textos editáveis. */
public final class BannerRenderer {
    public static final class Modelo {
        public final String id, nome, selo, titulo, subtitulo, sinopse, preco;
        public final int cor1, cor2, destaque; public final boolean especial; public final boolean lista;
        Modelo(String id,String nome,String selo,String t,String s,String sin,String p,int c1,int c2,int d,boolean esp){
            this(id,nome,selo,t,s,sin,p,c1,c2,d,esp,false);}
        Modelo(String id,String nome,String selo,String t,String s,String sin,String p,int c1,int c2,int d,boolean esp,boolean lista){
            this.id=id;this.nome=nome;this.selo=selo;titulo=t;subtitulo=s;sinopse=sin;preco=p;cor1=c1;cor2=c2;destaque=d;especial=esp;this.lista=lista;}
    }
    public static final Modelo[] MODELOS = {
        new Modelo("filme","Filme mais assistido","MAIS ASSISTIDO","Filme em destaque","Assista hoje com a família",
            "Uma história emocionante que todo mundo está comentando. Prepare a pipoca e aperte o play!","",
            0xFF1A0533,0xFF6A00F4,0xFFFFD54F,false),
        new Modelo("jogo","Dia de jogo","DIA DE JOGO","Hoje tem jogo!","Ao vivo, sem travar",
            "Reúna a torcida, vista a camisa e acompanhe cada lance em alta qualidade.","",
            0xFF022C22,0xFF059669,0xFFFDE68A,false),
        new Modelo("series","Maratona de séries","MARATONA","Séries para maratonar","Temporadas completas",
            "Todos os episódios para assistir um atrás do outro, quando e onde quiser.","",
            0xFF0F172A,0xFF2563EB,0xFF7DD3FC,false),
        new Modelo("familia","Família e kids","PARA A FAMÍLIA","Diversão para as crianças","Desenhos e filmes infantis",
            "Conteúdo para a criançada se divertir com segurança, o dia todo.","",
            0xFF831843,0xFFEC4899,0xFFFDE68A,false),
        new Modelo("promo","Promoção","PROMOÇÃO","Oferta especial","Só esta semana",
            "Aproveite o preço especial e garanta já o seu plano completo.","R$ 25/mês",
            0xFF7F1D1D,0xFFDC2626,0xFFFFD54F,false),
        new Modelo("lancamento","Lançamento especial","LANÇAMENTO","Acabou de chegar","Novidade imperdível",
            "O lançamento mais esperado já está disponível. Não fique de fora!","",
            0xFF111827,0xFFB45309,0xFFFFE082,true),
        new Modelo("top10","Top 10 Filmes","TOP 10","Top 10 filmes da semana","Os mais assistidos",
            "1. Filme um\n2. Filme dois\n3. Filme três\n4. Filme quatro\n5. Filme cinco\n6. Filme seis\n7. Filme sete\n8. Filme oito\n9. Filme nove\n10. Filme dez","",
            0xFF1E1B4B,0xFF7C3AED,0xFFFFD54F,false,true),
        new Modelo("top5","Top 5 Filmes","TOP 5","Top 5 filmes da semana","Só os melhores",
            "1. Filme um\n2. Filme dois\n3. Filme três\n4. Filme quatro\n5. Filme cinco","",
            0xFF082F49,0xFF0284C7,0xFFFDE68A,false,true),
        new Modelo("jogosdia","Jogos do Dia","JOGOS DO DIA","Jogos de hoje","Confira os horários",
            "16h00 — Time A x Time B\n18h30 — Time C x Time D\n21h00 — Time E x Time F","",
            0xFF052E16,0xFF16A34A,0xFFFDE68A,false,true),
        new Modelo("seriestop","Séries Mais Assistidas","MAIS ASSISTIDAS","Séries mais assistidas","Todo mundo maratonando",
            "1. Série um\n2. Série dois\n3. Série três\n4. Série quatro\n5. Série cinco","",
            0xFF111827,0xFFDB2777,0xFF7DD3FC,false,true),
        new Modelo("serielanc","Lançamento de Série","NOVA SÉRIE","Nova série chegou","Estreia imperdível",
            "A série que todo mundo vai comentar já estreou. Comece hoje mesmo!","",
            0xFF312E81,0xFF9333EA,0xFFFFE082,false),
        new Modelo("filmelanc","Lançamento de Filme","NOVO FILME","Filme novo chegou","Acabou de estrear",
            "O filme mais esperado já está disponível. Prepare a pipoca!","",
            0xFF450A0A,0xFFEA580C,0xFFFFE082,false),
    };

    public enum Formato { STATUS(1080,1920,"Status"), FEED(1080,1350,"Feed"), QUADRADO(1080,1080,"Quadrado");
        public final int w,h; public final String nome;
        Formato(int w,int h,String n){this.w=w;this.h=h;nome=n;} }
    public enum Marca { RODAPE, DIAGONAL, CANTO, RODAPE_DIAGONAL }

    public static Bitmap render(Modelo m, Formato f, String titulo, String subtitulo,
            String sinopse, String preco, boolean sinopseNoBanner,
            String marcaNome, String marcaWhats, Marca marca) {
        return render(m,f,titulo,subtitulo,sinopse,preco,sinopseNoBanner,marcaNome,marcaWhats,marca,null,null);
    }
    public static Bitmap render(Modelo m, Formato f, String titulo, String subtitulo,
            String sinopse, String preco, boolean sinopseNoBanner,
            String marcaNome, String marcaWhats, Marca marca, Bitmap logo, Bitmap fundo) {
        Bitmap bmp = Bitmap.createBitmap(f.w, f.h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0,0,f.w,f.h,m.cor1,m.cor2,Shader.TileMode.CLAMP));
        c.drawRect(0,0,f.w,f.h,p); p.setShader(null);
        // foto de fundo (só plano pago): cobre o banner com véu escuro p/ leitura
        if (fundo!=null) {
            float escala=Math.max((float)f.w/fundo.getWidth(),(float)f.h/fundo.getHeight());
            float dw=fundo.getWidth()*escala, dh=fundo.getHeight()*escala;
            c.drawBitmap(fundo,null,new RectF((f.w-dw)/2,(f.h-dh)/2,(f.w+dw)/2,(f.h+dh)/2),p);
            p.setColor(0x99000000); c.drawRect(0,0,f.w,f.h,p);
            p.setShader(new LinearGradient(0,f.h*0.55f,0,f.h,0x00000000,0xCC000000,Shader.TileMode.CLAMP));
            c.drawRect(0,0,f.w,f.h,p); p.setShader(null);
        }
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
        p.setColor(Color.WHITE); p.setTextSize(f.w*0.105f);
        y = drawWrapped(c,p,titulo,pad,y,f.w-pad*2,f.w*0.125f,3);
        // subtítulo
        p.setColor(m.destaque); p.setTextSize(f.w*0.055f);
        p.setTypeface(Typeface.create(Typeface.DEFAULT,Typeface.BOLD_ITALIC));
        y += f.w*0.02f;
        y = drawWrapped(c,p,subtitulo,pad,y,f.w-pad*2,f.w*0.07f,2);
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
        if (logo!=null) {
            float tam=f.w*0.20f, x=f.w-tam-f.w*0.05f, yLogo=f.h*0.035f;
            p.setColor(0xFFFFFFFF);
            c.drawRoundRect(new RectF(x-6,yLogo-6,x+tam+6,yLogo+tam+6),36,36,p);
            c.save();
            Path clip=new Path();
            clip.addRoundRect(new RectF(x,yLogo,x+tam,yLogo+tam),32,32,Path.Direction.CW);
            c.clipPath(clip);
            float esc=Math.max(tam/logo.getWidth(),tam/logo.getHeight());
            float dw=logo.getWidth()*esc, dh=logo.getHeight()*esc;
            c.drawBitmap(logo,null,new RectF(x+(tam-dw)/2,yLogo+(tam-dh)/2,x+(tam+dw)/2,yLogo+(tam+dh)/2),p);
            c.restore();
        }
        drawMarca(c,f,marcaNome,marcaWhats,marca,m.destaque);
        return bmp;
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
