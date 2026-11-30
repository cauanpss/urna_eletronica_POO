# Simulador de urna eletrônica

Protótipo em Java Swing com votação sequencial para **Vereador** (cinco dígitos, proporcional) e **Prefeito** (dois dígitos, majoritário). O Cloud Firestore guarda uma cédula com as duas escolhas após a confirmação do segundo cargo. A apuração consulta o banco e separa os resultados por cargo.

## Configuração

1. No [Firebase Console](https://console.firebase.google.com/), crie ou selecione o projeto, crie o **Cloud Firestore** com o banco padrão `(default)` e habilite **E-mail/senha** em **Authentication**. Crie um usuário de teste em **Authentication → Usuários**.
2. Em **Firestore → Regras**, publique o conteúdo de [firestore.rules](firestore.rules) no projeto de testes da urna. O usuário autenticado pode ler candidatos e votos e criar cédulas válidas. O cadastro de candidatos é feito pelo responsável no console.
3. Em **Firestore → Dados**, crie a coleção `candidatos` e adicione os documentos abaixo. Todos os campos da tabela são do tipo **string**.

   | ID do documento | numero | nome | partido | cargo |
   |---|---|---|---|---|
   | `91001` | `91001` | Ana Lima | DEMO A | `VEREADOR` |
   | `92002` | `92002` | Bruno Reis | DEMO B | `VEREADOR` |
   | `12` | `12` | Joao Silva | ABC | `PREFEITO` |
   | `45` | `45` | Maria Souza | XYZ | `PREFEITO` |
   | `77` | `77` | Carlos Santos | DEF | `PREFEITO` |

   Os cinco candidatos de exemplo têm retratos fictícios gerados no Codex, em `src/fotos/`. Ao completar a digitação, a urna procura `/fotos/<numero>.jpg` quando o documento não informa `foto`. Para usar outra foto, preencha o campo string `foto` com um caminho como `/fotos/ana.png` e inclua o arquivo em `src/fotos/`. A coleção `votos` surge na primeira confirmação completa.
4. Na pasta que contém `build.xml`, copie [.env.example](.env.example) para `.env` e preencha o ID do projeto, a chave de API Web, o e-mail e a senha da conta de teste. O ID e a chave ficam nas configurações gerais do projeto Firebase. O programa também aceita as mesmas chaves como variáveis de ambiente, com prioridade sobre o arquivo.
5. Abra esta pasta no NetBeans como projeto **Java with Ant**. Use um JDK compatível com o alvo Java 26 configurado e execute **Run Project**. O Gson já está no classpath do projeto.

## Publicar o cadastro com fotos no Firestore

Com uma conta Google autorizada a gravar no Firestore, execute na raiz do projeto pelo Google Cloud Shell ou por um terminal com Python 3 e `gcloud` autenticado:

```sh
python3 scripts/publicar_candidatos.py ID_DO_PROJETO
```

O script publica os cinco candidatos em uma única operação e conserva os campos adicionais dos documentos existentes. Se houver diferença nos dados de identificação, a publicação para antes da gravação. Cada retrato vai no campo binário `fotoJpeg` do próprio candidato. A urna atualizada dá prioridade à foto do Firestore e usa a imagem local quando necessário. Em outro PC, use a versão atualizada da urna e configure o `.env` para o mesmo projeto.

## Conferência rápida

Em um banco de teste vazio, vote em `91001` para Vereador e em **BRANCO** para Prefeito. Verifique que existe uma cédula na coleção `votos` após a segunda confirmação. Confira a apuração, feche a urna, abra novamente e compare os totais. Repita com um número inexistente para testar o voto nulo.

Se cadastrar os candidatos a Prefeito `12` e `45`, pode simular uma disputa confirmando três cédulas completas, com duas escolhas para `45` e uma para `12`. Com esses três votos nominais, a apuração mostra `45` como o mais votado. Brancos e nulos aparecem em contadores próprios e ficam fora da comparação. Empates aparecem no relatório.

O visor indica **1 de 2 · Vereador (proporcional)** e **2 de 2 · Prefeito (majoritário)**. Os espaços do número mostram quantos dígitos faltam. Ao completar a digitação, o visor mostra o candidato, o partido e o retrato ou orienta sobre o voto nulo. A apuração abre o relatório com rolagem.

Para repetir o teste de integração com um servidor HTTP local, rode no PowerShell, na pasta com `build.xml`:

```powershell
New-Item -ItemType Directory -Force build/test-classes | Out-Null
$fontes = (Get-ChildItem src/urnaeletronica/*.java).FullName
javac --release 26 -encoding UTF-8 -cp lib/gson-2.11.0.jar -d build/test-classes $fontes test/urnaeletronica/TesteFirestore.java
java -cp "build/test-classes;lib/gson-2.11.0.jar" urnaeletronica.TesteFirestore
```

O [guia de estudo em PDF](output/pdf/Guia%20de%20estudo%20-%20Urna%20eletronica.pdf) explica as classes, as regras, os três tipos de voto e o roteiro de apresentação.

