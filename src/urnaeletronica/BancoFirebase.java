package urnaeletronica;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.HashMap;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class BancoFirebase {
    private final HttpClient cliente = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8)).build();
    private final Gson gson = new Gson();
    private final String documentos;
    private final String login;
    private final String email;
    private final String senha;
    private String token;

    BancoFirebase(String projeto, String chave, String email, String senha) {
        this(projeto, chave, email, senha,
                "https://firestore.googleapis.com", "https://identitytoolkit.googleapis.com");
    }

    BancoFirebase(String projeto, String chave, String email, String senha,
            String firestore, String authentication) {
        if (!projeto.matches("[a-z0-9-]+")) {
            throw new IllegalArgumentException("FIREBASE_PROJECT_ID inv\u00e1lido.");
        }
        documentos = firestore + "/v1/projects/" + projeto + "/databases/(default)/documents/";
        login = authentication + "/v1/accounts:signInWithPassword?key=" + codificar(chave);
        this.email = email;
        this.senha = senha;
    }

    ArrayList<Candidato> listarCandidatos() {
        var candidatos = new ArrayList<Candidato>();
        visitarDocumentos("candidatos", documento -> {
            JsonObject campos = documento.getAsJsonObject("fields");
            Cargo cargo = Cargo.valueOf(texto(campos, "cargo"));
            String numero = texto(campos, "numero");
            String caminho = documento.get("name").getAsString();
            if (!cargo.aceita(numero) || !caminho.endsWith("/candidatos/" + numero)) {
                throw new IllegalStateException("O ID e o n\u00famero do candidato devem coincidir e ter a quantidade de d\u00edgitos do cargo.");
            }
            var candidato = new Candidato(Integer.parseInt(numero), texto(campos, "nome"),
                    texto(campos, "partido"), cargo);
            if (campos.has("foto")) {
                candidato.setFoto(texto(campos, "foto"));
            }
            if (campos.has("fotoJpeg")) {
                JsonObject campoFoto = campos.getAsJsonObject("fotoJpeg");
                if (campoFoto.has("bytesValue")) {
                    String base64 = campoFoto.get("bytesValue").getAsString();
                    if (base64.length() <= 180_000) {
                        try {
                            candidato.setFotoJpeg(Base64.getDecoder().decode(base64));
                        } catch (IllegalArgumentException e) {
                            // A tela ainda pode carregar a foto local.
                        }
                    }
                }
            }
            candidatos.add(candidato);
        });
        candidatos.sort(Comparator.comparingInt(Candidato::getNumero));
        for (Cargo cargo : Cargo.values()) {
            if (candidatos.stream().noneMatch(candidato -> candidato.getCargo() == cargo)) {
                throw new IllegalStateException("Cadastre pelo menos um candidato a " + cargo.getNome() + ".");
            }
        }
        return candidatos;
    }

    void gravar(UUID id, Escolha vereador, Escolha prefeito) {
        JsonObject campos = new JsonObject();
        campos.add(Cargo.VEREADOR.getCampo(), escreverEscolha(vereador));
        campos.add(Cargo.PREFEITO.getCampo(), escreverEscolha(prefeito));
        campos.add("dataHora", campo("timestampValue", Instant.now().toString()));
        JsonObject documento = new JsonObject();
        documento.add("fields", campos);

        HttpResponse<String> resposta = firestore("votos?documentId=" + id, documento);
        if (resposta.statusCode() == 409) {
            // Uma tentativa anterior pode ter sido aceita antes da perda da resposta.
            JsonObject salvo = lerResposta(firestore("votos/" + id, null), "consultar a c\u00e9dula")
                    .getAsJsonObject("fields");
            if (lerEscolha(salvo, Cargo.VEREADOR).equals(vereador)
                    && lerEscolha(salvo, Cargo.PREFEITO).equals(prefeito)) {
                return;
            }
            throw new IllegalStateException("O identificador j\u00e1 pertence a outra c\u00e9dula.");
        }
        lerResposta(resposta, "gravar a c\u00e9dula");
    }

    Map<Cargo, Map<Escolha, Integer>> apurar() {
        Map<Cargo, Map<Escolha, Integer>> totais = new EnumMap<>(Cargo.class);
        for (Cargo cargo : Cargo.values()) {
            totais.put(cargo, new HashMap<>());
        }
        visitarDocumentos("votos", documento -> {
            JsonObject campos = documento.getAsJsonObject("fields");
            for (Cargo cargo : Cargo.values()) {
                totais.get(cargo).merge(lerEscolha(campos, cargo), 1, Integer::sum);
            }
        });
        return totais;
    }

    private static JsonObject escreverEscolha(Escolha escolha) {
        JsonObject valores = new JsonObject();
        valores.add("tipo", campo("stringValue", escolha.tipo().name()));
        if (escolha.numero() != null) {
            valores.add("numeroCandidato", campo("stringValue", escolha.numero().toString()));
        }
        JsonObject mapa = new JsonObject();
        mapa.add("fields", valores);
        JsonObject campo = new JsonObject();
        campo.add("mapValue", mapa);
        return campo;
    }

    private static Escolha lerEscolha(JsonObject campos, Cargo cargo) {
        JsonObject escolha = campos.getAsJsonObject(cargo.getCampo())
                .getAsJsonObject("mapValue").getAsJsonObject("fields");
        Escolha.Tipo tipo = Escolha.Tipo.valueOf(texto(escolha, "tipo"));
        if (tipo == Escolha.Tipo.NOMINAL) {
            String numero = texto(escolha, "numeroCandidato");
            if (!cargo.aceita(numero)) {
                throw new IllegalStateException("N\u00famero inv\u00e1lido na c\u00e9dula.");
            }
            return new Escolha(tipo, Integer.parseInt(numero));
        }
        return new Escolha(tipo, null);
    }

    private void visitarDocumentos(String colecao, Consumer<JsonObject> visitar) {
        String proximaPagina = "";
        do {
            String caminho = colecao + "?pageSize=100";
            if (!proximaPagina.isEmpty()) {
                caminho += "&pageToken=" + codificar(proximaPagina);
            }
            JsonObject resultado = lerResposta(firestore(caminho, null), "ler " + colecao);
            if (resultado.has("documents")) {
                resultado.getAsJsonArray("documents").forEach(doc -> visitar.accept(doc.getAsJsonObject()));
            }
            proximaPagina = resultado.has("nextPageToken")
                    ? resultado.get("nextPageToken").getAsString() : "";
        } while (!proximaPagina.isEmpty());
    }

    private HttpResponse<String> firestore(String caminho, JsonObject corpo) {
        if (token == null) {
            autenticar();
        }
        HttpResponse<String> resposta = enviar(documentos + caminho, corpo, token);
        if (resposta.statusCode() == 401) {
            autenticar();
            resposta = enviar(documentos + caminho, corpo, token);
        }
        return resposta;
    }

    private void autenticar() {
        JsonObject credenciais = new JsonObject();
        credenciais.addProperty("email", email);
        credenciais.addProperty("password", senha);
        credenciais.addProperty("returnSecureToken", true);
        token = lerResposta(enviar(login, credenciais, null), "autenticar no Firebase")
                .get("idToken").getAsString();
    }

    private HttpResponse<String> enviar(String url, JsonObject corpo, String autorizacao) {
        HttpRequest.Builder requisicao = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(12));
        if (autorizacao != null) {
            requisicao.header("Authorization", "Bearer " + autorizacao);
        }
        if (corpo != null) {
            requisicao.header("Content-Type", "application/json; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(corpo)));
        }
        try {
            return cliente.send(requisicao.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new IllegalStateException("Falha de comunica\u00e7\u00e3o com o Firebase.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Comunica\u00e7\u00e3o com o Firebase interrompida.", e);
        }
    }

    private static JsonObject lerResposta(HttpResponse<String> resposta, String operacao) {
        if (resposta.statusCode() < 200 || resposta.statusCode() >= 300) {
            throw new IllegalStateException("Falha ao " + operacao + " (HTTP " + resposta.statusCode() + ").");
        }
        return JsonParser.parseString(resposta.body()).getAsJsonObject();
    }

    private static JsonObject campo(String tipo, String valor) {
        JsonObject campo = new JsonObject();
        campo.addProperty(tipo, valor);
        return campo;
    }

    private static String texto(JsonObject campos, String chave) {
        JsonObject campo = campos == null ? null : campos.getAsJsonObject(chave);
        if (campo == null || !campo.has("stringValue")) {
            throw new IllegalStateException("Campo de texto ausente ou inv\u00e1lido no Firestore: " + chave);
        }
        return campo.get("stringValue").getAsString();
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }
}
