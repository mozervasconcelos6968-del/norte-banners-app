#!/usr/bin/env python3
"""Gera config/jogos-hoje.png a partir de config/catalogo.json.

Usado pela rotina diaria do catalogo (07:30 America/Belem) e pelo
Norte Gestor, que envia esta imagem + texto no WhatsApp dos clientes
marcados com "Jogos do dia". Sem jogo no catalogo, nao gera imagem
nova (sai com codigo 2) para o Gestor nao enviar banner velho.
"""
import json
import os
import sys
import textwrap

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CATALOGO = os.path.join(ROOT, "config", "catalogo.json")
SAIDA = os.path.join(ROOT, "config", "jogos-hoje.png")

W, H = 1080, 1350
BG = (5, 10, 24)
NEON = (0, 212, 255)
WHITE = (255, 255, 255)
MUTED = (170, 195, 225)
CARD = (13, 28, 54)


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


def main():
    with open(CATALOGO, encoding="utf-8") as f:
        cat = json.load(f)
    jogos = cat.get("jogos") or []
    if not jogos:
        print("sem jogos no catalogo; imagem nao gerada")
        return 2
    data = str(cat.get("atualizadoEm") or "")
    data_br = "/".join(reversed(data.split("-"))) if len(data) == 10 else data

    img = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(img)
    d.rectangle([0, 0, W, 14], fill=NEON)
    d.text((60, 48), "JOGOS DO DIA", font=font(76), fill=WHITE)
    d.text((62, 140), f"Hoje, {data_br}  •  horario de Brasilia",
           font=font(34, bold=False), fill=NEON)

    y = 225
    max_jogos = 7
    for j in jogos[:max_jogos]:
        d.rounded_rectangle([50, y, W - 50, y + 128], radius=22, fill=CARD)
        d.rectangle([50, y, 62, y + 128], fill=NEON)
        horario = str(j.get("horario") or "")
        d.text((86, y + 16), horario, font=font(44), fill=NEON)
        confronto = f"{j.get('mandante','')} x {j.get('visitante','')}"
        linhas = textwrap.wrap(confronto, width=34)[:1]
        d.text((250, y + 14), linhas[0] if linhas else confronto,
               font=font(38), fill=WHITE)
        detalhe = str(j.get("campeonato") or "")
        canal = str(j.get("canal") or "canal a confirmar")
        d.text((250, y + 66), f"{detalhe}  •  {canal}"[:50],
               font=font(28, bold=False), fill=MUTED)
        y += 146

    d.text((60, H - 92), "NORTE CODERS", font=font(40), fill=NEON)
    d.text((60, H - 46), "nortecoders.com.br", font=font(30, bold=False),
           fill=MUTED)
    img.save(SAIDA, "PNG", optimize=True)
    print(f"gerado {SAIDA} com {min(len(jogos), max_jogos)} jogos de {data}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
