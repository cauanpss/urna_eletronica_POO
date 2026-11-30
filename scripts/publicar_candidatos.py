"""Publique o cadastro de demonstracao com uma conta Google autorizada."""
import argparse
import base64
import json
from pathlib import Path
import re
import subprocess
import unicodedata
from urllib.error import HTTPError
from urllib.request import Request, urlopen

CATALOGO = (
    ("91001", "Ana Lima", "DEMO A", "VEREADOR"),
    ("92002", "Bruno Reis", "DEMO B", "VEREADOR"),
    ("12", "Joao Silva", "ABC", "PREFEITO"),
    ("45", "Maria Souza", "XYZ", "PREFEITO"),
    ("77", "Carlos Santos", "DEF", "PREFEITO"),
)
FOTOS = Path(__file__).resolve().parent.parent / "src" / "fotos"


def nome_normalizado(valor):
    texto = unicodedata.normalize("NFD", valor.casefold())
    sem_acentos = "".join(letra for letra in texto if not unicodedata.combining(letra))
    return " ".join(sem_acentos.split())


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("projeto", help="ID do projeto Firebase")
    args = parser.parse_args()
    if not re.fullmatch(r"[a-z0-9-]+", args.projeto):
        parser.error("ID do projeto invalido")
    token = subprocess.check_output(["gcloud", "auth", "print-access-token"], text=True).strip()
    raiz = f"projects/{args.projeto}/databases/(default)/documents"
    endpoint = "https://firestore.googleapis.com/v1/"
    headers = {"Authorization": f"Bearer {token}", "Content-Type": "application/json"}

    def request(path, data=None):
        body = json.dumps(data).encode("utf-8") if data is not None else None
        with urlopen(Request(endpoint + path, data=body, headers=headers), timeout=25) as resposta:
            return json.load(resposta)

    escritas = []
    for numero, nome, partido, cargo in CATALOGO:
        campos = {chave: {"stringValue": valor}
                  for chave, valor in zip(("numero", "nome", "partido", "cargo"), (numero, nome, partido, cargo))}
        caminho = f"{raiz}/candidatos/{numero}"
        try:
            atual = request(caminho)
        except HTTPError as erro:
            if erro.code != 404:
                raise
            atual = None

        if atual is not None:
            campos_atuais = atual.get("fields", {})
            nome_atual = campos_atuais.get("nome", {}).get("stringValue")
            if isinstance(nome_atual, str) and nome_normalizado(nome_atual) == nome_normalizado(nome):
                campos.pop("nome")
            divergencias = [chave for chave, valor in campos.items()
                            if chave in campos_atuais and campos_atuais[chave] != valor]
            if divergencias:
                raise SystemExit(f"Cadastro {numero} difere nos campos {', '.join(divergencias)}. Nenhuma escrita foi enviada.")

        foto = (FOTOS / f"{numero}.jpg").read_bytes()
        if len(foto) > 128 * 1024 or not foto.startswith(b"\xff\xd8"):
            raise SystemExit(f"Foto {numero} invalida ou maior que 128 KiB.")
        campos["fotoJpeg"] = {"bytesValue": base64.b64encode(foto).decode("ascii")}
        precondicao = {"exists": False} if atual is None else {"updateTime": atual["updateTime"]}
        escritas.append({
            "update": {"name": caminho, "fields": campos},
            "updateMask": {"fieldPaths": list(campos)},
            "currentDocument": precondicao,
        })
    request(raiz + ":commit", {"writes": escritas})
    print(f"{len(escritas)} candidatos e retratos publicados em {args.projeto}.")


if __name__ == "__main__":
    try:
        main()
    except HTTPError as erro:
        raise SystemExit(f"O Firestore respondeu HTTP {erro.code}. Confira o projeto e as permissoes da conta Google.") from None
