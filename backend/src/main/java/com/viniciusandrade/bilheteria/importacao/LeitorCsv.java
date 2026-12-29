package com.viniciusandrade.bilheteria.importacao;

import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.springframework.stereotype.Component;

import com.viniciusandrade.bilheteria.comum.RegraNegocioException;

/** Lê o CSV de vendas: separador ";", UTF-8 e cabeçalho "lote;nome;email". */
@Component
public class LeitorCsv {

    static final List<String> CABECALHO = List.of("lote", "nome", "email");

    private static final CSVFormat FORMATO = CSVFormat.DEFAULT.builder()
            .setDelimiter(';')
            .setTrim(true)
            .setIgnoreEmptyLines(true)
            .get();

    /** Uma linha de dados. O número conta a partir do cabeçalho, que é a linha 1. */
    public record LinhaCsv(int numero, List<String> valores) {
    }

    /** Lê o arquivo inteiro. Formato quebrado ou cabeçalho errado viram RegraNegocioException. */
    public List<LinhaCsv> ler(byte[] conteudo) {
        var texto = new String(conteudo, StandardCharsets.UTF_8);
        if (texto.startsWith("\uFEFF")) {
            texto = texto.substring(1);   // BOM que o Excel coloca no "CSV UTF-8"
        }

        try (var parser = CSVParser.parse(new StringReader(texto), FORMATO)) {
            var registros = parser.getRecords();
            if (registros.isEmpty()) {
                throw new RegraNegocioException("O arquivo está vazio");
            }

            var cabecalho = registros.getFirst().toList().stream().map(String::toLowerCase).toList();
            if (!cabecalho.equals(CABECALHO)) {
                throw new RegraNegocioException(
                        "Cabeçalho esperado: %s".formatted(String.join(";", CABECALHO)));
            }

            var linhas = new ArrayList<LinhaCsv>();
            for (var registro : registros.subList(1, registros.size())) {
                linhas.add(new LinhaCsv((int) registro.getRecordNumber(), registro.toList()));
            }
            if (linhas.isEmpty()) {
                throw new RegraNegocioException("O arquivo só tem o cabeçalho");
            }
            return linhas;
        } catch (IOException | UncheckedIOException e) {
            throw new RegraNegocioException("Arquivo CSV inválido: " + e.getMessage());
        }
    }
}
