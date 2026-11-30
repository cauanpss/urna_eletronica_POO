package urnaeletronica;

record Escolha(Tipo tipo, Integer numero) {
    enum Tipo {
        NOMINAL, BRANCO, NULO
    }
}
