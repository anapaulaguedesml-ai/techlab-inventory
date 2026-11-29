# TechLab Inventory & Service Desk

Sistema de **gestão de ativos de TI** (servidores, estações de trabalho e equipamentos de rede) e de **chamados de suporte técnico**, desenvolvido no projeto semestral da disciplina **Programação Orientada a Objetos e Persistência**.

O projeto aplica de forma incremental os pilares da POO (encapsulamento, herança, polimorfismo e abstração), contratos via interfaces, tratamento de exceções personalizadas, coleções genéricas com DTOs e persistência em arquivo `.csv` e em banco de dados relacional **SQLite**, usando o padrão **Repository/DAO**.

---

## 🛠️ Tecnologias

| Item | Utilizado |
|---|---|
| Linguagem | Java 21 (compatível com Java 17+) |
| Banco de dados | SQLite, via driver JDBC `sqlite-jdbc` (`lib/sqlite-jdbc.jar`) |
| Persistência em arquivo | CSV (separador `;`, UTF-8) |
| Interface | Linha de comando (menu interativo com `Scanner`) |
| Versionamento | Git e GitHub |
| Bibliotecas externas | Nenhuma além do driver JDBC (toda a lógica de validação é manual) |

---

## ▶️ Como executar

**Pré-requisito:** JDK 17 ou superior instalado (`java -version` e `javac -version` no terminal).

### Windows

```bat
.\executar.bat
```

### Linux / macOS

```bash
chmod +x executar.sh
./executar.sh
```

O script:
1. baixa o driver do SQLite para `lib/` (somente se ainda não existir);
2. compila o código-fonte para a pasta `out/`;
3. inicia o menu do sistema.

### Execução manual (sem script)

```bash
javac -encoding UTF-8 -d out -sourcepath src src/techlab/Main.java
java -cp "out;lib/sqlite-jdbc.jar" techlab.Main     # Windows
java -cp "out:lib/sqlite-jdbc.jar" techlab.Main     # Linux/macOS
```

Na primeira execução o sistema cria o banco `dados/techlab.db` e cadastra alguns ativos e um chamado de exemplo.

> **Resiliência:** se o driver do SQLite não estiver disponível, a conexão lança `FalhaConexaoBDException`, que é tratada: o sistema avisa o usuário e continua funcionando com persistência em arquivos `dados/ativos.csv` e `dados/chamados.csv`.

---

## 📋 Funcionalidades

| Menu | Funcionalidade |
|---|---|
| 1 | Listar ativos (tabela via DTO, com custo mensal e garantia) |
| 2 | Cadastrar ativo (Servidor, Estação de Trabalho ou Dispositivo de Rede) |
| 3 | Buscar ativo por ID ou código de patrimônio |
| 4 | Filtrar ativos por status, tipo ou trecho do modelo |
| 5 | Ordenar ativos por modelo, custo ou data de aquisição |
| 6 | Atualizar status do ativo |
| 7 | Remover ativo (bloqueado se houver chamados vinculados) |
| 8 | Abrir chamado de suporte vinculado a um ativo |
| 9 | Listar chamados (abertos primeiro, por prioridade) |
| 10 | Fechar chamado |
| 11 | Remover chamado |
| 12 | Relatório de custos (agrupamentos com `Map`) |
| 13 | Exportar backup completo em `.csv` |

### Regras de negócio

- Status de ativo aceitos: **Ativo**, **Em Manutenção** ou **Descartado**.
- Um ativo **Descartado** não pode mais mudar de status (fim do ciclo de vida).
- Não é permitido cadastrar dois ativos com o mesmo **código de patrimônio** (`equals`/`hashCode`).
- A data de aquisição não pode estar no futuro.
- Chamado de prioridade **Alta** coloca o ativo automaticamente **Em Manutenção**.
- Não é possível abrir chamado para ativo descartado.
- Custo de manutenção mensal (polimorfismo):
  - Servidor: R$ 500,00 + R$ 10,50 por GB de RAM
  - Estação de Trabalho: R$ 120,00 fixo
  - Dispositivo de Rede: R$ 50,00 por porta

---

## 🏗️ Arquitetura

Aplicação dividida em camadas. Cada camada conhece apenas a de baixo, e os serviços dependem da **interface** `IPersistencia<T>`, não de uma implementação concreta. Por isso a troca entre CSV e SQLite não altera nenhuma regra de negócio.

```mermaid
flowchart TD
    UI["Apresentação<br/>Main (menu CLI)"] --> SVC["Serviço<br/>AtivoService · ChamadoService"]
    SVC --> DTO["DTOs<br/>AtivoDTO · ChamadoDTO"]
    SVC --> IP{{"IPersistencia&lt;T&gt;"}}
    IP --> CSV["Arquivo CSV<br/>AtivoArquivoRepository<br/>ChamadoArquivoRepository"]
    IP --> BD["Banco SQLite<br/>AtivoRepository<br/>ChamadoRepository"]
    BD --> CX{{"IConexaoBD"}}
    CX --> SQL["ConexaoSQLite"]
    SVC --> MOD["Modelo de domínio<br/>AtivoTI · subclasses · ChamadoSuporte"]
```

### Modelo de domínio

```mermaid
classDiagram
    class AtivoTI {
        <<abstract>>
        -int id
        -String codigoPatrimonio
        -String modelo
        -LocalDate dataAquisicao
        -String status
        +calcularCustoManutencaoMensal()* double
        +getTipo()* String
        +possuiGarantia() boolean
        +equals(Object) boolean
        +hashCode() int
    }
    class Servidor {
        -String processador
        -int quantidadeRAM
        -String sistemaOperacional
    }
    class EstacaoTrabalho {
        -String usuarioAlocado
        -String departamento
    }
    class DispositivoRede {
        -String tipoDispositivo
        -int quantidadePortas
        +testarPortas()
    }
    class INotificavel {
        <<interface>>
        +enviarNotificacao(String)
    }
    class ChamadoSuporte {
        -int id
        -String titulo
        -String descricao
        -String prioridade
        -LocalDate dataAbertura
        -String status
        -AtivoTI ativoRelacionado
        +aplicarRegrasDeAbertura()
        +fechar()
    }
    AtivoTI <|-- Servidor
    AtivoTI <|-- EstacaoTrabalho
    AtivoTI <|-- DispositivoRede
    INotificavel <|.. ChamadoSuporte
    ChamadoSuporte --> AtivoTI : ativoRelacionado
```

### Estrutura de pastas

```
techlab-inventory/
├── README.md
├── executar.bat / executar.sh      # compilar e executar
├── lib/
│   └── sqlite-jdbc.jar             # driver JDBC do SQLite
└── src/techlab/
    ├── Main.java                   # camada de apresentação (menu)
    ├── model/                      # entidades de domínio
    │   ├── AtivoTI.java            # classe abstrata base
    │   ├── Servidor.java
    │   ├── EstacaoTrabalho.java
    │   ├── DispositivoRede.java
    │   └── ChamadoSuporte.java
    ├── interfaces/                 # contratos
    │   ├── IConexaoBD.java
    │   ├── INotificavel.java
    │   └── IPersistencia.java
    ├── exception/                  # exceções personalizadas
    │   ├── EquipamentoNaoEncontradoException.java   (checked)
    │   ├── ChamadoNaoEncontradoException.java       (checked)
    │   ├── PersistenciaException.java               (checked)
    │   ├── FalhaConexaoBDException.java             (checked)
    │   └── StatusAtivoInvalidoException.java        (unchecked)
    ├── dto/                        # objetos de transferência para exibição
    │   ├── AtivoDTO.java
    │   └── ChamadoDTO.java
    ├── service/                    # regras de negócio, filtros e ordenação
    │   ├── AtivoService.java
    │   └── ChamadoService.java
    └── persistence/
        ├── AtivoFactory.java       # recria a subclasse correta a partir dos dados
        ├── arquivo/                # persistência em .csv
        │   ├── AtivoArquivoRepository.java
        │   └── ChamadoArquivoRepository.java
        └── banco/                  # persistência em SQLite
            ├── ConexaoSQLite.java
            ├── AtivoRepository.java
            └── ChamadoRepository.java
```

### Banco de dados

```mermaid
erDiagram
    ATIVOS ||--o{ CHAMADOS : "possui"
    ATIVOS {
        INTEGER id PK
        TEXT tipo
        TEXT codigo_patrimonio UK
        TEXT modelo
        TEXT data_aquisicao
        TEXT status
        TEXT processador
        INTEGER quantidade_ram
        TEXT sistema_operacional
        TEXT usuario_alocado
        TEXT departamento
        TEXT tipo_dispositivo
        INTEGER quantidade_portas
    }
    CHAMADOS {
        INTEGER id PK
        TEXT titulo
        TEXT descricao
        TEXT prioridade
        TEXT data_abertura
        TEXT status
        INTEGER ativo_id FK
    }
```

A herança é mapeada como **tabela única** (*single table inheritance*): a coluna `tipo` indica a subclasse e as colunas específicas ficam nulas quando não se aplicam. As tabelas são criadas automaticamente na primeira conexão.

---

## ✅ Requisitos atendidos

| Requisito | Onde |
|---|---|
| Classe abstrata `AtivoTI` com atributos privados, getters/setters e validação | `model/AtivoTI.java` |
| Herança: `Servidor`, `EstacaoTrabalho`, `DispositivoRede` com atributos próprios | `model/` |
| Entidade `ChamadoSuporte` associada a um ativo | `model/ChamadoSuporte.java` |
| Sobrecarga de construtores, `equals`, `hashCode`, `toString` | `AtivoTI`, `ChamadoSuporte` |
| Polimorfismo (`calcularCustoManutencaoMensal`, listas de `AtivoTI`) | modelo e `AtivoService` |
| Interfaces `IConexaoBD`, `INotificavel`, `IPersistencia` | `interfaces/` |
| Exceções personalizadas (`EquipamentoNaoEncontradoException`, `FalhaConexaoBDException`...) | `exception/` |
| `try/catch/finally`, entrada resiliente no menu | `Main.java` |
| Coleções genéricas (`List`, `Map`, `Optional`), filtros, buscas e ordenação (`Comparator`) | `service/` |
| DTOs | `dto/` |
| Persistência em arquivo `.csv` | `persistence/arquivo/` |
| Banco relacional SQLite | `persistence/banco/ConexaoSQLite.java` |
| Repository com CRUD completo: `AtivoRepository` e `ChamadoRepository` | `persistence/banco/` |
| Proteção contra SQL Injection (`PreparedStatement` com parâmetros `?`) | `persistence/banco/` |

---

## 🏷️ Versões

- **v1.0-final**: entrega final consolidada do semestre.
