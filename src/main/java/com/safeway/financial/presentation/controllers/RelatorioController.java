package com.safeway.financial.presentation.controllers;

import com.safeway.financial.application.dto.MensalidadeDTO;
import com.safeway.financial.application.dto.PagamentoDTO;
import com.safeway.financial.application.ports.input.AuthenticationPort;
import com.safeway.financial.application.usecases.mensalidade.BuscarMensalidadesUseCase;
import com.safeway.financial.application.usecases.pagamento.BuscarPagamentoUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/relatorios")
@RequiredArgsConstructor
public class RelatorioController {

    private static final int TAMANHO_LOTE = 200;
    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final MediaType TEXT_CSV_UTF8 = new MediaType("text", "csv", StandardCharsets.UTF_8);

    private final AuthenticationPort authenticationPort;
    private final BuscarMensalidadesUseCase buscarMensalidadesUseCase;
    private final BuscarPagamentoUseCase buscarPagamentoUseCase;

    @GetMapping("/fluxo-caixa.csv")
    public ResponseEntity<byte[]> exportarFluxoCaixaCsv(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim) {

        UUID usuarioId = authenticationPort.getCurrentUserId();
        YearMonth mesAtual = YearMonth.now();
        LocalDate inicio = dataInicio != null ? dataInicio : mesAtual.atDay(1);
        LocalDate fim = dataFim != null ? dataFim : mesAtual.atEndOfMonth();

        List<MensalidadeDTO> mensalidades = buscarTodasMensalidades(usuarioId, inicio, fim);
        List<PagamentoDTO> pagamentos = buscarTodosPagamentos(usuarioId, inicio, fim);

        String csv = montarCsvFluxoCaixa(inicio, fim, mensalidades, pagamentos);
        String nomeArquivo = "safeway-fluxo-caixa-" + inicio + "_a_" + fim + ".csv";

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(TEXT_CSV_UTF8);
        headers.setContentDisposition(ContentDisposition.attachment().filename(nomeArquivo).build());

        return ResponseEntity.ok().headers(headers).body(csv.getBytes(StandardCharsets.UTF_8));
    }

    private List<MensalidadeDTO> buscarTodasMensalidades(UUID usuarioId, LocalDate inicio, LocalDate fim) {
        List<MensalidadeDTO> resultado = new ArrayList<>();
        var input = new BuscarMensalidadesUseCase.Input(null, inicio, fim, null, usuarioId);
        int pagina = 0;
        Page<MensalidadeDTO> lote;
        do {
            lote = buscarMensalidadesUseCase.executar(
                    input, PageRequest.of(pagina, TAMANHO_LOTE, Sort.by(Sort.Direction.ASC, "dataVencimento")));
            resultado.addAll(lote.getContent());
            pagina++;
        } while (lote.hasNext());
        return resultado;
    }

    private List<PagamentoDTO> buscarTodosPagamentos(UUID usuarioId, LocalDate inicio, LocalDate fim) {
        List<PagamentoDTO> resultado = new ArrayList<>();
        var input = new BuscarPagamentoUseCase.Input(usuarioId, inicio, fim, null, null, null);
        int pagina = 0;
        Page<PagamentoDTO> lote;
        do {
            lote = buscarPagamentoUseCase.buscarPagamentos(
                    input, PageRequest.of(pagina, TAMANHO_LOTE, Sort.by(Sort.Direction.ASC, "dataPagamento")));
            resultado.addAll(lote.getContent());
            pagina++;
        } while (lote.hasNext());
        return resultado;
    }

    static String montarCsvFluxoCaixa(
            LocalDate inicio, LocalDate fim, List<MensalidadeDTO> mensalidades, List<PagamentoDTO> pagamentos) {

        BigDecimal receita = BigDecimal.ZERO;
        BigDecimal aReceber = BigDecimal.ZERO;
        for (MensalidadeDTO m : mensalidades) {
            if (m.estaPaga()) {
                BigDecimal valor = m.valorPago() != null ? m.valorPago() : valorSeguro(m.valorMensalidade());
                receita = receita.add(valor);
            } else if (m.estaPendente() || m.estaAtrasado()) {
                aReceber = aReceber.add(valorSeguro(m.valorMensalidade()));
            }
        }

        BigDecimal despesas = pagamentos.stream()
                .map(p -> valorSeguro(p.valorPagamento()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal saldo = receita.subtract(despesas);

        StringBuilder sb = new StringBuilder("\uFEFF");
        sb.append("RESUMO DO PERIODO;").append(formatarData(inicio)).append(" a ").append(formatarData(fim)).append("\r\n");
        sb.append("Receita Recebida;").append(formatarValor(receita)).append("\r\n");
        sb.append("A Receber;").append(formatarValor(aReceber)).append("\r\n");
        sb.append("Despesas Totais;").append(formatarValor(despesas)).append("\r\n");
        sb.append("Saldo Liquido;").append(formatarValor(saldo)).append("\r\n\r\n");

        sb.append("MENSALIDADES\r\n");
        sb.append("Data Vencimento;Aluno;Status;Valor Mensalidade;Data Pagamento;Valor Pago\r\n");
        for (MensalidadeDTO m : mensalidades) {
            sb.append(formatarData(m.dataVencimento())).append(';')
                    .append(escaparCsv(m.nomeAluno())).append(';')
                    .append(m.status() != null ? m.status().name() : "").append(';')
                    .append(formatarValor(m.valorMensalidade())).append(';')
                    .append(formatarData(m.dataPagamento())).append(';')
                    .append(m.valorPago() != null ? formatarValor(m.valorPago()) : "")
                    .append("\r\n");
        }

        sb.append("\r\nDESPESAS\r\n");
        sb.append("Data Pagamento;Descricao;Valor\r\n");
        for (PagamentoDTO p : pagamentos) {
            sb.append(formatarData(p.dataPagamento())).append(';')
                    .append(escaparCsv(p.descricao())).append(';')
                    .append(formatarValor(p.valorPagamento()))
                    .append("\r\n");
        }
        return sb.toString();
    }

    private static BigDecimal valorSeguro(BigDecimal valor) {
        return valor != null ? valor : BigDecimal.ZERO;
    }

    private static String formatarValor(BigDecimal valor) {
        return valorSeguro(valor).setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    private static String formatarData(LocalDate data) {
        return data != null ? data.format(DATA_BR) : "";
    }

    private static String escaparCsv(String texto) {
        if (texto == null) {
            return "";
        }
        String limpo = texto.replace("\r", " ").replace("\n", " ");
        if (limpo.contains(";") || limpo.contains("\"")) {
            return "\"" + limpo.replace("\"", "\"\"") + "\"";
        }
        return limpo;
    }
}
