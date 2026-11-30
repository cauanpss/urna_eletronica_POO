package urnaeletronica;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.ExecutionException;

public class TelaUrna extends JFrame {
    private static final Color COR_VISOR = new Color(237, 245, 243);
    private static final Color COR_DESTAQUE = new Color(0, 94, 86);
    private static final int TAMANHO_FOTO = 124;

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
    private JLabel lblOrientacao;

    public TelaUrna(Votacao votacao) {

        this.votacao = votacao;
        this.apuracao = new Apuracao();
        this.numeroDigitado = "";

        setTitle("Urna Eleitoral");
        setSize(570, 650);
        setMinimumSize(new Dimension(470, 550));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Painel de exibição
        JPanel painelDisplay = new JPanel();
        painelDisplay.setLayout(new GridLayout(6, 1, 3, 3));
        painelDisplay.setOpaque(false);
        painelDisplay.setBorder(
                BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel lblTitulo = new JLabel(
                "URNA ELETRÔNICA", SwingConstants.CENTER);

        lblTitulo.setFont(new Font("Arial", Font.BOLD, 24));

        lblNumero = new JLabel();
        lblNumero.setFont(new Font(Font.MONOSPACED, Font.BOLD, 24));
        lblNome = new JLabel();
        lblNome.setFont(lblNome.getFont().deriveFont(Font.BOLD, 17f));
        lblPartido = new JLabel();
        lblOrientacao = new JLabel();
        lblFoto = new JLabel("Foto", SwingConstants.CENTER);
        lblFoto.setPreferredSize(new Dimension(TAMANHO_FOTO + 20, TAMANHO_FOTO));

        painelDisplay.add(lblTitulo);
        lblCargo = new JLabel(textoCargo());
        lblCargo.setFont(lblCargo.getFont().deriveFont(Font.BOLD, 17f));
        lblCargo.setForeground(COR_DESTAQUE);
        painelDisplay.add(lblCargo);
        painelDisplay.add(lblNumero);
        painelDisplay.add(lblNome);
        painelDisplay.add(lblPartido);
        painelDisplay.add(lblOrientacao);

        JPanel cabecalho = new JPanel(new BorderLayout());
        cabecalho.setBackground(COR_VISOR);
        cabecalho.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        cabecalho.add(painelDisplay, BorderLayout.CENTER);
        cabecalho.add(lblFoto, BorderLayout.EAST);
        add(cabecalho, BorderLayout.NORTH);
        corrigir();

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

            verificarCandidato();
        }
    }

    // Verifica se o candidato existe
    private void verificarCandidato() {
        int digitos = votacao.getCargoAtual().getDigitos();
        lblNumero.setText("Número  " + numeroDigitado + "_".repeat(digitos - numeroDigitado.length()));
        lblFoto.setIcon(null);
        lblFoto.setText("Foto");
        lblOrientacao.setForeground(COR_DESTAQUE);

        if (numeroDigitado.length() < digitos) {
            lblNome.setText("Candidato: —");
            lblPartido.setText("Partido: —");
            lblOrientacao.setText("Digite " + digitos + " dígitos ou pressione BRANCO.");
            return;
        }

        Candidato candidato = votacao.buscarCandidato(Integer.parseInt(numeroDigitado));
        if (candidato == null) {
            lblNome.setText("Candidato inexistente");
            lblPartido.setText("");
            lblOrientacao.setForeground(new Color(151, 55, 28));
            lblOrientacao.setText("CONFIRMA permite votar nulo.");
            return;
        }

        lblNome.setText("Candidato: " + candidato.getNome());
        lblPartido.setText("Partido: " + candidato.getPartido());
        mostrarFoto(candidato);
        lblOrientacao.setText("Confira os dados e pressione CONFIRMA.");
    }

    private void mostrarFoto(Candidato candidato) {
        byte[] fotoJpeg = candidato.getFotoJpeg();
        if (fotoJpeg != null && exibirFoto(new ImageIcon(fotoJpeg))) {
            return;
        }
        String caminho = candidato.getFoto();
        if (caminho == null || caminho.isBlank()) {
            caminho = "/fotos/" + candidato.getNumero() + ".jpg";
        }
        if (!caminho.matches("/fotos/[a-zA-Z0-9_.-]+")) {
            return;
        }
        java.net.URL imagem = getClass().getResource(caminho);
        if (imagem != null) {
            exibirFoto(new ImageIcon(imagem));
        }
    }

    private boolean exibirFoto(ImageIcon original) {
        int largura = original.getIconWidth();
        int altura = original.getIconHeight();
        if (largura <= 0 || altura <= 0) {
            return false;
        }
        double fator = (double) TAMANHO_FOTO / Math.max(largura, altura);
        Image reduzida = original.getImage().getScaledInstance(
                Math.max(1, (int) (largura * fator)),
                Math.max(1, (int) (altura * fator)), Image.SCALE_SMOOTH);
        lblFoto.setText("");
        lblFoto.setIcon(new ImageIcon(reduzida));
        return true;
    }

    // Limpa os campos para digitar novamente
    private void corrigir() {
        if (operacaoEmAndamento || votoPendente != null) {
            return;
        }

        numeroDigitado = "";
        verificarCandidato();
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
        return cargo == Cargo.VEREADOR
                ? "1 de 2  ·  Vereador (proporcional)"
                : "2 de 2  ·  Prefeito (majoritário)";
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
        executarOperacao(votacao::atualizarTotais, () -> {
            JTextArea relatorio = new JTextArea(apuracao.gerarResultado(votacao), 17, 41);
            relatorio.setEditable(false);
            relatorio.setLineWrap(true);
            relatorio.setWrapStyleWord(true);
            relatorio.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
            relatorio.setCaretPosition(0);
            JOptionPane.showMessageDialog(this, new JScrollPane(relatorio),
                    "Apuração por cargo", JOptionPane.INFORMATION_MESSAGE);
        }, "Tente abrir a apuração novamente.");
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
