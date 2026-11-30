package urnaeletronica;

import java.util.UUID;

public abstract class Voto implements Registravel {

    protected final UUID id = UUID.randomUUID();

    // Método que será implementado pelas subclasses
    @Override
    public abstract void registrar(Votacao votacao);

}
