package model.dao;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import model.Doacao;

public class DoacaoDAO {

    // Antes percorria a lista em Java para calcular estoque e relatório;
    // agora usa SUM(CASE WHEN...) e GROUP BY MONTH() pra nao ter qusar maps nem
    // loops .

    public void salvar(Doacao d) {
        String sql = "INSERT INTO doacoes (tipo, categoria, quantidade, data_evento) VALUES (?, ?, ?, ?)";

        try (Connection conn = ConexaoBanco.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, d.getTipo());
            ps.setString(2, d.getCategoria());
            ps.setInt(3, d.getQuantidade());
            ps.setDate(4, Date.valueOf(d.getData()));
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next())
                    d.setId(rs.getInt(1));
            }

        } catch (SQLException e) {
            System.out.println("Erro ao salvar doação: " + e.getMessage());
        }
    }

    public List<Doacao> listarTodas() {
        String sql = "SELECT * FROM doacoes ORDER BY data_evento";
        List<Doacao> lista = new ArrayList<>();

        try (Connection conn = ConexaoBanco.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(montarDoacao(rs));
            }

        } catch (SQLException e) {
            System.out.println("Erro ao listar doações: " + e.getMessage());
        }
        return lista;
    }

    public int calcularEstoqueTotal() {
        String sql = "SELECT " +
                "SUM(CASE WHEN tipo = 'ENTRADA' THEN quantidade ELSE -quantidade END) AS total " +
                "FROM doacoes";

        try (Connection conn = ConexaoBanco.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql);
                ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return rs.getInt("total");
            }

        } catch (SQLException e) {
            System.out.println("Erro ao calcular estoque: " + e.getMessage());
        }
        return 0;
    }

    public List<Doacao> listarPorPeriodo(LocalDate inicio, LocalDate fim) {
        String sql = "SELECT id, tipo, categoria, quantidade, data_evento " +
                "FROM doacoes " +
                "WHERE data_evento BETWEEN ? AND ? " +
                "ORDER BY data_evento";

        List<Doacao> lista = new ArrayList<>();

        try (Connection conn = ConexaoBanco.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(inicio));
            ps.setDate(2, Date.valueOf(fim));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(montarDoacao(rs));
                }
            }

        } catch (SQLException e) {
            System.out.println("Erro ao listar doações por período: " + e.getMessage());
        }
        return lista;
    }

    public List<Doacao> listarPorTipo(String tipo) {
        String sql = "SELECT id, tipo, categoria, quantidade, data_evento " +
                "FROM doacoes " +
                "WHERE tipo = ? " +
                "ORDER BY data_evento";

        List<Doacao> lista = new ArrayList<>();

        try (Connection conn = ConexaoBanco.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, tipo.toUpperCase());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(montarDoacao(rs));
                }
            }

        } catch (SQLException e) {
            System.out.println("Erro ao listar doações por tipo: " + e.getMessage());
        }
        return lista;
    }

    public boolean deletar(int id) {
        String sql = "DELETE FROM doacoes WHERE id = ?";

        try (Connection conn = ConexaoBanco.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            int linhas = ps.executeUpdate();

            if (linhas > 0) {
                System.out.println("✓ Doação removida (id=" + id + ")");
                return true;
            } else {
                System.out.println("Nenhuma doação encontrada com id=" + id);
                return false;
            }

        } catch (SQLException e) {
            System.out.println("Erro ao deletar doação: " + e.getMessage());
            return false;
        }
    }

    public List<Object[]> relatorioEntradasPorDiaECategoria(int mes, int ano) {
        String sql = "SELECT DAY(data_evento) AS dia, categoria, SUM(quantidade) AS total " +
                "FROM doacoes " +
                "WHERE tipo = 'ENTRADA' " +
                "  AND MONTH(data_evento) = ? AND YEAR(data_evento) = ? " +
                "GROUP BY DAY(data_evento), categoria " +
                "ORDER BY dia, categoria";

        List<Object[]> resultado = new ArrayList<>();

        try (Connection conn = ConexaoBanco.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, mes);
            ps.setInt(2, ano);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new Object[] {
                            rs.getInt("dia"), // 1º: dia
                            rs.getString("categoria"), // 2º: categoria
                            rs.getInt("total") // 3º: quantidade
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Erro no relatório de entradas: " + e.getMessage());
        }
        return resultado;
    }

    public List<Object[]> relatorioSaidasPorDia(int mes, int ano) {
        String sql = "SELECT data_evento, " +
                "       SUM(quantidade) AS total_itens, " +
                "       COUNT(*)        AS atendimentos " +
                "FROM doacoes " +
                "WHERE tipo = 'SAIDA' " +
                "  AND MONTH(data_evento) = ? AND YEAR(data_evento) = ? " +
                "GROUP BY data_evento " +
                "ORDER BY data_evento";

        List<Object[]> resultado = new ArrayList<>();

        try (Connection conn = ConexaoBanco.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, mes);
            ps.setInt(2, ano);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    resultado.add(new Object[] {
                            rs.getDate("data_evento").toLocalDate(), // 1º: data
                            rs.getInt("total_itens"), // 2º: quantidade
                            rs.getInt("atendimentos") // 3º: atendimentos
                    });
                }
            }

        } catch (SQLException e) {
            System.out.println("Erro no relatório de saídas: " + e.getMessage());
        }
        return resultado;
    }

    private Doacao montarDoacao(ResultSet rs) throws SQLException {
        String tipo = rs.getString("tipo");
        String categoria = rs.getString("categoria");
        int quantidade = rs.getInt("quantidade");
        LocalDate data = rs.getDate("data_evento").toLocalDate();

        Doacao d = new Doacao(tipo, categoria, quantidade, data);
        d.setId(rs.getInt("id"));
        return d;
    }
}