package urnaeletronica;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ExecutionException;

public class TelaUrna extends JFrame {

    private Votacao votacao;
    private Apuracao apuracao;

    private String numeroDigitado;
    private boolean operacaoEmAndamento;
    private Voto votoPendente;

    private JLabel lblCargo;
    private JLabel lblNumero;
    private JLabel lblNome;
    private JLabel lblPartido;
    private JLabel lblFoto;

    public TelaUrna(Votacao votacao) {

        this.votacao = votacao;
        this.apuracao = new Apuracao();
        this.numeroDigitado = "";

        setTitle("Urna Eleitoral");
        setSize(500, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Painel de exibição
        JPanel painelDisplay = new JPanel();
        painelDisplay.setLayout(new GridLayout(5, 1, 5, 5));
        painelDisplay.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel lblTitulo = new JLabel(
                "URNA ELETRÔNICA", SwingConstants.CENTER);

        lblTitulo.setFont(new Font("Arial", Font.BOLD, 24));

        lblNumero = new JLabel("Número: ", SwingConstants.CENTER);
        lblNumero.setFont(new Font("Arial", Font.BOLD, 22));

        lblNome = new JLabel("Candidato: ", SwingConstants.CENTER);
        lblPartido = new JLabel("Partido: ", SwingConstants.CENTER);
        lblFoto = new JLabel();
        lblFoto.setHorizontalAlignment(SwingConstants.CENTER);
        lblFoto.setPreferredSize(new Dimension(96, 96));

        painelDisplay.add(lblTitulo);
        lblCargo = new JLabel(textoCargo(), SwingConstants.CENTER);
        painelDisplay.add(lblCargo);
        painelDisplay.add(lblNumero);
        painelDisplay.add(lblNome);
        painelDisplay.add(lblPartido);

        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.add(painelDisplay, BorderLayout.CENTER);
        cabecalho.add(lblFoto, BorderLayout.EAST);
        add(cabecalho, BorderLayout.NORTH);

        // Painel do teclado numérico
        JPanel painelTeclado = new JPanel();
        painelTeclado.setLayout(new GridLayout(4, 3, 10, 10));
        painelTeclado.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // Cria os botões de 1 até 9
        for (int i = 1; i <= 9; i++) {

            JButton botao = new JButton(String.valueOf(i));
            botao.setFont(new Font("Arial", Font.BOLD, 20));

            botao.addActionListener(e ->
                    digitarNumero(botao.getText()));

            painelTeclado.add(botao);
        }

        // Espaço vazio
        painelTeclado.add(new JLabel(""));

        // Botão 0
        JButton btn0 = new JButton("0");
        btn0.setFont(new Font("Arial", Font.BOLD, 20));

        btn0.addActionListener(e -> digitarNumero("0"));

        painelTeclado.add(btn0);

        // Espaço vazio
        painelTeclado.add(new JLabel(""));

        add(painelTeclado, BorderLayout.CENTER);

        // Painel dos botões de ação
        JPanel painelAcoes = new JPanel();
        painelAcoes.setLayout(new GridLayout(1, 4, 5, 5));

        JButton btnCorrige = new JButton("CORRIGE");
        btnCorrige.setBackground(Color.ORANGE);

        btnCorrige.addActionListener(e -> corrigir());

        JButton btnBranco = new JButton("BRANCO");
        btnBranco.setBackground(Color.WHITE);

        btnBranco.addActionListener(e -> votarBranco());

        JButton btnConfirma = new JButton("CONFIRMA");
        btnConfirma.setBackground(Color.GREEN);

        btnConfirma.addActionListener(e -> confirmarVoto());

        JButton btnApuracao = new JButton("APURAÇÃO");

        btnApuracao.addActionListener(e -> mostrarApuracao());

        painelAcoes.add(btnBranco);
        painelAcoes.add(btnCorrige);
        painelAcoes.add(btnConfirma);
        painelAcoes.add(btnApuracao);

        add(painelAcoes, BorderLayout.SOUTH);

        setVisible(true);
    }

    // Digita o número do candidato
    private void digitarNumero(String numero) {

        if (!operacaoEmAndamento && votoPendente == null && numeroDigitado.length() < votacao.getCargoAtual().getDigitos()) {

            numeroDigitado += numero;

            lblNumero.setText("Número: " + numeroDigitado);

            verificarCandidato();
        }
    }

    // Verifica se o candidato existe
    private void verificarCandidato() {
        lblFoto.setIcon(null);

        if (numeroDigitado.length() == votacao.getCargoAtual().getDigitos()) {

            int numero = Integer.parseInt(numeroDigitado);

            Candidato candidato = votacao.buscarCandidato(numero);

            if (candidato != null) {

                lblNome.setText(
                        "Candidato: " + candidato.getNome());

                lblPartido.setText(
                        "Partido: " + candidato.getPartido());
                mostrarFoto(candidato);

            } else {

                lblNome.setText("Candidato inexistente");
                lblPartido.setText("");
            }

        } else {

            lblNome.setText("Candidato: ");
            lblPartido.setText("Partido: ");
        }
    }

    private void mostrarFoto(Candidato candidato) {
        String caminho = candidato.getFoto();
        if (caminho == null || !caminho.matches("/fotos/[a-zA-Z0-9_.-]+")) {
            return;
        }
        java.net.URL imagem = getClass().getResource(caminho);
        if (imagem != null) {
            Image foto = new ImageIcon(imagem).getImage();
            lblFoto.setIcon(new ImageIcon(foto.getScaledInstance(88, 88, Image.SCALE_SMOOTH)));
        }
    }

    // Limpa os campos para digitar novamente
    private void corrigir() {
        if (operacaoEmAndamento || votoPendente != null) {
            return;
        }

        numeroDigitado = "";
        lblFoto.setIcon(null);

        lblNumero.setText("Número: ");
        lblNome.setText("Candidato: ");
        lblPartido.setText("Partido: ");
    }

    // Confirma o voto
    private void confirmarVoto() {
        if (operacaoEmAndamento) {
            return;
        }
        if (votoPendente != null) {
            gravarVoto(votoPendente);
            return;
        }

        if (numeroDigitado.length() != votacao.getCargoAtual().getDigitos()) {

            JOptionPane.showMessageDialog(
                    this, "Digite o número completo do candidato!");

            return;
        }

        int numero = Integer.parseInt(numeroDigitado);

        Candidato candidato = votacao.buscarCandidato(numero);

        if (candidato != null) {

            int resposta = JOptionPane.showConfirmDialog(
                    this,
                    "Confirmar voto em " + candidato.getNome() + "?",
                    "Confirmação",
                    JOptionPane.YES_NO_OPTION);

            if (resposta == JOptionPane.YES_OPTION) {

                // Cria um objeto de voto para o candidato
                Voto voto = new VotoCandidato(numero);

                gravarVoto(voto);
            }

        } else {

            int resposta = JOptionPane.showConfirmDialog(
                    this,
                    "Número inexistente.\nDeseja confirmar o voto NULO?",
                    "Voto Nulo",
                    JOptionPane.YES_NO_OPTION);

            if (resposta == JOptionPane.YES_OPTION) {

                // Cria um objeto de voto nulo
                Voto voto = new VotoNulo();

                gravarVoto(voto);
            }
        }
    }

    // Registra voto em branco
    private void votarBranco() {
        if (operacaoEmAndamento || votoPendente != null) {
            return;
        }

        int resposta = JOptionPane.showConfirmDialog(
                this,
                "Confirmar voto em BRANCO?",
                "Voto Branco",
                JOptionPane.YES_NO_OPTION);

        if (resposta == JOptionPane.YES_OPTION) {

            // Cria um objeto de voto branco
            Voto voto = new VotoBranco();

            gravarVoto(voto);
        }
    }

    private String textoCargo() {
        Cargo cargo = votacao.getCargoAtual();
        return cargo.getNome() + " (" + cargo.getDigitos() + " d\u00edgitos)";
    }

    private void gravarVoto(Voto voto) {
        Cargo etapa = votacao.getCargoAtual();
        votoPendente = voto;
        executarOperacao(() -> votacao.registrarVoto(voto), () -> {
            votoPendente = null;
            lblCargo.setText(textoCargo());
            corrigir();
            String mensagem = etapa == Cargo.VEREADOR
                    ? "Escolha para Vereador registrada nesta sess\u00e3o. Agora vote para Prefeito."
                    : "FIM! Os dois votos foram confirmados.";
            JOptionPane.showMessageDialog(this, mensagem);
        }, "Pressione CONFIRMA para tentar gravar a mesma c\u00e9dula novamente.");
    }

    private void mostrarApuracao() {
        if (operacaoEmAndamento) {
            return;
        }
        executarOperacao(votacao::atualizarTotais, () -> JOptionPane.showMessageDialog(
                this, apuracao.gerarResultado(votacao), "Apuração",
                JOptionPane.INFORMATION_MESSAGE), "Tente abrir a apuração novamente.");
    }

    private void executarOperacao(Runnable operacao, Runnable aoConcluir, String orientacao) {
        operacaoEmAndamento = true;
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                operacao.run();
                return null;
            }

            @Override
            protected void done() {
                operacaoEmAndamento = false;
                setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                setCursor(Cursor.getDefaultCursor());
                try {
                    get();
                    aoConcluir.run();
                } catch (ExecutionException e) {
                    mostrarErro(e.getCause().getMessage());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    mostrarErro("Operação interrompida.");
                }
            }

            private void mostrarErro(String mensagem) {
                JOptionPane.showMessageDialog(TelaUrna.this, mensagem + "\n" + orientacao,
                        "Falha de acesso ao Firebase", JOptionPane.ERROR_MESSAGE);
            }
        }.execute();
    }
}
