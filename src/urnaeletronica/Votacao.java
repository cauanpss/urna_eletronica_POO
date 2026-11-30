package urnaeletronica;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;

public class Votacao {
    private final BancoFirebase banco;
    private ArrayList<Candidato> candidatos = new ArrayList<>();
    private final Map<Cargo, Map<Escolha, Integer>> totais = new EnumMap<>(Cargo.class);
    private Escolha escolhaVereador;

    Votacao(BancoFirebase banco) {
        this.banco = banco;
        for (Cargo cargo : Cargo.values()) {
            totais.put(cargo, Map.of());
        }
    }

    void carregar() {
        candidatos = banco.listarCandidatos();
        atualizarTotais();
    }

    public Cargo getCargoAtual() {
        return escolhaVereador == null ? Cargo.VEREADOR : Cargo.PREFEITO;
    }

    public Candidato buscarCandidato(int numero) {
        Cargo cargo = getCargoAtual();
        for (Candidato candidato : candidatos) {
            if (candidato.getCargo() == cargo && candidato.getNumero() == numero) {
                return candidato;
            }
        }
        return null;
    }

    void registrarVotoCandidato(int numero, UUID id) {
        if (buscarCandidato(numero) == null) {
            throw new IllegalArgumentException("Candidato inexistente para o cargo atual.");
        }
        registrarEscolha(id, new Escolha(Escolha.Tipo.NOMINAL, numero));
    }

    void registrarVotoBranco(UUID id) {
        registrarEscolha(id, new Escolha(Escolha.Tipo.BRANCO, null));
    }

    void registrarVotoNulo(UUID id) {
        registrarEscolha(id, new Escolha(Escolha.Tipo.NULO, null));
    }

    private void registrarEscolha(UUID id, Escolha escolha) {
        if (escolhaVereador == null) {
            escolhaVereador = escolha;
            return;
        }
        banco.gravar(id, escolhaVereador, escolha);
        atualizarTotais();
        escolhaVereador = null;
    }

    void atualizarTotais() {
        Map<Cargo, Map<Escolha, Integer>> contagem = banco.apurar();
        for (Cargo cargo : Cargo.values()) {
            for (Escolha escolha : contagem.get(cargo).keySet()) {
                if (escolha.tipo() == Escolha.Tipo.NOMINAL && candidatos.stream().noneMatch(
                        candidato -> candidato.getCargo() == cargo
                                && candidato.getNumero() == escolha.numero())) {
                    throw new IllegalStateException("H\u00e1 votos para um candidato ausente no cadastro.");
                }
            }
        }
        for (Candidato candidato : candidatos) {
            Escolha escolha = new Escolha(Escolha.Tipo.NOMINAL, candidato.getNumero());
            candidato.setVotos(contagem.get(candidato.getCargo()).getOrDefault(escolha, 0));
        }
        totais.putAll(contagem);
    }

    public void registrarVoto(Voto voto) {
        voto.registrar(this);
    }

    public ArrayList<Candidato> getCandidatos() {
        return candidatos;
    }

    public int getVotosBrancos(Cargo cargo) {
        return totais.get(cargo).getOrDefault(new Escolha(Escolha.Tipo.BRANCO, null), 0);
    }

    public int getVotosNulos(Cargo cargo) {
        return totais.get(cargo).getOrDefault(new Escolha(Escolha.Tipo.NULO, null), 0);
    }
}
