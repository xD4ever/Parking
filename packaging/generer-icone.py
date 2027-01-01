"""Génère packaging/gareo.ico : le logo de l'application (« P » noir sur carré arrondi lime, comme dans l'en-tête).

    python packaging/generer-icone.py

Il suffit de le relancer si le logo change ; l'icône générée est versionnée avec le projet.
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

LIME = (0xDC, 0xF2, 0x47, 255)
NOIR = (0x0E, 0x0E, 0x0E, 255)
TAILLE = 256
POLICES = ["C:/Windows/Fonts/segoeuib.ttf", "C:/Windows/Fonts/arialbd.ttf", "DejaVuSans-Bold.ttf"]


def police(taille):
    for chemin in POLICES:
        try:
            return ImageFont.truetype(chemin, taille)
        except OSError:
            continue
    return ImageFont.load_default()


def dessiner():
    image = Image.new("RGBA", (TAILLE, TAILLE), (0, 0, 0, 0))
    d = ImageDraw.Draw(image)
    # même proportion d'arrondi que le logo de l'application (12 px pour 40 px)
    d.rounded_rectangle((0, 0, TAILLE - 1, TAILLE - 1), radius=int(TAILLE * 12 / 40), fill=LIME)
    f = police(int(TAILLE * 0.62))
    gauche, haut, droite, bas = d.textbbox((0, 0), "P", font=f)
    x = (TAILLE - (droite - gauche)) / 2 - gauche
    y = (TAILLE - (bas - haut)) / 2 - haut
    d.text((x, y), "P", font=f, fill=NOIR)
    return image


if __name__ == "__main__":
    sortie = Path(__file__).with_name("gareo.ico")
    dessiner().save(sortie, sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64), (128, 128), (256, 256)])
    print(f"Icône écrite : {sortie}")
