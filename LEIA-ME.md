# Norte Banners v1.0.0 — para teste no aparelho

Aplicativo Android de banners de filmes e jogos (nome neutro, sem mencionar IPTV).

## O que entrou
- 6 banners: filme mais assistido, dia de jogo, maratona de séries, família/kids, promoção e lançamento especial (⭐).
- Textos editáveis: título, subtítulo, sinopse (vai no texto do WhatsApp e, se marcar, também escrita no banner) e preço.
- Formatos Status (1080x1920), Feed (1080x1350) e Quadrado (1080x1080), PNG em alta resolução.
- Compartilhar imagem + texto juntos no WhatsApp (grupo/status), baixar PNG para a galeria e copiar legenda com sinopse.
- Marca d'água: rodapé, diagonal, canto ou rodapé+diagonal.
- **Grátis:** anúncio fixo embaixo, tela cheia ao abrir/compartilhar/baixar (limite de 1 por minuto, política do AdMob), vídeo premiado libera o banner especial, marca fixa "Norte Banners".
- **Pago mensal/anual:** sem anúncios, marca com nome e WhatsApp do revendedor, todos os banners.
- Janelas no estilo do aplicativo, mensagens em português simples.
- Atualização automática preparada (Config.UPDATE_JSON_URL), falta hospedar o JSON.

## Anúncios (AdMob)
- Conta criada em 18/12/2026 na conta Google principal do dono. App "Banners Filmes e Jogos".
- IDs reais em `Config.java` (único lugar): aplicativo, banner inferior e intersticial.
- Unidade de vídeo premiado ainda NÃO criada no painel: código usa ID de teste oficial até criar e trocar em Config.java.
- AdMob marcou "Requer revisão": anúncios reais só veiculam após vincular o app à app store e aprovação; conta em verificação (~24h).
- Mediação Meta Audience Network + AppLovin: estrutura pronta (adaptadores entram no build.gradle e configuração no painel AdMob), ainda não ligada.
- Política de privacidade pronta em `site/politica-privacidade.html`, para publicar em nortecoders.com.br (ainda NÃO publicada).

## Pagamento automático (preparado, não ligado)
- Backend em `backend/`: migração Supabase `banners_assinaturas` + Edge Function `banners-pagamento` (Pix Asaas, webhook ativa sozinho, venceu volta pro grátis).
- Ainda não publicado: falta aplicar migração + publicar função num projeto Supabase existente, cadastrar secrets (ASAAS_API_KEY, ASAAS_ENV, ASAAS_WEBHOOK_TOKEN), configurar webhook no Asaas e preencher BACKEND_URL/BACKEND_ANON_KEY em Config.java.
- Enquanto isso, o app está em modo teste: "Simular pagamento (teste)" ativa o plano no aparelho para testar o fluxo. Ninguém é cobrado.
- Preços configuráveis em Config.java: mensal R$ 9,90; anual R$ 49,90 (confirmado pelo dono em 18/12/2026).

## Teste do dono no celular
1. Instalar o APK e abrir: conferir se aparece anúncio (pode não veicular até o AdMob aprovar).
2. Escolher um banner, editar título/sinopse e tocar em compartilhar: deve abrir o WhatsApp com imagem + texto.
3. Baixar PNG e conferir na galeria (pasta NorteBanners) para postar no status.
4. Tocar no banner especial ⭐ e testar o vídeo premiado (ID de teste).
5. Assinar → simular pagamento (teste): anúncios somem e a marca d'água passa a ser a sua.

## Decisão 18/12/2026 — lançamento sem Play Store
- Sem Play Store por enquanto (conta de desenvolvedor US$ 25 fica para depois, com dinheiro das primeiras vendas). Lançamento direto por link/APK, plano pago com ativação automática no Pix.
- Enquanto o AdMob não aprovar/vincular loja, o grátis mostra propaganda própria (house ads) do plano pago e da Norte Coders nos mesmos lugares: banner embaixo, tela cheia ao abrir/compartilhar/baixar e no lugar do vídeo premiado.
- Troca automática para AdMob sem nova versão: editar `config/ads.json` no repositório mudando `"adsMode": "house"` para `"admob"`; o app lê ao abrir.
- Atualização automática lê `config/versao.json` no repositório.
- House ads em rodízio: plano pago do Norte Banners, Norte Gestor e Norte Painel, com botão para o WhatsApp 93 99208-4808. Sem mencionar IPTV.

## Correção v1.0.3 (18/12/2026) — propaganda própria não aparecia
- Causa: a faixa de propaganda ficava no fim da página que rola (depois de todos os campos e botões), então na tela inicial o dono não via nada; a tela cheia ao abrir também demorava e podia passar despercebida.
- Correção: faixa FIXA embaixo, fora da área que rola, sempre visível no grátis com rótulo "Propaganda", rodízio a cada 15 segundos (plano pago, Norte Gestor, Norte Painel) e toque abrindo WhatsApp 93 99208-4808 ou os planos. Tela cheia ao abrir em 1,5s, sem fechar sozinha (só sai tocando em "Continuar grátis" ou no botão da propaganda). Ao compartilhar/baixar, propaganda própria respeita intervalo de 15s (AdMob continua 60s).
- No pago, faixa e tela cheia somem. Troca remota house->admob em `config/ads.json` continua igual; IDs reais do AdMob em `Config.java`.
- Atualização automática agora compara com a versão instalada (antes era número fixo).
- Aguardando reteste do dono no aparelho; não afirmar que funciona lá antes disso.

## v1.0.4 (18/12/2026) — mais categorias + catálogo
- Novos modelos editáveis (12 no total): Top 10 Filmes e Top 5 Filmes (lista numerada, um item por linha), Jogos do Dia (jogos com horário), Séries Mais Assistidas (lista), Lançamento de Série e Lançamento de Filme, além dos 6 originais. Lista aparece desenhada no banner e vai no texto do WhatsApp.
- Catálogo dentro do aplicativo: seções Em alta, Chegou essa semana (Netflix, Prime Video, Disney+ — nomes só em texto, sem logos), Filmes no cinema e Jogos do dia. Tocar num item preenche título, subtítulo e sinopse do banner, pronto para compartilhar.
- Catálogo remoto editável em `config/catalogo.json` (atualizar títulos/sinopses toda semana, sinopses próprias); sem internet, usa reserva embutida. Sem prometer conteúdo nem lista de reprodução.
- Nota: a build v1.0.3 (só correção da propaganda) terminou antes de os pedidos de categorias/catálogo chegarem; a v1.0.4 junta tudo numa build só. Aguardando reteste do dono no aparelho.
- Plano pago: foto da logo do revendedor (galeria, canto do banner) e foto de fundo do banner (galeria), junto com nome/WhatsApp editáveis e sem propaganda. No grátis, tocar nesses botões mostra os planos e a marca continua fixa Norte Banners com propaganda.

- v1.0.5 (18/12/2026): banner nasce com cartaz/foto real do filme ou série (catálogo real de dez/2026: Vingadores: Doutor Destino, Duna: Parte Três, Emily em Paris T6, Orgulho e Preconceito, Ray Gunn, Maxton Hall T3, Only Murders T6 etc.), imagem por URL pública em config/catalogo.json com cache no aparelho e reserva embutida em assets/cartazes (offline nunca fica fundo vazio). Jogos do dia com jogos reais de 18/12/2026 e horários. Plano anual corrigido para R$ 49,90 (mensal R$ 9,90).
- v1.0.6 (18/12/2026): banners automáticos prontos na tela (foto real + nome + sinopse) com botões diretos em cada um — Compartilhar no WhatsApp (imagem+texto), Baixar imagem e Copiar texto; edição manual continua opcional tocando na imagem. Combo anual R$ 49,90: pagou o anual, ganha 3 meses de Norte Gestor grátis, resgate pelo WhatsApp 93 99208-4808 (mostrado na tela de planos e nas propagandas próprias; sem ativação automática do Gestor ainda).

## v1.0.7 (18/12/2026) — tela limpa, categorias e cartazes
- Reclamação do dono: v1.0.6 poluída, Top 10 como lista de texto e arte de jogos feia.
- Tela inicial limpa: categorias fixas no topo (Em alta, Top 10, Top 5, Jogos do Dia, Séries, Lançamentos, Netflix, Prime Video, Disney+, Cinema, Promoção). Clicar numa categoria mostra só a grade daquela categoria, com as CAPAS dos filmes/séries; Top 10/Top 5/Séries/Em alta com selo de posição 1-10 sobre o cartaz. Tocar no cartaz abre o banner pronto (cartaz + nome + sinopse) com WhatsApp imagem+texto, Baixar e Copiar texto; editar é opcional (botão "Editar").
- Jogos do Dia com arte nova profissional: estádio realista à noite ao fundo, cartões escuros com horário em selo dourado, times e campeonato; grade dos jogos + banner de todos ou de um jogo só.
- **Atualização diária automática:** o app lê `config/catalogo.json` do repositório ao abrir (link dentro do sistema, como o dono pediu). Rotina diária nossa (~07:30 America/Belem, cron `norte-banners-catalogo-diario`) pesquisa os jogos reais do dia e chegadas/lançamentos e atualiza esse arquivo, sem nova versão do app. Se a rotina falhar num dia, o app mostra o último catálogo válido guardado no aparelho, com a data dele — nunca fundo vazio.
- **Fonte dos dados:** APIs gratuitas avaliadas (TheSportsDB, football-data.org, API-Football, TMDB) exigem chave/cadastro ou têm limite que não cobre todos os jogos/cartazes de forma confiável; não pedimos cadastro nem pagamento ao dono. A fonte é a nossa rotina diária atualizando `config/catalogo.json` — para o usuário final é o mesmo efeito: abriu o app, jogos do dia e catálogo atualizados. Limite: depende da rotina rodar; em falha, vale o último catálogo válido com data.
- **Modo dono:** tocar 5 vezes no título "Norte Banners" e digitar o código de dono libera tudo naquele aparelho para sempre: sem propaganda, plano pago liberado e logo Norte Coders já embutida como marca d'água padrão (nome Norte Coders + WhatsApp 93 99208-4808), com troca de logo opcional. Não libera para quem só baixar o app (código guardado só como hash).
- **Atualização dentro do aplicativo:** ao abrir, se houver versão nova, aparece faixa verde no topo e janela oferecendo atualizar ali mesmo (baixa e abre a instalação, mantendo os dados), sem caçar link.
- **Assinatura única:** a partir da v1.0.7 todas as builds usam a mesma keystore permanente (guardada fora do repo público, em secrets do GitHub Actions; senha nunca no repo/chat). Mesmo pacote `com.nortecoders.banners` e versionCode sempre crescente: instala por cima mantendo dados. Atenção: as builds até a v1.0.6 usavam assinatura de debug gerada em cada build, então sair da v1.0.6 para a v1.0.7 pode exigir desinstalar uma última vez; da v1.0.7 em diante, instala por cima sempre.

## v1.0.8 (18/12/2026) — logo do dono, Games/GTA e canal dos jogos
- **Logo do dono já aplicada por padrão:** a logo Norte TV (a mesma aprovada nos outros aplicativos dele; antes o modo dono usava a logo Norte Coders) aparece inteira, sem corte, no canto de todo banner gerado/compartilhado/baixado, com rodapé "Norte TV • WhatsApp 93 99208-4808" — sem ativar código nem adicionar foto. No plano pago, a foto da logo do revendedor substitui a padrão; pago sem logo própria fica sem a logo do dono. Modo dono continua liberando tudo sem propaganda.
- **Categoria Games:** GTA VI (lançado em 19/11/2026 para PS5 e Xbox Series X|S), GTA V e GTA Online, EA Sports FC e Minecraft, com arte de divulgação própria (não é arte oficial, dito no texto), nome e texto pronto para WhatsApp igual aos filmes.
- **Jogos do Dia com canal:** cada jogo mostra onde vai passar (canal/plataforma) no cartão da grade, no banner compartilhável e no texto copiado. `config/catalogo.json` ganhou o campo `canal` em cada jogo e a rotina diária `norte-banners-catalogo-diario` (~07:30 America/Belem) pesquisa e preenche o canal; sem confirmação, escreve "canal a confirmar", nunca inventa.
- Mesma assinatura permanente da v1.0.7: instala por cima mantendo dados. Aguardando reteste do dono no aparelho.

## v1.0.9 (18/12/2026) — marca Norte Coders no banner padrão
- Pedido do dono: logo da Norte Coders (não Norte TV), só o nome Norte Coders no banner compartilhado, sem o número de WhatsApp dele — no lugar do número vai o site nortecoders.com.br (banner e legenda).
- Na versão paga, a pessoa coloca a logo dela, o nome da empresa dela e o WhatsApp dela.
- Modo dono continua liberando tudo sem propaganda. Mesma assinatura permanente: instala por cima mantendo dados. Aguardando reteste do dono no aparelho.

## v1.1.0 (20/12/2026) — interface nova aprovada pelo dono
- Modelo aprovado pelo dono aplicado no app: padrão azul/preto Norte Coders, prévia ao vivo em moldura visível enquanto edita, editor em 5 etapas com abas numeradas (Modelo, Textos, Marca, Estilo, Legenda) e botão Próximo, modelos com selo ✓ de selecionado, formato com proporção (Status 9:16, Feed 4:5, Quadrado 1:1), sliders de tamanho do título e escurecer fundo (valem no banner gerado, inclusive Jogos do Dia), legenda pronta com contador de caracteres e barra de ações Baixar / Legenda / WhatsApp.
- Todas as funções anteriores mantidas: catálogo, jogos com canal, sinopse, marca d'água, logo/foto de fundo no pago, preços R$ 9,90/mês e R$ 49,90/ano, house ads no grátis. Mesma assinatura: instala por cima mantendo dados. Aguardando teste do dono no aparelho.
