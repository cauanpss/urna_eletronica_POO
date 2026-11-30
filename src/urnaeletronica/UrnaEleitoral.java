package urnaeletronica;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class UrnaEleitoral {

    public static void main(String[] args) {
        try {
            BancoFirebase banco = ConfiguracaoFirebase.conectar();
            Votacao votacao = iniciarVotacao(banco);
            SwingUtilities.invokeLater(() -> new TelaUrna(votacao));
        } catch (RuntimeException e) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null, e.getMessage(), "Falha ao iniciar a urna", JOptionPane.ERROR_MESSAGE));
        }
    }

    static Votacao iniciarVotacao(BancoFirebase banco) {
        Votacao votacao = new Votacao(banco);

        votacao.carregar();
        return votacao;
    }

}
