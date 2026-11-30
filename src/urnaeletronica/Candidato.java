package urnaeletronica;

public class Candidato {

    private int numero;
    private String nome;
    private String partido;
    private String foto;
    private byte[] fotoJpeg;
    private int votos;
    private final Cargo cargo;

    public Candidato(int numero, String nome, String partido) {
        this(numero, nome, partido, Cargo.PREFEITO);
    }

    public Candidato(int numero, String nome, String partido, Cargo cargo) {
        this.numero = numero;
        this.nome = nome;
        this.partido = partido;
        this.cargo = cargo;
        this.votos = 0;
    }

    public Cargo getCargo() {
        return cargo;
    }

    // Incrementa a quantidade de votos
    public void registrarVoto() {
        votos++;
    }

    public int getNumero() {
        return numero;
    }

    public String getNome() {
        return nome;
    }

    public String getPartido() {
        return partido;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }

    byte[] getFotoJpeg() {
        return fotoJpeg;
    }

    void setFotoJpeg(byte[] fotoJpeg) {
        this.fotoJpeg = fotoJpeg;
    }

    public int getVotos() {
        return votos;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public void setPartido(String partido) {
        this.partido = partido;
    }

    public void setVotos(int votos) {
        this.votos = votos;
    }
}
