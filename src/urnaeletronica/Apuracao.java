package urnaeletronica;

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
                    .append("Total de votos: ").append(total).append("\n\n");
        }
        return resultado.toString();
    }
}
