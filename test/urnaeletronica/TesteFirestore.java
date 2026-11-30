package urnaeletronica;

import com.google.gson.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

class TesteFirestore {
    static void verificar(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) throws Exception {
        var urnaRemota = new ConcurrentSkipListMap<String, JsonObject>();
        var falhar = new AtomicBoolean();
        var expirar = new AtomicBoolean();
        var logins = new AtomicInteger();
        var servidor = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        String base = "/v1/projects/demo-urna/databases/(default)/documents/";
        servidor.createContext("/", req -> {
            try {
                String caminho = req.getRequestURI().getPath();
                String consulta = req.getRequestURI().getRawQuery();
                int status = 200;
                JsonObject resposta = new JsonObject();
                if (caminho.equals("/v1/accounts:signInWithPassword")) {
                    verificar(consulta.equals("key=teste"));
                    JsonObject credenciais = JsonParser.parseString(
                            new String(req.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                    verificar(credenciais.get("returnSecureToken").getAsBoolean());
                    resposta.addProperty("idToken", "token" + logins.incrementAndGet());
                } else {
                    verificar(caminho.startsWith(base));
                    verificar(req.getRequestHeaders().getFirst("Authorization").equals("Bearer token" + logins.get()));
                    String dest = caminho.substring(base.length());
                    if (expirar.getAndSet(false)) {
                        status = 401;
                    } else if (dest.equals("candidatos")) {
                        String numero = consulta.contains("pageToken=") ? "45" : "91001";
                        JsonObject candidato = new JsonObject();
                        candidato.addProperty("name", base + "candidatos/" + numero);
                        candidato.add("fields", JsonParser.parseString("{\"numero\":{\"stringValue\":\"" + numero
                                + "\"},\"nome\":{\"stringValue\":\"Candidato " + numero
                                + "\"},\"partido\":{\"stringValue\":\"ABC\"},\"cargo\":{\"stringValue\":\""
                                + (numero.equals("45") ? "PREFEITO" : "VEREADOR") + "\"}}"));
                        JsonArray itens = new JsonArray();
                        itens.add(candidato);
                        resposta.add("documents", itens);
                        if (numero.equals("91001")) resposta.addProperty("nextPageToken", "2+/");
                        else verificar(consulta.contains("pageToken=2%2B%2F"));
                    } else if (dest.equals("votos") && req.getRequestMethod().equals("POST")) {
                        String id = consulta.substring("documentId=".length());
                        java.util.UUID.fromString(id);
                        resposta = JsonParser.parseString(new String(req.getRequestBody().readAllBytes(),
                                StandardCharsets.UTF_8)).getAsJsonObject();
                        verificar(resposta.getAsJsonObject("fields").getAsJsonObject("dataHora").has("timestampValue"));
                        if (urnaRemota.putIfAbsent(id, resposta) != null) status = 409;
                        else if (falhar.getAndSet(false)) status = 503;
                    } else if (dest.equals("votos")) {
                        JsonArray itens = new JsonArray();
                        urnaRemota.values().forEach(itens::add);
                        resposta.add("documents", itens);
                    } else {
                        resposta = urnaRemota.get(dest.substring("votos/".length()));
                    }
                }
                byte[] bytes = resposta.toString().getBytes(StandardCharsets.UTF_8);
                req.sendResponseHeaders(status, bytes.length);
                try (var saida = req.getResponseBody()) { saida.write(bytes); }
            } catch (Throwable e) {
                e.printStackTrace();
                req.close();
            }
        });
        servidor.start();
        try {
            String local = "http://127.0.0.1:" + servidor.getAddress().getPort();
            var banco = new BancoFirebase("demo-urna", "teste", "teste@example.com", "teste", local, local);
            Votacao urna = UrnaEleitoral.iniciarVotacao(banco);
            verificar(urna.getCandidatos().size() == 2 && urna.buscarCandidato(45) == null);
            verificar(urna.getCargoAtual() == Cargo.VEREADOR);
            verificar(urna.getVotosBrancos(Cargo.PREFEITO) == 0 && urna.getVotosNulos(Cargo.VEREADOR) == 0);
            urna.registrarVoto(new VotoCandidato(91001));
            verificar(urna.getCargoAtual() == Cargo.PREFEITO && urnaRemota.isEmpty());
            verificar(urna.buscarCandidato(45) != null && urna.buscarCandidato(91001) == null);
            expirar.set(true);
            urna.registrarVoto(new VotoBranco());
            verificar(logins.get() == 2 && urna.getCargoAtual() == Cargo.VEREADOR);
            verificar(urnaRemota.size() == 1 && urna.getVotosBrancos(Cargo.PREFEITO) == 1);
            urna.registrarVoto(new VotoNulo());
            var prefeito = new VotoCandidato(45);
            falhar.set(true);
            try {
                urna.registrarVoto(prefeito);
                throw new AssertionError("O erro deveria chegar a tela");
            } catch (IllegalStateException erro) {
                verificar(erro.getMessage().contains("503"));
            }
            verificar(urna.getCargoAtual() == Cargo.PREFEITO && urnaRemota.size() == 2);
            urna.registrarVoto(prefeito);
            verificar(urna.getVotosNulos(Cargo.VEREADOR) == 1 && urnaRemota.size() == 2);
            Votacao reaberta = UrnaEleitoral.iniciarVotacao(banco);
            verificar(reaberta.getCargoAtual() == Cargo.VEREADOR);
            verificar(reaberta.buscarCandidato(91001).getVotos() == 1);
            verificar(reaberta.getVotosBrancos(Cargo.PREFEITO) == 1 && reaberta.getVotosNulos(Cargo.VEREADOR) == 1);
            reaberta.registrarVoto(new VotoBranco());
            reaberta.registrarVoto(new VotoNulo());
            urna.atualizarTotais();
            String relatorio = new Apuracao().gerarResultado(urna);
            verificar(relatorio.contains("Vereador\n91001") && relatorio.contains("Prefeito\n45"));
            verificar(relatorio.split("Total de votos: 3", -1).length == 3);
            System.out.println("OK: autenticacao, paginacao, dois cargos, tres tipos, gravacao conjunta, 401, 503, retry sem duplicacao, reabertura e apuracao.");
        } finally {
            servidor.stop(0);
        }
    }
}

