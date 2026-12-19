#!/usr/bin/env python3
"""Gera config/jogos-hoje.png a partir de config/catalogo.json.

Usado pela rotina diaria do catalogo (07:30 America/Belem) e pelo
Norte Gestor, que envia SOMENTE esta imagem no WhatsApp dos clientes
marcados com "Jogos do dia" (pedido do dono em 19/12/2026: so imagem,
sem texto). Por isso o banner traz tudo: jogos, horario, canal onde
passa (ou "canal a confirmar", nunca inventado) e rodape avisando que
e envio automatico e que e so responder para desativar.
Sem jogo no catalogo, nao gera imagem nova (sai com codigo 2) para o
Gestor nao enviar banner velho.
"""
import json
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CATALOGO = os.path.join(ROOT, "config", "catalogo.json")
SAIDA = os.path.join(ROOT, "config", "jogos-hoje.png")

W, H = 1080, 1350
NEON = (0, 212, 255)
GREEN = (46, 230, 140)
YELLOW = (255, 205, 40)
WHITE = (255, 255, 255)
MUTED = (185, 210, 240)


def font(size, bold=True):
    names = [
        "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf" if bold
        else "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf",
        "/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf" if bold
        else "/usr/share/fonts/truetype/liberation/LiberationSans-Regular.ttf",
    ]
    for n in names:
        if os.path.exists(n):
            return ImageFont.truetype(n, size)
    return ImageFont.load_default()


def fit(d, text, size, max_w, bold=True, min_size=20):
    """Maior fonte (ate size) em que text cabe em max_w."""
    while size > min_size and d.textlength(text, font=font(size, bold)) > max_w:
        size -= 2
    return font(size, bold)


def background():
    """Estadio a noite: ceu, refletores, arquibancada e gramado."""
    img = Image.new("RGB", (W, H))
    px = img.load()
    for y in range(H):
        t = y / H
        if t < 0.62:  # ceu -> arquibancada
            r = int(4 + 26 * t)
            g = int(16 + 44 * t)
            b = int(48 + 52 * t)
        else:  # gramado
            u = (t - 0.62) / 0.38
            r = int(8 + 10 * u)
            g = int(74 + 66 * u)
            b = int(38 + 22 * u)
        for x in range(W):
            px[x, y] = (r, g, b)
    d = ImageDraw.Draw(img, "RGBA")
    # listras do gramado
    for i in range(8):
        if i % 2 == 0:
            x0 = i * W // 8
            d.polygon([(x0, int(H * 0.62)), (x0 + W // 8, int(H * 0.62)),
                       (x0 + W // 8 + 90, H), (x0 - 90, H)],
                      fill=(255, 255, 255, 14))
    # linha do meio-campo
    d.ellipse([W // 2 - 330, H - 300, W // 2 + 330, H + 60],
              outline=(255, 255, 255, 70), width=6)
    # torcida (pontinhos) na arquibancada
    rnd = random.Random(19)
    for _ in range(2600):
        x = rnd.randrange(0, W)
        y = rnd.randrange(int(H * 0.30), int(H * 0.60))
        c = rnd.choice([(255, 255, 255), NEON, YELLOW, (140, 190, 255)])
        d.point((x, y), fill=c + (90,))
    # refletores
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    for cx in (110, W - 110):
        gd.ellipse([cx - 190, -120, cx + 190, 260], fill=(190, 235, 255, 120))
        gd.polygon([(cx - 30, 60), (cx + 30, 60), (cx + 330, 760),
                    (cx - 330, 760)], fill=(170, 225, 255, 34))
    img = Image.alpha_composite(img.convert("RGBA"),
                                glow.filter(ImageFilter.GaussianBlur(60)))
    d = ImageDraw.Draw(img, "RGBA")
    for cx in (110, W - 110):
        d.rectangle([cx - 6, 70, cx + 6, 300], fill=(200, 225, 245, 200))
        for dx in (-42, -14, 14, 42):
            for dy in (0, 34):
                d.ellipse([cx + dx - 13, 26 + dy, cx + dx + 13, 52 + dy],
                          fill=(255, 255, 240, 255))
    return img


def ball(d, cx, cy, r):
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=WHITE,
              outline=(20, 30, 50), width=3)
    pts = [(cx + r * 0.42 * math.cos(-math.pi / 2 + i * 2 * math.pi / 5),
            cy + r * 0.42 * math.sin(-math.pi / 2 + i * 2 * math.pi / 5))
           for i in range(5)]
    d.polygon(pts, fill=(20, 30, 50))
    for i in range(5):
        a = -math.pi / 2 + i * 2 * math.pi / 5
        d.line([cx + r * 0.42 * math.cos(a), cy + r * 0.42 * math.sin(a),
                cx + r * math.cos(a), cy + r * math.sin(a)],
               fill=(20, 30, 50), width=3)


def main():
    with open(CATALOGO, encoding="utf-8") as f:
        cat = json.load(f)
    jogos = cat.get("jogos") or []
    if not jogos:
        print("sem jogos no catalogo; imagem nao gerada")
        return 2
    data = str(cat.get("atualizadoEm") or "")
    data_br = "/".join(reversed(data.split("-"))) if len(data) == 10 else data

    img = background()
    d = ImageDraw.Draw(img, "RGBA")
    d.rectangle([0, 0, W, 16], fill=NEON + (255,))

    # Titulo
    ball(d, 84, 92, 34)
    d.text((142, 48), "JOGOS", font=font(84), fill=WHITE)
    tw = d.textlength("JOGOS ", font=font(84))
    d.text((142 + tw, 48), "DO DIA", font=font(84), fill=YELLOW)
    d.text((142, 162), f"Hoje, {data_br}  •  horário de Brasília",
           font=font(36, bold=False), fill=(205, 235, 255))

    # Cards dos jogos
    jogos = jogos[:7]
    top, bottom = 232, H - 178
    gap = 14
    card_h = (bottom - top - gap * (len(jogos) - 1)) // len(jogos)
    y = top
    for j in jogos:
        d.rounded_rectangle([44, y, W - 44, y + card_h], radius=24,
                            fill=(6, 18, 40, 218),
                            outline=(0, 212, 255, 130), width=2)
        d.rounded_rectangle([44, y, 58, y + card_h], radius=7,
                            fill=GREEN + (255,))
        # horario em selo
        horario = str(j.get("horario") or "--h--")
        hf = font(40)
        hw = d.textlength(horario, font=hf) + 36
        d.rounded_rectangle([78, y + card_h // 2 - 34, 78 + hw,
                             y + card_h // 2 + 34], radius=18,
                            fill=YELLOW + (255,))
        d.text((78 + hw / 2, y + card_h // 2), horario, font=hf,
               fill=(16, 26, 10), anchor="mm")
        tx = 78 + hw + 26
        max_w = W - 44 - 24 - tx
        confronto = f"{j.get('mandante','')} x {j.get('visitante','')}"
        d.text((tx, y + 14), confronto,
               font=fit(d, confronto, 40, max_w), fill=WHITE)
        campeonato = str(j.get("campeonato") or "")
        # canal onde passa, bem visivel
        canal = str(j.get("canal") or "").strip() or "canal a confirmar"
        canal_txt = "📺 " + canal
        # DejaVu nao tem emoji de TV: desenha o icone e usa texto puro.
        canal_txt = (campeonato + "  •  " + canal) if campeonato else canal
        cf = fit(d, canal_txt, 31, max_w - 52)
        cy = y + card_h - 44
        d.rounded_rectangle([tx, cy - 4, tx + 40, cy + 26], radius=6,
                            outline=NEON + (255,), width=3)
        d.line([tx + 12, cy - 14, tx + 20, cy - 4], fill=NEON + (255,), width=3)
        d.line([tx + 28, cy - 14, tx + 20, cy - 4], fill=NEON + (255,), width=3)
        d.text((tx + 52, cy - 6), canal_txt, font=cf, fill=NEON)
        y += card_h + gap

    # Rodape: marca + aviso de envio automatico / desativar
    d.rectangle([0, H - 158, W, H], fill=(4, 12, 30, 235))
    d.rectangle([0, H - 158, W, H - 152], fill=NEON + (255,))
    d.text((54, H - 138), "NORTE CODERS", font=font(38), fill=NEON)
    tw = d.textlength("NORTE CODERS  ", font=font(38))
    d.text((54 + tw, H - 132), "nortecoders.com.br",
           font=font(30, bold=False), fill=MUTED)
    aviso = "Envio automático. Não quer receber? Responda aqui que desativamos."
    d.text((54, H - 82), aviso, font=fit(d, aviso, 33, W - 108, bold=False),
           fill=(255, 240, 200))
    img.convert("RGB").save(SAIDA, "PNG", optimize=True)
    print(f"gerado {SAIDA} com {len(jogos)} jogos de {data}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
