package controller;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

import model.Doacao;
import model.dao.DoacaoDAO;

public class CadastroDoacao {

    private static String[] CATEGORIAS = { "Masculino", "Feminino", "Infantil", "Calçados", "Diversos",
            "Não especificado" };

    private DoacaoDAO doacaoDAO;

    public CadastroDoacao() {
        doacaoDAO = new DoacaoDAO();

        /*
         * erifica se o arquivo existe
         * File arquivo = new File(doacaoDAO.getNomeArquivo());
         * if (!arquivo.exists()) {
         * System.out.println(" Sistema de registros inicializado ");
         * }
         */
    }

    public String[] getCategorias() {
        return CATEGORIAS;
    }

    public void exibirEstoqueTotal() {
        int total = calcularEstoqueAtual();

        System.out.println("\n" + "=".repeat(40));
        System.out.println("📦 QUANTIDADE EM ESTOQUE TOTAL");
        System.out.println("=".repeat(40));

        System.out.printf("TOTAL == %,d unidades%n", total);
        System.out.println("=".repeat(40));
    }

    public void listarCategorias() {
        System.out.println("\n=== CATEGORIAS DISPONÍVEIS ===");
        for (int i = 0; i < CATEGORIAS.length; i++) {
            System.out.println((i + 1) + ". " + CATEGORIAS[i]);
        }
    }

    public void listarDoacoesPorPeriodo(LocalDate inicio, LocalDate fim) {
        List<Doacao> lista = doacaoDAO.listarPorPeriodo(inicio, fim);
        imprimirDoacoes(lista);
    }

    public void listarDoacoesPorTipo(String tipo) {
        List<Doacao> lista = doacaoDAO.listarPorTipo(tipo);
        imprimirDoacoes(lista);
    }

    public boolean deletarDoacao(int id) {
        return doacaoDAO.deletar(id);
    }

    // método privado de impressão — evita duplicar formatação
    private void imprimirDoacoes(List<Doacao> lista) {
        if (lista.isEmpty()) {
            System.out.println("Nenhuma doação encontrada.");
            return;
        }

        System.out.println("--------------------------------------------------------------");
        System.out.printf("%-5s | %-12s | %-10s | %-6s | %-15s%n",
                "ID", "DATA", "TIPO", "QTD", "CATEGORIA");
        System.out.println("--------------------------------------------------------------");
        
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        for (Doacao d : lista) {
            System.out.printf("%-5d | %-12s | %-10s | %-6d | %-15s%n",
                    d.getId(),
                    d.getData().format(fmt),
                    d.getTipo(),
                    d.getQuantidade(),
                    d.getCategoria());
        }

        System.out.println("--------------------------------------------------------------");
        System.out.println("Total: " + lista.size() + " doação(ões)");
    }

    public void adicionarQuantidade(String categoria, int quantidade) {
        if (quantidade <= 0) {
            System.out.println("Quantidade deve ser maior que zero!");
            return;
        }

        Doacao novoRegistro = new Doacao("ENTRADA", categoria, quantidade, LocalDate.now());

        doacaoDAO.salvar(novoRegistro);

        System.out.println(" (Registrado como ENTRADA no sistema");
        System.out.printf("✓ Adicionadas %,d unidades de %s%n ", quantidade, categoria);

    }

    public void removerQuantidade(int quantidade) {

        if (quantidade <= 0) {
            System.out.println("Quantidade deve ser maior que zero!");
            return;
        }

        int estoqueAtual = calcularEstoqueAtual();

        if (estoqueAtual < quantidade) {
            System.out.printf("✗ Estoque insuficiente! Disponível: %,d unidade%n", estoqueAtual);
            return;

        }

        Doacao novoRegistro = new Doacao("SAIDA", quantidade, LocalDate.now());

        doacaoDAO.salvar(novoRegistro);

        System.out.printf("✓ Removidas %,d unidades %n", quantidade);
        System.out.println("  (Registrado como SAÍDA no sistema)");
    }

    // mateus
    private int calcularEstoqueAtual() {
        int valorEstoqueTotal = doacaoDAO.calcularEstoqueTotal();
        return valorEstoqueTotal;
    }

    // Terminar de fazer ainda, parte mais complexa e complicada

    public void gerarRelatorioMensal(int mes, int ano, String obs1, String obs2) {

        System.out.println("\n" + "=".repeat(50));
        System.out.printf("📊 RELATÓRIO MENSAL - %02d/%d%n", mes, ano);
        System.out.println("=".repeat(50));

        // ===== ENTRADAS (dia + categoria + quantidade) =====
        List<Object[]> entradas = doacaoDAO.relatorioEntradasPorDiaECategoria(mes, ano);

        System.out.println("\n📈 DOAÇÕES (ENTRADAS) NO MÊS:");
        System.out.println("-".repeat(40));
        System.out.printf("%-5s | %-15s | %-12s%n", "DIA", "CATEGORIA", "QUANTIDADE");
        System.out.println("-".repeat(40));

        int totalEntradas = 0;
        if (entradas.isEmpty()) {
            System.out.println("Nenhuma entrada registrada neste mês.");
        } else {
            for (Object[] linha : entradas) {
                int dia = (Integer) linha[0];
                String categoria = (String) linha[1];
                int total = (Integer) linha[2];

                System.out.printf("%02d    | %-15s | %,12d%n", dia, categoria, total);
                totalEntradas += total;
            }
        }
        System.out.println("-".repeat(40));
        System.out.printf("TOTAL DE ENTRADAS: %,d unidades%n", totalEntradas);

        // ===== OBS 1 =====
        if (!obs1.isEmpty()) {
            System.out.println("\n" + "-".repeat(35));
            System.out.println(" OBSERVAÇÕES / DESCARTES:");
            System.out.println(" " + obs1);
            System.out.println("-".repeat(35));
        }

        // ===== SAÍDAS (data + quantidade + atendimentos) =====
        List<Object[]> saidas = doacaoDAO.relatorioSaidasPorDia(mes, ano);

        System.out.println("\n📅 SAÍDAS POR DIA NO MÊS:");
        System.out.println("-".repeat(40));
        System.out.printf("%-12s | %-15s | %-12s%n", "DATA", "ITENS SAÍDOS", "ATENDIMENTOS");
        System.out.println("-".repeat(40));

        int totalSaidas = 0;
        int totalAtendimentos = 0;
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");

        if (saidas.isEmpty()) {
            System.out.println("Nenhuma saída registrada neste mês.");
        } else {
            for (Object[] linha : saidas) {
                LocalDate data = (LocalDate) linha[0];
                int itensDia = (Integer) linha[1];
                int atendimentosDia = (Integer) linha[2];

                System.out.printf("%-12s | %,15d | %,12d%n",
                        data.format(fmt), itensDia, atendimentosDia);

                totalSaidas += itensDia;
                totalAtendimentos += atendimentosDia;
            }
        }

        System.out.println("-".repeat(40));
        System.out.printf("TOTAL DE SAÍDAS: %,d unidades%n", totalSaidas);
        System.out.printf("TOTAL ATENDIMENTOS: %,d%n", totalAtendimentos);

        // ===== ESTOQUE ATUAL =====
        int estoqueAtual = calcularEstoqueAtual();
        System.out.println("\n💼 ESTOQUE ATUAL (Geral):");
        System.out.println("-".repeat(35));
        System.out.printf("Quantidade total em estoque == %,d unidades%n", estoqueAtual);

        // ===== OBS 2 =====
        if (!obs2.isEmpty()) {
            System.out.println("\n" + "-".repeat(35));
            System.out.println(" AÇÕES EXTERNAS / OUTRAS OBSERVAÇÕES:");
            System.out.println(" [ ] " + obs2);
            System.out.println("-".repeat(35));
        }
        System.out.println("\n");
    }

}