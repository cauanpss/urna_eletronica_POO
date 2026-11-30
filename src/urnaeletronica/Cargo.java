package urnaeletronica;

public enum Cargo {
    VEREADOR("Vereador", 5, "vereador"),
    PREFEITO("Prefeito", 2, "prefeito");

    private final String nome;
    private final int digitos;
    private final String campo;

    Cargo(String nome, int digitos, String campo) {
        this.nome = nome;
        this.digitos = digitos;
        this.campo = campo;
    }

    public String getNome() {
        return nome;
    }

    public int getDigitos() {
        return digitos;
    }

    String getCampo() {
        return campo;
    }

    boolean aceita(String numero) {
        return numero.matches("[1-9][0-9]{" + (digitos - 1) + "}");
    }
}
