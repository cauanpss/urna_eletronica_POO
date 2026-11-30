package urnaeletronica;

import java.util.ArrayList;
import java.util.List;

public class Apuracao {
    public String gerarResultado(Votacao votacao) {
        StringBuilder resultado = new StringBuilder("===== RESULTADO =====\n\n");
        for (Cargo cargo : Cargo.values()) {
            resultado.append(cargo.getNome()).append('\n');
            int brancos = votacao.getVotosBrancos(cargo);
            int nulos = votacao.getVotosNulos(cargo);
            int total = brancos + nulos;
            for (Candidato candidato : votacao.getCandidatos()) {
                if (candidato.getCargo() == cargo) {
                    resultado.append(candidato.getNumero()).append(" - ")
                            .append(candidato.getNome()).append(" - ")
                            .append(candidato.getPartido()).append(" - ")
                            .append(candidato.getVotos()).append(" votos\n");
                    total += candidato.getVotos();
                }
            }
            resultado.append("Votos brancos: ").append(brancos).append('\n')
                    .append("Votos nulos: ").append(nulos).append('\n')
                    .append("Total de votos: ").append(total).append('\n');
            if (cargo == Cargo.PREFEITO) {
                resultado.append(resultadoMajoritario(votacao.getCandidatos())).append('\n');
            }
            resultado.append('\n');
        }
        return resultado.toString();
    }

    private String resultadoMajoritario(List<Candidato> candidatos) {
        int maiorTotal = 0;
        List<String> maisVotados = new ArrayList<>();
        for (Candidato candidato : candidatos) {
            if (candidato.getCargo() != Cargo.PREFEITO || candidato.getVotos() == 0) {
                continue;
            }
            if (candidato.getVotos() > maiorTotal) {
                maiorTotal = candidato.getVotos();
                maisVotados.clear();
            }
            if (candidato.getVotos() == maiorTotal) {
                maisVotados.add(candidato.getNome());
            }
        }
        if (maisVotados.isEmpty()) {
            return "Resultado majoritário: sem votos válidos.";
        }
        String nomes = String.join(", ", maisVotados);
        if (maisVotados.size() > 1) {
            return "Resultado majoritário: empate entre " + nomes + " (" + maiorTotal + " cada).";
        }
        return "Mais votado para Prefeito: " + nomes + " (" + maiorTotal + ").";
    }
}
