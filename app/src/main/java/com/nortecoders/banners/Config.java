package com.nortecoders.banners;

/** Único lugar de configuração. Trocar aqui os IDs reais do AdMob quando
 *  o cadastro terminar (e o APPLICATION_ID no AndroidManifest). */
public final class Config {
    private Config() {}

    // IDs REAIS do AdMob do dono (app "Banners Filmes e Jogos", criado 18/12/2026).
    // App em "Requer revisão": anúncios reais só veiculam após vincular à app store
    // e aprovação do AdMob; conta em verificação (~24h).
    public static final String ADMOB_APP_ID        = "ca-app-pub-9206740531387918~3837893253";
    public static final String ADMOB_BANNER_ID     = "ca-app-pub-9206740531387918/2522134123";
    public static final String ADMOB_INTERSTITIAL_ID = "ca-app-pub-9206740531387918/6431946206";
    // PENDENTE: unidade premiada ainda não criada no painel AdMob.
    // Valor abaixo é o ID de teste oficial; trocar pelo real quando criar.
    public static final String ADMOB_REWARDED_ID   = "ca-app-pub-3940256099942544/5224354917";
    public static final boolean ADS_TEST_MODE = false;

    // Planos (anual confirmado pelo dono em 18/12/2026).
    public static final double PRECO_MENSAL = 9.90;
    public static final double PRECO_ANUAL  = 49.90;

    // Backend de ativação automática (Supabase Edge Function banners-pagamento).
    // Preencher após publicar a função; vazio = modo teste local.
    public static final String BACKEND_URL = "";
    public static final String BACKEND_ANON_KEY = "";

    // Atualização automática: JSON {versionCode, versionName, apkUrl, novidades}.
    public static final String UPDATE_JSON_URL =
        "https://raw.githubusercontent.com/mozervasconcelos6968-del/norte-banners-app/main/config/versao.json";

    // Propaganda própria (house ads) enquanto o AdMob não aprovar/vincular
    // a loja (decisão do dono 18/12/2026: sem Play Store por enquanto).
    // Troca automática sem nova versão: editar config/ads.json no repositório
    // mudando "adsMode" de "house" para "admob".
    public static final String ADS_CONFIG_URL =
        "https://raw.githubusercontent.com/mozervasconcelos6968-del/norte-banners-app/main/config/ads.json";
    public static final boolean ADS_HOUSE_DEFAULT = true;

    // Catálogo de filmes/séries/jogos: editar config/catalogo.json no
    // repositório toda semana; o app lê ao abrir, com reserva embutida.
    public static final String CATALOGO_URL =
        "https://raw.githubusercontent.com/mozervasconcelos6968-del/norte-banners-app/main/config/catalogo.json";

    public static final String MARCA_GRATIS = "Norte Banners";
    public static final String WHATSAPP_GRATIS = "";

    // Limite de frequência do intersticial (política do AdMob).
    public static final long INTERSTITIAL_MIN_INTERVAL_MS = 60_000;
    // Propaganda própria: intervalo menor para aparecer também ao
    // compartilhar/baixar logo depois de abrir (pedido do dono).
    public static final long HOUSE_MIN_INTERVAL_MS = 15_000;
}
