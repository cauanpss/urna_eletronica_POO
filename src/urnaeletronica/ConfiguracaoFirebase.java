package urnaeletronica;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

final class ConfiguracaoFirebase {
    private ConfiguracaoFirebase() {
    }

    static BancoFirebase conectar() {
        Map<String, String> arquivo = new HashMap<>();
        Path caminho = Path.of(".env");
        if (Files.isRegularFile(caminho)) {
            try {
                for (String linha : Files.readAllLines(caminho)) {
                    if (linha.startsWith("\uFEFF")) {
                        linha = linha.substring(1);
                    }
                    if (linha.isBlank() || linha.stripLeading().startsWith("#")) {
                        continue;
                    }
                    String[] partes = linha.split("=", 2);
                    if (partes.length != 2 || partes[0].isBlank()) {
                        throw new IllegalStateException("Use CHAVE=valor no arquivo .env.");
                    }
                    arquivo.put(partes[0].strip(), partes[1]);
                }
            } catch (IOException e) {
                throw new IllegalStateException("Falha ao ler o arquivo .env.", e);
            }
        }
        return new BancoFirebase(valor(arquivo, "FIREBASE_PROJECT_ID"),
                valor(arquivo, "FIREBASE_API_KEY"), valor(arquivo, "FIREBASE_EMAIL"),
                valor(arquivo, "FIREBASE_PASSWORD"));
    }

    private static String valor(Map<String, String> arquivo, String chave) {
        String valor = System.getenv(chave);
        if (valor == null) {
            valor = arquivo.get(chave);
        }
        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException("Configure " + chave + " no .env ou no ambiente.");
        }
        return valor;
    }
}
